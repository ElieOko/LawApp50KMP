package emy.partners.lawapp

import emy.partners.lawapp.data.remote.AUTH_RECONNECT_MESSAGE
import emy.partners.lawapp.data.remote.AppJson
import emy.partners.lawapp.data.remote.USER_FACING_ERROR_FALLBACK
import emy.partners.lawapp.data.remote.extractMessage
import emy.partners.lawapp.data.remote.formatApiError
import emy.partners.lawapp.data.remote.isAuthErrorMessage
import emy.partners.lawapp.data.remote.isTechnicalErrorMessage
import emy.partners.lawapp.data.remote.toUserMessage
import emy.partners.lawapp.data.remote.userFacingMessage
import emy.partners.lawapp.data.remote.document.DocumentApiException
import emy.partners.lawapp.data.remote.quiz.QuizSummary
import emy.partners.lawapp.data.remote.quiz.matchesQuizQuery
import emy.partners.lawapp.domain.models.isPlaceholderExploreStory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class UserFacingErrorTest {

    @Test
    fun hidesEndpointAndHttpTechnicalMessages() {
        assertTrue(isTechnicalErrorMessage("Method Not Allowed · /api/v1/public/contenu"))
        assertTrue(isTechnicalErrorMessage("Chargement impossible (403)"))
        assertTrue(isTechnicalErrorMessage("Acces non autorise sur /api/v1/unprotected"))
        assertTrue(isTechnicalErrorMessage("Invalid or missing JWT token"))
        assertTrue(isAuthErrorMessage("Invalid or missing JWT token"))
        assertTrue(isAuthErrorMessage("Token Bearer manquant"))
        assertFalse(isAuthErrorMessage("Connectez-vous pour continuer."))
        assertTrue(isTechnicalErrorMessage("""{"status":404,"path":"/v1/protected/quiz"}"""))
        assertFalse(isTechnicalErrorMessage("Connectez-vous pour choisir un type de compte"))
        assertFalse(isTechnicalErrorMessage("Vérifiez votre connexion puis réessayez."))
    }

    @Test
    fun mapsTechnicalThrowablesToFriendlyFallback() {
        val error = Exception("Forbidden · /api/v1/protected/quiz")
        assertEquals("Réessayez dans un instant.", error.toUserMessage("Réessayez dans un instant."))
        assertEquals(
            USER_FACING_ERROR_FALLBACK,
            userFacingMessage("Internal Server Error (500)"),
        )
        assertEquals(
            "Connectez-vous pour continuer.",
            userFacingMessage("Connectez-vous pour continuer.", "fallback"),
        )
        assertEquals(
            AUTH_RECONNECT_MESSAGE,
            DocumentApiException("Invalid or missing JWT token").toUserMessage("fallback"),
        )
        assertEquals(
            AUTH_RECONNECT_MESSAGE,
            formatApiError(
                """{"status":401,"error":"Unauthorized","message":"Invalid or missing JWT token"}""",
                401,
                "Chargement des documents impossible",
            ),
        )
        assertEquals(
            AUTH_RECONNECT_MESSAGE,
            AppJson.extractMessage(
                """{"status":401,"message":"Invalid or missing JWT token","path":"/api/v1/protected/document"}""",
            ),
        )
    }

    @Test
    fun quizSearchMatchesTitleDescriptionAndNotion() {
        val quiz = QuizSummary(
            id = 1,
            title = "Contrats civils",
            description = "Clauses et obligations",
            notionTypeId = 2,
            notionTypeLabel = "Droit civil",
        )
        assertTrue(matchesQuizQuery(quiz, "contrat"))
        assertTrue(matchesQuizQuery(quiz, "CIVIL"))
        assertTrue(matchesQuizQuery(quiz, "clause"))
        assertFalse(matchesQuizQuery(quiz, "penal"))
        assertTrue(matchesQuizQuery(quiz, "  "))
    }

    @Test
    fun placeholderFeaturedStoriesAreHidden() {
        assertTrue(isPlaceholderExploreStory("Droit du numerique"))
        assertTrue(isPlaceholderExploreStory("Droit moderne en RDC "))
        assertTrue(isPlaceholderExploreStory("LawApp50"))
        assertTrue(isPlaceholderExploreStory("2.50"))
        assertFalse(isPlaceholderExploreStory("Guide du locataire"))
    }
}
