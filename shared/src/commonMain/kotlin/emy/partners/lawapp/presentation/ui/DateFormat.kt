package emy.partners.lawapp.presentation.ui

import kotlinx.datetime.LocalDate
import kotlinx.datetime.number

private val FrenchMonthAbbrevs = listOf(
    "janv.",
    "févr.",
    "mars",
    "avr.",
    "mai",
    "juin",
    "juil.",
    "août",
    "sept.",
    "oct.",
    "nov.",
    "déc.",
)

fun parseIsoLocalDate(raw: String?): LocalDate? {
    val value = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    val datePart = value.take(10)
    return runCatching { LocalDate.parse(datePart) }.getOrNull()
}

fun formatLocalDateShort(raw: String?): String? {
    val date = parseIsoLocalDate(raw) ?: return null
    val month = FrenchMonthAbbrevs.getOrNull(date.monthNumber - 1) ?: return null
    return "${date.dayOfMonth} $month"
}

private val EnglishMonthAbbrevs = listOf(
    "Jan.",
    "Feb.",
    "Mar.",
    "Apr.",
    "May",
    "June",
    "July",
    "Aug.",
    "Sept.",
    "Oct.",
    "Nov.",
    "Dec.",
)

/** Jour, mois abrégé selon la langue de l’app, et année. Ex. « 5 sept. 2026 ». */
fun formatLocalDateWithYear(raw: String?, english: Boolean = false): String? {
    val date = parseIsoLocalDate(raw) ?: return null
    val months = if (english) EnglishMonthAbbrevs else FrenchMonthAbbrevs
    val month = months.getOrNull(date.monthNumber - 1) ?: return null
    return "${date.dayOfMonth} $month ${date.year}"
}

fun formatDateRange(start: String?, end: String?): String? {
    val startLabel = formatLocalDateShort(start)
    val endLabel = formatLocalDateShort(end)
    return when {
        startLabel != null && endLabel != null -> "$startLabel – $endLabel"
        endLabel != null -> endLabel
        startLabel != null -> startLabel
        else -> null
    }
}
