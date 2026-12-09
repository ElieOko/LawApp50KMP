package emy.partners.lawapp.data.remote

/**
 * Normalise les textes renvoyés par le serveur : entités HTML et apostrophes cassées
 * du type « l;histoire » → « l’histoire ».
 */
fun String.sanitizeServerText(): String {
    if (isEmpty()) return this
    var text = this
    HTML_ENTITIES.forEach { (entity, replacement) ->
        if (text.contains(entity, ignoreCase = true)) {
            text = text.replace(entity, replacement, ignoreCase = true)
        }
    }
    text = BROKEN_APOSTROPHE.replace(text) { match ->
        "${match.groupValues[1]}\u2019${match.groupValues[2]}"
    }
    return text
}

fun String?.sanitizeServerTextOrEmpty(): String = this?.sanitizeServerText().orEmpty()

private val BROKEN_APOSTROPHE = Regex("(\\p{L});(\\p{L})")

private val HTML_ENTITIES = listOf(
    "&apos;" to "\u2019",
    "&#39;" to "\u2019",
    "&#x27;" to "\u2019",
    "&rsquo;" to "\u2019",
    "&lsquo;" to "\u2019",
    "&#8217;" to "\u2019",
    "&#8216;" to "\u2019",
    "&quot;" to "\"",
    "&amp;" to "&",
    "&lt;" to "<",
    "&gt;" to ">",
    "&nbsp;" to " ",
)
