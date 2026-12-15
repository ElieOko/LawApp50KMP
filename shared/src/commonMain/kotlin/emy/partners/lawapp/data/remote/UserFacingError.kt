package emy.partners.lawapp.data.remote

const val USER_FACING_ERROR_FALLBACK = "Impossible de terminer cette action. Réessayez."

fun Throwable.toUserMessage(fallback: String = USER_FACING_ERROR_FALLBACK): String =
    userFacingMessage(message, fallback)

fun userFacingMessage(raw: String?, fallback: String = USER_FACING_ERROR_FALLBACK): String {
    val text = raw?.trim().orEmpty()
    if (text.isEmpty() || isTechnicalErrorMessage(text)) return fallback
    return text
}

fun isTechnicalErrorMessage(raw: String): Boolean {
    val text = raw.trim()
    if (text.isEmpty()) return true
    val lower = text.lowercase()
    val markers = listOf(
        "/api/",
        "/v1/",
        "/protected",
        "/unprotected",
        "/private/",
        "/public/",
        "jwt",
        "bearer",
        "exception",
        "stacktrace",
        "http",
        "method not allowed",
        "unauthorized",
        "forbidden",
        "internal server",
        "not found",
        "bad request",
        "unsupported",
        "content-type",
        "null pointer",
        "socket",
        "ssl",
        "handshake",
        "ktor",
        "okhttp",
        "serialize",
        "unexpected end",
        "status:",
        "timestamp",
        " · /",
    )
    if (markers.any { lower.contains(it) }) return true
    if (Regex("""\(\d{3}\)""").containsMatchIn(text)) return true
    if (Regex("""\b(40[0-9]|50[0-9])\b""").containsMatchIn(text)) return true
    if (text.startsWith("{") || text.startsWith("[")) return true
    if (text.contains("java.") || text.contains("kotlin.")) return true
    return false
}
