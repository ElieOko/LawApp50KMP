package emy.partners.lawapp

import android.content.Context
import androidx.media3.common.MediaItem
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import java.io.File

internal object FeedVideoCache {
    private const val MAX_IDLE_PLAYERS = 4
    private const val CACHE_BYTES = 250L * 1024 * 1024

    private val lock = Any()
    private var simpleCache: SimpleCache? = null
    private val pooled = LinkedHashMap<String, PooledPlayer>()

    private data class PooledPlayer(
        val player: ExoPlayer,
        var refs: Int,
    )

    fun acquire(context: Context, url: String): ExoPlayer = synchronized(lock) {
        pooled[url]?.let { existing ->
            existing.refs += 1
            pooled.remove(url)
            pooled[url] = existing
            return existing.player
        }
        evictIdleLocked()
        val player = createPlayer(context.applicationContext, url)
        pooled[url] = PooledPlayer(player, refs = 1)
        player
    }

    fun release(url: String) {
        synchronized(lock) {
            val existing = pooled[url] ?: return
            existing.refs = (existing.refs - 1).coerceAtLeast(0)
            if (existing.refs == 0) {
                existing.player.playWhenReady = false
                evictIdleLocked()
            }
        }
    }

    fun releaseAll() {
        synchronized(lock) {
            pooled.values.forEach { pooledPlayer ->
                runCatching {
                    pooledPlayer.player.playWhenReady = false
                    pooledPlayer.player.release()
                }
            }
            pooled.clear()
        }
    }

    private fun evictIdleLocked() {
        val idle = pooled.entries.filter { it.value.refs == 0 }
        val overflow = (pooled.size - MAX_IDLE_PLAYERS).coerceAtLeast(0)
        idle.take(overflow).forEach { entry ->
            entry.value.player.release()
            pooled.remove(entry.key)
        }
    }

    private fun createPlayer(context: Context, url: String): ExoPlayer {
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                15_000,
                50_000,
                1_000,
                2_000,
            )
            .build()
        val builder = ExoPlayer.Builder(context).setLoadControl(loadControl)
        cache(context)?.let { cache ->
            val cacheFactory = CacheDataSource.Factory()
                .setCache(cache)
                .setUpstreamDataSourceFactory(DefaultDataSource.Factory(context))
                .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
            builder.setMediaSourceFactory(
                DefaultMediaSourceFactory(context).setDataSourceFactory(cacheFactory),
            )
        }
        return builder.build().apply {
            setMediaItem(MediaItem.fromUri(url))
            prepare()
        }
    }

    private fun cache(context: Context): SimpleCache? {
        simpleCache?.let { return it }
        return try {
            val directory = File(context.cacheDir, "feed_video")
            directory.mkdirs()
            SimpleCache(
                directory,
                LeastRecentlyUsedCacheEvictor(CACHE_BYTES),
                StandaloneDatabaseProvider(context),
            ).also { simpleCache = it }
        } catch (_: Throwable) {
            null
        }
    }
}

internal actual fun resetFeedMediaCache() {
    FeedVideoCache.releaseAll()
}
