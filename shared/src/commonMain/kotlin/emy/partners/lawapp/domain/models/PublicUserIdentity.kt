package emy.partners.lawapp.domain.models

internal const val PUBLIC_USER_CODE_MIN = 5000
internal const val PUBLIC_USER_CODE_SPAN = 5000

/**
 * Front-only public tag, stable for a given account id.
 * Maps any userId into 5000..9999, e.g. id 5 -> loap_user_5726.
 */
fun publicUserCode(userId: Long?): Int {
    val id = userId?.takeIf { it > 0L } ?: 1L
    val mixed = id * 137L + 41L
    val offset = mixed.mod(PUBLIC_USER_CODE_SPAN.toLong()).toInt()
    return PUBLIC_USER_CODE_MIN + offset
}

fun publicUserTag(userId: Long?): String = "loap_user_${publicUserCode(userId)}"

fun publicAuthorLabel(
    username: String?,
    firstName: String?,
    lastName: String?,
    userId: Long?,
): String {
    val pseudo = username?.trim()?.trimStart('@')?.takeIf { it.isNotBlank() }
    if (pseudo != null) return pseudo
    val fullName = listOfNotNull(
        firstName?.trim()?.takeIf { it.isNotBlank() },
        lastName?.trim()?.takeIf { it.isNotBlank() },
    ).joinToString(" ")
    if (fullName.isNotBlank()) return fullName
    return publicUserTag(userId)
}
