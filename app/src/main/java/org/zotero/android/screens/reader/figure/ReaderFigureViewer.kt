package org.zotero.android.screens.reader.figure

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import org.zotero.android.screens.reader.ReaderViewModel
import org.zotero.android.screens.reader.ReaderViewState

// Shown without a transition or a dialog window, both make an e-ink screen flash
@Composable
internal fun ReaderFigureViewer(
    viewState: ReaderViewState,
    viewModel: ReaderViewModel
) {
    val args = viewState.figureViewerArgs ?: return
    BackHandler(onBack = {
        viewModel.closeFigureViewer()
    })
    val image = remember(args) { args.bitmap.asImageBitmap() }
    var transform by remember(args) { mutableStateOf(ReaderFigureTransform()) }
    Box(
        modifier = Modifier
            .fillMaxSize()
            // The figure is a page render, which is on white in any theme
            .background(Color.White)
            .pointerInput(Unit) {
                detectTapGestures {
                    //Prevent tap to be propagated to composables behind this screen.
                }
            }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.systemBars)
                .clipToBounds()
                .onSizeChanged { size ->
                    // The pan was limited for the previous size, which a rotation changes
                    transform = transform.clampedTo(figureBounds(size, image))
                }
                .pointerInput(args) {
                    detectTapGestures(
                        onDoubleTap = { position ->
                            transform = transform.doubleTappedAt(
                                x = position.x,
                                y = position.y,
                                bounds = figureBounds(size, image),
                            )
                        },
                        onTap = {
                            viewModel.closeFigureViewer()
                        },
                    )
                }
                .pointerInput(args) {
                    detectTransformGestures { centroid, pan, zoom, _ ->
                        transform = transform.transformedBy(
                            zoom = zoom,
                            panX = pan.x,
                            panY = pan.y,
                            centroidX = centroid.x,
                            centroidY = centroid.y,
                            bounds = figureBounds(size, image),
                        )
                    }
                }
        ) {
            Image(
                bitmap = image,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = transform.scale
                        scaleY = transform.scale
                        translationX = transform.offsetX
                        translationY = transform.offsetY
                    }
            )
        }
    }
}

private fun figureBounds(size: IntSize, image: ImageBitmap): ReaderFigureBounds {
    return ReaderFigureBounds(
        containerWidth = size.width.toFloat(),
        containerHeight = size.height.toFloat(),
        imageWidth = image.width.toFloat(),
        imageHeight = image.height.toFloat(),
    )
}
