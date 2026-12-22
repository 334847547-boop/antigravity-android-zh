package io.antigravity.zhhelper.service

import android.content.Context
import android.content.res.Configuration
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.TypedValue
import android.view.View
import io.antigravity.zhhelper.data.DisplayMode
import kotlin.math.max
import kotlin.math.min

/**
 * Lightweight single-Canvas overlay view that draws all translated labels in one pass
 * with zero View-hierarchy churn and full touch pass-through.
 */
class TranslationOverlayView(context: Context) : View(context) {

    private var labels: List<OverlayLabel> = emptyList()
    private var displayMode: DisplayMode = DisplayMode.COVER

    private val density = resources.displayMetrics.density

    private fun spToPx(sp: Float): Float {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, sp, resources.displayMetrics)
    }

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1f * density
    }

    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        isSubpixelText = true
    }

    private val drawRect = RectF()
    private val viewScreenOrigin = IntArray(2)

    fun render(newLabels: List<OverlayLabel>, mode: DisplayMode) {
        labels = newLabels
        displayMode = mode
        invalidate()
    }

    fun clearLabels() {
        if (labels.isNotEmpty()) {
            labels = emptyList()
            invalidate()
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (labels.isEmpty()) return

        getLocationOnScreen(viewScreenOrigin)
        val offsetX = viewScreenOrigin[0].toFloat()
        val offsetY = viewScreenOrigin[1].toFloat()

        val isDark = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES

        configurePalette(isDark)

        for (label in labels) {
            val left = label.screenBounds.left - offsetX
            val top = label.screenBounds.top - offsetY
            val right = label.screenBounds.right - offsetX
            val bottom = label.screenBounds.bottom - offsetY

            if (right <= 0f || bottom <= 0f || left >= width || top >= height) continue

            when (displayMode) {
                DisplayMode.COVER -> drawCoverLabel(canvas, label.translatedText, left, top, right, bottom)
                DisplayMode.BILINGUAL -> drawBilingualBadge(canvas, label.translatedText, left, top, right, bottom)
            }
        }
    }

    private fun configurePalette(isDark: Boolean) {
        if (displayMode == DisplayMode.COVER) {
            if (isDark) {
                bgPaint.color = Color.argb(242, 28, 31, 38)
                borderPaint.color = Color.argb(90, 120, 140, 180)
                textPaint.color = Color.rgb(238, 242, 248)
            } else {
                bgPaint.color = Color.argb(244, 248, 250, 253)
                borderPaint.color = Color.argb(80, 140, 155, 180)
                textPaint.color = Color.rgb(24, 28, 36)
            }
        } else {
            if (isDark) {
                bgPaint.color = Color.argb(215, 22, 92, 168)
                borderPaint.color = Color.argb(120, 110, 185, 255)
                textPaint.color = Color.WHITE
            } else {
                bgPaint.color = Color.argb(225, 26, 115, 232)
                borderPaint.color = Color.argb(80, 20, 80, 180)
                textPaint.color = Color.WHITE
            }
        }
    }

    private fun drawCoverLabel(
        canvas: Canvas,
        text: String,
        left: Float,
        top: Float,
        right: Float,
        bottom: Float
    ) {
        val boxHeight = max(bottom - top, 18f * density)
        val boxWidth = max(right - left, 28f * density)
        val padH = 5f * density
        val radius = 6f * density

        val targetTextSize = min(max(boxHeight * 0.56f, spToPx(11f)), spToPx(15.5f))
        textPaint.textSize = targetTextSize

        val fittedText = ellipsizeToFit(text, max(boxWidth - padH * 2f, 24f * density))
        val textWidth = textPaint.measureText(fittedText)
        val chipWidth = max(boxWidth, min(textWidth + padH * 2f, width - left - 8f * density))

        val clampedRight = min(left + chipWidth, width - 4f * density)
        val clampedLeft = max(4f * density, clampedRight - chipWidth)

        drawRect.set(clampedLeft, top, clampedRight, top + boxHeight)
        canvas.drawRoundRect(drawRect, radius, radius, bgPaint)
        canvas.drawRoundRect(drawRect, radius, radius, borderPaint)

        val fm = textPaint.fontMetrics
        val baseline = drawRect.centerY() - (fm.ascent + fm.descent) / 2f
        val textX = if (boxWidth <= 120f * density) {
            drawRect.centerX() - textWidth / 2f
        } else {
            drawRect.left + padH
        }
        canvas.drawText(fittedText, max(drawRect.left + padH, textX), baseline, textPaint)
    }

    private fun drawBilingualBadge(
        canvas: Canvas,
        text: String,
        left: Float,
        top: Float,
        right: Float,
        bottom: Float
    ) {
        textPaint.textSize = spToPx(10.5f)
        val padH = 5f * density
        val padV = 2.5f * density
        val radius = 5f * density

        val maxBadgeWidth = min(width * 0.72f, max(right - left + 40f * density, 120f * density))
        val fittedText = ellipsizeToFit(text, maxBadgeWidth - padH * 2f)
        val textWidth = textPaint.measureText(fittedText)
        val fm = textPaint.fontMetrics
        val badgeHeight = (fm.descent - fm.ascent) + padV * 2f
        val badgeWidth = textWidth + padH * 2f

        val anchorBelow = bottom + badgeHeight + 4f * density < height
        val badgeTop = if (anchorBelow) bottom + 2f * density else max(4f * density, top - badgeHeight - 2f * density)
        val badgeLeft = min(max(4f * density, left), width - badgeWidth - 4f * density)

        drawRect.set(badgeLeft, badgeTop, badgeLeft + badgeWidth, badgeTop + badgeHeight)
        canvas.drawRoundRect(drawRect, radius, radius, bgPaint)
        canvas.drawRoundRect(drawRect, radius, radius, borderPaint)

        val baseline = drawRect.centerY() - (fm.ascent + fm.descent) / 2f
        canvas.drawText(fittedText, drawRect.left + padH, baseline, textPaint)
    }

    private fun ellipsizeToFit(text: String, maxWidth: Float): String {
        if (textPaint.measureText(text) <= maxWidth) return text
        val ellipsis = "…"
        var end = text.length
        while (end > 1 && textPaint.measureText(text, 0, end) + textPaint.measureText(ellipsis) > maxWidth) {
            end--
        }
        return text.substring(0, end) + ellipsis
    }
}
