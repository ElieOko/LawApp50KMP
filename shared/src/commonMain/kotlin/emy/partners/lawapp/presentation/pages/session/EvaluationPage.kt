package emy.partners.lawapp.presentation.pages.session

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Timelapse
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.ScrollState
import emy.partners.lawapp.data.Constants
import emy.partners.lawapp.data.local.AppLanguage
import emy.partners.lawapp.data.remote.evaluation.EvaluationRepository
import emy.partners.lawapp.data.remote.notification.NotificationRepository
import emy.partners.lawapp.data.session.UserDataScope
import emy.partners.lawapp.data.remote.toUserMessage
import emy.partners.lawapp.data.remote.userFacingMessage
import emy.partners.lawapp.domain.models.EvaluationHubFilter
import emy.partners.lawapp.domain.models.EvaluationSession
import emy.partners.lawapp.domain.models.EvaluationStatus
import emy.partners.lawapp.domain.models.buildEvaluationHub
import emy.partners.lawapp.presentation.settings.LocalAppUiController
import emy.partners.lawapp.presentation.ui.AppDimens
import emy.partners.lawapp.presentation.ui.LawAppPreview
import emy.partners.lawapp.presentation.ui.components.EmptyState
import emy.partners.lawapp.presentation.ui.components.FieldError
import emy.partners.lawapp.presentation.ui.components.SkeletonList
import emy.partners.lawapp.presentation.ui.components.StatusBadge
import emy.partners.lawapp.presentation.ui.components.StatusBadgeTone
import emy.partners.lawapp.presentation.ui.components.appHorizontalSafeDrawing
import emy.partners.lawapp.presentation.ui.components.appNavigationBars
import emy.partners.lawapp.presentation.ui.formatLocalDateWithYear
import kotlinx.coroutines.launch
import lawapp.shared.generated.resources.Res
import lawapp.shared.generated.resources.action_classrooms
import lawapp.shared.generated.resources.action_create_evaluation
import lawapp.shared.generated.resources.action_retry
import lawapp.shared.generated.resources.action_unlock
import lawapp.shared.generated.resources.common_dot_separator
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
import lawapp.shared.generated.resources.eval_finished_on
import lawapp.shared.generated.resources.eval_history_link
import lawapp.shared.generated.resources.eval_open_until
import lawapp.shared.generated.resources.eval_search
import lawapp.shared.generated.resources.eval_see_more_count
import lawapp.shared.generated.resources.eval_stats_many_done
import lawapp.shared.generated.resources.eval_stats_many_progress
import lawapp.shared.generated.resources.eval_stats_none_done
import lawapp.shared.generated.resources.eval_stats_none_progress
import lawapp.shared.generated.resources.eval_stats_one_done
import lawapp.shared.generated.resources.eval_stats_one_progress
import lawapp.shared.generated.resources.eval_status_available
import lawapp.shared.generated.resources.eval_status_done
import lawapp.shared.generated.resources.eval_status_in_progress
import lawapp.shared.generated.resources.eval_title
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
    val sessionEpoch by UserDataScope.epoch.collectAsState()
    var evaluations by remember(sessionEpoch.generation) {
        mutableStateOf(EvaluationRepository.cachedSessions())
    }
    var isInitialLoading by remember(sessionEpoch.generation) { mutableStateOf(evaluations.isEmpty()) }
    var isRefreshing by remember { mutableStateOf(false) }
    var errorMessage by remember(sessionEpoch.generation) { mutableStateOf<String?>(null) }
    var accessCode by remember(sessionEpoch.generation) { mutableStateOf("") }
    var codeMessage by remember(sessionEpoch.generation) { mutableStateOf<String?>(null) }

    LaunchedEffect(sessionEpoch.generation) {
        val cached = EvaluationRepository.cachedSessions()
        evaluations = cached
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
            EvaluationRepository.loadEvaluations()
        } else {
            EvaluationRepository.refreshEvaluations()
        }
        loader
            .onSuccess {
                evaluations = it
                NotificationRepository.recordEvaluationsForPromotion(it)
                errorMessage = null
            }
            .onFailure {
                if (evaluations.isEmpty()) {
                    errorMessage = it.toUserMessage()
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
                        NotificationRepository.recordEvaluationsForPromotion(it)
                        errorMessage = null
                    }
                    .onFailure {
                        if (evaluations.isEmpty()) {
                            errorMessage = it.toUserMessage()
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
                        codeMessage = it.toUserMessage("Impossible de débloquer cette évaluation.")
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
    val sessions = remember(evaluations) { evaluations.distinctBy { it.id } }
    val hub = remember(sessions, query, selectedFilter, expanded, forMeIds, mineIds) {
        buildEvaluationHub(
            sessions = sessions,
            query = query,
            selected = selectedFilter,
            forMeIds = forMeIds,
            mineIds = mineIds,
            expanded = expanded,
        )
    }
    val emptyCodeError = stringResource(Res.string.eval_code_empty)
    val stats = evaluationStatsLabel(hub.completedCount, hub.inProgressCount)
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
                        .appNavigationBars()
                        .padding(bottom = listBottom),
                ) {
                    Column(Modifier.padding(horizontal = AppDimens.ScreenHorizontal)) {
                    EvaluationHeader(
                        title = stringResource(Res.string.eval_title),
                        stats = evaluationStatsLabel(0, 0),
                        canCreate = canCreateEvaluations,
                        onCreateClick = onCreateClick,
                    )
                    Spacer(Modifier.height(AppDimens.Space16))
                    SkeletonList()
                    }
                }
            }
            errorMessage != null && sessions.isEmpty() -> {
                EmptyState(
                    title = stringResource(Res.string.eval_error_title),
                    message = userFacingMessage(
                        errorMessage,
                        stringResource(Res.string.eval_error_message),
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
                            EvaluationHeader(
                                title = stringResource(Res.string.eval_title),
                                stats = stats,
                                canCreate = canCreateEvaluations,
                                onCreateClick = onCreateClick,
                            )
                            if (canCreateEvaluations) {
                                TextButton(onClick = onOpenClassrooms) {
                                    Text(stringResource(Res.string.action_classrooms))
                                }
                            }
                            Spacer(Modifier.height(AppDimens.Space8))
                            AccessCodeRow(
                                accessCode = accessCode,
                                isError = codeError != null || !codeMessage.isNullOrBlank(),
                                onAccessCodeChange = {
                                    onAccessCodeChange(it)
                                    codeError = null
                                },
                                onUnlock = {
                                    if (accessCode.isBlank()) {
                                        codeError = emptyCodeError
                                    } else {
                                        codeError = null
                                        onUnlockByCode()
                                    }
                                },
                            )
                            FieldError(codeError ?: codeMessage)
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
                        Spacer(Modifier.height(AppDimens.Space12))
                        Row(
                            modifier = Modifier
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = AppDimens.Space8),
                            horizontalArrangement = Arrangement.spacedBy(AppDimens.Space8),
                        ) {
                            EvaluationFilterChip(
                                label = stringResource(Res.string.eval_filter_for_you),
                                count = hub.forYouCount,
                                selected = hub.selected == EvaluationHubFilter.ForYou,
                                onClick = {
                                    selectedFilter = EvaluationHubFilter.ForYou
                                    expanded = false
                                },
                                icon = Icons.Outlined.Person,
                            )
                            EvaluationFilterChip(
                                label = stringResource(Res.string.eval_filter_in_progress),
                                count = hub.inProgressCount,
                                selected = hub.selected == EvaluationHubFilter.InProgress,
                                onClick = {
                                    selectedFilter = EvaluationHubFilter.InProgress
                                    expanded = false
                                },
                                icon = Icons.Outlined.Timelapse,
                            )
                            EvaluationFilterChip(
                                label = stringResource(Res.string.eval_filter_done),
                                count = hub.completedCount,
                                selected = hub.selected == EvaluationHubFilter.Completed,
                                onClick = {
                                    selectedFilter = EvaluationHubFilter.Completed
                                    expanded = false
                                },
                                icon = Icons.Outlined.CheckCircle,
                            )
                            if (hub.availableFilters.contains(EvaluationHubFilter.Created)) {
                                EvaluationFilterChip(
                                    label = stringResource(Res.string.eval_filter_created),
                                    count = hub.createdCount,
                                    selected = hub.selected == EvaluationHubFilter.Created,
                                    onClick = {
                                        selectedFilter = EvaluationHubFilter.Created
                                        expanded = false
                                    },
                                    icon = Icons.Outlined.EditNote,
                                )
                            }
                        }
                    }
                    item { Spacer(Modifier.height(AppDimens.Space16)) }
                    if (hub.visibleItems.isEmpty()) {
                        item {
                            EmptyState(
                                title = stringResource(Res.string.eval_empty_title),
                                message = stringResource(Res.string.eval_empty_message),
                                actionLabel = null,
                                modifier = Modifier.padding(horizontal = AppDimens.ScreenHorizontal),
                            )
                        }
                    } else {
                        items(
                            items = hub.visibleItems,
                            key = { it.id },
                        ) { evaluation ->
                            EvaluationListCard(
                                evaluation = evaluation,
                                onClick = { onEvaluationClick(evaluation) },
                                modifier = Modifier
                                    .padding(horizontal = AppDimens.ScreenHorizontal)
                                    .padding(bottom = AppDimens.Space8),
                            )
                        }
                    }
                    if (hub.hiddenCount > 0) {
                        item {
                            TextButton(onClick = { expanded = true }) {
                                Text(stringResource(Res.string.eval_see_more_count, hub.hiddenCount))
                            }
                        }
                    }
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            TextButton(onClick = onOpenHistory) {
                                Icon(
                                    imageVector = Icons.Outlined.History,
                                    contentDescription = null,
                                    modifier = Modifier.size(AppDimens.IconSizeSmall),
                                )
                                Spacer(Modifier.width(AppDimens.Space8))
                                Text(stringResource(Res.string.eval_history_link))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun evaluationStatsLabel(completed: Int, inProgress: Int): String {
    val done = when (completed) {
        0 -> stringResource(Res.string.eval_stats_none_done)
        1 -> stringResource(Res.string.eval_stats_one_done)
        else -> stringResource(Res.string.eval_stats_many_done, completed)
    }
    val progress = when (inProgress) {
        0 -> stringResource(Res.string.eval_stats_none_progress)
        1 -> stringResource(Res.string.eval_stats_one_progress)
        else -> stringResource(Res.string.eval_stats_many_progress, inProgress)
    }
    return stringResource(Res.string.common_dot_separator, done, progress)
}

@Composable
private fun EvaluationHeader(
    title: String,
    stats: String,
    canCreate: Boolean,
    onCreateClick: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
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
                    contentDescription = stringResource(Res.string.action_create_evaluation),
                )
            }
        }
    }
}

@Composable
private fun AccessCodeRow(
    accessCode: String,
    isError: Boolean,
    onAccessCodeChange: (String) -> Unit,
    onUnlock: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppDimens.Space8),
    ) {
        OutlinedTextField(
            value = accessCode,
            onValueChange = onAccessCodeChange,
            placeholder = {
                Text(
                    text = stringResource(Res.string.eval_code_label),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Outlined.Key,
                    contentDescription = null,
                    modifier = Modifier.size(AppDimens.IconSize),
                )
            },
            singleLine = true,
            isError = isError,
            textStyle = MaterialTheme.typography.bodyLarge,
            shape = RoundedCornerShape(AppDimens.Radius12),
            modifier = Modifier
                .weight(1f)
                .height(AppDimens.FieldHeight),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = scheme.primary,
                unfocusedBorderColor = scheme.outline,
                errorBorderColor = scheme.error,
                cursorColor = scheme.primary,
                focusedTextColor = scheme.onSurface,
                unfocusedTextColor = scheme.onSurface,
                focusedPlaceholderColor = scheme.onSurfaceVariant,
                unfocusedPlaceholderColor = scheme.onSurfaceVariant,
            ),
        )
        Button(
            onClick = onUnlock,
            modifier = Modifier.height(AppDimens.FieldHeight),
            shape = RoundedCornerShape(AppDimens.Radius12),
            contentPadding = PaddingValues(horizontal = AppDimens.Space16),
            colors = ButtonDefaults.buttonColors(
                containerColor = scheme.primary,
                contentColor = scheme.onPrimary,
            ),
        ) {
            Text(
                text = stringResource(Res.string.action_unlock),
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

@Composable
private fun EvaluationFilterChip(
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
private fun EvaluationListCard(
    evaluation: EvaluationSession,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val completed = evaluation.status == EvaluationStatus.Completed || evaluation.alreadySubmitted
    val inProgress = !completed && (evaluation.completedQuestions > 0 || evaluation.progress > 0f)
    val english = LocalAppUiController.current.settings.language == AppLanguage.English
    val dateLabel = formatLocalDateWithYear(evaluation.endDate, english)
    val dateLine = when {
        dateLabel == null -> null
        completed -> stringResource(Res.string.eval_finished_on, dateLabel)
        else -> stringResource(Res.string.eval_open_until, dateLabel)
    }
    val statusLabel = when {
        completed -> stringResource(Res.string.eval_status_done)
        inProgress -> stringResource(Res.string.eval_status_in_progress)
        else -> stringResource(Res.string.eval_status_available)
    }
    OutlinedCard(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(AppDimens.Radius12),
        colors = CardDefaults.outlinedCardColors(
            containerColor = scheme.surface,
        ),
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
                    contentDescription = statusLabel,
                    tint = scheme.onTertiaryContainer,
                    modifier = Modifier.size(AppDimens.IconSizeSmall),
                )
            }
            Column(Modifier.weight(1f)) {
                Text(
                    text = evaluation.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = scheme.onSurface,
                    maxLines = 2,
                )
                if (dateLine != null) {
                    Text(
                        text = dateLine,
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
            StatusBadge(
                text = statusLabel,
                tone = when {
                    completed -> StatusBadgeTone.Success
                    inProgress -> StatusBadgeTone.Info
                    else -> StatusBadgeTone.Neutral
                },
            )
        }
    }
}

@Composable
@Preview(showBackground = true, name = "Évaluations clair")
fun EvaluationPreview() {
    LawAppPreview {
        EvaluationBuild(canCreateEvaluations = true)
    }
}

@Composable
@Preview(showBackground = true, name = "Évaluations sombre")
fun EvaluationPreviewDark() {
    LawAppPreview(dark = true) {
        EvaluationBuild(canCreateEvaluations = true)
    }
}

@Composable
@Preview(showBackground = true, name = "Évaluations vide")
fun EvaluationPreviewEmpty() {
    LawAppPreview {
        EvaluationBuild(evaluations = emptyList())
    }
}

@Composable
@Preview(showBackground = true, name = "Évaluations vide sombre")
fun EvaluationPreviewEmptyDark() {
    LawAppPreview(dark = true) {
        EvaluationBuild(evaluations = emptyList())
    }
}
