package emy.partners.lawapp

import emy.partners.lawapp.data.remote.AppJson
import emy.partners.lawapp.data.remote.auth.AuthUserProfile
import emy.partners.lawapp.data.remote.auth.canSubmit
import emy.partners.lawapp.data.remote.auth.mergeProfiles
import emy.partners.lawapp.data.remote.auth.parseAuthUserProfile
import emy.partners.lawapp.data.remote.auth.parsePartnerRequest
import emy.partners.lawapp.data.remote.contenu.ContenuEntityDto
import emy.partners.lawapp.data.remote.contenu.ContenuFeedItemDto
import emy.partners.lawapp.data.remote.contenu.toFeedItem
import emy.partners.lawapp.data.remote.document.DocumentEntityDto
import emy.partners.lawapp.data.remote.document.toLibraryDocument
import emy.partners.lawapp.data.remote.evaluation.EvaluationSessionDto
import emy.partners.lawapp.data.remote.evaluation.parseTypeEvaluationList
import emy.partners.lawapp.data.remote.evaluation.toCreateRequest
import emy.partners.lawapp.data.remote.evaluation.toSession
import emy.partners.lawapp.data.remote.toApiDate
import emy.partners.lawapp.domain.models.EvaluationDAO
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PartnerInteractiveMappingTest {

    private val json = AppJson

    @Test
    fun hidesSocialChromeWhenInteractiveIsFalse() {
        val interactive = json.decodeFromString(
            ContenuEntityDto.serializer(),
            """{"id":1,"title":"Live","is_interactive":true}""",
        )
        val hidden = json.decodeFromString(
            ContenuEntityDto.serializer(),
            """{"id":2,"title":"Annonce","interactive":false}""",
        )
        val missing = json.decodeFromString(
            ContenuEntityDto.serializer(),
            """{"id":3,"title":"Ancien"}""",
        )
        assertTrue(ContenuFeedItemDto(contenu = interactive).toFeedItem()!!.interactive)
        assertFalse(ContenuFeedItemDto(contenu = hidden).toFeedItem()!!.interactive)
        assertTrue(ContenuFeedItemDto(contenu = missing).toFeedItem()!!.interactive)
    }

    @Test
    fun hidesDocumentPriceWhenViewIsFalse() {
        val hidden = json.decodeFromString(
            DocumentEntityDto.serializer(),
            """{"id":12,"title":"Code","price":1500,"is_view":false,"active":true}""",
        ).toLibraryDocument()
        val shown = json.decodeFromString(
            DocumentEntityDto.serializer(),
            """{"id":13,"title":"Code","price":1500,"view":true,"active":true}""",
        ).toLibraryDocument()
        val missing = json.decodeFromString(
            DocumentEntityDto.serializer(),
            """{"id":14,"title":"Code","price":1500,"active":true}""",
        ).toLibraryDocument()
        assertFalse(hidden!!.view)
        assertTrue(shown!!.view)
        assertTrue(missing!!.view)
        assertEquals(1500L, hidden.price)
    }

    @Test
    fun parsesTypeEvaluationsAndSendsIdOnCreate() {
        val types = parseTypeEvaluationList(
            """{"typeEvaluations":[
              {"id":4,"name":"Interrogation","isActive":true},
              {"id":9,"code":"HIDDEN","active":false}
            ]}""",
        )
        assertEquals(1, types.size)
        assertEquals(4L, types.first().id)
        assertEquals("Interrogation", types.first().displayName)

        val dao = EvaluationDAO(
            title = "Interro 3",
            description = "Droit civil",
            compteur = 30,
            startDate = "13/08/2026",
            endDate = "14/08/2026",
            typeEvaluationId = 4L,
            typeEvaluation = "Interrogation",
        )
        val request = dao.toCreateRequest(
            startDateApi = toApiDate(dao.startDate),
            endDateApi = toApiDate(dao.endDate),
        )
        assertEquals(4L, request.typeEvaluationId)
        assertEquals("Interrogation", request.typeEvaluation)
    }

    @Test
    fun mapsNestedAndStringTypeEvaluationOnSession() {
        val nested = json.decodeFromString(
            EvaluationSessionDto.serializer(),
            """{"id":21,"title":"Cas","typeEvaluationId":4,"typeEvaluation":{"id":4,"name":"Devoir"}}""",
        )
        val named = json.decodeFromString(
            EvaluationSessionDto.serializer(),
            """{"id":22,"title":"QCM","typeEvaluation":"Exercice"}""",
        )
        val nestedSession = nested.toSession(canAnswer = true, alreadySubmitted = false)!!
        val namedSession = named.toSession(canAnswer = true, alreadySubmitted = false)!!
        assertEquals(4L, nestedSession.typeEvaluationId)
        assertEquals("Devoir", nestedSession.typeEvaluationName)
        assertEquals("Exercice", namedSession.typeEvaluationName)
    }

    @Test
    fun parsesPartnerFlagAndProfileImage() {
        val profile = json.decodeFromString(
            AuthUserProfile.serializer(),
            """{"userId":8,"email":"a@b.c","is_partner":true,"images":"https://cdn.lawapp50.com/a.png"}""",
        )
        assertTrue(profile.isPartner)
        assertEquals("https://cdn.lawapp50.com/a.png", profile.resolvedAvatarUri)

        val guest = json.decodeFromString(
            AuthUserProfile.serializer(),
            """{"userId":9,"isPartner":false}""",
        )
        assertFalse(guest.isPartner)

        val merged = mergeProfiles(guest, profile)!!
        assertTrue(merged.isPartner)
        assertEquals("https://cdn.lawapp50.com/a.png", merged.resolvedAvatarUri)
        assertTrue(profile.canPublishContent)
        assertFalse(guest.canPublishContent)
    }

    @Test
    fun parsesMePayloadPartnerAdminAndSuperAdmin() {
        val me = parseAuthUserProfile(
            """
            {
              "user": {
                "userId": 8,
                "email": "partner@law.app",
                "firstName": "Ada",
                "lastName": "Okito",
                "phone": "099",
                "city": "Kinshasa",
                "certified": true,
                "premium": false,
                "isPartner": true,
                "isAdmin": true,
                "isSuperAdmin": false,
                "images": "https://cdn.lawapp50.com/a.png",
                "image": "https://cdn.lawapp50.com/a.png"
              },
              "teacher": null,
              "student": null
            }
            """.trimIndent(),
        )
        assertEquals(8L, me?.userId)
        assertEquals("Ada", me?.firstName)
        assertEquals("Okito", me?.lastName)
        assertEquals("partner@law.app", me?.email)
        assertTrue(me?.isPartner == true)
        assertTrue(me?.isAdmin == true)
        assertFalse(me?.isSuperAdmin == true)
        assertTrue(me?.canPublishContent == true)
        assertTrue(me?.canCreateQuizzes == true)
        assertEquals("https://cdn.lawapp50.com/a.png", me?.resolvedAvatarUri)

        val login = parseAuthUserProfile(
            """{"member":{"user":{"userId":3,"email":"a@b.c","isPartner":false,"isAdmin":false,"isSuperAdmin":true}}}""",
        )
        assertEquals(3L, login?.userId)
        assertFalse(login?.isPartner == true)
        assertTrue(login?.canPublishContent == true)
        assertTrue(login?.canCreateQuizzes == true)
        assertTrue(login?.isSuperAdmin == true)
    }

    @Test
    fun adminAndTeacherCanCreateQuizzesFromJwtFlags() {
        assertTrue(AuthUserProfile(admin = true).canCreateQuizzes)
        assertTrue(AuthUserProfile(admin = true).canPublishContent)
        assertTrue(AuthUserProfile(accountName = "teacher").canCreateQuizzes)
        assertFalse(AuthUserProfile(accountName = "student").canCreateQuizzes)
        assertTrue(AuthUserProfile(superAdmin = true).canPublishContent)
        assertTrue(AuthUserProfile(superAdmin = true).canCreateQuizzes)
        assertFalse(AuthUserProfile(admin = false, partner = false).canPublishContent)
        assertFalse(AuthUserProfile(admin = false, partner = false).canCreateQuizzes)
    }

    @Test
    fun parsesPartnerRequestFromMeAndCurrentEndpoints() {
        val pending = parsePartnerRequest(
            """
            {
              "user": { "userId": 8, "email": "a@b.c", "isPartner": false },
              "partnerRequest": {
                "id": 12,
                "userId": 8,
                "status": "pending",
                "message": "Je veux publier",
                "createdAt": "2026-12-16T10:00:00Z"
              }
            }
            """.trimIndent(),
        )
        assertEquals(12L, pending?.id)
        assertTrue(pending?.isPending == true)
        assertEquals("Je veux publier", pending?.message)
        assertFalse(pending.canSubmit(isPartner = false))
        assertFalse(pending.canSubmit(isPartner = true))

        val none = parsePartnerRequest(
            """{"user":{"userId":8,"isPartner":false},"partnerRequest":null}""",
        )
        assertEquals(null, none)
        assertTrue(none.canSubmit(isPartner = false))
        assertFalse(none.canSubmit(isPartner = true))

        val current = parsePartnerRequest(
            """{"request":{"id":4,"status":"rejected","rejectionReason":"Dossier incomplet"}}""",
        )
        assertTrue(current?.isRejected == true)
        assertEquals("Dossier incomplet", current?.rejectionReason)
        assertTrue(current.canSubmit(isPartner = false))

        val submitted = parsePartnerRequest(
            """{"message":"Demande enregistree","request":{"id":9,"status":"pending"}}""",
        )
        assertTrue(submitted?.isPending == true)
        assertEquals(9L, submitted?.id)

        val accepted = parsePartnerRequest(
            """{"request":{"id":2,"status":"accepted"}}""",
        )
        assertTrue(accepted?.isAccepted == true)
        assertFalse(accepted.canSubmit(isPartner = true))
    }
}
