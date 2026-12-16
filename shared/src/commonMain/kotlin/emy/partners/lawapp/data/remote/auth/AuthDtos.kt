package emy.partners.lawapp.data.remote.auth

import emy.partners.lawapp.data.remote.AppJson
import emy.partners.lawapp.data.remote.extractArray
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNames
import kotlinx.serialization.json.decodeFromJsonElement

@Serializable
data class UserAuthRequest(
    val identifiant: String,
    val password: String,
)

@Serializable
data class UserRegisterRequest(
    val email: String,
    val password: String,
    val confirmPassword: String,
    val firstName: String,
    val lastName: String,
    val city: String,
    val pseudo: String? = null,
    val phone: String? = null,
)

@Serializable
data class IdentifiantRequest(
    val identifier: String,
)

@Serializable
data class VerifyRequest(
    val identifier: String,
    val code: String,
)

@Serializable
data class PasswordResetRequest(
    val identifier: String,
    val code: String,
    val newPassword: String,
    val confirmPassword: String,
)

@Serializable
data class TokenPair(
    val accessToken: String? = null,
    val refreshToken: String? = null,
    val token: String? = null,
    @SerialName("refresh_token")
    val refreshTokenSnake: String? = null,
) {
    val resolvedAccessToken: String?
        get() = accessToken?.takeIf { it.isNotBlank() } ?: token?.takeIf { it.isNotBlank() }

    val resolvedRefreshToken: String?
        get() = refreshToken?.takeIf { it.isNotBlank() } ?: refreshTokenSnake?.takeIf { it.isNotBlank() }
}

@Serializable
data class ApiMessage(
    val message: String? = null,
)

@Serializable
data class LoginMemberPayload(
    val user: AuthUserProfile? = null,
    val profile: AuthUserProfile? = null,
)

@Serializable
data class LoginResponsePayload(
    val member: LoginMemberPayload? = null,
    val token: String? = null,
    @SerialName("refresh_token")
    val refreshToken: String? = null,
    val accessToken: String? = null,
    val message: String? = null,
)

@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class AuthUserProfile(
    val userId: Long? = null,
    val email: String? = null,
    val username: String? = null,
    val phone: String? = null,
    val city: String? = null,
    val firstName: String? = null,
    val lastName: String? = null,
    @JsonNames("isPremium")
    val premium: Boolean? = null,
    @JsonNames("isCertified")
    val certified: Boolean? = null,
    val accountId: Long? = null,
    val accountName: String? = null,
    val avatarUri: String? = null,
    @JsonNames("is_partner", "isPartner")
    val partner: Boolean? = null,
    @JsonNames("isAdmin", "admin")
    val admin: Boolean? = null,
    @JsonNames("isSuperAdmin", "superAdmin")
    val superAdmin: Boolean? = null,
    val images: String? = null,
    val image: String? = null,
) {
    val displayName: String
        get() {
            val full = listOfNotNull(firstName?.takeIf { it.isNotBlank() }, lastName?.takeIf { it.isNotBlank() })
                .joinToString(" ")
            return when {
                full.isNotBlank() -> full
                !username.isNullOrBlank() -> username.trimStart('@')
                !email.isNullOrBlank() -> email
                else -> "Utilisateur LawApp"
            }
        }

    val displayHandle: String
        get() = when {
            !username.isNullOrBlank() -> if (username.startsWith("@")) username else "@$username"
            !email.isNullOrBlank() -> email
            else -> "@lawapp_member"
        }

    val fullName: String
        get() = listOfNotNull(
            firstName?.takeIf { it.isNotBlank() },
            lastName?.takeIf { it.isNotBlank() },
        ).joinToString(" ").ifBlank { displayName }

    val hasAccountType: Boolean
        get() = accountId != null || accountNameTokens().isNotEmpty()

    val accountTypeLabel: String
        get() {
            val labels = accountNameTokens().map { token -> formatAccountTypeToken(token) }
            return labels.joinToString(" · ").ifBlank { "—" }
        }

    val isStudent: Boolean
        get() = accountNameTokens().any { token ->
            token.equals("student", ignoreCase = true) ||
                token.equals("etudiant", ignoreCase = true) ||
                token.equals("étudiant", ignoreCase = true)
        }

    val isTeacher: Boolean
        get() = accountNameTokens().any { token ->
            token.equals("teacher", ignoreCase = true) ||
                token.equals("enseignant", ignoreCase = true)
        }

    val isProfessional: Boolean
        get() = accountNameTokens().any { token ->
            token.equals("professional", ignoreCase = true) ||
                token.equals("professionnel", ignoreCase = true)
        }

    fun accountNameTokens(): List<String> = accountNameTokens(accountName)

    val isPartner: Boolean
        get() = partner == true

    val isAdmin: Boolean
        get() = admin == true

    val isSuperAdmin: Boolean
        get() = superAdmin == true

    val canPublishContent: Boolean
        get() = isPartner || isAdmin

    val canCreateQuizzes: Boolean
        get() = isAdmin || isTeacher

    val resolvedAvatarUri: String?
        get() = avatarUri?.takeIf { it.isNotBlank() }
            ?: images?.takeIf { it.isNotBlank() }
            ?: image?.takeIf { it.isNotBlank() }
}

@Serializable
data class TypeAccountDto(
    val typeAccountId: Long? = null,
    val name: String? = null,
)

@Serializable
data class SelectableAccountDto(
    val id: Long,
    val name: String,
    val typeAccount: TypeAccountDto? = null,
) {
    val displayLabel: String
        get() = when (name.lowercase()) {
            "student", "etudiant", "étudiant" -> "Etudiant"
            "teacher", "enseignant" -> "Enseignant"
            "professional", "professionnel" -> "Professionnel"
            else -> name.replaceFirstChar { it.uppercase() }
        }

    val isClaimableServiceAccount: Boolean
        get() = when (name.lowercase()) {
            "student", "etudiant", "étudiant",
            "teacher", "enseignant",
            "professional", "professionnel",
            -> true
            else -> false
        }
}

internal fun accountNameTokens(raw: String?): List<String> =
    raw.orEmpty()
        .split(',', '|', ';')
        .map { it.trim() }
        .filter { it.isNotBlank() }

internal fun formatAccountTypeToken(token: String): String =
    when (token.lowercase()) {
        "student", "etudiant", "étudiant" -> "Etudiant"
        "teacher", "enseignant" -> "Enseignant"
        "professional", "professionnel" -> "Professionnel"
        "defined" -> "Defini"
        else -> token.replaceFirstChar { it.uppercase() }
    }

internal fun parseSelectableAccounts(
    bodyText: String,
    json: Json = AppJson,
): List<SelectableAccountDto> {
    return json.extractArray(bodyText, "accounts", "data", "content", "items")
        .mapNotNull { element ->
            runCatching {
                json.decodeFromJsonElement(SelectableAccountDto.serializer(), element)
            }.getOrNull()
        }
        .filter { it.id > 0L && it.name.isNotBlank() }
}

@Serializable
data class SelectAccountRequest(
    val userId: Long,
    val accountId: Long,
)

@Serializable
data class SelectedAccountLocal(
    val userId: Long,
    val accountId: Long,
    val accountName: String,
)

@Serializable
data class UserRequestChange(
    val email: String,
    val pseudo: String,
    val phone: String,
    val city: String,
    val firstName: String,
    val lastName: String,
)

@Serializable
data class AuthSession(
    val accessToken: String,
    val refreshToken: String? = null,
    val profile: AuthUserProfile? = null,
    val rawResponse: String = "",
)
