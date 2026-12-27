package com.uwu.animex.ui.player

import android.content.Context
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.cache.Cache
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.database.StandaloneDatabaseProvider
import java.io.File

/**
 * Shared disk cache for active playback and next-episode preload.
 *
 * The 160 MiB budget is split by the player load-control targets:
 * 128 MiB for the active episode and 32 MiB for the preloaded episode.
 * Previously downloaded ranges remain available for backward seeks.
 */
internal object StreamMediaCache {
    const val DIR = "media_stream_cache"
    const val ACTIVE_BUFFER_BYTES = 128 * 1024 * 1024
    const val PRELOAD_BUFFER_BYTES = 32 * 1024 * 1024
    private const val TOTAL_CACHE_BYTES = 160L * 1024L * 1024L

    @Volatile
    private var instance: SimpleCache? = null

    @Synchronized
    fun get(context: Context): Cache {
        instance?.let { return it }
        val app = context.applicationContext
        return SimpleCache(
            File(app.cacheDir, DIR),
            LeastRecentlyUsedCacheEvictor(TOTAL_CACHE_BYTES),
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
