package io.antigravity.zhhelper.service

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.view.WindowManager
import android.widget.TextView
import kotlin.math.abs

/**
 * Small draggable pill shown only while Antigravity is in the foreground.
 * Tapping toggles Chinese/English overlays immediately without leaving Antigravity.
 */
class FloatingToggleController(
    private val context: Context,
    private val windowManager: WindowManager,
    private val onToggleClick: () -> Unit
) {
    private var pillView: TextView? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private var isAttached = false

    @SuppressLint("ClickableViewAccessibility")
    fun show(isEnabled: Boolean) {
        if (isAttached) {
            updateState(isEnabled)
            return
        }

        val density = context.resources.displayMetrics.density
        val touchSlop = ViewConfiguration.get(context).scaledTouchSlop

        val tv = TextView(context).apply {
            textSize = 12f
            setTextColor(Color.WHITE)
            setPadding(
                (12 * density).toInt(),
                (7 * density).toInt(),
                (12 * density).toInt(),
                (7 * density).toInt()
            )
            elevation = 6 * density
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.END
            x = (12 * density).toInt()
            y = (180 * density).toInt()
        }

        var downRawX = 0f
        var downRawY = 0f
        var startX = 0
        var startY = 0
        var moved = false

        tv.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downRawX = event.rawX
                    downRawY = event.rawY
                    startX = params.x
                    startY = params.y
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - downRawX).toInt()
                    val dy = (event.rawY - downRawY).toInt()
                    if (abs(dx) > touchSlop || abs(dy) > touchSlop) {
                        moved = true
                    }
                    // Gravity.END means increasing x moves left.
                    params.x = (startX - dx).coerceAtLeast(0)
                    params.y = (startY + dy).coerceAtLeast(0)
                    runCatching { windowManager.updateViewLayout(tv, params) }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) {
                        onToggleClick()
                    }
                    true
                }
                else -> false
            }
        }

        pillView = tv
        layoutParams = params
        updateState(isEnabled)

        runCatching {
            windowManager.addView(tv, params)
            isAttached = true
        }
    }

    fun updateState(isEnabled: Boolean) {
        val tv = pillView ?: return
        val density = context.resources.displayMetrics.density
        tv.text = if (isEnabled) "中" else "EN"
        tv.background = GradientDrawable().apply {
            cornerRadius = 18 * density
            setColor(
                if (isEnabled) Color.argb(220, 26, 115, 232) else Color.argb(190, 95, 99, 104)
            )
        }
    }

    fun hide() {
        if (!isAttached) return
        pillView?.let { view ->
            runCatching { windowManager.removeView(view) }
        }
        pillView = null
        layoutParams = null
        isAttached = false
    }
}
