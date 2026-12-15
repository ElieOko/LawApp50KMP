package emy.partners.lawapp.presentation.pages.session

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import emy.partners.lawapp.data.local.AppLanguage
import emy.partners.lawapp.data.remote.evaluation.EvaluationRepository
import emy.partners.lawapp.data.remote.toUserMessage
import emy.partners.lawapp.data.remote.evaluation.EvaluationSubmissionSummaryDto
import emy.partners.lawapp.domain.models.EvaluationSession
import emy.partners.lawapp.presentation.settings.LocalAppUiController
import emy.partners.lawapp.presentation.ui.AppDimens
import emy.partners.lawapp.presentation.ui.UnspecifiedValue
import emy.partners.lawapp.presentation.ui.components.AppCard
import emy.partners.lawapp.presentation.ui.components.BrandHeader
import emy.partners.lawapp.presentation.ui.components.EmptyState
import emy.partners.lawapp.presentation.ui.components.StatusBadge
import emy.partners.lawapp.presentation.ui.components.StatusBadgeTone
import emy.partners.lawapp.presentation.ui.components.appHorizontalSafeDrawing
import emy.partners.lawapp.presentation.ui.components.appNavigationBars
import emy.partners.lawapp.presentation.ui.formatLocalDateWithYear
import emy.partners.lawapp.presentation.ui.formatSubmissionScore
import lawapp.shared.generated.resources.Res
import lawapp.shared.generated.resources.action_back
import lawapp.shared.generated.resources.badge_not_graded
import lawapp.shared.generated.resources.eval_copies_empty
import lawapp.shared.generated.resources.eval_copies_title
import lawapp.shared.generated.resources.eval_correction_empty
import lawapp.shared.generated.resources.eval_correction_hint
import lawapp.shared.generated.resources.eval_correction_key
import lawapp.shared.generated.resources.eval_correction_title
import lawapp.shared.generated.resources.eval_history_submitted_at
import lawapp.shared.generated.resources.eval_students_code
import org.jetbrains.compose.resources.stringResource

@Composable
fun EvaluationCorrectionPage(
    evaluation: EvaluationSession,
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    scrollVertical: ScrollState = rememberScrollState(),
) {
    val english = LocalAppUiController.current.settings.language == AppLanguage.English
    val answerKey = remember(evaluation.id) { EvaluationRepository.correctionAnswerKey(evaluation.id) }
    val questions = remember(evaluation.id) { EvaluationRepository.correctionQuestions(evaluation.id) }
    var copies by remember(evaluation.id) { mutableStateOf<List<EvaluationSubmissionSummaryDto>>(emptyList()) }
    var copiesMessage by remember(evaluation.id) { mutableStateOf<String?>(null) }
    LaunchedEffect(evaluation.id) {
        EvaluationRepository.loadSubmissions(evaluation.id)
            .onSuccess {
                copies = it
                copiesMessage = null
            }
            .onFailure { error ->
                copiesMessage = error.toUserMessage()
            }
    }

    Column(
        modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .appHorizontalSafeDrawing()
            .verticalScroll(scrollVertical)
            .padding(horizontal = AppDimens.ScreenHorizontal)
            .padding(top = AppDimens.Space8)
            .appNavigationBars()
            .padding(bottom = AppDimens.BottomBarHeight + AppDimens.ListBottomExtra),
    ) {
        TextButton(onClick = onBack) {
            Text(stringResource(Res.string.action_back))
        }
        BrandHeader(
            title = stringResource(Res.string.eval_correction_title),
            stats = evaluation.title,
        )
        Spacer(Modifier.height(AppDimens.Space8))
        Text(
            text = stringResource(Res.string.eval_correction_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (!evaluation.accessCode.isNullOrBlank()) {
            Spacer(Modifier.height(AppDimens.Space8))
            StatusBadge(
                text = stringResource(Res.string.eval_students_code, evaluation.accessCode),
                tone = StatusBadgeTone.Info,
            )
        }
        Spacer(Modifier.height(AppDimens.Space16))
        Text(
            text = stringResource(Res.string.eval_copies_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(AppDimens.Space8))
        when {
            copies.isEmpty() -> EmptyState(
                title = stringResource(Res.string.eval_copies_title),
                message = copiesMessage ?: stringResource(Res.string.eval_copies_empty),
                actionLabel = null,
            )
            else -> Column(verticalArrangement = Arrangement.spacedBy(AppDimens.Space8)) {
                copies.forEach { copy ->
                    SubmissionCopyCard(copy = copy, english = english)
                }
            }
        }
        Spacer(Modifier.height(AppDimens.Space16))
        Text(
            text = stringResource(Res.string.eval_correction_key),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(AppDimens.Space8))
        if (answerKey.isEmpty() && questions.isEmpty()) {
            EmptyState(
                title = stringResource(Res.string.eval_correction_key),
                message = stringResource(Res.string.eval_correction_empty),
                actionLabel = null,
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(AppDimens.Space8)) {
                answerKey.forEachIndexed { index, (question, correct) ->
                    AppCard {
                        Text(
                            text = "${index + 1}. ${question.title}",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(Modifier.height(AppDimens.Space8))
                        question.options.forEach { option ->
                            val isCorrect = correct != null && option.label == correct
                            Text(
                                text = (if (isCorrect) "✓ " else "• ") + option.label,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isCorrect) {
                                    MaterialTheme.colorScheme.tertiary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                        }
                    }
                }
                if (answerKey.isEmpty()) {
                    questions.forEachIndexed { index, question ->
                        AppCard {
                            Text(
                                text = "${index + 1}. ${question.title}",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SubmissionCopyCard(
    copy: EvaluationSubmissionSummaryDto,
    english: Boolean,
) {
    val name = listOfNotNull(
        copy.studentFirstName?.takeIf { it.isNotBlank() },
        copy.studentLastName?.takeIf { it.isNotBlank() },
    ).joinToString(" ").ifBlank { copy.studentEmail ?: "Étudiant" }
    val scoreLabel = formatSubmissionScore(copy.scoreQcm, copy.totalScore)
    val submittedAt = formatLocalDateWithYear(copy.submittedAt, english)
    AppCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                copy.matricule?.takeIf { it.isNotBlank() }?.let { matricule ->
                    Spacer(Modifier.height(AppDimens.Space4))
                    Text(
                        text = matricule,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                submittedAt?.let { date ->
                    Spacer(Modifier.height(AppDimens.Space4))
                    Text(
                        text = stringResource(Res.string.eval_history_submitted_at, date),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = scoreLabel ?: UnspecifiedValue,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (scoreLabel == null) {
                    Spacer(Modifier.height(AppDimens.Space4))
                    StatusBadge(
                        text = stringResource(Res.string.badge_not_graded),
                        tone = StatusBadgeTone.Warning,
                    )
                }
            }
        }
    }
}
