package emy.partners.lawapp

import platform.AVFoundation.AVPlayer
import platform.AVFoundation.AVPlayerItem
import platform.AVFoundation.pause
import platform.Foundation.NSURL

internal object FeedAvPlayerCache {
    private const val MAX_IDLE_PLAYERS = 4
    private val pooled = LinkedHashMap<String, PooledPlayer>()

    private data class PooledPlayer(
        val player: AVPlayer,
        var refs: Int,
    )

    fun acquire(url: String): AVPlayer {
        pooled[url]?.let { existing ->
            existing.refs += 1
            pooled.remove(url)
            pooled[url] = existing
            return existing.player
        }
        evictIdle()
        val nsUrl = NSURL.URLWithString(url) ?: NSURL.fileURLWithPath(url)
        val player = AVPlayer(playerItem = AVPlayerItem(uRL = nsUrl))
        pooled[url] = PooledPlayer(player, refs = 1)
        return player
    }

    fun release(url: String) {
        val existing = pooled[url] ?: return
        existing.refs = (existing.refs - 1).coerceAtLeast(0)
        if (existing.refs == 0) {
            existing.player.pause()
            evictIdle()
        }
    }

    private fun evictIdle() {
        val idle = pooled.entries.filter { it.value.refs == 0 }
        val overflow = (pooled.size - MAX_IDLE_PLAYERS).coerceAtLeast(0)
        idle.take(overflow).forEach { entry ->
            entry.value.player.pause()
            pooled.remove(entry.key)
        }
    }

    fun releaseAll() {
        pooled.values.forEach { it.player.pause() }
        pooled.clear()
    }
}

internal actual fun resetFeedMediaCache() {
    FeedAvPlayerCache.releaseAll()
}
