package emy.partners.lawapp.presentation.pages.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import emy.partners.lawapp.data.remote.auth.AuthRepository
import emy.partners.lawapp.data.remote.auth.canSubmit
import emy.partners.lawapp.data.remote.toUserMessage
import emy.partners.lawapp.presentation.ui.AppDimens
import emy.partners.lawapp.presentation.ui.LawAppPreview
import emy.partners.lawapp.presentation.ui.components.AppCard
import emy.partners.lawapp.presentation.ui.components.PrimaryButton
import emy.partners.lawapp.presentation.ui.components.appHorizontalSafeDrawing
import kotlinx.coroutines.launch
import lawapp.shared.generated.resources.Res
import lawapp.shared.generated.resources.action_back
import lawapp.shared.generated.resources.partner_request_already_message
import lawapp.shared.generated.resources.partner_request_failed
import lawapp.shared.generated.resources.partner_request_hint
import lawapp.shared.generated.resources.partner_request_intro
import lawapp.shared.generated.resources.partner_request_message_label
import lawapp.shared.generated.resources.partner_request_pending_detail
import lawapp.shared.generated.resources.partner_request_pending_title
import lawapp.shared.generated.resources.partner_request_rejected_detail
import lawapp.shared.generated.resources.partner_request_rejected_title
import lawapp.shared.generated.resources.partner_request_sent_message
import lawapp.shared.generated.resources.partner_request_sent_title
import lawapp.shared.generated.resources.partner_request_submit
import lawapp.shared.generated.resources.partner_request_title
import lawapp.shared.generated.resources.profile_partner_account
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

private data class PartnerRequestPopup(
    val title: String,
    val message: String,
    val closeOnConfirm: Boolean = false,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PartnerRequestPage(
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
) {
    val scope = rememberCoroutineScope()
    val session = AuthRepository.currentSession
    val isPartner = session?.profile?.isPartner == true
    var request by remember { mutableStateOf(AuthRepository.cachedPartnerRequest()) }
    var message by remember { mutableStateOf("") }
    var submitting by remember { mutableStateOf(false) }
    var sent by remember { mutableStateOf(AuthRepository.cachedPartnerRequest()?.isPending == true) }
    var popup by remember { mutableStateOf<PartnerRequestPopup?>(null) }

    LaunchedEffect(session?.accessToken) {
        AuthRepository.loadPartnerRequest(forceRefresh = true)
            .onSuccess { current ->
                request = current
                if (current?.isPending == true) {
                    message = current.message.orEmpty()
                    sent = true
                }
            }
    }

    val messageReady = message.trim().isNotBlank()
    val canSubmitForm = request.canSubmit(isPartner) && !sent && !submitting
    val canSend = canSubmitForm && messageReady
    popup?.let { dialog ->
        AuthMessageDialog(
            title = dialog.title,
            message = dialog.message,
            onConfirm = {
                popup = null
                if (dialog.closeOnConfirm) onBack()
            },
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(Res.string.partner_request_title),
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(Res.string.action_back),
                            tint = Color.White,
                        )
                    }
                },
                windowInsets = WindowInsets.statusBars,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF0F172A),
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White,
                    actionIconContentColor = Color.White,
                ),
            )
        },
    ) { innerPadding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .appHorizontalSafeDrawing()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = AppDimens.ScreenHorizontal)
                .padding(top = AppDimens.Space8, bottom = AppDimens.Space24),
            verticalArrangement = Arrangement.spacedBy(AppDimens.Space12),
        ) {
            when {
                isPartner -> {
                    StatusCard(
                        title = stringResource(Res.string.profile_partner_account),
                        body = stringResource(Res.string.partner_request_already_message),
                        accent = MaterialTheme.colorScheme.primary,
                    )
                }
                request?.isPending == true -> {
                    StatusCard(
                        title = stringResource(Res.string.partner_request_pending_title),
                        body = stringResource(Res.string.partner_request_pending_detail),
                        accent = MaterialTheme.colorScheme.tertiary,
                    )
                    request?.message?.takeIf { it.isNotBlank() }?.let { existing ->
                        AppCard {
                            Text(
                                text = stringResource(Res.string.partner_request_message_label),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(Modifier.height(AppDimens.Space8))
                            Text(
                                text = existing,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                else -> {
                    if (request?.isRejected == true) {
                        StatusCard(
                            title = stringResource(Res.string.partner_request_rejected_title),
                            body = request?.rejectionReason
                                ?.takeIf { it.isNotBlank() }
                                ?: stringResource(Res.string.partner_request_rejected_detail),
                            accent = MaterialTheme.colorScheme.error,
                        )
                    }
                    Text(
                        text = stringResource(Res.string.partner_request_intro),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    AppCard {
                        OutlinedTextField(
                            value = message,
                            onValueChange = { incoming ->
                                if (incoming.length <= 800) message = incoming
                            },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text(stringResource(Res.string.partner_request_message_label)) },
                            placeholder = { Text(stringResource(Res.string.partner_request_hint)) },
                            minLines = 4,
                            maxLines = 8,
                            shape = RoundedCornerShape(AppDimens.Radius12),
                        )
                    }
                    PrimaryButton(
                        text = stringResource(Res.string.partner_request_submit),
                        onClick = {
                            if (!canSend) return@PrimaryButton
                            submitting = true
                            scope.launch {
                                AuthRepository.submitPartnerRequest(message.trim())
                                    .onSuccess { submitted ->
                                        request = submitted
                                        sent = true
                                        popup = PartnerRequestPopup(
                                            title = getString(Res.string.partner_request_sent_title),
                                            message = getString(Res.string.partner_request_sent_message),
                                            closeOnConfirm = true,
                                        )
                                    }
                                    .onFailure { error ->
                                        popup = PartnerRequestPopup(
                                            title = getString(Res.string.partner_request_title),
                                            message = error.toUserMessage(
                                                getString(Res.string.partner_request_failed),
                                            ),
                                        )
                                    }
                                submitting = false
                            }
                        },
                        enabled = canSend,
                        visuallyEnabled = canSend,
                        loading = submitting,
                    )
                }
            }
        }
    }
}

@Composable
private fun StatusCard(
    title: String,
    body: String,
    accent: Color,
) {
    AppCard {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = accent,
        )
        Spacer(Modifier.height(AppDimens.Space8))
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
@Preview(showBackground = true)
fun PartnerRequestPreview() {
    LawAppPreview { PartnerRequestPage() }
}
