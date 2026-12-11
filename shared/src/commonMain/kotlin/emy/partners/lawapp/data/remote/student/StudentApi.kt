package emy.partners.lawapp.data.remote.student

import emy.partners.lawapp.data.local.LocalStore
import emy.partners.lawapp.data.local.createLocalStore
import emy.partners.lawapp.data.remote.ApiConfig
import emy.partners.lawapp.data.remote.auth.AuthRepository
import emy.partners.lawapp.data.remote.createHttpClient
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
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class StudentApi(
    private val client: HttpClient = createHttpClient(),
    private val json: Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        explicitNulls = false
    },
) {
    suspend fun getPromotions(): Result<List<NamedOption>> = runCatching {
        val response = client.get("/api/v1/public/promotions")
        val body = response.bodyAsText()
        if (!response.status.isSuccess()) {
            throw StudentApiException(extractMessage(body) ?: "Chargement des promotions impossible")
        }
        json.decodeFromString(PromotionsResponse.serializer(), body).promotions
            .mapNotNull { item ->
                val id = item.id ?: return@mapNotNull null
                val name = item.name?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                if (item.active == false) return@mapNotNull null
                NamedOption(id = id, name = name)
            }
    }

    suspend fun getEtablissements(): Result<List<NamedOption>> = runCatching {
        val response = client.get("/api/v1/public/etablissements")
        val body = response.bodyAsText()
        if (!response.status.isSuccess()) {
            throw StudentApiException(extractMessage(body) ?: "Chargement des etablissements impossible")
        }
        json.decodeFromString(EtablissementsResponse.serializer(), body).etablissements
            .mapNotNull { item ->
                val id = item.id ?: return@mapNotNull null
                val name = item.name?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                NamedOption(id = id, name = name)
            }
    }

    suspend fun getMyAcademicPath(accessToken: String): Result<AcademicPathDto> = runCatching {
        val response = client.get {
            url.takeFrom("${ApiConfig.BASE_URL}/api/v1/protected/students/me/academic-path")
            withBearerToken(accessToken)
        }
        val body = response.bodyAsText()
        if (!response.status.isSuccess()) {
            throw StudentApiException(extractMessage(body) ?: "Parcours académique indisponible")
        }
        val obj = json.extractObject(body, "path", "academicPath", "data", "content")
        val decoded = obj?.let {
            runCatching { json.decodeFromJsonElement(AcademicPathDto.serializer(), it) }.getOrNull()
        }
        decoded ?: json.decodeFromString(AcademicPathDto.serializer(), body)
    }

    suspend fun upsertMyAcademicPath(
        accessToken: String,
        request: AcademicPathRequest,
    ): Result<AcademicPathDto> = runCatching {
        val response = client.post {
            url.takeFrom("${ApiConfig.BASE_URL}/api/v1/protected/students/me/academic-path")
            withBearerToken(accessToken)
            contentType(ContentType.Application.Json)
            setBody(request)
        }
        val body = response.bodyAsText()
        if (!response.status.isSuccess()) {
            throw StudentApiException(extractMessage(body) ?: "Enregistrement du parcours impossible")
        }
        val obj = json.extractObject(body, "path", "academicPath", "data", "content")
        obj?.let {
            runCatching { json.decodeFromJsonElement(AcademicPathDto.serializer(), it) }.getOrNull()
        } ?: request.let {
            AcademicPathDto(
                etablissementId = it.etablissementId,
                facultyId = it.facultyId,
                facultyName = it.facultyName,
                promotionId = it.promotionId,
                matricule = it.matricule,
            )
        }
    }

    suspend fun createStudent(request: StudentRequest): Result<Unit> = runCatching {
        val response = client.post("/api/v1/public/students") {
            contentType(ContentType.Application.Json)
            setBody(request)
        }
        val body = response.bodyAsText()
        if (!response.status.isSuccess()) {
            throw StudentApiException(extractMessage(body) ?: "Enregistrement etudiant impossible")
        }
    }

    private fun extractMessage(bodyText: String): String? {
        if (bodyText.isBlank()) return null
        return runCatching {
            json.parseToJsonElement(bodyText).jsonObject["message"]?.jsonPrimitive?.content
        }.getOrNull()
    }
}

class StudentApiException(message: String) : Exception(message)

object StudentRepository {
    private const val KEY_STUDENT_DONE_PREFIX = "lawapp_student_profile_done_"

    private val api = StudentApi()
    private val store: LocalStore by lazy { createLocalStore() }
    private var memoryPath: AcademicPathDto? = null
    private var memoryPathUserId: Long? = null
    private var memoryPromotions: List<NamedOption> = emptyList()
    private var memoryEtablissements: List<NamedOption> = emptyList()

    fun cachedAcademicPath(): AcademicPathDto? {
        val userId = AuthRepository.currentSession?.profile?.userId
        return memoryPath.takeIf { memoryPathUserId == userId }
    }

    fun cachedPromotions(): List<NamedOption> = memoryPromotions
    fun cachedEtablissements(): List<NamedOption> = memoryEtablissements

    fun clearCache() {
        memoryPath = null
        memoryPathUserId = null
        memoryPromotions = emptyList()
        memoryEtablissements = emptyList()
    }

    fun isStudentProfileCompleted(userId: Long?): Boolean {
        if (userId == null) return false
        return store.getString(KEY_STUDENT_DONE_PREFIX + userId) == "1"
    }

    fun markStudentProfileCompleted(userId: Long) {
        store.putString(KEY_STUDENT_DONE_PREFIX + userId, "1")
    }

    suspend fun loadPromotions(): Result<List<NamedOption>> =
        api.getPromotions().onSuccess { memoryPromotions = it }

    suspend fun loadEtablissements(): Result<List<NamedOption>> =
        api.getEtablissements().onSuccess { memoryEtablissements = it }

    suspend fun loadMyAcademicPath(forceRefresh: Boolean = false): Result<AcademicPathDto> {
        val session = AuthRepository.currentSession
        val token = session?.accessToken?.takeIf { it.isNotBlank() }
            ?: return Result.failure(StudentApiException("Connectez-vous pour voir votre parcours."))
        if (!forceRefresh) {
            cachedAcademicPath()?.let { return Result.success(it) }
        }
        return api.getMyAcademicPath(token).onSuccess { path ->
            memoryPath = path
            memoryPathUserId = session.profile?.userId
        }
    }

    suspend fun saveAcademicPath(
        etablissementId: Long?,
        promotionId: Long,
        matricule: String?,
        facultyName: String? = null,
    ): Result<AcademicPathDto> {
        val token = AuthRepository.currentSession?.accessToken?.takeIf { it.isNotBlank() }
            ?: return Result.failure(StudentApiException("Connectez-vous pour enregistrer votre parcours."))
        return api.upsertMyAcademicPath(
            token,
            AcademicPathRequest(
                etablissementId = etablissementId,
                promotionId = promotionId,
                facultyName = facultyName,
                matricule = matricule?.trim()?.takeIf { it.isNotBlank() },
            ),
        )
    }

    suspend fun completeStudentProfile(
        promotionId: Long,
        etablissementId: Long?,
        matricule: String?,
        gender: String?,
    ): Result<Unit> {
        val userId = AuthRepository.currentSession?.profile?.userId
            ?: return Result.failure(StudentApiException("Connectez-vous pour completer le profil etudiant."))
        return api.createStudent(
            StudentRequest(
                userId = userId,
                promotionId = promotionId,
                etablissementId = etablissementId,
                matricule = matricule?.trim()?.takeIf { it.isNotBlank() },
                gender = normalizeGender(gender),
            )
        ).onSuccess {
            markStudentProfileCompleted(userId)
            val token = AuthRepository.currentSession?.accessToken
            if (!token.isNullOrBlank()) {
                api.upsertMyAcademicPath(
                    token,
                    AcademicPathRequest(
                        etablissementId = etablissementId,
                        promotionId = promotionId,
                        matricule = matricule?.trim()?.takeIf { it.isNotBlank() },
                    ),
                )
            }
        }
    }

    private fun normalizeGender(value: String?): String? {
        val raw = value?.trim()?.takeIf { it.isNotBlank() } ?: return null
        return when {
            raw.equals("M", ignoreCase = true) ||
                raw.equals("Masculin", ignoreCase = true) ||
                raw.equals("Male", ignoreCase = true) -> "M"
            raw.equals("F", ignoreCase = true) ||
                raw.equals("Feminin", ignoreCase = true) ||
                raw.equals("Féminin", ignoreCase = true) ||
                raw.equals("Female", ignoreCase = true) -> "F"
            else -> raw.take(1).uppercase()
        }
    }
}
