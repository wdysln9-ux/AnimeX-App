package com.uwu.animex.ui.player

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import android.view.TextureView
import android.view.View

/**
 * Low-resolution mirror of the active TextureView. The main player keeps its original
 * sharp output; this view is only used as a blurred, enlarged ambient-light backdrop.
 */
internal class CinematicBackdropView(context: Context) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private var frame: Bitmap? = null
    private var frameWidth = 0
    private var frameHeight = 0
    private var zoom = 1.22f

    fun capture(source: TextureView, blurDp: Float, zoomFactor: Float, resolutionPercent: Float) {
        if (!source.isAvailable || source.width <= 0 || source.height <= 0) return
        val scale = resolutionPercent.coerceIn(0f, 100f) / 100f
        val width = (source.width * scale).toInt().coerceAtLeast(1)
        val height = (source.height * scale).toInt().coerceAtLeast(1)
        if (frame == null || frameWidth != width || frameHeight != height) {
            frame?.recycle()
            frame = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            frameWidth = width
            frameHeight = height
        }
        try {
            val target = frame ?: return
            source.getBitmap(target)
            zoom = zoomFactor.coerceIn(1f, 1.8f)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val radius = blurDp.coerceIn(0f, 100f) * resources.displayMetrics.density
                setRenderEffect(
                    if (radius > 0f) RenderEffect.createBlurEffect(radius, radius, Shader.TileMode.CLAMP)
                    else null,
                )
            }
            invalidate()
        } catch (_: Throwable) {
            // A surface can be recreated during rotation or a source switch; retry next frame.
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val bitmap = frame ?: return
        val scale = maxOf(width.toFloat() / bitmap.width, height.toFloat() / bitmap.height) * zoom
        val drawWidth = bitmap.width * scale
        val drawHeight = bitmap.height * scale
        val left = (width - drawWidth) / 2f
        val top = (height - drawHeight) / 2f
        canvas.drawBitmap(bitmap, null, RectF(left, top, left + drawWidth, top + drawHeight), paint)
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        frame?.recycle()
        frame = null
        frameWidth = 0
        frameHeight = 0
    }
}
