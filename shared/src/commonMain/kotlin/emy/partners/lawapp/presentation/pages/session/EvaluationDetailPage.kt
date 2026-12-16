package emy.partners.lawapp.presentation.pages.session

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import emy.partners.lawapp.data.Constants
import emy.partners.lawapp.domain.models.EvaluationSession
import emy.partners.lawapp.domain.models.EvaluationStatus
import emy.partners.lawapp.presentation.ui.AppDimens
import emy.partners.lawapp.presentation.ui.LawAppPreview
import emy.partners.lawapp.data.remote.evaluation.EvaluationRepository
import emy.partners.lawapp.data.remote.toUserMessage
import emy.partners.lawapp.data.remote.evaluation.EvaluationSubmissionDetailDto
import emy.partners.lawapp.data.remote.evaluation.hasRecordedSubmission
import emy.partners.lawapp.presentation.ui.components.AppCard
import emy.partners.lawapp.presentation.ui.components.BrandHeader
import emy.partners.lawapp.presentation.ui.components.HiddenProgressBar
import emy.partners.lawapp.presentation.ui.components.SkeletonList
import kotlinx.coroutines.launch
import emy.partners.lawapp.presentation.ui.components.PrimaryButton
import emy.partners.lawapp.presentation.ui.components.ScoreBlock
import emy.partners.lawapp.presentation.ui.components.StatusBadge
import emy.partners.lawapp.presentation.ui.components.StatusBadgeTone
import emy.partners.lawapp.presentation.ui.components.TonalButton
import emy.partners.lawapp.presentation.ui.components.appHorizontalSafeDrawing
import emy.partners.lawapp.presentation.ui.components.appNavigationBars
import emy.partners.lawapp.data.local.AppLanguage
import emy.partners.lawapp.presentation.settings.LocalAppUiController
import emy.partners.lawapp.presentation.ui.formatDateRange
import emy.partners.lawapp.presentation.ui.formatLocalDateWithYear
import emy.partners.lawapp.presentation.ui.formatQuestionProgress
import emy.partners.lawapp.presentation.ui.formatSubmissionScore
import emy.partners.lawapp.presentation.ui.joinMeta
import lawapp.shared.generated.resources.Res
import lawapp.shared.generated.resources.action_back
import lawapp.shared.generated.resources.badge_not_graded
import lawapp.shared.generated.resources.action_correct
import lawapp.shared.generated.resources.action_revise_quiz
import lawapp.shared.generated.resources.action_see_submission
import lawapp.shared.generated.resources.eval_code_required
import lawapp.shared.generated.resources.eval_completed_message
import lawapp.shared.generated.resources.eval_consult
import lawapp.shared.generated.resources.eval_detail_duration
import lawapp.shared.generated.resources.eval_detail_period
import lawapp.shared.generated.resources.eval_detail_questions
import lawapp.shared.generated.resources.eval_detail_score
import lawapp.shared.generated.resources.eval_in_progress_message
import lawapp.shared.generated.resources.eval_locked_message
import lawapp.shared.generated.resources.eval_questions_progress
import lawapp.shared.generated.resources.eval_resume
import lawapp.shared.generated.resources.eval_start
import lawapp.shared.generated.resources.eval_status_available
import lawapp.shared.generated.resources.eval_status_done
import lawapp.shared.generated.resources.eval_status_in_progress
import lawapp.shared.generated.resources.eval_students_code
import lawapp.shared.generated.resources.eval_submission_correct
import lawapp.shared.generated.resources.eval_submission_empty
import lawapp.shared.generated.resources.eval_submission_incorrect
import lawapp.shared.generated.resources.eval_submission_score
import lawapp.shared.generated.resources.eval_submission_submitted_at
import lawapp.shared.generated.resources.eval_submission_title
import org.jetbrains.compose.resources.stringResource

@Composable
fun EvaluationDetailPage(
    evaluation: EvaluationSession,
    modifier: Modifier = Modifier,
    isTeacher: Boolean = false,
    onBack: () -> Unit = {},
    onContinue: () -> Unit = {},
    onReviseWithQuiz: () -> Unit = {},
    onCorrect: () -> Unit = {},
    scrollVertical: ScrollState = rememberScrollState()
) {
    EvaluationDetailBuild(
        evaluation = evaluation,
        modifier = modifier,
        isTeacher = isTeacher,
        onBack = onBack,
        onContinue = onContinue,
        onReviseWithQuiz = onReviseWithQuiz,
        onCorrect = onCorrect,
        scrollVertical = scrollVertical,
    )
}

@Composable
fun EvaluationDetailBuild(
    evaluation: EvaluationSession,
    modifier: Modifier = Modifier,
    isTeacher: Boolean = false,
    onBack: () -> Unit = {},
    onContinue: () -> Unit = {},
    onReviseWithQuiz: () -> Unit = {},
    onCorrect: () -> Unit = {},
    scrollVertical: ScrollState = rememberScrollState()
) {
    var completed by remember(evaluation.id) {
        mutableStateOf(evaluation.status == EvaluationStatus.Completed || evaluation.alreadySubmitted)
    }
    val lockedByCode = evaluation.requiresCode && !evaluation.unlocked && !isTeacher
    val inProgress = !completed && (evaluation.completedQuestions > 0 || evaluation.progress > 0f)
    val statusLabel = when {
        completed -> stringResource(Res.string.eval_status_done)
        inProgress -> stringResource(Res.string.eval_status_in_progress)
        else -> stringResource(Res.string.eval_status_available)
    }
    val period = formatDateRange(evaluation.startDate, evaluation.endDate)
    val questions = formatQuestionProgress(
        if (completed) evaluation.questionCount else evaluation.completedQuestions,
        evaluation.questionCount,
    )
    val duration = evaluation.compteurMinutes?.takeIf { it > 0 }?.let { "$it min" }
        ?: evaluation.duration.takeIf { it.isNotBlank() && !it.contains("null", ignoreCase = true) }
    val scope = rememberCoroutineScope()
    var submission by remember(evaluation.id) {
        mutableStateOf(EvaluationRepository.cachedMySubmission(evaluation.id))
    }
    var submissionLoading by remember(evaluation.id) {
        mutableStateOf(EvaluationRepository.cachedMySubmission(evaluation.id) == null)
    }
    var checkingRemoteSubmission by remember(evaluation.id) { mutableStateOf(true) }
    var submissionMessage by remember(evaluation.id) { mutableStateOf<String?>(null) }
    val emptySubmission = stringResource(Res.string.eval_submission_empty)

    fun applySubmission(loaded: EvaluationSubmissionDetailDto) {
        submission = loaded
        if (loaded.hasRecordedSubmission()) {
            completed = true
        }
        val hasContent = loaded.totalScore != null ||
            loaded.scoreQcm != null ||
            loaded.answers.isNotEmpty()
        submissionMessage = if (hasContent) null else emptySubmission
    }

    LaunchedEffect(evaluation.id, evaluation.alreadySubmitted, evaluation.status) {
        completed = evaluation.status == EvaluationStatus.Completed || evaluation.alreadySubmitted
        EvaluationRepository.cachedMySubmission(evaluation.id)?.let(::applySubmission)
        submissionLoading = submission == null
        EvaluationRepository.loadMySubmission(evaluation.id)
            .onSuccess { loaded -> applySubmission(loaded) }
            .onFailure { error ->
                if (submission == null && completed) {
                    submissionMessage = error.toUserMessage(emptySubmission)
                }
            }
        submissionLoading = false
        checkingRemoteSubmission = false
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
            .padding(bottom = AppDimens.BottomBarHeight + AppDimens.ListBottomExtra)
    ) {
        TextButton(onClick = onBack) {
            Text(stringResource(Res.string.action_back))
        }
        BrandHeader(
            title = evaluation.title,
            stats = joinMeta(
                statusLabel,
                evaluation.typeEvaluationName,
                evaluation.domain.takeIf { it.isNotBlank() && it != evaluation.title },
            ),
        )
        Spacer(Modifier.height(AppDimens.Space16))
        AppCard {
            Text(
                text = stringResource(Res.string.eval_detail_score),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(AppDimens.Space8))
            ScoreBlock(score = if (completed) evaluation.score else null)
            HiddenProgressBar(
                progress = evaluation.progress,
                modifier = Modifier.padding(top = AppDimens.Space16),
            )
            Spacer(Modifier.height(AppDimens.Space16))
            if (questions != null) {
                DetailInfo(
                    label = stringResource(Res.string.eval_detail_questions),
                    value = stringResource(
                        Res.string.eval_questions_progress,
                        evaluation.completedQuestions,
                        evaluation.questionCount,
                    ),
                )
            }
            if (period != null) {
                Spacer(Modifier.height(AppDimens.Space8))
                DetailInfo(
                    label = stringResource(Res.string.eval_detail_period),
                    value = period,
                )
            }
            if (!duration.isNullOrBlank() && period == null) {
                Spacer(Modifier.height(AppDimens.Space8))
                DetailInfo(
                    label = stringResource(Res.string.eval_detail_duration),
                    value = duration,
                )
            }
            Spacer(Modifier.height(AppDimens.Space16))
            Text(
                text = when {
                    lockedByCode -> stringResource(Res.string.eval_locked_message)
                    completed -> stringResource(Res.string.eval_completed_message)
                    else -> stringResource(Res.string.eval_in_progress_message)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (isTeacher && !evaluation.accessCode.isNullOrBlank()) {
                Spacer(Modifier.height(AppDimens.Space12))
                StatusBadge(
                    text = stringResource(Res.string.eval_students_code, evaluation.accessCode),
                    tone = StatusBadgeTone.Info,
                )
            }
            if (isTeacher) {
                Spacer(Modifier.height(AppDimens.Space12))
                TonalButton(
                    text = stringResource(Res.string.action_correct),
                    onClick = onCorrect,
                )
            }
            Spacer(Modifier.height(AppDimens.Space16))
            if (completed) {
                if (submission == null) {
                    if (submissionLoading) {
                        SkeletonList(count = 1)
                    } else {
                        PrimaryButton(
                            text = stringResource(Res.string.action_see_submission),
                            loading = false,
                            onClick = {
                                submissionLoading = true
                                submissionMessage = null
                                scope.launch {
                                    EvaluationRepository.loadMySubmission(evaluation.id)
                                        .onSuccess { loaded -> applySubmission(loaded) }
                                        .onFailure { error ->
                                            submissionMessage = error.toUserMessage(emptySubmission)
                                        }
                                    submissionLoading = false
                                }
                            },
                        )
                    }
                    Spacer(Modifier.height(AppDimens.Space8))
                }
                TonalButton(
                    text = stringResource(Res.string.action_revise_quiz),
                    onClick = onReviseWithQuiz,
                )
            } else {
                PrimaryButton(
                    text = when {
                        lockedByCode -> stringResource(Res.string.eval_code_required)
                        evaluation.completedQuestions > 0 -> stringResource(Res.string.eval_resume)
                        evaluation.canAnswer -> stringResource(Res.string.eval_start)
                        else -> stringResource(Res.string.eval_consult)
                    },
                    onClick = onContinue,
                    loading = checkingRemoteSubmission,
                    enabled = !checkingRemoteSubmission &&
                        !lockedByCode &&
                        (evaluation.canAnswer || evaluation.completedQuestions > 0),
                )
            }
        }
        submission?.let { loaded ->
            Spacer(Modifier.height(AppDimens.Space16))
            SubmissionCard(loaded)
        }
        if (!submissionMessage.isNullOrBlank() && submission == null) {
            Spacer(Modifier.height(AppDimens.Space12))
            Text(
                text = submissionMessage.orEmpty(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

@Composable
private fun SubmissionCard(submission: EvaluationSubmissionDetailDto) {
    val english = LocalAppUiController.current.settings.language == AppLanguage.English
    val scoreLabel = formatSubmissionScore(submission.scoreQcm, submission.totalScore)
    val submittedAt = formatLocalDateWithYear(submission.submittedAt, english)
    AppCard {
        Text(
            text = stringResource(Res.string.eval_submission_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(AppDimens.Space8))
        DetailInfo(
            label = stringResource(Res.string.eval_submission_score),
            value = scoreLabel ?: "—",
        )
        if (scoreLabel == null) {
            Spacer(Modifier.height(AppDimens.Space8))
            StatusBadge(
                text = stringResource(Res.string.badge_not_graded),
                tone = StatusBadgeTone.Warning,
            )
        }
        submittedAt?.let { date ->
            Spacer(Modifier.height(AppDimens.Space8))
            DetailInfo(
                label = stringResource(Res.string.eval_submission_submitted_at, date),
                value = date,
            )
        }
        submission.answers.forEach { answer ->
            val title = answer.questionTitle?.takeIf { it.isNotBlank() } ?: return@forEach
            val response = answer.selectedOptionText?.takeIf { it.isNotBlank() }
                ?: answer.textResponse?.takeIf { it.isNotBlank() }
                ?: "—"
            Spacer(Modifier.height(AppDimens.Space12))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = response,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            answer.optionCorrect?.let { correct ->
                Spacer(Modifier.height(AppDimens.Space4))
                StatusBadge(
                    text = if (correct) {
                        stringResource(Res.string.eval_submission_correct)
                    } else {
                        stringResource(Res.string.eval_submission_incorrect)
                    },
                    tone = if (correct) StatusBadgeTone.Success else StatusBadgeTone.Warning,
                )
            }
        }
    }
}

@Composable
private fun DetailInfo(label: String, value: String) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(AppDimens.Space4))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
@Preview(showBackground = true, name = "Détail évaluation clair")
fun EvaluationDetailPreview() {
    LawAppPreview {
        EvaluationDetailBuild(Constants.evaluations.first())
    }
}

@Composable
@Preview(showBackground = true, name = "Détail évaluation sombre")
fun EvaluationDetailPreviewDark() {
    LawAppPreview(dark = true) {
        EvaluationDetailBuild(Constants.evaluations[1])
    }
}
