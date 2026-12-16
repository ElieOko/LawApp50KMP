package emy.partners.lawapp

import emy.partners.lawapp.data.remote.sanitizeServerText
import emy.partners.lawapp.presentation.ui.formatLocalDateShort
import emy.partners.lawapp.presentation.ui.formatQuestionProgress
import emy.partners.lawapp.presentation.ui.formatScoreValue
import emy.partners.lawapp.presentation.ui.formatSubmissionScore
import emy.partners.lawapp.presentation.ui.quizScorePercent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ServerTextTest {

    @Test
    fun restoresBrokenFrenchApostrophe() {
        assertEquals("l’histoire", "l;histoire".sanitizeServerText())
        assertEquals("d’un contrat", "d;un contrat".sanitizeServerText())
        assertEquals("n’est pas", "n;est pas".sanitizeServerText())
    }

    @Test
    fun unescapesHtmlEntities() {
        assertEquals("l’histoire", "l&apos;histoire".sanitizeServerText())
        assertEquals("l’accès", "l&#39;accès".sanitizeServerText())
        assertEquals("A & B", "A &amp; B".sanitizeServerText())
    }

    @Test
    fun keepsNormalSemicolonLists() {
        assertEquals("un; deux", "un; deux".sanitizeServerText())
    }

    @Test
    fun formatsScoreWithoutNullPercent() {
        assertEquals("—", formatScoreValue(null))
        assertEquals("86\u00A0%", formatScoreValue(86))
    }

    @Test
    fun formatsSubmissionScoreFromTotalOrQcm() {
        assertEquals("80 / 86.4", formatSubmissionScore(80.0, 86.4))
        assertEquals("80", formatSubmissionScore(80.0, null))
        assertEquals("12 / 20", formatSubmissionScore(12.0, 20.0))
        assertNull(formatSubmissionScore(null, null))
    }

    @Test
    fun computesQuizScorePercent() {
        assertEquals(0, quizScorePercent(0, 0))
        assertEquals(50, quizScorePercent(1, 2))
        assertEquals(100, quizScorePercent(4, 4))
    }

    @Test
    fun hidesZeroQuestionProgress() {
        assertNull(formatQuestionProgress(0, 0))
        assertEquals("3/10", formatQuestionProgress(3, 10))
    }

    @Test
    fun formatsIsoDateInFrench() {
        assertEquals("5 sept.", formatLocalDateShort("2026-09-05"))
        assertEquals("5 sept.", formatLocalDateShort("2026-09-05T10:00:00Z"))
        assertNull(formatLocalDateShort("Hier"))
    }
}
