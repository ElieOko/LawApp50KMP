package emy.partners.lawapp.presentation.pages.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import emy.partners.lawapp.data.local.AccountSecurityConsent
import emy.partners.lawapp.data.remote.ApiConfig
import emy.partners.lawapp.data.remote.auth.AuthRepository
import emy.partners.lawapp.data.remote.auth.GoogleAuthCapture
import emy.partners.lawapp.data.remote.auth.GoogleAuthSession
import emy.partners.lawapp.data.remote.toUserMessage
import emy.partners.lawapp.data.remote.userFacingMessage
import emy.partners.lawapp.presentation.ui.AppDimens
import emy.partners.lawapp.presentation.ui.components.appNavigationBars
import emy.partners.lawapp.presentation.ui.components.appStatusBars
import kotlinx.coroutines.launch

@Composable
fun GoogleSignInFlow(
    onAuthenticated: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    var error by remember { mutableStateOf<String?>(null) }
    var submitting by remember { mutableStateOf(false) }
    val palette = rememberAuthPalette()
    Column(
        modifier
            .fillMaxSize()
            .background(palette.page)
            .appStatusBars()
            .appNavigationBars()
            .padding(top = AppDimens.Space32),
    ) {
        Spacer(Modifier.height(AppDimens.Space16))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = AppDimens.Space8, vertical = AppDimens.Space12),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = onCancel) {
                Text("Fermer", color = palette.accent, fontWeight = FontWeight.Bold)
            }
            Text(
                text = "Connexion Google",
                color = palette.textPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
            )
        }
        error?.let { message ->
            Text(
                text = message,
                color = palette.error,
                fontSize = 13.sp,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )
        }
        Text(
            text = "La connexion s’ouvre dans le navigateur, puis revient dans l’application.",
            color = palette.textSecondary,
            fontSize = 13.sp,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
        GoogleAuthSession(
            url = ApiConfig.GOOGLE_AUTH_URL,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            onCapture = { capture ->
                when (capture) {
                    is GoogleAuthCapture.Tokens -> {
                        if (submitting) return@GoogleAuthSession
                        submitting = true
                        error = null
                        scope.launch {
                            AuthRepository.loginWithTokens(capture.accessToken, capture.refreshToken)
                                .onSuccess {
                                    AccountSecurityConsent.accept()
                                    onAuthenticated()
                                }
                                .onFailure { failure ->
                                    submitting = false
                                    error = failure.toUserMessage("Connexion Google impossible.")
                                }
                        }
                    }
                    is GoogleAuthCapture.Failed -> {
                        if (!submitting) error = userFacingMessage(capture.message, "Connexion Google impossible.")
                    }
                    GoogleAuthCapture.Missing -> {
                        if (!submitting) {
                            error = "Google n’a pas renvoyé de session. Réessayez."
                        }
                    }
                    GoogleAuthCapture.Cancelled,
                    GoogleAuthCapture.Pending -> Unit
                }
            },
        )
    }
}
