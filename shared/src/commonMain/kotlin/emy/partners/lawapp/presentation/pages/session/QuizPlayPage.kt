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
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.FilledTonalIconButton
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
import emy.partners.lawapp.data.remote.quiz.QuizPlayContent
import emy.partners.lawapp.data.remote.quiz.QuizPlayLevel
import emy.partners.lawapp.data.remote.notification.NotificationRepository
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
import lawapp.shared.generated.resources.quiz_finish
import lawapp.shared.generated.resources.quiz_finished_answers
import lawapp.shared.generated.resources.quiz_finished_message
import lawapp.shared.generated.resources.quiz_finished_title
import lawapp.shared.generated.resources.quiz_next_level
import lawapp.shared.generated.resources.quiz_next_question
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
            finished != null -> {
                QuizFinishedPanel(
                    result = finished!!,
                    onBack = onBack,
                )
            }
            else -> {
                val level = loaded.levels[currentLevelIndex.intValue.coerceIn(0, loaded.levels.lastIndex)]
                val questionIndex = currentQuestionIndex.intValue.coerceIn(0, level.questions.lastIndex)
                val question = level.questions[questionIndex]
                val selectedIndex = answers[question.id]
                val score = level.questions.count { item -> answers[item.id] == item.correctIndex }
                val answeredInLevel = level.questions.count { answers.containsKey(it.id) }
                val progress = (answeredInLevel.toFloat() / level.questions.size).coerceIn(0f, 1f)
                val isLastQuestion = questionIndex == level.questions.lastIndex
                val isLastLevel = currentLevelIndex.intValue == loaded.levels.lastIndex
                val openUntil = level.questions.indexOfFirst { !answers.containsKey(it.id) }
                    .let { if (it < 0) level.questions.lastIndex else it }

                QuizPlaySession(
                    title = loaded.title,
                    level = level,
                    question = question,
                    questionIndex = questionIndex,
                    selectedIndex = selectedIndex,
                    score = score,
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
                            val totalQuestions = loaded.levels.sumOf { it.questions.size }
                            val totalCorrect = loaded.levels.sumOf { item ->
                                item.questions.count { answers[it.id] == it.correctIndex }
                            }
                            val quizPercent = quizScorePercent(totalCorrect, totalQuestions)
                            isSubmitting = true
                            scope.launch {
                                QuizRepository.recordLevelProgress(
                                    quizId = loaded.id,
                                    levelOrder = level.levelOrder,
                                    score = if (isLastLevel) quizPercent.toDouble() else levelPercent.toDouble(),
                                    completed = isLastLevel,
                                ).onFailure {
                                    if (!isLastLevel) {
                                        statusMessage = it.toUserMessage()
                                    }
                                }
                                if (isLastLevel) {
                                    NotificationRepository.recordQuizCompleted(loaded.id, loaded.title)
                                    finished = QuizFinishResult(
                                        title = loaded.title,
                                        correct = totalCorrect,
                                        total = totalQuestions,
                                        percent = quizPercent,
                                    )
                                } else {
                                    currentLevelIndex.intValue += 1
                                    currentQuestionIndex.intValue = 0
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
)

@Composable
private fun QuizFinishedPanel(
    result: QuizFinishResult,
    onBack: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = AppDimens.ScreenHorizontal)
            .navigationBarsPadding(),
    ) {
        FilledTonalIconButton(
            onClick = onBack,
            colors = IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = scheme.primaryContainer,
                contentColor = scheme.onPrimaryContainer,
            ),
        ) {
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
                    text = stringResource(Res.string.quiz_status_done),
                    tone = StatusBadgeTone.Success,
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
        Spacer(Modifier.weight(1f))
        PrimaryButton(
            text = stringResource(Res.string.action_back),
            onClick = onBack,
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
            FilledTonalIconButton(
                onClick = onBack,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = scheme.primaryContainer,
                    contentColor = scheme.onPrimaryContainer,
                ),
            ) {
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
    onSelect: (Int) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val correct = selectedIndex == question.correctIndex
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
                    onClick = { onSelect(index) },
                )
                if (index != question.options.lastIndex) Spacer(Modifier.height(AppDimens.Space8))
            }
            if (selectedIndex != null) {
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
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val wasSelected = selectedIndex == index
    val hasAnswer = selectedIndex != null
    val isCorrect = hasAnswer && index == correctIndex
    val container = when {
        isCorrect -> scheme.tertiaryContainer
        wasSelected -> scheme.errorContainer
        else -> scheme.surface
    }
    val content = when {
        isCorrect -> scheme.onTertiaryContainer
        wasSelected -> scheme.onErrorContainer
        else -> scheme.onSurface
    }
    val border = when {
        isCorrect -> scheme.tertiary
        wasSelected -> scheme.error
        else -> scheme.outlineVariant
    }
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(AppDimens.Radius12))
            .background(container)
            .border(AppDimens.StrokeWidth, border, RoundedCornerShape(AppDimens.Radius12))
            .clickable(enabled = !hasAnswer, onClick = onClick)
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
        FilledTonalIconButton(
            onClick = onBack,
            colors = IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = scheme.primaryContainer,
                contentColor = scheme.onPrimaryContainer,
            ),
        ) {
            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Retour")
        }
        Spacer(Modifier.height(AppDimens.Space16))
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
