package emy.partners.lawapp

import emy.partners.lawapp.data.remote.notification.AppNotification
import emy.partners.lawapp.presentation.components.basics.resolvePdfPageIndex
import emy.partners.lawapp.presentation.pages.session.notificationFeedItems
import emy.partners.lawapp.presentation.pages.session.notificationTimeLabel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PdfAndNotificationsTest {

    @Test
    fun pdfPageSearchJumpsToZeroBasedIndex() {
        assertEquals(0, resolvePdfPageIndex("1", 12))
        assertEquals(11, resolvePdfPageIndex("12", 12))
        assertEquals(11, resolvePdfPageIndex("99", 12))
        assertEquals(0, resolvePdfPageIndex("page 1", 8))
        assertNull(resolvePdfPageIndex("", 12))
        assertNull(resolvePdfPageIndex("abc", 12))
        assertNull(resolvePdfPageIndex("1", 0))
    }

    @Test
    fun notificationFeedKeepsEachItemAndHidesPendingPartner() {
        val items = listOf(
            AppNotification(
                id = "partner-pending-1",
                kind = "partner",
                title = "Pending",
                message = "hidden",
                createdAt = "2026-12-18T10:00:00",
            ),
            AppNotification(
                id = "eval-1",
                kind = "evaluation",
                title = "Eval A",
                message = "A",
                createdAt = "2026-12-18T11:00:00",
                read = true,
            ),
            AppNotification(
                id = "eval-2",
                kind = "evaluation",
                title = "Eval B",
                message = "B",
                createdAt = "2026-12-18T12:00:00",
            ),
            AppNotification(
                id = "quiz-1",
                kind = "quiz",
                title = "Quiz",
                message = "Done",
                createdAt = "2026-12-18T09:00:00",
            ),
        )
        val feed = notificationFeedItems(items)
        assertEquals(listOf("eval-2", "quiz-1", "eval-1"), feed.map { it.id })
        assertTrue(feed.none { it.id.startsWith("partner-pending-") })
    }

    @Test
    fun notificationTimeLabelKeepsAReadableStamp() {
        assertEquals("2026-12-18 11:00", notificationTimeLabel("2026-12-18T11:00:00Z"))
        assertEquals("", notificationTimeLabel("  "))
    }
}
