package com.chocho.studio.ui.canvas

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.chocho.studio.model.BubbleItem
import com.chocho.studio.render.BubbleRenderer
import com.chocho.studio.viewmodel.StudioUiState
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Pure interactive stage canvas (recorded inside LayerBackdrop; contains NO drawBackdrop calls
 * so Backdrop's RenderNode never recurses into itself).
 */
@Composable
fun StageCanvas(
    state: StudioUiState,
    isDark: Boolean,
    onSelectBubble: (String?) -> Unit,
    onDoubleTapBubble: (String) -> Unit,
    onDragBubble: (String, Float, Float) -> Unit,
    onTransformBubble: (String, Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val aspectRatio = state.aspect.width.toFloat() / state.aspect.height.toFloat()
    var isDragging by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        val stageShape = RoundedCornerShape(28.dp)

        Box(
            modifier = Modifier
                .padding(horizontal = 14.dp, vertical = 6.dp)
                .aspectRatio(aspectRatio, matchHeightConstraintsFirst = maxWidth / maxHeight > aspectRatio)
                .shadow(
                    elevation = 18.dp,
                    shape = stageShape,
                    ambientColor = Color.Black.copy(alpha = 0.25f),
                    spotColor = Color.Black.copy(alpha = 0.20f)
                )
                .clip(stageShape)
                .border(
                    width = 1.5.dp,
                    color = if (isDark) Color.White.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.90f),
                    shape = stageShape
                )
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(state.bubbles, state.aspect, state.isPlaying) {
                        if (state.isPlaying) return@pointerInput
                        detectTapGestures(
                            onTap = { tapOffset ->
                                isDragging = false
                                val hit = hitTestBubble(
                                    tapOffset,
                                    size.width.toFloat(),
                                    size.height.toFloat(),
                                    state.aspect.width.toFloat(),
                                    state.aspect.height.toFloat(),
                                    state.bubbles
                                )
                                onSelectBubble(hit?.id)
                            },
                            onDoubleTap = { tapOffset ->
                                isDragging = false
                                val hit = hitTestBubble(
                                    tapOffset,
                                    size.width.toFloat(),
                                    size.height.toFloat(),
                                    state.aspect.width.toFloat(),
                                    state.aspect.height.toFloat(),
                                    state.bubbles
                                )
                                if (hit != null) {
                                    onSelectBubble(hit.id)
                                    onDoubleTapBubble(hit.id)
                                }
                            }
                        )
                    }
                    .pointerInput(state.selectedId, state.aspect, state.isPlaying) {
                        if (state.isPlaying) return@pointerInput
                        detectTransformGestures { _, pan, zoom, rotation ->
                            val id = state.selectedId ?: return@detectTransformGestures
                            isDragging = true
                            val sx = state.aspect.width.toFloat() / size.width.toFloat().coerceAtLeast(1f)
                            val sy = state.aspect.height.toFloat() / size.height.toFloat().coerceAtLeast(1f)
                            if (pan != Offset.Zero) {
                                onDragBubble(id, pan.x * sx, pan.y * sy)
                            }
                            if (abs(zoom - 1f) > 0.002f || abs(rotation) > 0.1f) {
                                onTransformBubble(id, zoom, rotation)
                            }
                        }
                    }
            ) {
                val sx = size.width / state.aspect.width.toFloat()
                val sy = size.height / state.aspect.height.toFloat()
                val sel = state.selectedBubble
                val snapX = isDragging && sel != null && abs(sel.x - state.aspect.width / 2f) < 1f
                val snapY = isDragging && sel != null && abs(sel.y - state.aspect.height / 2f) < 1f

                drawIntoCanvas { composeCanvas ->
                    val nc = composeCanvas.nativeCanvas
                    nc.save()
                    nc.scale(sx, sy)
                    BubbleRenderer.renderScene(
                        canvas = nc,
                        aspect = state.aspect,
                        photo = state.photo,
                        photoFilter = state.photoFilter,
                        backdropPreset = state.backdropPreset,
                        bubbles = state.bubbles,
                        sound = state.sound,
                        anim = state.anim,
                        timeSec = if (state.isPlaying) state.playbackTimeSec else null,
                        selectedBubbleId = if (state.isPlaying) null else state.selectedId,
                        showSnapX = snapX,
                        showSnapY = snapY
                    )
                    nc.restore()
                }
            }
        }
    }
}

private fun hitTestBubble(
    tap: Offset,
    viewW: Float,
    viewH: Float,
    logicW: Float,
    logicH: Float,
    bubbles: List<BubbleItem>
): BubbleItem? {
    if (viewW <= 0f || viewH <= 0f) return null
    val lx = tap.x * (logicW / viewW)
    val ly = tap.y * (logicH / viewH)
    for (i in bubbles.indices.reversed()) {
        val b = bubbles[i]
        val dx = lx - b.x
        val dy = ly - b.y
        val rad = -Math.toRadians(b.rotation.toDouble())
        val rx = (dx * cos(rad) - dy * sin(rad)).toFloat()
        val ry = (dx * sin(rad) + dy * cos(rad)).toFloat()
        val halfW = BubbleRenderer.BASE_W * b.scale * 0.52f
        val halfH = BubbleRenderer.BASE_H * b.scale * 0.52f
        if (abs(rx) <= halfW && abs(ry) <= halfH) {
            return b
        }
    }
    return null
}
