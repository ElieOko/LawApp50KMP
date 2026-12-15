package emy.partners.lawapp

import emy.partners.lawapp.data.Constants
import emy.partners.lawapp.data.local.AccountSecurityConsentState
import emy.partners.lawapp.data.local.AccountSecurityEngagementCopy
import emy.partners.lawapp.data.remote.AppJson
import emy.partners.lawapp.data.remote.evaluation.EvaluationAnswerableSummaryDto
import emy.partners.lawapp.data.remote.evaluation.EvaluationPassageDto
import emy.partners.lawapp.data.remote.evaluation.ResolveAccessCodeRequest
import emy.partners.lawapp.data.remote.evaluation.toSession
import emy.partners.lawapp.data.remote.evaluation.toTakeSheet
import emy.partners.lawapp.data.remote.extractArray
import emy.partners.lawapp.domain.models.EvaluationHubFilter
import emy.partners.lawapp.domain.models.EvaluationSession
import emy.partners.lawapp.domain.models.EvaluationStatus
import emy.partners.lawapp.domain.models.buildEvaluationHub
import emy.partners.lawapp.domain.models.buildExploreCatalog
import emy.partners.lawapp.domain.models.classifyEvaluationHubBucket
import emy.partners.lawapp.domain.models.defaultExploreTopics
import emy.partners.lawapp.domain.models.filterExploreBlogs
import emy.partners.lawapp.domain.models.isPlaceholderExploreStory
import emy.partners.lawapp.presentation.pages.explore.ExploreCardLayout
import kotlinx.serialization.json.decodeFromJsonElement
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class EvaluationHubAndExploreTest {

    private val json = AppJson

    @Test
    fun hubIsolatesThematicBucketsAndLimitsPreview() {
        val sessions = listOf(
            sampleSession(1, title = "Pour vous civil", fromForMe = true),
            sampleSession(2, title = "En cours penal", completedQuestions = 4, progress = 0.4f),
            sampleSession(3, title = "Terminee travail", status = EvaluationStatus.Completed, alreadySubmitted = true),
            sampleSession(4, title = "Creation interne", fromMine = true),
            sampleSession(5, title = "Pour vous numerique", fromForMe = true),
            sampleSession(6, title = "Pour vous constitution", fromForMe = true),
            sampleSession(7, title = "Pour vous procedure", fromForMe = true),
            sampleSession(8, title = "Pour vous fiscal", fromForMe = true),
        )
        val preview = buildEvaluationHub(
            sessions = sessions,
            selected = EvaluationHubFilter.ForYou,
            forMeIds = setOf(1, 5, 6, 7, 8),
            mineIds = setOf(4),
            expanded = false,
            previewLimit = 4,
        )
        assertEquals(EvaluationHubFilter.ForYou, preview.selected)
        assertEquals(5, preview.forYouCount)
        assertEquals(1, preview.inProgressCount)
        assertEquals(1, preview.completedCount)
        assertEquals(1, preview.createdCount)
        assertEquals(4, preview.visibleItems.size)
        assertEquals(1, preview.hiddenCount)
        assertTrue(preview.visibleItems.all { it.fromForMe })
        assertEquals(
            EvaluationHubFilter.Created,
            classifyEvaluationHubBucket(sessions.first { it.id == 4L }, emptySet(), setOf(4)),
        )

        val search = buildEvaluationHub(
            sessions = sessions,
            query = "penal",
            selected = EvaluationHubFilter.InProgress,
            expanded = true,
        )
        assertEquals(1, search.visibleItems.size)
        assertEquals("En cours penal", search.visibleItems.first().title)
        assertEquals(0, search.hiddenCount)
    }

    @Test
    fun hubDoesNotDumpLockedPrivateEvaluationsInForYou() {
        val locked = sampleSession(
            id = 11,
            title = "Code secret",
            requiresCode = true,
            unlocked = false,
            canAnswer = false,
        )
        val hub = buildEvaluationHub(sessions = listOf(locked), selected = EvaluationHubFilter.ForYou)
        assertEquals(0, hub.forYouCount)
        assertTrue(hub.visibleItems.isEmpty())
    }

    @Test
    fun explorerKeepsTopicsIsolatedAndDoesNotDumpEverything() {
        val topics = defaultExploreTopics()
        val numerique = topics.first { it.name == "Numerique" }
        val filtered = filterExploreBlogs(Constants.blog, numerique, "")
        assertTrue(filtered.isNotEmpty())
        assertTrue(filtered.all { it.title.contains("numerique", ignoreCase = true) || it.description.contains("numerique", ignoreCase = true) })
        assertTrue(filtered.size < Constants.blog.size)

        val emptyQuery = filterExploreBlogs(Constants.blog, numerique, "xyz-introuvable")
        assertTrue(emptyQuery.isEmpty())

        val catalog = buildExploreCatalog(
            blogs = Constants.blog,
            topic = topics.first(),
            query = "",
            expanded = false,
            previewLimit = 1,
        )
        assertTrue(Constants.blog.all { isPlaceholderExploreStory(it.title) })
        assertEquals(0, catalog.featured.size)
        assertEquals(0, catalog.list.size)
        assertEquals(0, catalog.total)
    }

    @Test
    fun exploreCardsStayCompactInsteadOfStretching() {
        assertEquals(2, ExploreCardLayout.columns(360))
        assertTrue(ExploreCardLayout.cardWidthDp(360) <= ExploreCardLayout.MaxWidthDp)
        assertTrue(ExploreCardLayout.cardWidthDp(360) < 180)
        assertTrue(ExploreCardLayout.columns(720) >= 3)
        assertEquals(ExploreCardLayout.MaxWidthDp, ExploreCardLayout.cardWidthDp(900))
        assertTrue(ExploreCardLayout.FeaturedWidthDp < 192)
    }

    @Test
    fun mapsForMeSummaryAndResolveCodePayloadFromCurrentSwagger() {
        val body = """
            {
              "evaluations":[
                {
                  "id":12,
                  "title":"Interro parcours",
                  "description":"Ciblee",
                  "startDate":"2026-12-01",
                  "endDate":"2026-12-10",
                  "publicationScope":"FREE",
                  "audienceMode":"OPEN",
                  "requiresAccessCode":false,
                  "academicPathRequired":true,
                  "openAudience":false
                }
              ]
            }
        """.trimIndent()
        val items = json.extractArray(body, "evaluations", "session", "forMe")
            .map { json.decodeFromJsonElement(EvaluationAnswerableSummaryDto.serializer(), it) }
        assertEquals(1, items.size)
        val session = items.first().toSession(canAnswer = true, alreadySubmitted = false, fromForMe = true)
        assertNotNull(session)
        assertEquals(12L, session.id)
        assertEquals("Pour vous", session.domain)
        assertTrue(session.academicPathRequired)
        assertTrue(session.fromForMe)
        assertTrue(session.canAnswer)

        val encoded = json.encodeToString(
            ResolveAccessCodeRequest.serializer(),
            ResolveAccessCodeRequest(accessCode = "ABC123"),
        )
        assertTrue(encoded.contains("ABC123"))
        assertTrue(encoded.contains("accessCode"))
    }

    @Test
    fun passageUsesDurationMinutesFromUpdatedSwagger() {
        val passage = EvaluationPassageDto(
            id = 9,
            title = "Session",
            compteur = 0,
            durationMinutes = 20,
            questions = emptyList(),
        )
        val sheet = passage.toTakeSheet()
        assertNotNull(sheet)
        assertEquals(20L, sheet.compteurMinutes)
    }

    @Test
    fun securityEngagementCopyIsIndexedAndComplete() {
        val copy = AccountSecurityEngagementCopy
        assertTrue(copy.CheckboxFr.contains("accepte", ignoreCase = true))
        assertTrue(copy.CheckboxFr.contains("politique de confidentialité", ignoreCase = true))
        assertTrue(copy.TitleFr.contains("confidential", ignoreCase = true))
        assertEquals("Lire la politique", copy.SeeMoreFr)
        assertEquals("Read the policy", copy.SeeMoreEn)
        assertTrue(copy.DetailsFr.any { it.contains("SaaS") })
        assertTrue(copy.DetailsFr.any { it.contains("VPS") })
        assertTrue(copy.DetailsFr.any { it.contains("cloud", ignoreCase = true) })
        assertEquals(4, copy.Sections.size)
        val state = AccountSecurityConsentState(accepted = true, version = "1", acceptedAtEpochMs = 10)
        assertTrue(state.accepted)
        assertEquals("1", state.version)
        assertFalse(copy.DetailsEn.isEmpty())
    }

    private fun sampleSession(
        id: Long,
        title: String,
        status: EvaluationStatus = EvaluationStatus.InProgress,
        completedQuestions: Int = 0,
        progress: Float = 0f,
        alreadySubmitted: Boolean = false,
        requiresCode: Boolean = false,
        unlocked: Boolean = true,
        canAnswer: Boolean = true,
        fromForMe: Boolean = false,
        fromMine: Boolean = false,
    ) = EvaluationSession(
        id = id,
        title = title,
        domain = "Droit",
        description = title,
        status = status,
        progress = progress,
        score = null,
        questionCount = 10,
        completedQuestions = completedQuestions,
        duration = "10 min",
        updatedAt = "Aujourd'hui",
        level = "Test",
        canAnswer = canAnswer,
        alreadySubmitted = alreadySubmitted,
        requiresCode = requiresCode,
        unlocked = unlocked,
        fromForMe = fromForMe,
        fromMine = fromMine,
    )
}
