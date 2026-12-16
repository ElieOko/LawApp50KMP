package emy.partners.lawapp.presentation.pages.session

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import emy.partners.lawapp.data.local.AppLanguage
import emy.partners.lawapp.data.session.UserDataScope
import emy.partners.lawapp.data.remote.evaluation.EvaluationRepository
import emy.partners.lawapp.data.remote.toUserMessage
import emy.partners.lawapp.data.remote.evaluation.SubmissionHistoryItem
import emy.partners.lawapp.data.remote.quiz.QuizRepository
import emy.partners.lawapp.data.remote.quiz.QuizSummary
import emy.partners.lawapp.domain.models.EvaluationSession
import emy.partners.lawapp.presentation.settings.LocalAppUiController
import emy.partners.lawapp.presentation.ui.AppDimens
import emy.partners.lawapp.presentation.ui.LawAppPreview
import emy.partners.lawapp.presentation.ui.UnspecifiedValue
import emy.partners.lawapp.presentation.ui.components.AppCard
import emy.partners.lawapp.presentation.ui.components.BrandHeader
import emy.partners.lawapp.presentation.ui.components.EmptyState
import emy.partners.lawapp.presentation.ui.components.SkeletonList
import emy.partners.lawapp.presentation.ui.components.StatusBadge
import emy.partners.lawapp.presentation.ui.components.StatusBadgeTone
import emy.partners.lawapp.presentation.ui.components.appHorizontalSafeDrawing
import emy.partners.lawapp.presentation.ui.components.appNavigationBars
import emy.partners.lawapp.presentation.ui.formatLocalDateWithYear
import emy.partners.lawapp.presentation.ui.formatScoreValue
import emy.partners.lawapp.presentation.ui.formatSubmissionScore
import emy.partners.lawapp.presentation.ui.joinMeta
import kotlinx.coroutines.launch
import lawapp.shared.generated.resources.Res
import lawapp.shared.generated.resources.action_back
import lawapp.shared.generated.resources.action_retry
import lawapp.shared.generated.resources.badge_not_graded
import lawapp.shared.generated.resources.eval_history_answers_count
import lawapp.shared.generated.resources.eval_history_empty_message
import lawapp.shared.generated.resources.eval_history_empty_title
import lawapp.shared.generated.resources.eval_history_error
import lawapp.shared.generated.resources.eval_history_evaluations
import lawapp.shared.generated.resources.eval_history_quiz_empty
import lawapp.shared.generated.resources.eval_history_quizzes
import lawapp.shared.generated.resources.eval_history_submitted_at
import lawapp.shared.generated.resources.eval_history_subtitle
import lawapp.shared.generated.resources.eval_history_title
import lawapp.shared.generated.resources.quiz_history_progress
import lawapp.shared.generated.resources.quiz_status_done
import org.jetbrains.compose.resources.stringResource

@Composable
fun SessionHistoryPage(
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    onEvaluationClick: (EvaluationSession) -> Unit = {},
    onQuizClick: (Long) -> Unit = {},
    scrollVertical: ScrollState = rememberScrollState(),
) {
    SessionHistoryBuild(
        modifier = modifier,
        onBack = onBack,
        onEvaluationClick = onEvaluationClick,
        onQuizClick = onQuizClick,
        scrollVertical = scrollVertical,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SessionHistoryBuild(
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    onEvaluationClick: (EvaluationSession) -> Unit = {},
    onQuizClick: (Long) -> Unit = {},
    scrollVertical: ScrollState = rememberScrollState(),
) {
    val english = LocalAppUiController.current.settings.language == AppLanguage.English
    val sessionEpoch by UserDataScope.epoch.collectAsState()
    var evaluationItems by remember(sessionEpoch.generation) {
        mutableStateOf(
            EvaluationRepository.submittedHistory().map { session ->
                SubmissionHistoryItem(
                    session = session,
                    submission = EvaluationRepository.cachedMySubmission(session.id),
                )
            },
        )
    }
    var quizzes by remember(sessionEpoch.generation) { mutableStateOf(QuizRepository.history()) }
    var loading by remember { mutableStateOf(evaluationItems.isEmpty()) }
    var refreshing by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val pullState = rememberPullToRefreshState()
    val fallbackError = stringResource(Res.string.eval_history_error)

    fun applyQuizzes() {
        quizzes = QuizRepository.history()
    }

    suspend fun refresh(force: Boolean) {
        errorMessage = null
        EvaluationRepository.loadHistoryWithSubmissions(forceRefresh = force)
            .onSuccess { evaluationItems = it }
            .onFailure { error ->
                if (evaluationItems.isEmpty()) {
                    errorMessage = error.toUserMessage(fallbackError)
                }
            }
        QuizRepository.loadQuizzes(forceRefresh = force)
            .onSuccess { applyQuizzes() }
            .onFailure { applyQuizzes() }
    }

    LaunchedEffect(sessionEpoch.generation) {
        loading = evaluationItems.isEmpty()
        if (sessionEpoch.userId == null) {
            evaluationItems = emptyList()
            quizzes = emptyList()
            loading = false
            return@LaunchedEffect
        }
        refresh(force = evaluationItems.isEmpty())
        loading = false
    }

    PullToRefreshBox(
        isRefreshing = refreshing,
        onRefresh = {
            if (refreshing) return@PullToRefreshBox
            refreshing = true
            scope.launch {
                refresh(force = true)
                refreshing = false
            }
        },
        state = pullState,
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .appHorizontalSafeDrawing(),
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(scrollVertical)
                .padding(horizontal = AppDimens.ScreenHorizontal)
                .padding(top = AppDimens.Space8)
                .appNavigationBars()
                .padding(bottom = AppDimens.BottomBarHeight + AppDimens.ListBottomExtra),
        ) {
            TextButton(onClick = onBack) {
                Text(stringResource(Res.string.action_back))
            }
            BrandHeader(
                title = stringResource(Res.string.eval_history_title),
                stats = stringResource(Res.string.eval_history_subtitle),
            )
            Spacer(Modifier.height(AppDimens.Space16))

            if (loading && evaluationItems.isEmpty() && quizzes.isEmpty()) {
                SkeletonList(count = 3)
            } else if (errorMessage != null && evaluationItems.isEmpty()) {
                EmptyState(
                    title = stringResource(Res.string.eval_history_empty_title),
                    message = errorMessage ?: fallbackError,
                    actionLabel = stringResource(Res.string.action_retry),
                    onAction = {
                        loading = true
                        scope.launch {
                            refresh(force = true)
                            loading = false
                        }
                    },
                )
            } else {
                Text(
                    text = stringResource(Res.string.eval_history_evaluations),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(AppDimens.Space8))
                if (evaluationItems.isEmpty()) {
                    EmptyState(
                        title = stringResource(Res.string.eval_history_empty_title),
                        message = stringResource(Res.string.eval_history_empty_message),
                        actionLabel = null,
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(AppDimens.Space8)) {
                        evaluationItems.forEach { item ->
                            HistoryEvaluationCard(
                                item = item,
                                english = english,
                                onClick = { onEvaluationClick(item.session) },
                            )
                        }
                    }
                }

                Spacer(Modifier.height(AppDimens.Space16))
                Text(
                    text = stringResource(Res.string.eval_history_quizzes),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(AppDimens.Space8))
                if (quizzes.isEmpty()) {
                    EmptyState(
                        title = stringResource(Res.string.eval_history_quizzes),
                        message = stringResource(Res.string.eval_history_quiz_empty),
                        actionLabel = null,
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(AppDimens.Space8)) {
                        quizzes.forEach { quiz ->
                            HistoryQuizCard(
                                quiz = quiz,
                                onClick = { onQuizClick(quiz.id) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryEvaluationCard(
    item: SubmissionHistoryItem,
    english: Boolean,
    onClick: () -> Unit,
) {
    val session = item.session
    val submission = item.submission
    val scoreLabel = formatSubmissionScore(submission?.scoreQcm, submission?.totalScore)
        ?: session.score?.let(::formatScoreValue)
    val submittedAt = formatLocalDateWithYear(submission?.submittedAt, english)
        ?: formatLocalDateWithYear(session.endDate, english)
    val meta = joinMeta(
        submittedAt?.let { stringResource(Res.string.eval_history_submitted_at, it) },
        submission?.answers?.takeIf { it.isNotEmpty() }?.let {
            stringResource(Res.string.eval_history_answers_count, it.size)
        },
    )
    AppCard(onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = session.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (meta.isNotBlank()) {
                    Spacer(Modifier.height(AppDimens.Space4))
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.padding(start = AppDimens.Space8))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = scoreLabel ?: UnspecifiedValue,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (scoreLabel == null) {
                    Spacer(Modifier.height(AppDimens.Space4))
                    StatusBadge(
                        text = stringResource(Res.string.badge_not_graded),
                        tone = StatusBadgeTone.Warning,
                    )
                }
            }
        }
    }
}

@Composable
private fun HistoryQuizCard(
    quiz: QuizSummary,
    onClick: () -> Unit,
) {
    val progress = stringResource(
        Res.string.quiz_history_progress,
        quiz.highestCompletedLevelOrder,
        quiz.totalLevels,
    )
    val scoreLabel = quiz.score?.toInt()?.let(::formatScoreValue)
    AppCard(onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = quiz.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(AppDimens.Space4))
                Text(
                    text = joinMeta(quiz.notionTypeLabel, progress),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (quiz.completed) {
                    Spacer(Modifier.height(AppDimens.Space8))
                    StatusBadge(
                        text = stringResource(Res.string.quiz_status_done),
                        tone = StatusBadgeTone.Success,
                    )
                }
            }
            if (scoreLabel != null) {
                Text(
                    text = scoreLabel,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

@Composable
@Preview(showBackground = true, name = "Historique clair")
fun SessionHistoryPreview() {
    LawAppPreview { SessionHistoryBuild() }
}

@Composable
@Preview(showBackground = true, name = "Historique sombre")
fun SessionHistoryPreviewDark() {
    LawAppPreview(dark = true) { SessionHistoryBuild() }
}
