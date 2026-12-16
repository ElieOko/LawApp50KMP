package emy.partners.lawapp.presentation.pages.session

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import emy.partners.lawapp.data.remote.quiz.QuizAnswerItemRequest
import emy.partners.lawapp.data.remote.quiz.QuizPlayContent
import emy.partners.lawapp.data.remote.quiz.QuizPlayLevel
import emy.partners.lawapp.data.remote.quiz.QuizRepository
import emy.partners.lawapp.data.remote.toUserMessage
import emy.partners.lawapp.domain.models.QuizQuestion
import emy.partners.lawapp.presentation.ui.AppDimens
import emy.partners.lawapp.presentation.ui.LawAppPreview
import emy.partners.lawapp.presentation.ui.components.AppProgressBar
import emy.partners.lawapp.presentation.ui.components.PrimaryButton
import emy.partners.lawapp.presentation.ui.components.ScoreBlock
import emy.partners.lawapp.presentation.ui.components.StatusBadge
import emy.partners.lawapp.presentation.ui.components.StatusBadgeTone
import emy.partners.lawapp.presentation.ui.quizScorePercent
import kotlinx.coroutines.launch
import lawapp.shared.generated.resources.Res
import lawapp.shared.generated.resources.action_back
import lawapp.shared.generated.resources.action_previous
import lawapp.shared.generated.resources.quiz_correct_answer
import lawapp.shared.generated.resources.quiz_correction_title
import lawapp.shared.generated.resources.quiz_failed
import lawapp.shared.generated.resources.quiz_finish
import lawapp.shared.generated.resources.quiz_finished_answers
import lawapp.shared.generated.resources.quiz_finished_message
import lawapp.shared.generated.resources.quiz_finished_title
import lawapp.shared.generated.resources.quiz_passed
import lawapp.shared.generated.resources.quiz_your_answer
import lawapp.shared.generated.resources.quiz_next_level
import lawapp.shared.generated.resources.quiz_next_question
import lawapp.shared.generated.resources.quiz_redo
import lawapp.shared.generated.resources.quiz_redo_message
import lawapp.shared.generated.resources.quiz_status_done
import org.jetbrains.compose.resources.stringResource

@Composable
fun QuizPlayPage(
    quizId: Long,
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    scrollVertical: ScrollState = rememberScrollState(),
) {
    val scheme = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    var content by remember { mutableStateOf<QuizPlayContent?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    val currentLevelIndex = remember { mutableIntStateOf(0) }
    val currentQuestionIndex = remember { mutableIntStateOf(0) }
    val answers = remember { mutableStateMapOf<Long, Int>() }
    var finished by remember { mutableStateOf<QuizFinishResult?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }
    var retake by remember { mutableStateOf(false) }
    val alreadyCompleted = remember(quizId) {
        QuizRepository.cachedQuizzes().firstOrNull { it.id == quizId }?.completed == true
    }

    LaunchedEffect(quizId) {
        isLoading = true
        QuizRepository.getQuizDetail(quizId)
            .onSuccess {
                content = it
                errorMessage = null
            }
            .onFailure {
                errorMessage = it.toUserMessage("Impossible d’ouvrir ce quiz")
            }
        isLoading = false
    }

    val loaded = content
    Column(
        modifier
            .fillMaxSize()
            .background(scheme.background),
    ) {
        when {
            isLoading -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = scheme.primary)
                }
            }
            errorMessage != null -> {
                PlayMessage(
                    message = errorMessage.orEmpty(),
                    action = "Retour",
                    onAction = onBack,
                    onBack = onBack,
                )
            }
            loaded == null || loaded.levels.isEmpty() -> {
                PlayMessage(
                    message = "Ce quiz n’a pas encore de questions.",
                    action = "Retour",
                    onAction = onBack,
                    onBack = onBack,
                )
            }
            alreadyCompleted && !retake && finished == null -> {
                PlayMessage(
                    message = stringResource(Res.string.quiz_redo_message),
                    action = stringResource(Res.string.quiz_redo),
                    onAction = {
                        answers.clear()
                        currentLevelIndex.intValue = 0
                        currentQuestionIndex.intValue = 0
                        retake = true
                    },
                    onBack = onBack,
                )
            }
            finished != null -> {
                QuizFinishedPanel(
                    result = finished!!,
                    onBack = onBack,
                    onRetake = {
                        answers.clear()
                        currentLevelIndex.intValue = 0
                        currentQuestionIndex.intValue = 0
                        finished = null
                        retake = true
                    },
                )
            }
            else -> {
                val playContent = loaded
                val level = playContent.levels[currentLevelIndex.intValue.coerceIn(0, playContent.levels.lastIndex)]
                val questionIndex = currentQuestionIndex.intValue.coerceIn(0, level.questions.lastIndex)
                val question = level.questions[questionIndex]
                val selectedIndex = answers[question.id]
                val score = level.questions.count { item ->
                    item.correctIndex >= 0 && answers[item.id] == item.correctIndex
                }
                val answeredInLevel = level.questions.count { answers.containsKey(it.id) }
                val progress = (answeredInLevel.toFloat() / level.questions.size).coerceIn(0f, 1f)
                val isLastQuestion = questionIndex == level.questions.lastIndex
                val isLastLevel = currentLevelIndex.intValue == playContent.levels.lastIndex
                val openUntil = level.questions.indexOfFirst { !answers.containsKey(it.id) }
                    .let { if (it < 0) level.questions.lastIndex else it }

                QuizPlaySession(
                    title = playContent.title,
                    level = level,
                    question = question,
                    questionIndex = questionIndex,
                    selectedIndex = selectedIndex,
                    score = answeredInLevel,
                    progress = progress,
                    statusMessage = statusMessage,
                    openUntil = openUntil,
                    answered = { index ->
                        level.questions.getOrNull(index)?.id?.let(answers::containsKey) == true
                    },
                    isFirst = questionIndex == 0,
                    primaryLabel = when {
                        !isLastQuestion -> stringResource(Res.string.quiz_next_question)
                        !isLastLevel -> stringResource(Res.string.quiz_next_level)
                        else -> stringResource(Res.string.quiz_finish)
                    },
                    primaryEnabled = selectedIndex != null && !isSubmitting,
                    onBack = onBack,
                    revealAnswers = false,
                    onSelect = { answers[question.id] = it },
                    onPrevious = { currentQuestionIndex.intValue = questionIndex - 1 },
                    onJump = { index ->
                        if (index <= openUntil) currentQuestionIndex.intValue = index
                    },
                    onPrimary = {
                        if (!isLastQuestion) {
                            currentQuestionIndex.intValue = questionIndex + 1
                        } else {
                            val levelPercent = quizScorePercent(score, level.questions.size)
                            val totalQuestions = playContent.levels.sumOf { it.questions.size }
                            val payload = playContent.levels.flatMap { playLevel ->
                                playLevel.questions.mapNotNull { item ->
                                    val selected = answers[item.id] ?: return@mapNotNull null
                                    val optionId = item.optionIds.getOrNull(selected)?.takeIf { it > 0L }
                                        ?: return@mapNotNull null
                                    QuizAnswerItemRequest(questionId = item.id, optionId = optionId)
                                }
                            }
                            isSubmitting = true
                            val source = playContent
                            scope.launch {
                                if (!isLastLevel) {
                                    QuizRepository.recordLevelProgress(
                                        quizId = source.id,
                                        levelOrder = level.levelOrder,
                                        score = levelPercent.toDouble(),
                                        completed = false,
                                        answers = payload,
                                    ).onFailure { statusMessage = it.toUserMessage() }
                                    currentLevelIndex.intValue += 1
                                    currentQuestionIndex.intValue = 0
                                } else {
                                    val localCorrect = source.levels.sumOf { playLevel ->
                                        playLevel.questions.count { item ->
                                            item.correctIndex >= 0 && answers[item.id] == item.correctIndex
                                        }
                                    }
                                    val localPercent = quizScorePercent(localCorrect, totalQuestions)
                                    val submitted = QuizRepository.submitQuiz(
                                        quizId = source.id,
                                        answers = payload,
                                        score = localPercent.toDouble(),
                                        levelOrder = level.levelOrder,
                                    )
                                    var correction: QuizPlayContent = source
                                    QuizRepository.loadQuizCorrection(source.id).onSuccess { correction = it }
                                    val merged = correction.levels.flatMap { playLevel -> playLevel.questions }
                                    val items = source.levels.flatMap { playLevel -> playLevel.questions }.map { item ->
                                        val selectedIndex = answers[item.id]
                                        val corrected = merged.firstOrNull { it.id == item.id } ?: item
                                        val selectedLabel = selectedIndex?.let { item.options.getOrNull(it) }.orEmpty()
                                        val correctLabel = corrected.correctIndex.takeIf { it >= 0 }
                                            ?.let { corrected.options.getOrNull(it) }
                                        QuizCorrectionItem(
                                            title = item.title,
                                            selected = selectedLabel,
                                            correct = correctLabel,
                                            isCorrect = selectedIndex != null &&
                                                corrected.correctIndex >= 0 &&
                                                selectedIndex == corrected.correctIndex,
                                        )
                                    }
                                    val correctCount = submitted.getOrNull()?.correctCount
                                        ?: items.count { it.isCorrect }
                                    val percent = submitted.getOrNull()?.progressPercent?.toInt()
                                        ?: submitted.getOrNull()?.score?.toInt()
                                        ?: quizScorePercent(correctCount, totalQuestions)
                                    val passed = submitted.getOrNull()?.passed ?: (percent >= 50)
                                    submitted.onFailure { statusMessage = it.toUserMessage() }
                                    finished = QuizFinishResult(
                                        title = source.title,
                                        correct = correctCount,
                                        total = totalQuestions,
                                        percent = percent,
                                        passed = passed,
                                        items = items,
                                    )
                                }
                                isSubmitting = false
                            }
                        }
                    },
                    scrollVertical = scrollVertical,
                )
            }
        }
    }
}

private data class QuizFinishResult(
    val title: String,
    val correct: Int,
    val total: Int,
    val percent: Int,
    val passed: Boolean = percent >= 50,
    val items: List<QuizCorrectionItem> = emptyList(),
)

private data class QuizCorrectionItem(
    val title: String,
    val selected: String,
    val correct: String?,
    val isCorrect: Boolean,
)

@Composable
private fun QuizFinishedPanel(
    result: QuizFinishResult,
    onBack: () -> Unit,
    onRetake: () -> Unit = {},
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = AppDimens.ScreenHorizontal)
            .navigationBarsPadding(),
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(Res.string.action_back))
        }
        Spacer(Modifier.height(AppDimens.Space16))
        Text(
            text = stringResource(Res.string.quiz_finished_title),
            style = MaterialTheme.typography.headlineSmall,
            color = scheme.onSurface,
        )
        Spacer(Modifier.height(AppDimens.Space4))
        Text(
            text = result.title,
            style = MaterialTheme.typography.titleMedium,
            color = scheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(AppDimens.Space16))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(AppDimens.Radius16),
            color = scheme.surface,
            tonalElevation = AppDimens.Space4,
        ) {
            Column(
                Modifier.padding(AppDimens.Space16),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                StatusBadge(
                    text = stringResource(
                        if (result.passed) Res.string.quiz_passed else Res.string.quiz_failed,
                    ),
                    tone = if (result.passed) StatusBadgeTone.Success else StatusBadgeTone.Error,
                )
                Spacer(Modifier.height(AppDimens.Space12))
                ScoreBlock(score = result.percent)
                Spacer(Modifier.height(AppDimens.Space12))
                Text(
                    text = stringResource(
                        Res.string.quiz_finished_answers,
                        result.correct,
                        result.total,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(AppDimens.Space8))
                Text(
                    text = stringResource(Res.string.quiz_finished_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant,
                )
            }
        }
        if (result.items.isNotEmpty()) {
            Spacer(Modifier.height(AppDimens.Space16))
            Text(
                text = stringResource(Res.string.quiz_correction_title),
                style = MaterialTheme.typography.titleMedium,
                color = scheme.onSurface,
            )
            Spacer(Modifier.height(AppDimens.Space8))
            result.items.forEach { item ->
                Surface(
                    modifier = Modifier.fillMaxWidth().padding(bottom = AppDimens.Space8),
                    shape = RoundedCornerShape(AppDimens.Radius12),
                    color = if (item.isCorrect) scheme.tertiaryContainer else scheme.errorContainer,
                ) {
                    Column(Modifier.padding(AppDimens.Space12)) {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (item.isCorrect) scheme.onTertiaryContainer else scheme.onErrorContainer,
                        )
                        Spacer(Modifier.height(AppDimens.Space4))
                        Text(
                            text = stringResource(Res.string.quiz_your_answer, item.selected.ifBlank { "—" }),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (item.isCorrect) scheme.onTertiaryContainer else scheme.onErrorContainer,
                        )
                        if (!item.isCorrect && !item.correct.isNullOrBlank()) {
                            Text(
                                text = stringResource(Res.string.quiz_correct_answer, item.correct),
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onErrorContainer,
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(AppDimens.Space16))
        PrimaryButton(
            text = stringResource(Res.string.quiz_redo),
            onClick = onRetake,
        )
        Spacer(Modifier.height(AppDimens.Space16))
    }
}

@Composable
private fun QuizPlaySession(
    title: String,
    level: QuizPlayLevel,
    question: QuizQuestion,
    questionIndex: Int,
    selectedIndex: Int?,
    score: Int,
    progress: Float,
    statusMessage: String?,
    openUntil: Int,
    answered: (Int) -> Boolean,
    isFirst: Boolean,
    primaryLabel: String,
    primaryEnabled: Boolean,
    revealAnswers: Boolean = false,
    onBack: () -> Unit,
    onSelect: (Int) -> Unit,
    onPrevious: () -> Unit,
    onJump: (Int) -> Unit,
    onPrimary: () -> Unit,
    scrollVertical: ScrollState,
) {
    val scheme = MaterialTheme.colorScheme
    Column(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = AppDimens.Space8, vertical = AppDimens.Space4),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(Res.string.action_back))
            }
            Column(Modifier.weight(1f).padding(start = AppDimens.Space8)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${level.title} · $score/${level.questions.size}",
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        AppProgressBar(
            progress = progress,
            modifier = Modifier.padding(horizontal = AppDimens.ScreenHorizontal),
            color = scheme.primary,
            trackColor = scheme.surfaceVariant,
        )
        QuestionIndexRow(
            count = level.questions.size,
            current = questionIndex,
            answered = answered,
            openUntil = openUntil,
            onJump = onJump,
        )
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
                    .padding(top = AppDimens.Space12, bottom = AppDimens.Space16),
            ) {
                QuestionCard(
                    question = question,
                    current = questionIndex + 1,
                    total = level.questions.size,
                    selectedIndex = selectedIndex,
                    revealAnswers = revealAnswers,
                    onSelect = onSelect,
                )
                if (!statusMessage.isNullOrBlank()) {
                    Spacer(Modifier.height(AppDimens.Space12))
                    Text(
                        text = statusMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.primary,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = AppDimens.ScreenHorizontal)
                .padding(top = AppDimens.Space8, bottom = 72.dp),
            horizontalArrangement = Arrangement.spacedBy(AppDimens.Space8),
        ) {
            if (!isFirst) {
                OutlinedButton(
                    onClick = onPrevious,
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
                Text(primaryLabel, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun QuestionIndexRow(
    count: Int,
    current: Int,
    answered: (Int) -> Boolean,
    openUntil: Int,
    onJump: (Int) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            horizontal = AppDimens.ScreenHorizontal,
            vertical = AppDimens.Space8,
        ),
        horizontalArrangement = Arrangement.spacedBy(AppDimens.Space8),
    ) {
        items(count) { index ->
            val isCurrent = index == current
            val isAnswered = answered(index)
            val container = when {
                isCurrent -> scheme.primary
                isAnswered -> scheme.primaryContainer
                else -> scheme.surface
            }
            val content = when {
                isCurrent -> scheme.onPrimary
                isAnswered -> scheme.onPrimaryContainer
                else -> scheme.onSurfaceVariant
            }
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(container)
                    .border(
                        width = AppDimens.StrokeWidth,
                        color = if (isCurrent) scheme.primary else scheme.outlineVariant,
                        shape = CircleShape,
                    )
                    .clickable(enabled = index <= openUntil) { onJump(index) },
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
}

@Composable
private fun QuestionCard(
    question: QuizQuestion,
    current: Int,
    total: Int,
    selectedIndex: Int?,
    revealAnswers: Boolean,
    onSelect: (Int) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val correct = revealAnswers && selectedIndex != null &&
        question.correctIndex >= 0 && selectedIndex == question.correctIndex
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
                    text = question.category,
                    style = MaterialTheme.typography.labelLarge,
                    color = scheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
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
            Spacer(Modifier.height(AppDimens.Space16))
            question.options.forEachIndexed { index, option ->
                AnswerOption(
                    label = option,
                    index = index,
                    correctIndex = question.correctIndex,
                    selectedIndex = selectedIndex,
                    revealAnswers = revealAnswers,
                    onClick = { onSelect(index) },
                )
                if (index != question.options.lastIndex) Spacer(Modifier.height(AppDimens.Space8))
            }
            if (revealAnswers && selectedIndex != null) {
                Spacer(Modifier.height(AppDimens.Space12))
                Surface(
                    shape = RoundedCornerShape(AppDimens.Radius12),
                    color = if (correct) scheme.tertiaryContainer else scheme.errorContainer,
                ) {
                    Column(Modifier.padding(AppDimens.Space12)) {
                        Text(
                            text = if (correct) "Bonne réponse" else "À revoir",
                            style = MaterialTheme.typography.titleSmall,
                            color = if (correct) scheme.onTertiaryContainer else scheme.onErrorContainer,
                        )
                        if (question.explanation.isNotBlank()) {
                            Spacer(Modifier.height(AppDimens.Space4))
                            Text(
                                text = question.explanation,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (correct) scheme.onTertiaryContainer else scheme.onErrorContainer,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AnswerOption(
    label: String,
    index: Int,
    correctIndex: Int,
    selectedIndex: Int?,
    revealAnswers: Boolean,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val wasSelected = selectedIndex == index
    val hasAnswer = selectedIndex != null
    val isCorrect = revealAnswers && hasAnswer && correctIndex >= 0 && index == correctIndex
    val isWrongSelection = revealAnswers && wasSelected && correctIndex >= 0 && index != correctIndex
    val container = when {
        isCorrect -> scheme.tertiaryContainer
        isWrongSelection -> scheme.errorContainer
        wasSelected -> scheme.primaryContainer
        else -> scheme.surface
    }
    val content = when {
        isCorrect -> scheme.onTertiaryContainer
        isWrongSelection -> scheme.onErrorContainer
        wasSelected -> scheme.onPrimaryContainer
        else -> scheme.onSurface
    }
    val border = when {
        isCorrect -> scheme.tertiary
        isWrongSelection -> scheme.error
        wasSelected -> scheme.primary
        else -> scheme.outlineVariant
    }
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(AppDimens.Radius12))
            .background(container)
            .border(AppDimens.StrokeWidth, border, RoundedCornerShape(AppDimens.Radius12))
            .clickable(enabled = !revealAnswers, onClick = onClick)
            .padding(horizontal = AppDimens.Space12, vertical = AppDimens.Space12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(if (hasAnswer) content.copy(alpha = 0.12f) else scheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = ('A' + index).toString(),
                style = MaterialTheme.typography.labelLarge,
                color = content,
            )
        }
        Spacer(Modifier.size(AppDimens.Space12))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = content,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun PlayMessage(
    message: String,
    action: String,
    onAction: () -> Unit,
    onBack: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        Modifier
            .fillMaxSize()
            .padding(AppDimens.ScreenHorizontal),
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Retour")
        }
        Spacer(Modifier.height(AppDimens.Space16))
        Text(message, style = MaterialTheme.typography.bodyLarge, color = scheme.onSurface)
        Spacer(Modifier.height(AppDimens.Space16))
        if (action.isNotBlank() && onAction != onBack) {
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
}

@Composable
@Preview(showBackground = true, name = "Quiz en cours")
private fun QuizPlayPreview() {
    LawAppPreview {
        QuizPlaySession(
            title = "Quiz droit civil",
            level = previewLevel(),
            question = previewLevel().questions[1],
            questionIndex = 1,
            selectedIndex = 0,
            score = 0,
            progress = 0.5f,
            statusMessage = null,
            openUntil = 1,
            answered = { it == 0 },
            isFirst = false,
            primaryLabel = "Question suivante",
            primaryEnabled = true,
            onBack = {},
            onSelect = {},
            onPrevious = {},
            onJump = {},
            onPrimary = {},
            scrollVertical = rememberScrollState(),
        )
    }
}

@Composable
@Preview(showBackground = true, name = "Quiz en cours sombre")
private fun QuizPlayPreviewDark() {
    LawAppPreview(dark = true) {
        QuizPlaySession(
            title = "Quiz droit civil",
            level = previewLevel(),
            question = previewLevel().questions[0],
            questionIndex = 0,
            selectedIndex = null,
            score = 0,
            progress = 0f,
            statusMessage = null,
            openUntil = 0,
            answered = { false },
            isFirst = true,
            primaryLabel = "Question suivante",
            primaryEnabled = false,
            onBack = {},
            onSelect = {},
            onPrevious = {},
            onJump = {},
            onPrimary = {},
            scrollVertical = rememberScrollState(),
        )
    }
}

private fun previewLevel() = QuizPlayLevel(
    id = 1,
    title = "Niveau 1",
    levelOrder = 1,
    questions = listOf(
        QuizQuestion(
            id = 1,
            title = "Quel article pose le principe de la liberté contractuelle ?",
            category = "Droit civil",
            options = listOf("Article 1102", "Article 1240", "Article 6"),
            correctIndex = 0,
            explanation = "L’article 1102 du Code civil consacre la liberté contractuelle.",
        ),
        QuizQuestion(
            id = 2,
            title = "La responsabilité civile suppose une faute, un dommage et un lien de causalité.",
            category = "Droit civil",
            options = listOf("Vrai", "Faux"),
            correctIndex = 0,
            explanation = "Ce sont les trois conditions classiques de la responsabilité civile.",
        ),
    ),
)
