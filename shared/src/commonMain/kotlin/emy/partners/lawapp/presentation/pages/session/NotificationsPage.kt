package emy.partners.lawapp.presentation.pages.session

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import emy.partners.lawapp.data.remote.auth.AuthRepository
import emy.partners.lawapp.data.remote.evaluation.EvaluationRepository
import emy.partners.lawapp.data.remote.notification.AppNotification
import emy.partners.lawapp.data.remote.notification.AppNotificationKind
import emy.partners.lawapp.data.remote.notification.NotificationRepository
import emy.partners.lawapp.data.remote.quiz.QuizRepository
import emy.partners.lawapp.data.session.UserDataScope
import emy.partners.lawapp.presentation.ui.AppDimens
import emy.partners.lawapp.presentation.ui.LawAppPreview
import emy.partners.lawapp.presentation.ui.components.AppCard
import emy.partners.lawapp.presentation.ui.components.EmptyState
import emy.partners.lawapp.presentation.ui.components.SkeletonList
import emy.partners.lawapp.presentation.ui.components.appHorizontalSafeDrawing
import emy.partners.lawapp.presentation.ui.components.appNavigationBars
import kotlinx.coroutines.launch
import lawapp.shared.generated.resources.Res
import lawapp.shared.generated.resources.action_back
import lawapp.shared.generated.resources.notifications_empty_message
import lawapp.shared.generated.resources.notifications_empty_title
import lawapp.shared.generated.resources.notifications_title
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
    val sessionEpoch by UserDataScope.epoch.collectAsState()
    val items by NotificationRepository.items.collectAsState()
    val visibleItems = remember(items) {
        items
            .filterNot { it.id.startsWith("partner-pending-") }
            .distinctBy { it.kindEnum }
    }
    var loading by remember(sessionEpoch.generation) { mutableStateOf(visibleItems.isEmpty()) }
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
                loading && visibleItems.isEmpty() -> item { SkeletonList(count = 3) }
                visibleItems.isEmpty() -> item {
                    EmptyState(
                        title = stringResource(Res.string.notifications_empty_title),
                        message = stringResource(Res.string.notifications_empty_message),
                    )
                }
                else -> items(visibleItems, key = { it.id }) { item ->
                    NotificationCard(
                        item = item,
                        onOpen = {
                            NotificationRepository.markRead(item.id)
                            when (item.kindEnum) {
                                AppNotificationKind.Evaluation -> item.targetId?.let(onOpenEvaluation)
                                AppNotificationKind.Quiz -> item.targetId?.let(onOpenQuiz)
                                AppNotificationKind.Partner -> onOpenPartner()
                                AppNotificationKind.Account -> Unit
                            }
                        },
                    )
                    Spacer(Modifier.height(AppDimens.Space4))
                }
            }
        }
    }
}

@Composable
private fun NotificationCard(
    item: AppNotification,
    onOpen: () -> Unit,
) {
    AppCard(
        onClick = onOpen,
        contentPadding = PaddingValues(horizontal = AppDimens.Space12, vertical = AppDimens.Space8),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AppDimens.Space8),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = item.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (!item.read) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(MaterialTheme.colorScheme.primary, CircleShape),
                )
            }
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
