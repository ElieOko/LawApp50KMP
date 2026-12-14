package emy.partners.lawapp

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.UIKitViewController
import androidx.compose.ui.window.ComposeUIViewController
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.delay
import platform.AVFoundation.AVLayerVideoGravityResizeAspect
import platform.AVFoundation.AVLayerVideoGravityResizeAspectFill
import platform.AVFoundation.AVPlayer
import platform.AVFoundation.AVPlayerItem
import platform.AVFoundation.AVPlayerItemDidPlayToEndTimeNotification
import platform.AVFoundation.currentItem
import platform.AVFoundation.currentTime
import platform.AVFoundation.duration
import platform.AVFoundation.pause
import platform.AVFoundation.play
import platform.AVFoundation.seekToTime
import platform.AVKit.AVPlayerViewController
import platform.CoreMedia.CMTimeGetSeconds
import platform.CoreMedia.CMTimeMakeWithSeconds
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSURL
import platform.Foundation.NSOperationQueue
import platform.darwin.NSObjectProtocol

fun MainViewController() = ComposeUIViewController { App() }

@OptIn(ExperimentalForeignApi::class)
@Composable
actual fun PlatformVideoPlayer(
    url: String,
    modifier: Modifier,
    isPlaying: Boolean,
    isLooping: Boolean,
    showControls: Boolean,
    fillCrop: Boolean,
    onProgress: ((Float) -> Unit)?,
    seekToRatio: Float?,
) {
    val progressCallback = rememberUpdatedState(onProgress)
    val gravity = if (fillCrop) AVLayerVideoGravityResizeAspectFill else AVLayerVideoGravityResizeAspect
    val playerItem = remember(url) {
        val nsUrl = NSURL.URLWithString(url) ?: NSURL.fileURLWithPath(url)
        AVPlayerItem(uRL = nsUrl)
    }
    val player = remember(playerItem) {
        AVPlayer(playerItem = playerItem)
    }
    val controller = remember(player) {
        AVPlayerViewController().apply {
            this.player = player
            showsPlaybackControls = showControls
            videoGravity = gravity
        }
    }

    DisposableEffect(playerItem, isLooping) {
        var observer: NSObjectProtocol? = null
        if (isLooping) {
            observer = NSNotificationCenter.defaultCenter.addObserverForName(
                name = AVPlayerItemDidPlayToEndTimeNotification,
                `object` = playerItem,
                queue = NSOperationQueue.mainQueue,
            ) { _ ->
                player.seekToTime(CMTimeMakeWithSeconds(0.0, 600))
                if (isPlaying) player.play()
            }
        }
        onDispose {
            observer?.let { NSNotificationCenter.defaultCenter.removeObserver(it) }
            player.pause()
            controller.player = null
        }
    }

    LaunchedEffect(player, seekToRatio) {
        val ratio = seekToRatio ?: return@LaunchedEffect
        val duration = CMTimeGetSeconds(player.currentItem?.duration ?: player.currentTime())
        if (duration.isFinite() && duration > 0.0) {
            player.seekToTime(CMTimeMakeWithSeconds(duration * ratio, 600))
        }
    }

    LaunchedEffect(player, isPlaying) {
        while (true) {
            val duration = CMTimeGetSeconds(player.currentItem?.duration ?: player.currentTime())
            val position = CMTimeGetSeconds(player.currentTime())
            if (duration.isFinite() && duration > 0.0 && position.isFinite()) {
                progressCallback.value?.invoke((position / duration).toFloat().coerceIn(0f, 1f))
            }
            delay(80)
        }
    }

    SideEffect {
        controller.showsPlaybackControls = showControls
        controller.videoGravity = gravity
        if (isPlaying) player.play() else player.pause()
    }

    UIKitViewController(
        factory = { controller },
        modifier = modifier,
        update = {
            it.player = player
            it.showsPlaybackControls = showControls
            it.videoGravity = gravity
        },
    )
}
