package emy.partners.lawapp.presentation.pages.session

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import emy.partners.lawapp.data.Constants
import emy.partners.lawapp.data.remote.evaluation.EvaluationRepository
import emy.partners.lawapp.domain.models.EvaluationHubFilter
import emy.partners.lawapp.domain.models.EvaluationSession
import emy.partners.lawapp.domain.models.EvaluationStatus
import emy.partners.lawapp.domain.models.buildEvaluationHub
import emy.partners.lawapp.presentation.pages.auth.AuthColors
import emy.partners.lawapp.presentation.pages.auth.AuthFormPanel
import emy.partners.lawapp.presentation.pages.auth.AuthPrimaryButton
import emy.partners.lawapp.presentation.settings.LocalAppUiController
import emy.partners.lawapp.presentation.themes.BlueDark
import emy.partners.lawapp.presentation.themes.BlueDarkEffect
import kotlinx.coroutines.launch

private val PageBgLight = Color(0xFFE8EEF7)
private val PageBgDark = Color(0xFF0B1220)

@Composable
fun EvaluationPage(
    modifier: Modifier = Modifier,
    onEvaluationClick: (EvaluationSession) -> Unit = {},
    onCreateClick: () -> Unit = {},
    onOpenClassrooms: () -> Unit = {},
    onOpenHistory: () -> Unit = {},
    canCreateEvaluations: Boolean = false,
    createBlockedMessage: String? = null,
    scrollVertical: ScrollState = rememberScrollState(),
) {
    val scope = rememberCoroutineScope()
    var evaluations by remember { mutableStateOf(EvaluationRepository.cachedSessions()) }
    var isInitialLoading by remember { mutableStateOf(evaluations.isEmpty()) }
    var isRefreshing by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var accessCode by remember { mutableStateOf("") }
    var codeMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        val cached = EvaluationRepository.cachedSessions()
        if (cached.isNotEmpty()) {
            evaluations = cached
            isInitialLoading = false
        }
        val loader = if (cached.isEmpty()) {
            EvaluationRepository.loadEvaluations()
        } else {
            EvaluationRepository.refreshEvaluations()
        }
        loader
            .onSuccess {
                evaluations = it
                errorMessage = null
            }
            .onFailure {
                if (evaluations.isEmpty()) {
                    errorMessage = it.message ?: "Impossible de charger les evaluations"
                }
            }
        isInitialLoading = false
    }

    EvaluationBuild(
        modifier = modifier,
        evaluations = evaluations,
        forMeIds = EvaluationRepository.forMeIds(),
        mineIds = EvaluationRepository.mineIds(),
        isLoading = isInitialLoading,
        isRefreshing = isRefreshing,
        errorMessage = errorMessage,
        onRetry = {
            isRefreshing = true
            scope.launch {
                EvaluationRepository.refreshEvaluations()
                    .onSuccess {
                        evaluations = it
                        errorMessage = null
                    }
                    .onFailure {
                        if (evaluations.isEmpty()) {
                            errorMessage = it.message ?: "Impossible de charger les evaluations"
                        }
                    }
                isRefreshing = false
            }
        },
        onEvaluationClick = onEvaluationClick,
        onCreateClick = onCreateClick,
        onOpenClassrooms = onOpenClassrooms,
        onOpenHistory = onOpenHistory,
        canCreateEvaluations = canCreateEvaluations,
        createBlockedMessage = createBlockedMessage,
        accessCode = accessCode,
        onAccessCodeChange = { accessCode = it },
        codeMessage = codeMessage,
        onUnlockByCode = {
            val typed = accessCode
            scope.launch {
                EvaluationRepository.unlockByAccessCode(typed)
                    .onSuccess {
                        evaluations = EvaluationRepository.cachedSessions()
                        codeMessage = "Evaluation debloquee : ${it.title}"
                        onEvaluationClick(it)
                    }
                    .onFailure {
                        codeMessage = it.message ?: "Code invalide"
                    }
            }
        },
        scrollVertical = scrollVertical,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EvaluationBuild(
    modifier: Modifier = Modifier,
    evaluations: List<EvaluationSession> = Constants.evaluations,
    forMeIds: Set<Long> = emptySet(),
    mineIds: Set<Long> = emptySet(),
    isLoading: Boolean = false,
    isRefreshing: Boolean = false,
    errorMessage: String? = null,
    onRetry: () -> Unit = {},
    onEvaluationClick: (EvaluationSession) -> Unit = {},
    onCreateClick: () -> Unit = {},
    onOpenClassrooms: () -> Unit = {},
    onOpenHistory: () -> Unit = {},
    canCreateEvaluations: Boolean = false,
    createBlockedMessage: String? = null,
    accessCode: String = "",
    onAccessCodeChange: (String) -> Unit = {},
    codeMessage: String? = null,
    onUnlockByCode: () -> Unit = {},
    scrollVertical: ScrollState = rememberScrollState(),
) {
    val ui = LocalAppUiController.current
    val pageBg = if (ui.settings.darkMode) PageBgDark else PageBgLight
    val pullState = rememberPullToRefreshState()
    var query by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf<EvaluationHubFilter?>(null) }
    var expanded by remember { mutableStateOf(false) }
    val hub = remember(evaluations, query, selectedFilter, expanded, forMeIds, mineIds) {
        buildEvaluationHub(
            sessions = evaluations,
            query = query,
            selected = selectedFilter,
            forMeIds = forMeIds,
            mineIds = mineIds,
            expanded = expanded,
        )
    }
    val completedCount = hub.completedCount
    val progressCount = hub.inProgressCount

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRetry,
        state = pullState,
        modifier = modifier.fillMaxSize().background(pageBg),
    ) {
        if (isLoading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = AuthColors.AccentBright)
            }
            return@PullToRefreshBox
        }
        if (errorMessage != null && evaluations.isEmpty()) {
            Column(
                Modifier.fillMaxSize().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(errorMessage, color = AuthColors.TextPrimary, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(12.dp))
                AuthPrimaryButton(text = "Reessayer", onClick = onRetry)
            }
            return@PullToRefreshBox
        }
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(scrollVertical)
            .padding(horizontal = 14.dp)
            .padding(top = 8.dp, bottom = 96.dp)
    ) {
        EvaluationHero(
            total = hub.total,
            completed = completedCount,
            inProgress = progressCount,
            canCreateEvaluations = canCreateEvaluations,
            createBlockedMessage = createBlockedMessage,
            onCreateClick = onCreateClick,
            onOpenClassrooms = onOpenClassrooms,
            onOpenHistory = onOpenHistory,
        )
        Spacer(Modifier.height(14.dp))
        AuthFormPanel {
            Text(
                "Rejoindre avec un code",
                color = AuthColors.TextPrimary,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 16.sp,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "Les evaluations privees restent isolees : elles ne s'affichent qu'apres le code de l'enseignant.",
                color = AuthColors.TextSecondary,
                fontSize = 12.sp,
            )
            Spacer(Modifier.height(10.dp))
            androidx.compose.material3.OutlinedTextField(
                value = accessCode,
                onValueChange = onAccessCodeChange,
                label = { Text("Code d'acces") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(10.dp))
            AuthPrimaryButton(
                text = "Debloquer",
                enabled = accessCode.isNotBlank(),
                onClick = onUnlockByCode,
            )
            if (!codeMessage.isNullOrBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(codeMessage, color = AuthColors.TextSecondary, fontSize = 12.sp)
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "Voir l'historique des soumissions",
                color = AuthColors.AccentBright,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                modifier = Modifier.clickable(onClick = onOpenHistory),
            )
        }
        Spacer(Modifier.height(14.dp))

        androidx.compose.material3.OutlinedTextField(
            value = query,
            onValueChange = {
                query = it
                expanded = false
            },
            label = { Text("Rechercher une evaluation") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            EvaluationFilterChip(
                label = "Pour vous",
                count = hub.forYouCount,
                selected = hub.selected == EvaluationHubFilter.ForYou,
                onClick = {
                    selectedFilter = EvaluationHubFilter.ForYou
                    expanded = false
                },
            )
            EvaluationFilterChip(
                label = "En cours",
                count = progressCount,
                selected = hub.selected == EvaluationHubFilter.InProgress,
                onClick = {
                    selectedFilter = EvaluationHubFilter.InProgress
                    expanded = false
                },
            )
            EvaluationFilterChip(
                label = "Terminees",
                count = completedCount,
                selected = hub.selected == EvaluationHubFilter.Completed,
                onClick = {
                    selectedFilter = EvaluationHubFilter.Completed
                    expanded = false
                },
            )
            if (hub.availableFilters.contains(EvaluationHubFilter.Created)) {
                EvaluationFilterChip(
                    label = "Creees",
                    count = hub.createdCount,
                    selected = hub.selected == EvaluationHubFilter.Created,
                    onClick = {
                        selectedFilter = EvaluationHubFilter.Created
                        expanded = false
                    },
                )
            }
        }

        Spacer(Modifier.height(16.dp))
        AuthFormPanel {
            Text(
                text = when (hub.selected) {
                    EvaluationHubFilter.ForYou -> "Pour vous"
                    EvaluationHubFilter.InProgress -> "Sessions en cours"
                    EvaluationHubFilter.Completed -> "Deja terminees"
                    EvaluationHubFilter.Created -> "Vos creations"
                },
                color = AuthColors.TextPrimary,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 18.sp,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = when {
                    hub.visibleItems.isEmpty() -> "Aucune evaluation dans cette thematique. Changez de filtre ou utilisez un code."
                    hub.hiddenCount > 0 -> "${hub.visibleItems.size} affichee(s) · ${hub.hiddenCount} de plus dans cette thematique"
                    else -> "${hub.visibleItems.size} evaluation(s) dans cette thematique"
                },
                color = AuthColors.TextSecondary,
                fontSize = 13.sp,
            )
            Spacer(Modifier.height(14.dp))
            hub.visibleItems.forEachIndexed { index, evaluation ->
                EvaluationCard(
                    evaluation = evaluation,
                    onClick = { onEvaluationClick(evaluation) },
                )
                if (index != hub.visibleItems.lastIndex) {
                    Spacer(Modifier.height(10.dp))
                }
            }
            if (hub.hiddenCount > 0) {
                Spacer(Modifier.height(12.dp))
                AuthPrimaryButton(
                    text = "Voir ${hub.hiddenCount} de plus",
                    onClick = { expanded = true },
                )
            }
        }
    }
    }
}

@Composable
private fun EvaluationHero(
    total: Int,
    completed: Int,
    inProgress: Int,
    canCreateEvaluations: Boolean,
    createBlockedMessage: String?,
    onCreateClick: () -> Unit,
    onOpenClassrooms: () -> Unit,
    onOpenHistory: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(
                Brush.linearGradient(
                    listOf(
                        BlueDark.copy(alpha = 0.96f),
                        Color(0xFF2563EB).copy(alpha = 0.9f),
                        BlueDarkEffect.copy(alpha = 0.94f),
                    )
                )
            )
            .padding(18.dp)
    ) {
        Text(
            text = "Centre d'evaluation",
            color = Color.White,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 26.sp,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Une thematique a la fois : pour vous, en cours ou terminees, sans tout afficher d'un coup.",
            color = Color.White.copy(alpha = 0.75f),
            fontSize = 14.sp,
            lineHeight = 19.sp,
        )
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            EvaluationMetric("Total", total.toString(), Modifier.weight(1f))
            EvaluationMetric("En cours", inProgress.toString(), Modifier.weight(1f))
            EvaluationMetric("Faites", completed.toString(), Modifier.weight(1f))
        }
        Spacer(Modifier.height(14.dp))
        if (canCreateEvaluations) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color.White)
                    .clickable(onClick = onCreateClick)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("Creer une evaluation", color = BlueDark, fontWeight = FontWeight.ExtraBold)
                    Text(
                        "Public, privee par code ou reservee a une salle",
                        color = AuthColors.TextSecondary,
                        fontSize = 12.sp,
                    )
                }
                Text("+", color = BlueDark, fontWeight = FontWeight.ExtraBold, fontSize = 26.sp)
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TeacherToolChip("Salles / presence", onOpenClassrooms, Modifier.weight(1f))
                TeacherToolChip("Historique", onOpenHistory, Modifier.weight(1f))
            }
        } else if (!createBlockedMessage.isNullOrBlank()) {
            Text(
                text = createBlockedMessage,
                color = Color.White.copy(alpha = 0.82f),
                fontSize = 13.sp,
                lineHeight = 18.sp,
                modifier = Modifier.clickable(onClick = onCreateClick),
            )
        }
    }
}

@Composable
private fun EvaluationMetric(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.14f))
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(value, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
        Text(label, color = Color.White.copy(alpha = 0.72f), fontSize = 11.sp)
    }
}

@Composable
private fun TeacherToolChip(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Text(
        text = label,
        color = Color.White,
        fontWeight = FontWeight.Bold,
        fontSize = 12.sp,
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.16f))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
    )
}

@Composable
private fun EvaluationFilterChip(
    label: String,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) AuthColors.AccentBright else Color.White)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            color = if (selected) Color.White else AuthColors.TextPrimary,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = count.toString(),
            color = if (selected) AuthColors.AccentBright else Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            modifier = Modifier
                .clip(RoundedCornerShape(30.dp))
                .background(if (selected) Color.White else AuthColors.AccentBright)
                .padding(horizontal = 7.dp, vertical = 2.dp),
        )
    }
}

@Composable
private fun EvaluationCard(
    evaluation: EvaluationSession,
    onClick: () -> Unit,
) {
    val completed = evaluation.status == EvaluationStatus.Completed
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFFF8FAFC))
            .clickable(onClick = onClick)
            .padding(14.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = evaluation.domain,
                    color = AuthColors.AccentBright,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                )
                Text(
                    text = evaluation.title,
                    color = AuthColors.TextPrimary,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 17.sp,
                    lineHeight = 21.sp,
                )
            }
            StatusPill(completed = completed)
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = evaluation.description,
            color = AuthColors.TextSecondary,
            fontSize = 13.sp,
            lineHeight = 18.sp,
        )
        Spacer(Modifier.height(12.dp))
        LinearProgressIndicator(
            progress = { evaluation.progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(50.dp)),
            color = if (completed) Color(0xFF10B981) else AuthColors.AccentBright,
            trackColor = Color.Black.copy(alpha = 0.08f),
        )
        Spacer(Modifier.height(12.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            EvaluationSmallInfo(
                label = "Questions",
                value = "${evaluation.completedQuestions}/${evaluation.questionCount}",
            )
            EvaluationSmallInfo(label = "Chrono", value = evaluation.duration)
            EvaluationSmallInfo(
                label = if (completed) "Score" else "Maj",
                value = if (completed) "${evaluation.score}%" else evaluation.updatedAt,
            )
        }
    }
}

@Composable
private fun StatusPill(completed: Boolean) {
    val color = if (completed) Color(0xFF10B981) else Color(0xFFF59E0B)
    Text(
        text = if (completed) "Fait" else "En cours",
        color = color,
        fontWeight = FontWeight.Bold,
        fontSize = 12.sp,
        modifier = Modifier
            .clip(RoundedCornerShape(30.dp))
            .background(color.copy(alpha = 0.12f))
            .padding(horizontal = 10.dp, vertical = 6.dp),
    )
}

@Composable
private fun EvaluationSmallInfo(label: String, value: String) {
    Column {
        Text(label, color = AuthColors.TextSecondary, fontSize = 11.sp)
        Text(value, color = AuthColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
    }
}

@Composable
@Preview(showBackground = true)
fun EvaluationPreview() {
    EvaluationBuild()
}
