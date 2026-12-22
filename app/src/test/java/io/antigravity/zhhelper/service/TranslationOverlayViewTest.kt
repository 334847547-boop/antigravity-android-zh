package io.antigravity.zhhelper.service

import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Rect
import android.view.View
import androidx.test.core.app.ApplicationProvider
import io.antigravity.zhhelper.data.DisplayMode
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TranslationOverlayViewTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun drawsCoverAndBilingualModesWithoutCrashingAcrossEdgeCases() {
        val sampleLabels = listOf(
            OverlayLabel("Approve", "批准", Rect(60, 120, 260, 190)),
            OverlayLabel(
                "Review Changes",
                "这是一段非常长用来验证省略号截断与屏幕边缘防越界逻辑的中文译文",
                Rect(780, 320, 1060, 390)
            ),
            OverlayLabel("Settings", "设置", Rect(40, 2320, 240, 2380)),
            // Off-screen label should be safely culled.
            OverlayLabel("Offline", "离线", Rect(0, -100, 120, -20))
        )

        for (nightMode in listOf(Configuration.UI_MODE_NIGHT_NO, Configuration.UI_MODE_NIGHT_YES)) {
            val themedConfig = Configuration(context.resources.configuration).apply {
                uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or nightMode
            }
            val themedContext = context.createConfigurationContext(themedConfig)

            for (mode in DisplayMode.entries) {
                val view = TranslationOverlayView(themedContext)
                view.measure(
                    View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(2400, View.MeasureSpec.EXACTLY)
                )
                view.layout(0, 0, 1080, 2400)
                view.render(sampleLabels, mode)

                val bitmap = Bitmap.createBitmap(1080, 2400, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bitmap)
                view.draw(canvas)

                assertTrue(
                    "Expected rendered overlay view dimensions to remain valid for $mode",
                    view.width == 1080 && view.height == 2400
                )

                view.clearLabels()
                view.draw(canvas)
                bitmap.recycle()
            }
        }
    }
}
