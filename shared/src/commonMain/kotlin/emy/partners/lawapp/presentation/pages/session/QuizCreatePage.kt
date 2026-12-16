package emy.partners.lawapp.presentation.pages.session

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import emy.partners.lawapp.data.remote.quiz.QuizLevelRequestDto
import emy.partners.lawapp.data.remote.quiz.QuizNotionTypeDto
import emy.partners.lawapp.data.remote.quiz.QuizTypeDto
import emy.partners.lawapp.data.remote.quiz.QuizOptionRequestDto
import emy.partners.lawapp.data.remote.quiz.QuizQuestionRequestDto
import emy.partners.lawapp.data.remote.quiz.QuizRepository
import emy.partners.lawapp.data.remote.toUserMessage
import emy.partners.lawapp.presentation.pages.auth.AuthColors
import emy.partners.lawapp.presentation.pages.auth.AuthFormPanel
import emy.partners.lawapp.presentation.pages.auth.AuthLoadingDialog
import emy.partners.lawapp.presentation.pages.auth.AuthMessageDialog
import emy.partners.lawapp.presentation.pages.auth.AuthPrimaryButton
import emy.partners.lawapp.presentation.pages.auth.AuthTextField
import kotlinx.coroutines.launch
import lawapp.shared.generated.resources.Res
import lawapp.shared.generated.resources.action_back
import lawapp.shared.generated.resources.quiz_choose_notion
import lawapp.shared.generated.resources.quiz_choose_type
import lawapp.shared.generated.resources.quiz_create_reserved
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuizCreatePage(
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    onCreated: () -> Unit = {},
    scrollVertical: ScrollState = rememberScrollState(),
) {
    val scope = rememberCoroutineScope()
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var notionTypes by remember { mutableStateOf<List<QuizNotionTypeDto>>(emptyList()) }
    var quizTypes by remember { mutableStateOf<List<QuizTypeDto>>(emptyList()) }
    var selectedTypeId by remember { mutableStateOf<Long?>(null) }
    var selectedQuizTypeId by remember { mutableStateOf<Long?>(null) }
    var questionTitle by remember { mutableStateOf("") }
    val options = remember { mutableStateListOf("", "", "", "") }
    var correctIndex by remember { mutableIntStateOf(0) }
    val questions = remember { mutableStateListOf<QuizQuestionRequestDto>() }
    var isSaving by remember { mutableStateOf(false) }
    var dialogTitle by remember { mutableStateOf<String?>(null) }
    var dialogMessage by remember { mutableStateOf<String?>(null) }
    var created by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        QuizRepository.loadNotionTypes().onSuccess { types ->
            notionTypes = types.filter { it.active != false }
        }
        QuizRepository.loadQuizTypes().onSuccess { types ->
            quizTypes = types.filter { it.active != false }
            if (selectedQuizTypeId == null) {
                selectedQuizTypeId = types.firstOrNull { it.code.equals("QCM", true) }?.id
                    ?: types.firstOrNull()?.id
            }
        }
    }

    Column(
        modifier
            .fillMaxSize()
            .background(Color(0xFFE8EEF7))
            .verticalScroll(scrollVertical)
            .padding(14.dp)
    ) {
        IconButton(onClick = onBack) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                contentDescription = stringResource(Res.string.action_back),
                tint = AuthColors.AccentBright,
            )
        }
        Spacer(Modifier.height(8.dp))
        AuthFormPanel {
            Text("Creer un quiz", color = AuthColors.TextPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp)
            Spacer(Modifier.height(6.dp))
            Text(
                stringResource(Res.string.quiz_create_reserved),
                color = AuthColors.TextSecondary,
                fontSize = 13.sp,
            )
            Spacer(Modifier.height(14.dp))
            AuthTextField(value = title, onValueChange = { title = it }, label = "Titre *")
            Spacer(Modifier.height(10.dp))
            AuthTextField(value = description, onValueChange = { description = it }, label = "Description")
            Spacer(Modifier.height(10.dp))
            Text(
                stringResource(Res.string.quiz_choose_notion),
                color = AuthColors.TextPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
            )
            Spacer(Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                notionTypes.forEach { type ->
                    val selected = selectedTypeId == type.id
                    Text(
                        type.label ?: type.code.orEmpty(),
                        color = if (selected) Color.White else AuthColors.AccentBright,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(if (selected) AuthColors.AccentBright else Color(0xFFEFF6FF))
                            .clickable { selectedTypeId = type.id }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }
            if (quizTypes.isNotEmpty()) {
                Spacer(Modifier.height(14.dp))
                Text(
                    stringResource(Res.string.quiz_choose_type),
                    color = AuthColors.TextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                )
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    quizTypes.forEach { type ->
                        val selected = selectedQuizTypeId == type.id
                        Text(
                            type.label ?: type.code.orEmpty(),
                            color = if (selected) Color.White else AuthColors.AccentBright,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(if (selected) AuthColors.AccentBright else Color(0xFFEFF6FF))
                                .clickable { selectedQuizTypeId = type.id }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Text("Question", color = AuthColors.TextPrimary, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.height(8.dp))
            AuthTextField(value = questionTitle, onValueChange = { questionTitle = it }, label = "Intitule")
            options.forEachIndexed { index, value ->
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = value,
                    onValueChange = { options[index] = it },
                    label = { Text(if (index == correctIndex) "Option ${index + 1} (bonne reponse)" else "Option ${index + 1}") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { correctIndex = index },
                    singleLine = true,
                )
            }
            Spacer(Modifier.height(10.dp))
            AuthPrimaryButton(
                text = "Ajouter la question (${questions.size} deja)",
                onClick = {
                    val labels = options.map { it.trim() }.filter { it.isNotBlank() }
                    if (questionTitle.isBlank() || labels.size < 2) {
                        dialogTitle = "Question incomplete"
                        dialogMessage = "Saisissez un intitule et au moins deux options."
                        return@AuthPrimaryButton
                    }
                    questions.add(
                        QuizQuestionRequestDto(
                            title = questionTitle.trim(),
                            point = 1.0,
                            kind = quizTypes.firstOrNull { it.id == selectedQuizTypeId }?.code ?: "QCM",
                            options = options.mapIndexed { index, option ->
                                QuizOptionRequestDto(option = option.trim(), goal = index == correctIndex)
                            }.filter { it.option.isNotBlank() },
                        )
                    )
                    questionTitle = ""
                    repeat(options.size) { options[it] = "" }
                    correctIndex = 0
                },
            )
            Spacer(Modifier.height(16.dp))
            AuthPrimaryButton(
                text = if (isSaving) "Publication..." else "Publier le quiz",
                enabled = !isSaving && title.isNotBlank() && questions.isNotEmpty() && selectedTypeId != null,
                onClick = {
                    if (selectedTypeId == null) {
                        dialogTitle = "Notion manquante"
                        dialogMessage = "Choisissez une notion avant de publier le quiz."
                        return@AuthPrimaryButton
                    }
                    isSaving = true
                    val notionLabel = notionTypes.firstOrNull { it.id == selectedTypeId }?.label
                    scope.launch {
                        QuizRepository.createQuiz(
                            title = title,
                            description = description,
                            notionTypeId = selectedTypeId,
                            notionLabel = notionLabel,
                            quizTypeId = selectedQuizTypeId,
                            levels = listOf(
                                QuizLevelRequestDto(
                                    title = "Niveau 1",
                                    levelOrder = 1,
                                    questions = questions.toList(),
                                )
                            ),
                        ).onSuccess {
                            created = true
                            dialogTitle = "Quiz publie"
                            dialogMessage = "Le quiz est disponible pour les etudiants."
                        }.onFailure {
                            dialogTitle = "Publication impossible"
                            dialogMessage = it.toUserMessage("La creation du quiz a echoue.")
                        }
                        isSaving = false
                    }
                },
            )
        }
        AuthLoadingDialog(visible = isSaving, message = "Publication du quiz...")
        if (dialogTitle != null && dialogMessage != null) {
            AuthMessageDialog(
                title = dialogTitle.orEmpty(),
                message = dialogMessage.orEmpty(),
                onConfirm = {
                    dialogTitle = null
                    dialogMessage = null
                    if (created) onCreated()
                },
            )
        }
        Spacer(Modifier.height(80.dp))
    }
}
