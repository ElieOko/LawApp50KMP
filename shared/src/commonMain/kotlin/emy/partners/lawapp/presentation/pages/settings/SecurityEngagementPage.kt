package emy.partners.lawapp.presentation.pages.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import emy.partners.lawapp.data.local.AccountSecurityConsent
import emy.partners.lawapp.data.local.AccountSecurityEngagementCopy
import emy.partners.lawapp.presentation.pages.auth.AuthBrandHeader
import emy.partners.lawapp.presentation.pages.auth.AuthColors
import emy.partners.lawapp.presentation.pages.auth.AuthFormPanel
import emy.partners.lawapp.presentation.pages.auth.AuthSecurityConsentCard
import emy.partners.lawapp.presentation.settings.LocalAppUiController
import emy.partners.lawapp.presentation.settings.t

@Composable
fun SecurityEngagementPage(
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
) {
    val ui = LocalAppUiController.current
    val strings = ui.settings
    val pageBg = if (strings.darkMode) Color(0xFF0B1220) else Color(0xFFE8EEF7)
    val accepted = AccountSecurityConsent.isAccepted()
    var checked by remember { mutableStateOf(accepted) }
    var expanded by remember { mutableStateOf(true) }
    val copy = AccountSecurityEngagementCopy

    Column(
        modifier
            .fillMaxSize()
            .background(pageBg)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp)
            .padding(top = 36.dp, bottom = 24.dp)
    ) {
        AuthBrandHeader(
            title = strings.t(copy.TitleFr, copy.TitleEn),
            subtitle = strings.t(copy.SummaryFr, copy.SummaryEn),
            onBack = onBack,
        )
        Spacer(Modifier.height(18.dp))
        AuthFormPanel {
            Text(
                text = strings.t("Engagement de production", "Production commitment"),
                color = AuthColors.TextPrimary,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 18.sp,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = strings.t(
                    "Cet engagement isole les informations de securite du compte et explique leur hebergement cloud, SaaS ou VPS.",
                    "This commitment isolates account security information and explains cloud, SaaS or VPS hosting."
                ),
                color = AuthColors.TextSecondary,
                fontSize = 13.sp,
                lineHeight = 18.sp,
            )
            Spacer(Modifier.height(14.dp))
            AuthSecurityConsentCard(
                checked = checked,
                onCheckedChange = { enabled ->
                    checked = enabled
                    if (enabled) AccountSecurityConsent.accept()
                },
                expanded = expanded,
                onToggleDetails = { expanded = !expanded },
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = if (accepted) {
                    strings.t(
                        "Vous avez deja accepte cet engagement sur cet appareil.",
                        "You already accepted this commitment on this device."
                    )
                } else {
                    strings.t(
                        "Cochez la case pour indexer votre preference de securite.",
                        "Check the box to index your security preference."
                    )
                },
                color = AuthColors.TextSecondary,
                fontSize = 12.sp,
            )
        }
    }
}
