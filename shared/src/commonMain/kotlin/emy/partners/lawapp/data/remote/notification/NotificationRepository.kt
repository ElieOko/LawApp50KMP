package emy.partners.lawapp.data.remote.notification

import emy.partners.lawapp.data.local.LocalStore
import emy.partners.lawapp.data.local.createLocalStore
import emy.partners.lawapp.data.remote.AppJson
import emy.partners.lawapp.data.remote.auth.PartnerRequestDto
import emy.partners.lawapp.data.session.UserDataScope
import emy.partners.lawapp.domain.models.EvaluationSession
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.datetime.Clock

object NotificationRepository {
    private const val KEY_CACHE = "lawapp_notifications_cache"

    private val json = AppJson
    private val store: LocalStore by lazy { createLocalStore() }

    private val itemsState = MutableStateFlow<List<AppNotification>>(emptyList())
    val items: StateFlow<List<AppNotification>> = itemsState.asStateFlow()

    fun cached(): List<AppNotification> {
        if (itemsState.value.isNotEmpty()) return itemsState.value.filterNot(::isQuizNotification)
        val disk = loadDisk()
        itemsState.value = disk
        return disk
    }

    fun unreadCount(): Int = cached().count { !it.read }

    fun clearSessionData() {
        itemsState.value = emptyList()
    }

    internal fun wipePersistedForCurrentUser() {
        val key = UserDataScope.diskKey(KEY_CACHE)
        itemsState.value = emptyList()
        if (key != null) store.remove(key)
    }

    fun markRead(id: String) {
        val epoch = UserDataScope.snapshot()
        val next = cached().map { item ->
            if (item.id == id) item.copy(read = true) else item
        }
        commit(next, epoch)
    }

    fun markAllRead() {
        val epoch = UserDataScope.snapshot()
        commit(cached().map { it.copy(read = true) }, epoch)
    }

    fun recordPartner(request: PartnerRequestDto?) {
        if (request == null) return
        val requestId = request.id ?: 0L
        when {
            request.isAccepted -> upsert(
                id = "partner-accepted-$requestId",
                kind = AppNotificationKind.Partner,
                titleFr = "Partenariat accepté",
                messageFr = "Votre demande de partenariat a été acceptée.",
                createdAt = request.reviewedAt ?: request.createdAt,
                targetType = "partner",
                targetId = requestId.takeIf { it > 0L },
            )
            request.isRejected -> upsert(
                id = "partner-rejected-$requestId",
                kind = AppNotificationKind.Partner,
                titleFr = "Partenariat refusé",
                messageFr = request.rejectionReason?.takeIf { it.isNotBlank() }
                    ?: "Votre demande de partenariat a été refusée.",
                createdAt = request.reviewedAt ?: request.createdAt,
                targetType = "partner",
                targetId = requestId.takeIf { it > 0L },
            )
            else -> upsert(
                id = "partner-sent-$requestId",
                kind = AppNotificationKind.Partner,
                titleFr = "Demande envoyée",
                messageFr = "Votre demande de partenariat a été envoyée.",
                createdAt = request.createdAt,
                targetType = "partner",
                targetId = requestId.takeIf { it > 0L },
            )
        }
    }

    fun recordEvaluationForPromotion(session: EvaluationSession) {
        if (session.alreadySubmitted) return
        upsert(
            id = "eval-promo-${session.id}",
            kind = AppNotificationKind.Evaluation,
            titleFr = "Nouvelle évaluation",
            messageFr = session.title,
            targetType = "evaluation",
            targetId = session.id,
        )
    }

    fun recordEvaluationsForPromotion(sessions: List<EvaluationSession>) {
        sessions.forEach(::recordEvaluationForPromotion)
    }

    @Suppress("UNUSED_PARAMETER")
    fun recordQuizCompleted(quizId: Long, quizTitle: String) {
        // Quiz completions never produce notifications.
    }

    fun recordCompletedQuizzes(quizId: Long, quizTitle: String) {
        recordQuizCompleted(quizId, quizTitle)
    }

    private fun isQuizNotification(item: AppNotification): Boolean =
        item.kindEnum == AppNotificationKind.Quiz

    private fun upsert(
        id: String,
        kind: AppNotificationKind,
        titleFr: String,
        messageFr: String,
        createdAt: String? = null,
        targetType: String? = null,
        targetId: Long? = null,
    ) {
        val epoch = UserDataScope.snapshot()
        if (epoch.userId == null) return
        val current = cached()
        val existing = current.firstOrNull { it.kindEnum == kind }
        if (existing != null && existing.title == titleFr && existing.message == messageFr) {
            return
        }
        val item = AppNotification(
            id = kind.name.lowercase(),
            kind = kind.name.lowercase(),
            title = titleFr,
            message = messageFr,
            createdAt = createdAt?.takeIf { it.isNotBlank() } ?: Clock.System.now().toString(),
            read = false,
            targetType = targetType,
            targetId = targetId,
        )
        val next = (listOf(item) + current.filterNot { it.kindEnum == kind })
            .sortedByDescending { it.createdAt }
        commit(next, epoch)
    }

    private fun commit(items: List<AppNotification>, epoch: emy.partners.lawapp.data.session.UserSessionEpoch) {
        if (!UserDataScope.isCurrent(epoch) || epoch.userId == null) return
        itemsState.value = items
        val key = UserDataScope.diskKey(KEY_CACHE, epoch.userId) ?: return
        store.putString(
            key,
            json.encodeToString(NotificationStore.serializer(), NotificationStore(items = items)),
        )
    }

    private fun loadDisk(): List<AppNotification> {
        val key = UserDataScope.diskKey(KEY_CACHE) ?: return emptyList()
        val raw = store.getString(key) ?: return emptyList()
        return runCatching {
            json.decodeFromString(NotificationStore.serializer(), raw).items
                .filterNot { it.id.startsWith("partner-pending-") }
                .filterNot(::isQuizNotification)
                .sortedByDescending { it.createdAt }
                .distinctBy { it.kindEnum }
        }.getOrDefault(emptyList())
    }
}

fun syncSessionNotifications(partner: PartnerRequestDto? = null) {
    NotificationRepository.cached()
    partner?.let { NotificationRepository.recordPartner(it) }
}
