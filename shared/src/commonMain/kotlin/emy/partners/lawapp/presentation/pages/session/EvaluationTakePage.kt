package emy.partners.lawapp.presentation.pages.session

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import emy.partners.lawapp.LockSystemBack
import emy.partners.lawapp.data.remote.evaluation.EvaluationAnswerInput
import emy.partners.lawapp.data.remote.evaluation.EvaluationAttemptProgress
import emy.partners.lawapp.data.remote.evaluation.EvaluationOptionAnswerStore
import emy.partners.lawapp.data.remote.evaluation.EvaluationQuestionKind
import emy.partners.lawapp.data.remote.evaluation.EvaluationRepository
import emy.partners.lawapp.data.remote.toUserMessage
import emy.partners.lawapp.data.remote.userFacingMessage
import emy.partners.lawapp.data.remote.evaluation.EvaluationTakeOption
import emy.partners.lawapp.data.remote.evaluation.EvaluationTakeQuestion
import emy.partners.lawapp.data.remote.evaluation.EvaluationTakeSheet
import emy.partners.lawapp.data.remote.evaluation.EvaluationTextAnswerStore
import emy.partners.lawapp.data.remote.evaluation.formatCountdown
import emy.partners.lawapp.data.remote.evaluation.nowEpochMs
import emy.partners.lawapp.data.remote.evaluation.remainingSeconds
import emy.partners.lawapp.data.remote.evaluation.resolveCompteurMinutes
import kotlinx.coroutines.delay
import emy.partners.lawapp.presentation.pages.auth.AuthLoadingDialog
import emy.partners.lawapp.presentation.pages.auth.AuthMessageDialog
import emy.partners.lawapp.presentation.settings.LocalAppUiController
import emy.partners.lawapp.presentation.settings.t
import emy.partners.lawapp.presentation.ui.AppDimens
import emy.partners.lawapp.presentation.ui.LawAppPreview
import emy.partners.lawapp.presentation.ui.components.AppProgressBar
import kotlinx.coroutines.launch
import lawapp.shared.generated.resources.Res
import lawapp.shared.generated.resources.action_previous
import lawapp.shared.generated.resources.eval_answer_placeholder
import lawapp.shared.generated.resources.quiz_next_question
import org.jetbrains.compose.resources.stringResource

@Composable
fun EvaluationTakePage(
    evaluationId: Long,
    modifier: Modifier = Modifier,
    onExitAllowed: () -> Unit = {},
    onSubmitted: () -> Unit = {},
    scrollVertical: ScrollState = rememberScrollState(),
) {
    val scheme = MaterialTheme.colorScheme
    val loc = LocalAppUiController.current.settings
    val scope = rememberCoroutineScope()
    var sheet by remember { mutableStateOf<EvaluationTakeSheet?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }
    var resultTitle by remember { mutableStateOf<String?>(null) }
    var resultMessage by remember { mutableStateOf<String?>(null) }
    var allowExitAfterResult by remember { mutableStateOf(false) }
    var startedAtEpochMs by remember { mutableStateOf<Long?>(null) }
    var secondsLeft by remember { mutableStateOf(-1L) }
    var timeExpired by remember { mutableStateOf(false) }
    val currentIndex = remember { mutableIntStateOf(0) }
    val selectedOptions = remember { mutableStateMapOf<Long, Long>() }
    val textAnswers = remember { mutableStateMapOf<Long, String>() }
    val examInProgress = errorMessage == null && (sheet == null || sheet!!.questions.isNotEmpty()) && !allowExitAfterResult
    LockSystemBack(enabled = examInProgress)

    fun persistProgress(currentSheet: EvaluationTakeSheet) {
        val existing = EvaluationRepository.loadAttemptProgress(currentSheet.id)
        EvaluationRepository.saveAttemptProgress(
            EvaluationAttemptProgress(
                evaluationId = currentSheet.id,
                currentIndex = currentIndex.intValue.coerceIn(0, currentSheet.questions.lastIndex.coerceAtLeast(0)),
                optionAnswers = selectedOptions.map { (questionId, optionId) ->
                    EvaluationOptionAnswerStore(questionId = questionId, optionId = optionId)
                },
                textAnswers = textAnswers.map { (questionId, text) ->
                    EvaluationTextAnswerStore(questionId = questionId, text = text)
                },
                questionCount = currentSheet.questions.size,
                durationMinutes = resolveCompteurMinutes(
                    existing?.durationMinutes,
                    currentSheet.compteurMinutes,
                ),
                startedAtEpochMs = existing?.startedAtEpochMs?.takeIf { it > 0L }
                    ?: startedAtEpochMs
                    ?: nowEpochMs(),
            )
        )
    }

    fun collectAnswers(currentSheet: EvaluationTakeSheet): List<EvaluationAnswerInput> =
        currentSheet.questions.mapNotNull { item ->
            when (item.kind) {
                EvaluationQuestionKind.Option -> {
                    val optionId = selectedOptions[item.id] ?: return@mapNotNull null
                    EvaluationAnswerInput(
                        questionId = item.id,
                        selectedOptionId = optionId,
                    )
                }
                else -> {
                    val text = textAnswers[item.id]?.trim().orEmpty()
                    if (text.isBlank()) return@mapNotNull null
                    EvaluationAnswerInput(
                        questionId = item.id,
                        textResponse = text,
                    )
                }
            }
        }

    fun submitEvaluation(currentSheet: EvaluationTakeSheet, timedOut: Boolean) {
        if (isSubmitting) return
        persistProgress(currentSheet)
        val answers = collectAnswers(currentSheet)
        if (timedOut && answers.isEmpty()) {
            EvaluationRepository.clearAttempt(currentSheet.id)
            allowExitAfterResult = true
            resultTitle = loc.t("Temps écoulé", "Time's up")
            resultMessage = loc.t(
                "Le chrono est terminé. Aucune réponse n’a pu être envoyée.",
                "Time is up. No answers could be submitted.",
            )
            return
        }
        isSubmitting = true
        scope.launch {
            EvaluationRepository.submitAnswers(currentSheet.id, answers)
                .onSuccess { result ->
                    allowExitAfterResult = true
                    resultTitle = if (timedOut) loc.t("Temps écoulé", "Time's up") else loc.t("Évaluation soumise", "Evaluation submitted")
                    resultMessage = if (timedOut) {
                        loc.t(
                            "Le chrono est terminé. Tes réponses ont été envoyées.",
                            "Time is up. Your answers have been submitted.",
                        )
                    } else {
                        result.message
                    }
                }
                .onFailure {
                    val message = it.message.orEmpty()
                    val alreadyDone = message.lowercase().let { text ->
                        text.contains("deja") ||
                            text.contains("déjà") ||
                            text.contains("une seule") ||
                            text.contains("already")
                    }
                    if (alreadyDone || timedOut) {
                        EvaluationRepository.clearAttempt(currentSheet.id)
                        allowExitAfterResult = true
                    }
                    resultTitle = if (timedOut) loc.t("Temps écoulé", "Time's up") else loc.t("Soumission impossible", "Unable to submit")
                    resultMessage = userFacingMessage(
                        message,
                        if (timedOut) loc.t("Le chrono est terminé.", "Time is up.") else loc.t("La soumission a échoué", "Submission failed"),
                    )
                }
            isSubmitting = false
        }
    }

    LaunchedEffect(evaluationId) {
        isLoading = true
        EvaluationRepository.getTakeSheet(evaluationId)
            .onSuccess { loaded ->
                sheet = loaded
                errorMessage = null
                if (loaded.questions.isNotEmpty()) {
                    EvaluationRepository.beginAttempt(
                        evaluationId = loaded.id,
                        questionCount = loaded.questions.size,
                        durationMinutes = loaded.compteurMinutes,
                    )
                    val saved = EvaluationRepository.loadAttemptProgress(loaded.id)
                    startedAtEpochMs = saved?.startedAtEpochMs?.takeIf { it > 0L } ?: nowEpochMs()
                    secondsLeft = remainingSeconds(
                        startedAtEpochMs = startedAtEpochMs ?: 0L,
                        durationMinutes = resolveCompteurMinutes(
                            saved?.durationMinutes,
                            loaded.compteurMinutes,
                        ),
                    )
                    if (saved != null) {
                        currentIndex.intValue = saved.currentIndex.coerceIn(0, loaded.questions.lastIndex)
                        selectedOptions.clear()
                        selectedOptions.putAll(saved.optionAnswers.associate { it.questionId to it.optionId })
                        textAnswers.clear()
                        textAnswers.putAll(saved.textAnswers.associate { it.questionId to it.text })
                    }
                    persistProgress(loaded)
                }
            }
            .onFailure {
                errorMessage = it.toUserMessage(
                    loc.t(
                        "Impossible d’ouvrir cette évaluation",
                        "Unable to open this evaluation",
                    ),
                )
            }
        isLoading = false
    }

    LaunchedEffect(sheet?.id, startedAtEpochMs, sheet?.compteurMinutes) {
        val currentSheet = sheet ?: return@LaunchedEffect
        val started = startedAtEpochMs ?: return@LaunchedEffect
        val minutes = currentSheet.compteurMinutes
        if (minutes <= 0L) {
            secondsLeft = -1L
            return@LaunchedEffect
        }
        while (true) {
            val left = remainingSeconds(started, minutes)
            secondsLeft = left
            if (left <= 0L) {
                timeExpired = true
                break
            }
            delay(1_000)
        }
    }

    LaunchedEffect(timeExpired) {
        val currentSheet = sheet ?: return@LaunchedEffect
        if (!timeExpired || isSubmitting || allowExitAfterResult) return@LaunchedEffect
        submitEvaluation(currentSheet, timedOut = true)
    }

    val loaded = sheet
    Column(
        modifier
            .fillMaxSize()
            .background(scheme.background)
            .statusBarsPadding(),
    ) {
        when {
            isLoading -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = scheme.primary)
                }
            }
            errorMessage != null -> {
                TakeMessage(
                    message = errorMessage.orEmpty(),
                    action = loc.t("Quitter", "Leave"),
                    onAction = onExitAllowed,
                )
            }
            loaded == null || loaded.questions.isEmpty() -> {
                TakeMessage(
                    message = loc.t(
                        "Cette évaluation n’a pas encore de questions.",
                        "This evaluation does not have any questions yet.",
                    ),
                    action = loc.t("Quitter", "Leave"),
                    onAction = onExitAllowed,
                )
            }
            else -> {
                val questionIndex = currentIndex.intValue.coerceIn(0, loaded.questions.lastIndex)
                val question = loaded.questions[questionIndex]
                val answeredCount = loaded.questions.count { item ->
                    when (item.kind) {
                        EvaluationQuestionKind.Option -> selectedOptions.containsKey(item.id)
                        else -> !textAnswers[item.id].isNullOrBlank()
                    }
                }
                val progress = (answeredCount.toFloat() / loaded.questions.size).coerceIn(0f, 1f)
                val isLast = questionIndex == loaded.questions.lastIndex
                val canAdvance = when (question.kind) {
                    EvaluationQuestionKind.Option -> selectedOptions.containsKey(question.id)
                    else -> !textAnswers[question.id].isNullOrBlank()
                }
                EvaluationTakeSession(
                    sheet = loaded,
                    question = question,
                    questionIndex = questionIndex,
                    answeredCount = answeredCount,
                    progress = progress,
                    secondsLeft = secondsLeft,
                    expired = timeExpired,
                    selectedOptionId = selectedOptions[question.id],
                    textValue = textAnswers[question.id].orEmpty(),
                    isAnswered = { item ->
                        when (item.kind) {
                            EvaluationQuestionKind.Option -> selectedOptions.containsKey(item.id)
                            else -> !textAnswers[item.id].isNullOrBlank()
                        }
                    },
                    locked = isSubmitting || timeExpired,
                    primaryEnabled = canAdvance && !isSubmitting && !timeExpired,
                    primaryLabel = if (isLast) {
                        loc.t("Soumettre l’évaluation", "Submit evaluation")
                    } else {
                        stringResource(Res.string.quiz_next_question)
                    },
                    onSelectOption = { optionId ->
                        if (!timeExpired) {
                            selectedOptions[question.id] = optionId
                            persistProgress(loaded)
                        }
                    },
                    onTextChange = { value ->
                        if (!timeExpired) {
                            textAnswers[question.id] = value
                            persistProgress(loaded)
                        }
                    },
                    onPrevious = {
                        currentIndex.intValue = questionIndex - 1
                        persistProgress(loaded)
                    },
                    onJump = { index ->
                        if (!timeExpired) {
                            currentIndex.intValue = index
                            persistProgress(loaded)
                        }
                    },
                    onPrimary = {
                        if (!isLast) {
                            currentIndex.intValue = questionIndex + 1
                            persistProgress(loaded)
                        } else {
                            submitEvaluation(loaded, timedOut = false)
                        }
                    },
                    scrollVertical = scrollVertical,
                )
            }
        }
    }

    AuthLoadingDialog(
        visible = isSubmitting,
        message = loc.t("Soumission en cours...", "Submitting..."),
    )
    if (resultTitle != null && resultMessage != null) {
        AuthMessageDialog(
            title = resultTitle.orEmpty(),
            message = resultMessage.orEmpty(),
            onConfirm = {
                val leave = allowExitAfterResult
                resultTitle = null
                resultMessage = null
                allowExitAfterResult = false
                if (leave) onSubmitted()
            },
        )
    }
}

@Composable
private fun EvaluationTakeSession(
    sheet: EvaluationTakeSheet,
    question: EvaluationTakeQuestion,
    questionIndex: Int,
    answeredCount: Int,
    progress: Float,
    secondsLeft: Long,
    expired: Boolean,
    selectedOptionId: Long?,
    textValue: String,
    isAnswered: (EvaluationTakeQuestion) -> Boolean,
    locked: Boolean,
    primaryEnabled: Boolean,
    primaryLabel: String,
    onSelectOption: (Long) -> Unit,
    onTextChange: (String) -> Unit,
    onPrevious: () -> Unit,
    onJump: (Int) -> Unit,
    onPrimary: () -> Unit,
    scrollVertical: ScrollState,
) {
    val scheme = MaterialTheme.colorScheme
    val loc = LocalAppUiController.current.settings
    Column(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = AppDimens.ScreenHorizontal, vertical = AppDimens.Space8),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f).padding(end = AppDimens.Space12)) {
                Text(
                    text = sheet.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = scheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = loc.t(
                        "$answeredCount/${sheet.questions.size} réponses",
                        "$answeredCount/${sheet.questions.size} answers",
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                )
            }
            ChronoBadge(
                compteurMinutes = sheet.compteurMinutes,
                secondsLeft = secondsLeft,
                expired = expired,
            )
        }
        if (sheet.compteurMinutes > 0L) {
            Text(
                text = loc.t(
                    "Le temps continue même si vous quittez cet écran.",
                    "The timer keeps running even if you leave this screen.",
                ),
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = AppDimens.ScreenHorizontal),
            )
        }
        AppProgressBar(
            progress = progress,
            modifier = Modifier.padding(horizontal = AppDimens.ScreenHorizontal, vertical = AppDimens.Space8),
            color = scheme.primary,
            trackColor = scheme.surfaceVariant,
        )
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = AppDimens.ScreenHorizontal, vertical = AppDimens.Space4),
            horizontalArrangement = Arrangement.spacedBy(AppDimens.Space8),
        ) {
            items(sheet.questions.size) { index ->
                val isCurrent = index == questionIndex
                val answered = sheet.questions.getOrNull(index)?.let(isAnswered) == true
                val container = when {
                    isCurrent -> scheme.primary
                    answered -> scheme.primaryContainer
                    else -> scheme.surface
                }
                val content = when {
                    isCurrent -> scheme.onPrimary
                    answered -> scheme.onPrimaryContainer
                    else -> scheme.onSurfaceVariant
                }
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(container)
                        .border(
                            AppDimens.StrokeWidth,
                            if (isCurrent) scheme.primary else scheme.outlineVariant,
                            CircleShape,
                        )
                        .clickable(enabled = !locked) { onJump(index) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "${index + 1}",
                        style = MaterialTheme.typography.labelMedium,
                        color = content,
                    )
                }
            }
        }
        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollVertical)
                    .padding(horizontal = AppDimens.ScreenHorizontal)
                    .padding(top = AppDimens.Space8, bottom = AppDimens.Space16),
            ) {
                TakeQuestionCard(
                    question = question,
                    current = questionIndex + 1,
                    total = sheet.questions.size,
                    selectedOptionId = selectedOptionId,
                    textValue = textValue,
                    enabled = !locked,
                    onSelectOption = onSelectOption,
                    onTextChange = onTextChange,
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = AppDimens.ScreenHorizontal)
                .padding(top = AppDimens.Space8, bottom = AppDimens.Space12),
            horizontalArrangement = Arrangement.spacedBy(AppDimens.Space8),
        ) {
            if (questionIndex > 0) {
                OutlinedButton(
                    onClick = onPrevious,
                    enabled = !locked,
                    modifier = Modifier.weight(1f).height(AppDimens.FieldHeight),
                    shape = RoundedCornerShape(AppDimens.Radius12),
                ) {
                    Text(stringResource(Res.string.action_previous), style = MaterialTheme.typography.labelLarge)
                }
            }
            Button(
                onClick = onPrimary,
                enabled = primaryEnabled,
                modifier = Modifier.weight(1.4f).height(AppDimens.FieldHeight),
                shape = RoundedCornerShape(AppDimens.Radius12),
                colors = ButtonDefaults.buttonColors(
                    containerColor = scheme.primary,
                    contentColor = scheme.onPrimary,
                    disabledContainerColor = scheme.primary.copy(alpha = 0.38f),
                    disabledContentColor = scheme.onPrimary,
                ),
            ) {
                Text(primaryLabel, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun ChronoBadge(
    compteurMinutes: Long,
    secondsLeft: Long,
    expired: Boolean,
) {
    val scheme = MaterialTheme.colorScheme
    val loc = LocalAppUiController.current.settings
    val urgent = expired || (secondsLeft in 0L..59L)
    val label = when {
        compteurMinutes <= 0L -> loc.t("Sans limite", "No time limit")
        expired || secondsLeft == 0L -> "00:00"
        secondsLeft < 0L -> formatCountdown(compteurMinutes * 60L)
        else -> formatCountdown(secondsLeft)
    }
    val timed = compteurMinutes > 0L
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(AppDimens.Radius12))
            .background(
                if (urgent && timed) scheme.errorContainer else scheme.primaryContainer,
            )
            .padding(horizontal = AppDimens.Space12, vertical = AppDimens.Space8),
        horizontalAlignment = Alignment.End,
    ) {
        Text(
            text = loc.t("Chrono", "Timer"),
            style = MaterialTheme.typography.labelSmall,
            color = if (urgent && timed) scheme.onErrorContainer else scheme.onPrimaryContainer,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.titleLarge,
            color = if (urgent && timed) scheme.onErrorContainer else scheme.onPrimaryContainer,
        )
    }
}

@Composable
private fun TakeQuestionCard(
    question: EvaluationTakeQuestion,
    current: Int,
    total: Int,
    selectedOptionId: Long?,
    textValue: String,
    enabled: Boolean,
    onSelectOption: (Long) -> Unit,
    onTextChange: (String) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val loc = LocalAppUiController.current.settings
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(AppDimens.Radius16),
        color = scheme.surface,
        border = androidx.compose.foundation.BorderStroke(AppDimens.StrokeWidth, scheme.outlineVariant),
    ) {
        Column(Modifier.padding(AppDimens.Space16)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = when (question.kind) {
                        EvaluationQuestionKind.Option -> loc.t("QCM", "MCQ")
                        EvaluationQuestionKind.Open -> loc.t("Question ouverte", "Open question")
                        EvaluationQuestionKind.CaseStudy -> loc.t("Cas pratique", "Case study")
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = scheme.primary,
                )
                Text(
                    text = "$current/$total",
                    style = MaterialTheme.typography.labelLarge,
                    color = scheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(AppDimens.Space12))
            Text(
                text = question.title,
                style = MaterialTheme.typography.titleLarge,
                color = scheme.onSurface,
            )
            if (!question.prompt.isNullOrBlank()) {
                Spacer(Modifier.height(AppDimens.Space8))
                Text(
                    text = question.prompt,
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(AppDimens.Space16))
            when (question.kind) {
                EvaluationQuestionKind.Option -> {
                    question.options.forEachIndexed { index, option ->
                        val selected = selectedOptionId == option.id
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(AppDimens.Radius12))
                                .background(if (selected) scheme.primaryContainer else scheme.surface)
                                .border(
                                    AppDimens.StrokeWidth,
                                    if (selected) scheme.primary else scheme.outlineVariant,
                                    RoundedCornerShape(AppDimens.Radius12),
                                )
                                .clickable(enabled = enabled) { onSelectOption(option.id) }
                                .padding(horizontal = AppDimens.Space12, vertical = AppDimens.Space12),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) scheme.primary else scheme.surfaceVariant),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = ('A' + index).toString(),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) scheme.onPrimary else scheme.onSurface,
                                )
                            }
                            Spacer(Modifier.size(AppDimens.Space12))
                            Text(
                                text = option.label,
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (selected) scheme.onPrimaryContainer else scheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (index != question.options.lastIndex) Spacer(Modifier.height(AppDimens.Space8))
                    }
                }
                else -> {
                    OutlinedTextField(
                        value = textValue,
                        onValueChange = onTextChange,
                        enabled = enabled,
                        placeholder = { Text(stringResource(Res.string.eval_answer_placeholder)) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 140.dp),
                        shape = RoundedCornerShape(AppDimens.Radius12),
                        textStyle = MaterialTheme.typography.bodyLarge,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = scheme.primary,
                            unfocusedBorderColor = scheme.outline,
                            cursorColor = scheme.primary,
                            focusedTextColor = scheme.onSurface,
                            unfocusedTextColor = scheme.onSurface,
                            focusedPlaceholderColor = scheme.onSurfaceVariant,
                            unfocusedPlaceholderColor = scheme.onSurfaceVariant,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun TakeMessage(
    message: String,
    action: String,
    onAction: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        Modifier
            .fillMaxSize()
            .padding(AppDimens.ScreenHorizontal),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(message, style = MaterialTheme.typography.bodyLarge, color = scheme.onSurface)
        Spacer(Modifier.height(AppDimens.Space16))
        Button(
            onClick = onAction,
            modifier = Modifier.fillMaxWidth().height(AppDimens.FieldHeight),
            shape = RoundedCornerShape(AppDimens.Radius12),
            colors = ButtonDefaults.buttonColors(
                containerColor = scheme.primary,
                contentColor = scheme.onPrimary,
            ),
        ) {
            Text(action, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
@Preview(showBackground = true, name = "Évaluation en cours")
private fun EvaluationTakePreview() {
    LawAppPreview {
        EvaluationTakeSession(
            sheet = previewSheet(),
            question = previewSheet().questions[0],
            questionIndex = 0,
            answeredCount = 1,
            progress = 0.5f,
            secondsLeft = 12 * 60L + 30,
            expired = false,
            selectedOptionId = 11L,
            textValue = "",
            isAnswered = { it.id == 1L },
            locked = false,
            primaryEnabled = true,
            primaryLabel = "Question suivante",
            onSelectOption = {},
            onTextChange = {},
            onPrevious = {},
            onJump = {},
            onPrimary = {},
            scrollVertical = rememberScrollState(),
        )
    }
}

@Composable
@Preview(showBackground = true, name = "Évaluation en cours sombre")
private fun EvaluationTakePreviewDark() {
    LawAppPreview(dark = true) {
        EvaluationTakeSession(
            sheet = previewSheet(),
            question = previewSheet().questions[1],
            questionIndex = 1,
            answeredCount = 1,
            progress = 0.5f,
            secondsLeft = 45,
            expired = false,
            selectedOptionId = null,
            textValue = "Le contrat est nul pour vice du consentement.",
            isAnswered = { it.id == 1L },
            locked = false,
            primaryEnabled = true,
            primaryLabel = "Soumettre l’évaluation",
            onSelectOption = {},
            onTextChange = {},
            onPrevious = {},
            onJump = {},
            onPrimary = {},
            scrollVertical = rememberScrollState(),
        )
    }
}

private fun previewSheet() = EvaluationTakeSheet(
    id = 1,
    title = "Contrôle de droit des obligations",
    description = "",
    startDate = null,
    endDate = null,
    compteurMinutes = 30,
    questions = listOf(
        EvaluationTakeQuestion(
            id = 1,
            title = "La force obligatoire du contrat est prévue par quel article ?",
            point = 1.0,
            kind = EvaluationQuestionKind.Option,
            options = listOf(
                EvaluationTakeOption(11, "Article 1103"),
                EvaluationTakeOption(12, "Article 1240"),
            ),
        ),
        EvaluationTakeQuestion(
            id = 2,
            title = "Qualifiez la nullité d’un contrat conclu sous la violence.",
            point = 2.0,
            kind = EvaluationQuestionKind.Open,
            prompt = "Répondez en quelques lignes.",
        ),
    ),
)

