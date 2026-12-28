package com.uwu.animex.ui.player

import android.content.Context
import android.media.MediaCodecList
import android.os.Build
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
    private val softwareCodecNames by lazy {
        if (Build.VERSION.SDK_INT >= 29) {
            MediaCodecList(MediaCodecList.ALL_CODECS)
                .codecInfos
                .filter { it.isSoftwareOnly }
                .map { it.name }
                .toSet()
        } else {
            emptySet()
        }
    }

    private fun isSoftwareDecoder(name: String): Boolean =
        if (Build.VERSION.SDK_INT >= 29) {
            name in softwareCodecNames
        } else {
            name.startsWith("OMX.google.") ||
                name.startsWith("c2.android.") ||
                name.contains(".sw.", ignoreCase = true) ||
                name.contains("software", ignoreCase = true)
        }

    init {
        setMediaCodecSelector(
            MediaCodecSelector { mimeType, requiresSecureDecoder, requiresTunnelingDecoder ->
                val available =
                    MediaCodecSelector.DEFAULT
                        .getDecoderInfos(mimeType, requiresSecureDecoder, requiresTunnelingDecoder)
                // HW/SW preference is for video only. Filtering audio codecs can
                // remove the device's only usable audio decoder and cause silence.
                if (!mimeType.startsWith("video/")) {
                    available
                } else {
                    available.filter { codec ->
                        val software = isSoftwareDecoder(codec.name)
                        when (decoderMode) {
                            PlayerDecoderMode.HW -> !software
                            PlayerDecoderMode.SW -> software
                        }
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
