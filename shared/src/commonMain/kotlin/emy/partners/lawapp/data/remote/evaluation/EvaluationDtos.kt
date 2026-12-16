package emy.partners.lawapp.data.remote.evaluation

import emy.partners.lawapp.data.remote.sanitizeServerText
import emy.partners.lawapp.data.remote.sanitizeServerTextOrEmpty
import emy.partners.lawapp.domain.models.EvaluationDAO
import emy.partners.lawapp.domain.models.EvaluationSession
import emy.partners.lawapp.domain.models.EvaluationStatus
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNames
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull

@Serializable
data class EvaluationQuestionDto(
    val id: Long? = null,
    val evaluationId: Long? = null,
    val title: String? = null,
    val point: Double? = null,
)

@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class EvaluationOptionItemDto(
    val id: Long? = null,
    val questionId: Long? = null,
    val option: String? = null,
    @JsonNames("isValid", "valid", "goal")
    val valid: Boolean? = null,
)

@Serializable
data class EvaluationOptionBlockDto(
    val question: EvaluationQuestionDto? = null,
    val questionOption: List<EvaluationOptionItemDto> = emptyList(),
)

@Serializable
data class EvaluationOpenItemDto(
    val id: Long? = null,
    val title: String? = null,
    val fileContent: String? = null,
)

@Serializable
data class EvaluationOpenBlockDto(
    val question: EvaluationQuestionDto? = null,
    val questionOuverte: List<EvaluationOpenItemDto> = emptyList(),
)

@Serializable
data class EvaluationCaseItemDto(
    val id: Long? = null,
    val title: String? = null,
    val fileContent: String? = null,
)

@Serializable
data class EvaluationCaseBlockDto(
    val question: EvaluationQuestionDto? = null,
    val questionCaseStudy: List<EvaluationCaseItemDto> = emptyList(),
)

@Serializable
data class EvaluationCriteresDto(
    val publicationScope: String? = null,
    val audienceMode: String? = null,
    val accessCode: String? = null,
    val classroomId: Long? = null,
    val etablissementId: Long? = null,
    val institutionPublicationStatus: String? = null,
    val allowDocumentUpload: Boolean? = null,
)

@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class TypeEvaluationDto(
    val id: Long? = null,
    val code: String? = null,
    val name: String? = null,
    val titre: String? = null,
    @JsonNames("isActive")
    val active: Boolean? = null,
) {
    val displayName: String
        get() = name?.takeIf { it.isNotBlank() }
            ?: titre?.takeIf { it.isNotBlank() }
            ?: code?.takeIf { it.isNotBlank() }
            ?: "Type ${id ?: ""}".trim()
}

@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class EvaluationSessionDto(
    @JsonNames("evaluationId")
    val id: Long? = null,
    val title: String? = null,
    val description: String? = null,
    val compteur: Long? = null,
    val fileContent: String? = null,
    val startDate: String? = null,
    val endDate: String? = null,
    val publicationScope: String? = null,
    val audienceMode: String? = null,
    val accessCode: String? = null,
    val classroomId: Long? = null,
    val criteres: EvaluationCriteresDto? = null,
    val option: List<EvaluationOptionBlockDto> = emptyList(),
    val ouverte: List<EvaluationOpenBlockDto> = emptyList(),
    val caseStudy: List<EvaluationCaseBlockDto> = emptyList(),
    val typeEvaluationId: Long? = null,
    val typeEvaluation: JsonElement? = null,
) {
    val resolvedPublicationScope: String
        get() = publicationScope?.takeIf { it.isNotBlank() }
            ?: criteres?.publicationScope?.takeIf { it.isNotBlank() }
            ?: "FREE"

    val resolvedAudienceMode: String
        get() = audienceMode?.takeIf { it.isNotBlank() }
            ?: criteres?.audienceMode?.takeIf { it.isNotBlank() }
            ?: "OPEN"

    val resolvedAccessCode: String?
        get() = accessCode?.takeIf { it.isNotBlank() }
            ?: criteres?.accessCode?.takeIf { it.isNotBlank() }

    val resolvedClassroomId: Long?
        get() = classroomId ?: criteres?.classroomId

    val requiresAccessCode: Boolean
        get() {
            val mode = resolvedAudienceMode.uppercase()
            return mode.contains("CODE") || mode.contains("PRIVATE") ||
                (resolvedAccessCode != null && !mode.contains("OPEN"))
        }

    val isPrivateScope: Boolean
        get() = resolvedPublicationScope.uppercase().contains("PRIV")

    val resolvedTypeEvaluationId: Long?
        get() = typeEvaluationId ?: typeEvaluation.asTypeEvaluationId()

    val resolvedTypeEvaluationName: String?
        get() = typeEvaluation.asTypeEvaluationName()
}

@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class EvaluationAnswerableSummaryDto(
    @JsonNames("evaluationId")
    val id: Long? = null,
    val title: String? = null,
    val description: String? = null,
    val startDate: String? = null,
    val endDate: String? = null,
    val publicationScope: String? = null,
    val audienceMode: String? = null,
    val requiresAccessCode: Boolean? = null,
    val academicPathRequired: Boolean? = null,
    val openAudience: Boolean? = null,
    val compteur: Long? = null,
    val typeEvaluationId: Long? = null,
    val typeEvaluation: JsonElement? = null,
) {
    val resolvedTypeEvaluationId: Long?
        get() = typeEvaluationId ?: typeEvaluation.asTypeEvaluationId()

    val resolvedTypeEvaluationName: String?
        get() = typeEvaluation.asTypeEvaluationName()
}

@Serializable
data class ResolveAccessCodeRequest(
    val accessCode: String,
)

@Serializable
data class EvaluationOptionPassageDto(
    val id: Long? = null,
    val option: String? = null,
)

@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class EvaluationQuestionPassageDto(
    val id: Long? = null,
    val title: String? = null,
    val point: Double? = null,
    val kind: String? = null,
    @JsonNames("questionOption", "questionOptions")
    val options: List<EvaluationOptionPassageDto> = emptyList(),
    val promptTitle: String? = null,
    val promptFileContent: String? = null,
)

@Serializable
data class EvaluationPassageDto(
    val id: Long? = null,
    val title: String? = null,
    val description: String? = null,
    val startDate: String? = null,
    val endDate: String? = null,
    val compteur: Long? = null,
    val durationMinutes: Long? = null,
    val sessionStartedAt: String? = null,
    val questions: List<EvaluationQuestionPassageDto> = emptyList(),
)

@Serializable
data class EvaluationAnswerSubmitRequest(
    val answers: List<QuestionAnswerItemRequest>,
)

@Serializable
data class QuestionAnswerItemRequest(
    val questionId: Long,
    val selectedOptionId: Long? = null,
    val textResponse: String? = null,
)

@Serializable
data class EvaluationQuestionRequestDto(
    val title: String,
    val point: Double,
)

@Serializable
data class EvaluationOptionRequestDto(
    val option: String,
    val goal: Boolean = false,
)

@Serializable
data class EvaluationOptionBlockRequestDto(
    val question: EvaluationQuestionRequestDto,
    val questionOption: List<EvaluationOptionRequestDto>,
)

@Serializable
data class EvaluationOpenItemRequestDto(
    val title: String,
    val fileContent: String? = null,
)

@Serializable
data class EvaluationOpenBlockRequestDto(
    val question: EvaluationQuestionRequestDto,
    val questionOuverte: List<EvaluationOpenItemRequestDto>,
)

@Serializable
data class EvaluationCaseItemRequestDto(
    val title: String,
    val fileContent: String? = null,
)

@Serializable
data class EvaluationCaseBlockRequestDto(
    val question: EvaluationQuestionRequestDto,
    val questionCaseStudy: List<EvaluationCaseItemRequestDto>,
)

@Serializable
data class EvaluationCriteresRequest(
    val publicationScope: String? = null,
    val audienceMode: String? = null,
    val accessCode: String? = null,
    val classroomId: Long? = null,
    val allowDocumentUpload: Boolean = false,
)

@Serializable
data class EvaluationCreateRequest(
    val title: String,
    val description: String? = null,
    val compteur: Long? = null,
    val fileContent: String? = null,
    val startDate: String? = null,
    val endDate: String? = null,
    val publicationScope: String? = null,
    val audienceMode: String? = null,
    val accessCode: String? = null,
    val classroomId: Long? = null,
    val criteres: EvaluationCriteresRequest? = null,
    val option: List<EvaluationOptionBlockRequestDto> = emptyList(),
    val ouverte: List<EvaluationOpenBlockRequestDto> = emptyList(),
    val caseStudy: List<EvaluationCaseBlockRequestDto> = emptyList(),
    val typeEvaluationId: Long? = null,
    val typeEvaluation: String? = null,
)

enum class EvaluationQuestionKind {
    Option,
    Open,
    CaseStudy,
}

data class EvaluationTakeQuestion(
    val id: Long,
    val title: String,
    val point: Double,
    val kind: EvaluationQuestionKind,
    val options: List<EvaluationTakeOption> = emptyList(),
    val prompt: String? = null,
)

data class EvaluationTakeOption(
    val id: Long,
    val label: String,
)

data class EvaluationTakeSheet(
    val id: Long,
    val title: String,
    val description: String,
    val startDate: String?,
    val endDate: String?,
    val questions: List<EvaluationTakeQuestion>,
    val compteurMinutes: Long = 0,
)

data class EvaluationAnswerInput(
    val questionId: Long,
    val selectedOptionId: Long? = null,
    val textResponse: String? = null,
)

data class EvaluationSubmitResult(
    val message: String,
    val rawResponse: String,
)

@Serializable
data class EvaluationOptionAnswerStore(
    val questionId: Long,
    val optionId: Long,
)

@Serializable
data class EvaluationTextAnswerStore(
    val questionId: Long,
    val text: String,
)

@Serializable
data class EvaluationAttemptProgress(
    val evaluationId: Long,
    val currentIndex: Int = 0,
    val optionAnswers: List<EvaluationOptionAnswerStore> = emptyList(),
    val textAnswers: List<EvaluationTextAnswerStore> = emptyList(),
    val questionCount: Int = 0,
    val durationMinutes: Long = 0,
    val startedAtEpochMs: Long? = null,
) {
    val answeredCount: Int
        get() {
            val optionIds = optionAnswers.map { it.questionId }.toSet()
            val textIds = textAnswers.mapNotNull { item ->
                item.questionId.takeIf { item.text.isNotBlank() }
            }.toSet()
            return (optionIds + textIds).size
        }

    val progressPercent: Float
        get() = if (questionCount <= 0) 0f else (answeredCount.toFloat() / questionCount).coerceIn(0f, 1f)
}

fun EvaluationSessionDto.questionCount(): Int =
    option.size + ouverte.size + caseStudy.size

fun EvaluationSessionDto.toSession(
    canAnswer: Boolean,
    alreadySubmitted: Boolean,
    unlocked: Boolean = true,
    fromForMe: Boolean = false,
    fromMine: Boolean = false,
): EvaluationSession? {
    val evaluationId = id ?: return null
    val resolvedTitle = title?.takeIf { it.isNotBlank() } ?: "Evaluation"
    val count = questionCount()
    val completed = alreadySubmitted
    val minutes = compteur?.takeIf { it > 0 }
    val codeRequired = requiresAccessCode
    val visibilityLabel = when {
        completed -> "Terminee"
        fromMine -> "Creee"
        fromForMe -> "Pour vous"
        codeRequired && !unlocked -> "Code requis"
        isPrivateScope -> "Privee"
        canAnswer -> "Ouverte"
        else -> "Session"
    }
    val resolvedDescription = description
        ?.takeIf { it.isNotBlank() && it != "string" }
        ?.sanitizeServerText()
        ?: "Evaluation disponible du ${startDate.orEmpty()} au ${endDate.orEmpty()}".trim()
    return EvaluationSession(
        id = evaluationId,
        title = resolvedTitle.sanitizeServerText(),
        domain = visibilityLabel.sanitizeServerText(),
        description = resolvedDescription,
        status = if (completed) EvaluationStatus.Completed else EvaluationStatus.InProgress,
        progress = if (completed) 1f else 0f,
        score = null,
        questionCount = count,
        completedQuestions = if (completed) count else 0,
        duration = minutes?.let { formatMinutes(it) } ?: dateRangeLabel(startDate, endDate),
        updatedAt = endDate ?: startDate ?: "",
        level = "Evaluation",
        canAnswer = canAnswer && !completed && (!codeRequired || unlocked),
        alreadySubmitted = completed,
        startDate = startDate,
        endDate = endDate,
        compteurMinutes = minutes,
        publicationScope = resolvedPublicationScope,
        audienceMode = resolvedAudienceMode,
        accessCode = resolvedAccessCode,
        classroomId = resolvedClassroomId,
        requiresCode = codeRequired,
        unlocked = !codeRequired || unlocked,
        isPrivate = isPrivateScope || codeRequired,
        academicPathRequired = false,
        fromForMe = fromForMe,
        fromMine = fromMine,
        typeEvaluationId = resolvedTypeEvaluationId,
        typeEvaluationName = resolvedTypeEvaluationName,
    )
}

fun EvaluationAnswerableSummaryDto.toSession(
    canAnswer: Boolean,
    alreadySubmitted: Boolean,
    unlocked: Boolean = true,
    fromForMe: Boolean = false,
    fromMine: Boolean = false,
): EvaluationSession? {
    val evaluationId = id ?: return null
    val resolvedTitle = title?.takeIf { it.isNotBlank() } ?: "Evaluation"
    val codeRequired = requiresAccessCode == true ||
        audienceMode.orEmpty().uppercase().let { mode ->
            mode.contains("CODE") || mode.contains("PRIVATE")
        }
    val privateScope = publicationScope.orEmpty().uppercase().contains("PRIV")
    val completed = alreadySubmitted
    val minutes = compteur?.takeIf { it > 0 }
    val visibilityLabel = when {
        completed -> "Terminee"
        fromMine -> "Creee"
        fromForMe -> "Pour vous"
        academicPathRequired == true -> "Parcours"
        codeRequired && !unlocked -> "Code requis"
        privateScope -> "Privee"
        canAnswer -> "Ouverte"
        else -> "Session"
    }
    val resolvedDescription = description
        ?.takeIf { it.isNotBlank() && it != "string" }
        ?.sanitizeServerText()
        ?: "Evaluation disponible du ${startDate.orEmpty()} au ${endDate.orEmpty()}".trim()
    return EvaluationSession(
        id = evaluationId,
        title = resolvedTitle.sanitizeServerText(),
        domain = visibilityLabel.sanitizeServerText(),
        description = resolvedDescription,
        status = if (completed) EvaluationStatus.Completed else EvaluationStatus.InProgress,
        progress = if (completed) 1f else 0f,
        score = null,
        questionCount = 0,
        completedQuestions = 0,
        duration = minutes?.let { formatMinutes(it) } ?: dateRangeLabel(startDate, endDate),
        updatedAt = endDate ?: startDate ?: "",
        level = "Evaluation",
        canAnswer = canAnswer && !completed && (!codeRequired || unlocked),
        alreadySubmitted = completed,
        startDate = startDate,
        endDate = endDate,
        compteurMinutes = minutes,
        publicationScope = publicationScope,
        audienceMode = audienceMode,
        accessCode = null,
        classroomId = null,
        requiresCode = codeRequired,
        unlocked = !codeRequired || unlocked,
        isPrivate = privateScope || codeRequired,
        academicPathRequired = academicPathRequired == true,
        fromForMe = fromForMe,
        fromMine = fromMine,
        typeEvaluationId = resolvedTypeEvaluationId,
        typeEvaluationName = resolvedTypeEvaluationName,
    )
}

fun EvaluationSessionDto.toTakeSheet(): EvaluationTakeSheet? {
    val evaluationId = id ?: return null
    val questions = buildList {
        option.forEachIndexed { index, block ->
            val question = block.question ?: return@forEachIndexed
            val questionId = question.id ?: return@forEachIndexed
            val options = block.questionOption.mapIndexedNotNull { optionIndex, item ->
                val label = item.option?.takeIf { it.isNotBlank() }?.sanitizeServerText()
                    ?: return@mapIndexedNotNull null
                EvaluationTakeOption(
                    id = item.id ?: (optionIndex + 1L),
                    label = label,
                )
            }
            add(
                EvaluationTakeQuestion(
                    id = questionId,
                    title = question.title?.takeIf { it.isNotBlank() }?.sanitizeServerText()
                        ?: "Question ${index + 1}",
                    point = question.point ?: 1.0,
                    kind = EvaluationQuestionKind.Option,
                    options = options,
                )
            )
        }
        ouverte.forEachIndexed { index, block ->
            val question = block.question ?: return@forEachIndexed
            val questionId = question.id ?: return@forEachIndexed
            val prompt = block.questionOuverte.firstOrNull()?.title
                ?: block.questionOuverte.firstOrNull()?.fileContent
            add(
                EvaluationTakeQuestion(
                    id = questionId,
                    title = question.title?.takeIf { it.isNotBlank() }?.sanitizeServerText()
                        ?: "Question ouverte ${index + 1}",
                    point = question.point ?: 1.0,
                    kind = EvaluationQuestionKind.Open,
                    prompt = prompt,
                )
            )
        }
        caseStudy.forEachIndexed { index, block ->
            val question = block.question ?: return@forEachIndexed
            val questionId = question.id ?: return@forEachIndexed
            val prompt = block.questionCaseStudy.firstOrNull()?.title
                ?: block.questionCaseStudy.firstOrNull()?.fileContent
            add(
                EvaluationTakeQuestion(
                    id = questionId,
                    title = question.title?.takeIf { it.isNotBlank() }?.sanitizeServerText()
                        ?: "Cas pratique ${index + 1}",
                    point = question.point ?: 1.0,
                    kind = EvaluationQuestionKind.CaseStudy,
                    prompt = prompt,
                )
            )
        }
    }
    return EvaluationTakeSheet(
        id = evaluationId,
        title = title?.takeIf { it.isNotBlank() }?.sanitizeServerText() ?: "Evaluation",
        description = description.sanitizeServerTextOrEmpty(),
        startDate = startDate,
        endDate = endDate,
        questions = questions,
        compteurMinutes = compteur?.takeIf { it > 0 } ?: 0L,
    )
}

fun EvaluationPassageDto.toTakeSheet(): EvaluationTakeSheet? {
    val evaluationId = id ?: return null
    val mapped = questions.mapIndexedNotNull { index, question ->
        val questionId = question.id ?: return@mapIndexedNotNull null
        val optionItems = question.options
        val kind = question.kind.toQuestionKind(optionItems.isNotEmpty())
        EvaluationTakeQuestion(
            id = questionId,
            title = question.title?.takeIf { it.isNotBlank() }?.sanitizeServerText()
                ?: "Question ${index + 1}",
            point = question.point ?: 1.0,
            kind = kind,
            options = optionItems.mapIndexedNotNull { optionIndex, option ->
                val label = option.option?.takeIf { it.isNotBlank() }?.sanitizeServerText()
                    ?: return@mapIndexedNotNull null
                EvaluationTakeOption(
                    id = option.id ?: (optionIndex + 1L),
                    label = label,
                )
            },
            prompt = question.promptTitle?.takeIf { it.isNotBlank() }
                ?: question.promptFileContent?.takeIf { it.isNotBlank() },
        )
    }
    return EvaluationTakeSheet(
        id = evaluationId,
        title = title?.takeIf { it.isNotBlank() }?.sanitizeServerText() ?: "Evaluation",
        description = description.sanitizeServerTextOrEmpty(),
        startDate = startDate,
        endDate = endDate,
        questions = mapped,
        compteurMinutes = resolveCompteurMinutes(durationMinutes, compteur),
    )
}

fun EvaluationDAO.toCreateRequest(
    startDateApi: String,
    endDateApi: String,
): EvaluationCreateRequest = EvaluationCreateRequest(
    title = title,
    description = description.takeIf { it.isNotBlank() },
    compteur = compteur,
    fileContent = fileContent,
    startDate = startDateApi,
    endDate = endDateApi,
    publicationScope = publicationScope,
    audienceMode = audienceMode,
    accessCode = accessCode,
    classroomId = classroomId,
    criteres = EvaluationCriteresRequest(
        publicationScope = publicationScope,
        audienceMode = audienceMode,
        accessCode = accessCode,
        classroomId = classroomId,
    ),
    option = option.orEmpty().mapNotNull { block ->
        val questionTitle = block.question?.title?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
        val options = block.questionOption.mapNotNull { item ->
            item.title.takeIf { it.isNotBlank() }?.let { label ->
                EvaluationOptionRequestDto(option = label, goal = item.isCorrect)
            }
        }
        if (options.isEmpty()) return@mapNotNull null
        EvaluationOptionBlockRequestDto(
            question = EvaluationQuestionRequestDto(
                title = questionTitle,
                point = (block.question.points).toDouble(),
            ),
            questionOption = options,
        )
    },
    typeEvaluationId = typeEvaluationId,
    typeEvaluation = typeEvaluation,
    ouverte = ouverte.orEmpty().mapNotNull { block ->
        val questionTitle = block.question?.title?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
        val items = block.questionOuverte.map { item ->
            EvaluationOpenItemRequestDto(
                title = item.expectedAnswer,
                fileContent = null,
            )
        }
        EvaluationOpenBlockRequestDto(
            question = EvaluationQuestionRequestDto(
                title = questionTitle,
                point = (block.question.points).toDouble(),
            ),
            questionOuverte = items,
        )
    },
    caseStudy = caseStudy.orEmpty().mapNotNull { block ->
        val questionTitle = block.question?.title?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
        val items = block.questionCaseStudy.map { item ->
            EvaluationCaseItemRequestDto(
                title = item.caseContent,
                fileContent = item.expectedResolution,
            )
        }
        EvaluationCaseBlockRequestDto(
            question = EvaluationQuestionRequestDto(
                title = questionTitle,
                point = (block.question.points).toDouble(),
            ),
            questionCaseStudy = items,
        )
    },
)

fun EvaluationDAO.toLocalSession(index: Int): EvaluationSession = EvaluationSession(
    id = id ?: (1_000L + index),
    title = title,
    domain = "Brouillon",
    description = description,
    status = EvaluationStatus.InProgress,
    progress = 0f,
    score = null,
    questionCount = (option?.size ?: 0) + (ouverte?.size ?: 0) + (caseStudy?.size ?: 0),
    completedQuestions = 0,
    duration = compteur?.takeIf { it > 0 }?.let(::formatMinutes) ?: "A definir",
    updatedAt = "Cree maintenant",
    level = "Personnalise",
    canAnswer = false,
    alreadySubmitted = false,
    startDate = startDate,
    endDate = endDate,
    compteurMinutes = compteur?.takeIf { it > 0 },
    publicationScope = publicationScope,
    audienceMode = audienceMode,
    accessCode = accessCode,
    classroomId = classroomId,
    requiresCode = audienceMode?.contains("CODE", ignoreCase = true) == true,
    unlocked = true,
    isPrivate = publicationScope?.contains("PRIV", ignoreCase = true) == true,
    fromMine = true,
    typeEvaluationId = typeEvaluationId,
    typeEvaluationName = typeEvaluation,
)

private fun String?.toQuestionKind(hasOptions: Boolean): EvaluationQuestionKind {
    val raw = orEmpty().lowercase()
    return when {
        raw.contains("ouverte") || raw.contains("open") -> EvaluationQuestionKind.Open
        raw.contains("case") || raw.contains("cas") -> EvaluationQuestionKind.CaseStudy
        raw.contains("option") || raw.contains("qcm") || raw.contains("choice") -> EvaluationQuestionKind.Option
        hasOptions -> EvaluationQuestionKind.Option
        else -> EvaluationQuestionKind.Open
    }
}

internal fun formatMinutes(totalMinutes: Long): String {
    val safe = totalMinutes.coerceAtLeast(0L)
    val hours = safe / 60
    val minutes = safe % 60
    return if (hours > 0) {
        "${hours}h ${minutes.toString().padStart(2, '0')}m"
    } else {
        "$minutes min"
    }
}

private fun dateRangeLabel(start: String?, end: String?): String {
    val startValue = start?.takeIf { it.isNotBlank() }
    val endValue = end?.takeIf { it.isNotBlank() }
    return when {
        startValue != null && endValue != null -> "$startValue → $endValue"
        endValue != null -> endValue
        startValue != null -> startValue
        else -> "A definir"
    }
}

internal fun JsonElement?.asTypeEvaluationId(): Long? {
    return when (this) {
        null -> null
        is JsonPrimitive -> jsonPrimitive.longOrNull ?: jsonPrimitive.contentOrNull?.toLongOrNull()
        is JsonObject -> this["id"]?.jsonPrimitive?.longOrNull
            ?: this["typeEvaluationId"]?.jsonPrimitive?.longOrNull
        else -> null
    }
}

internal fun JsonElement?.asTypeEvaluationName(): String? {
    return when (this) {
        null -> null
        is JsonPrimitive -> jsonPrimitive.contentOrNull?.takeIf { it.isNotBlank() && it != "string" }
        is JsonObject -> this["name"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
            ?: this["titre"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
            ?: this["code"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
        else -> null
    }
}

fun generateAccessCode(): String {
    val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    val seed = nowEpochMs()
    return buildString {
        repeat(6) { index ->
            val pick = ((seed + index * 37) % alphabet.length).toInt().let { if (it < 0) -it else it }
            append(alphabet[pick % alphabet.length])
        }
    }
}

fun normalizeAccessCode(raw: String): String =
    raw.trim().uppercase().replace(" ", "")

@Serializable
data class EvaluationSubmissionAnswerDto(
    val answerId: Long? = null,
    val questionId: Long? = null,
    val questionTitle: String? = null,
    val questionPoint: Double? = null,
    val kind: String? = null,
    val selectedOptionId: Long? = null,
    val selectedOptionText: String? = null,
    val textResponse: String? = null,
    val score: Double? = null,
    val feedback: String? = null,
    val optionCorrect: Boolean? = null,
)

@Serializable
data class EvaluationSubmissionDetailDto(
    val submissionId: Long? = null,
    val evaluationId: Long? = null,
    val evaluationTitle: String? = null,
    val submittedAt: String? = null,
    val scoreQcm: Double? = null,
    val totalScore: Double? = null,
    val answers: List<EvaluationSubmissionAnswerDto> = emptyList(),
)

fun EvaluationSubmissionDetailDto.hasRecordedSubmission(): Boolean =
    submissionId != null ||
        !submittedAt.isNullOrBlank() ||
        answers.isNotEmpty() ||
        scoreQcm != null ||
        totalScore != null

data class SubmissionHistoryItem(
    val session: emy.partners.lawapp.domain.models.EvaluationSession,
    val submission: EvaluationSubmissionDetailDto? = null,
)

@Serializable
data class EvaluationSubmissionSummaryDto(
    val submissionId: Long? = null,
    val evaluationId: Long? = null,
    val userId: Long? = null,
    val studentFirstName: String? = null,
    val studentLastName: String? = null,
    val studentEmail: String? = null,
    val matricule: String? = null,
    val submittedAt: String? = null,
    val scoreQcm: Double? = null,
    val totalScore: Double? = null,
)
