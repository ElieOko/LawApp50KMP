package emy.partners.lawapp.data.remote

import kotlin.coroutines.cancellation.CancellationException

const val USER_FACING_ERROR_FALLBACK = "Impossible de terminer cette action. Réessayez."
const val AUTH_RECONNECT_MESSAGE = "Reconnectez-vous pour continuer."

fun Throwable.toUserMessage(fallback: String = USER_FACING_ERROR_FALLBACK): String {
    if (isAuthFailure()) return AUTH_RECONNECT_MESSAGE
    return userFacingMessage(message, fallback)
}

fun userFacingMessage(raw: String?, fallback: String = USER_FACING_ERROR_FALLBACK): String {
    val text = raw?.trim().orEmpty()
    if (text.isEmpty()) return fallback
    if (isAuthErrorMessage(text)) return AUTH_RECONNECT_MESSAGE
    if (isTechnicalErrorMessage(text)) return fallback
    return text
}

fun isAuthErrorMessage(raw: String): Boolean {
    val lower = raw.trim().lowercase()
    if (lower.isEmpty()) return false
    return lower.contains("jwt") ||
        lower.contains("bearer") ||
        lower.contains("unauthorized") ||
        lower.contains("token manquant") ||
        lower.contains("missing jwt") ||
        lower.contains("invalid token") ||
        lower.contains("expired token") ||
        (lower.contains("invalid") && lower.contains("token"))
}

fun Throwable.isAuthFailure(): Boolean {
    var current: Throwable? = this
    while (current != null) {
        val text = current.message.orEmpty()
        if (isAuthErrorMessage(text)) return true
        current = current.cause
    }
    return false
}

internal inline fun <T> runCatchingExceptCancellation(block: () -> T): Result<T> =
    try {
        Result.success(block())
    } catch (error: CancellationException) {
        throw error
    } catch (error: Throwable) {
        Result.failure(error)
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
