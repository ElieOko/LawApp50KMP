package emy.partners.lawapp.data.remote.auth

import emy.partners.lawapp.data.local.LocalStore
import emy.partners.lawapp.data.local.createLocalStore
import emy.partners.lawapp.data.remote.ApiConfig
import emy.partners.lawapp.data.remote.createHttpClient
import io.ktor.client.HttpClient
import io.ktor.client.request.delete
import io.ktor.client.request.forms.formData
import io.ktor.client.request.forms.submitFormWithBinaryData
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import io.ktor.http.takeFrom
import kotlinx.serialization.builtins.ListSerializer
import emy.partners.lawapp.data.remote.AppJson
import emy.partners.lawapp.data.remote.isAuthFailure
import emy.partners.lawapp.data.remote.notification.NotificationRepository
import emy.partners.lawapp.data.remote.sanitizeApiMessage
import emy.partners.lawapp.data.remote.withBearerToken
import emy.partners.lawapp.data.remote.withMultipartBearerToken
import emy.partners.lawapp.data.session.UserDataScope
import emy.partners.lawapp.data.session.resetUserScopedMemories
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

class AuthApi(
    private val client: HttpClient = createHttpClient(),
    private val json: Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        explicitNulls = false
    },
) {
    suspend fun sessionFromTokens(accessToken: String, refreshToken: String? = null): Result<AuthSession> {
        return runCatching {
            val token = accessToken.trim()
            if (token.isBlank()) {
                throw AuthApiException("Jeton Google manquant")
            }
            enrichSession(
                AuthSession(
                    accessToken = token,
                    refreshToken = refreshToken?.takeIf { it.isNotBlank() },
                )
            )
        }
    }

    suspend fun login(identifiant: String, password: String): Result<AuthSession> {
        return runCatching {
            val response = client.post("/auth/login") {
                contentType(ContentType.Application.Json)
                setBody(UserAuthRequest(identifiant = identifiant.trim(), password = password))
            }
            val bodyText = response.bodyAsText()
            if (!response.status.isSuccess()) {
                throw AuthApiException(extractMessage(bodyText) ?: "Connexion impossible (${response.status.value})")
            }
            val session = parseSession(bodyText, fallbackIdentifiant = identifiant.trim())
            enrichSession(session)
        }
    }

    suspend fun register(request: UserRegisterRequest): Result<AuthSession> {
        return runCatching {
            val response = client.post("/auth/register") {
                contentType(ContentType.Application.Json)
                setBody(request)
            }
            val bodyText = response.bodyAsText()
            if (!response.status.isSuccess()) {
                throw AuthApiException(extractMessage(bodyText) ?: "Inscription impossible (${response.status.value})")
            }
            parseSessionOrEmpty(
                bodyText = bodyText,
                fallbackProfile = AuthUserProfile(
                    email = request.email,
                    username = request.pseudo,
                    phone = request.phone,
                    city = request.city,
                    firstName = request.firstName,
                    lastName = request.lastName,
                )
            )
        }
    }

    suspend fun validateOtp(identifier: String, code: String): Result<AuthSession> {
        return runCatching {
            val response = client.post("/api/v1/public/otp/validate") {
                contentType(ContentType.Application.Json)
                setBody(
                    VerifyRequest(
                        identifier = identifier.trim(),
                        code = code.trim(),
                    )
                )
            }
            val bodyText = response.bodyAsText()
            if (!response.status.isSuccess()) {
                throw AuthApiException(extractMessage(bodyText) ?: "Code OTP invalide (${response.status.value})")
            }
            val session = parseSessionOrEmpty(
                bodyText = bodyText,
                fallbackProfile = AuthUserProfile(
                    email = identifier.trim().takeIf { it.contains("@") },
                    username = identifier.trim().takeUnless { it.contains("@") },
                )
            )
            if (session.accessToken.isNotBlank()) {
                enrichSession(session)
            } else {
                session
            }
        }
    }

    suspend fun generateOtp(identifier: String): Result<Unit> {
        return runCatching {
            val response = client.post("/api/v1/public/otp/generate") {
                contentType(ContentType.Application.Json)
                setBody(IdentifiantRequest(identifier = identifier.trim()))
            }
            val bodyText = response.bodyAsText()
            if (!response.status.isSuccess()) {
                throw AuthApiException(extractMessage(bodyText) ?: "Renvoi du code impossible (${response.status.value})")
            }
        }
    }

    suspend fun forgotPassword(identifier: String): Result<Unit> {
        return postAuthMessage("/auth/password/forgot", IdentifiantRequest(identifier.trim())) {
            "Envoi du code impossible (${it})"
        }
    }

    suspend fun verifyPasswordReset(identifier: String, code: String): Result<Unit> {
        return postAuthMessage(
            "/auth/password/verify",
            VerifyRequest(identifier = identifier.trim(), code = code.trim()),
        ) {
            "Code invalide (${it})"
        }
    }

    suspend fun resetPassword(
        identifier: String,
        code: String,
        newPassword: String,
        confirmPassword: String,
    ): Result<Unit> {
        return postAuthMessage(
            "/auth/password/reset",
            PasswordResetRequest(
                identifier = identifier.trim(),
                code = code.trim(),
                newPassword = newPassword,
                confirmPassword = confirmPassword,
            ),
        ) {
            "Réinitialisation impossible (${it})"
        }
    }

    private suspend inline fun <reified T : Any> postAuthMessage(
        path: String,
        body: T,
        crossinline failure: (Int) -> String,
    ): Result<Unit> {
        return runCatching {
            val response = client.post(path) {
                contentType(ContentType.Application.Json)
                setBody(body)
            }
            val bodyText = response.bodyAsText()
            if (!response.status.isSuccess()) {
                throw AuthApiException(extractMessage(bodyText) ?: failure(response.status.value))
            }
        }
    }

    suspend fun fetchMyProfile(accessToken: String): Result<AuthUserProfile> {
        return fetchMeSnapshot(accessToken).map { it.profile }
    }

    internal suspend fun fetchMeSnapshot(accessToken: String): Result<MeSnapshot> {
        return runCatching {
            val response = client.get {
                url.takeFrom("${ApiConfig.BASE_URL}/api/v1/protected/me")
                withBearerToken(accessToken)
            }
            val bodyText = response.bodyAsText()
            if (!response.status.isSuccess()) {
                throw AuthApiException(
                    extractMessage(bodyText) ?: "Profil indisponible (${response.status.value})"
                )
            }
            val profile = parseAuthUserProfile(bodyText, json)
                ?: throw AuthApiException("Reponse profil invalide")
            MeSnapshot(
                profile = profile,
                partnerRequest = parsePartnerRequest(bodyText, json),
            )
        }
    }

    suspend fun fetchPartnerRequest(accessToken: String): Result<PartnerRequestDto?> {
        return runCatching {
            val response = client.get {
                url.takeFrom("${ApiConfig.BASE_URL}/api/v1/protected/me/partner-request")
                withBearerToken(accessToken)
            }
            val bodyText = response.bodyAsText()
            if (!response.status.isSuccess()) {
                throw AuthApiException(
                    extractMessage(bodyText)
                        ?: "Demande de partenariat indisponible (${response.status.value})"
                )
            }
            parsePartnerRequest(bodyText, json)
        }
    }

    suspend fun submitPartnerRequest(
        accessToken: String,
        message: String?,
    ): Result<PartnerRequestDto> {
        return runCatching {
            val response = client.post {
                url.takeFrom("${ApiConfig.BASE_URL}/api/v1/protected/me/partner-request")
                withBearerToken(accessToken)
                contentType(ContentType.Application.Json)
                setBody(
                    PartnerRequestSubmitRequest(
                        message = message?.trim()?.takeIf { it.isNotBlank() },
                    )
                )
            }
            val bodyText = response.bodyAsText()
            if (!response.status.isSuccess()) {
                throw AuthApiException(
                    extractMessage(bodyText)
                        ?: "Demande de partenariat impossible (${response.status.value})"
                )
            }
            parsePartnerRequest(bodyText, json)
                ?: throw AuthApiException("Reponse de demande de partenariat invalide")
        }
    }

    suspend fun deactivateMyAccount(accessToken: String): Result<Unit> {
        return runCatching {
            val deactivate = client.post {
                url.takeFrom("${ApiConfig.BASE_URL}/api/v1/protected/me/deactivate")
                withBearerToken(accessToken)
                contentType(ContentType.Application.Json)
            }
            if (deactivate.status.isSuccess()) return@runCatching
            val fallback = client.delete {
                url.takeFrom("${ApiConfig.BASE_URL}/api/v1/protected/users/delete/user")
                withBearerToken(accessToken)
            }
            val bodyText = fallback.bodyAsText()
            if (!fallback.status.isSuccess()) {
                throw AuthApiException(
                    extractMessage(deactivate.bodyAsText())
                        ?: extractMessage(bodyText)
                        ?: "Suppression du compte impossible (${fallback.status.value})"
                )
            }
        }
    }

    suspend fun updateMyImage(
        accessToken: String,
        fileName: String,
        mimeType: String,
        bytes: ByteArray,
    ): Result<AuthUserProfile> {
        return runCatching {
            val uploaded = uploadMyImage(accessToken, "image", fileName, mimeType, bytes)
                ?: uploadMyImage(accessToken, "file", fileName, mimeType, bytes)
                ?: throw AuthApiException("Mise a jour de la photo impossible")
            parseAuthUserProfile(uploaded, json)
                ?: parseImageUrl(uploaded)?.let { url -> AuthUserProfile(avatarUri = url, images = url, image = url) }
                ?: throw AuthApiException("Photo enregistree mais reponse illisible")
        }
    }

    private suspend fun uploadMyImage(
        accessToken: String,
        fieldName: String,
        fileName: String,
        mimeType: String,
        bytes: ByteArray,
    ): String? {
        val response = client.submitFormWithBinaryData(
            url = "${ApiConfig.BASE_URL}/api/v1/protected/me/image",
            formData = formData {
                append(
                    key = fieldName,
                    value = bytes,
                    headers = Headers.build {
                        append(HttpHeaders.ContentType, mimeType)
                        append(HttpHeaders.ContentDisposition, "filename=\"$fileName\"")
                    },
                )
            },
        ) {
            method = HttpMethod.Put
            withMultipartBearerToken(accessToken)
        }
        val bodyText = response.bodyAsText()
        if (!response.status.isSuccess()) return null
        return bodyText
    }

    private fun parseImageUrl(bodyText: String): String? {
        if (bodyText.isBlank()) return null
        val trimmed = bodyText.trim().trim('"')
        if (trimmed.startsWith("http://") || trimmed.startsWith("https://") || trimmed.startsWith("/")) {
            return trimmed
        }
        val root = runCatching { json.parseToJsonElement(bodyText).jsonObject }.getOrNull() ?: return null
        val data = root["data"]?.jsonObject
        val keys = listOf("images", "image", "avatarUri", "url", "file", "location")
        for (obj in listOfNotNull(root, data, root["user"]?.jsonObject, root["profile"]?.jsonObject)) {
            for (key in keys) {
                val value = obj.stringOrNull(key)
                if (!value.isNullOrBlank()) return value
            }
        }
        return null
    }

    suspend fun fetchUserProfile(userId: Long, accessToken: String): Result<AuthUserProfile> {
        return runCatching {
            val response = client.get {
                url.takeFrom("${ApiConfig.BASE_URL}/api/v1/protected/users/$userId")
                withBearerToken(accessToken)
            }
            val bodyText = response.bodyAsText()
            if (!response.status.isSuccess()) {
                throw AuthApiException(
                    extractMessage(bodyText)
                        ?: "Acces non autorise (${response.status.value})"
                )
            }
            parseAuthUserProfile(bodyText, json)
                ?: throw AuthApiException("Reponse profil invalide")
        }
    }

    suspend fun getSelectableAccounts(): Result<List<SelectableAccountDto>> {
        return runCatching {
            val response = client.get(ApiConfig.SELECTABLE_ACCOUNTS_PATH)
            val bodyText = response.bodyAsText()
            if (!response.status.isSuccess()) {
                throw AuthApiException(extractMessage(bodyText) ?: "Impossible de charger les types de compte")
            }
            parseSelectableAccounts(bodyText, json)
        }
    }

    suspend fun selectAccount(
        userId: Long,
        accountId: Long,
        accessToken: String,
    ): Result<SelectAccountOutcome> {
        return runCatching {
            val response = client.post {
                url.takeFrom("${ApiConfig.BASE_URL}${ApiConfig.SELECT_ACCOUNT_PATH}")
                withBearerToken(accessToken)
                contentType(ContentType.Application.Json)
                setBody(SelectAccountRequest(userId = userId, accountId = accountId))
            }
            val bodyText = response.bodyAsText()
            val message = extractMessage(bodyText).orEmpty()
            val normalized = message.lowercase()
            when {
                !response.status.isSuccess() -> {
                    throw AuthApiException(message.ifBlank { "Selection du compte impossible (${response.status.value})" })
                }
                normalized.contains("déjà sélectionné") || normalized.contains("deja selectionne") ->
                    SelectAccountOutcome.AlreadySelectedOther
                normalized.contains("déjà associé") || normalized.contains("deja associe") ->
                    SelectAccountOutcome.AlreadySelectedSame
                else -> SelectAccountOutcome.Created
            }
        }
    }

    suspend fun updateUser(userId: Long, accessToken: String, request: UserRequestChange): Result<AuthUserProfile> {
        return runCatching {
            val response = client.put {
                url.takeFrom("${ApiConfig.BASE_URL}/api/v1/protected/users/$userId")
                withBearerToken(accessToken)
                contentType(ContentType.Application.Json)
                setBody(request)
            }
            val bodyText = response.bodyAsText()
            if (!response.status.isSuccess()) {
                throw AuthApiException(
                    extractMessage(bodyText)
                        ?: "Acces non autorise (${response.status.value})"
                )
            }
            parseAuthUserProfile(bodyText, json) ?: AuthUserProfile(
                userId = userId,
                email = request.email,
                username = request.pseudo,
                phone = request.phone,
                city = request.city,
                firstName = request.firstName,
                lastName = request.lastName,
            )
        }
    }

    private suspend fun enrichSession(session: AuthSession): AuthSession {
        val jwtProfile = profileFromJwt(session.accessToken)
        var profile = mergeProfiles(session.profile, jwtProfile)

        val userId = profile?.userId ?: jwtProfile?.userId
        if (session.accessToken.isNotBlank()) {
            val meSnapshot = fetchMeSnapshot(session.accessToken).getOrNull()
            val me = meSnapshot?.profile
            if (meSnapshot != null) {
                AuthRepository.rememberPartnerRequest(meSnapshot.partnerRequest)
            }
            profile = mergeProfiles(profile, me)
            if (userId != null) {
                val remote = fetchUserProfile(userId, session.accessToken).getOrNull()
                profile = mergeProfiles(profile, remote)
                profile = mergeProfiles(profile, me)
            }
        }

        return session.copy(profile = profile)
    }

    private fun parseSession(bodyText: String, fallbackIdentifiant: String): AuthSession {
        val session = parseSessionOrEmpty(
            bodyText = bodyText,
            fallbackProfile = AuthUserProfile(
                email = fallbackIdentifiant.takeIf { it.contains("@") },
                username = fallbackIdentifiant.takeUnless { it.contains("@") },
            )
        )
        if (session.accessToken.isBlank()) {
            throw AuthApiException(extractMessage(bodyText) ?: "Reponse de connexion invalide")
        }
        return session
    }

    private fun parseSessionOrEmpty(
        bodyText: String,
        fallbackProfile: AuthUserProfile? = null,
    ): AuthSession {
        if (bodyText.isBlank()) {
            return AuthSession(accessToken = "", profile = fallbackProfile, rawResponse = bodyText)
        }

        var access: String? = null
        var refresh: String? = null
        var profile: AuthUserProfile? = null

        // Structure reelle login:
        // { member: { user: {...}, profile }, token, refresh_token, message }
        runCatching {
            val login = json.decodeFromString(LoginResponsePayload.serializer(), bodyText)
            access = login.token?.takeIf { it.isNotBlank() } ?: login.accessToken?.takeIf { it.isNotBlank() }
            refresh = login.refreshToken?.takeIf { it.isNotBlank() }
            profile = mergeProfiles(login.member?.user, login.member?.profile)
        }

        runCatching {
            val tokenPair = json.decodeFromString(TokenPair.serializer(), bodyText)
            if (access.isNullOrBlank()) access = tokenPair.resolvedAccessToken
            if (refresh.isNullOrBlank()) refresh = tokenPair.resolvedRefreshToken
        }

        runCatching {
            val root = json.parseToJsonElement(bodyText).jsonObject
            if (access.isNullOrBlank()) {
                val dataObject = root["data"]?.jsonObject
                access = root.stringOrNull("token")
                    ?: root.stringOrNull("accessToken")
                    ?: dataObject?.stringOrNull("token")
                    ?: dataObject?.stringOrNull("accessToken")
            }
            if (refresh.isNullOrBlank()) {
                val dataObject = root["data"]?.jsonObject
                refresh = root.stringOrNull("refresh_token")
                    ?: root.stringOrNull("refreshToken")
                    ?: dataObject?.stringOrNull("refresh_token")
                    ?: dataObject?.stringOrNull("refreshToken")
            }
            profile = mergeProfiles(profile, parseProfileFromRoot(root, json))
        }

        return AuthSession(
            accessToken = access.orEmpty(),
            refreshToken = refresh,
            profile = mergeProfiles(fallbackProfile, profile),
            rawResponse = bodyText,
        )
    }

    private fun profileFromJwt(accessToken: String): AuthUserProfile? =
        decodeJwtProfile(accessToken, json)

    private fun extractMessage(bodyText: String): String? {
        if (bodyText.isBlank()) return null
        val raw = runCatching {
            json.decodeFromString(ApiMessage.serializer(), bodyText).message
        }.getOrNull() ?: runCatching {
            json.parseToJsonElement(bodyText).jsonObject.stringOrNull("message")
        }.getOrNull()
        return sanitizeApiMessage(raw)
    }

}

enum class SelectAccountOutcome {
    Created,
    AlreadySelectedSame,
    AlreadySelectedOther,
}

class AuthApiException(message: String) : Exception(message)

object AuthRepository {
    private const val KEY_SESSION = "lawapp_auth_session"
    private const val KEY_PROFILE = "lawapp_auth_profile"
    private const val KEY_SELECTED_ACCOUNT_PREFIX = "lawapp_selected_account_"
    private const val KEY_PENDING_ACCOUNT_IDS = "lawapp_pending_account_ids"
    private const val KEY_PENDING_ACCOUNT_NAMES = "lawapp_pending_account_names"

    private val api = AuthApi()
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        explicitNulls = false
    }

    private val store: LocalStore by lazy { createLocalStore() }

    var currentSession: AuthSession? = null
        private set

    /** Token of the account currently bound on this device — never a previous login's cache. */
    fun liveAccessToken(): String? =
        accessTokenForScope(currentSession, UserDataScope.currentUserId())

    suspend fun fetchProfileById(userId: Long): AuthUserProfile? {
        val token = liveAccessToken() ?: return null
        return api.fetchUserProfile(userId, token).getOrNull()
    }

    private var memoryPartnerRequest: PartnerRequestDto? = null
    private var partnerRequestLoaded: Boolean = false

    fun cachedPartnerRequest(): PartnerRequestDto? = memoryPartnerRequest

    fun rememberPartnerRequest(request: PartnerRequestDto?) {
        memoryPartnerRequest = request
        partnerRequestLoaded = true
        NotificationRepository.recordPartner(request)
    }

    init {
        currentSession = loadSession()
        if (UserDataScope.bind(currentSession?.profile?.userId)) {
            resetUserScopedMemories()
        }
    }

    suspend fun login(identifiant: String, password: String): Result<AuthSession> {
        return api.login(identifiant, password).onSuccess { session ->
            persistSession(session)
            applyPendingAccountTypes()
        }
    }

    suspend fun loginWithTokens(accessToken: String, refreshToken: String? = null): Result<AuthSession> {
        return api.sessionFromTokens(accessToken, refreshToken).onSuccess { session ->
            persistSession(session)
            applyPendingAccountTypes()
        }
    }

    suspend fun register(request: UserRegisterRequest): Result<AuthSession> {
        return api.register(request).onSuccess { session ->
            // Ne pas considerer l'utilisateur connecte tant qu'il n'a pas de token.
            if (session.accessToken.isNotBlank()) {
                persistSession(session)
                applyPendingAccountTypes()
            } else {
                // Conserve le profil saisi localement en attendant OTP / login.
                session.profile?.let { persistProfileOnly(it) }
            }
        }
    }

    suspend fun validateOtp(identifier: String, code: String): Result<AuthSession> {
        return api.validateOtp(identifier, code).onSuccess { session ->
            if (session.accessToken.isNotBlank()) {
                val merged = session.copy(
                    profile = mergeProfiles(loadProfileOnly(session.profile?.userId), session.profile)
                )
                persistSession(merged)
                applyPendingAccountTypes()
            }
        }
    }

    fun rememberPendingAccountTypes(accountIds: List<Long>, accountNames: List<String> = emptyList()) {
        pendingAccountIds = accountIds.filter { it > 0L }.distinct()
        pendingAccountNames = accountNames.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        if (pendingAccountIds.isEmpty()) {
            store.remove(KEY_PENDING_ACCOUNT_IDS)
        } else {
            store.putString(KEY_PENDING_ACCOUNT_IDS, pendingAccountIds.joinToString(","))
        }
        if (pendingAccountNames.isEmpty()) {
            store.remove(KEY_PENDING_ACCOUNT_NAMES)
        } else {
            store.putString(KEY_PENDING_ACCOUNT_NAMES, pendingAccountNames.joinToString(","))
        }
    }

    suspend fun generateOtp(identifier: String): Result<Unit> {
        return api.generateOtp(identifier)
    }

    suspend fun forgotPassword(identifier: String): Result<Unit> = api.forgotPassword(identifier)

    suspend fun verifyPasswordReset(identifier: String, code: String): Result<Unit> =
        api.verifyPasswordReset(identifier, code)

    suspend fun resetPassword(
        identifier: String,
        code: String,
        newPassword: String,
        confirmPassword: String,
    ): Result<Unit> = api.resetPassword(identifier, code, newPassword, confirmPassword)

    private var memorySelectableAccounts: List<SelectableAccountDto> = emptyList()
    private var pendingAccountIds: List<Long> = emptyList()
    private var pendingAccountNames: List<String> = emptyList()

    fun cachedSelectableAccounts(): List<SelectableAccountDto> = memorySelectableAccounts

    suspend fun getSelectableAccounts(): Result<List<SelectableAccountDto>> {
        if (memorySelectableAccounts.isNotEmpty()) {
            return Result.success(memorySelectableAccounts)
        }
        return api.getSelectableAccounts().onSuccess { memorySelectableAccounts = it }
    }

    suspend fun refreshProfile(): Result<AuthSession> {
        val session = currentSession
            ?: return Result.failure(AuthApiException("Session absente"))
        val token = liveAccessToken()
            ?: return Result.failure(AuthApiException("Token manquant"))
        val meResult = api.fetchMeSnapshot(token)
        val meSnapshot = meResult.getOrNull()
        if (meSnapshot != null) {
            rememberPartnerRequest(meSnapshot.partnerRequest)
        }
        val me = meSnapshot?.profile
        val userId = me?.userId ?: session.profile?.userId
        val remote = if (userId != null) {
            api.fetchUserProfile(userId, token).getOrNull()
        } else {
            null
        }
        val combined = mergeProfiles(remote, me) ?: me ?: remote
            ?: return Result.failure(
                meResult.exceptionOrNull() ?: AuthApiException("Profil indisponible")
            )
        val mergedProfile = mergeProfiles(session.profile, combined) ?: combined
        val merged = session.copy(
            profile = mergedProfile.copy(
                avatarUri = combined.resolvedAvatarUri ?: session.profile?.avatarUri,
                partner = orPrivilege(combined.partner, session.profile?.partner),
                admin = orPrivilege(combined.admin, session.profile?.admin),
                superAdmin = orPrivilege(combined.superAdmin, session.profile?.superAdmin),
                images = combined.images ?: session.profile?.images,
                image = combined.image ?: session.profile?.image,
                accountId = session.profile?.accountId ?: combined.accountId,
                accountName = session.profile?.accountName ?: combined.accountName,
            )
        )
        persistSession(merged)
        return Result.success(merged)
    }

    suspend fun loadPartnerRequest(forceRefresh: Boolean = false): Result<PartnerRequestDto?> {
        val session = currentSession
            ?: return Result.failure(AuthApiException("Session absente"))
        val token = liveAccessToken()
            ?: return Result.failure(AuthApiException("Token manquant"))
        if (!forceRefresh && partnerRequestLoaded) {
            return Result.success(memoryPartnerRequest)
        }
        return api.fetchPartnerRequest(token).onSuccess { request ->
            rememberPartnerRequest(request)
        }
    }

    suspend fun submitPartnerRequest(message: String?): Result<PartnerRequestDto> {
        val session = currentSession
            ?: return Result.failure(AuthApiException("Session absente"))
        val token = liveAccessToken()
            ?: return Result.failure(AuthApiException("Token manquant"))
        return api.submitPartnerRequest(token, message).onSuccess { request ->
            rememberPartnerRequest(request)
        }
    }

    suspend fun updateProfile(request: UserRequestChange): Result<AuthSession> {
        val session = currentSession
            ?: return Result.failure(AuthApiException("Session absente"))
        val userId = session.profile?.userId
            ?: return Result.failure(AuthApiException("Identifiant utilisateur manquant"))
        val token = liveAccessToken()
            ?: return Result.failure(AuthApiException("Token manquant"))
        return api.updateUser(userId, token, request).map { updated ->
            val merged = session.copy(
                profile = mergeProfiles(session.profile, updated)?.copy(
                    avatarUri = session.profile?.avatarUri,
                    accountId = session.profile?.accountId,
                    accountName = session.profile?.accountName,
                    email = request.email,
                    username = request.pseudo,
                    phone = request.phone,
                    city = request.city,
                    firstName = request.firstName,
                    lastName = request.lastName,
                )
            )
            persistSession(merged)
            merged
        }
    }

    fun updateAvatarUri(uri: String): AuthSession? {
        val session = currentSession ?: return null
        val profile = (session.profile ?: AuthUserProfile()).copy(avatarUri = uri)
        val updated = session.copy(profile = profile)
        persistSession(updated)
        return updated
    }

    suspend fun updateProfileImage(
        fileName: String,
        mimeType: String?,
        fileUri: String,
    ): Result<AuthSession> {
        val session = currentSession
            ?: return Result.failure(AuthApiException("Session absente"))
        val token = liveAccessToken()
            ?: return Result.failure(AuthApiException("Token manquant"))
        val bytes = emy.partners.lawapp.data.remote.contenu.readUriBytes(fileUri)
        if (bytes == null || bytes.isEmpty()) {
            return Result.failure(AuthApiException("Impossible de lire la photo selectionnee."))
        }
        val local = updateAvatarUri(fileUri) ?: session
        val mime = mimeType?.takeIf { it.isNotBlank() } ?: "image/jpeg"
        val name = fileName.ifBlank { "avatar.jpg" }
        return api.updateMyImage(token, name, mime, bytes).map { remote ->
            val merged = local.copy(
                profile = mergeProfiles(local.profile, remote)?.copy(
                    avatarUri = remote.resolvedAvatarUri ?: local.profile?.avatarUri,
                    images = remote.images ?: remote.resolvedAvatarUri,
                    image = remote.image ?: remote.resolvedAvatarUri,
                )
            )
            persistSession(merged)
            merged
        }
    }

    suspend fun deactivateAccount(): Result<Unit> {
        val session = currentSession
            ?: return Result.failure(AuthApiException("Session absente"))
        val token = liveAccessToken()
            ?: return Result.failure(AuthApiException("Token manquant"))
        return api.deactivateMyAccount(token).onSuccess {
            clearSession()
        }
    }

    suspend fun selectAccountType(account: SelectableAccountDto): Result<AuthSession> =
        selectAccountTypes(listOf(account))

    suspend fun selectAccountTypes(accounts: List<SelectableAccountDto>): Result<AuthSession> {
        val session = currentSession
            ?: return Result.failure(AuthApiException("Connectez-vous pour choisir un type de compte"))
        val userId = session.profile?.userId
            ?: return Result.failure(AuthApiException("Identifiant utilisateur manquant"))
        val token = liveAccessToken()
            ?: return Result.failure(AuthApiException("Token manquant"))
        val unique = accounts.filter { it.id > 0L }.distinctBy { it.id }
        if (unique.isEmpty()) {
            return Result.failure(AuthApiException("Choisissez au moins un type de compte"))
        }

        val accepted = mutableListOf<SelectedAccountLocal>()
        var lastError: Throwable? = null
        for (account in unique) {
            api.selectAccount(
                userId = userId,
                accountId = account.id,
                accessToken = token,
            ).fold(
                onSuccess = {
                    accepted += SelectedAccountLocal(
                        userId = userId,
                        accountId = account.id,
                        accountName = account.name,
                    )
                },
                onFailure = { lastError = it },
            )
        }
        if (accepted.isEmpty()) {
            return Result.failure(lastError ?: AuthApiException("Selection du compte impossible"))
        }
        return Result.success(applySelectedAccounts(session, accepted))
    }

    fun clearSession() {
        currentSession = null
        memoryPartnerRequest = null
        partnerRequestLoaded = false
        memorySelectableAccounts = emptyList()
        pendingAccountIds = emptyList()
        pendingAccountNames = emptyList()
        store.remove(KEY_SESSION)
        store.remove(KEY_PROFILE)
        store.remove(KEY_PENDING_ACCOUNT_IDS)
        store.remove(KEY_PENDING_ACCOUNT_NAMES)
        if (UserDataScope.bind(null)) {
            resetUserScopedMemories()
        }
    }

    fun clearSessionIfAuthFailure(error: Throwable) {
        if (currentSession == null) return
        if (error.isAuthFailure()) {
            clearSession()
        }
    }

    private suspend fun applyPendingAccountTypes() {
        val ids = loadPendingAccountIds()
        val names = loadPendingAccountNames()
        if (ids.isEmpty() && names.isEmpty()) return
        val session = currentSession ?: return
        if (session.accessToken.isBlank()) return
        val loaded = getSelectableAccounts().getOrNull().orEmpty()
        val accounts = loaded.filter { account ->
            account.id in ids || names.any { name ->
                name.equals(account.name, ignoreCase = true) ||
                    name.equals(account.displayLabel, ignoreCase = true)
            }
        }.distinctBy { it.id }
        if (accounts.isEmpty()) return
        selectAccountTypes(accounts).onSuccess { rememberPendingAccountTypes(emptyList()) }
    }

    private fun loadPendingAccountIds(): List<Long> {
        if (pendingAccountIds.isNotEmpty()) return pendingAccountIds
        return store.getString(KEY_PENDING_ACCOUNT_IDS)
            ?.split(',')
            ?.mapNotNull { it.trim().toLongOrNull() }
            ?.filter { it > 0L }
            .orEmpty()
    }

    private fun loadPendingAccountNames(): List<String> {
        if (pendingAccountNames.isNotEmpty()) return pendingAccountNames
        return store.getString(KEY_PENDING_ACCOUNT_NAMES)
            ?.split(',')
            ?.map { it.trim() }
            ?.filter { it.isNotBlank() }
            .orEmpty()
    }

    private fun applySelectedAccounts(
        session: AuthSession,
        selected: List<SelectedAccountLocal>,
    ): AuthSession {
        val userId = selected.firstOrNull()?.userId ?: session.profile?.userId ?: return session
        val merged = (loadSelectedAccounts(userId) + selected)
            .filter { it.accountId > 0L || it.accountName.isNotBlank() }
            .distinctBy { if (it.accountId > 0L) it.accountId else it.accountName.lowercase() }
        persistSelectedAccounts(userId, merged)
        val profile = (session.profile ?: AuthUserProfile(userId = userId)).copy(
            accountId = merged.firstOrNull { it.accountId > 0L }?.accountId,
            accountName = merged.map { it.accountName }.distinct().joinToString(","),
        )
        val updated = session.copy(profile = profile)
        persistSession(updated)
        return updated
    }

    private fun persistSession(session: AuthSession) {
        val previousUserId = currentSession?.profile?.userId
        val previous = loadProfileOnly(session.profile?.userId)?.takeIf { saved ->
            profileEligibleForMerge(saved, session.profile)
        }
        var mergedProfile = mergeProfiles(previous, session.profile)
        val userId = mergedProfile?.userId
        if (userId != null) {
            val selected = loadSelectedAccounts(userId)
            if (selected.isNotEmpty()) {
                mergedProfile = (mergedProfile ?: AuthUserProfile(userId = userId)).copy(
                    accountId = selected.firstOrNull { it.accountId > 0L }?.accountId,
                    accountName = selected.map { it.accountName }.distinct().joinToString(","),
                )
            }
        }
        val toStore = session.copy(profile = mergedProfile)
        val nextUserId = toStore.profile?.userId
        if (previousUserId != nextUserId) {
            if (UserDataScope.bind(nextUserId)) {
                resetUserScopedMemories()
            }
        }
        currentSession = toStore
        store.putString(KEY_SESSION, json.encodeToString(AuthSession.serializer(), toStore))
        mergedProfile?.let { persistProfileOnly(it) }
    }

    private fun persistProfileOnly(profile: AuthUserProfile) {
        val encoded = json.encodeToString(AuthUserProfile.serializer(), profile)
        store.putString(KEY_PROFILE, encoded)
        profile.userId?.let { store.putString(profileDiskKey(it), encoded) }
    }

    private fun loadProfileOnly(userId: Long? = null): AuthUserProfile? {
        val raw = userId?.let { store.getString(profileDiskKey(it)) }
            ?: store.getString(KEY_PROFILE)
            ?: return null
        return runCatching {
            json.decodeFromString(AuthUserProfile.serializer(), raw)
        }.getOrNull()
    }

    private fun profileDiskKey(userId: Long): String = "${KEY_PROFILE}_u$userId"

    private fun persistSelectedAccounts(userId: Long, selected: List<SelectedAccountLocal>) {
        store.putString(
            KEY_SELECTED_ACCOUNT_PREFIX + userId,
            json.encodeToString(ListSerializer(SelectedAccountLocal.serializer()), selected),
        )
    }

    private fun loadSelectedAccounts(userId: Long): List<SelectedAccountLocal> {
        val raw = store.getString(KEY_SELECTED_ACCOUNT_PREFIX + userId) ?: return emptyList()
        runCatching {
            json.decodeFromString(ListSerializer(SelectedAccountLocal.serializer()), raw)
        }.getOrNull()?.let { return it }
        return runCatching {
            listOf(json.decodeFromString(SelectedAccountLocal.serializer(), raw))
        }.getOrNull().orEmpty()
    }

    private fun loadSession(): AuthSession? {
        val raw = store.getString(KEY_SESSION) ?: return null
        return runCatching {
            val session = json.decodeFromString(AuthSession.serializer(), raw)
            val saved = loadProfileOnly(session.profile?.userId)?.takeIf {
                profileEligibleForMerge(it, session.profile)
            }
            var profile = mergeProfiles(saved, session.profile)
            profile = mergeProfiles(profile, decodeJwtProfile(session.accessToken, json))
            val userId = profile?.userId
            if (userId != null) {
                val selected = loadSelectedAccounts(userId)
                if (selected.isNotEmpty()) {
                    profile = (profile ?: AuthUserProfile(userId = userId)).copy(
                        accountId = selected.firstOrNull { it.accountId > 0L }?.accountId,
                        accountName = selected.map { it.accountName }.distinct().joinToString(","),
                    )
                }
            }
            session.copy(profile = profile)
        }.getOrNull()
    }
}

internal fun parseAuthUserProfile(
    bodyText: String,
    json: Json = AppJson,
): AuthUserProfile? {
    if (bodyText.isBlank()) return null
    val nested = runCatching {
        parseProfileFromRoot(json.parseToJsonElement(bodyText).jsonObject, json)
    }.getOrNull()?.takeUnless { it.isEmpty() }
    if (nested != null) return nested
    return runCatching {
        json.decodeFromString(AuthUserProfile.serializer(), bodyText).takeUnless { it.isEmpty() }
    }.getOrNull()
}

internal fun parseProfileFromRoot(
    root: JsonObject,
    json: Json = AppJson,
): AuthUserProfile? {
    val dataObject = root["data"]?.jsonObject
    val memberObject = root["member"]?.jsonObject
    val candidates = listOfNotNull(
        memberObject?.get("user")?.jsonObject,
        memberObject?.get("profile")?.jsonObject,
        root["user"]?.jsonObject,
        root["profile"]?.jsonObject,
        dataObject?.get("user")?.jsonObject,
        dataObject?.get("profile")?.jsonObject,
        dataObject?.get("member")?.jsonObject?.get("user")?.jsonObject,
        dataObject,
        root.takeIf { it.containsKey("email") || it.containsKey("username") || it.containsKey("userId") },
    )
    for (candidate in candidates) {
        val decoded = runCatching {
            json.decodeFromJsonElement(AuthUserProfile.serializer(), candidate)
        }.getOrNull()
        if (decoded != null && !decoded.isEmpty()) return decoded
        val mapped = mapProfileObject(candidate)
        if (mapped != null && !mapped.isEmpty()) return mapped
    }
    return null
}

private fun mapProfileObject(obj: JsonObject): AuthUserProfile? {
    val profile = AuthUserProfile(
        userId = obj.longOrNull("userId") ?: obj.longOrNull("id"),
        email = obj.stringOrNull("email"),
        username = obj.stringOrNull("username") ?: obj.stringOrNull("pseudo"),
        phone = obj.stringOrNull("phone") ?: obj.stringOrNull("telephone"),
        city = obj.stringOrNull("city") ?: obj.stringOrNull("ville"),
        firstName = obj.stringOrNull("firstName") ?: obj.stringOrNull("nom"),
        lastName = obj.stringOrNull("lastName") ?: obj.stringOrNull("prenom"),
        premium = obj.booleanOrNull("isPremium") ?: obj.booleanOrNull("premium"),
        certified = obj.booleanOrNull("isCertified") ?: obj.booleanOrNull("certified"),
        avatarUri = obj.stringOrNull("avatarUri")
            ?: obj.stringOrNull("images")
            ?: obj.stringOrNull("image")
            ?: obj.stringOrNull("avatar"),
        partner = obj.booleanOrNull("is_partner")
            ?: obj.booleanOrNull("isPartner")
            ?: obj.booleanOrNull("partner"),
        admin = obj.booleanOrNull("isAdmin") ?: obj.booleanOrNull("admin"),
        superAdmin = obj.booleanOrNull("isSuperAdmin") ?: obj.booleanOrNull("superAdmin"),
        images = obj.stringOrNull("images"),
        image = obj.stringOrNull("image"),
        accountId = obj.longOrNull("accountId")
            ?: runCatching { obj["account"]?.jsonObject?.longOrNull("id") }.getOrNull(),
        accountName = obj.stringOrNull("accountName")
            ?: runCatching { obj["account"]?.jsonObject?.stringOrNull("name") }.getOrNull(),
    )
    return profile.takeUnless { it.isEmpty() }
}

@OptIn(ExperimentalEncodingApi::class)
internal fun decodeJwtProfile(accessToken: String, json: Json = AppJson): AuthUserProfile? {
    val parts = accessToken.split(".")
    if (parts.size < 2) return null
    return runCatching {
        val payload = parts[1]
            .replace('-', '+')
            .replace('_', '/')
            .let { value ->
                val padding = (4 - value.length % 4) % 4
                value + "=".repeat(padding)
            }
        val decoded = Base64.decode(payload).decodeToString()
        val obj = json.parseToJsonElement(decoded).jsonObject
        val sub = obj.stringOrNull("sub")
        val privileges = jwtPrivilegeFlags(obj)
        AuthUserProfile(
            userId = obj.longOrNull("userId")
                ?: obj.longOrNull("id")
                ?: sub?.toLongOrNull()
                ?: sub?.toLongOrNull(radix = 16),
            email = obj.stringOrNull("email"),
            username = obj.stringOrNull("username") ?: obj.stringOrNull("pseudo"),
            phone = obj.stringOrNull("phone"),
            city = obj.stringOrNull("city"),
            firstName = obj.stringOrNull("firstName"),
            lastName = obj.stringOrNull("lastName"),
            premium = obj.booleanOrNull("isPremium") ?: obj.booleanOrNull("premium"),
            certified = obj.booleanOrNull("isCertified") ?: obj.booleanOrNull("certified"),
            partner = obj.booleanOrNull("is_partner")
                ?: obj.booleanOrNull("isPartner")
                ?: obj.booleanOrNull("partner")
                ?: privileges.partner,
            admin = obj.booleanOrNull("isAdmin")
                ?: obj.booleanOrNull("admin")
                ?: privileges.admin,
            superAdmin = obj.booleanOrNull("isSuperAdmin")
                ?: obj.booleanOrNull("superAdmin")
                ?: privileges.superAdmin,
            avatarUri = obj.stringOrNull("avatarUri")
                ?: obj.stringOrNull("images")
                ?: obj.stringOrNull("image"),
            images = obj.stringOrNull("images"),
            image = obj.stringOrNull("image"),
        ).takeUnless { it.isEmpty() }
    }.getOrNull()
}

internal data class JwtPrivilegeFlags(
    val admin: Boolean? = null,
    val superAdmin: Boolean? = null,
    val partner: Boolean? = null,
)

internal fun jwtPrivilegeFlags(obj: JsonObject): JwtPrivilegeFlags {
    val tokens = buildList {
        addJwtPrivilegeToken(obj["role"])
        addJwtPrivilegeToken(obj["authority"])
        listOf("roles", "authorities", "auth", "scope").forEach { key ->
            addJwtPrivilegeToken(obj[key])
        }
    }.map { token ->
        token.uppercase()
            .replace("ROLE_", "")
            .replace('-', '_')
            .trim()
    }.filter { it.isNotBlank() }
    val superAdmin = tokens.any { it == "SUPER_ADMIN" || it == "SUPERADMIN" }
    val admin = superAdmin || tokens.any { it == "ADMIN" || it == "ADMINISTRATOR" }
    val partner = tokens.any { it == "PARTNER" || it == "PARTENAIRE" }
    return JwtPrivilegeFlags(
        admin = admin.takeIf { it },
        superAdmin = superAdmin.takeIf { it },
        partner = partner.takeIf { it },
    )
}

private fun MutableList<String>.addJwtPrivilegeToken(value: kotlinx.serialization.json.JsonElement?) {
    if (value == null) return
    runCatching { value.jsonArray }.getOrNull()?.forEach { element ->
        addJwtPrivilegeToken(element)
        return@forEach
    }
    val asObject = runCatching { value.jsonObject }.getOrNull()
    if (asObject != null) {
        asObject.stringOrNull("authority")?.let(::add)
        asObject.stringOrNull("role")?.let(::add)
        asObject.stringOrNull("name")?.let(::add)
        return
    }
    runCatching { value.jsonPrimitive.contentOrNull }.getOrNull()
        ?.split(' ', ',')
        ?.map { it.trim() }
        ?.filter { it.isNotBlank() }
        ?.forEach(::add)
}

internal fun profileEligibleForMerge(
    saved: AuthUserProfile,
    incoming: AuthUserProfile?,
): Boolean {
    val email = incoming?.email
    val userId = incoming?.userId
    return when {
        userId != null && saved.userId != null -> saved.userId == userId
        !email.isNullOrBlank() && !saved.email.isNullOrBlank() ->
            saved.email.equals(email, ignoreCase = true)
        else -> false
    }
}

internal fun accessTokenForScope(session: AuthSession?, scopedUserId: Long?): String? {
    val token = session?.accessToken?.takeIf { it.isNotBlank() } ?: return null
    val sessionUser = session.profile?.userId
    if (sessionUser != null && scopedUserId != null && sessionUser != scopedUserId) {
        return null
    }
    return token
}

internal fun orPrivilege(a: Boolean?, b: Boolean?): Boolean? = when {
    a == true || b == true -> true
    a == false || b == false -> false
    else -> null
}

internal fun mergeProfiles(
    base: AuthUserProfile?,
    overlay: AuthUserProfile?,
): AuthUserProfile? {
    if (base == null) return overlay
    if (overlay == null) return base
    return AuthUserProfile(
        userId = overlay.userId ?: base.userId,
        email = overlay.email?.takeIf { it.isNotBlank() } ?: base.email,
        username = overlay.username?.takeIf { it.isNotBlank() } ?: base.username,
        phone = overlay.phone?.takeIf { it.isNotBlank() } ?: base.phone,
        city = overlay.city?.takeIf { it.isNotBlank() } ?: base.city,
        firstName = overlay.firstName?.takeIf { it.isNotBlank() } ?: base.firstName,
        lastName = overlay.lastName?.takeIf { it.isNotBlank() } ?: base.lastName,
        premium = overlay.premium ?: base.premium,
        certified = overlay.certified ?: base.certified,
        accountId = overlay.accountId ?: base.accountId,
        accountName = overlay.accountName?.takeIf { it.isNotBlank() } ?: base.accountName,
        avatarUri = overlay.resolvedAvatarUri ?: base.resolvedAvatarUri,
        partner = orPrivilege(overlay.partner, base.partner),
        admin = orPrivilege(overlay.admin, base.admin),
        superAdmin = orPrivilege(overlay.superAdmin, base.superAdmin),
        images = overlay.images?.takeIf { it.isNotBlank() } ?: base.images,
        image = overlay.image?.takeIf { it.isNotBlank() } ?: base.image,
    )
}

private fun AuthUserProfile.isEmpty(): Boolean =
    userId == null &&
        email.isNullOrBlank() &&
        username.isNullOrBlank() &&
        phone.isNullOrBlank() &&
        city.isNullOrBlank() &&
        firstName.isNullOrBlank() &&
        lastName.isNullOrBlank() &&
        premium == null &&
        certified == null &&
        accountId == null &&
        accountName.isNullOrBlank() &&
        avatarUri.isNullOrBlank() &&
        partner == null &&
        admin == null &&
        superAdmin == null &&
        images.isNullOrBlank() &&
        image.isNullOrBlank()

private fun JsonObject.stringOrNull(key: String): String? =
    this[key]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }

private fun JsonObject.longOrNull(key: String): Long? {
    val primitive = this[key]?.jsonPrimitive ?: return null
    return primitive.longOrNull ?: primitive.contentOrNull?.toLongOrNull()
}

private fun JsonObject.booleanOrNull(key: String): Boolean? {
    val primitive = this[key]?.jsonPrimitive ?: return null
    return primitive.booleanOrNull ?: primitive.contentOrNull?.toBooleanStrictOrNull()
}
