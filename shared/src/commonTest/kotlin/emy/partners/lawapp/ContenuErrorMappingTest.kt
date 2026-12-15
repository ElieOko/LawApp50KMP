package emy.partners.lawapp

import emy.partners.lawapp.data.remote.contenu.formatContenuError
import kotlin.test.Test
import kotlin.test.assertEquals

class ContenuErrorMappingTest {

    @Test
    fun mapsProdMethodNotAllowedWithoutMessageField() {
        val body = """
            {"timestamp":"2026-12-12T09:10:57.190Z","status":405,"error":"Method Not Allowed","path":"/api/v1/public/contenu"}
        """.trimIndent()
        assertEquals(
            "Impossible de terminer cette action. Réessayez.",
            formatContenuError(body, 405),
        )
    }

    @Test
    fun prefersFriendlyMessageOverJwtAndPath() {
        val body = """{"status":401,"error":"Unauthorized","message":"Invalid or missing JWT token","path":"/api/v1/private/contenu"}"""
        assertEquals("Reconnectez-vous pour continuer.", formatContenuError(body, 401))
    }

    @Test
    fun keepsBusinessMessageWhenItIsUserFacing() {
        val body = """{"status":400,"message":"Le titre est obligatoire"}"""
        assertEquals("Le titre est obligatoire", formatContenuError(body, 400))
    }
}
