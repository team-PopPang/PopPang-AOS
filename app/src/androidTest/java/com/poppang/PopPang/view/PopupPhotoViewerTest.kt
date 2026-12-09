package com.poppang.PopPang.view

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.view.KeyEvent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipe
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.File

class PopupPhotoViewerTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun opensSelectedPhotoWithoutCroppingAndReturnsToLastViewedPhoto() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val poster = File.createTempFile("popup-poster", ".png", instrumentation.targetContext.cacheDir)
        try {
            val bitmap = Bitmap.createBitmap(80, 1000, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            canvas.drawColor(android.graphics.Color.GREEN)
            val paint = Paint()
            paint.color = android.graphics.Color.RED
            canvas.drawRect(0f, 0f, 80f, 200f, paint)
            paint.color = android.graphics.Color.BLUE
            canvas.drawRect(0f, 800f, 80f, 1000f, paint)
            poster.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            bitmap.recycle()

            val images = List(3) { poster.toURI().toString() }
            compose.setContent { PopupDetailHero("포스터", images, 0, onBack = {}, onDeactivate = null) }
            compose.onNodeWithContentDescription("포스터 사진 1").performTouchInput { swipeLeft() }
            compose.onNodeWithContentDescription("포스터 사진 2").performClick()
            val second = compose.onNodeWithContentDescription("포스터 전체 사진 2")
            compose.waitUntil(10_000) {
                compose.onAllNodesWithContentDescription("포스터 전체 사진 2").fetchSemanticsNodes().isNotEmpty()
            }
            val pixels = second.captureToImage().toPixelMap()
            val centerX = pixels.width / 2
            assertTrue("Top of the poster is visible", pixels[centerX, pixels.height / 10].red > .9f)
            assertTrue("Bottom of the poster is visible", pixels[centerX, pixels.height * 9 / 10].blue > .9f)

            // Measure the poster against the whole dialog, including the space occupied by the controls.
            val frame = compose.onNode(isDialog()).captureToImage().toPixelMap()
            val middleX = frame.width / 2
            val middleY = frame.height / 2
            val top = (0 until frame.height).first { frame[middleX, it].run { red > .9f && green < .1f } }
            val bottom = (0 until frame.height).last { frame[middleX, it].run { blue > .9f && green < .1f } }
            val left = (0 until frame.width).first { frame[it, middleY].green > .9f }
            val right = (0 until frame.width).last { frame[it, middleY].green > .9f }
            assertEquals("Top and bottom margins", top.toDouble(), (frame.height - 1 - bottom).toDouble(), 1.0)
            assertEquals("Left and right margins", left.toDouble(), (frame.width - 1 - right).toDouble(), 1.0)

            val dialog = compose.onNode(isDialog())
            dialog.performTouchInput {
                val distance = width * .06f
                down(0, center - Offset(distance, 0f))
                down(1, center + Offset(distance, 0f))
                for (step in 1..6) {
                    val spread = Offset(distance * (1 + step / 3f), 0f)
                    updatePointerTo(0, center - spread)
                    updatePointerTo(1, center + spread)
                    move()
                }
                up(0)
                up(1)
            }
            fun greenWidth() = dialog.captureToImage().toPixelMap().let { image ->
                (0 until image.width).count { image[it, image.height / 2].green > .9f }
            }
            assertTrue("Pinch enlarges the poster", greenWidth() > (right - left) * 2)
            repeat(2) {
                dialog.performTouchInput { swipe(center, Offset(width * .25f, height * .92f)) }
            }
            val panned = dialog.captureToImage().toPixelMap()
            assertTrue("Pan reveals the top of the poster", panned[middleX, panned.height / 4].red > .9f)
            second.assertIsDisplayed()
            dialog.performTouchInput { doubleClick(center) }
            assertEquals("Double-tap restores fitted width", (right - left + 1).toDouble(), greenWidth().toDouble(), 1.0)

            second.performTouchInput { swipeLeft() }
            compose.onNodeWithContentDescription("사진 닫기").performClick()
            compose.onNodeWithText("3 / 3").assertIsDisplayed()
            compose.onNodeWithContentDescription("포스터 사진 3").performClick()
            compose.onNodeWithContentDescription("사진 닫기").assertIsDisplayed()
            compose.waitForIdle()
            instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
            compose.waitUntil(5_000) {
                compose.onAllNodesWithContentDescription("사진 닫기").fetchSemanticsNodes().isEmpty()
            }
            compose.onNodeWithContentDescription("사진 닫기").assertDoesNotExist()
            compose.onNodeWithText("3 / 3").assertIsDisplayed()
        } finally {
            poster.delete()
        }
    }

    @Test
    fun missingImageCanBeDismissedFromSinglePhotoViewer() {
        compose.setContent { PopupDetailHero("포스터", listOf("file:///missing-poster.png"), 0, onBack = {}, onDeactivate = null) }
        compose.onNodeWithContentDescription("포스터 사진 1").performClick()
        compose.onNodeWithText("사진을 불러오지 못했어요.").assertIsDisplayed()
        compose.onNodeWithContentDescription("사진 닫기").performClick()
        compose.onNodeWithText("1 / 1").assertIsDisplayed()
    }
}
