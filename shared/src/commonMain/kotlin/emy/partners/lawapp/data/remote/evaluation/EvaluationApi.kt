package emy.partners.lawapp.data.remote.evaluation

import emy.partners.lawapp.data.local.LocalStore
import emy.partners.lawapp.data.local.createLocalStore
import emy.partners.lawapp.data.remote.ApiConfig
import emy.partners.lawapp.data.remote.AppJson
import emy.partners.lawapp.data.remote.auth.AuthRepository
import emy.partners.lawapp.data.remote.createHttpClient
import emy.partners.lawapp.data.session.UserDataScope
import emy.partners.lawapp.data.session.UserSessionEpoch
import emy.partners.lawapp.data.remote.extractArray
import emy.partners.lawapp.data.remote.extractMessage
import emy.partners.lawapp.data.remote.extractObject
import emy.partners.lawapp.data.remote.toApiDate
import emy.partners.lawapp.data.remote.withBearerToken
import emy.partners.lawapp.domain.models.EvaluationDAO
import emy.partners.lawapp.domain.models.EvaluationSession
import emy.partners.lawapp.domain.models.EvaluationStatus
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import io.ktor.http.takeFrom
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.jsonPrimitive

class EvaluationApi(
    private val client: HttpClient = createHttpClient(),
    private val json: Json = AppJson,
) {
    suspend fun listPublicEvaluations(): Result<List<EvaluationSessionDto>> = runCatching {
        val response = client.get("/api/v1/public/evaluations")
        val body = response.bodyAsText()
        if (!response.status.isSuccess()) {
            throw EvaluationApiException(
                json.extractMessage(body) ?: "Chargement des evaluations impossible"
            )
        }
        decodeSessionList(body)
    }

    suspend fun getPublicEvaluation(id: Long): Result<EvaluationSessionDto> = runCatching {
        val response = client.get("/api/v1/public/evaluations/$id")
        val body = response.bodyAsText()
        if (!response.status.isSuccess()) {
            throw EvaluationApiException(
                json.extractMessage(body) ?: "Evaluation introuvable"
            )
        }
        decodeSessionList(body).firstOrNull()
            ?: throw EvaluationApiException("Evaluation introuvable")
    }

    suspend fun listForMe(accessToken: String): Result<List<EvaluationAnswerableSummaryDto>> = runCatching {
        val response = client.get {
            url.takeFrom("${ApiConfig.BASE_URL}/api/v1/protected/evaluations/for-me")
            withBearerToken(accessToken)
        }
        val body = response.bodyAsText()
        if (!response.status.isSuccess()) {
            throw EvaluationApiException(
                json.extractMessage(body) ?: "Chargement des evaluations ciblees impossible"
            )
        }
        decodeAnswerableList(body)
    }

    suspend fun listMine(accessToken: String): Result<List<EvaluationSessionDto>> = runCatching {
        val response = client.get {
            url.takeFrom("${ApiConfig.BASE_URL}/api/v1/private/evaluations/mine")
            withBearerToken(accessToken)
        }
        val body = response.bodyAsText()
        if (!response.status.isSuccess()) {
            throw EvaluationApiException(
                json.extractMessage(body) ?: "Chargement de vos evaluations impossible"
            )
        }
        decodeSessionList(body)
    }

    suspend fun resolveAccessCode(
        accessToken: String,
        accessCode: String,
    ): Result<EvaluationSessionDto> = runCatching {
        val response = client.post {
            url.takeFrom("${ApiConfig.BASE_URL}/api/v1/protected/evaluations/resolve-code")
            withBearerToken(accessToken)
            contentType(ContentType.Application.Json)
            setBody(ResolveAccessCodeRequest(accessCode = accessCode))
        }
        val body = response.bodyAsText()
        if (!response.status.isSuccess()) {
            throw EvaluationApiException(
                json.extractMessage(body) ?: "Code invalide (${response.status.value})"
            )
        }
        decodeSessionList(body).firstOrNull()
            ?: json.extractObject(body, "session", "evaluation", "data", "content")?.let { obj ->
                runCatching { json.decodeFromJsonElement(EvaluationSessionDto.serializer(), obj) }.getOrNull()
            }
            ?: throw EvaluationApiException("Aucune evaluation ne correspond a ce code.")
    }

    suspend fun startSession(accessToken: String, id: Long): Result<Unit> = runCatching {
        val response = client.post {
            url.takeFrom("${ApiConfig.BASE_URL}/api/v1/protected/evaluations/$id/start")
            withBearerToken(accessToken)
            contentType(ContentType.Application.Json)
        }
        val body = response.bodyAsText()
        if (!response.status.isSuccess()) {
            throw EvaluationApiException(
                json.extractMessage(body) ?: "Impossible de demarrer la session (${response.status.value})"
            )
        }
    }

    suspend fun listAnswerable(accessToken: String): Result<List<EvaluationAnswerableSummaryDto>> = runCatching {
        val response = client.get {
            url.takeFrom("${ApiConfig.BASE_URL}/api/v1/protected/evaluations/repondre")
            withBearerToken(accessToken)
        }
        val body = response.bodyAsText()
        if (!response.status.isSuccess()) {
            throw EvaluationApiException(
                json.extractMessage(body) ?: "Chargement des evaluations ouvertes impossible"
            )
        }
        decodeAnswerableList(body)
    }

    suspend fun getPassage(accessToken: String, id: Long): Result<EvaluationPassageDto> = runCatching {
        val response = client.get {
            url.takeFrom("${ApiConfig.BASE_URL}/api/v1/protected/evaluations/$id/passage")
            withBearerToken(accessToken)
        }
        val body = response.bodyAsText()
        if (!response.status.isSuccess()) {
            throw EvaluationApiException(
                json.extractMessage(body) ?: "Feuille d'evaluation indisponible"
            )
        }
        decodeEvaluationPassage(json, body)
    }

    suspend fun getCreatorDetail(accessToken: String, id: Long): Result<EvaluationSessionDto> = runCatching {
        val response = client.get {
            url.takeFrom("${ApiConfig.BASE_URL}/api/v1/private/evaluations/$id")
            withBearerToken(accessToken)
        }
        val body = response.bodyAsText()
        if (!response.status.isSuccess()) {
            throw EvaluationApiException(
                json.extractMessage(body) ?: "Detail createur indisponible"
            )
        }
        decodeSessionList(body).firstOrNull()
            ?: throw EvaluationApiException("Detail createur illisible")
    }

    suspend fun submitAnswers(
        accessToken: String,
        id: Long,
        answers: List<EvaluationAnswerInput>,
    ): Result<EvaluationSubmitResult> = runCatching {
        val response = client.post {
            url.takeFrom("${ApiConfig.BASE_URL}/api/v1/protected/evaluations/$id/reponses")
            withBearerToken(accessToken)
            contentType(ContentType.Application.Json)
            setBody(
                EvaluationAnswerSubmitRequest(
                    answers = answers.map {
                        QuestionAnswerItemRequest(
                            questionId = it.questionId,
                            selectedOptionId = it.selectedOptionId,
                            textResponse = it.textResponse?.takeIf { text -> text.isNotBlank() },
                        )
                    }
                )
            )
        }
        val body = response.bodyAsText()
        if (!response.status.isSuccess()) {
            throw EvaluationApiException(
                json.extractMessage(body) ?: "Soumission impossible (${response.status.value})"
            )
        }
        EvaluationSubmitResult(
            message = json.extractMessage(body) ?: "Evaluation soumise",
            rawResponse = body,
        )
    }

    suspend fun getMySubmission(
        accessToken: String,
        id: Long,
    ): Result<EvaluationSubmissionDetailDto> = runCatching {
        val response = client.get {
            url.takeFrom("${ApiConfig.BASE_URL}/api/v1/protected/evaluations/$id/ma-soumission")
            withBearerToken(accessToken)
        }
        val body = response.bodyAsText()
        if (!response.status.isSuccess()) {
            throw EvaluationApiException(
                json.extractMessage(body) ?: "Soumission introuvable (${response.status.value})"
            )
        }
        decodeSubmission(body)
    }

    suspend fun listSubmissions(
        accessToken: String,
        id: Long,
    ): Result<List<EvaluationSubmissionSummaryDto>> = runCatching {
        val response = client.get {
            url.takeFrom("${ApiConfig.BASE_URL}/api/v1/private/evaluations/$id/submissions")
            withBearerToken(accessToken)
        }
        val body = response.bodyAsText()
        if (!response.status.isSuccess()) {
            throw EvaluationApiException(
                json.extractMessage(body) ?: "Chargement des copies impossible (${response.status.value})"
            )
        }
        json.extractArray(body, "submissions", "data", "content", "items")
            .mapNotNull { element ->
                runCatching {
                    json.decodeFromJsonElement(EvaluationSubmissionSummaryDto.serializer(), element)
                }.getOrNull()
            }
    }

    private fun decodeSubmission(body: String): EvaluationSubmissionDetailDto {
        val obj = json.extractObject(body, "submission", "data", "content", "maSoumission")
        val decoded = obj?.let {
            runCatching { json.decodeFromJsonElement(EvaluationSubmissionDetailDto.serializer(), it) }.getOrNull()
        }
        if (decoded?.submissionId != null || !decoded?.answers.isNullOrEmpty()) {
            return decoded
        }
        return runCatching {
            json.decodeFromString(EvaluationSubmissionDetailDto.serializer(), body)
        }.getOrElse {
            throw EvaluationApiException("Soumission illisible")
        }
    }

    suspend fun listTypeEvaluations(accessToken: String? = null): Result<List<TypeEvaluationDto>> = runCatching {
        val protectedUrl = "${ApiConfig.BASE_URL}/api/v1/protected/type-evaluations"
        val publicUrl = "${ApiConfig.BASE_URL}/api/v1/public/type-evaluations"
        val token = accessToken?.takeIf { it.isNotBlank() }
        val protectedBody = if (token != null) {
            val response = client.get {
                url.takeFrom(protectedUrl)
                withBearerToken(token)
            }
            val body = response.bodyAsText()
            if (response.status.isSuccess()) body else null
        } else {
            null
        }
        val body = protectedBody ?: run {
            val response = client.get(publicUrl)
            val text = response.bodyAsText()
            if (!response.status.isSuccess()) {
                throw EvaluationApiException(
                    json.extractMessage(text) ?: "Chargement des types d'evaluation impossible"
                )
            }
            text
        }
        parseTypeEvaluationList(body)
    }

    suspend fun createEvaluation(
        accessToken: String,
        request: EvaluationCreateRequest,
    ): Result<EvaluationSessionDto> = runCatching {
        val response = client.post {
            url.takeFrom("${ApiConfig.BASE_URL}/api/v1/private/evaluations")
            withBearerToken(accessToken)
            contentType(ContentType.Application.Json)
            setBody(request)
        }
        val body = response.bodyAsText()
        if (!response.status.isSuccess()) {
            throw EvaluationApiException(
                json.extractMessage(body) ?: "Creation impossible (${response.status.value})"
            )
        }
        decodeSessionList(body).firstOrNull()
            ?: json.extractObject(body, "session", "evaluation", "data")?.let { obj ->
                runCatching { json.decodeFromJsonElement(EvaluationSessionDto.serializer(), obj) }.getOrNull()
            }
            ?: throw EvaluationApiException("Evaluation creee mais reponse illisible")
    }

    private fun decodeSessionList(body: String): List<EvaluationSessionDto> =
        json.extractArray(body, "session", "evaluations", "data", "content", "items")
            .mapNotNull { element ->
                runCatching {
                    json.decodeFromJsonElement(EvaluationSessionDto.serializer(), element)
                }.getOrNull()
            }

    private fun decodeAnswerableList(body: String): List<EvaluationAnswerableSummaryDto> =
        json.extractArray(
            body,
            "evaluations",
            "session",
            "forMe",
            "for-me",
            "data",
            "content",
            "items",
        ).mapNotNull { element ->
            runCatching {
                json.decodeFromJsonElement(EvaluationAnswerableSummaryDto.serializer(), element)
            }.getOrNull()
        }
}

internal fun decodeEvaluationPassage(json: Json, body: String): EvaluationPassageDto {
    val obj = json.extractObject(body, "evaluation", "passage", "data", "session", "content")
        ?: throw EvaluationApiException("Reponse passage invalide")
    val direct = runCatching {
        json.decodeFromJsonElement(EvaluationPassageDto.serializer(), obj)
    }.getOrNull()
    if (direct != null && direct.questions.isNotEmpty()) return direct

    val salvagedQuestions = passageQuestions(json, obj)
    if (salvagedQuestions.isNotEmpty()) {
        return (direct ?: EvaluationPassageDto(
            id = obj.longOrNull("id"),
            title = obj.stringOrNull("title"),
            description = obj.stringOrNull("description"),
            startDate = obj.stringOrNull("startDate"),
            endDate = obj.stringOrNull("endDate"),
            compteur = obj.longOrNull("compteur"),
            durationMinutes = obj.longOrNull("durationMinutes"),
            sessionStartedAt = obj.stringOrNull("sessionStartedAt"),
        )).copy(questions = salvagedQuestions)
    }

    val sessionQuestions = runCatching {
        json.decodeFromJsonElement(EvaluationSessionDto.serializer(), obj).toTakeSheet()?.questions.orEmpty()
    }.getOrDefault(emptyList())
    if (sessionQuestions.isNotEmpty()) {
        return EvaluationPassageDto(
            id = obj.longOrNull("id") ?: direct?.id,
            title = obj.stringOrNull("title") ?: direct?.title,
            description = obj.stringOrNull("description") ?: direct?.description,
            startDate = obj.stringOrNull("startDate") ?: direct?.startDate,
            endDate = obj.stringOrNull("endDate") ?: direct?.endDate,
            compteur = obj.longOrNull("compteur") ?: direct?.compteur,
            durationMinutes = obj.longOrNull("durationMinutes") ?: direct?.durationMinutes,
            questions = sessionQuestions.map { question ->
                EvaluationQuestionPassageDto(
                    id = question.id,
                    title = question.title,
                    point = question.point,
                    kind = when (question.kind) {
                        EvaluationQuestionKind.Option -> "OPTION"
                        EvaluationQuestionKind.Open -> "OUVERTE"
                        EvaluationQuestionKind.CaseStudy -> "CASE_STUDY"
                    },
                    options = question.options.map { EvaluationOptionPassageDto(it.id, it.label) },
                    promptTitle = question.prompt,
                )
            },
        )
    }

    if (direct != null) return direct
    throw EvaluationApiException("Reponse passage invalide")
}

private fun passageQuestions(json: Json, obj: JsonObject): List<EvaluationQuestionPassageDto> {
    val array = obj["questions"] as? JsonArray
        ?: obj["question"] as? JsonArray
        ?: return emptyList()
    return array.mapNotNull { element ->
        runCatching {
            json.decodeFromJsonElement(EvaluationQuestionPassageDto.serializer(), element)
        }.getOrNull()
    }.filter { it.id != null }
}

private fun JsonObject.longOrNull(key: String): Long? =
    runCatching { this[key]?.jsonPrimitive?.content?.toLong() }.getOrNull()

private fun JsonObject.stringOrNull(key: String): String? =
    runCatching { this[key]?.jsonPrimitive?.content }.getOrNull()?.takeIf { it.isNotBlank() }

class EvaluationApiException(message: String) : Exception(message)

internal fun parseTypeEvaluationList(bodyText: String): List<TypeEvaluationDto> {
    return AppJson.extractArray(
        bodyText,
        "typeEvaluations",
        "typeEvaluation",
        "types",
        "data",
        "content",
        "items",
    ).mapNotNull { element ->
        runCatching { AppJson.decodeFromJsonElement(TypeEvaluationDto.serializer(), element) }.getOrNull()
    }.filter { it.active != false && it.id != null }
}

object EvaluationRepository {
    private const val KEY_EVAL_CACHE = "lawapp_evaluation_list_cache"
    private const val KEY_SUBMITTED_PREFIX = "lawapp_evaluation_submitted_u"
    private const val KEY_ACTIVE_ATTEMPT_PREFIX = "lawapp_evaluation_active_u"
    private const val KEY_ATTEMPT_PREFIX = "lawapp_evaluation_attempt_u"
    private const val KEY_UNLOCKED_PREFIX = "lawapp_evaluation_unlocked_u"

    private val api = EvaluationApi()
    private val json = AppJson
    private val store: LocalStore by lazy { createLocalStore() }

    private var memorySessions: List<EvaluationSession>? = null
    private var memoryDetails: Map<Long, EvaluationSessionDto> = emptyMap()
    private var memoryForMeIds: Set<Long> = emptySet()
    private var memoryMineIds: Set<Long> = emptySet()
    private var memoryMySubmissions: Map<Long, EvaluationSubmissionDetailDto> = emptyMap()
    private var memoryTypeEvaluations: List<TypeEvaluationDto>? = null

    fun forMeIds(): Set<Long> = memoryForMeIds
    fun mineIds(): Set<Long> = memoryMineIds

    fun cachedSessions(): List<EvaluationSession> {
        memorySessions?.let { return it }
        val disk = loadCache()
        memorySessions = disk
        return disk
    }

    fun cachedSession(id: Long): EvaluationSession? =
        cachedSessions().firstOrNull { it.id == id }

    fun cachedDetail(id: Long): EvaluationSessionDto? = memoryDetails[id]

    fun cachedTypeEvaluations(): List<TypeEvaluationDto> = memoryTypeEvaluations.orEmpty()

    fun clearSessionData() {
        memorySessions = null
        memoryDetails = emptyMap()
        memoryForMeIds = emptySet()
        memoryMineIds = emptySet()
        memoryMySubmissions = emptyMap()
        store.remove(KEY_EVAL_CACHE)
    }

    suspend fun loadTypeEvaluations(forceRefresh: Boolean = false): Result<List<TypeEvaluationDto>> {
        if (!forceRefresh) {
            memoryTypeEvaluations?.takeIf { it.isNotEmpty() }?.let { return Result.success(it) }
        }
        val token = AuthRepository.currentSession?.accessToken?.takeIf { it.isNotBlank() }
        return api.listTypeEvaluations(token).onSuccess { memoryTypeEvaluations = it }
    }

    suspend fun loadEvaluations(forceRefresh: Boolean = false): Result<List<EvaluationSession>> {
        val epoch = UserDataScope.snapshot()
        if (!forceRefresh) {
            val cached = cachedSessions()
            if (cached.isNotEmpty()) return Result.success(cached)
        }
        val token = AuthRepository.currentSession?.accessToken?.takeIf { it.isNotBlank() }
            ?: return Result.failure(EvaluationApiException("Connectez-vous pour voir vos evaluations."))

        val forMeResult = api.listForMe(token)
        val answerableResult = api.listAnswerable(token)
        val mineResult = if (AuthRepository.currentSession?.profile?.isTeacher == true) {
            api.listMine(token)
        } else {
            null
        }
        val forMe = forMeResult.getOrDefault(emptyList())
        val answerable = answerableResult.getOrDefault(emptyList())
        val mine = mineResult?.getOrDefault(emptyList()).orEmpty()

        if (!UserDataScope.isCurrent(epoch)) {
            return Result.success(cachedSessions())
        }

        val forMeIds = forMe.mapNotNull { it.id }.toSet()
        val mineIds = mine.mapNotNull { it.id }.toSet()

        val details = memoryDetails.toMutableMap()
        mine.forEach { dto ->
            dto.id?.let { details[it] = dto }
        }

        val candidateIds = (forMe + answerable).mapNotNull { it.id }.toSet()
        val submitted = discoverSubmittedIds(token, candidateIds, epoch)
        val unlocked = loadUnlockedIds()
        val merged = linkedMapOf<Long, EvaluationSession>()

        fun putSession(session: EvaluationSession) {
            val incoming = applyAttemptProgress(session)
            val existing = merged[incoming.id] ?: cachedSessions().firstOrNull { it.id == incoming.id }
            val done = incoming.alreadySubmitted ||
                existing?.alreadySubmitted == true ||
                submitted.contains(incoming.id)
            val combined = if (existing == null) incoming else incoming.copy(
                questionCount = maxOf(existing.questionCount, incoming.questionCount),
                completedQuestions = maxOf(existing.completedQuestions, incoming.completedQuestions),
                progress = maxOf(existing.progress, incoming.progress),
                fromForMe = existing.fromForMe || incoming.fromForMe,
                fromMine = existing.fromMine || incoming.fromMine,
                academicPathRequired = existing.academicPathRequired || incoming.academicPathRequired,
            )
            merged[incoming.id] = if (done) combined.markedFinished() else combined
        }

        (forMe + answerable).forEach { summary ->
            val id = summary.id ?: return@forEach
            val session = summary.toSession(
                canAnswer = !submitted.contains(id),
                alreadySubmitted = submitted.contains(id),
                unlocked = unlocked.contains(id) || summary.requiresAccessCode != true,
                fromForMe = forMeIds.contains(id),
            ) ?: return@forEach
            putSession(session)
        }
        mine.forEach { dto ->
            val id = dto.id ?: return@forEach
            val session = dto.toSession(
                canAnswer = false,
                alreadySubmitted = submitted.contains(id),
                unlocked = true,
                fromMine = true,
            ) ?: return@forEach
            putSession(session)
        }
        cachedSessions().forEach { cached ->
            val keep = unlocked.contains(cached.id) ||
                cached.alreadySubmitted ||
                cached.fromMine ||
                cached.fromForMe ||
                loadAttemptProgress(cached.id) != null
            if (keep && !merged.containsKey(cached.id)) {
                putSession(
                    cached.copy(
                        fromForMe = forMeIds.contains(cached.id) || cached.fromForMe,
                        fromMine = mineIds.contains(cached.id) || cached.fromMine,
                    )
                )
            }
        }

        val remoteSucceeded = forMeResult.isSuccess || answerableResult.isSuccess || mineResult?.isSuccess == true
        if (merged.isEmpty() && !remoteSucceeded) {
            val error = forMeResult.exceptionOrNull()
                ?: answerableResult.exceptionOrNull()
                ?: mineResult?.exceptionOrNull()
                ?: EvaluationApiException("Chargement des evaluations impossible")
            AuthRepository.clearSessionIfAuthFailure(error)
            return Result.failure(error)
        }

        if (!UserDataScope.isCurrent(epoch)) {
            return Result.success(cachedSessions())
        }

        memoryMineIds = mineIds
        memoryDetails = details
        memoryForMeIds = forMeIds.filterNot { submitted.contains(it) }.toSet()
        val mapped = merged.values.sortedByDescending { it.id }
        memorySessions = mapped
        persistCache(mapped, epoch.userId)
        return Result.success(mapped)
    }

    suspend fun refreshEvaluations(): Result<List<EvaluationSession>> =
        loadEvaluations(forceRefresh = true)

    suspend fun getEvaluation(id: Long): Result<EvaluationSession> {
        val epoch = UserDataScope.snapshot()
        val token = AuthRepository.currentSession?.accessToken?.takeIf { it.isNotBlank() }
        val submitted = if (token != null) {
            discoverSubmittedIds(token, setOf(id), epoch)
        } else {
            loadSubmittedIds()
        }
        cachedSession(id)?.let { cached ->
            if (memoryDetails.containsKey(id)) {
                val session = if (submitted.contains(id)) cached.markedFinished() else cached
                if (session.alreadySubmitted != cached.alreadySubmitted && UserDataScope.isCurrent(epoch)) {
                    replaceCachedSession(session)
                }
                return Result.success(session)
            }
        }
        return api.getPublicEvaluation(id).mapCatching { dto ->
            val session = dto.toSession(
                canAnswer = !submitted.contains(dto.id),
                alreadySubmitted = submitted.contains(dto.id),
                unlocked = loadUnlockedIds().contains(dto.id) || !dto.requiresAccessCode,
            )?.let(::applyAttemptProgress) ?: throw EvaluationApiException("Evaluation invalide")
            if (UserDataScope.isCurrent(epoch)) {
                dto.id?.let { memoryDetails = memoryDetails + (it to dto) }
                replaceCachedSession(session)
            }
            session
        }
    }

    suspend fun getTakeSheet(id: Long): Result<EvaluationTakeSheet> {
        val epoch = UserDataScope.snapshot()
        val token = AuthRepository.currentSession?.accessToken?.takeIf { it.isNotBlank() }
        val submitted = if (token != null) {
            discoverSubmittedIds(token, setOf(id), epoch)
        } else {
            loadSubmittedIds()
        }
        if (submitted.contains(id) || cachedSession(id)?.alreadySubmitted == true) {
            markCachedSessionFinished(id)
            return Result.failure(
                EvaluationApiException("Vous avez déjà répondu à cette évaluation.")
            )
        }
        if (token != null) {
            api.startSession(token, id)
            val passage = api.getPassage(token, id)
            if (passage.isSuccess) {
                val sheet = passage.getOrNull()?.toTakeSheet()
                    ?.withFallbackMinutes(fallbackCompteurMinutes(id))
                if (sheet != null && sheet.questions.isNotEmpty()) {
                    return Result.success(sheet)
                }
            }
            val creator = api.getCreatorDetail(token, id).getOrNull()
            if (creator != null) {
                creator.id?.let { memoryDetails = memoryDetails + (it to creator) }
                val sheet = creator.toTakeSheet()
                    ?.withFallbackMinutes(fallbackCompteurMinutes(id))
                if (sheet != null && sheet.questions.isNotEmpty()) {
                    return Result.success(sheet)
                }
            }
        }
        val detail = memoryDetails[id] ?: api.getPublicEvaluation(id).getOrElse { error ->
            return Result.failure(error)
        }
        detail.id?.let { memoryDetails = memoryDetails + (it to detail) }
        val sheet = detail.toTakeSheet()
            ?.withFallbackMinutes(fallbackCompteurMinutes(id))
            ?: return Result.failure(EvaluationApiException("Aucune question pour cette evaluation"))
        if (sheet.questions.isEmpty()) {
            return Result.failure(EvaluationApiException("Aucune question pour cette evaluation"))
        }
        return Result.success(sheet)
    }

    suspend fun submitAnswers(
        id: Long,
        answers: List<EvaluationAnswerInput>,
    ): Result<EvaluationSubmitResult> {
        val token = AuthRepository.currentSession?.accessToken?.takeIf { it.isNotBlank() }
            ?: return Result.failure(EvaluationApiException("Connectez-vous pour soumettre l'evaluation."))
        if (answers.isEmpty()) {
            return Result.failure(EvaluationApiException("Ajoutez au moins une reponse avant de soumettre."))
        }
        return api.submitAnswers(token, id, answers).onSuccess {
            markSubmitted(id)
            clearAttempt(id)
            markCachedSessionFinished(id)
        }
    }

    suspend fun unlockByAccessCode(code: String): Result<EvaluationSession> {
        val normalized = normalizeAccessCode(code)
        if (normalized.isBlank()) {
            return Result.failure(EvaluationApiException("Saisissez le code de l'evaluation."))
        }
        val token = AuthRepository.currentSession?.accessToken?.takeIf { it.isNotBlank() }
        val resolved = if (token != null) {
            api.resolveAccessCode(token, normalized).getOrNull()
        } else {
            null
        }
        val match = resolved
            ?: run {
                val refresh = loadEvaluations(forceRefresh = true)
                if (refresh.isFailure && cachedSessions().isEmpty()) {
                    return Result.failure(
                        refresh.exceptionOrNull() ?: EvaluationApiException("Impossible de verifier le code.")
                    )
                }
                memoryDetails.values.firstOrNull { dto ->
                    dto.resolvedAccessCode?.let(::normalizeAccessCode) == normalized
                } ?: cachedSessions().firstOrNull { session ->
                    session.accessCode?.let(::normalizeAccessCode) == normalized
                }?.let { session -> memoryDetails[session.id] }
            }
        if (match?.id == null) {
            return Result.failure(EvaluationApiException("Aucune evaluation ne correspond a ce code."))
        }
        match.id?.let { memoryDetails = memoryDetails + (it to match) }
        markUnlocked(match.id)
        val submitted = loadSubmittedIds()
        val session = match.toSession(
            canAnswer = !submitted.contains(match.id),
            alreadySubmitted = submitted.contains(match.id),
            unlocked = true,
            fromForMe = true,
        )?.let(::applyAttemptProgress)
            ?: return Result.failure(EvaluationApiException("Evaluation invalide"))
        replaceCachedSession(session)
        if (!session.alreadySubmitted) {
            memoryForMeIds = memoryForMeIds + session.id
        }
        return Result.success(session)
    }

    fun submittedHistory(): List<EvaluationSession> =
        cachedSessions().filter { it.alreadySubmitted || it.status == EvaluationStatus.Completed }

    fun cachedMySubmission(evaluationId: Long): EvaluationSubmissionDetailDto? =
        memoryMySubmissions[evaluationId]

    suspend fun loadHistoryWithSubmissions(
        forceRefresh: Boolean = false,
    ): Result<List<SubmissionHistoryItem>> {
        val cached = cachedSessions()
        if (forceRefresh || cached.isEmpty()) {
            val loaded = loadEvaluations(forceRefresh = forceRefresh)
            if (loaded.isFailure && submittedHistory().isEmpty()) {
                return Result.failure(
                    loaded.exceptionOrNull()
                        ?: EvaluationApiException("Chargement de l'historique impossible")
                )
            }
        }
        val sessions = submittedHistory()
        val items = sessions.map { session ->
            val cachedSubmission = memoryMySubmissions[session.id]
            val submission = if (cachedSubmission != null && !forceRefresh) {
                cachedSubmission
            } else {
                loadMySubmission(session.id).getOrNull() ?: cachedSubmission
            }
            SubmissionHistoryItem(session = session, submission = submission)
        }
        return Result.success(items)
    }

    fun correctionQuestions(evaluationId: Long): List<EvaluationTakeQuestion> {
        val detail = memoryDetails[evaluationId] ?: return emptyList()
        return detail.toTakeSheet()?.questions.orEmpty()
    }

    fun correctionAnswerKey(evaluationId: Long): List<Pair<EvaluationTakeQuestion, String?>> {
        val detail = memoryDetails[evaluationId] ?: return emptyList()
        return detail.option.mapNotNull { block ->
            val question = block.question ?: return@mapNotNull null
            val questionId = question.id ?: return@mapNotNull null
            val correct = block.questionOption.firstOrNull { it.valid == true }?.option
            EvaluationTakeQuestion(
                id = questionId,
                title = question.title.orEmpty(),
                point = question.point ?: 1.0,
                kind = EvaluationQuestionKind.Option,
                options = block.questionOption.mapIndexedNotNull { index, item ->
                    val label = item.option?.takeIf { it.isNotBlank() } ?: return@mapIndexedNotNull null
                    EvaluationTakeOption(id = item.id ?: (index + 1L), label = label)
                },
            ) to correct
        }
    }

    suspend fun loadMySubmission(evaluationId: Long): Result<EvaluationSubmissionDetailDto> {
        val epoch = UserDataScope.snapshot()
        val token = AuthRepository.currentSession?.accessToken?.takeIf { it.isNotBlank() }
            ?: return Result.failure(EvaluationApiException("Connectez-vous pour voir votre soumission."))
        return api.getMySubmission(token, evaluationId).onFailure { error ->
            AuthRepository.clearSessionIfAuthFailure(error)
        }.onSuccess { detail ->
            if (!UserDataScope.isCurrent(epoch)) return@onSuccess
            val key = detail.evaluationId ?: evaluationId
            memoryMySubmissions = memoryMySubmissions + (key to detail)
            if (detail.hasRecordedSubmission()) {
                markSubmitted(key)
                markCachedSessionFinished(key)
            }
        }
    }

    suspend fun loadSubmissions(evaluationId: Long): Result<List<EvaluationSubmissionSummaryDto>> {
        val token = AuthRepository.currentSession?.accessToken?.takeIf { it.isNotBlank() }
            ?: return Result.failure(EvaluationApiException("Connectez-vous pour voir les copies."))
        return api.listSubmissions(token, evaluationId)
    }

    suspend fun createEvaluation(dao: EvaluationDAO): Result<EvaluationSession> {
        val epoch = UserDataScope.snapshot()
        val token = AuthRepository.currentSession?.accessToken?.takeIf { it.isNotBlank() }
            ?: return Result.failure(EvaluationApiException("Connectez-vous pour creer une evaluation."))
        val request = dao.toCreateRequest(
            startDateApi = toApiDate(dao.startDate),
            endDateApi = toApiDate(dao.endDate),
        )
        return api.createEvaluation(token, request).mapCatching { dto ->
            dto.id?.let { memoryDetails = memoryDetails + (it to dto) }
            val created = dto.toSession(
                canAnswer = false,
                alreadySubmitted = false,
                unlocked = true,
                fromMine = true,
            ) ?: dao.toLocalSession(cachedSessions().size)
            created.copy(
                publicationScope = dao.publicationScope ?: created.publicationScope,
                audienceMode = dao.audienceMode ?: created.audienceMode,
                accessCode = dao.accessCode ?: created.accessCode,
                classroomId = dao.classroomId ?: created.classroomId,
                requiresCode = dao.audienceMode?.contains("CODE", ignoreCase = true) == true || created.requiresCode,
                isPrivate = dao.publicationScope?.contains("PRIV", ignoreCase = true) == true || created.isPrivate,
                unlocked = true,
                typeEvaluationId = dao.typeEvaluationId ?: created.typeEvaluationId,
                typeEvaluationName = dao.typeEvaluation ?: created.typeEvaluationName,
            )
        }.onSuccess { session ->
            if (!UserDataScope.isCurrent(epoch)) return@onSuccess
            val current = cachedSessions().toMutableList()
            if (current.none { it.id == session.id }) {
                current.add(0, session)
            }
            memoryMineIds = memoryMineIds + session.id
            memorySessions = current
            persistCache(current, epoch.userId)
        }
    }

    fun activeAttemptEvaluationId(): Long? {
        val userId = AuthRepository.currentSession?.profile?.userId ?: return null
        val raw = store.getString(activeAttemptKey(userId)) ?: return null
        val id = raw.toLongOrNull() ?: return null
        if (loadSubmittedIds().contains(id)) {
            clearAttempt(id)
            return null
        }
        return id
    }

    fun loadAttemptProgress(evaluationId: Long): EvaluationAttemptProgress? {
        val userId = AuthRepository.currentSession?.profile?.userId ?: return null
        val raw = store.getString(attemptKey(userId, evaluationId)) ?: return null
        return runCatching {
            json.decodeFromString(EvaluationAttemptProgress.serializer(), raw)
        }.getOrNull()
    }

    fun beginAttempt(evaluationId: Long, questionCount: Int, durationMinutes: Long = 0) {
        val userId = AuthRepository.currentSession?.profile?.userId ?: return
        store.putString(activeAttemptKey(userId), evaluationId.toString())
        val existing = loadAttemptProgress(evaluationId)
        val startedAt = existing?.startedAtEpochMs?.takeIf { it > 0L } ?: nowEpochMs()
        val duration = resolveCompteurMinutes(existing?.durationMinutes, durationMinutes)
        if (existing == null) {
            saveAttemptProgress(
                EvaluationAttemptProgress(
                    evaluationId = evaluationId,
                    questionCount = questionCount,
                    durationMinutes = duration,
                    startedAtEpochMs = startedAt,
                )
            )
            return
        }
        val needsUpdate = existing.startedAtEpochMs == null ||
            existing.startedAtEpochMs <= 0L ||
            (existing.durationMinutes <= 0L && duration > 0L) ||
            (existing.questionCount <= 0 && questionCount > 0)
        if (needsUpdate) {
            saveAttemptProgress(
                existing.copy(
                    questionCount = existing.questionCount.takeIf { it > 0 } ?: questionCount,
                    durationMinutes = duration,
                    startedAtEpochMs = startedAt,
                )
            )
        }
    }

    fun saveAttemptProgress(progress: EvaluationAttemptProgress) {
        val userId = AuthRepository.currentSession?.profile?.userId ?: return
        store.putString(activeAttemptKey(userId), progress.evaluationId.toString())
        store.putString(
            attemptKey(userId, progress.evaluationId),
            json.encodeToString(EvaluationAttemptProgress.serializer(), progress),
        )
        applyAttemptToCachedSession(progress)
    }

    fun clearAttempt(evaluationId: Long) {
        val userId = AuthRepository.currentSession?.profile?.userId ?: return
        store.remove(attemptKey(userId, evaluationId))
        val active = store.getString(activeAttemptKey(userId))?.toLongOrNull()
        if (active == null || active == evaluationId) {
            store.remove(activeAttemptKey(userId))
        }
    }

    private fun applyAttemptProgress(session: EvaluationSession): EvaluationSession {
        if (session.alreadySubmitted) return session
        val attempt = loadAttemptProgress(session.id) ?: return session
        val total = session.questionCount.coerceAtLeast(attempt.questionCount)
        val answered = attempt.answeredCount.coerceAtMost(total)
        if (answered <= 0) return session
        return session.copy(
            status = emy.partners.lawapp.domain.models.EvaluationStatus.InProgress,
            progress = if (total > 0) answered.toFloat() / total else session.progress,
            completedQuestions = answered,
        )
    }

    private fun applyAttemptToCachedSession(progress: EvaluationAttemptProgress) {
        val current = cachedSessions().toMutableList()
        val index = current.indexOfFirst { it.id == progress.evaluationId }
        if (index < 0) return
        current[index] = applyAttemptProgress(current[index])
        memorySessions = current
        persistCache(current)
    }

    private fun activeAttemptKey(userId: Long): String = KEY_ACTIVE_ATTEMPT_PREFIX + userId

    private fun attemptKey(userId: Long, evaluationId: Long): String =
        KEY_ATTEMPT_PREFIX + userId + "_e" + evaluationId

    private suspend fun discoverSubmittedIds(
        token: String,
        candidateIds: Set<Long>,
        epoch: UserSessionEpoch = UserDataScope.snapshot(),
    ): Set<Long> {
        val known = loadSubmittedIds().toMutableSet()
        cachedSessions().forEach { session ->
            if (session.alreadySubmitted || session.status == EvaluationStatus.Completed) {
                known.add(session.id)
            }
        }
        memoryMySubmissions.forEach { (id, detail) ->
            if (detail.hasRecordedSubmission()) known.add(id)
        }
        val unknown = candidateIds.filter { it !in known }
        if (unknown.isEmpty()) return known
        val found = coroutineScope {
            unknown.chunked(8).flatMap { batch ->
                batch.map { id ->
                    async {
                        val submission = api.getMySubmission(token, id).getOrNull()
                        if (submission?.hasRecordedSubmission() == true) id to submission else null
                    }
                }.awaitAll()
            }.filterNotNull()
        }
        if (!UserDataScope.isCurrent(epoch)) return known
        found.forEach { (id, submission) ->
            memoryMySubmissions = memoryMySubmissions + (id to submission)
            markSubmitted(id)
        }
        return known + found.map { it.first }
    }

    private fun EvaluationSession.markedFinished(): EvaluationSession = copy(
        alreadySubmitted = true,
        canAnswer = false,
        status = EvaluationStatus.Completed,
        domain = "Terminee",
        progress = 1f,
        completedQuestions = questionCount.coerceAtLeast(completedQuestions),
    )

    private fun replaceCachedSession(session: EvaluationSession) {
        val current = cachedSessions().toMutableList()
        val index = current.indexOfFirst { it.id == session.id }
        if (index >= 0) current[index] = session else current.add(0, session)
        memorySessions = current
        persistCache(current)
    }

    private fun markCachedSessionFinished(id: Long) {
        val current = cachedSession(id) ?: return
        if (current.alreadySubmitted && current.status == EvaluationStatus.Completed) return
        replaceCachedSession(current.markedFinished())
        memoryForMeIds = memoryForMeIds - id
    }

    private fun markSubmitted(id: Long) {
        val userId = AuthRepository.currentSession?.profile?.userId ?: return
        val ids = loadSubmittedIds().toMutableSet()
        ids.add(id)
        store.putString(
            submittedKey(userId),
            json.encodeToString(SubmittedStore.serializer(), SubmittedStore(ids = ids.toList())),
        )
    }

    private fun loadSubmittedIds(): Set<Long> {
        val userId = AuthRepository.currentSession?.profile?.userId ?: return emptySet()
        val raw = store.getString(submittedKey(userId)) ?: return emptySet()
        return runCatching {
            json.decodeFromString(SubmittedStore.serializer(), raw).ids.toSet()
        }.getOrDefault(emptySet())
    }

    private fun submittedKey(userId: Long): String = KEY_SUBMITTED_PREFIX + userId

    private fun markUnlocked(id: Long) {
        val userId = AuthRepository.currentSession?.profile?.userId ?: return
        val ids = loadUnlockedIds().toMutableSet()
        ids.add(id)
        store.putString(
            unlockedKey(userId),
            json.encodeToString(SubmittedStore.serializer(), SubmittedStore(ids = ids.toList())),
        )
    }

    private fun loadUnlockedIds(): Set<Long> {
        val userId = AuthRepository.currentSession?.profile?.userId ?: return emptySet()
        val raw = store.getString(unlockedKey(userId)) ?: return emptySet()
        return runCatching {
            json.decodeFromString(SubmittedStore.serializer(), raw).ids.toSet()
        }.getOrDefault(emptySet())
    }

    private fun unlockedKey(userId: Long): String = KEY_UNLOCKED_PREFIX + userId

    private fun fallbackCompteurMinutes(id: Long): Long =
        resolveCompteurMinutes(
            memoryDetails[id]?.compteur,
            cachedSession(id)?.compteurMinutes,
        )

    private fun persistCache(items: List<EvaluationSession>, userId: Long? = UserDataScope.currentUserId()) {
        val key = UserDataScope.diskKey(KEY_EVAL_CACHE, userId) ?: return
        store.putString(
            key,
            json.encodeToString(EvaluationCache.serializer(), EvaluationCache(items = items.map { it.toCacheItem() })),
        )
    }

    private fun loadCache(): List<EvaluationSession> {
        val key = UserDataScope.diskKey(KEY_EVAL_CACHE) ?: return emptyList()
        val raw = store.getString(key) ?: return emptyList()
        return runCatching {
            json.decodeFromString(EvaluationCache.serializer(), raw).items.map { it.toSession() }
        }.getOrDefault(emptyList())
    }
}

@Serializable
private data class SubmittedStore(
    val ids: List<Long> = emptyList(),
)

@Serializable
private data class EvaluationCache(
    val items: List<EvaluationCacheItem> = emptyList(),
)

@Serializable
private data class EvaluationCacheItem(
    val id: Long,
    val title: String,
    val domain: String,
    val description: String,
    val completed: Boolean,
    val progress: Float,
    val score: Int? = null,
    val questionCount: Int,
    val completedQuestions: Int,
    val duration: String,
    val updatedAt: String,
    val level: String,
    val canAnswer: Boolean = true,
    val alreadySubmitted: Boolean = false,
    val startDate: String? = null,
    val endDate: String? = null,
    val compteurMinutes: Long? = null,
    val publicationScope: String? = null,
    val audienceMode: String? = null,
    val accessCode: String? = null,
    val classroomId: Long? = null,
    val requiresCode: Boolean = false,
    val unlocked: Boolean = true,
    val isPrivate: Boolean = false,
    val academicPathRequired: Boolean = false,
    val fromForMe: Boolean = false,
    val fromMine: Boolean = false,
    val typeEvaluationId: Long? = null,
    val typeEvaluationName: String? = null,
)

private fun EvaluationSession.toCacheItem() = EvaluationCacheItem(
    id = id,
    title = title,
    domain = domain,
    description = description,
    completed = status == emy.partners.lawapp.domain.models.EvaluationStatus.Completed,
    progress = progress,
    score = score,
    questionCount = questionCount,
    completedQuestions = completedQuestions,
    duration = duration,
    updatedAt = updatedAt,
    level = level,
    canAnswer = canAnswer,
    alreadySubmitted = alreadySubmitted,
    startDate = startDate,
    endDate = endDate,
    compteurMinutes = compteurMinutes,
    publicationScope = publicationScope,
    audienceMode = audienceMode,
    accessCode = accessCode,
    classroomId = classroomId,
    requiresCode = requiresCode,
    unlocked = unlocked,
    isPrivate = isPrivate,
    academicPathRequired = academicPathRequired,
    fromForMe = fromForMe,
    fromMine = fromMine,
    typeEvaluationId = typeEvaluationId,
    typeEvaluationName = typeEvaluationName,
)

private fun EvaluationCacheItem.toSession() = EvaluationSession(
    id = id,
    title = title,
    domain = domain,
    description = description,
    status = if (completed || alreadySubmitted) {
        emy.partners.lawapp.domain.models.EvaluationStatus.Completed
    } else {
        emy.partners.lawapp.domain.models.EvaluationStatus.InProgress
    },
    progress = progress,
    score = score,
    questionCount = questionCount,
    completedQuestions = completedQuestions,
    duration = duration,
    updatedAt = updatedAt,
    level = level,
    canAnswer = canAnswer && !alreadySubmitted && (!requiresCode || unlocked),
    alreadySubmitted = alreadySubmitted,
    startDate = startDate,
    endDate = endDate,
    compteurMinutes = compteurMinutes,
    publicationScope = publicationScope,
    audienceMode = audienceMode,
    accessCode = accessCode,
    classroomId = classroomId,
    requiresCode = requiresCode,
    unlocked = unlocked,
    isPrivate = isPrivate,
    academicPathRequired = academicPathRequired,
    fromForMe = fromForMe,
    fromMine = fromMine,
    typeEvaluationId = typeEvaluationId,
    typeEvaluationName = typeEvaluationName,
)
