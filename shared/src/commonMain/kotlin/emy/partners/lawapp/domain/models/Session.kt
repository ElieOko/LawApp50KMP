package emy.partners.lawapp.domain.models

data class EvaluationSession(
    val id: Long,
    val title: String,
    val domain: String,
    val description: String,
    val status: EvaluationStatus,
    val progress: Float,
    val score: Int?,
    val questionCount: Int,
    val completedQuestions: Int,
    val duration: String,
    val updatedAt: String,
    val level: String,
    val canAnswer: Boolean = true,
    val alreadySubmitted: Boolean = false,
    val startDate: String? = null,
    val endDate: String? = null,
    val compteurMinutes: Long? = null,
    val publicationScope: String? = null,
    val audienceMode: String? = null,
    val accessCode: String? = null,
    val classroomId: Long? = null,
    val requiresCode: Boolean = false,
    val unlocked: Boolean = true,
    val isPrivate: Boolean = false,
    val academicPathRequired: Boolean = false,
    val fromForMe: Boolean = false,
    val fromMine: Boolean = false,
    val typeEvaluationId: Long? = null,
    val typeEvaluationName: String? = null,
)

enum class EvaluationStatus {
    InProgress,
    Completed
}

data class QuizQuestion(
    val id: Long,
    val title: String,
    val category: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String,
    val optionIds: List<Long> = emptyList(),
)
