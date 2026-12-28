package com.uwu.animex.ui.player

import android.content.Context
import android.util.Log
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.cache.Cache
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.CacheEvictor
import androidx.media3.datasource.cache.CacheSpan
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.database.StandaloneDatabaseProvider
import java.io.File
import java.util.TreeSet

/**
 * Shared disk cache for active playback and next-episode preload.
 * Matches AniSync's 1 GiB LRU disk cache with hysteresis cleanup.
 * Player sample queues are separately bounded by their own LoadControl.
 */
internal object StreamMediaCache {
    const val DIR = "media_stream_cache"
    const val ACTIVE_BUFFER_BYTES = 64 * 1024 * 1024
    const val PRELOAD_BUFFER_BYTES = 16 * 1024 * 1024

    @Volatile
    private var instance: SimpleCache? = null

    @Synchronized
    fun get(context: Context): Cache {
        instance?.let { return it }
        val app = context.applicationContext
        return SimpleCache(
            File(app.cacheDir, DIR),
            HysteresisCacheEvictor(),
            StandaloneDatabaseProvider(app),
        ).also { instance = it }
    }

    fun wrap(
        context: Context,
        upstream: DataSource.Factory,
    ): DataSource.Factory =
        CacheDataSource.Factory()
            .setCache(get(context))
            .setUpstreamDataSourceFactory(upstream)
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)

    @Synchronized
    fun clear(context: Context) {
        val current = instance
        instance = null
        runCatching { current?.release() }
        runCatching { File(context.applicationContext.cacheDir, DIR).deleteRecursively() }
    }
}

/**
 * Once the shared disk cache reaches 1 GiB, evict least-recently-used spans
 * until it falls to 960 MiB, matching AniSync's hysteresis policy.
 */
@androidx.annotation.OptIn(UnstableApi::class)
private class HysteresisCacheEvictor : CacheEvictor {
    private val triggerBytes = 1_024L * 1024L * 1024L
    private val targetBytes = 960L * 1024L * 1024L
    private val leastRecentlyUsed = TreeSet(
        compareBy<CacheSpan> { it.lastTouchTimestamp }
            .thenBy { it.key }
            .thenBy { it.position },
    )
    private var cachedBytes = 0L

    override fun onCacheInitialized() = Unit

    override fun onStartFile(cache: Cache, key: String, position: Long, maxLength: Long) = Unit

    override fun onSpanAdded(cache: Cache, span: CacheSpan) {
        if (leastRecentlyUsed.add(span)) cachedBytes += span.length
        if (cachedBytes >= triggerBytes) evictToTarget(cache)
    }

    override fun onSpanRemoved(cache: Cache, span: CacheSpan) {
        if (leastRecentlyUsed.remove(span)) cachedBytes -= span.length
    }

    override fun onSpanTouched(cache: Cache, oldSpan: CacheSpan, newSpan: CacheSpan) {
        if (leastRecentlyUsed.remove(oldSpan)) {
            cachedBytes -= oldSpan.length
            leastRecentlyUsed.add(newSpan)
            cachedBytes += newSpan.length
        }
    }

    override fun requiresCacheSpanTouches(): Boolean = true

    private fun evictToTarget(cache: Cache) {
        while (cachedBytes > targetBytes && leastRecentlyUsed.isNotEmpty()) {
            val oldest = leastRecentlyUsed.first()
            val previousSize = cachedBytes
            runCatching { cache.removeSpan(oldest) }
                .onFailure { Log.w("VideoCache", "Failed to evict old cache span", it) }
            if (cachedBytes >= previousSize) break
        }
        Log.d("VideoCache", "Cache cleanup complete: $cachedBytes bytes remain.")
    }
}
