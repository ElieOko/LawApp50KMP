package emy.partners.lawapp.presentation.components.basics

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import emy.partners.lawapp.presentation.settings.LocalAppUiController
import lawapp.shared.generated.resources.Res
import lawapp.shared.generated.resources.action
import lawapp.shared.generated.resources.app_
import org.jetbrains.compose.resources.painterResource

internal data class TopBarChrome(
    val background: Color,
    val icon: Color,
    val actionContainer: Color,
)

internal fun resolveTopBarChrome(
    frosted: Boolean,
    isScrolled: Boolean,
    darkMode: Boolean,
): TopBarChrome {
    if (frosted) {
        return if (darkMode) {
            TopBarChrome(
                background = Color.Transparent,
                icon = Color(0xFFF1F5F9),
                actionContainer = Color(0xFF1E293B).copy(alpha = 0.94f),
            )
        } else {
            TopBarChrome(
                background = Color.Transparent,
                icon = Color.Black,
                actionContainer = Color.White.copy(alpha = 0.55f),
            )
        }
    }
    return if (isScrolled) {
        TopBarChrome(
            background = if (darkMode) Color(0xFF0B1220).copy(alpha = 0.86f) else Color.White.copy(0.62f),
            icon = if (darkMode) Color(0xFFF1F5F9) else Color.Black,
            actionContainer = if (darkMode) {
                Color(0xFF1E293B).copy(alpha = 0.94f)
            } else {
                Color.White.copy(alpha = 0.72f)
            },
        )
    } else {
        TopBarChrome(
            background = Color.Transparent,
            icon = Color.White,
            actionContainer = Color.White.copy(alpha = 0.22f),
        )
    }
}

@Suppress("FrequentlyChangingValue")
@Composable
@Preview(showBackground = false)
fun TopBarCustom(
    scrollState: ScrollState = rememberScrollState(),
    onActionClick: () -> Unit = {},
    /** Hors Home : icones lisibles sur fond glace. Home : transparent sur video. */
    frosted: Boolean = false,
) {
    val isScrolled = scrollState.value > 0
    val darkMode = LocalAppUiController.current.settings.darkMode
    val chrome = resolveTopBarChrome(frosted = frosted, isScrolled = isScrolled, darkMode = darkMode)

    val backgroundColor by animateColorAsState(
        targetValue = chrome.background,
        label = "topBarColor"
    )

    val iconColor by animateColorAsState(
        targetValue = chrome.icon,
        label = "iconColor"
    )

    val actionContainer by animateColorAsState(
        targetValue = chrome.actionContainer,
        label = "actionContainer"
    )

    TopAppBar(
        title = {
            Icon(
                painter = painterResource(Res.drawable.app_),
                contentDescription = null,
                modifier = Modifier.size(68.dp),
                tint = iconColor
            )
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = backgroundColor),
        actions = {
            IconButton(
                onClick = onActionClick,
                modifier = Modifier
                    .padding(end = 8.dp)
                    .size(38.dp),
                colors = IconButtonDefaults.iconButtonColors(
                    containerColor = actionContainer,
                    contentColor = iconColor
                )
            ) {
                Icon(
                    painter = painterResource(Res.drawable.action),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
            }
        },
    )
}
