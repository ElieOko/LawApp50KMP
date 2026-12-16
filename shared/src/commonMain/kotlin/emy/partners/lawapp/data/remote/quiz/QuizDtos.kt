package emy.partners.lawapp.data.remote.quiz

import emy.partners.lawapp.data.remote.extractArray
import emy.partners.lawapp.data.remote.extractObject
import emy.partners.lawapp.data.remote.sanitizeServerText
import emy.partners.lawapp.data.remote.sanitizeServerTextOrEmpty
import emy.partners.lawapp.domain.models.QuizQuestion
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNames
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.longOrNull

@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class QuizNotionTypeDto(
    val id: Long? = null,
    val code: String? = null,
    val label: String? = null,
    val description: String? = null,
    @JsonNames("isActive")
    val active: Boolean? = null,
)

@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class QuizSummaryDto(
    val id: Long? = null,
    @JsonNames("titre")
    val title: String? = null,
    val description: String? = null,
    val userId: Long? = null,
    val notionTypeId: Long? = null,
    val notionType: QuizNotionTypeDto? = null,
    @JsonNames("isActive")
    val active: Boolean? = null,
)

@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class QuizOptionDto(
    val id: Long? = null,
    val option: String? = null,
    @JsonNames("isValid", "valid", "goal", "isGoal")
    val valid: Boolean? = null,
)

@Serializable
data class QuizQuestionDto(
    val id: Long? = null,
    val title: String? = null,
    val point: Double? = null,
    val options: List<QuizOptionDto> = emptyList(),
)

@Serializable
data class QuizLevelDto(
    val id: Long? = null,
    val title: String? = null,
    val levelOrder: Int? = null,
    val questions: List<QuizQuestionDto> = emptyList(),
)

@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class QuizDetailDto(
    val id: Long? = null,
    @JsonNames("titre")
    val title: String? = null,
    val description: String? = null,
    val userId: Long? = null,
    val notionTypeId: Long? = null,
    val notionType: QuizNotionTypeDto? = null,
    val levels: List<QuizLevelDto> = emptyList(),
    @JsonNames("isActive")
    val active: Boolean? = null,
)

@Serializable
data class QuizOptionRequestDto(
    val option: String,
    val goal: Boolean = false,
)

@Serializable
data class QuizQuestionRequestDto(
    val title: String,
    val point: Double = 1.0,
    val options: List<QuizOptionRequestDto>,
)

@Serializable
data class QuizLevelRequestDto(
    val title: String,
    val levelOrder: Int,
    val questions: List<QuizQuestionRequestDto>,
)

@Serializable
data class QuizCreateRequest(
    val title: String,
    val description: String? = null,
    val notionTypeId: Long,
    val levels: List<QuizLevelRequestDto>,
)

@Serializable
data class QuizNotionTypeRequest(
    val code: String,
    val label: String,
    val description: String? = null,
)

@Serializable
data class QuizProgressUpdateRequest(
    val levelOrder: Int,
    val score: Double,
)

@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class QuizUserProgressItemDto(
    val quizId: Long? = null,
    val quizTitle: String? = null,
    val notionTypeId: Long? = null,
    val highestCompletedLevelOrder: Int? = null,
    val totalLevels: Int? = null,
    val score: Double? = null,
    val progressPercent: Double? = null,
    @JsonNames("isCompleted")
    val completed: Boolean? = null,
)

@Serializable
data class QuizNotionTypeProgressDto(
    val notionType: QuizNotionTypeDto? = null,
    val totalQuizzes: Int? = null,
    val completedQuizzes: Int? = null,
    val totalLevels: Int? = null,
    val completedLevels: Int? = null,
    val totalScore: Double? = null,
    val progressPercent: Double? = null,
    val quizzes: List<QuizUserProgressItemDto> = emptyList(),
)

@Serializable
data class QuizUserProgressOverviewDto(
    val userId: Long? = null,
    val notionTypes: List<QuizNotionTypeProgressDto> = emptyList(),
)

data class QuizSummary(
    val id: Long,
    val title: String,
    val description: String,
    val notionTypeId: Long?,
    val notionTypeLabel: String,
    val totalLevels: Int = 0,
    val highestCompletedLevelOrder: Int = 0,
    val progressPercent: Float = 0f,
    val score: Double? = null,
    val completed: Boolean = false,
)

fun matchesQuizQuery(quiz: QuizSummary, query: String): Boolean {
    val needle = query.trim().lowercase()
    if (needle.isEmpty()) return true
    val haystack = listOf(
        quiz.title,
        quiz.description,
        quiz.notionTypeLabel,
    ).joinToString(" ").lowercase()
    return haystack.contains(needle)
}

data class QuizPlayContent(
    val id: Long,
    val title: String,
    val description: String,
    val notionTypeLabel: String,
    val levels: List<QuizPlayLevel>,
)

data class QuizPlayLevel(
    val id: Long,
    val title: String,
    val levelOrder: Int,
    val questions: List<QuizQuestion>,
)

fun QuizSummaryDto.toSummary(
    progress: QuizUserProgressItemDto? = null,
): QuizSummary? {
    val quizId = id ?: return null
    val resolvedTitle = title?.takeIf { it.isNotBlank() } ?: "Quiz"
    val label = notionType?.label?.takeIf { it.isNotBlank() }
        ?: notionType?.code?.takeIf { it.isNotBlank() }
        ?: "Quiz"
    return QuizSummary(
        id = quizId,
        title = resolvedTitle.sanitizeServerText(),
        description = description.sanitizeServerTextOrEmpty(),
        notionTypeId = notionTypeId ?: notionType?.id,
        notionTypeLabel = label.sanitizeServerText(),
        totalLevels = progress?.totalLevels ?: 0,
        highestCompletedLevelOrder = progress?.highestCompletedLevelOrder ?: 0,
        progressPercent = ((progress?.progressPercent ?: 0.0) / 100.0).toFloat().coerceIn(0f, 1f),
        score = progress?.score,
        completed = progress?.completed == true,
    )
}

fun QuizDetailDto.toPlayContent(): QuizPlayContent? {
    val quizId = id ?: return null
    val resolvedTitle = title?.takeIf { it.isNotBlank() } ?: "Quiz"
    val label = (notionType?.label?.takeIf { it.isNotBlank() }
        ?: notionType?.code?.takeIf { it.isNotBlank() }
        ?: "Quiz").sanitizeServerText()
    val playLevels = levels
        .sortedBy { it.levelOrder ?: Int.MAX_VALUE }
        .mapIndexed { index, level ->
            QuizPlayLevel(
                id = level.id ?: (index + 1).toLong(),
                title = level.title?.takeIf { it.isNotBlank() }?.sanitizeServerText()
                    ?: "Niveau ${level.levelOrder ?: (index + 1)}",
                levelOrder = level.levelOrder ?: (index + 1),
                questions = level.questions.mapIndexedNotNull { questionIndex, question ->
                    question.toQuizQuestion(
                        fallbackId = questionIndex + 1L,
                        category = label,
                    )
                },
            )
        }
        .filter { it.questions.isNotEmpty() }
    return QuizPlayContent(
        id = quizId,
        title = resolvedTitle.sanitizeServerText(),
        description = description.sanitizeServerTextOrEmpty(),
        notionTypeLabel = label,
        levels = playLevels,
    )
}

fun QuizQuestionDto.toQuizQuestion(
    fallbackId: Long,
    category: String,
): QuizQuestion? {
    val questionTitle = title?.takeIf { it.isNotBlank() } ?: return null
    val labels = options.mapNotNull { it.option?.takeIf { option -> option.isNotBlank() }?.sanitizeServerText() }
    if (labels.isEmpty()) return null
    val correctIndex = options.indexOfFirst { it.valid == true }
        .takeIf { it >= 0 }
        ?: 0
    return QuizQuestion(
        id = id ?: fallbackId,
        title = questionTitle.sanitizeServerText(),
        category = category,
        options = labels,
        correctIndex = correctIndex,
        explanation = "",
    )
}

fun QuizUserProgressOverviewDto.progressByQuizId(): Map<Long, QuizUserProgressItemDto> =
    notionTypes
        .asSequence()
        .flatMap { it.quizzes.asSequence() }
        .mapNotNull { item -> item.quizId?.let { it to item } }
        .toMap()

internal fun decodeQuizSummaryList(json: Json, body: String): List<QuizSummaryDto> =
    json.extractArray(body, "quizzes", "quiz", "data", "content", "items")
        .mapNotNull { element ->
            runCatching { json.decodeFromJsonElement(QuizSummaryDto.serializer(), element) }.getOrNull()
                ?: (element as? JsonObject)?.toQuizSummaryDto()
        }

internal fun decodeQuizDetailBody(json: Json, body: String): QuizDetailDto {
    val obj = json.extractObject(body, "quiz", "data", "content")
        ?: throw QuizApiException("Reponse quiz invalide")
    return runCatching { json.decodeFromJsonElement(QuizDetailDto.serializer(), obj) }.getOrNull()
        ?: throw QuizApiException("Reponse quiz invalide")
}

internal fun decodeQuizProgression(json: Json, body: String): QuizUserProgressOverviewDto {
    json.extractObject(body, "progression", "data", "overview")?.let { obj ->
        runCatching { json.decodeFromJsonElement(QuizUserProgressOverviewDto.serializer(), obj) }
            .getOrNull()
            ?.let { return it }
    }
    return runCatching {
        json.decodeFromString(QuizUserProgressOverviewDto.serializer(), body)
    }.getOrElse {
        throw QuizApiException("Reponse progression invalide")
    }
}

internal fun decodeQuizNotionTypes(json: Json, body: String): List<QuizNotionTypeDto> =
    json.extractArray(body, "notionTypes", "types", "data", "content", "items")
        .mapNotNull { element ->
            runCatching { json.decodeFromJsonElement(QuizNotionTypeDto.serializer(), element) }.getOrNull()
        }

private fun JsonObject.toQuizSummaryDto(): QuizSummaryDto? {
    val id = longOrNull("id") ?: return null
    val title = stringOrNull("title") ?: stringOrNull("titre")
    val notionType = (this["notionType"] as? JsonObject)?.let { nested ->
        QuizNotionTypeDto(
            id = nested.longOrNull("id"),
            code = nested.stringOrNull("code"),
            label = nested.stringOrNull("label"),
            description = nested.stringOrNull("description"),
            active = nested.booleanOrNull("active") ?: nested.booleanOrNull("isActive"),
        )
    }
    return QuizSummaryDto(
        id = id,
        title = title,
        description = stringOrNull("description"),
        userId = longOrNull("userId"),
        notionTypeId = longOrNull("notionTypeId") ?: notionType?.id,
        notionType = notionType,
        active = booleanOrNull("active") ?: booleanOrNull("isActive"),
    )
}

private fun JsonObject.stringOrNull(key: String): String? =
    (this[key] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }

private fun JsonObject.longOrNull(key: String): Long? =
    (this[key] as? JsonPrimitive)?.longOrNull

private fun JsonObject.booleanOrNull(key: String): Boolean? =
    (this[key] as? JsonPrimitive)?.booleanOrNull
