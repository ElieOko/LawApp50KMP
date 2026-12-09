package emy.partners.lawapp.presentation.pages.auth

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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import emy.partners.lawapp.data.remote.auth.AuthRepository
import kotlinx.coroutines.launch

private data class ResetPopup(
    val title: String,
    val message: String,
    val leaveOnConfirm: Boolean = false,
)

@Composable
fun ResetPasswordPage(
    modifier: Modifier = Modifier,
    identifier: String,
    code: String,
    onBack: () -> Unit = {},
    onResetSuccess: () -> Unit = {},
) {
    ResetPasswordBuild(
        modifier = modifier,
        identifier = identifier,
        code = code,
        onBack = onBack,
        onResetSuccess = onResetSuccess,
    )
}

@Composable
fun ResetPasswordBuild(
    modifier: Modifier = Modifier,
    identifier: String,
    code: String,
    onBack: () -> Unit = {},
    onResetSuccess: () -> Unit = {},
) {
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var popup by remember { mutableStateOf<ResetPopup?>(null) }
    val scope = rememberCoroutineScope()

    AuthLoadingDialog(visible = isLoading, message = "Enregistrement du mot de passe...")
    popup?.let { dialog ->
        AuthMessageDialog(
            title = dialog.title,
            message = dialog.message,
            onConfirm = {
                popup = null
                if (dialog.leaveOnConfirm) onResetSuccess()
            },
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFE8EEF7))
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp)
            .padding(top = 36.dp, bottom = 24.dp),
    ) {
        AuthBrandHeader(
            title = "Nouveau mot de passe",
            subtitle = "Le code est confirmé. Choisissez un mot de passe d’au moins 6 caractères.",
            onBack = onBack,
        )
        Spacer(Modifier.height(18.dp))
        AuthFormPanel {
            Text(
                text = "Ce mot de passe remplace l’ancien pour $identifier.",
                color = AuthColors.TextSecondary,
                fontSize = 13.sp,
                lineHeight = 18.sp,
            )
            Spacer(Modifier.height(14.dp))
            AuthTextField(
                value = password,
                onValueChange = { password = it },
                label = "Nouveau mot de passe",
                isPassword = true,
            )
            Spacer(Modifier.height(12.dp))
            AuthTextField(
                value = confirmPassword,
                onValueChange = { confirmPassword = it },
                label = "Confirmer le mot de passe",
                isPassword = true,
            )
            Spacer(Modifier.height(18.dp))
            AuthPrimaryButton(
                text = "Enregistrer le mot de passe",
                enabled = !isLoading,
                onClick = {
                    when {
                        password.length < 6 -> {
                            popup = ResetPopup(
                                title = "Mot de passe trop court",
                                message = "Le mot de passe doit contenir au moins 6 caractères.",
                            )
                        }
                        password != confirmPassword -> {
                            popup = ResetPopup(
                                title = "Confirmation différente",
                                message = "Les deux mots de passe ne correspondent pas.",
                            )
                        }
                        else -> {
                            isLoading = true
                            scope.launch {
                                val result = AuthRepository.resetPassword(
                                    identifier = identifier,
                                    code = code,
                                    newPassword = password,
                                    confirmPassword = confirmPassword,
                                )
                                isLoading = false
                                result.onSuccess {
                                    popup = ResetPopup(
                                        title = "Mot de passe mis à jour",
                                        message = "Vous pouvez maintenant vous connecter avec ce mot de passe.",
                                        leaveOnConfirm = true,
                                    )
                                }.onFailure { error ->
                                    popup = ResetPopup(
                                        title = "Échec",
                                        message = error.message ?: "Réinitialisation impossible",
                                    )
                                }
                            }
                        }
                    }
                },
            )
        }
    }
}

@Composable
@Preview(showBackground = true, widthDp = 390, heightDp = 844)
fun ResetPasswordPreview() {
    MaterialTheme {
        ResetPasswordBuild(
            identifier = "email@lawapp50.com",
            code = "123456",
            onBack = {},
        )
    }
}
