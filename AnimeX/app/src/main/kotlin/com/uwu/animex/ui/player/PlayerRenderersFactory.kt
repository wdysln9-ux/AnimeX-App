package com.uwu.animex.ui.player

import android.content.Context
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory

/**
 * Use Media3's standard audio processing chain for playback-rate changes.
 * This keeps the player's audio clock and video clock synchronized at every speed.
 */
@UnstableApi
internal class PlayerRenderersFactory(context: Context) : DefaultRenderersFactory(context)
