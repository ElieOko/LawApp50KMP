package emy.partners.lawapp.data.session

import emy.partners.lawapp.data.remote.classroom.ClassroomRepository
import emy.partners.lawapp.data.remote.contenu.ContenuRepository
import emy.partners.lawapp.data.remote.document.DocumentRepository
import emy.partners.lawapp.data.remote.evaluation.EvaluationRepository
import emy.partners.lawapp.data.remote.notification.NotificationRepository
import emy.partners.lawapp.data.remote.payment.PaymentRepository
import emy.partners.lawapp.data.remote.quiz.QuizRepository
import emy.partners.lawapp.data.remote.student.StudentRepository
import emy.partners.lawapp.data.remote.teacher.TeacherRepository
import emy.partners.lawapp.resetFeedMediaCache

internal fun resetUserScopedMemories() {
    EvaluationRepository.clearSessionData()
    QuizRepository.clearSessionData()
    ContenuRepository.clearSessionData()
    ClassroomRepository.clearSessionData()
    DocumentRepository.clearSessionData()
    NotificationRepository.clearSessionData()
    StudentRepository.clearCache()
    PaymentRepository.clearCache()
    TeacherRepository.clearCache()
    runCatching { resetFeedMediaCache() }
}
