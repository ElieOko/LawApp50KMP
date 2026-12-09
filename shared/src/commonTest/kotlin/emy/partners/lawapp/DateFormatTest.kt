package emy.partners.lawapp

import emy.partners.lawapp.presentation.ui.formatLocalDateWithYear
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DateFormatTest {

    @Test
    fun closingDateIncludesYearInTheAppLocale() {
        assertEquals("5 sept. 2026", formatLocalDateWithYear("2026-09-05"))
        assertEquals("5 sept. 2026", formatLocalDateWithYear("2026-09-05T18:30:00Z"))
        assertEquals("5 Sept. 2026", formatLocalDateWithYear("2026-09-05", english = true))
        assertNull(formatLocalDateWithYear(null))
        assertNull(formatLocalDateWithYear("pas une date"))
    }
}
