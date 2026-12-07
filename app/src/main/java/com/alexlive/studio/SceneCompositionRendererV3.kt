package com.alexlive.studio

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

@Composable
internal fun SceneCompositionRendererV3(
    document: SceneDocV3,
    modifier: Modifier = Modifier,
    selectedLayerId: String = "",
    zoom: Float = 1f,
    onLayerSelected: (String) -> Unit = {},
    onLayerPreview: ((SceneLayerV3) -> Unit)? = null,
    onLayerGestureFinished: ((SceneLayerV3, SceneLayerV3) -> Unit)? = null,
    timelinePositionMs: Long = 0L,
    isPlaying: Boolean = false,
    seekToken: Long = 0L
) {
    val context = LocalContext.current
    BoxWithConstraints(modifier.background(Color(document.background))) {
        val aspect = when (document.aspect) { "9:16" -> 9f/16f; "1:1" -> 1f; else -> 16f/9f }
        val availableAspect = if (maxHeight.value > 0f) maxWidth.value/maxHeight.value else aspect
        val canvasWidth = if (availableAspect > aspect) maxHeight*aspect else maxWidth
        val canvasHeight = if (availableAspect > aspect) maxHeight else maxWidth/aspect
        val density = androidx.compose.ui.platform.LocalDensity.current
        val canvasWidthPx = with(density) { canvasWidth.toPx() }
        val canvasHeightPx = with(density) { canvasHeight.toPx() }
        Box(Modifier.width(canvasWidth).height(canvasHeight).align(Alignment.Center)
            .graphicsLayer { scaleX = zoom; scaleY = zoom }
            .background(Color(document.background), RoundedCornerShape(6.dp))) {
            document.layers.filter { it.visible || it.type == "Audio" }.forEach { sourceLayer ->
                val layer = sourceLayer
                var liveX by remember(layer.id) { mutableFloatStateOf(layer.x) }
                var liveY by remember(layer.id) { mutableFloatStateOf(layer.y) }
                var liveW by remember(layer.id) { mutableFloatStateOf(layer.width) }
                var liveH by remember(layer.id) { mutableFloatStateOf(layer.height) }
                var liveRotation by remember(layer.id) { mutableFloatStateOf(layer.rotation) }
                var gestureActive by remember(layer.id) { mutableStateOf(false) }
                LaunchedEffect(layer.x, layer.y, layer.width, layer.height, layer.rotation) {
                    if (!gestureActive) {
                        liveX=layer.x; liveY=layer.y; liveW=layer.width; liveH=layer.height; liveRotation=layer.rotation
                    }
                }
                val latestPreview by rememberUpdatedState(onLayerPreview)
                val latestCommit by rememberUpdatedState(onLayerGestureFinished)
                val bitmap by produceState<Bitmap?>(null, layer.uri, layer.type) {
                    value = if ((layer.type=="Image" || layer.type=="GIF") && layer.uri!=null) {
                        withContext(Dispatchers.IO) { runCatching {
                            context.contentResolver.openInputStream(Uri.parse(layer.uri))?.use { BitmapFactory.decodeStream(it) }
                        }.getOrNull() }
                    } else null
                }
                val selected = layer.id == selectedLayerId && onLayerGestureFinished != null
                Box(
                    Modifier.offset { IntOffset((canvasWidthPx*liveX).roundToInt(),(canvasHeightPx*liveY).roundToInt()) }
                        .width((canvasWidth*liveW).coerceAtLeast(8.dp))
                        .height((canvasHeight*liveH).coerceAtLeast(8.dp))
                        .graphicsLayer { rotationZ=liveRotation }
                        .alpha(if (layer.visible) layer.opacity else 0f)
                        .border(if(selected)2.dp else 1.dp,if(selected)Color(0xFF853BFF) else Color(0xFFAAA3BD).copy(alpha=.35f))
                        .pointerInput(layer.id,canvasWidthPx,canvasHeightPx,layer.locked) {
                            if (!layer.locked && latestCommit != null) {
                                detectDragGestures(
                                    onDragStart = { onLayerSelected(layer.id); gestureActive=true },
                                    onDragEnd = {
                                        gestureActive=false
                                        val finalLayer=layer.copy(x=liveX,y=liveY)
                                        latestCommit?.invoke(layer,finalLayer)
                                    },
                                    onDragCancel = { gestureActive=false; liveX=layer.x; liveY=layer.y; latestPreview?.invoke(layer) },
                                    onDrag = { change,drag ->
                                        change.consume()
                                        // Deltas are local to the composition canvas; the object keeps its original finger offset.
                                        liveX=(liveX+drag.x/canvasWidthPx.coerceAtLeast(1f)).coerceIn(0f,(1f-liveW).coerceAtLeast(0f))
                                        liveY=(liveY+drag.y/canvasHeightPx.coerceAtLeast(1f)).coerceIn(0f,(1f-liveH).coerceAtLeast(0f))
                                        latestPreview?.invoke(layer.copy(x=liveX,y=liveY))
                                    }
                                )
                            }
                        },
                    contentAlignment=Alignment.Center
                ) {
                    when {
                        layer.type == "Video" && layer.uri != null -> Media3ScenePlayerV3(
                            uri=layer.uri, type=layer.type, modifier=Modifier.fillMaxSize(),
                            startMs=layer.startMs, durationMs=layer.durationMs, sourceStartMs=layer.sourceStartMs,
                            timelinePositionMs=timelinePositionMs, isPlaying=isPlaying, seekToken=seekToken
                        )
                        layer.type == "Audio" && layer.uri != null -> Media3ScenePlayerV3(
                            uri=layer.uri, type=layer.type, modifier=Modifier.size(1.dp),
                            startMs=layer.startMs, durationMs=layer.durationMs, sourceStartMs=layer.sourceStartMs,
                            timelinePositionMs=timelinePositionMs, isPlaying=isPlaying, seekToken=seekToken
                        )
                        bitmap!=null -> Image(bitmap!!.asImageBitmap(),null,Modifier.fillMaxSize(),contentScale=ContentScale.Fit)
                        layer.type=="Text" -> Text(layer.text,color=Color(0xFFF4F0FF),fontSize=18.sp)
                        layer.type=="Image" || layer.type=="GIF" -> Text("MISSING IMAGE",color=Color(0xFFFF8A80),fontSize=9.sp)
                        else -> Text(layer.name,color=Color(0xFFF4F0FF),fontSize=10.sp)
                    }
                    if(selected && !layer.locked) {
                        fun previewTransform() = latestPreview?.invoke(layer.copy(x=liveX,y=liveY,width=liveW,height=liveH,rotation=liveRotation))
                        fun finishTransform() {
                            gestureActive=false
                            latestCommit?.invoke(layer,layer.copy(x=liveX,y=liveY,width=liveW,height=liveH,rotation=liveRotation))
                        }
                        SceneResizeHandleV3(Modifier.align(Alignment.TopStart),onStart={onLayerSelected(layer.id);gestureActive=true},onDelta={dx,dy->
                            val nx=(liveX+dx/canvasWidthPx.coerceAtLeast(1f)).coerceIn(0f,1f-liveW-.04f)
                            val ny=(liveY+dy/canvasHeightPx.coerceAtLeast(1f)).coerceIn(0f,1f-liveH-.04f)
                            liveW=(liveW-dx/canvasWidthPx.coerceAtLeast(1f)).coerceIn(.04f,1f-nx)
                            liveH=(liveH-dy/canvasHeightPx.coerceAtLeast(1f)).coerceIn(.04f,1f-ny)
                            liveX=nx;liveY=ny;previewTransform()
                        },onEnd={finishTransform()})
                        SceneResizeHandleV3(Modifier.align(Alignment.TopEnd),onStart={onLayerSelected(layer.id);gestureActive=true},onDelta={dx,dy->
                            liveW=(liveW+dx/canvasWidthPx.coerceAtLeast(1f)).coerceIn(.04f,1f-liveX)
                            val ny=(liveY+dy/canvasHeightPx.coerceAtLeast(1f)).coerceIn(0f,1f-liveH-.04f)
                            liveH=(liveH-dy/canvasHeightPx.coerceAtLeast(1f)).coerceIn(.04f,1f-ny)
                            liveY=ny;previewTransform()
                        },onEnd={finishTransform()})
                        SceneResizeHandleV3(Modifier.align(Alignment.BottomStart),onStart={onLayerSelected(layer.id);gestureActive=true},onDelta={dx,dy->
                            val nx=(liveX+dx/canvasWidthPx.coerceAtLeast(1f)).coerceIn(0f,1f-liveW-.04f)
                            liveW=(liveW-dx/canvasWidthPx.coerceAtLeast(1f)).coerceIn(.04f,1f-nx)
                            liveH=(liveH+dy/canvasHeightPx.coerceAtLeast(1f)).coerceIn(.04f,1f-liveY)
                            liveX=nx;previewTransform()
                        },onEnd={finishTransform()})
                        SceneResizeHandleV3(Modifier.align(Alignment.BottomEnd),onStart={onLayerSelected(layer.id);gestureActive=true},onDelta={dx,dy->
                            liveW=(liveW+dx/canvasWidthPx.coerceAtLeast(1f)).coerceIn(.04f,1f-liveX)
                            liveH=(liveH+dy/canvasHeightPx.coerceAtLeast(1f)).coerceIn(.04f,1f-liveY)
                            previewTransform()
                        },onEnd={finishTransform()})
                        Box(Modifier.align(Alignment.TopCenter).offset(y=(-22).dp).size(30.dp).pointerInput(layer.id,canvasWidthPx,canvasHeightPx) {
                            var accumulated=0f
                            detectDragGestures(
                                onDragStart={onLayerSelected(layer.id);gestureActive=true;accumulated=0f},
                                onDragEnd={finishTransform()},
                                onDragCancel={gestureActive=false;liveRotation=layer.rotation;latestPreview?.invoke(layer)},
                                onDrag={change,drag->
                                    change.consume();accumulated+=drag.x-drag.y
                                    liveRotation+=accumulated*.35f
                                    accumulated=0f
                                    previewTransform()
                                }
                            )
                        },contentAlignment=Alignment.Center) {
                            Box(Modifier.size(12.dp).background(Color(0xFFB36BFF),CircleShape).border(1.dp,Color.White,CircleShape))
                        }
                    }
                }
            }
        }
    }
}


@Composable
private fun SceneResizeHandleV3(
    modifier: Modifier,
    onStart: () -> Unit,
    onDelta: (Float, Float) -> Unit,
    onEnd: () -> Unit
) {
    val start by rememberUpdatedState(onStart)
    val delta by rememberUpdatedState(onDelta)
    val end by rememberUpdatedState(onEnd)
    Box(
        modifier.size(30.dp).pointerInput(Unit) {
            detectDragGestures(
                onDragStart = { start() },
                onDragEnd = { end() },
                onDrag = { change, drag -> change.consume(); delta(drag.x, drag.y) }
            )
        },
        contentAlignment = Alignment.Center
    ) {
        Box(Modifier.size(12.dp).background(Color(0xFFB36BFF),RoundedCornerShape(3.dp)).border(1.dp,Color.White,RoundedCornerShape(3.dp)))
    }
}
