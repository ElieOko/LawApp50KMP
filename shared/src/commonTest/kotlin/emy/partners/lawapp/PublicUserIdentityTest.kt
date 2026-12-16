package emy.partners.lawapp

import emy.partners.lawapp.data.remote.auth.AuthUserProfile
import emy.partners.lawapp.domain.models.PUBLIC_USER_CODE_MIN
import emy.partners.lawapp.domain.models.PUBLIC_USER_CODE_SPAN
import emy.partners.lawapp.domain.models.publicAuthorLabel
import emy.partners.lawapp.domain.models.publicUserCode
import emy.partners.lawapp.domain.models.publicUserTag
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PublicUserIdentityTest {

    @Test
    fun publicCodeStaysInRangeAndStable() {
        val first = publicUserCode(5L)
        assertEquals(first, publicUserCode(5L))
        assertTrue(first in PUBLIC_USER_CODE_MIN until PUBLIC_USER_CODE_MIN + PUBLIC_USER_CODE_SPAN)
        assertEquals("loap_user_$first", publicUserTag(5L))
        assertTrue(publicUserCode(1L) in 5000 until 10000)
        assertTrue(publicUserCode(99L) in 5000 until 10000)
    }

    @Test
    fun authorLabelPrefersPseudoThenNameThenGeneratedTag() {
        assertEquals(
            "ada.okito",
            publicAuthorLabel(username = "@ada.okito", firstName = "Ada", lastName = "Okito", userId = 5L),
        )
        assertEquals(
            "Ada Okito",
            publicAuthorLabel(username = "  ", firstName = "Ada", lastName = "Okito", userId = 5L),
        )
        assertEquals(publicUserTag(5L), publicAuthorLabel(username = null, firstName = null, lastName = null, userId = 5L))
    }

    @Test
    fun googleProfileWithoutNameUsesGeneratedHandle() {
        val profile = AuthUserProfile(userId = 5L, email = "ada@gmail.com")
        assertEquals(publicUserTag(5L), profile.displayName)
        assertEquals("@${publicUserTag(5L)}", profile.displayHandle)
    }
}
