package com.uwu.animex.service

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaController
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.google.common.util.concurrent.ListenableFuture
import com.uwu.animex.data.local.Progress

data class PreloadedPlaybackTarget(
    val episodeId: String,
    val url: String,
    val headers: Map<String, String>,
    val subtitle: String,
)

object PlaybackSessions {
    var current: MediaSession? by mutableStateOf(null)
        private set

    var episodeId: String? by mutableStateOf(null)
        private set

    var title: String by mutableStateOf("")
        private set

    var subtitle: String by mutableStateOf("")
        private set

    var movieId: String? by mutableStateOf(null)
        private set

    var episodeIndex: String? by mutableStateOf(null)
        private set

    var streamUrl: String? by mutableStateOf(null)
        private set

    private var controller: ListenableFuture<MediaController>? = null

    private data class PreloadedPlayback(
        val episodeId: String,
        val url: String,
        val headers: Map<String, String>,
        val subtitle: String,
        val player: ExoPlayer,
    )

    private var preloadedPlayback: PreloadedPlayback? = null

    val preloadedEpisodeId: String?
        get() = preloadedPlayback?.episodeId

    fun preloadedTarget(episodeId: String): PreloadedPlaybackTarget? =
        preloadedPlayback?.takeIf { it.episodeId == episodeId }?.let {
            PreloadedPlaybackTarget(it.episodeId, it.url, it.headers, it.subtitle)
        }

    fun storePreloadedPlayer(
        episodeId: String,
        url: String,
        headers: Map<String, String>,
        player: ExoPlayer,
        subtitle: String = "AnimeX",
    ) {
        val previous = preloadedPlayback
        if (previous?.player !== player) {
            runCatching { previous?.player?.release() }
        }
        preloadedPlayback = PreloadedPlayback(episodeId, url, headers.toMap(), subtitle, player)
    }

    fun takePreloadedPlayer(
        episodeId: String,
        url: String,
        headers: Map<String, String>,
    ): ExoPlayer? {
        val cached = preloadedPlayback ?: return null
        if (cached.episodeId != episodeId || cached.url != url || cached.headers != headers) return null
        preloadedPlayback = null
        val healthy =
            runCatching {
                cached.player.mediaItemCount > 0 &&
                    cached.player.playbackState != androidx.media3.common.Player.STATE_IDLE &&
                    cached.player.playerError == null
            }.getOrDefault(false)
        if (!healthy) {
            runCatching { cached.player.release() }
            return null
        }
        return cached.player
    }

    fun clearPreloadedPlayer() {
        val cached = preloadedPlayback ?: return
        preloadedPlayback = null
        runCatching { cached.player.release() }
    }

    fun clearPreloadedUnless(episodeId: String) {
        if (preloadedPlayback?.episodeId != episodeId) clearPreloadedPlayer()
    }

    fun attachSession(
        session: MediaSession,
        episodeId: String,
        title: String,
        subtitle: String,
        movieId: String?,
        episodeIndex: String?,
        streamUrl: String? = null,
    ) {
        val previousSession = current
        val previousController = this.controller
        val previousEpisodeId = this.episodeId
        current = session
        this.controller = null
        this.episodeId = episodeId
        this.title = title
        this.subtitle = subtitle
        this.movieId = movieId
        this.episodeIndex = episodeIndex
        this.streamUrl = streamUrl

        if (previousController != null) {
            MediaController.releaseFuture(previousController)
        }
        if (previousSession != null && previousSession !== session) {
            saveProgress(previousSession, previousEpisodeId)
            Progress.flush()
            releaseSession(previousSession)
        }
    }

    fun attachController(
        session: MediaSession,
        controller: ListenableFuture<MediaController>,
    ) {
        if (current === session) {
            val previous = this.controller
            this.controller = controller
            if (previous != null && previous !== controller) {
                MediaController.releaseFuture(previous)
            }
        } else {
            MediaController.releaseFuture(controller)
        }
    }

    fun stop() {
        clearPreloadedPlayer()
        val session = current
        val activeController = controller
        val activeEpisodeId = episodeId
        current = null
        controller = null
        episodeId = null
        title = ""
        subtitle = ""
        movieId = null
        episodeIndex = null
        streamUrl = null
        activeController?.let { MediaController.releaseFuture(it) }
        if (session != null) saveProgress(session, activeEpisodeId)
        Progress.flush()
        session?.let(::releaseSession)
    }

    private fun saveProgress(
        session: MediaSession,
        episodeId: String?,
    ) {
        val id = episodeId ?: return
        val _ = runCatching {
            val player = session.player
            val duration = player.duration
            if (duration > 0L && duration != androidx.media3.common.C.TIME_UNSET) {
                Progress.save(id, player.currentPosition.coerceAtLeast(0L), duration)
            }
        }
    }

    private fun releaseSession(session: MediaSession) {
        val player = session.player

        val _ = runCatching { player.stop() }
        val _ = runCatching { session.release() }
        (player as? ExoPlayer)?.let { val _ = runCatching { it.release() } }
    }
}

class PlaybackService : MediaSessionService() {
    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? =
        if (controllerInfo.packageName == packageName || controllerInfo.isTrusted) PlaybackSessions.current else null
}
