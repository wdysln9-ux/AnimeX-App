package com.uwu.animex.ui.player

import android.content.Context
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import com.uwu.animex.data.local.PlayerDecoderMode

/**
 * Keeps the app's WSOLA audio chain while allowing users to prefer only hardware
 * or software video decoders.
 */
@UnstableApi
internal class PlayerRenderersFactory(
    context: Context,
    decoderMode: PlayerDecoderMode = PlayerDecoderMode.HW,
) : DefaultRenderersFactory(context) {
    init {
        setMediaCodecSelector(
            MediaCodecSelector { mimeType, requiresSecureDecoder, requiresTunnelingDecoder ->
                MediaCodecSelector.DEFAULT
                    .getDecoderInfos(mimeType, requiresSecureDecoder, requiresTunnelingDecoder)
                    .filter { codec ->
                        when (decoderMode) {
                            PlayerDecoderMode.HW -> !codec.isSoftwareOnly
                            PlayerDecoderMode.SW -> codec.isSoftwareOnly
                        }
                    }
            },
        )
    }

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
