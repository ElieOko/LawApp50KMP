package emy.partners.lawapp.data.remote.quiz

import emy.partners.lawapp.data.local.LocalStore
import emy.partners.lawapp.data.local.createLocalStore
import emy.partners.lawapp.data.remote.ApiConfig
import emy.partners.lawapp.data.remote.AppJson
import emy.partners.lawapp.data.remote.auth.AuthRepository
import emy.partners.lawapp.data.remote.createHttpClient
import emy.partners.lawapp.data.session.UserDataScope
import emy.partners.lawapp.data.remote.extractMessage
import emy.partners.lawapp.data.remote.extractObject
import emy.partners.lawapp.data.remote.withBearerToken
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import io.ktor.http.takeFrom
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromJsonElement

class QuizApi(
    private val client: HttpClient = createHttpClient(),
    private val json: Json = AppJson,
) {
    suspend fun listQuizzes(accessToken: String): Result<List<QuizSummaryDto>> = runCatching {
        val body = authorizedGet(accessToken, "/api/v1/protected/quiz")
        decodeQuizSummaryList(json, body)
    }

    suspend fun getQuizDetail(accessToken: String, quizId: Long): Result<QuizDetailDto> = runCatching {
        val body = authorizedGet(
            accessToken,
            "/api/v1/protected/quiz/$quizId",
            "/api/v1/private/quiz/$quizId",
        )
        decodeQuizDetailBody(json, body)
    }

    suspend fun getQuizCorrection(accessToken: String, quizId: Long): Result<QuizDetailDto> = runCatching {
        val body = authorizedGet(accessToken, "/api/v1/private/quiz/$quizId")
        decodeQuizDetailBody(json, body)
    }

    suspend fun getProgression(accessToken: String): Result<QuizUserProgressOverviewDto> = runCatching {
        val body = authorizedGet(accessToken, "/api/v1/protected/quiz/progression")
        decodeQuizProgression(json, body)
    }

    suspend fun listQuizTypes(accessToken: String? = null): Result<List<QuizTypeDto>> = runCatching {
        val body = if (accessToken.isNullOrBlank()) {
            val response = client.get {
                url.takeFrom("${ApiConfig.BASE_URL}/api/v1/public/quiz/types")
            }
            val text = response.bodyAsText()
            if (!response.status.isSuccess()) {
                throw QuizApiException(json.extractMessage(text) ?: "Types de quiz indisponibles")
            }
            text
        } else {
            authorizedGet(
                accessToken,
                "/api/v1/public/quiz/types",
                "/api/v1/protected/quiz/types",
            )
        }
        decodeQuizTypes(json, body)
    }

    suspend fun listNotionTypes(accessToken: String): Result<List<QuizNotionTypeDto>> = runCatching {
        val body = authorizedGet(
            accessToken,
            "/api/v1/public/quiz/notion-types",
            "/api/v1/protected/quiz/notion-types",
        )
        decodeQuizNotionTypes(json, body)
    }

    suspend fun createNotionType(
        accessToken: String,
        request: QuizNotionTypeRequest,
    ): Result<QuizNotionTypeDto> = runCatching {
        val body = authorizedPost(
            accessToken,
            "/api/v1/private/quiz/notion-types",
            request,
            "Creation du type de notion impossible",
        )
        json.extractObject(body, "notionType", "data", "content")?.let {
            runCatching { json.decodeFromJsonElement(QuizNotionTypeDto.serializer(), it) }.getOrNull()
        } ?: QuizNotionTypeDto(code = request.code, label = request.label, description = request.description)
    }

    suspend fun createQuiz(accessToken: String, request: QuizCreateRequest): Result<QuizSummaryDto> = runCatching {
        val body = authorizedPost(
            accessToken,
            "/api/v1/private/quiz",
            request,
            "Creation du quiz impossible",
        )
        decodeQuizSummaryList(json, body).firstOrNull()
            ?: json.extractObject(body, "quiz", "data", "content")?.let {
                runCatching { json.decodeFromJsonElement(QuizSummaryDto.serializer(), it) }.getOrNull()
            }
            ?: throw QuizApiException("Quiz cree mais reponse illisible")
    }

    suspend fun recordLevelProgress(
        accessToken: String,
        quizId: Long,
        levelOrder: Int,
        score: Double,
        answers: List<QuizAnswerItemRequest> = emptyList(),
    ): Result<Unit> = runCatching {
        authorizedPost(
            accessToken,
            "/api/v1/protected/quiz/$quizId/progression",
            QuizProgressUpdateRequest(levelOrder = levelOrder, score = score, answers = answers),
            "Progression impossible",
        )
        Unit
    }

    suspend fun submitQuiz(
        accessToken: String,
        quizId: Long,
        request: QuizSubmitRequest,
    ): Result<QuizSubmitResult> = runCatching {
        val body = runCatching {
            authorizedPost(
                accessToken,
                "/api/v1/protected/quiz/$quizId/submit",
                request,
                "Soumission du quiz impossible",
            )
        }.getOrElse { error ->
            if (error is QuizApiException && error.message.orEmpty().contains("404")) {
                authorizedPost(
                    accessToken,
                    "/api/v1/protected/quiz/$quizId/progression",
                    QuizProgressUpdateRequest(
                        levelOrder = request.levelOrder ?: 1,
                        score = request.score ?: 0.0,
                        answers = request.answers,
                    ),
                    "Soumission du quiz impossible",
                )
            } else {
                throw error
            }
        }
        decodeQuizSubmitResult(json, body)
    }

    private suspend fun authorizedGet(accessToken: String, vararg paths: String): String {
        var lastError: String? = null
        for (path in paths) {
            val response = client.get {
                url.takeFrom("${ApiConfig.BASE_URL}$path")
                withBearerToken(accessToken)
            }
            val body = response.bodyAsText()
            if (response.status.isSuccess()) return body
            lastError = json.extractMessage(body) ?: "Chargement impossible (${response.status.value})"
            if (!isMissingRoute(response.status.value)) {
                throw QuizApiException(lastError)
            }
        }
        throw QuizApiException(lastError ?: "Chargement impossible")
    }

    private suspend inline fun <reified T> authorizedPost(
        accessToken: String,
        path: String,
        request: T,
        errorPrefix: String,
    ): String {
        val response = client.post {
            url.takeFrom("${ApiConfig.BASE_URL}$path")
            withBearerToken(accessToken)
            contentType(ContentType.Application.Json)
            setBody(request)
        }
        val body = response.bodyAsText()
        if (response.status.isSuccess()) return body
        throw QuizApiException(json.extractMessage(body) ?: "$errorPrefix (${response.status.value})")
    }

    private fun isMissingRoute(status: Int): Boolean =
        status == 403 || status == 404 || status == 405
}

class QuizApiException(message: String) : Exception(message)

object QuizRepository {
    private const val KEY_QUIZ_CACHE = "lawapp_quiz_list_cache"

    private val api = QuizApi()
    private val json = AppJson
    private val store: LocalStore by lazy { createLocalStore() }

    private var memoryCache: List<QuizSummary>? = null
    private var memoryNotionProgress: List<QuizNotionTypeProgressDto> = emptyList()

    fun cachedNotionProgress(): List<QuizNotionTypeProgressDto> = memoryNotionProgress

    fun cachedQuizzes(): List<QuizSummary> {
        memoryCache?.let { return it }
        val disk = loadCache()
        memoryCache = disk
        return disk
    }

    fun clearSessionData() {
        memoryCache = null
        memoryNotionProgress = emptyList()
        store.remove(KEY_QUIZ_CACHE)
    }

    suspend fun loadQuizzes(forceRefresh: Boolean = false): Result<List<QuizSummary>> {
        val epoch = UserDataScope.snapshot()
        if (!forceRefresh) {
            val cached = cachedQuizzes()
            if (cached.isNotEmpty()) return Result.success(cached)
        }
        val token = requireToken()
            ?: return Result.failure(QuizApiException("Connectez-vous pour charger les quiz."))
        val listResult = api.listQuizzes(token)
        if (listResult.isFailure) {
            val error = listResult.exceptionOrNull() ?: QuizApiException("Chargement des quiz impossible")
            AuthRepository.clearSessionIfAuthFailure(error)
            return Result.failure(error)
        }
        val overview = api.getProgression(token).getOrNull()
        if (!UserDataScope.isCurrent(epoch)) {
            return Result.success(cachedQuizzes())
        }
        memoryNotionProgress = overview?.notionTypes.orEmpty()
        val progress = overview?.progressByQuizId().orEmpty()
        val mapped = listResult.getOrDefault(emptyList())
            .mapNotNull { dto -> dto.toSummary(progress[dto.id]) }
        persistCache(mapped, epoch.userId)
        memoryCache = mapped
        return Result.success(mapped)
    }

    suspend fun refreshQuizzes(): Result<List<QuizSummary>> = loadQuizzes(forceRefresh = true)

    suspend fun getQuizDetail(quizId: Long): Result<QuizPlayContent> {
        val token = requireToken()
            ?: return Result.failure(QuizApiException("Connectez-vous pour ouvrir un quiz."))
        return api.getQuizDetail(token, quizId).mapCatching { dto ->
            dto.toPlayContent() ?: throw QuizApiException("Quiz sans questions")
        }
    }

    suspend fun loadNotionTypes(): Result<List<QuizNotionTypeDto>> {
        val token = requireToken()
            ?: return Result.failure(QuizApiException("Connectez-vous pour charger les types de notion."))
        return api.listNotionTypes(token)
    }

    suspend fun loadQuizTypes(): Result<List<QuizTypeDto>> = api.listQuizTypes(requireToken())

    suspend fun createQuiz(
        title: String,
        description: String?,
        notionTypeId: Long?,
        notionLabel: String?,
        levels: List<QuizLevelRequestDto>,
        quizTypeId: Long? = null,
    ): Result<QuizSummary> {
        val epoch = UserDataScope.snapshot()
        val token = requireToken()
            ?: return Result.failure(QuizApiException("Connectez-vous pour creer un quiz."))
        if (AuthRepository.currentSession?.profile?.canCreateQuizzes != true) {
            return Result.failure(
                QuizApiException("Seul un administrateur ou un enseignant peut creer un quiz."),
            )
        }
        if (title.isBlank()) {
            return Result.failure(QuizApiException("Le titre du quiz est obligatoire."))
        }
        if (levels.isEmpty() || levels.all { it.questions.isEmpty() }) {
            return Result.failure(QuizApiException("Ajoutez au moins une question."))
        }
        val resolvedTypeId = notionTypeId
            ?: return Result.failure(QuizApiException("Choisissez une notion pour le quiz."))
        return api.createQuiz(
            token,
            QuizCreateRequest(
                title = title.trim(),
                description = description?.trim()?.takeIf { it.isNotBlank() },
                notionTypeId = resolvedTypeId,
                quizTypeId = quizTypeId,
                levels = levels,
            ),
        ).mapCatching { dto ->
            dto.toSummary() ?: QuizSummary(
                id = dto.id ?: 0L,
                title = title.trim(),
                description = description.orEmpty(),
                notionTypeId = resolvedTypeId,
                notionTypeLabel = notionLabel ?: "Quiz",
                totalLevels = levels.size,
            )
        }.onSuccess { created ->
            if (created.id > 0L && UserDataScope.isCurrent(epoch)) {
                memoryCache = listOf(created) + cachedQuizzes().filter { it.id != created.id }
                persistCache(cachedQuizzes(), epoch.userId)
            }
        }
    }

    fun history(): List<QuizSummary> = cachedQuizzes().filter {
        it.highestCompletedLevelOrder > 0 || it.completed || it.inProgress
    }

    suspend fun recordLevelProgress(
        quizId: Long,
        levelOrder: Int,
        score: Double,
        completed: Boolean = false,
        answers: List<QuizAnswerItemRequest> = emptyList(),
    ): Result<Unit> {
        val token = requireToken()
            ?: return Result.failure(QuizApiException("Connectez-vous pour enregistrer la progression."))
        applyLocalProgress(
            quizId = quizId,
            levelOrder = levelOrder,
            score = score,
            completed = completed,
        )
        return api.recordLevelProgress(token, quizId, levelOrder, score, answers)
    }

    suspend fun submitQuiz(
        quizId: Long,
        answers: List<QuizAnswerItemRequest>,
        score: Double,
        levelOrder: Int,
    ): Result<QuizSubmitResult> {
        val token = requireToken()
            ?: return Result.failure(QuizApiException("Connectez-vous pour soumettre le quiz."))
        val result = api.submitQuiz(
            token,
            quizId,
            QuizSubmitRequest(levelOrder = levelOrder, score = score, answers = answers),
        )
        result.onSuccess { submitted ->
            applyLocalProgress(
                quizId = quizId,
                levelOrder = levelOrder,
                score = submitted.score ?: submitted.progressPercent ?: score,
                completed = submitted.completed,
            )
        }
        return result
    }

    suspend fun loadQuizCorrection(quizId: Long): Result<QuizPlayContent> {
        val token = requireToken()
            ?: return Result.failure(QuizApiException("Connectez-vous pour voir la correction."))
        return api.getQuizCorrection(token, quizId).mapCatching { dto ->
            dto.toPlayContent() ?: throw QuizApiException("Correction indisponible")
        }
    }

    fun applyLocalProgress(
        quizId: Long,
        levelOrder: Int,
        score: Double,
        completed: Boolean = false,
    ) {
        val current = cachedQuizzes().toMutableList()
        val index = current.indexOfFirst { it.id == quizId }
        if (index < 0) return
        val item = current[index]
        val nextCompleted = item.highestCompletedLevelOrder.coerceAtLeast(levelOrder)
        val total = item.totalLevels.coerceAtLeast(nextCompleted)
        current[index] = item.copy(
            highestCompletedLevelOrder = nextCompleted,
            totalLevels = total,
            progressPercent = if (completed || (total > 0 && nextCompleted >= total)) {
                1f
            } else if (total > 0) {
                (nextCompleted.toFloat() / total).coerceIn(0f, 1f)
            } else {
                item.progressPercent
            },
            completed = completed || (total > 0 && nextCompleted >= total),
            inProgress = !(completed || (total > 0 && nextCompleted >= total)),
            score = score,
        )
        memoryCache = current
        persistCache(current)
    }

    private fun requireToken(): String? =
        AuthRepository.currentSession?.accessToken?.takeIf { it.isNotBlank() }

    private fun persistCache(items: List<QuizSummary>, userId: Long? = UserDataScope.currentUserId()) {
        val key = UserDataScope.diskKey(KEY_QUIZ_CACHE, userId) ?: return
        store.putString(
            key,
            json.encodeToString(QuizCache.serializer(), QuizCache(items = items.map { it.toCacheItem() })),
        )
    }

    private fun loadCache(): List<QuizSummary> {
        val key = UserDataScope.diskKey(KEY_QUIZ_CACHE) ?: return emptyList()
        val raw = store.getString(key) ?: return emptyList()
        return runCatching {
            json.decodeFromString(QuizCache.serializer(), raw).items.map { it.toSummary() }
        }.getOrDefault(emptyList())
    }
}

@kotlinx.serialization.Serializable
private data class QuizCache(
    val items: List<QuizCacheItem> = emptyList(),
)

@kotlinx.serialization.Serializable
private data class QuizCacheItem(
    val id: Long,
    val title: String,
    val description: String,
    val notionTypeId: Long? = null,
    val notionTypeLabel: String,
    val totalLevels: Int = 0,
    val highestCompletedLevelOrder: Int = 0,
    val progressPercent: Float = 0f,
    val score: Double? = null,
    val completed: Boolean = false,
    val inProgress: Boolean = false,
    val status: String? = null,
)

private fun QuizSummary.toCacheItem() = QuizCacheItem(
    id = id,
    title = title,
    description = description,
    notionTypeId = notionTypeId,
    notionTypeLabel = notionTypeLabel,
    totalLevels = totalLevels,
    highestCompletedLevelOrder = highestCompletedLevelOrder,
    progressPercent = progressPercent,
    score = score,
    completed = completed,
    inProgress = inProgress,
    status = status,
)

private fun QuizCacheItem.toSummary() = QuizSummary(
    id = id,
    title = title,
    description = description,
    notionTypeId = notionTypeId,
    notionTypeLabel = notionTypeLabel,
    totalLevels = totalLevels,
    highestCompletedLevelOrder = highestCompletedLevelOrder,
    progressPercent = progressPercent,
    score = score,
    completed = completed,
    inProgress = inProgress,
    status = status,
)
