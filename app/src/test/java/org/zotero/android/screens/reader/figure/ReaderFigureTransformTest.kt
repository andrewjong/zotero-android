package org.zotero.android.screens.reader.figure

import org.amshove.kluent.shouldBeEqualTo
import org.junit.Test

class ReaderFigureTransformTest {
    // A 2000x1000 image is fitted to 1000x500 in the middle of a 1000x2000 container
    private val bounds = ReaderFigureBounds(
        containerWidth = 1000f,
        containerHeight = 2000f,
        imageWidth = 2000f,
        imageHeight = 1000f,
    )

    private fun ReaderFigureTransform.zoomedAtCenter(zoom: Float): ReaderFigureTransform {
        return transformedBy(
            zoom = zoom,
            panX = 0f,
            panY = 0f,
            centroidX = 500f,
            centroidY = 1000f,
            bounds = bounds,
        )
    }

    private fun ReaderFigureTransform.pannedBy(x: Float, y: Float): ReaderFigureTransform {
        return transformedBy(
            zoom = 1f,
            panX = x,
            panY = y,
            centroidX = 500f,
            centroidY = 1000f,
            bounds = bounds,
        )
    }

    @Test
    fun `scale does not go below 1`() {
        val result = ReaderFigureTransform().zoomedAtCenter(0.5f)
        result shouldBeEqualTo ReaderFigureTransform()
    }

    @Test
    fun `scale does not go above 8`() {
        val result = ReaderFigureTransform().zoomedAtCenter(4f).zoomedAtCenter(4f)
        result.scale shouldBeEqualTo 8f
    }

    @Test
    fun `fitted image can not be panned`() {
        val result = ReaderFigureTransform().pannedBy(x = 300f, y = -300f)
        result shouldBeEqualTo ReaderFigureTransform()
    }

    @Test
    fun `pan stops at the image edges`() {
        // Zoomed 2x the image is 2000x1000, 500 wider than the container on each side
        val zoomed = ReaderFigureTransform().zoomedAtCenter(2f)
        zoomed.pannedBy(x = 300f, y = 0f).offsetX shouldBeEqualTo 300f
        zoomed.pannedBy(x = 900f, y = 0f).offsetX shouldBeEqualTo 500f
        zoomed.pannedBy(x = -900f, y = 0f).offsetX shouldBeEqualTo -500f
    }

    @Test
    fun `image is not panned along a side it does not fill`() {
        // Zoomed 2x the image is 1000 high in a container that is 2000 high
        val result = ReaderFigureTransform().zoomedAtCenter(2f).pannedBy(x = 0f, y = 400f)
        result.offsetY shouldBeEqualTo 0f
    }

    @Test
    fun `zoom keeps the point under the fingers in place`() {
        val result = ReaderFigureTransform().transformedBy(
            zoom = 2f,
            panX = 0f,
            panY = 0f,
            centroidX = 700f,
            centroidY = 1000f,
            bounds = bounds,
        )
        // The point 200 right of the center moves to 400, the offset brings it back
        result shouldBeEqualTo ReaderFigureTransform(scale = 2f, offsetX = -200f, offsetY = 0f)
    }

    @Test
    fun `zoom at an edge keeps the image within its edges`() {
        val result = ReaderFigureTransform().transformedBy(
            zoom = 8f,
            panX = 0f,
            panY = 0f,
            centroidX = 0f,
            centroidY = 1000f,
            bounds = bounds,
        )
        // The image is 8000 wide, so 3500 is the furthest it can move
        result.offsetX shouldBeEqualTo 3500f
    }

    @Test
    fun `double tap zooms in at the tapped point`() {
        val result = ReaderFigureTransform().doubleTappedAt(x = 700f, y = 1000f, bounds = bounds)
        result shouldBeEqualTo ReaderFigureTransform(scale = 2.5f, offsetX = -300f, offsetY = 0f)
    }

    @Test
    fun `double tap on a zoomed image resets it`() {
        val zoomed = ReaderFigureTransform().zoomedAtCenter(3f).pannedBy(x = 100f, y = 50f)
        val result = zoomed.doubleTappedAt(x = 100f, y = 100f, bounds = bounds)
        result shouldBeEqualTo ReaderFigureTransform()
    }

    @Test
    fun `pan is limited again when the container is resized`() {
        // Zoomed 2.5x in a 1872x1404 container the image is 4680x2340, panned to its corner
        val panned = ReaderFigureTransform(scale = 2.5f, offsetX = 1404f, offsetY = 468f)
        // Rotated to 1404x1872 the image is 3510x1755, which no longer fills the height
        val result = panned.clampedTo(
            ReaderFigureBounds(
                containerWidth = 1404f,
                containerHeight = 1872f,
                imageWidth = 2000f,
                imageHeight = 1000f,
            )
        )
        result shouldBeEqualTo ReaderFigureTransform(scale = 2.5f, offsetX = 1053f, offsetY = 0f)
    }
}
