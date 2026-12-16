package emy.partners.lawapp

import emy.partners.lawapp.data.remote.AppJson
import emy.partners.lawapp.data.remote.evaluation.EvaluationQuestionKind
import emy.partners.lawapp.data.remote.evaluation.EvaluationSessionDto
import emy.partners.lawapp.data.remote.evaluation.decodeEvaluationPassage
import emy.partners.lawapp.data.remote.evaluation.formatCountdown
import emy.partners.lawapp.data.remote.evaluation.remainingSeconds
import emy.partners.lawapp.data.remote.evaluation.resolveCompteurMinutes
import emy.partners.lawapp.data.remote.evaluation.toCreateRequest
import emy.partners.lawapp.data.remote.evaluation.toSession
import emy.partners.lawapp.data.remote.evaluation.toTakeSheet
import emy.partners.lawapp.data.remote.evaluation.withFallbackMinutes
import emy.partners.lawapp.data.remote.extractArray
import emy.partners.lawapp.data.remote.quiz.decodeQuizDetailBody
import emy.partners.lawapp.data.remote.quiz.decodeQuizNotionTypes
import emy.partners.lawapp.data.remote.quiz.progressByQuizId
import emy.partners.lawapp.data.remote.quiz.decodeQuizProgression
import emy.partners.lawapp.data.remote.quiz.decodeQuizSubmitResult
import emy.partners.lawapp.data.remote.quiz.decodeQuizSummaryList
import emy.partners.lawapp.data.remote.quiz.decodeQuizTypes
import emy.partners.lawapp.data.remote.quiz.toPlayContent
import emy.partners.lawapp.data.remote.quiz.toSummary
import emy.partners.lawapp.data.remote.toApiDate
import emy.partners.lawapp.domain.models.EvaluationDAO
import emy.partners.lawapp.domain.models.EvaluationStatus
import emy.partners.lawapp.domain.models.Question
import emy.partners.lawapp.domain.models.QuestionOption
import emy.partners.lawapp.domain.models.QuestionOptionDAO
import kotlinx.serialization.json.decodeFromJsonElement
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class QuizEvaluationApiMappingTest {

    private val json = AppJson

    @Test
    fun parsesPublicEvaluationsAndBuildsTakeSheet() {
        val body = """
            {
              "message":"Liste des évaluations",
              "session":[
                {
                  "id":4,
                  "title":"Evaluation Kotlin",
                  "description":"string",
                  "compteur":0,
                  "fileContent":"string",
                  "startDate":"2026-04-03",
                  "endDate":"2026-04-05",
                  "option":[
                    {
                      "question":{"id":4,"evaluationId":4,"title":"Kotlin mot clé pour declarer des variables","point":5.0},
                      "questionOption":[
                        {"id":8,"questionId":4,"option":"val et var","isValid":true},
                        {"id":9,"questionId":4,"option":"interface et mut","isValid":false},
                        {"id":10,"questionId":4,"option":"list et array","isValid":false}
                      ]
                    }
                  ],
                  "ouverte":[],
                  "caseStudy":[]
                }
              ]
            }
        """.trimIndent()

        val items = json.extractArray(body, "session", "evaluations", "data")
            .map { json.decodeFromJsonElement(EvaluationSessionDto.serializer(), it) }
        assertEquals(1, items.size)
        val dto = items.first()
        val session = dto.toSession(canAnswer = true, alreadySubmitted = false)
        assertNotNull(session)
        assertEquals(4L, session.id)
        assertEquals("Evaluation Kotlin", session.title)
        assertEquals(EvaluationStatus.InProgress, session.status)
        assertEquals(1, session.questionCount)
        assertTrue(session.canAnswer)

        val sheet = dto.toTakeSheet()
        assertNotNull(sheet)
        assertEquals(1, sheet.questions.size)
        assertEquals(4L, sheet.questions.first().id)
        assertEquals(3, sheet.questions.first().options.size)
        assertEquals(8L, sheet.questions.first().options.first().id)
        assertEquals(0L, sheet.compteurMinutes)
    }

    @Test
    fun mapsEvaluationCompteurAsChronoMinutes() {
        val body = """
            {
              "id":9,
              "title":"Interrogation 1 Kotlin",
              "description":"QCM",
              "compteur":45,
              "startDate":"2026-08-13",
              "endDate":"2026-08-14",
              "option":[
                {
                  "question":{"id":1,"evaluationId":9,"title":"val ou var","point":1.0},
                  "questionOption":[
                    {"id":1,"questionId":1,"option":"val","isValid":true}
                  ]
                }
              ],
              "ouverte":[],
              "caseStudy":[]
            }
        """.trimIndent()
        val dto = json.decodeFromString(EvaluationSessionDto.serializer(), body)
        val session = dto.toSession(canAnswer = true, alreadySubmitted = false)
        assertNotNull(session)
        assertEquals(45L, session.compteurMinutes)
        assertEquals("45 min", session.duration)

        val sheet = dto.toTakeSheet()
        assertNotNull(sheet)
        assertEquals(45L, sheet.compteurMinutes)

        val passage = emy.partners.lawapp.data.remote.evaluation.EvaluationPassageDto(
            id = 9,
            title = "Interrogation 1 Kotlin",
            compteur = null,
            questions = emptyList(),
        )
        val passageSheet = passage.toTakeSheet()
        assertNotNull(passageSheet)
        assertEquals(0L, passageSheet.compteurMinutes)
        assertEquals(45L, passageSheet.withFallbackMinutes(session.compteurMinutes ?: 0L).compteurMinutes)
    }

    @Test
    fun countdownUsesCompteurMinutesFromStartTime() {
        val started = 1_000_000L
        assertEquals(-1L, remainingSeconds(started, 0, started))
        assertEquals(30 * 60L, remainingSeconds(started, 30, started))
        assertEquals(29 * 60L, remainingSeconds(started, 30, started + 60_000L))
        assertEquals(0L, remainingSeconds(started, 30, started + 30 * 60_000L))
        assertEquals(0L, remainingSeconds(started, 30, started + 40 * 60_000L))
        assertEquals("30:00", formatCountdown(30 * 60L))
        assertEquals("01:00", formatCountdown(60))
        assertEquals("00:09", formatCountdown(9))
        assertEquals("1:05:07", formatCountdown(3907))
        assertEquals(45L, resolveCompteurMinutes(0, null, 45, 10))
        assertEquals(0L, resolveCompteurMinutes(0, null, -3))
    }

    @Test
    fun mapsCreatedEvaluationToApiRequest() {
        val dao = EvaluationDAO(
            title = "Interro 3",
            description = "Droit civil",
            compteur = 30,
            startDate = "13/08/2026",
            endDate = "14/08/2026",
            option = listOf(
                QuestionOptionDAO(
                    question = Question(title = "Un contrat valide repose sur ?"),
                    questionOption = listOf(
                        QuestionOption(title = "Le consentement", isCorrect = true),
                        QuestionOption(title = "Un temoin", isCorrect = false),
                    )
                )
            )
        )
        val request = dao.toCreateRequest(
            startDateApi = toApiDate(dao.startDate),
            endDateApi = toApiDate(dao.endDate),
        )
        assertEquals("Interro 3", request.title)
        assertEquals("2026-08-13", request.startDate)
        assertEquals("2026-08-14", request.endDate)
        assertEquals(30L, request.compteur)
        assertEquals(1, request.option.size)
        assertEquals("Le consentement", request.option.first().questionOption.first().option)
        assertTrue(request.option.first().questionOption.first().goal)
    }

    @Test
    fun parsesQuizListAndDetail() {
        val listBody = """
            {
              "message":"Liste des quiz",
              "quiz":[
                {
                  "id":12,
                  "title":"Quiz droit civil",
                  "description":"Contrats",
                  "userId":1,
                  "notionTypeId":2,
                  "createdAt":"2026-04-01T00:00:00",
                  "isActive":true
                }
              ]
            }
        """.trimIndent()
        val quizzes = decodeQuizSummaryList(json, listBody).mapNotNull { it.toSummary() }
        assertEquals(1, quizzes.size)
        assertEquals(12L, quizzes.first().id)
        assertEquals("Quiz droit civil", quizzes.first().title)

        val detailBody = """
            {
              "quiz":{
                "id":12,
                "title":"Quiz droit civil",
                "description":"Contrats",
                "notionTypeId":2,
                "notionType":{"id":2,"code":"DROIT","label":"Droit"},
                "levels":[
                  {
                    "id":1,
                    "title":"Niveau 1",
                    "levelOrder":1,
                    "questions":[
                      {
                        "id":7,
                        "title":"Quel element rend un contrat valable ?",
                        "point":1.0,
                        "options":[
                          {"id":1,"option":"Le consentement","valid":true},
                          {"id":2,"option":"Un avocat","valid":false}
                        ]
                      }
                    ]
                  }
                ]
              }
            }
        """.trimIndent()
        val detail = decodeQuizDetailBody(json, detailBody).toPlayContent()
        assertNotNull(detail)
        assertEquals(1, detail.levels.size)
        assertEquals("Le consentement", detail.levels.first().questions.first().options.first())
        assertEquals(0, detail.levels.first().questions.first().correctIndex)
    }

    @Test
    fun parsesLiveQuizListWrapperAndIsValidOptions() {
        val listBody = """
            {
              "quizzes":[
                {
                  "id":4,
                  "title":"Contrats",
                  "description":"Obligations",
                  "userId":1,
                  "notionTypeId":1,
                  "isActive":true,
                  "createdAt":[2026,8,13,16,0,47]
                }
              ]
            }
        """.trimIndent()
        val quizzes = decodeQuizSummaryList(json, listBody).mapNotNull { it.toSummary() }
        assertEquals(1, quizzes.size)
        assertEquals(4L, quizzes.first().id)
        assertEquals("Contrats", quizzes.first().title)

        val liveNotionTypes = """
            {
              "notionTypes":[
                {
                  "id":1,
                  "code":"DROIT",
                  "label":"Droit",
                  "description":"Notions juridiques et sciences du droit",
                  "isActive":true,
                  "createdAt":"2026-08-13T16:00:47.243081"
                }
              ]
            }
        """.trimIndent()
        val types = decodeQuizNotionTypes(json, liveNotionTypes)
        assertEquals(1, types.size)
        assertEquals(1L, types.first().id)
        assertEquals("Droit", types.first().label)
        assertEquals(true, types.first().active)

        val detailBody = """
            {
              "quiz":{
                "id":4,
                "title":"Contrats",
                "description":"Obligations",
                "notionTypeId":1,
                "isActive":true,
                "levels":[
                  {
                    "id":1,
                    "title":"Niveau 1",
                    "levelOrder":1,
                    "questions":[
                      {
                        "id":7,
                        "title":"La force obligatoire du contrat ?",
                        "point":1.0,
                        "options":[
                          {"id":1,"option":"Article 1103","isValid":true},
                          {"id":2,"option":"Article 1240","isValid":false}
                        ]
                      }
                    ]
                  }
                ]
              }
            }
        """.trimIndent()
        val detail = decodeQuizDetailBody(json, detailBody).toPlayContent()
        assertNotNull(detail)
        assertEquals(1, detail.levels.size)
        assertEquals(0, detail.levels.first().questions.first().correctIndex)
        assertEquals(1L, detail.levels.first().questions.first().optionIds.first())

        val takeBody = """
            {
              "quiz":{
                "id":4,
                "title":"Contrats",
                "levels":[
                  {
                    "id":1,
                    "title":"Niveau 1",
                    "levelOrder":1,
                    "questions":[
                      {
                        "id":7,
                        "title":"La force obligatoire du contrat ?",
                        "options":[
                          {"id":1,"option":"Article 1103"},
                          {"id":2,"option":"Article 1240"}
                        ]
                      }
                    ]
                  }
                ]
              }
            }
        """.trimIndent()
        val take = decodeQuizDetailBody(json, takeBody).toPlayContent()
        assertNotNull(take)
        assertEquals(-1, take.levels.first().questions.first().correctIndex)

        val progressionBody = """
            {
              "progression":{
                "userId":9,
                "notionTypes":[
                  {
                    "notionType":{"id":1,"code":"DROIT","label":"Droit","isActive":true},
                    "totalQuizzes":1,
                    "completedQuizzes":0,
                    "quizzes":[
                      {
                        "quizId":4,
                        "quizTitle":"Contrats",
                        "notionTypeId":1,
                        "highestCompletedLevelOrder":0,
                        "totalLevels":1,
                        "score":0.0,
                        "progressPercent":0.0,
                        "isCompleted":false
                      }
                    ]
                  }
                ]
              }
            }
        """.trimIndent()
        val overview = decodeQuizProgression(json, progressionBody)
        assertEquals(9L, overview.userId)
        assertEquals(4L, overview.notionTypes.first().quizzes.first().quizId)
        assertEquals(false, overview.notionTypes.first().quizzes.first().completed)
    }

    @Test
    fun parsesProgressionBucketsTypesAndSubmitResult() {
        val overviewBody = """
            {
              "progression":{
                "userId":9,
                "completedQuizzes":1,
                "inProgressQuizzes":1,
                "notStartedQuizzes":1,
                "done":[{"quizId":1,"quizTitle":"A","completed":true,"score":80.0,"status":"DONE"}],
                "inProgress":[{"quizId":2,"quizTitle":"B","completed":false,"status":"IN_PROGRESS","progressPercent":40.0}],
                "todo":[{"quizId":3,"quizTitle":"C","completed":false,"status":"TODO"}]
              }
            }
        """.trimIndent()
        val overview = decodeQuizProgression(json, overviewBody)
        assertEquals(1, overview.done.size)
        assertEquals(1, overview.inProgress.size)
        assertEquals(1, overview.todo.size)
        val byId = overview.progressByQuizId()
        assertEquals(true, byId[1L]?.completed)
        assertEquals("IN_PROGRESS", byId[2L]?.status)

        val typesBody = """
            {"quizTypes":[{"id":1,"code":"QCM","label":"QCM (choix unique)","isActive":true}]}
        """.trimIndent()
        val types = decodeQuizTypes(json, typesBody)
        assertEquals(1, types.size)
        assertEquals("QCM", types.first().code)

        val submit = decodeQuizSubmitResult(
            json,
            """{"result":{"score":75.0,"passed":true,"correctCount":3,"totalCount":4,"completed":true}}""",
        )
        assertEquals(75.0, submit.score)
        assertEquals(true, submit.passed)
        assertEquals(3, submit.correctCount)
        assertEquals(4, submit.totalCount)

        val createJson = json.encodeToString(
            emy.partners.lawapp.data.remote.quiz.QuizCreateRequest.serializer(),
            emy.partners.lawapp.data.remote.quiz.QuizCreateRequest(
                title = "Contrats",
                notionTypeId = 1,
                quizTypeId = 2,
                levels = listOf(
                    emy.partners.lawapp.data.remote.quiz.QuizLevelRequestDto(
                        title = "Niveau 1",
                        levelOrder = 1,
                        questions = listOf(
                            emy.partners.lawapp.data.remote.quiz.QuizQuestionRequestDto(
                                title = "Q1",
                                kind = "QCM",
                                options = listOf(
                                    emy.partners.lawapp.data.remote.quiz.QuizOptionRequestDto(
                                        option = "Oui",
                                        goal = true,
                                    ),
                                    emy.partners.lawapp.data.remote.quiz.QuizOptionRequestDto(
                                        option = "Non",
                                        goal = false,
                                    ),
                                ),
                            )
                        ),
                    )
                ),
            ),
        )
        assertTrue(createJson.contains("\"notionTypeId\":1"))
        assertTrue(createJson.contains("\"quizTypeId\":2"))
        assertTrue(createJson.contains("\"kind\":\"QCM\""))
        assertTrue(createJson.contains("\"isGoal\":true"))
    }

    @Test
    fun parsesLivePassagePayloadWithNullOpenOptions() {
        val body = """
            {
              "evaluation": {
                "id": 14,
                "title": "E2E Evaluation",
                "description": "Test enseignant",
                "startDate": "2026-10-07",
                "endDate": "2026-12-06",
                "durationMinutes": 30,
                "allowDocumentUpload": false,
                "sessionStartedAt": "2026-12-11T10:00:00",
                "anticheat": {"id": 5, "shuffleQuestions": false},
                "questions": [
                  {
                    "id": 1,
                    "title": "La force obligatoire du contrat ?",
                    "point": 1.0,
                    "kind": "OPTION",
                    "options": [
                      {"id": 11, "option": "Article 1103"},
                      {"id": 12, "option": "Article 1240"}
                    ],
                    "promptTitle": null,
                    "promptFileContent": null
                  },
                  {
                    "id": 2,
                    "title": "Qualifiez la nullite",
                    "point": 2.0,
                    "kind": "OUVERTE",
                    "options": null,
                    "promptTitle": "Repondez en quelques lignes.",
                    "promptFileContent": null
                  }
                ]
              }
            }
        """.trimIndent()
        val dto = decodeEvaluationPassage(json, body)
        val sheet = dto.toTakeSheet()
        assertNotNull(sheet)
        assertEquals(14L, sheet.id)
        assertEquals(2, sheet.questions.size)
        assertEquals(EvaluationQuestionKind.Option, sheet.questions[0].kind)
        assertEquals(2, sheet.questions[0].options.size)
        assertEquals(11L, sheet.questions[0].options.first().id)
        assertEquals(EvaluationQuestionKind.Open, sheet.questions[1].kind)
        assertEquals("Repondez en quelques lignes.", sheet.questions[1].prompt)
        assertEquals(30L, sheet.compteurMinutes)
    }

    @Test
    fun mapsMineListEvaluationIdAsId() {
        val body = """
            {
              "evaluations": [
                {
                  "evaluationId": 21,
                  "title": "Devoir prive",
                  "status": "ACTIVE",
                  "publicationScope": "PRIVATE",
                  "audienceMode": "CODE"
                }
              ]
            }
        """.trimIndent()
        val items = json.extractArray(body, "evaluations", "session")
            .map { json.decodeFromJsonElement(EvaluationSessionDto.serializer(), it) }
        assertEquals(1, items.size)
        assertEquals(21L, items.first().id)
        assertEquals("Devoir prive", items.first().title)
    }

    @Test
    fun mapsPrivateEvaluationCodeAndCriteres() {
        val body = """
            {
              "id":21,
              "title":"Devoir prive",
              "description":"Acces par code",
              "startDate":"2026-10-01",
              "endDate":"2026-10-20",
              "publicationScope":"PRIVATE",
              "audienceMode":"CODE",
              "criteres":{"accessCode":"8F2K9Q","classroomId":4,"audienceMode":"CODE"}
            }
        """.trimIndent()
        val dto = json.decodeFromString(EvaluationSessionDto.serializer(), body)
        assertEquals("8F2K9Q", dto.resolvedAccessCode)
        assertEquals(4L, dto.resolvedClassroomId)
        assertTrue(dto.requiresAccessCode)
        val locked = dto.toSession(canAnswer = true, alreadySubmitted = false, unlocked = false)
        assertNotNull(locked)
        assertEquals("Code requis", locked.domain)
        assertTrue(!locked.canAnswer)
        val unlocked = dto.toSession(canAnswer = true, alreadySubmitted = false, unlocked = true)
        assertNotNull(unlocked)
        assertTrue(unlocked.canAnswer)
        assertEquals("8F2K9Q", unlocked.accessCode)
    }

    @Test
    fun mapsTeacherCreateRequestWithVisibility() {
        val dao = EvaluationDAO(
            title = "Interro privee",
            description = "Code",
            compteur = 20,
            startDate = "13/08/2026",
            endDate = "14/08/2026",
            option = listOf(
                QuestionOptionDAO(
                    question = Question(title = "Q1"),
                    questionOption = listOf(QuestionOption(title = "A", isCorrect = true))
                )
            ),
            publicationScope = "PRIVATE",
            audienceMode = "CODE",
            accessCode = "LAW50X",
        )
        val request = dao.toCreateRequest("2026-08-13", "2026-08-14")
        assertEquals("PRIVATE", request.publicationScope)
        assertEquals("CODE", request.audienceMode)
        assertEquals("LAW50X", request.accessCode)
        assertEquals("LAW50X", request.criteres?.accessCode)
    }

    @Test
    fun convertsDisplayDateToApiDate() {
        assertEquals("2026-08-13", toApiDate("13/08/2026"))
        assertEquals("2026-04-03", toApiDate("2026-04-03"))
    }

    @Test
    fun attemptProgressCountsAnswersAndPercent() {
        val progress = emy.partners.lawapp.data.remote.evaluation.EvaluationAttemptProgress(
            evaluationId = 4,
            currentIndex = 1,
            optionAnswers = listOf(
                emy.partners.lawapp.data.remote.evaluation.EvaluationOptionAnswerStore(4, 8),
            ),
            textAnswers = listOf(
                emy.partners.lawapp.data.remote.evaluation.EvaluationTextAnswerStore(5, "val et var"),
            ),
            questionCount = 3,
        )
        assertEquals(2, progress.answeredCount)
        assertEquals(1, progress.currentIndex)
        assertEquals(2f / 3f, progress.progressPercent, 0.001f)
    }
}
