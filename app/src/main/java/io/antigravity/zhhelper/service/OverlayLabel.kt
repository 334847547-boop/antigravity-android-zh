package io.antigravity.zhhelper.service

import android.graphics.Rect

data class OverlayLabel(
    val sourceText: String,
    val translatedText: String,
    val screenBounds: Rect
)
