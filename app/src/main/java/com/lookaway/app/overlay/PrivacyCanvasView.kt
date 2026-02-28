package com.lookaway.app.overlay

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PorterDuff
import android.view.View
import com.lookaway.app.core.domain.PrivacySettings

/**
 * Software privacy screen protector — calibrated for front readability.
 *
 * DESIGN PRINCIPLE
 * ────────────────
 * Physical privacy screen films work at ~±30° viewing angle.
 * Their micro-louver pitch: 1 opaque slice : 1 transparent slice (50/50).
 * The key: the transparent slice is FULLY clear and the opaque slice is
 * FULLY black — no blending, no tinting.
 *
 * This view replicates exactly that:
 *   • Odd pixel columns  → solid black (alpha = 255)
 *   • Even pixel columns → fully transparent (alpha = 0)
 *
 * FRONT VIEW (owner, ~15-20 cm away, 0°)
 *   Eyes integrate across both column types.
 *   High-contrast content (dark text on white, etc.) is legible.
 *   The screen will look noticeably dimmer (roughly -50% perceived brightness)
 *   but content is readable.
 *
 * SIDE VIEW (shoulder-surfer, 30°-60° angle)
 *   At angle θ, a transparent column of width W appears foreshortened to
 *   W·cos(θ). Its adjacent opaque column increasingly occludes it.
 *   At 45° → transparent column "width" halves → mostly blocked by neighbour.
 *   At 60° → transparent column ~25% of original → nearly all blocked.
 *
 * INTENSITY SLIDER
 *   Controls the *width* of the opaque versus transparent column:
 *     Low  (0.5) → 1px black : 2px transparent (33% coverage) — readable but weaker side-block
 *     Mid  (0.7) → 1px black : 1px transparent (50% coverage) — balanced  ★ recommended
 *     High (1.0) → 2px black : 1px transparent (66% coverage) — strongest side-block, slightly dimmer front
 *
 *   DO NOT add a full-screen dark tint on top — it blocks the front view.
 */
class PrivacyCanvasView(context: Context) : View(context) {

    @Volatile private var settings: PrivacySettings = PrivacySettings()

    private val paint = Paint().apply {
        isAntiAlias = false
        style = Paint.Style.FILL
    }

    // Tile cache
    private var tileBitmap: Bitmap? = null
    private var cachedIntensity = -1f
    private var cachedHeight   = -1

    // ── Public API ─────────────────────────────────────────────────────────────

    fun updateSettings(newSettings: PrivacySettings) {
        settings = newSettings
        if (newSettings.isEnabled) {
            visibility = VISIBLE
            invalidate()
        } else {
            visibility = GONE
        }
    }

    fun startAnimators() {}
    fun stopAnimators()  {}

    // ── Drawing ────────────────────────────────────────────────────────────────

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val s = settings
        if (!s.isEnabled || width == 0 || height == 0) return

        val intensity = s.intensity.coerceIn(0.5f, 1.0f)

        // Derive opaque and transparent column widths from intensity:
        //  intensity 0.50 → opaqueW=1, gapW=2  (33% black)
        //  intensity 0.70 → opaqueW=1, gapW=1  (50% black)  ← sweet spot
        //  intensity 0.85 → opaqueW=2, gapW=1  (66% black)
        //  intensity 1.00 → opaqueW=2, gapW=1  (66% black)
        val opaqueW = if (intensity >= 0.80f) 2 else 1
        val gapW    = if (intensity <= 0.60f) 2 else 1
        val unitW   = opaqueW + gapW

        val tile = getOrBuildTile(unitW, opaqueW)
        if (tile != null) {
            var x = 0f
            while (x < width) {
                canvas.drawBitmap(tile, x, 0f, null)
                x += unitW
            }
        } else {
            // Fallback: direct drawRect
            paint.color = Color.BLACK
            paint.alpha = 255
            var x = 0
            while (x < width) {
                canvas.drawRect(x.toFloat(), 0f, (x + opaqueW).toFloat(), height.toFloat(), paint)
                x += unitW
            }
        }
    }

    private fun getOrBuildTile(unitW: Int, opaqueW: Int): Bitmap? {
        if (height == 0) return null
        if (tileBitmap != null
            && cachedIntensity == settings.intensity
            && cachedHeight == height) {
            return tileBitmap
        }
        tileBitmap?.recycle()
        return try {
            val bmp = Bitmap.createBitmap(unitW, height, Bitmap.Config.ARGB_8888)
            val c   = Canvas(bmp)
            c.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)

            // Pure opaque black columns — key: alpha MUST be 255
            val p = Paint().apply {
                isAntiAlias = false
                color = Color.argb(255, 0, 0, 0)
                style = Paint.Style.FILL
            }
            c.drawRect(0f, 0f, opaqueW.toFloat(), height.toFloat(), p)
            // gapW columns remain fully transparent — DO NOT paint them

            tileBitmap = bmp
            cachedIntensity = settings.intensity
            cachedHeight = height
            bmp
        } catch (e: OutOfMemoryError) { null }
    }

    override fun onSizeChanged(w: Int, h: Int, oldW: Int, oldH: Int) {
        super.onSizeChanged(w, h, oldW, oldH)
        tileBitmap?.recycle(); tileBitmap = null
        cachedHeight = -1; cachedIntensity = -1f
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        tileBitmap?.recycle(); tileBitmap = null
    }
}
