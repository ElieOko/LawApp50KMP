package emy.partners.lawapp.presentation.components.basics

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import emy.partners.lawapp.PlatformVideoPlayer
import emy.partners.lawapp.presentation.settings.LocalAppUiController
import kotlin.math.roundToInt

internal fun shouldPlayFeedVideo(
    pageActive: Boolean,
    userPaused: Boolean,
    appInForeground: Boolean,
    playInBackground: Boolean,
): Boolean = pageActive && !userPaused && (appInForeground || playInBackground)

@Composable
fun FeedVideoPlayer(
    url: String,
    isActive: Boolean,
    modifier: Modifier = Modifier,
    onTap: () -> Unit = {},
    overlay: @Composable BoxScope.() -> Unit = {},
) {
    var userPaused by remember(url) { mutableStateOf(false) }
    var progress by remember(url) { mutableFloatStateOf(0f) }
    var seeking by remember(url) { mutableStateOf(false) }
    var seekToRatio by remember(url) { mutableStateOf<Float?>(null) }
    val playInBackground = LocalAppUiController.current.settings.playVideoInBackground
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val appInForeground = lifecycleState.isAtLeast(Lifecycle.State.STARTED)
    val playing = shouldPlayFeedVideo(
        pageActive = isActive,
        userPaused = userPaused,
        appInForeground = appInForeground,
        playInBackground = playInBackground,
    )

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
        overlay()
        if (isActive) {
            ThinVideoSeekBar(
                progress = progress.coerceIn(0f, 1f),
                onSeek = { value ->
                    seeking = true
                    progress = value
                    seekToRatio = value
                },
                onSeekFinished = { seeking = false },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
            )
        }
    }
}

@Composable
private fun ThinVideoSeekBar(
    progress: Float,
    onSeek: (Float) -> Unit,
    onSeekFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(18.dp)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val ratio = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                    onSeek(ratio)
                    onSeekFinished()
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragEnd = onSeekFinished,
                    onDragCancel = onSeekFinished,
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        val ratio = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                        onSeek(ratio)
                    },
                )
            },
        contentAlignment = Alignment.BottomStart,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.28f)),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth(progress.coerceIn(0f, 1f))
                .height(2.dp)
                .clip(CircleShape)
                .background(Color.White),
        )
        val thumbPx = with(density) { 8.dp.toPx() }
        val travel = (constraints.maxWidth - thumbPx).coerceAtLeast(0f)
        Box(
            modifier = Modifier
                .offset { IntOffset((travel * progress).roundToInt(), 0) }
                .size(8.dp)
                .clip(CircleShape)
                .background(Color.White),
        )
    }
}
