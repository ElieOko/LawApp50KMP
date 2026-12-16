package emy.partners.lawapp.presentation.ui

const val UnspecifiedValue = "—"

fun formatScoreValue(score: Int?): String =
    if (score == null) UnspecifiedValue else "$score\u00A0%"

fun formatSubmissionScore(scoreQcm: Double?, totalScore: Double?): String? {
    val qcm = scoreQcm?.let(::formatScorePoints)
    val total = totalScore?.let(::formatScorePoints)
    return when {
        qcm != null && total != null && qcm != total -> "$qcm / $total"
        total != null -> total
        qcm != null -> qcm
        else -> null
    }
}

private fun formatScorePoints(value: Double): String {
    val rounded = kotlin.math.round(value * 10.0) / 10.0
    return if (rounded % 1.0 == 0.0) rounded.toInt().toString() else rounded.toString()
}

fun quizScorePercent(correct: Int, total: Int): Int {
    if (total <= 0) return 0
    return ((correct * 100) / total).coerceIn(0, 100)
}

fun formatQuestionProgress(completed: Int, total: Int): String? {
    if (total <= 0) return null
    return "$completed/$total"
}

fun joinMeta(vararg parts: String?): String =
    parts.filterNot { it.isNullOrBlank() }.joinToString(" \u00B7 ")

fun profileCompletionPercent(
    values: List<String?>,
    extraCompleted: Int = 0,
    extraTotal: Int = 0,
): Int {
    val filled = values.count { !it.isNullOrBlank() } + extraCompleted
    val total = values.size + extraTotal
    if (total <= 0) return 0
    return ((filled * 100) / total).coerceIn(0, 100)
}
