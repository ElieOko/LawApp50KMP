package emy.partners.lawapp

import emy.partners.lawapp.data.remote.auth.PartnerRequestDto
import emy.partners.lawapp.data.remote.notification.AppNotificationKind
import emy.partners.lawapp.data.remote.notification.NotificationRepository
import emy.partners.lawapp.data.session.UserDataScope
import emy.partners.lawapp.domain.models.EvaluationSession
import emy.partners.lawapp.domain.models.EvaluationStatus
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class NotificationIsolationTest {

    @AfterTest
    fun tearDown() {
        listOf(11L, 22L).forEach { userId ->
            UserDataScope.bind(userId)
            NotificationRepository.wipePersistedForCurrentUser()
        }
        NotificationRepository.clearSessionData()
        UserDataScope.resetForTests()
    }

    @Test
    fun notificationsStayIsolatedAndPersistPerAccount() {
        UserDataScope.resetForTests()

        UserDataScope.bind(11L)
        NotificationRepository.wipePersistedForCurrentUser()
        NotificationRepository.recordQuizCompleted(1L, "Droit civil")
        assertEquals(1, NotificationRepository.cached().size)
        assertEquals(1, NotificationRepository.unreadCount())
        assertTrue(NotificationRepository.cached().first().message.contains("Droit civil"))

        UserDataScope.bind(22L)
        NotificationRepository.wipePersistedForCurrentUser()
        NotificationRepository.clearSessionData()
        assertTrue(NotificationRepository.cached().isEmpty())
        NotificationRepository.recordQuizCompleted(2L, "Procedure")
        assertEquals(1, NotificationRepository.cached().size)
        assertTrue(NotificationRepository.cached().first().message.contains("Procedure"))

        UserDataScope.bind(11L)
        NotificationRepository.clearSessionData()
        val restored = NotificationRepository.cached()
        assertEquals(1, restored.size)
        assertTrue(restored.first().message.contains("Droit civil"))
        NotificationRepository.markRead(restored.first().id)
        assertEquals(0, NotificationRepository.unreadCount())
        assertTrue(NotificationRepository.cached().first().read)
    }

    @Test
    fun partnerAndPromotionEventsAreRecordedOnce() {
        UserDataScope.resetForTests()
        UserDataScope.bind(11L)
        NotificationRepository.wipePersistedForCurrentUser()

        NotificationRepository.recordPartner(
            PartnerRequestDto(
                id = 12L,
                userId = 11L,
                status = "pending",
                createdAt = "2026-01-01T10:00:00Z",
            ),
        )
        val partnerItems = NotificationRepository.cached()
        val partnerKinds = partnerItems.map { it.kindEnum }
        assertEquals(1, partnerItems.size)
        assertTrue(partnerKinds.all { it == AppNotificationKind.Partner })
        assertTrue(partnerItems.first().message.contains("envoy"))
        assertTrue(partnerItems.none { it.id.startsWith("partner-pending-") })
        assertTrue(partnerItems.none { it.message.contains("cours") })

        val before = NotificationRepository.cached().size
        NotificationRepository.recordPartner(
            PartnerRequestDto(id = 12L, userId = 11L, status = "pending", createdAt = "2026-01-01T10:00:00Z"),
        )
        assertEquals(before, NotificationRepository.cached().size)

        NotificationRepository.recordPartner(
            PartnerRequestDto(id = 0L, userId = 11L, status = "pending", createdAt = "2026-01-01T10:00:00Z"),
        )
        assertEquals(1, NotificationRepository.cached().count { it.kindEnum == AppNotificationKind.Partner })

        NotificationRepository.recordEvaluationForPromotion(
            sampleSession(id = 9L, title = "Droit fiscal", fromForMe = false),
        )
        assertEquals(before, NotificationRepository.cached().size)

        NotificationRepository.recordEvaluationForPromotion(
            sampleSession(id = 9L, title = "Droit fiscal", fromForMe = true),
        )
        val eval = NotificationRepository.cached().first { it.kindEnum == AppNotificationKind.Evaluation }
        assertTrue(eval.message.contains("Droit fiscal"))
        assertEquals(9L, eval.targetId)

        NotificationRepository.recordQuizCompleted(1L, "Droit civil")
        NotificationRepository.recordQuizCompleted(2L, "Procedure")
        val quizzes = NotificationRepository.cached().filter { it.kindEnum == AppNotificationKind.Quiz }
        assertEquals(1, quizzes.size)
        assertTrue(quizzes.first().message.contains("Procedure"))
        assertEquals(
            3,
            NotificationRepository.cached().map { it.kindEnum }.distinct().size,
        )
    }
}

private fun sampleSession(
    id: Long,
    title: String,
    fromForMe: Boolean,
) = EvaluationSession(
    id = id,
    title = title,
    domain = "Droit",
    description = title,
    status = EvaluationStatus.InProgress,
    progress = 0f,
    score = null,
    questionCount = 10,
    completedQuestions = 0,
    duration = "10 min",
    updatedAt = "Aujourd'hui",
    level = "Test",
    fromForMe = fromForMe,
)
