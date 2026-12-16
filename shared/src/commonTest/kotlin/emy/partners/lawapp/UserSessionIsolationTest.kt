package emy.partners.lawapp

import emy.partners.lawapp.data.remote.auth.AuthUserProfile
import emy.partners.lawapp.data.remote.auth.profileEligibleForMerge
import emy.partners.lawapp.data.session.UserDataScope
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class UserSessionIsolationTest {

    @AfterTest
    fun tearDown() {
        UserDataScope.resetForTests()
    }

    @Test
    fun diskKeysNeverOverlapBetweenAccounts() {
        val first = UserDataScope.diskKey("lawapp_quiz_list_cache", 11L)
        val second = UserDataScope.diskKey("lawapp_quiz_list_cache", 22L)
        assertEquals("lawapp_quiz_list_cache_u11", first)
        assertEquals("lawapp_quiz_list_cache_u22", second)
        assertNotEquals(first, second)
        assertNull(UserDataScope.diskKey("lawapp_quiz_list_cache", null))
        assertNull(UserDataScope.diskKey("lawapp_evaluation_list_cache", null))
        assertNull(UserDataScope.diskKey("lawapp_contenu_feed_cache", null))
        assertEquals("lawapp_notifications_cache_u11", UserDataScope.diskKey("lawapp_notifications_cache", 11L))
        assertNotEquals(
            UserDataScope.diskKey("lawapp_notifications_cache", 11L),
            UserDataScope.diskKey("lawapp_notifications_cache", 22L),
        )
    }

    @Test
    fun bindIncrementsGenerationAndInvalidatesPreviousEpoch() {
        UserDataScope.resetForTests()
        assertTrue(UserDataScope.bind(11L))
        val first = UserDataScope.snapshot()
        assertEquals(11L, first.userId)
        assertFalse(UserDataScope.bind(11L))
        assertTrue(UserDataScope.isCurrent(first))

        assertTrue(UserDataScope.bind(22L))
        val second = UserDataScope.snapshot()
        assertEquals(22L, second.userId)
        assertFalse(UserDataScope.isCurrent(first))
        assertTrue(UserDataScope.isCurrent(second))
        assertTrue(second.generation > first.generation)

        assertTrue(UserDataScope.bind(null))
        assertNull(UserDataScope.currentUserId())
        assertFalse(UserDataScope.isCurrent(second))
        assertNull(UserDataScope.diskKey("lawapp_quiz_list_cache"))
    }

    @Test
    fun profileMergeIsRefusedAcrossDifferentAccounts() {
        val saved = AuthUserProfile(userId = 11L, email = "alice@law.app", firstName = "Alice")
        val other = AuthUserProfile(userId = 22L, email = "bob@law.app", firstName = "Bob")
        val incomplete = AuthUserProfile(userId = null, email = null, firstName = "Guest")

        assertFalse(profileEligibleForMerge(saved, other))
        assertFalse(profileEligibleForMerge(saved, incomplete))
        assertTrue(profileEligibleForMerge(saved, AuthUserProfile(userId = 11L, email = "alice@law.app")))
        assertTrue(
            profileEligibleForMerge(
                AuthUserProfile(userId = null, email = "alice@law.app"),
                AuthUserProfile(userId = null, email = "alice@law.app"),
            ),
        )
    }
}
