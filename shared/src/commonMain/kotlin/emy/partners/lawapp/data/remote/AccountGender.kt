package emy.partners.lawapp.data.remote

fun normalizeAccountGender(value: String?): String? {
    val raw = value?.trim()?.takeIf { it.isNotBlank() } ?: return null
    return when {
        isMaleGenderLabel(raw) -> "M"
        isFemaleGenderLabel(raw) -> "F"
        else -> null
    }
}

fun isMaleGenderLabel(value: String): Boolean =
    value.equals("M", ignoreCase = true) ||
        value.equals("Masculin", ignoreCase = true) ||
        value.equals("Male", ignoreCase = true)

fun isFemaleGenderLabel(value: String): Boolean =
    value.equals("F", ignoreCase = true) ||
        value.equals("Feminin", ignoreCase = true) ||
        value.equals("Féminin", ignoreCase = true) ||
        value.equals("Female", ignoreCase = true)
