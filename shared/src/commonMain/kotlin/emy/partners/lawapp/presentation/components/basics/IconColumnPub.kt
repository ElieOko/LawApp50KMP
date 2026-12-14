package emy.partners.lawapp.presentation.components.basics

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import emy.partners.lawapp.domain.models.ExtraContent

@Composable
@Preview(showBackground = false)
fun IconColumnPub(
    extra: ExtraContent = ExtraContent(),
    liked: Boolean = false,
    onLikeClick: (() -> Unit)? = null,
    eventComment: () -> Unit = {},
) {
    var likeCount by remember(extra.like) { mutableStateOf(extra.like) }
    var commentCount by remember(extra.comment) { mutableStateOf(extra.comment) }
    var favoriteCount by remember(extra.favorite) { mutableStateOf(extra.favorite) }
    val shareCount by remember(extra.share) { mutableStateOf(extra.share) }
    var isLike by remember(liked) { mutableStateOf(liked) }
    var isFavorite by remember { mutableStateOf(false) }

    LaunchedEffect(extra.like, extra.comment, liked) {
        likeCount = extra.like
        commentCount = extra.comment
        isLike = liked
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.padding(end = 6.dp, bottom = 8.dp),
    ) {
        FeedActionIcon(
            outlined = Icons.Outlined.FavoriteBorder,
            filled = Icons.Filled.Favorite,
            selected = isLike,
            selectedTint = Color(0xFFFF2D55),
            count = likeCount,
            onClick = {
                if (onLikeClick != null) {
                    onLikeClick()
                } else {
                    isLike = !isLike
                    likeCount = if (isLike) likeCount + 1 else (likeCount - 1).coerceAtLeast(0)
                }
            },
        )
        FeedActionIcon(
            outlined = Icons.Outlined.ChatBubbleOutline,
            filled = Icons.Outlined.ChatBubbleOutline,
            selected = false,
            count = commentCount,
            onClick = eventComment,
        )
        FeedActionIcon(
            outlined = Icons.Outlined.BookmarkBorder,
            filled = Icons.Filled.Bookmark,
            selected = isFavorite,
            selectedTint = Color(0xFFFFC107),
            count = favoriteCount,
            onClick = {
                isFavorite = !isFavorite
                favoriteCount = if (isFavorite) favoriteCount + 1 else (favoriteCount - 1).coerceAtLeast(0)
            },
        )
        FeedActionIcon(
            outlined = Icons.Outlined.Share,
            filled = Icons.Outlined.Share,
            selected = false,
            count = shareCount,
            onClick = {},
        )
    }
}

@Composable
private fun FeedActionIcon(
    outlined: ImageVector,
    filled: ImageVector,
    selected: Boolean,
    count: Int,
    onClick: () -> Unit,
    selectedTint: Color = Color.White,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable(onClick = onClick),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = if (selected) filled else outlined,
                contentDescription = null,
                tint = Color.Black.copy(alpha = 0.38f),
                modifier = Modifier
                    .size(30.dp)
                    .offset(x = 1.dp, y = 1.dp),
            )
            Icon(
                imageVector = if (selected) filled else outlined,
                contentDescription = null,
                tint = if (selected) selectedTint else Color.White,
                modifier = Modifier.size(30.dp),
            )
        }
        Text(
            text = formatEngagementCount(count),
            color = Color.White,
            fontSize = 11.sp,
            lineHeight = 13.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
        )
    }
}

internal fun formatEngagementCount(value: Int): String {
    if (value < 1000) return value.toString()
    if (value < 10_000) {
        val tenths = value / 100
        val whole = tenths / 10
        val frac = tenths % 10
        return if (frac == 0) "${whole}k" else "$whole.${frac}k"
    }
    if (value < 1_000_000) return "${value / 1000}k"
    return "${value / 1_000_000}M"
}
