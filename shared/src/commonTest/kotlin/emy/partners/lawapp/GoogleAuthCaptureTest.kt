package emy.partners.lawapp

import emy.partners.lawapp.data.remote.auth.GoogleAuthCapture
import emy.partners.lawapp.data.remote.auth.googleAuthCapture
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import emy.partners.lawapp.data.remote.auth.findAuthTokens

class GoogleAuthCaptureTest {
    private val jwt = "aaa.bbb.ccc"

    @Test
    fun readsJwtFromLawAppRedirect() {
        val url = "https://backend.lawapp50.com/?token=$jwt&refresh_token=refresh-1"
        assertEquals(jwt to "refresh-1", findAuthTokens(url))
        assertIs<GoogleAuthCapture.Tokens>(googleAuthCapture(url))
    }

    @Test
    fun ignoresGoogleHostAndOauthCode() {
        assertNull(findAuthTokens("https://accounts.google.com/o/oauth2/v2/auth?token=$jwt"))
        assertEquals(
            GoogleAuthCapture.Pending,
            googleAuthCapture("https://backend.lawapp50.com/oauth2/authorization/google"),
        )
        assertEquals(
            GoogleAuthCapture.Pending,
            googleAuthCapture("https://backend.lawapp50.com/login/oauth2/code/google?code=abc"),
        )
    }

    @Test
    fun readsJwtFromPageOrCookie() {
        val page = """{"token":"$jwt","refreshToken":"r2"}"""
        assertEquals(jwt to null, findAuthTokens("https://backend.lawapp50.com/", page))
        assertEquals(
            jwt to null,
            findAuthTokens("https://backend.lawapp50.com/", cookieHeader = "SESSION=abc; access=$jwt"),
        )
        assertEquals(GoogleAuthCapture.Missing, googleAuthCapture("https://backend.lawapp50.com/"))
    }
}
