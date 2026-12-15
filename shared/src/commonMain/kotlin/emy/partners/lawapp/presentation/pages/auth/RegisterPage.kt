package emy.partners.lawapp.presentation.pages.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import emy.partners.lawapp.data.local.AccountSecurityConsent
import emy.partners.lawapp.data.remote.auth.AuthRepository
import emy.partners.lawapp.data.remote.auth.SelectableAccountDto
import emy.partners.lawapp.data.remote.auth.UserRegisterRequest
import emy.partners.lawapp.presentation.components.basics.StepPager
import kotlinx.coroutines.launch

private data class RegisterPopup(
    val title: String,
    val message: String,
)

@Composable
fun RegisterPage(
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    onLoginClick: () -> Unit = {},
    onGoogleClick: () -> Unit = {},
    onOpenPrivacyPolicy: () -> Unit = {},
    onRegisterSuccess: (email: String) -> Unit = {},
) {
    RegisterBuild(
        modifier = modifier,
        onBack = onBack,
        onLoginClick = onLoginClick,
        onGoogleClick = onGoogleClick,
        onOpenPrivacyPolicy = onOpenPrivacyPolicy,
        onRegisterSuccess = onRegisterSuccess,
    )
}

@Composable
fun RegisterBuild(
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    onLoginClick: () -> Unit = {},
    onGoogleClick: () -> Unit = {},
    onOpenPrivacyPolicy: () -> Unit = {},
    onRegisterSuccess: (email: String) -> Unit = {},
) {
    var currentStep by remember { mutableIntStateOf(0) }
    var nom by remember { mutableStateOf("") }
    var prenom by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var pseudo by remember { mutableStateOf("") }
    var telephone by remember { mutableStateOf("") }
    var ville by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var gender by remember { mutableStateOf(RegisterForm.genders.first()) }
    var selectableAccounts by remember { mutableStateOf(emptyList<SelectableAccountDto>()) }
    var selectedAccountIds by remember { mutableStateOf(emptySet<Long>()) }
    var securityAccepted by remember { mutableStateOf(AccountSecurityConsent.isAccepted()) }
    var isLoading by remember { mutableStateOf(false) }
    var showGoogle by remember { mutableStateOf(false) }
    var popup by remember { mutableStateOf<RegisterPopup?>(null) }
    val scope = rememberCoroutineScope()
    val lastStep = RegisterForm.stepLabels.lastIndex
    val accountOptions = selectableAccounts.ifEmpty {
        RegisterForm.fallbackAccountLabels.mapIndexed { index, label ->
            SelectableAccountDto(id = -(index + 1L), name = label.lowercase())
        }
    }

    LaunchedEffect(Unit) {
        AuthRepository.getSelectableAccounts().onSuccess { accounts ->
            selectableAccounts = accounts.filter { it.isClaimableServiceAccount }
        }
    }

    if (showGoogle) {
        GoogleSignInFlow(
            modifier = modifier,
            onAuthenticated = onGoogleClick,
            onCancel = { showGoogle = false },
        )
        return
    }

    AuthLoadingDialog(visible = isLoading, message = "Creation du compte...")
    popup?.let { dialog ->
        AuthMessageDialog(
            title = dialog.title,
            message = dialog.message,
            onConfirm = { popup = null }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFE8EEF7))
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp)
            .padding(top = 36.dp, bottom = 24.dp)
    ) {
        AuthBrandHeader(
            title = "Inscription",
            subtitle = "Etape ${currentStep + 1} sur ${RegisterForm.stepLabels.size}",
            onBack = onBack,
        )
        Spacer(Modifier.height(14.dp))
        StepPager(
            steps = RegisterForm.stepLabels,
            currentStep = currentStep,
        )
        Spacer(Modifier.height(14.dp))
        AuthFormPanel {
            when (currentStep) {
                0 -> {
                    AuthPrivacyConsentRow(
                        checked = securityAccepted,
                        onCheckedChange = { securityAccepted = it },
                        onSeeMore = onOpenPrivacyPolicy,
                    )
                    Spacer(Modifier.height(14.dp))
                    GoogleSignInButton(
                        text = "S'inscrire avec Google",
                        onClick = {
                            if (!securityAccepted) {
                                popup = RegisterPopup(
                                    title = "Politique de confidentialité",
                                    message = "Acceptez la politique de confidentialité pour continuer avec Google."
                                )
                            } else {
                                showGoogle = true
                            }
                        }
                    )
                    Spacer(Modifier.height(14.dp))
                    AuthOrDivider()
                    Spacer(Modifier.height(14.dp))
                    AuthTextField(value = nom, onValueChange = { nom = it }, label = "Nom")
                    Spacer(Modifier.height(12.dp))
                    AuthTextField(value = prenom, onValueChange = { prenom = it }, label = "Prenom")
                    Spacer(Modifier.height(12.dp))
                    AuthTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = "Email",
                        keyboardType = KeyboardType.Email
                    )
                    Spacer(Modifier.height(12.dp))
                    AuthTextField(value = pseudo, onValueChange = { pseudo = it }, label = "Pseudo")
                    Spacer(Modifier.height(12.dp))
                    AuthTextField(
                        value = telephone,
                        onValueChange = { telephone = it },
                        label = "Telephone",
                        keyboardType = KeyboardType.Phone
                    )
                    Spacer(Modifier.height(12.dp))
                    AuthTextField(
                        value = ville,
                        onValueChange = { ville = it },
                        label = "Ville"
                    )
                }
                1 -> {
                    AuthTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = "Mot de passe",
                        isPassword = true
                    )
                    Spacer(Modifier.height(12.dp))
                    AuthTextField(
                        value = confirmPassword,
                        onValueChange = { confirmPassword = it },
                        label = "Confirmer le mot de passe",
                        isPassword = true
                    )
                    Spacer(Modifier.height(16.dp))
                    AuthChoiceChips(
                        label = "Genre",
                        options = RegisterForm.genders,
                        selected = gender,
                        onSelected = { gender = it }
                    )
                }
                else -> {
                    AuthChoiceChips(
                        label = "Type de compte",
                        options = accountOptions.map { it.displayLabel },
                        selected = accountOptions.filter { it.id in selectedAccountIds }.map { it.displayLabel }.toSet(),
                        onToggle = { label ->
                            val account = accountOptions.firstOrNull { it.displayLabel.equals(label, ignoreCase = true) }
                                ?: return@AuthChoiceChips
                            selectedAccountIds = RegisterForm.toggleSelection(selectedAccountIds, account.id)
                        },
                    )
                    Spacer(Modifier.height(16.dp))
                    AuthPrivacyConsentRow(
                        checked = securityAccepted,
                        onCheckedChange = { securityAccepted = it },
                        onSeeMore = onOpenPrivacyPolicy,
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (currentStep > 0) {
                    AuthSecondaryButton(
                        text = "Precedent",
                        onClick = { currentStep -= 1 },
                        modifier = Modifier.weight(1f),
                    )
                }
                AuthPrimaryButton(
                    text = if (currentStep == lastStep) "Creer mon compte" else "Suivant",
                    enabled = !isLoading,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        when (currentStep) {
                            0 -> {
                                if (!RegisterForm.canContinueIdentity(nom, prenom, email, ville)) {
                                    popup = RegisterPopup(
                                        title = "Champs requis",
                                        message = "Merci de remplir nom, prenom, email et ville."
                                    )
                                } else {
                                    currentStep = 1
                                }
                            }
                            1 -> {
                                when {
                                    password.isBlank() || confirmPassword.isBlank() -> {
                                        popup = RegisterPopup(
                                            title = "Champs requis",
                                            message = "Merci de renseigner et confirmer le mot de passe."
                                        )
                                    }
                                    !RegisterForm.passwordsMatch(password, confirmPassword) -> {
                                        popup = RegisterPopup(
                                            title = "Mot de passe",
                                            message = "Les mots de passe ne correspondent pas."
                                        )
                                    }
                                    else -> currentStep = 2
                                }
                            }
                            else -> {
                                when {
                                    selectedAccountIds.isEmpty() -> {
                                        popup = RegisterPopup(
                                            title = "Type de compte",
                                            message = "Choisissez au moins un type de compte."
                                        )
                                    }
                                    !securityAccepted -> {
                                        popup = RegisterPopup(
                                            title = "Politique de confidentialité",
                                            message = "Acceptez la politique de confidentialité pour créer le compte."
                                        )
                                    }
                                    else -> {
                                        isLoading = true
                                        scope.launch {
                                            val selectedAccounts = accountOptions.filter { it.id in selectedAccountIds }
                                            AuthRepository.rememberPendingAccountTypes(
                                                accountIds = selectedAccounts.map { it.id },
                                                accountNames = selectedAccounts.map { it.name },
                                            )
                                            val result = AuthRepository.register(
                                                UserRegisterRequest(
                                                    email = email.trim(),
                                                    password = password,
                                                    confirmPassword = confirmPassword,
                                                    firstName = prenom.trim(),
                                                    lastName = nom.trim(),
                                                    city = ville.trim(),
                                                    pseudo = pseudo.trim().ifBlank { null },
                                                    phone = telephone.trim().ifBlank { null },
                                                )
                                            )
                                            isLoading = false
                                            result.onSuccess {
                                                AccountSecurityConsent.accept()
                                                onRegisterSuccess(email.trim())
                                            }.onFailure { error ->
                                                popup = RegisterPopup(
                                                    title = "Echec d'inscription",
                                                    message = error.message ?: "Inscription impossible"
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                )
            }
            Spacer(Modifier.height(14.dp))
            AuthFooterLink(
                prefix = "Deja un compte ?",
                action = "Se connecter",
                onClick = onLoginClick
            )
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
@Preview(showBackground = true, widthDp = 390, heightDp = 844)
fun RegisterPreview() {
    MaterialTheme {
        RegisterBuild(onBack = {})
    }
}
