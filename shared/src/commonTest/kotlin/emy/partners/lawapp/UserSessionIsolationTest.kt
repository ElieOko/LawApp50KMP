package emy.partners.lawapp

import emy.partners.lawapp.data.remote.auth.AuthSession
import emy.partners.lawapp.data.remote.auth.AuthUserProfile
import emy.partners.lawapp.data.remote.auth.accessTokenForScope
import emy.partners.lawapp.data.remote.auth.decodeJwtProfile
import emy.partners.lawapp.data.remote.auth.mergeProfiles
import emy.partners.lawapp.data.remote.auth.orPrivilege
import emy.partners.lawapp.data.remote.auth.profileEligibleForMerge
import emy.partners.lawapp.data.remote.bearerAuthorizationHeader
import emy.partners.lawapp.data.remote.sanitizeBearerToken
import emy.partners.lawapp.data.session.UserDataScope
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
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

    @Test
    fun liveTokenIsRefusedWhenAnotherAccountIsBound() {
        val adminSession = AuthSession(
            accessToken = "admin-jwt",
            profile = AuthUserProfile(userId = 11L, admin = true),
        )
        assertEquals("admin-jwt", accessTokenForScope(adminSession, 11L))
        assertNull(accessTokenForScope(adminSession, 22L))
        assertEquals("admin-jwt", accessTokenForScope(adminSession, null))
        assertNull(accessTokenForScope(adminSession.copy(accessToken = "  "), 11L))
        assertNull(accessTokenForScope(null, 11L))
    }

    @Test
    fun jwtRolesGrantAdminPublishRightsWithoutIsAdminFlag() {
        val admin = decodeJwtProfile(
            unsignedJwt("""{"userId":11,"email":"admin@law.app","authorities":["ROLE_ADMIN"]}"""),
        )
        assertEquals(11L, admin?.userId)
        assertTrue(admin?.isAdmin == true)
        assertTrue(admin?.canPublishContent == true)

        val superAdmin = decodeJwtProfile(
            unsignedJwt("""{"sub":"22","roles":[{"authority":"ROLE_SUPER_ADMIN"}]}"""),
        )
        assertEquals(22L, superAdmin?.userId)
        assertTrue(superAdmin?.isSuperAdmin == true)
        assertTrue(superAdmin?.isAdmin == true)
        assertTrue(superAdmin?.canPublishContent == true)

        val merged = mergeProfiles(
            AuthUserProfile(userId = 11L, admin = true),
            AuthUserProfile(userId = 11L, email = "admin@law.app", admin = null),
        )
        assertTrue(merged?.isAdmin == true)
        assertTrue(orPrivilege(null, true) == true)
        assertTrue(orPrivilege(false, true) == true)
    }

    @Test
    fun bearerHeaderKeepsASingleRealToken() {
        assertEquals("abc.def.ghi", sanitizeBearerToken("Bearer abc.def.ghi"))
        assertEquals("abc.def.ghi", sanitizeBearerToken("  bearer abc.def.ghi  "))
        assertEquals("Bearer abc.def.ghi", bearerAuthorizationHeader("Bearer abc.def.ghi"))
        assertEquals("Bearer abc.def.ghi", bearerAuthorizationHeader("abc.def.ghi"))
        assertNull(sanitizeBearerToken("   "))
        assertNull(bearerAuthorizationHeader(""))
    }
}

@OptIn(ExperimentalEncodingApi::class)
private fun unsignedJwt(payload: String): String {
    val header = Base64.UrlSafe.encode("""{"alg":"none"}""".encodeToByteArray()).trimEnd('=')
    val body = Base64.UrlSafe.encode(payload.encodeToByteArray()).trimEnd('=')
    return "$header.$body.sig"
}
