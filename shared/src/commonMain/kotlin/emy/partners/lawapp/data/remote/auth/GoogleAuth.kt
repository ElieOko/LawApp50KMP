package emy.partners.lawapp.data.remote.auth

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

sealed interface GoogleAuthCapture {
    data class Tokens(val accessToken: String, val refreshToken: String?) : GoogleAuthCapture
    data class Failed(val message: String) : GoogleAuthCapture
    data object Cancelled : GoogleAuthCapture
    data object Missing : GoogleAuthCapture
    data object Pending : GoogleAuthCapture
}

internal const val GoogleAuthCallbackScheme = "lawapp50"

fun googleAuthCapture(
    url: String?,
    pageText: String? = null,
    cookieHeader: String? = null,
): GoogleAuthCapture {
    if (url.isNullOrBlank()) return GoogleAuthCapture.Pending
    mobileCallbackError(url)?.let { return GoogleAuthCapture.Failed(it) }
    val tokens = findAuthTokens(url, pageText, cookieHeader)
    if (tokens != null) return GoogleAuthCapture.Tokens(tokens.first, tokens.second)
    return if (isLawAppAuthFinished(url)) GoogleAuthCapture.Missing else GoogleAuthCapture.Pending
}

fun findAuthTokens(
    url: String,
    pageText: String? = null,
    cookieHeader: String? = null,
): Pair<String, String?>? {
    if (!isLawAppHost(url) && !isMobileCallback(url)) return null
    val params = queryParams(url)
    val access = firstJwt(
        params["access_token"],
        params["accessToken"],
        params["token"],
        params["jwt"],
        jwtFromCookie(cookieHeader),
        jwtFromText(pageText),
    ) ?: return null
    val refresh = firstOpaque(
        params["refresh_token"],
        params["refreshToken"],
    )
    return access to refresh
}

internal fun isLawAppHost(url: String): Boolean {
    val host = url.substringAfter("://", "")
        .substringBefore("/")
        .substringBefore(":")
        .lowercase()
    return host == "backend.lawapp50.com"
}

internal fun isMobileCallback(url: String): Boolean {
    if (!url.startsWith("$GoogleAuthCallbackScheme://", ignoreCase = true)) return false
    val path = url.substringAfter("://").substringBefore("?").substringBefore("#")
    return path == "oauth/callback" || path.startsWith("oauth/callback/")
}

internal fun mobileCallbackError(url: String): String? {
    if (!isMobileCallback(url)) return null
    val error = queryParams(url)["error"]?.takeIf { it.isNotBlank() } ?: return null
    return if (error == "email_missing") {
        "Google n’a pas fourni d’adresse e-mail."
    } else {
        "Connexion Google impossible ($error)."
    }
}

internal fun isLawAppAuthFinished(url: String): Boolean {
    if (isMobileCallback(url)) return true
    if (!isLawAppHost(url)) return false
    val path = url.substringAfter("://").substringAfter("/", missingDelimiterValue = "").substringBefore("?").substringBefore("#")
    if (path.isEmpty() || path == "/") return true
    if (path.startsWith("api/auth/google")) return false
    if (path.startsWith("oauth2/")) return false
    if (path.startsWith("login/oauth2/")) return false
    return !path.contains("accounts.google")
}

private fun queryParams(url: String): Map<String, String> {
    val chunks = buildList {
        if (url.contains("?")) add(url.substringAfter("?").substringBefore("#"))
        if (url.contains("#")) add(url.substringAfter("#"))
    }
    if (chunks.isEmpty()) return emptyMap()
    return chunks.joinToString("&").split("&").mapNotNull { part ->
        if (part.isBlank()) return@mapNotNull null
        val key = decodeQuery(part.substringBefore("="))
        val value = decodeQuery(part.substringAfter("=", ""))
        if (key.isBlank() || value.isBlank()) null else key to value
    }.toMap()
}

private fun decodeQuery(value: String): String {
    val plus = value.replace('+', ' ')
    val out = StringBuilder()
    var index = 0
    while (index < plus.length) {
        if (plus[index] == '%' && index + 2 < plus.length) {
            val code = plus.substring(index + 1, index + 3).toIntOrNull(16)
            if (code != null) {
                out.append(code.toChar())
                index += 3
                continue
            }
        }
        out.append(plus[index])
        index += 1
    }
    return out.toString()
}

private fun firstJwt(vararg values: String?): String? =
    values.firstOrNull { it != null && isJwt(it) }

private fun firstOpaque(vararg values: String?): String? =
    values.firstOrNull { !it.isNullOrBlank() }

private fun isJwt(value: String): Boolean {
    val parts = value.split('.')
    return parts.size == 3 && parts.all { it.isNotBlank() }
}

private fun jwtFromCookie(header: String?): String? {
    if (header.isNullOrBlank()) return null
    return header.split(';').firstNotNullOfOrNull { part ->
        val value = part.trim().substringAfter("=", "")
        value.takeIf { isJwt(it) }
    }
}

private fun jwtFromText(text: String?): String? {
    if (text.isNullOrBlank() || !text.contains("token", ignoreCase = true)) return null
    val patterns = listOf(
        "\"access_token\"\\s*:\\s*\"([^\"]+)\"",
        "\"accessToken\"\\s*:\\s*\"([^\"]+)\"",
        "\"token\"\\s*:\\s*\"([^\"]+)\"",
        "\"jwt\"\\s*:\\s*\"([^\"]+)\"",
    )
    return patterns.firstNotNullOfOrNull { pattern ->
        Regex(pattern).find(text)?.groupValues?.getOrNull(1)?.takeIf { isJwt(it) }
    }
}

fun unwrapJsString(raw: String?): String {
    if (raw.isNullOrBlank() || raw == "null") return ""
    val trimmed = raw.trim()
    val unquoted = if (trimmed.length >= 2 && trimmed.first() == '"' && trimmed.last() == '"') {
        trimmed.substring(1, trimmed.length - 1)
    } else {
        trimmed
    }
    return unquoted
        .replace("\\n", "\n")
        .replace("\\r", "")
        .replace("\\\"", "\"")
        .replace("\\\\", "\\")
}

@Composable
expect fun GoogleAuthSession(
    url: String,
    modifier: Modifier = Modifier,
    onCapture: (GoogleAuthCapture) -> Unit,
)
