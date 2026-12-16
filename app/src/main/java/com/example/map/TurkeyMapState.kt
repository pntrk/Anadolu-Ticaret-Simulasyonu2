package com.example.map

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Pure state holder managing the interactive state, zoom, pan, and coordinate transformations
 * of the Turkey interactive map.
 */
@Stable
class TurkeyMapState(
    private val coroutineScope: CoroutineScope,
    initialSelectedPlate: Int? = null,
    val viewBoxWidth: Float = 1005f,
    val viewBoxHeight: Float = 490f,
    val minScale: Float = 1.0f,
    val maxScale: Float = 8.0f
) {
    /**
     * Currently selected province plate number (1..81) or null.
     */
    var selectedPlate: Int? by mutableStateOf(initialSelectedPlate)

    /**
     * Currently pressed province plate (for immediate button feedback) or null.
     */
    var pressedPlate: Int? by mutableStateOf(null)

    /**
     * Current zoom multiplier (clamped between [minScale] and [maxScale]).
     */
    var scale: Float by mutableFloatStateOf(1.0f)

    /**
     * Current pan translation offset in screen pixels.
     */
    var offset: Offset by mutableStateOf(Offset.Zero)

    /**
     * Viewport container size in screen pixels.
     */
    var containerSize: IntSize by mutableStateOf(IntSize.Zero)
        private set

    private var animationJob: Job? = null

    /**
     * Uniform aspect-ratio preserving base scale factor to fit 1024x500 within the viewport.
     */
    val baseScale: Float
        get() {
            if (containerSize.width <= 0 || containerSize.height <= 0) return 1f
            return minOf(
                containerSize.width.toFloat() / viewBoxWidth,
                containerSize.height.toFloat() / viewBoxHeight
            )
        }

    /**
     * Centering offset to position the 1024x500 canvas symmetrically in the viewport.
     */
    val baseOffset: Offset
        get() {
            if (containerSize.width <= 0 || containerSize.height <= 0) return Offset.Zero
            val scaledW = viewBoxWidth * baseScale
            val scaledH = viewBoxHeight * baseScale
            return Offset(
                (containerSize.width - scaledW) / 2f,
                (containerSize.height - scaledH) / 2f
            )
        }

    /**
     * Updates the container size when canvas size is measured or changed.
     */
    fun updateContainerSize(newSize: IntSize) {
        if (containerSize != newSize) {
            containerSize = newSize
            // Ensure offset stays valid in new size
            offset = coerceOffset(offset, scale)
        }
    }

    /**
     * Converts a screen touch coordinate (screenX, screenY) to map viewBox coordinates (mapX, mapY).
     */
    fun screenToMap(screenPoint: Offset): Offset {
        val bs = baseScale
        val bo = baseOffset
        val s = scale.coerceAtLeast(0.01f)
        val transX = (screenPoint.x - offset.x) / s
        val transY = (screenPoint.y - offset.y) / s
        val mapX = (transX - bo.x) / bs
        val mapY = (transY - bo.y) / bs
        return Offset(mapX, mapY)
    }

    /**
     * Converts a map viewBox coordinate (mapX, mapY) to current screen coordinate.
     */
    fun mapToScreen(mapPoint: Offset): Offset {
        val bs = baseScale
        val bo = baseOffset
        val s = scale
        val screenX = (mapPoint.x * bs + bo.x) * s + offset.x
        val screenY = (mapPoint.y * bs + bo.y) * s + offset.y
        return Offset(screenX, screenY)
    }

    /**
     * Converts a screen pixel distance (e.g. 12dp converted to Px) into map coordinate tolerance.
     * Decreases proportionally as zoom level increases.
     */
    fun screenDistanceToMap(screenPx: Float): Float {
        val totalScale = baseScale * scale
        if (totalScale <= 0f) return screenPx
        return screenPx / totalScale
    }

    /**
     * Enforces boundaries so the map cannot be panned completely off screen.
     * Guarantees at least a minimum overlap remains visible within the viewport.
     */
    fun coerceOffset(targetOffset: Offset, currentScale: Float = scale): Offset {
        val cw = containerSize.width.toFloat()
        val ch = containerSize.height.toFloat()
        if (cw <= 0f || ch <= 0f) return targetOffset

        val bs = baseScale
        val bo = baseOffset
        val mapWidthOnScreen = viewBoxWidth * bs * currentScale
        val mapHeightOnScreen = viewBoxHeight * bs * currentScale

        val minOverlapX = minOf(cw * 0.25f, 100f)
        val minOverlapY = minOf(ch * 0.25f, 80f)

        val minX = minOverlapX - mapWidthOnScreen - (bo.x * currentScale)
        val maxX = cw - minOverlapX - (bo.x * currentScale)

        val minY = minOverlapY - mapHeightOnScreen - (bo.y * currentScale)
        val maxY = ch - minOverlapY - (bo.y * currentScale)

        val clampedX = if (minX <= maxX) targetOffset.x.coerceIn(minX, maxX) else (cw - mapWidthOnScreen) / 2f
        val clampedY = if (minY <= maxY) targetOffset.y.coerceIn(minY, maxY) else (ch - mapHeightOnScreen) / 2f

        return Offset(clampedX, clampedY)
    }

    /**
     * Handles pan drag gestures.
     */
    fun onPan(delta: Offset) {
        offset = coerceOffset(offset + delta, scale)
    }

    /**
     * Handles pinch zoom gestures around a focal center point.
     */
    fun onZoom(zoomMultiplier: Float, focalPoint: Offset) {
        val oldScale = scale
        val newScale = (oldScale * zoomMultiplier).coerceIn(minScale, maxScale)
        if (newScale != oldScale) {
            val newOffset = focalPoint - (focalPoint - offset) * (newScale / oldScale)
            scale = newScale
            offset = coerceOffset(newOffset, newScale)
        }
    }

    /**
     * Handles double-tap zoom: toggles between 1.0x and 2.8x centered around the tap.
     */
    fun onDoubleTap(tapPoint: Offset) {
        val targetScale = if (scale > 1.6f) 1.0f else 2.8f
        val targetOffset = if (targetScale == 1.0f) {
            Offset.Zero
        } else {
            val newOffset = tapPoint - (tapPoint - offset) * (targetScale / scale)
            coerceOffset(newOffset, targetScale)
        }
        animateTo(targetScale, targetOffset)
    }

    /**
     * Smoothly centers the map on a given province, positioning the province slightly above
     * the center of the screen to leave space for a bottom detail sheet.
     */
    fun centerOnProvince(
        geometry: ProvinceGeometry,
        bottomPanelHeightPx: Float = 220f,
        targetZoom: Float = 2.4f
    ) {
        val cw = containerSize.width.toFloat()
        val ch = containerSize.height.toFloat()
        if (cw <= 0f || ch <= 0f) return

        val chosenScale = if (scale < 1.8f) targetZoom.coerceIn(minScale, maxScale) else scale
        val bs = baseScale
        val bo = baseOffset

        // Target screen position: horizontally centered, vertically in top 40% (above bottom panel)
        val targetScreenX = cw / 2f
        val targetScreenY = ((ch - bottomPanelHeightPx).coerceAtLeast(ch * 0.4f)) / 2f

        // screen = (map * bs + bo) * scale + offset
        // => offset = targetScreen - (map * bs + bo) * scale
        val calculatedOffsetX = targetScreenX - (geometry.centroid.x * bs + bo.x) * chosenScale
        val calculatedOffsetY = targetScreenY - (geometry.centroid.y * bs + bo.y) * chosenScale
        val targetOffset = coerceOffset(Offset(calculatedOffsetX, calculatedOffsetY), chosenScale)

        animateTo(chosenScale, targetOffset)
    }

    /**
     * Resets the map view back to 1.0x scale and centered offset.
     */
    fun resetView() {
        animateTo(1.0f, Offset.Zero)
    }

    /**
     * Animates scale and offset smoothly.
     */
    fun animateTo(targetScale: Float, targetOffset: Offset, durationMs: Int = 360) {
        animationJob?.cancel()
        animationJob = coroutineScope.launch {
            val scaleAnim = Animatable(scale)
            val offsetAnim = Animatable(offset, Offset.VectorConverter)

            launch {
                scaleAnim.animateTo(
                    targetValue = targetScale,
                    animationSpec = tween(durationMillis = durationMs)
                ) {
                    scale = this.value
                }
            }

            launch {
                offsetAnim.animateTo(
                    targetValue = targetOffset,
                    animationSpec = tween(durationMillis = durationMs)
                ) {
                    offset = this.value
                }
            }
        }
    }
}

/**
 * Creates and remembers a [TurkeyMapState].
 */
@Composable
fun rememberTurkeyMapState(
    initialSelectedPlate: Int? = null,
    viewBoxWidth: Float = 1005f,
    viewBoxHeight: Float = 490f,
    minScale: Float = 1.0f,
    maxScale: Float = 8.0f
): TurkeyMapState {
    val scope = rememberCoroutineScope()
    return remember {
        TurkeyMapState(
            coroutineScope = scope,
            initialSelectedPlate = initialSelectedPlate,
            viewBoxWidth = viewBoxWidth,
            viewBoxHeight = viewBoxHeight,
            minScale = minScale,
            maxScale = maxScale
        )
    }
}
