package emy.partners.lawapp.presentation.pages.session

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import emy.partners.lawapp.data.Constants
import emy.partners.lawapp.data.remote.evaluation.EvaluationRepository
import emy.partners.lawapp.domain.models.EvaluationHubFilter
import emy.partners.lawapp.domain.models.EvaluationSession
import emy.partners.lawapp.domain.models.EvaluationStatus
import emy.partners.lawapp.domain.models.buildEvaluationHub
import emy.partners.lawapp.presentation.ui.AppDimens
import emy.partners.lawapp.presentation.ui.LawAppPreview
import emy.partners.lawapp.presentation.ui.components.AppCard
import emy.partners.lawapp.presentation.ui.components.BrandHeader
import emy.partners.lawapp.presentation.ui.components.AppFilterChip
import emy.partners.lawapp.presentation.ui.components.EmptyState
import emy.partners.lawapp.presentation.ui.components.FieldError
import emy.partners.lawapp.presentation.ui.components.ListRow
import emy.partners.lawapp.presentation.ui.formatScoreValue
import emy.partners.lawapp.presentation.ui.components.PrimaryButton
import emy.partners.lawapp.presentation.ui.components.SkeletonList
import emy.partners.lawapp.presentation.ui.components.StatusBadgeTone
import emy.partners.lawapp.presentation.ui.components.StatusDot
import emy.partners.lawapp.presentation.ui.components.TonalButton
import emy.partners.lawapp.presentation.ui.components.appHorizontalSafeDrawing
import emy.partners.lawapp.presentation.ui.components.appNavigationBars
import emy.partners.lawapp.presentation.ui.formatLocalDateShort
import emy.partners.lawapp.presentation.ui.joinMeta
import kotlinx.coroutines.launch
import lawapp.shared.generated.resources.Res
import lawapp.shared.generated.resources.action_classrooms
import lawapp.shared.generated.resources.action_create_evaluation
import lawapp.shared.generated.resources.action_history
import lawapp.shared.generated.resources.action_retry
import lawapp.shared.generated.resources.action_unlock
import lawapp.shared.generated.resources.eval_closed_on
import lawapp.shared.generated.resources.eval_code_empty
import lawapp.shared.generated.resources.eval_code_label
import lawapp.shared.generated.resources.eval_empty_message
import lawapp.shared.generated.resources.eval_empty_title
import lawapp.shared.generated.resources.eval_error_message
import lawapp.shared.generated.resources.eval_error_title
import lawapp.shared.generated.resources.eval_filter_created
import lawapp.shared.generated.resources.eval_filter_done
import lawapp.shared.generated.resources.eval_filter_for_you
import lawapp.shared.generated.resources.eval_filter_in_progress
import lawapp.shared.generated.resources.eval_history_link
import lawapp.shared.generated.resources.eval_join_code
import lawapp.shared.generated.resources.eval_search
import lawapp.shared.generated.resources.eval_see_more_count
import lawapp.shared.generated.resources.eval_stats
import lawapp.shared.generated.resources.eval_status_available
import lawapp.shared.generated.resources.eval_status_done
import lawapp.shared.generated.resources.eval_status_in_progress
import lawapp.shared.generated.resources.eval_title
import lawapp.shared.generated.resources.eval_until
import lawapp.shared.generated.resources.search
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun EvaluationPage(
    modifier: Modifier = Modifier,
    onEvaluationClick: (EvaluationSession) -> Unit = {},
    onCreateClick: () -> Unit = {},
    onOpenClassrooms: () -> Unit = {},
    onOpenHistory: () -> Unit = {},
    canCreateEvaluations: Boolean = false,
    scrollVertical: ScrollState = rememberScrollState(),
) {
    val scope = rememberCoroutineScope()
    var evaluations by remember { mutableStateOf(EvaluationRepository.cachedSessions()) }
    var isInitialLoading by remember { mutableStateOf(evaluations.isEmpty()) }
    var isRefreshing by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var accessCode by remember { mutableStateOf("") }
    var codeMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        val cached = EvaluationRepository.cachedSessions()
        if (cached.isNotEmpty()) {
            evaluations = cached
            isInitialLoading = false
        }
        val loader = if (cached.isEmpty()) {
            EvaluationRepository.loadEvaluations()
        } else {
            EvaluationRepository.refreshEvaluations()
        }
        loader
            .onSuccess {
                evaluations = it
                errorMessage = null
            }
            .onFailure {
                if (evaluations.isEmpty()) {
                    errorMessage = it.message
                }
            }
        isInitialLoading = false
    }

    EvaluationBuild(
        modifier = modifier,
        evaluations = evaluations,
        forMeIds = EvaluationRepository.forMeIds(),
        mineIds = EvaluationRepository.mineIds(),
        isLoading = isInitialLoading,
        isRefreshing = isRefreshing,
        errorMessage = errorMessage,
        onRetry = {
            isRefreshing = true
            scope.launch {
                EvaluationRepository.refreshEvaluations()
                    .onSuccess {
                        evaluations = it
                        errorMessage = null
                    }
                    .onFailure {
                        if (evaluations.isEmpty()) {
                            errorMessage = it.message
                        }
                    }
                isRefreshing = false
            }
        },
        onEvaluationClick = onEvaluationClick,
        onCreateClick = onCreateClick,
        onOpenClassrooms = onOpenClassrooms,
        onOpenHistory = onOpenHistory,
        canCreateEvaluations = canCreateEvaluations,
        accessCode = accessCode,
        onAccessCodeChange = {
            accessCode = it
            codeMessage = null
        },
        codeMessage = codeMessage,
        onUnlockByCode = {
            val typed = accessCode
            scope.launch {
                EvaluationRepository.unlockByAccessCode(typed)
                    .onSuccess {
                        evaluations = EvaluationRepository.cachedSessions()
                        codeMessage = null
                        onEvaluationClick(it)
                    }
                    .onFailure {
                        codeMessage = it.message
                    }
            }
        },
        scrollVertical = scrollVertical,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EvaluationBuild(
    modifier: Modifier = Modifier,
    evaluations: List<EvaluationSession> = Constants.evaluations,
    forMeIds: Set<Long> = emptySet(),
    mineIds: Set<Long> = emptySet(),
    isLoading: Boolean = false,
    isRefreshing: Boolean = false,
    errorMessage: String? = null,
    onRetry: () -> Unit = {},
    onEvaluationClick: (EvaluationSession) -> Unit = {},
    onCreateClick: () -> Unit = {},
    onOpenClassrooms: () -> Unit = {},
    onOpenHistory: () -> Unit = {},
    canCreateEvaluations: Boolean = false,
    accessCode: String = "",
    onAccessCodeChange: (String) -> Unit = {},
    codeMessage: String? = null,
    onUnlockByCode: () -> Unit = {},
    scrollVertical: ScrollState = rememberScrollState(),
) {
    val pullState = rememberPullToRefreshState()
    var query by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf<EvaluationHubFilter?>(null) }
    var expanded by remember { mutableStateOf(false) }
    var codeError by remember { mutableStateOf<String?>(null) }
    val hub = remember(evaluations, query, selectedFilter, expanded, forMeIds, mineIds) {
        buildEvaluationHub(
            sessions = evaluations,
            query = query,
            selected = selectedFilter,
            forMeIds = forMeIds,
            mineIds = mineIds,
            expanded = expanded,
        )
    }
    val emptyCodeError = stringResource(Res.string.eval_code_empty)
    val unlockReady = accessCode.isNotBlank()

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
                        title = stringResource(Res.string.eval_title),
                        stats = stringResource(Res.string.eval_stats, 0, 0),
                    )
                    Spacer(Modifier.height(AppDimens.Space16))
                    SkeletonList()
                }
            }
            errorMessage != null && evaluations.isEmpty() -> {
                EmptyState(
                    title = stringResource(Res.string.eval_error_title),
                    message = errorMessage.ifBlank { stringResource(Res.string.eval_error_message) },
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
                        title = stringResource(Res.string.eval_title),
                        stats = stringResource(
                            Res.string.eval_stats,
                            hub.inProgressCount,
                            hub.completedCount,
                        ),
                    )
                    if (canCreateEvaluations) {
                        Spacer(Modifier.height(AppDimens.Space12))
                        PrimaryButton(
                            text = stringResource(Res.string.action_create_evaluation),
                            onClick = onCreateClick,
                        )
                        Spacer(Modifier.height(AppDimens.Space8))
                        Row(horizontalArrangement = Arrangement.spacedBy(AppDimens.Space8)) {
                            TonalButton(
                                text = stringResource(Res.string.action_classrooms),
                                onClick = onOpenClassrooms,
                                modifier = Modifier.weight(1f),
                            )
                            TonalButton(
                                text = stringResource(Res.string.action_history),
                                onClick = onOpenHistory,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    Spacer(Modifier.height(AppDimens.Space16))
                    AppCard {
                        Text(
                            text = stringResource(Res.string.eval_join_code),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(Modifier.height(AppDimens.Space12))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(AppDimens.Space8),
                        ) {
                            OutlinedTextField(
                                value = accessCode,
                                onValueChange = {
                                    onAccessCodeChange(it)
                                    codeError = null
                                },
                                label = { Text(stringResource(Res.string.eval_code_label)) },
                                singleLine = true,
                                isError = codeError != null,
                                shape = RoundedCornerShape(AppDimens.Radius12),
                                modifier = Modifier.weight(1f),
                            )
                            PrimaryButton(
                                text = stringResource(Res.string.action_unlock),
                                onClick = {
                                    if (!unlockReady) {
                                        codeError = emptyCodeError
                                    } else {
                                        codeError = null
                                        onUnlockByCode()
                                    }
                                },
                                visuallyEnabled = unlockReady,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(top = AppDimens.Space4),
                            )
                        }
                        FieldError(codeError ?: codeMessage)
                    }
                    Spacer(Modifier.height(AppDimens.Space16))
                    OutlinedTextField(
                        value = query,
                        onValueChange = {
                            query = it
                            expanded = false
                        },
                        label = { Text(stringResource(Res.string.eval_search)) },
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
                    )
                    Spacer(Modifier.height(AppDimens.Space12))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(AppDimens.Space8),
                    ) {
                        AppFilterChip(
                            label = stringResource(Res.string.eval_filter_for_you),
                            count = hub.forYouCount,
                            selected = hub.selected == EvaluationHubFilter.ForYou,
                            onClick = {
                                selectedFilter = EvaluationHubFilter.ForYou
                                expanded = false
                            },
                        )
                        AppFilterChip(
                            label = stringResource(Res.string.eval_filter_in_progress),
                            count = hub.inProgressCount,
                            selected = hub.selected == EvaluationHubFilter.InProgress,
                            onClick = {
                                selectedFilter = EvaluationHubFilter.InProgress
                                expanded = false
                            },
                        )
                        AppFilterChip(
                            label = stringResource(Res.string.eval_filter_done),
                            count = hub.completedCount,
                            selected = hub.selected == EvaluationHubFilter.Completed,
                            onClick = {
                                selectedFilter = EvaluationHubFilter.Completed
                                expanded = false
                            },
                        )
                        if (hub.availableFilters.contains(EvaluationHubFilter.Created)) {
                            AppFilterChip(
                                label = stringResource(Res.string.eval_filter_created),
                                count = hub.createdCount,
                                selected = hub.selected == EvaluationHubFilter.Created,
                                onClick = {
                                    selectedFilter = EvaluationHubFilter.Created
                                    expanded = false
                                },
                            )
                        }
                    }
                    Spacer(Modifier.height(AppDimens.Space16))
                    if (hub.visibleItems.isEmpty()) {
                        EmptyState(
                            title = stringResource(Res.string.eval_empty_title),
                            message = stringResource(Res.string.eval_empty_message),
                            actionLabel = null,
                        )
                    } else {
                        AppCard(contentPadding = androidx.compose.foundation.layout.PaddingValues(AppDimens.Space8)) {
                            hub.visibleItems.forEach { evaluation ->
                                EvaluationListRow(
                                    evaluation = evaluation,
                                    onClick = { onEvaluationClick(evaluation) },
                                )
                            }
                        }
                        if (hub.hiddenCount > 0) {
                            Spacer(Modifier.height(AppDimens.Space12))
                            TonalButton(
                                text = stringResource(Res.string.eval_see_more_count, hub.hiddenCount),
                                onClick = { expanded = true },
                            )
                        }
                    }
                    Spacer(Modifier.height(AppDimens.Space8))
                    TextButton(
                        onClick = onOpenHistory,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = AppDimens.MinTouch),
                    ) {
                        Text(stringResource(Res.string.eval_history_link))
                    }
                }
            }
        }
    }
}

@Composable
private fun EvaluationListRow(
    evaluation: EvaluationSession,
    onClick: () -> Unit,
) {
    val completed = evaluation.status == EvaluationStatus.Completed || evaluation.alreadySubmitted
    val inProgress = !completed && (evaluation.completedQuestions > 0 || evaluation.progress > 0f)
    val statusLabel = when {
        completed -> stringResource(Res.string.eval_status_done)
        inProgress -> stringResource(Res.string.eval_status_in_progress)
        else -> stringResource(Res.string.eval_status_available)
    }
    val dateLabel = formatLocalDateShort(evaluation.endDate)
    val datePart = when {
        completed && dateLabel != null -> stringResource(Res.string.eval_closed_on, dateLabel)
        !completed && dateLabel != null -> stringResource(Res.string.eval_until, dateLabel)
        else -> null
    }
    val scorePart = if (completed) formatScoreValue(evaluation.score) else null
    val tone = when {
        completed -> StatusBadgeTone.Success
        inProgress -> StatusBadgeTone.Warning
        else -> StatusBadgeTone.Info
    }
    ListRow(
        title = evaluation.title,
        subtitle = joinMeta(statusLabel, datePart, scorePart),
        leading = { StatusDot(tone) },
        onClick = onClick,
    )
}

@Composable
@Preview(showBackground = true, name = "Évaluations clair")
fun EvaluationPreview() {
    LawAppPreview { EvaluationBuild() }
}

@Composable
@Preview(showBackground = true, name = "Évaluations sombre")
fun EvaluationPreviewDark() {
    LawAppPreview(dark = true) { EvaluationBuild() }
}
