package com.poppang.PopPang.view

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.toSize

private data class PosterTransform(val scale: Float = 1f, val offset: Offset = Offset.Zero) {
    fun change(zoom: Float, pan: Offset, focus: Offset, viewport: Size, image: Size): PosterTransform {
        val next = (scale * zoom).coerceIn(1f, 5f)
        if (next == 1f) return PosterTransform()
        val center = Offset(viewport.width / 2, viewport.height / 2)
        val position = focus - center
        val translated = position + (offset - position) * (next / scale) + pan
        val fitted = if (image.isSpecified && image.width > 0 && image.height > 0) {
            image * minOf(viewport.width / image.width, viewport.height / image.height)
        } else viewport
        val limitX = ((fitted.width * next - viewport.width) / 2).coerceAtLeast(0f)
        val limitY = ((fitted.height * next - viewport.height) / 2).coerceAtLeast(0f)
        return PosterTransform(next, Offset(translated.x.coerceIn(-limitX, limitX), translated.y.coerceIn(-limitY, limitY)))
    }
}

@Composable
internal fun ZoomablePoster(imageSize: Size, content: @Composable (Modifier) -> Unit) {
    var viewport by remember { mutableStateOf(IntSize.Zero) }
    var transform by remember(imageSize, viewport) { mutableStateOf(PosterTransform()) }
    fun toggleZoom(focus: Offset) {
        transform = if (transform.scale > 1f) PosterTransform()
        else transform.change(2.5f, Offset.Zero, focus, viewport.toSize(), imageSize)
    }
    Box(Modifier.fillMaxSize().onSizeChanged { viewport = it }.clipToBounds()
        .pointerInput(imageSize, viewport) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false)
                var pinching = false
                do {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    if (event.changes.count { it.pressed } >= 2) pinching = true
                    val focus = event.calculateCentroid(useCurrent = false)
                    if ((pinching || transform.scale > 1f) && focus.isSpecified) {
                        val pan = event.calculatePan()
                        val zoom = event.calculateZoom()
                        if (pan != Offset.Zero || zoom != 1f) {
                            transform = transform.change(zoom, pan, focus, viewport.toSize(), imageSize)
                        }
                        event.changes.filter { it.position != it.previousPosition }.forEach { it.consume() }
                    }
                } while (event.changes.any { it.pressed })
            }
        }
        .pointerInput(imageSize, viewport) { detectTapGestures(onDoubleTap = ::toggleZoom) }
        .semantics {
            customActions = listOf(CustomAccessibilityAction(if (transform.scale > 1f) "원래 크기로" else "사진 확대") {
                toggleZoom(Offset(viewport.width / 2f, viewport.height / 2f))
                true
            })
        }
    ) {
        content(Modifier.fillMaxSize().graphicsLayer {
            scaleX = transform.scale
            scaleY = transform.scale
            translationX = transform.offset.x
            translationY = transform.offset.y
        })
    }
}
