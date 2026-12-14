package emy.partners.lawapp.presentation.components.basics

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import emy.partners.lawapp.PlatformVideoPlayer

@Composable
fun FeedVideoPlayer(
    url: String,
    isActive: Boolean,
    modifier: Modifier = Modifier,
    onTap: () -> Unit = {},
) {
    var userPaused by remember(url) { mutableStateOf(false) }
    var progress by remember(url) { mutableFloatStateOf(0f) }
    val playing = isActive && !userPaused

    Box(modifier = modifier.background(Color.Black)) {
        PlatformVideoPlayer(
            url = url,
            modifier = Modifier.fillMaxSize(),
            isPlaying = playing,
            isLooping = true,
            showControls = false,
            fillCrop = true,
            onProgress = { progress = it },
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable {
                    if (isActive) userPaused = !userPaused
                    onTap()
                },
        )
        if (isActive && userPaused) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.42f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(42.dp),
                )
            }
        }
        LinearProgressIndicator(
            progress = { progress.coerceIn(0f, 1f) },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(2.dp),
            color = Color.White.copy(alpha = 0.92f),
            trackColor = Color.White.copy(alpha = 0.22f),
            strokeCap = StrokeCap.Butt,
        )
    }
}
