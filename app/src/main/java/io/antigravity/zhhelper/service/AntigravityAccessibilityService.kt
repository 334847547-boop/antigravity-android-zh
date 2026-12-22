package io.antigravity.zhhelper.service

import android.accessibilityservice.AccessibilityService
import android.content.SharedPreferences
import android.graphics.PixelFormat
import android.os.Handler
import android.os.Looper
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import io.antigravity.zhhelper.data.HelperPrefs
import io.antigravity.zhhelper.data.UntranslatedCollector
import io.antigravity.zhhelper.engine.DictionaryLoader
import io.antigravity.zhhelper.engine.TranslationEngine

/**
 * Non-invasive AccessibilityService scoped to com.google.android.apps.antigravity.
 * Reads visible UI text nodes, translates them via the offline dictionary, and paints
 * touch-transparent Chinese overlays on top without modifying the official APK.
 */
class AntigravityAccessibilityService : AccessibilityService() {

    private lateinit var prefs: HelperPrefs
    private lateinit var windowManager: WindowManager
    private lateinit var engine: TranslationEngine

    private var overlayView: TranslationOverlayView? = null
    private var floatingToggle: FloatingToggleController? = null
    private var isTargetInForeground = false

    private val mainHandler = Handler(Looper.getMainLooper())
    private val scanRunnable = Runnable { scanAndRender() }

    private val prefListener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        reloadEngine()
        syncFloatingPill()
        if (!prefs.isTranslationEnabled) {
            overlayView?.clearLabels()
        } else if (isTargetInForeground) {
            scheduleScan(DEBOUNCE_MS)
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        prefs = HelperPrefs(this)
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        engine = DictionaryLoader.loadEngine(this)
        prefs.registerListener(prefListener)

        attachOverlayView()
        floatingToggle = FloatingToggleController(this, windowManager) {
            prefs.isTranslationEnabled = !prefs.isTranslationEnabled
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        event ?: return
        val pkg = event.packageName?.toString()

        if (pkg != TARGET_PACKAGE) {
            if (isTargetInForeground) {
                isTargetInForeground = false
                mainHandler.removeCallbacks(scanRunnable)
                overlayView?.clearLabels()
                floatingToggle?.hide()
            }
            return
        }

        isTargetInForeground = true
        syncFloatingPill()

        if (!prefs.isTranslationEnabled) {
            overlayView?.clearLabels()
            return
        }

        @Suppress("SwitchIntDef")
        when (event.eventType) {
            AccessibilityEvent.TYPE_VIEW_SCROLLED -> {
                // Immediately hide stale labels while scrolling, then re-render once settled.
                overlayView?.clearLabels()
                scheduleScan(SCROLL_SETTLE_MS)
            }
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED -> {
                scheduleScan(WINDOW_CHANGE_DEBOUNCE_MS)
            }
            AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED -> {
                scheduleScan(DEBOUNCE_MS)
            }
            else -> Unit
        }
    }

    override fun onInterrupt() {
        mainHandler.removeCallbacks(scanRunnable)
        overlayView?.clearLabels()
    }

    override fun onDestroy() {
        mainHandler.removeCallbacks(scanRunnable)
        if (::prefs.isInitialized) {
            prefs.unregisterListener(prefListener)
        }
        detachOverlayView()
        floatingToggle?.hide()
        instance = null
        super.onDestroy()
    }

    fun reloadEngine() {
        engine = DictionaryLoader.loadEngine(this)
    }

    private fun syncFloatingPill() {
        if (isTargetInForeground && prefs.showFloatingToggle) {
            floatingToggle?.show(prefs.isTranslationEnabled)
        } else {
            floatingToggle?.hide()
        }
    }

    private fun scheduleScan(delayMs: Long) {
        mainHandler.removeCallbacks(scanRunnable)
        mainHandler.postDelayed(scanRunnable, delayMs)
    }

    private fun scanAndRender() {
        if (!isTargetInForeground || !prefs.isTranslationEnabled) {
            overlayView?.clearLabels()
            return
        }

        val labels = NodeTreeScanner.scan(
            root = rootInActiveWindow,
            targetPackage = TARGET_PACKAGE,
            engine = engine,
            collectUntranslated = prefs.collectUntranslated,
            onUntranslatedCandidate = { UntranslatedCollector.record(it) }
        )
        overlayView?.render(labels, prefs.displayMode)
    }

    private fun attachOverlayView() {
        if (overlayView != null) return
        val view = TranslationOverlayView(this)
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }

        runCatching {
            windowManager.addView(view, params)
            overlayView = view
        }
    }

    private fun detachOverlayView() {
        overlayView?.let { view ->
            runCatching { windowManager.removeView(view) }
        }
        overlayView = null
    }

    companion object {
        const val TARGET_PACKAGE = "com.google.android.apps.antigravity"

        private const val DEBOUNCE_MS = 120L
        private const val WINDOW_CHANGE_DEBOUNCE_MS = 90L
        private const val SCROLL_SETTLE_MS = 220L

        @Volatile
        var instance: AntigravityAccessibilityService? = null
            private set

        fun isServiceRunning(): Boolean = instance != null
    }
}
