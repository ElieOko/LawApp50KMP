package emy.partners.lawapp.presentation.components.basics

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
    var seeking by remember(url) { mutableStateOf(false) }
    var seekToRatio by remember(url) { mutableStateOf<Float?>(null) }
    val playing = isActive && !userPaused

    Box(modifier = modifier.background(Color.Black)) {
        PlatformVideoPlayer(
            url = url,
            modifier = Modifier.fillMaxSize(),
            isPlaying = playing,
            isLooping = true,
            showControls = false,
            fillCrop = true,
            onProgress = { value ->
                if (!seeking) progress = value
            },
            seekToRatio = seekToRatio,
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 36.dp)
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
        if (isActive) {
            Slider(
                value = progress.coerceIn(0f, 1f),
                onValueChange = { value ->
                    seeking = true
                    progress = value
                    seekToRatio = value
                },
                onValueChangeFinished = { seeking = false },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(28.dp)
                    .padding(horizontal = 8.dp),
                colors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = Color.White,
                    inactiveTrackColor = Color.White.copy(alpha = 0.28f),
                ),
            )
        }
    }
}
