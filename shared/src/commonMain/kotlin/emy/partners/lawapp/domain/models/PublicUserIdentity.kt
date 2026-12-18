package emy.partners.lawapp.domain.models

internal const val PUBLIC_USER_CODE_BASE = 10_000L

/**
 * Public handle shown in comments and feed: `user` + (10000 + account id).
 * Example: id 5 -> user10005, id 5000 -> user15000.
 */
fun publicUserCode(userId: Long?): Long = PUBLIC_USER_CODE_BASE + (userId?.takeIf { it > 0L } ?: 0L)

fun publicUserTag(userId: Long?): String = "user${publicUserCode(userId)}"

fun publicAuthorLabel(
    username: String?,
    firstName: String?,
    lastName: String?,
    userId: Long?,
): String {
    // Google accounts must not expose username, password, or civil name in comments.
    return publicUserTag(userId)
}

/** Nom civil du publieur, affiché sur le contenu publié (pas dans les commentaires). */
fun publisherFullName(
    firstName: String?,
    lastName: String?,
    fullName: String? = null,
    username: String? = null,
    userId: Long? = null,
): String {
    val civil = listOfNotNull(
        firstName?.trim()?.takeIf { it.isNotBlank() },
        lastName?.trim()?.takeIf { it.isNotBlank() },
    ).joinToString(" ")
    if (civil.isNotBlank()) return civil
    val explicit = fullName?.trim().orEmpty()
    if (explicit.isNotBlank() && !explicit.startsWith("user", ignoreCase = true)) return explicit
    val handle = username?.trim()?.removePrefix("@").orEmpty()
    if (handle.isNotBlank()) return handle
    return if (userId != null) publicUserTag(userId) else ""
}
