package org.zotero.android.screens.reader.figure

import kotlin.math.min

internal const val FIGURE_MIN_SCALE = 1f
internal const val FIGURE_MAX_SCALE = 8f
internal const val FIGURE_DOUBLE_TAP_SCALE = 2.5f

// Sizes in pixels of the area the figure is shown in and of the figure's image
internal data class ReaderFigureBounds(
    val containerWidth: Float,
    val containerHeight: Float,
    val imageWidth: Float,
    val imageHeight: Float,
)

// Zoom and pan of an image that's fitted into its container and scaled around the container's center
internal data class ReaderFigureTransform(
    val scale: Float = FIGURE_MIN_SCALE,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
) {
    // The centroid is in container coordinates, the point of the image under it stays in place
    fun transformedBy(
        zoom: Float,
        panX: Float,
        panY: Float,
        centroidX: Float,
        centroidY: Float,
        bounds: ReaderFigureBounds,
    ): ReaderFigureTransform {
        val newScale = (scale * zoom).coerceIn(FIGURE_MIN_SCALE, FIGURE_MAX_SCALE)
        val scaleChange = newScale / scale
        val centroidFromCenterX = centroidX - bounds.containerWidth / 2f
        val centroidFromCenterY = centroidY - bounds.containerHeight / 2f
        return ReaderFigureTransform(
            scale = newScale,
            offsetX = (offsetX - centroidFromCenterX) * scaleChange + centroidFromCenterX + panX,
            offsetY = (offsetY - centroidFromCenterY) * scaleChange + centroidFromCenterY + panY,
        ).clampedTo(bounds)
    }

    fun doubleTappedAt(x: Float, y: Float, bounds: ReaderFigureBounds): ReaderFigureTransform {
        if (scale > FIGURE_MIN_SCALE) {
            return ReaderFigureTransform()
        }
        return transformedBy(
            zoom = FIGURE_DOUBLE_TAP_SCALE / scale,
            panX = 0f,
            panY = 0f,
            centroidX = x,
            centroidY = y,
            bounds = bounds,
        )
    }

    // The image can't be moved further than its own edges, and not at all along a side it doesn't fill
    fun clampedTo(bounds: ReaderFigureBounds): ReaderFigureTransform {
        val fitScale = min(
            bounds.containerWidth / bounds.imageWidth,
            bounds.containerHeight / bounds.imageHeight
        )
        return copy(
            offsetX = clampOffset(offsetX, bounds.imageWidth * fitScale * scale, bounds.containerWidth),
            offsetY = clampOffset(offsetY, bounds.imageHeight * fitScale * scale, bounds.containerHeight),
        )
    }

    private fun clampOffset(offset: Float, scaledImageSize: Float, containerSize: Float): Float {
        val maxOffset = (scaledImageSize - containerSize) / 2f
        return if (maxOffset > 0f) offset.coerceIn(-maxOffset, maxOffset) else 0f
    }
}
