package emy.partners.lawapp.presentation.pages.session

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ExperimentalMaterial3Api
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
import emy.partners.lawapp.data.remote.auth.AuthRepository
import emy.partners.lawapp.data.remote.evaluation.EvaluationRepository
import emy.partners.lawapp.data.remote.notification.AppNotification
import emy.partners.lawapp.data.remote.notification.AppNotificationKind
import emy.partners.lawapp.data.remote.notification.NotificationRepository
import emy.partners.lawapp.data.remote.quiz.QuizRepository
import emy.partners.lawapp.data.session.UserDataScope
import emy.partners.lawapp.presentation.settings.LocalAppUiController
import emy.partners.lawapp.presentation.ui.AppDimens
import emy.partners.lawapp.presentation.ui.LawAppPreview
import emy.partners.lawapp.presentation.ui.components.AppCard
import emy.partners.lawapp.presentation.ui.components.EmptyState
import emy.partners.lawapp.presentation.ui.components.SkeletonList
import emy.partners.lawapp.presentation.ui.components.StatusBadge
import emy.partners.lawapp.presentation.ui.components.StatusBadgeTone
import emy.partners.lawapp.presentation.ui.components.appHorizontalSafeDrawing
import emy.partners.lawapp.presentation.ui.components.appNavigationBars
import emy.partners.lawapp.presentation.ui.formatLocalDateWithYear
import kotlinx.coroutines.launch
import lawapp.shared.generated.resources.Res
import lawapp.shared.generated.resources.action_back
import lawapp.shared.generated.resources.notifications_empty_message
import lawapp.shared.generated.resources.notifications_empty_title
import lawapp.shared.generated.resources.notifications_kind_account
import lawapp.shared.generated.resources.notifications_kind_evaluation
import lawapp.shared.generated.resources.notifications_kind_partner
import lawapp.shared.generated.resources.notifications_kind_quiz
import lawapp.shared.generated.resources.notifications_mark_read
import lawapp.shared.generated.resources.notifications_open
import lawapp.shared.generated.resources.notifications_read
import lawapp.shared.generated.resources.notifications_title
import lawapp.shared.generated.resources.notifications_unread
import org.jetbrains.compose.resources.stringResource

@Composable
fun NotificationsPage(
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    onOpenEvaluation: (Long) -> Unit = {},
    onOpenQuiz: (Long) -> Unit = {},
    onOpenPartner: () -> Unit = {},
    scrollVertical: ScrollState = rememberScrollState(),
) {
    NotificationsBuild(
        modifier = modifier,
        onBack = onBack,
        onOpenEvaluation = onOpenEvaluation,
        onOpenQuiz = onOpenQuiz,
        onOpenPartner = onOpenPartner,
        scrollVertical = scrollVertical,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsBuild(
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    onOpenEvaluation: (Long) -> Unit = {},
    onOpenQuiz: (Long) -> Unit = {},
    onOpenPartner: () -> Unit = {},
    scrollVertical: ScrollState = rememberScrollState(),
) {
    val english = LocalAppUiController.current.settings.language == AppLanguage.English
    val sessionEpoch by UserDataScope.epoch.collectAsState()
    val items by NotificationRepository.items.collectAsState()
    var loading by remember(sessionEpoch.generation) { mutableStateOf(items.isEmpty()) }
    var refreshing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val pullState = rememberPullToRefreshState()

    suspend fun refresh() {
        NotificationRepository.cached()
        AuthRepository.loadPartnerRequest(forceRefresh = true).onSuccess { request ->
            NotificationRepository.recordPartner(request)
        }
        EvaluationRepository.refreshEvaluations().onSuccess { sessions ->
            NotificationRepository.recordEvaluationsForPromotion(sessions)
        }.onFailure {
            EvaluationRepository.cachedSessions()
                .filter { it.fromForMe }
                .forEach { NotificationRepository.recordEvaluationForPromotion(it) }
        }
        QuizRepository.refreshQuizzes().onSuccess { quizzes ->
            quizzes.filter { quiz -> quiz.completed }.forEach { quiz ->
                NotificationRepository.recordQuizCompleted(quiz.id, quiz.title)
            }
        }.onFailure {
            QuizRepository.cachedQuizzes()
                .filter { it.completed }
                .forEach { quiz ->
                    NotificationRepository.recordQuizCompleted(quiz.id, quiz.title)
                }
        }
    }

    LaunchedEffect(sessionEpoch.generation) {
        loading = NotificationRepository.cached().isEmpty()
        if (sessionEpoch.userId == null) {
            loading = false
            return@LaunchedEffect
        }
        refresh()
        loading = false
    }

    PullToRefreshBox(
        isRefreshing = refreshing,
        onRefresh = {
            if (refreshing) return@PullToRefreshBox
            refreshing = true
            scope.launch {
                refresh()
                refreshing = false
            }
        },
        state = pullState,
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .appHorizontalSafeDrawing(),
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = AppDimens.ScreenHorizontal)
                .appNavigationBars(),
            contentPadding = PaddingValues(
                top = AppDimens.Space4,
                bottom = AppDimens.Space24,
            ),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(Res.string.action_back),
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Text(
                        text = stringResource(Res.string.notifications_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Spacer(Modifier.height(AppDimens.Space12))
            }
            when {
                loading && items.isEmpty() -> item { SkeletonList(count = 3) }
                items.isEmpty() -> item {
                    EmptyState(
                        title = stringResource(Res.string.notifications_empty_title),
                        message = stringResource(Res.string.notifications_empty_message),
                    )
                }
                else -> items(items, key = { it.id }) { item ->
                    NotificationCard(
                        item = item,
                        english = english,
                        onOpen = {
                            NotificationRepository.markRead(item.id)
                            when (item.kindEnum) {
                                AppNotificationKind.Evaluation -> item.targetId?.let(onOpenEvaluation)
                                AppNotificationKind.Quiz -> item.targetId?.let(onOpenQuiz)
                                AppNotificationKind.Partner -> onOpenPartner()
                                AppNotificationKind.Account -> Unit
                            }
                        },
                        onMarkRead = { NotificationRepository.markRead(item.id) },
                    )
                    Spacer(Modifier.height(AppDimens.Space8))
                }
            }
        }
    }
}

@Composable
private fun NotificationCard(
    item: AppNotification,
    english: Boolean,
    onOpen: () -> Unit,
    onMarkRead: () -> Unit,
) {
    val kindLabel = when (item.kindEnum) {
        AppNotificationKind.Partner -> stringResource(Res.string.notifications_kind_partner)
        AppNotificationKind.Evaluation -> stringResource(Res.string.notifications_kind_evaluation)
        AppNotificationKind.Quiz -> stringResource(Res.string.notifications_kind_quiz)
        AppNotificationKind.Account -> stringResource(Res.string.notifications_kind_account)
    }
    val date = formatLocalDateWithYear(item.createdAt, english) ?: item.createdAt
    AppCard(onClick = onOpen) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AppDimens.Space8),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StatusBadge(
                text = kindLabel,
                tone = when (item.kindEnum) {
                    AppNotificationKind.Quiz -> StatusBadgeTone.Success
                    AppNotificationKind.Evaluation -> StatusBadgeTone.Info
                    AppNotificationKind.Partner -> StatusBadgeTone.Warning
                    AppNotificationKind.Account -> StatusBadgeTone.Neutral
                },
            )
            Spacer(Modifier.weight(1f))
            StatusBadge(
                text = stringResource(
                    if (item.read) Res.string.notifications_read else Res.string.notifications_unread,
                ),
                tone = if (item.read) StatusBadgeTone.Neutral else StatusBadgeTone.Info,
            )
        }
        Spacer(Modifier.height(AppDimens.Space8))
        Text(
            text = item.title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(AppDimens.Space4))
        Text(
            text = item.message,
            style = MaterialTheme.typography.bodyMedium,
            color = if (item.read) {
                MaterialTheme.colorScheme.onSurfaceVariant
            } else {
                MaterialTheme.colorScheme.onSurface
            },
        )
        Spacer(Modifier.height(AppDimens.Space8))
        Text(
            text = date,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (!item.read) {
            Spacer(Modifier.height(AppDimens.Space8))
            TextButton(onClick = onMarkRead) {
                Text(stringResource(Res.string.notifications_mark_read))
            }
        } else {
            Spacer(Modifier.height(AppDimens.Space4))
            Text(
                text = stringResource(Res.string.notifications_open),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Preview
@Composable
private fun NotificationsPreview() {
    LawAppPreview {
        NotificationsBuild()
    }
}
