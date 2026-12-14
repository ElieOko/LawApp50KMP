package emy.partners.lawapp

import emy.partners.lawapp.presentation.components.basics.formatEngagementCount
import kotlin.test.Test
import kotlin.test.assertEquals

class HomeFeedPresentationTest {

    @Test
    fun formatsEngagementCountsLikeAFeed() {
        assertEquals("0", formatEngagementCount(0))
        assertEquals("999", formatEngagementCount(999))
        assertEquals("1k", formatEngagementCount(1000))
        assertEquals("1.5k", formatEngagementCount(1500))
        assertEquals("12k", formatEngagementCount(12000))
        assertEquals("1M", formatEngagementCount(1_000_000))
    }
}
