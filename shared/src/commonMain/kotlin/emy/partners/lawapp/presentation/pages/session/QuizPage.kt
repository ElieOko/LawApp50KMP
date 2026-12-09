package emy.partners.lawapp.presentation.pages.session

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import emy.partners.lawapp.data.remote.quiz.QuizRepository
import emy.partners.lawapp.data.remote.quiz.QuizSummary
import emy.partners.lawapp.presentation.ui.AppDimens
import emy.partners.lawapp.presentation.ui.LawAppPreview
import emy.partners.lawapp.data.remote.quiz.QuizNotionTypeProgressDto
import emy.partners.lawapp.presentation.ui.components.AppCard
import emy.partners.lawapp.presentation.ui.components.AppFilterChip
import emy.partners.lawapp.presentation.ui.components.BrandHeader
import emy.partners.lawapp.presentation.ui.components.EmptyState
import emy.partners.lawapp.presentation.ui.components.HiddenProgressBar
import emy.partners.lawapp.presentation.ui.components.PrimaryButton
import emy.partners.lawapp.presentation.ui.components.SkeletonList
import emy.partners.lawapp.presentation.ui.components.StatusBadge
import emy.partners.lawapp.presentation.ui.components.StatusBadgeTone
import emy.partners.lawapp.presentation.ui.components.TonalButton
import emy.partners.lawapp.presentation.ui.components.appHorizontalSafeDrawing
import emy.partners.lawapp.presentation.ui.components.appNavigationBars
import emy.partners.lawapp.presentation.ui.joinMeta
import kotlinx.coroutines.launch
import lawapp.shared.generated.resources.Res
import lawapp.shared.generated.resources.action_create_quiz
import lawapp.shared.generated.resources.action_resume
import lawapp.shared.generated.resources.action_retry
import lawapp.shared.generated.resources.action_start
import lawapp.shared.generated.resources.quiz_empty_message
import lawapp.shared.generated.resources.quiz_empty_title
import lawapp.shared.generated.resources.quiz_error_message
import lawapp.shared.generated.resources.quiz_error_title
import lawapp.shared.generated.resources.quiz_filter_all
import lawapp.shared.generated.resources.quiz_filter_done
import lawapp.shared.generated.resources.quiz_filter_todo
import lawapp.shared.generated.resources.quiz_levels
import lawapp.shared.generated.resources.quiz_notion_progress
import lawapp.shared.generated.resources.quiz_score_value
import lawapp.shared.generated.resources.quiz_stats
import lawapp.shared.generated.resources.quiz_title
import org.jetbrains.compose.resources.stringResource

private enum class QuizListFilter { All, Todo, Done }

@Composable
fun QuizPage(
    modifier: Modifier = Modifier,
    onQuizClick: (QuizSummary) -> Unit = {},
    onCreateClick: () -> Unit = {},
    canCreateQuizzes: Boolean = false,
    scrollVertical: ScrollState = rememberScrollState(),
) {
    val scope = rememberCoroutineScope()
    var quizzes by remember { mutableStateOf(QuizRepository.cachedQuizzes()) }
    var notionProgress by remember { mutableStateOf(QuizRepository.cachedNotionProgress()) }
    var isInitialLoading by remember { mutableStateOf(quizzes.isEmpty()) }
    var isRefreshing by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        val cached = QuizRepository.cachedQuizzes()
        if (cached.isNotEmpty()) {
            quizzes = cached
            isInitialLoading = false
        }
        val loader = if (cached.isEmpty()) {
            QuizRepository.loadQuizzes()
        } else {
            QuizRepository.refreshQuizzes()
        }
        loader
            .onSuccess {
                quizzes = it
                notionProgress = QuizRepository.cachedNotionProgress()
                errorMessage = null
            }
            .onFailure {
                if (quizzes.isEmpty()) {
                    errorMessage = it.message
                }
            }
        isInitialLoading = false
    }

    QuizBuild(
        modifier = modifier,
        quizzes = quizzes,
        isLoading = isInitialLoading,
        isRefreshing = isRefreshing,
        errorMessage = errorMessage,
        onRetry = {
            isRefreshing = true
            scope.launch {
                QuizRepository.refreshQuizzes()
                    .onSuccess {
                        quizzes = it
                        notionProgress = QuizRepository.cachedNotionProgress()
                        errorMessage = null
                    }
                    .onFailure {
                        if (quizzes.isEmpty()) {
                            errorMessage = it.message
                        }
                    }
                isRefreshing = false
            }
        },
        onQuizClick = onQuizClick,
        onCreateClick = onCreateClick,
        canCreateQuizzes = canCreateQuizzes,
        notionProgress = notionProgress,
        scrollVertical = scrollVertical,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuizBuild(
    modifier: Modifier = Modifier,
    quizzes: List<QuizSummary> = emptyList(),
    isLoading: Boolean = false,
    isRefreshing: Boolean = false,
    errorMessage: String? = null,
    onRetry: () -> Unit = {},
    onQuizClick: (QuizSummary) -> Unit = {},
    onCreateClick: () -> Unit = {},
    canCreateQuizzes: Boolean = false,
    notionProgress: List<QuizNotionTypeProgressDto> = emptyList(),
    scrollVertical: ScrollState = rememberScrollState(),
) {
    val uniqueQuizzes = remember(quizzes) { quizzes.distinctBy { it.id } }
    var selectedFilter by remember { mutableStateOf(QuizListFilter.All) }
    val todoCount = uniqueQuizzes.count { !it.completed }
    val completedCount = uniqueQuizzes.count { it.completed }
    val visible = when (selectedFilter) {
        QuizListFilter.All -> uniqueQuizzes
        QuizListFilter.Todo -> uniqueQuizzes.filter { !it.completed }
        QuizListFilter.Done -> uniqueQuizzes.filter { it.completed }
    }
    val pullState = rememberPullToRefreshState()

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRetry,
        state = pullState,
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .appHorizontalSafeDrawing(),
    ) {
        when {
            isLoading -> {
                Column(
                    Modifier
                        .fillMaxSize()
                        .padding(horizontal = AppDimens.ScreenHorizontal)
                        .padding(top = AppDimens.Space8)
                        .appNavigationBars()
                        .padding(bottom = AppDimens.BottomBarHeight + AppDimens.ListBottomExtra),
                ) {
                    BrandHeader(
                        title = stringResource(Res.string.quiz_title),
                        stats = stringResource(Res.string.quiz_stats, 0, 0),
                    )
                    Spacer(Modifier.height(AppDimens.Space16))
                    SkeletonList()
                }
            }
            errorMessage != null && uniqueQuizzes.isEmpty() -> {
                EmptyState(
                    title = stringResource(Res.string.quiz_error_title),
                    message = errorMessage.ifBlank { stringResource(Res.string.quiz_error_message) },
                    actionLabel = stringResource(Res.string.action_retry),
                    onAction = onRetry,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            else -> {
                Column(
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(scrollVertical)
                        .padding(horizontal = AppDimens.ScreenHorizontal)
                        .padding(top = AppDimens.Space8)
                        .appNavigationBars()
                        .padding(bottom = AppDimens.BottomBarHeight + AppDimens.ListBottomExtra),
                ) {
                    BrandHeader(
                        title = stringResource(Res.string.quiz_title),
                        stats = stringResource(Res.string.quiz_stats, todoCount, completedCount),
                    )
                    if (notionProgress.isNotEmpty()) {
                        Spacer(Modifier.height(AppDimens.Space12))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(AppDimens.Space8),
                        ) {
                            notionProgress.forEach { item ->
                                val label = item.notionType?.label?.takeIf { it.isNotBlank() }
                                    ?: item.notionType?.code?.takeIf { it.isNotBlank() }
                                if (label != null) {
                                    StatusBadge(
                                        text = stringResource(
                                            Res.string.quiz_notion_progress,
                                            label,
                                            (item.progressPercent ?: 0.0).toInt(),
                                        ),
                                        tone = StatusBadgeTone.Info,
                                    )
                                }
                            }
                        }
                    }
                    if (canCreateQuizzes) {
                        Spacer(Modifier.height(AppDimens.Space12))
                        TonalButton(
                            text = stringResource(Res.string.action_create_quiz),
                            onClick = onCreateClick,
                        )
                    }
                    Spacer(Modifier.height(AppDimens.Space16))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(AppDimens.Space8),
                    ) {
                        AppFilterChip(
                            label = stringResource(Res.string.quiz_filter_all),
                            selected = selectedFilter == QuizListFilter.All,
                            onClick = { selectedFilter = QuizListFilter.All },
                            count = uniqueQuizzes.size,
                        )
                        AppFilterChip(
                            label = stringResource(Res.string.quiz_filter_todo),
                            selected = selectedFilter == QuizListFilter.Todo,
                            onClick = { selectedFilter = QuizListFilter.Todo },
                            count = todoCount,
                        )
                        AppFilterChip(
                            label = stringResource(Res.string.quiz_filter_done),
                            selected = selectedFilter == QuizListFilter.Done,
                            onClick = { selectedFilter = QuizListFilter.Done },
                            count = completedCount,
                        )
                    }
                    Spacer(Modifier.height(AppDimens.Space16))
                    if (visible.isEmpty()) {
                        EmptyState(
                            title = stringResource(Res.string.quiz_empty_title),
                            message = stringResource(Res.string.quiz_empty_message),
                            actionLabel = null,
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(AppDimens.Space12)) {
                            visible.forEach { quiz ->
                                QuizCard(quiz = quiz, onClick = { onQuizClick(quiz) })
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuizCard(
    quiz: QuizSummary,
    onClick: () -> Unit,
) {
    val inProgress = !quiz.completed && (quiz.highestCompletedLevelOrder > 0 || quiz.progressPercent > 0f)
    val actionLabel = if (inProgress) {
        stringResource(Res.string.action_resume)
    } else {
        stringResource(Res.string.action_start)
    }
    val meta = joinMeta(
        if (quiz.totalLevels > 0) stringResource(Res.string.quiz_levels, quiz.totalLevels) else null,
        quiz.score?.toInt()?.let { stringResource(Res.string.quiz_score_value, it) },
    )
    AppCard(onClick = onClick) {
        if (quiz.notionTypeLabel.isNotBlank()) {
            StatusBadge(
                text = quiz.notionTypeLabel,
                tone = StatusBadgeTone.Info,
            )
            Spacer(Modifier.height(AppDimens.Space8))
        }
        Text(
            text = quiz.title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (quiz.description.isNotBlank()) {
            Spacer(Modifier.height(AppDimens.Space4))
            Text(
                text = quiz.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (meta.isNotBlank()) {
            Spacer(Modifier.height(AppDimens.Space4))
            Text(
                text = meta,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        HiddenProgressBar(
            progress = quiz.progressPercent,
            modifier = Modifier.padding(top = AppDimens.Space12),
        )
        Spacer(Modifier.height(AppDimens.Space12))
        PrimaryButton(text = actionLabel, onClick = onClick)
    }
}

@Composable
@Preview(showBackground = true, name = "Quiz clair")
fun QuizPreview() {
    LawAppPreview {
        QuizBuild(quizzes = previewQuizzes())
    }
}

@Composable
@Preview(showBackground = true, name = "Quiz sombre")
fun QuizPreviewDark() {
    LawAppPreview(dark = true) {
        QuizBuild(quizzes = previewQuizzes())
    }
}

private fun previewQuizzes() = listOf(
    QuizSummary(
        id = 1,
        title = "Quiz droit civil",
        description = "Contrats et obligations",
        notionTypeId = 1,
        notionTypeLabel = "Droit civil",
        totalLevels = 3,
        highestCompletedLevelOrder = 1,
        progressPercent = 0.33f,
    ),
    QuizSummary(
        id = 2,
        title = "Quiz droit civil",
        description = "Même titre, autre catégorie",
        notionTypeId = 2,
        notionTypeLabel = "Procédure",
        totalLevels = 2,
        highestCompletedLevelOrder = 0,
        progressPercent = 0f,
    ),
    QuizSummary(
        id = 3,
        title = "Quiz terminé",
        description = "",
        notionTypeId = 1,
        notionTypeLabel = "Droit civil",
        totalLevels = 4,
        highestCompletedLevelOrder = 4,
        progressPercent = 1f,
        completed = true,
    ),
)
