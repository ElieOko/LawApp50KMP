package emy.partners.lawapp.data.remote.notification

import kotlinx.serialization.Serializable

enum class AppNotificationKind {
    Partner,
    Evaluation,
    Quiz,
    Account,
}

@Serializable
data class AppNotification(
    val id: String,
    val kind: String,
    val title: String,
    val message: String,
    val createdAt: String,
    val read: Boolean = false,
    val targetType: String? = null,
    val targetId: Long? = null,
) {
    val kindEnum: AppNotificationKind
        get() = when (kind.lowercase()) {
            "evaluation" -> AppNotificationKind.Evaluation
            "quiz" -> AppNotificationKind.Quiz
            "account" -> AppNotificationKind.Account
            else -> AppNotificationKind.Partner
        }
}

@Serializable
internal data class NotificationStore(
    val items: List<AppNotification> = emptyList(),
)
