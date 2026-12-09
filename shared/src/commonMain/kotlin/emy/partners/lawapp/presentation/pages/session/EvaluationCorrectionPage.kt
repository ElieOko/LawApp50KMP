package emy.partners.lawapp.presentation.pages.session

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import emy.partners.lawapp.data.remote.evaluation.EvaluationRepository
import emy.partners.lawapp.data.remote.evaluation.EvaluationSubmissionSummaryDto
import emy.partners.lawapp.domain.models.EvaluationSession
import emy.partners.lawapp.presentation.pages.auth.AuthColors
import emy.partners.lawapp.presentation.pages.auth.AuthFormPanel
import lawapp.shared.generated.resources.Res
import lawapp.shared.generated.resources.eval_copies_empty
import lawapp.shared.generated.resources.eval_copies_title
import org.jetbrains.compose.resources.stringResource

@Composable
fun EvaluationCorrectionPage(
    evaluation: EvaluationSession,
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    scrollVertical: ScrollState = rememberScrollState(),
) {
    val answerKey = remember(evaluation.id) { EvaluationRepository.correctionAnswerKey(evaluation.id) }
    val questions = remember(evaluation.id) { EvaluationRepository.correctionQuestions(evaluation.id) }
    var copies by remember(evaluation.id) { mutableStateOf<List<EvaluationSubmissionSummaryDto>>(emptyList()) }
    var copiesMessage by remember(evaluation.id) { mutableStateOf<String?>(null) }
    LaunchedEffect(evaluation.id) {
        EvaluationRepository.loadSubmissions(evaluation.id)
            .onSuccess {
                copies = it
                copiesMessage = if (it.isEmpty()) null else null
            }
            .onFailure { error ->
                copiesMessage = error.message
            }
    }

    Column(
        modifier
            .fillMaxSize()
            .background(Color(0xFFE8EEF7))
            .verticalScroll(scrollVertical)
            .padding(14.dp)
    ) {
        Text(
            "< Retour",
            color = AuthColors.AccentBright,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .clip(RoundedCornerShape(30.dp))
                .background(Color.White)
                .clickable(onClick = onBack)
                .padding(horizontal = 14.dp, vertical = 9.dp),
        )
        Spacer(Modifier.height(14.dp))
        AuthFormPanel {
            Text("Correction", color = AuthColors.TextPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp)
            Spacer(Modifier.height(6.dp))
            Text(evaluation.title, color = AuthColors.TextPrimary, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Text(
                "Corrige à partir du barème serveur. Les copies étudiants arrivent depuis l’API des soumissions.",
                color = AuthColors.TextSecondary,
                fontSize = 13.sp,
            )
            if (!evaluation.accessCode.isNullOrBlank()) {
                Spacer(Modifier.height(10.dp))
                Text(
                    "Code d'acces : ${evaluation.accessCode}",
                    color = AuthColors.AccentBright,
                    fontWeight = FontWeight.ExtraBold,
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        AuthFormPanel {
            Text(
                stringResource(Res.string.eval_copies_title),
                color = AuthColors.TextPrimary,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 18.sp,
            )
            Spacer(Modifier.height(10.dp))
            when {
                copies.isEmpty() -> Text(
                    copiesMessage ?: stringResource(Res.string.eval_copies_empty),
                    color = AuthColors.TextSecondary,
                )
                else -> copies.forEach { copy ->
                    val name = listOfNotNull(
                        copy.studentFirstName?.takeIf { it.isNotBlank() },
                        copy.studentLastName?.takeIf { it.isNotBlank() },
                    ).joinToString(" ").ifBlank { copy.studentEmail ?: "Étudiant" }
                    val score = copy.totalScore ?: copy.scoreQcm
                    Text(
                        text = if (score == null) "$name · —" else "$name · ${score.toInt()} %",
                        color = AuthColors.TextPrimary,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(6.dp))
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        AuthFormPanel {
            Text("Barème QCM", color = AuthColors.TextPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
            Spacer(Modifier.height(10.dp))
            if (answerKey.isEmpty() && questions.isEmpty()) {
                Text(
                    "Aucune question avec bonne reponse n'est disponible sur ce detail. Ouvrez le passage ou republiez l'evaluation.",
                    color = AuthColors.TextSecondary,
                )
            } else {
                answerKey.forEachIndexed { index, (question, correct) ->
                    Column(
                        Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFFF8FAFC))
                            .padding(12.dp)
                    ) {
                        Text(
                            "${index + 1}. ${question.title}",
                            fontWeight = FontWeight.ExtraBold,
                            color = AuthColors.TextPrimary,
                        )
                        question.options.forEach { option ->
                            val isCorrect = correct != null && option.label == correct
                            Text(
                                (if (isCorrect) "✓ " else "• ") + option.label,
                                color = if (isCorrect) Color(0xFF059669) else AuthColors.TextSecondary,
                                fontSize = 13.sp,
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
                if (answerKey.isEmpty()) {
                    questions.forEachIndexed { index, question ->
                        Text(
                            "${index + 1}. ${question.title}",
                            fontWeight = FontWeight.SemiBold,
                            color = AuthColors.TextPrimary,
                        )
                        Spacer(Modifier.height(6.dp))
                    }
                }
            }
        }
        Spacer(Modifier.height(80.dp))
    }
}
