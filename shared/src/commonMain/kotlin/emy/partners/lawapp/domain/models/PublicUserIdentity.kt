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
