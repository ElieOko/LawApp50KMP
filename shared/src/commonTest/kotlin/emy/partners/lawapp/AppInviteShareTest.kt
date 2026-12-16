package emy.partners.lawapp

import emy.partners.lawapp.presentation.share.LAWAPP_PLAY_STORE_URL
import emy.partners.lawapp.presentation.share.LAWAPP_SHARE_POSTER_PATH
import emy.partners.lawapp.presentation.share.lawAppInviteShareText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AppInviteShareTest {

    @Test
    fun inviteTextContainsOfficialPlayStoreListing() {
        assertEquals(
            "https://play.google.com/store/apps/details?id=emy.partners.lawapp&pcampaignid=web_share",
            LAWAPP_PLAY_STORE_URL,
        )
        val text = lawAppInviteShareText()
        assertTrue(text.contains("Découvrez LAWAPP50 !"))
        assertTrue(text.contains(LAWAPP_PLAY_STORE_URL))
        assertTrue(text.contains("Rejoignez LAWAPP50"))
        assertTrue(text.contains("Téléchargez gratuitement LAWAPP50"))
        assertEquals("drawable/lawapp_share.jpg", LAWAPP_SHARE_POSTER_PATH)
    }
}
