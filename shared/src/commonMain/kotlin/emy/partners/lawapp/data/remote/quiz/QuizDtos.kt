package emy.partners.lawapp.data.remote.quiz

import emy.partners.lawapp.data.remote.extractArray
import emy.partners.lawapp.data.remote.extractObject
import emy.partners.lawapp.data.remote.sanitizeServerText
import emy.partners.lawapp.data.remote.sanitizeServerTextOrEmpty
import emy.partners.lawapp.domain.models.QuizQuestion
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNames
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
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
    val quizTypeId: Long? = null,
    val status: String? = null,
    val progressPercent: Double? = null,
    @JsonNames("isActive")
    val active: Boolean? = null,
    @JsonNames("isCompleted")
    val completed: Boolean? = null,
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

@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class QuizOptionRequestDto(
    val option: String,
    @SerialName("isGoal")
    @JsonNames("goal", "valid", "isValid")
    val goal: Boolean = false,
)

@Serializable
data class QuizQuestionRequestDto(
    val title: String,
    val point: Double = 1.0,
    val kind: String? = null,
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
    val quizTypeId: Long? = null,
    val levels: List<QuizLevelRequestDto>,
)

@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class QuizTypeDto(
    val id: Long? = null,
    val code: String? = null,
    val label: String? = null,
    val category: String? = null,
    val description: String? = null,
    @JsonNames("isActive")
    val active: Boolean? = null,
)

@Serializable
data class QuizAnswerItemRequest(
    val questionId: Long,
    val optionId: Long? = null,
    val optionIds: List<Long>? = null,
    val text: String? = null,
)

@Serializable
data class QuizSubmitRequest(
    val levelOrder: Int? = null,
    val score: Double? = null,
    val answers: List<QuizAnswerItemRequest> = emptyList(),
)

data class QuizSubmitResult(
    val score: Double? = null,
    val progressPercent: Double? = null,
    val completed: Boolean = true,
    val passed: Boolean? = null,
    val correctCount: Int? = null,
    val totalCount: Int? = null,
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
    val answers: List<QuizAnswerItemRequest> = emptyList(),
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
    val status: String? = null,
    @JsonNames("isCompleted")
    val completed: Boolean? = null,
)

@Serializable
data class QuizNotionTypeProgressDto(
    val notionType: QuizNotionTypeDto? = null,
    val totalQuizzes: Int? = null,
    val completedQuizzes: Int? = null,
    val inProgressQuizzes: Int? = null,
    val notStartedQuizzes: Int? = null,
    val totalLevels: Int? = null,
    val completedLevels: Int? = null,
    val totalScore: Double? = null,
    val progressPercent: Double? = null,
    val quizzes: List<QuizUserProgressItemDto> = emptyList(),
    val done: List<QuizUserProgressItemDto> = emptyList(),
    val inProgress: List<QuizUserProgressItemDto> = emptyList(),
    val todo: List<QuizUserProgressItemDto> = emptyList(),
)

@Serializable
data class QuizUserProgressOverviewDto(
    val userId: Long? = null,
    val totalQuizzes: Int? = null,
    val completedQuizzes: Int? = null,
    val inProgressQuizzes: Int? = null,
    val notStartedQuizzes: Int? = null,
    val done: List<QuizUserProgressItemDto> = emptyList(),
    val inProgress: List<QuizUserProgressItemDto> = emptyList(),
    val todo: List<QuizUserProgressItemDto> = emptyList(),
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
    val inProgress: Boolean = false,
    val status: String? = null,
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
    val percent = progress?.progressPercent ?: progressPercent ?: 0.0
    val completedFlag = progress?.completed == true ||
        completed == true ||
        status.isDoneStatus() ||
        progress?.status.isDoneStatus()
    val inProgressFlag = !completedFlag && (
        status.isInProgressStatus() ||
            progress?.status.isInProgressStatus() ||
            (progress?.highestCompletedLevelOrder ?: 0) > 0 ||
            percent > 0.0
        )
    return QuizSummary(
        id = quizId,
        title = resolvedTitle.sanitizeServerText(),
        description = description.sanitizeServerTextOrEmpty(),
        notionTypeId = notionTypeId ?: notionType?.id,
        notionTypeLabel = label.sanitizeServerText(),
        totalLevels = progress?.totalLevels ?: 0,
        highestCompletedLevelOrder = progress?.highestCompletedLevelOrder ?: 0,
        progressPercent = (percent / 100.0).toFloat().coerceIn(0f, 1f),
        score = progress?.score,
        completed = completedFlag,
        inProgress = inProgressFlag,
        status = progress?.status ?: status,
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
    val kept = options.mapNotNull { option ->
        val label = option.option?.takeIf { it.isNotBlank() }?.sanitizeServerText() ?: return@mapNotNull null
        option to label
    }
    if (kept.isEmpty()) return null
    val labels = kept.map { it.second }
    val optionIds = kept.map { it.first.id ?: 0L }
    val correctIndex = kept.indexOfFirst { it.first.valid == true }
    return QuizQuestion(
        id = id ?: fallbackId,
        title = questionTitle.sanitizeServerText(),
        category = category,
        options = labels,
        correctIndex = correctIndex,
        explanation = "",
        optionIds = optionIds,
    )
}

fun QuizUserProgressOverviewDto.progressByQuizId(): Map<Long, QuizUserProgressItemDto> =
    (done + inProgress + todo + notionTypes.flatMap { type ->
        type.quizzes + type.done + type.inProgress + type.todo
    })
        .mapNotNull { item -> item.quizId?.let { it to item } }
        .toMap()

internal fun decodeQuizTypes(json: Json, body: String): List<QuizTypeDto> =
    json.extractArray(body, "quizTypes", "types", "data", "content", "items")
        .mapNotNull { element ->
            runCatching { json.decodeFromJsonElement(QuizTypeDto.serializer(), element) }.getOrNull()
        }

internal fun decodeQuizSubmitResult(json: Json, body: String): QuizSubmitResult {
    val obj = json.extractObject(body, "result", "submission", "correction", "data", "progress", "progression")
        ?: runCatching { json.parseToJsonElement(body).jsonObject }.getOrNull()
    val score = obj.doubleField("score", "progressPercent")
    val percent = obj.doubleField("progressPercent", "score")
    val correctCount = obj.intField("correctCount", "correct", "goodAnswers")
    val totalCount = obj.intField("totalCount", "total", "questionCount")
    val passed = obj.booleanField("passed", "success", "succeeded")
        ?: score?.let { it >= 50.0 }
        ?: percent?.let { it >= 50.0 }
    return QuizSubmitResult(
        score = score,
        progressPercent = percent,
        completed = obj.booleanField("completed", "isCompleted") ?: true,
        passed = passed,
        correctCount = correctCount,
        totalCount = totalCount,
    )
}

private fun String?.isDoneStatus(): Boolean {
    val value = orEmpty().trim().lowercase()
    return value in setOf("done", "completed", "complete", "fait", "termine", "terminé")
}

private fun String?.isInProgressStatus(): Boolean {
    val value = orEmpty().trim().lowercase().replace(" ", "_")
    return value in setOf("in_progress", "in-progress", "progress", "en_cours", "encours")
}

private fun JsonObject?.doubleField(vararg keys: String): Double? {
    val obj = this ?: return null
    for (key in keys) {
        val value = (obj[key] as? JsonPrimitive)?.doubleOrNull
        if (value != null) return value
    }
    return null
}

private fun JsonObject?.intField(vararg keys: String): Int? {
    val obj = this ?: return null
    for (key in keys) {
        val primitive = obj[key] as? JsonPrimitive ?: continue
        primitive.intOrNull?.let { return it }
        primitive.longOrNull?.let { return it.toInt() }
        primitive.doubleOrNull?.let { return it.toInt() }
    }
    return null
}

private fun JsonObject?.booleanField(vararg keys: String): Boolean? {
    val obj = this ?: return null
    for (key in keys) {
        val value = (obj[key] as? JsonPrimitive)?.booleanOrNull
        if (value != null) return value
    }
    return null
}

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
