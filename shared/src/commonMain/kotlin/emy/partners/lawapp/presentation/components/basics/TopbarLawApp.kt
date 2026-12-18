package emy.partners.lawapp.presentation.components.basics

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import emy.partners.lawapp.presentation.ui.AppDimens
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import emy.partners.lawapp.data.remote.notification.NotificationRepository
import emy.partners.lawapp.presentation.settings.LocalAppUiController
import lawapp.shared.generated.resources.Res
import lawapp.shared.generated.resources.action
import lawapp.shared.generated.resources.app_
import lawapp.shared.generated.resources.notifications_content_description
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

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
    onNotificationsClick: () -> Unit = {},
    unreadNotifications: Int = 0,
    /** Hors Home : icones lisibles sur fond glace. Home : transparent sur video. */
    frosted: Boolean = false,
    /** Une seule rangée d’actions, barre plus basse. Home garde la colonne. */
    compact: Boolean = false,
) {
    val isScrolled = scrollState.value > 0
    val darkMode = LocalAppUiController.current.settings.darkMode
    val chrome = resolveTopBarChrome(frosted = frosted, isScrolled = isScrolled, darkMode = darkMode)

    LaunchedEffect(Unit) {
        NotificationRepository.cached()
    }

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
                modifier = Modifier.size(if (compact) 40.dp else 68.dp),
                tint = iconColor
            )
        },
        expandedHeight = if (compact) AppDimens.TopBarCompactHeight else AppDimens.TopBarHomeHeight,
        colors = TopAppBarDefaults.topAppBarColors(containerColor = backgroundColor),
        actions = {
            if (compact) {
                Row(
                    modifier = Modifier.padding(end = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TopBarActionButton(
                        onClick = onActionClick,
                        containerColor = actionContainer,
                        contentColor = iconColor,
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.action),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    TopBarNotificationButton(
                        onClick = onNotificationsClick,
                        unreadNotifications = unreadNotifications,
                        containerColor = actionContainer,
                        contentColor = iconColor,
                    )
                }
            } else {
                Column(
                    modifier = Modifier.padding(end = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    TopBarActionButton(
                        onClick = onActionClick,
                        containerColor = actionContainer,
                        contentColor = iconColor,
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.action),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    TopBarNotificationButton(
                        onClick = onNotificationsClick,
                        unreadNotifications = unreadNotifications,
                        containerColor = actionContainer,
                        contentColor = iconColor,
                    )
                }
            }
        },
    )
}

@Composable
private fun TopBarActionButton(
    onClick: () -> Unit,
    containerColor: Color,
    contentColor: Color,
    content: @Composable () -> Unit,
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(34.dp),
        colors = IconButtonDefaults.iconButtonColors(
            containerColor = containerColor,
            contentColor = contentColor,
        ),
        content = content,
    )
}

@Composable
private fun TopBarNotificationButton(
    onClick: () -> Unit,
    unreadNotifications: Int,
    containerColor: Color,
    contentColor: Color,
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(34.dp),
        colors = IconButtonDefaults.iconButtonColors(
            containerColor = containerColor,
            contentColor = contentColor,
        ),
    ) {
        BadgedBox(
            badge = {
                if (unreadNotifications > 0) {
                    Badge { Text(unreadNotifications.coerceAtMost(99).toString()) }
                }
            },
        ) {
            Icon(
                imageVector = Icons.Outlined.Notifications,
                contentDescription = stringResource(Res.string.notifications_content_description),
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
