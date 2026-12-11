package emy.partners.lawapp.presentation.ui

const val UnspecifiedValue = "—"

fun formatScoreValue(score: Int?): String =
    if (score == null) UnspecifiedValue else "$score\u00A0%"

fun formatSubmissionScore(scoreQcm: Double?, totalScore: Double?): String? {
    val score = totalScore ?: scoreQcm ?: return null
    return "${score.toInt()}\u00A0%"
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
