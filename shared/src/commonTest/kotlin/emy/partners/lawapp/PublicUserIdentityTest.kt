package emy.partners.lawapp

import emy.partners.lawapp.data.remote.auth.AuthUserProfile
import emy.partners.lawapp.domain.models.PUBLIC_USER_CODE_BASE
import emy.partners.lawapp.domain.models.publicAuthorLabel
import emy.partners.lawapp.domain.models.publicUserCode
import emy.partners.lawapp.domain.models.publicUserTag
import kotlin.test.Test
import kotlin.test.assertEquals

class PublicUserIdentityTest {

    @Test
    fun publicCodeIsTenThousandPlusAccountId() {
        assertEquals(PUBLIC_USER_CODE_BASE + 5L, publicUserCode(5L))
        assertEquals("user10005", publicUserTag(5L))
        assertEquals("user15000", publicUserTag(5000L))
        assertEquals("user10000", publicUserTag(null))
    }

    @Test
    fun authorLabelNeverExposesUsernameOrCivilName() {
        assertEquals(
            "user10005",
            publicAuthorLabel(username = "@ada.okito", firstName = "Ada", lastName = "Okito", userId = 5L),
        )
        assertEquals(
            "user10005",
            publicAuthorLabel(username = "  ", firstName = "Ada", lastName = "Okito", userId = 5L),
        )
        assertEquals("user10005", publicAuthorLabel(username = null, firstName = null, lastName = null, userId = 5L))
    }

    @Test
    fun googleProfileWithoutNameUsesGeneratedHandle() {
        val profile = AuthUserProfile(userId = 5L, email = "ada@gmail.com")
        assertEquals(publicUserTag(5L), profile.displayName)
        assertEquals("@${publicUserTag(5L)}", profile.displayHandle)
    }
}
