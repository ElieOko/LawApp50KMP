package emy.partners.lawapp.presentation.pages.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import emy.partners.lawapp.presentation.pages.auth.PrivacyPolicyPage

@Composable
fun SecurityEngagementPage(
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
) {
    PrivacyPolicyPage(modifier = modifier, onBack = onBack)
}
