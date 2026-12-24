package com.uwu.animex.ui.player

import android.content.Context
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink

/**
 * Routes decoded PCM through the app's WSOLA processor instead of Media3's default Sonic chain.
 * The custom chain is responsible for time-stretching and reports its media-time mapping back
 * to ExoPlayer so video and audio remain synchronized at high playback rates.
 */
@UnstableApi
internal class PlayerRenderersFactory(context: Context) : DefaultRenderersFactory(context) {
    override fun buildAudioSink(
        context: Context,
        enableFloatOutput: Boolean,
        enableAudioOutputPlaybackParams: Boolean,
    ): AudioSink =
        DefaultAudioSink.Builder(context)
            .setEnableFloatOutput(false)
            .setEnableAudioOutputPlaybackParameters(false)
            .setAudioProcessorChain(WsolaAudioProcessorChain())
            .build()
}
