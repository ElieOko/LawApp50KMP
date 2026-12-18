package emy.partners.lawapp.presentation.components.basics

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import lawapp.shared.generated.resources.Res
import lawapp.shared.generated.resources.action_see_less
import lawapp.shared.generated.resources.action_see_more
import org.jetbrains.compose.resources.stringResource

@Composable
@Preview(showBackground = false)
fun ContentPublication(
    username: String = "Roni",
    member: String = "@community",
    title: String = "",
    description: String = "",
    expanded: Boolean = false,
    onToggleExpand: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val handle = member.trim().let { value ->
        when {
            value.isBlank() -> ""
            value.startsWith("@") -> value
            else -> "@$value"
        }
    }
    val publicTag = handle.removePrefix("@").let { tag ->
        tag.startsWith("user") && tag.removePrefix("user").all { it.isDigit() }
    }
    val displayName = username.trim()
    var titleOverflow by remember(title) { mutableStateOf(false) }
    var descriptionOverflow by remember(description) { mutableStateOf(false) }
    val canExpand = titleOverflow || descriptionOverflow || expanded
    val seeMore = stringResource(Res.string.action_see_more)
    val seeLess = stringResource(Res.string.action_see_less)

    Column(
        modifier = modifier
            .padding(start = 4.dp, end = 8.dp, bottom = 4.dp)
            .clickable(enabled = canExpand, onClick = onToggleExpand),
    ) {
        if (displayName.isNotBlank()) {
            Text(
                text = displayName,
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                lineHeight = 16.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        } else if (handle.isNotBlank() && !publicTag) {
            Text(
                text = handle,
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                lineHeight = 16.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (title.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = title,
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                lineHeight = 17.sp,
                maxLines = if (expanded) Int.MAX_VALUE else 1,
                overflow = TextOverflow.Ellipsis,
                onTextLayout = { layout ->
                    if (!expanded) titleOverflow = layout.hasVisualOverflow
                },
            )
        }
        if (description.isNotBlank()) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = description,
                color = Color.White.copy(alpha = 0.9f),
                fontWeight = FontWeight.Normal,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                maxLines = if (expanded) Int.MAX_VALUE else 2,
                overflow = TextOverflow.Ellipsis,
                onTextLayout = { layout ->
                    if (!expanded) descriptionOverflow = layout.hasVisualOverflow
                },
            )
        }
        if (canExpand) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = if (expanded) seeLess else seeMore,
                color = Color.White.copy(alpha = 0.72f),
                fontWeight = FontWeight.Medium,
                fontSize = 11.sp,
                lineHeight = 14.sp,
            )
        }
    }
}
