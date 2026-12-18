package emy.partners.lawapp.presentation.pages.session

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Assignment
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Label
import androidx.compose.material.icons.outlined.Timelapse
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import emy.partners.lawapp.data.session.UserDataScope
import emy.partners.lawapp.data.remote.quiz.QuizRepository
import emy.partners.lawapp.data.remote.quiz.QuizSummary
import emy.partners.lawapp.data.remote.quiz.matchesQuizQuery
import emy.partners.lawapp.data.remote.toUserMessage
import emy.partners.lawapp.data.remote.userFacingMessage
import emy.partners.lawapp.presentation.ui.AppDimens
import emy.partners.lawapp.presentation.ui.LawAppPreview
import emy.partners.lawapp.presentation.ui.components.EmptyState
import emy.partners.lawapp.presentation.ui.components.SkeletonList
import emy.partners.lawapp.presentation.ui.components.StatusBadge
import emy.partners.lawapp.presentation.ui.components.StatusBadgeTone
import emy.partners.lawapp.presentation.ui.components.appHorizontalSafeDrawing
import emy.partners.lawapp.presentation.ui.components.appNavigationBars
import emy.partners.lawapp.presentation.ui.joinMeta
import kotlinx.coroutines.launch
import lawapp.shared.generated.resources.Res
import lawapp.shared.generated.resources.action_create_quiz
import lawapp.shared.generated.resources.common_dot_separator
import lawapp.shared.generated.resources.quiz_empty_message
import lawapp.shared.generated.resources.quiz_empty_search
import lawapp.shared.generated.resources.quiz_empty_title
import lawapp.shared.generated.resources.quiz_error_message
import lawapp.shared.generated.resources.quiz_error_title
import lawapp.shared.generated.resources.quiz_search
import lawapp.shared.generated.resources.search
import lawapp.shared.generated.resources.quiz_filter_all
import lawapp.shared.generated.resources.quiz_filter_done
import lawapp.shared.generated.resources.quiz_filter_progress
import lawapp.shared.generated.resources.quiz_filter_todo
import lawapp.shared.generated.resources.quiz_levels
import lawapp.shared.generated.resources.quiz_stats_many_done
import lawapp.shared.generated.resources.quiz_stats_many_todo
import lawapp.shared.generated.resources.quiz_stats_none_done
import lawapp.shared.generated.resources.quiz_stats_none_todo
import lawapp.shared.generated.resources.quiz_stats_one_done
import lawapp.shared.generated.resources.quiz_stats_one_todo
import lawapp.shared.generated.resources.quiz_redo
import lawapp.shared.generated.resources.quiz_status_done
import lawapp.shared.generated.resources.quiz_status_progress
import lawapp.shared.generated.resources.quiz_title
import lawapp.shared.generated.resources.action_retry
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

private enum class QuizListFilter { All, Todo, Progress, Done }

@Composable
fun QuizPage(
    modifier: Modifier = Modifier,
    onQuizClick: (QuizSummary) -> Unit = {},
    onCreateClick: () -> Unit = {},
    canCreateQuizzes: Boolean = false,
    scrollVertical: ScrollState = rememberScrollState(),
) {
    val scope = rememberCoroutineScope()
    val sessionEpoch by UserDataScope.epoch.collectAsState()
    var quizzes by remember(sessionEpoch.generation) {
        mutableStateOf(QuizRepository.cachedQuizzes())
    }
    var isInitialLoading by remember(sessionEpoch.generation) { mutableStateOf(quizzes.isEmpty()) }
    var isRefreshing by remember { mutableStateOf(false) }
    var errorMessage by remember(sessionEpoch.generation) { mutableStateOf<String?>(null) }

    LaunchedEffect(sessionEpoch.generation) {
        val cached = QuizRepository.cachedQuizzes()
        quizzes = cached
        if (cached.isNotEmpty()) {
            isInitialLoading = false
        } else {
            isInitialLoading = true
        }
        if (sessionEpoch.userId == null) {
            isInitialLoading = false
            return@LaunchedEffect
        }
        val loader = if (cached.isEmpty()) {
            QuizRepository.loadQuizzes()
        } else {
            QuizRepository.refreshQuizzes()
        }
        loader
            .onSuccess {
                quizzes = it
                errorMessage = null
            }
            .onFailure {
                if (quizzes.isEmpty()) {
                    errorMessage = it.toUserMessage()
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
                        errorMessage = null
                    }
                    .onFailure {
                        if (quizzes.isEmpty()) {
                            errorMessage = it.toUserMessage()
                        }
                    }
                isRefreshing = false
            }
        },
        onQuizClick = onQuizClick,
        onCreateClick = onCreateClick,
        canCreateQuizzes = canCreateQuizzes,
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
    scrollVertical: ScrollState = rememberScrollState(),
) {
    val uniqueQuizzes = remember(quizzes) { quizzes.distinctBy { it.id } }
    var selectedFilter by remember { mutableStateOf(QuizListFilter.All) }
    var query by remember { mutableStateOf("") }
    val todoCount = uniqueQuizzes.count { !it.completed && !it.inProgress }
    val progressCount = uniqueQuizzes.count { it.inProgress && !it.completed }
    val completedCount = uniqueQuizzes.count { it.completed }
    val notionLabels = remember(uniqueQuizzes) {
        uniqueQuizzes.map { it.notionTypeLabel }.filter { it.isNotBlank() }.distinct()
    }
    var selectedNotion by remember { mutableStateOf<String?>(null) }
    val byNotion = remember(uniqueQuizzes, selectedNotion) {
        if (selectedNotion.isNullOrBlank()) uniqueQuizzes
        else uniqueQuizzes.filter { it.notionTypeLabel == selectedNotion }
    }
    val searched = remember(byNotion, query) {
        byNotion.filter { matchesQuizQuery(it, query) }
    }
    val visible = when {
        query.isNotBlank() -> searched
        selectedFilter == QuizListFilter.Todo -> byNotion.filter { !it.completed && !it.inProgress }
        selectedFilter == QuizListFilter.Progress -> byNotion.filter { it.inProgress && !it.completed }
        selectedFilter == QuizListFilter.Done -> byNotion.filter { it.completed }
        else -> byNotion
    }
    val duplicateTitles = remember(visible) {
        visible.groupingBy { it.title.trim().lowercase() }
            .eachCount()
            .filterValues { it > 1 }
            .keys
    }
    val pullState = rememberPullToRefreshState()
    val stats = quizStatsLabel(completedCount, todoCount)
    val listBottom = AppDimens.BottomBarHeight + AppDimens.ListBottomExtra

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
                        .appNavigationBars()
                        .padding(bottom = listBottom),
                ) {
                    QuizHeader(
                        title = stringResource(Res.string.quiz_title),
                        stats = quizStatsLabel(0, 0),
                        canCreate = canCreateQuizzes,
                        onCreateClick = onCreateClick,
                    )
                    Spacer(Modifier.height(AppDimens.Space16))
                    SkeletonList()
                }
            }
            errorMessage != null && uniqueQuizzes.isEmpty() -> {
                EmptyState(
                    title = stringResource(Res.string.quiz_error_title),
                    message = userFacingMessage(
                        errorMessage,
                        stringResource(Res.string.quiz_error_message),
                    ),
                    actionLabel = stringResource(Res.string.action_retry),
                    onAction = onRetry,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            else -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .appNavigationBars()
                        .padding(bottom = listBottom),
                    contentPadding = PaddingValues(),
                ) {
                    item {
                        Column(Modifier.padding(horizontal = AppDimens.ScreenHorizontal)) {
                            QuizHeader(
                                title = stringResource(Res.string.quiz_title),
                                stats = stats,
                                canCreate = canCreateQuizzes,
                                onCreateClick = onCreateClick,
                            )
                            Spacer(Modifier.height(AppDimens.Space16))
                            OutlinedTextField(
                                value = query,
                                onValueChange = { query = it },
                                label = { Text(stringResource(Res.string.quiz_search)) },
                                leadingIcon = {
                                    Icon(
                                        painter = painterResource(Res.drawable.search),
                                        contentDescription = null,
                                        modifier = Modifier.size(AppDimens.IconSize),
                                    )
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(AppDimens.Radius12),
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                                    focusedLabelColor = MaterialTheme.colorScheme.primary,
                                    cursorColor = MaterialTheme.colorScheme.primary,
                                ),
                            )
                        }
                    }
                    item {
                        Spacer(Modifier.height(AppDimens.Space16))
                        Row(
                            modifier = Modifier
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = AppDimens.Space8),
                            horizontalArrangement = Arrangement.spacedBy(AppDimens.Space8),
                        ) {
                            QuizFilterChip(
                                label = stringResource(Res.string.quiz_filter_all),
                                count = uniqueQuizzes.size,
                                selected = selectedFilter == QuizListFilter.All,
                                onClick = { selectedFilter = QuizListFilter.All },
                                icon = Icons.Outlined.Apps,
                            )
                            QuizFilterChip(
                                label = stringResource(Res.string.quiz_filter_todo),
                                count = todoCount,
                                selected = selectedFilter == QuizListFilter.Todo,
                                onClick = { selectedFilter = QuizListFilter.Todo },
                                icon = Icons.Outlined.Assignment,
                            )
                            QuizFilterChip(
                                label = stringResource(Res.string.quiz_filter_progress),
                                count = progressCount,
                                selected = selectedFilter == QuizListFilter.Progress,
                                onClick = { selectedFilter = QuizListFilter.Progress },
                                icon = Icons.Outlined.Timelapse,
                            )
                            QuizFilterChip(
                                label = stringResource(Res.string.quiz_filter_done),
                                count = completedCount,
                                selected = selectedFilter == QuizListFilter.Done,
                                onClick = { selectedFilter = QuizListFilter.Done },
                                icon = Icons.Outlined.CheckCircle,
                            )
                        }
                    }
                    if (notionLabels.size > 1) {
                        item {
                            Spacer(Modifier.height(AppDimens.Space8))
                            Row(
                                modifier = Modifier
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = AppDimens.Space8),
                                horizontalArrangement = Arrangement.spacedBy(AppDimens.Space8),
                            ) {
                                QuizFilterChip(
                                    label = stringResource(Res.string.quiz_filter_all),
                                    count = 0,
                                    selected = selectedNotion == null,
                                    onClick = { selectedNotion = null },
                                    icon = Icons.Outlined.Apps,
                                )
                                notionLabels.forEach { label ->
                                    QuizFilterChip(
                                        label = label,
                                        count = uniqueQuizzes.count { it.notionTypeLabel == label },
                                        selected = selectedNotion == label,
                                        onClick = { selectedNotion = label },
                                        icon = Icons.Outlined.Label,
                                    )
                                }
                            }
                        }
                    }
                    item { Spacer(Modifier.height(AppDimens.Space16)) }
                    if (visible.isEmpty()) {
                        item {
                            EmptyState(
                                title = stringResource(Res.string.quiz_empty_title),
                                message = stringResource(
                                    if (query.isNotBlank()) Res.string.quiz_empty_search
                                    else Res.string.quiz_empty_message
                                ),
                                actionLabel = null,
                                modifier = Modifier.padding(horizontal = AppDimens.ScreenHorizontal),
                            )
                        }
                    } else {
                        items(
                            items = visible,
                            key = { it.id },
                        ) { quiz ->
                            QuizListCard(
                                quiz = quiz,
                                distinguish = quiz.title.trim().lowercase() in duplicateTitles,
                                onClick = { onQuizClick(quiz) },
                                modifier = Modifier
                                    .padding(horizontal = AppDimens.ScreenHorizontal)
                                    .padding(bottom = AppDimens.Space8),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun quizStatsLabel(completed: Int, todo: Int): String {
    val done = when (completed) {
        0 -> stringResource(Res.string.quiz_stats_none_done)
        1 -> stringResource(Res.string.quiz_stats_one_done)
        else -> stringResource(Res.string.quiz_stats_many_done, completed)
    }
    val remaining = when (todo) {
        0 -> stringResource(Res.string.quiz_stats_none_todo)
        1 -> stringResource(Res.string.quiz_stats_one_todo)
        else -> stringResource(Res.string.quiz_stats_many_todo, todo)
    }
    return stringResource(Res.string.common_dot_separator, done, remaining)
}

@Composable
private fun QuizHeader(
    title: String,
    stats: String,
    canCreate: Boolean,
    onCreateClick: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppDimens.Space8),
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stats,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (canCreate) {
            FilledTonalIconButton(
                onClick = onCreateClick,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = stringResource(Res.string.action_create_quiz),
                )
            }
        }
    }
}

@Composable
private fun QuizFilterChip(
    label: String,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit,
    icon: ImageVector,
) {
    val scheme = MaterialTheme.colorScheme
    val text = if (count > 0) {
        stringResource(Res.string.common_dot_separator, label, count.toString())
    } else {
        label
    }
    FilterChip(
        selected = selected,
        onClick = onClick,
        leadingIcon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
        },
        label = {
            Text(text = text, style = MaterialTheme.typography.labelLarge)
        },
        shape = RoundedCornerShape(AppDimens.Radius12),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = scheme.outline,
            selectedBorderColor = scheme.primary,
            disabledBorderColor = scheme.outline,
            disabledSelectedBorderColor = scheme.primary,
            borderWidth = AppDimens.StrokeWidth,
            selectedBorderWidth = AppDimens.StrokeWidth,
        ),
        colors = FilterChipDefaults.filterChipColors(
            containerColor = scheme.surface,
            labelColor = scheme.onSurface,
            iconColor = scheme.onSurface,
            selectedContainerColor = scheme.primary,
            selectedLabelColor = scheme.onPrimary,
            selectedLeadingIconColor = scheme.onPrimary,
        ),
    )
}

@Composable
private fun QuizListCard(
    quiz: QuizSummary,
    distinguish: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val levels = if (quiz.totalLevels > 0) stringResource(Res.string.quiz_levels, quiz.totalLevels) else null
    val extra = quiz.description.takeIf { distinguish && it.isNotBlank() }
    val subtitle = joinMeta(
        when {
            quiz.completed -> stringResource(Res.string.quiz_status_done)
            quiz.inProgress -> stringResource(Res.string.quiz_status_progress)
            else -> quiz.notionTypeLabel.takeIf { it.isNotBlank() }
        },
        extra,
        levels,
    )
    val score = quiz.score?.toInt()
    OutlinedCard(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(AppDimens.Radius12),
        colors = CardDefaults.outlinedCardColors(containerColor = scheme.surface),
        border = BorderStroke(AppDimens.StrokeWidth, scheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(AppDimens.Space12),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppDimens.Space12),
        ) {
            Box(
                modifier = Modifier
                    .size(AppDimens.StatusIcon)
                    .clip(CircleShape)
                    .background(scheme.tertiaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = null,
                    tint = scheme.onTertiaryContainer,
                    modifier = Modifier.size(AppDimens.IconSizeSmall),
                )
            }
            Column(Modifier.weight(1f)) {
                Text(
                    text = quiz.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = scheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            when {
                quiz.completed -> StatusBadge(
                    text = stringResource(Res.string.quiz_redo),
                    tone = StatusBadgeTone.Neutral,
                )
                score != null -> StatusBadge(
                    text = "$score %",
                    tone = StatusBadgeTone.Neutral,
                )
            }
        }
    }
}

@Composable
@Preview(showBackground = true, name = "Quiz clair")
fun QuizPreview() {
    LawAppPreview {
        QuizBuild(quizzes = previewQuizzes(), canCreateQuizzes = true)
    }
}

@Composable
@Preview(showBackground = true, name = "Quiz sombre")
fun QuizPreviewDark() {
    LawAppPreview(dark = true) {
        QuizBuild(quizzes = previewQuizzes(), canCreateQuizzes = true)
    }
}

@Composable
@Preview(showBackground = true, name = "Quiz vide")
fun QuizPreviewEmpty() {
    LawAppPreview {
        QuizBuild(quizzes = emptyList())
    }
}

@Composable
@Preview(showBackground = true, name = "Quiz vide sombre")
fun QuizPreviewEmptyDark() {
    LawAppPreview(dark = true) {
        QuizBuild(quizzes = emptyList())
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
        inProgress = true,
        status = "IN_PROGRESS",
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
