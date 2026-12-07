package com.alexlive.studio

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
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
    onLayerChanged: ((SceneLayerV3) -> Unit)? = null
) {
    val context = LocalContext.current
    BoxWithConstraints(modifier.background(Color(document.background))) {
        val aspect = when (document.aspect) {
            "9:16" -> 9f / 16f
            "1:1" -> 1f
            else -> 16f / 9f
        }
        val availableAspect = if (maxHeight.value > 0f) maxWidth.value / maxHeight.value else aspect
        val canvasWidth = if (availableAspect > aspect) maxHeight * aspect else maxWidth
        val canvasHeight = if (availableAspect > aspect) maxHeight else maxWidth / aspect
        Box(
            Modifier.width(canvasWidth).height(canvasHeight).align(Alignment.Center)
                .background(Color(document.background), RoundedCornerShape(6.dp))
        ) {
            document.layers.filter { it.visible }.forEach { layer ->
                val bitmap by produceState<Bitmap?>(null, layer.uri, layer.type) {
                    value = if ((layer.type == "Image" || layer.type == "GIF") && layer.uri != null) {
                        withContext(Dispatchers.IO) {
                            runCatching {
                                context.contentResolver.openInputStream(Uri.parse(layer.uri))?.use { BitmapFactory.decodeStream(it) }
                            }.getOrNull()
                        }
                    } else null
                }
                val layerWidth = (canvasWidth * layer.width * zoom).coerceAtLeast(8.dp)
                val layerHeight = (canvasHeight * layer.height * zoom).coerceAtLeast(8.dp)
                Box(
                    Modifier.offset {
                        IntOffset((canvasWidth.toPx() * layer.x).roundToInt(), (canvasHeight.toPx() * layer.y).roundToInt())
                    }.width(layerWidth).height(layerHeight)
                        .graphicsLayer { rotationZ = layer.rotation }
                        .alpha(layer.opacity)
                        .border(if (layer.id == selectedLayerId && onLayerChanged != null) 2.dp else 1.dp,
                            if (layer.id == selectedLayerId && onLayerChanged != null) Color(0xFF853BFF) else Color(0xFFAAA3BD).copy(alpha = .35f))
                        .pointerInput(layer.id, layer.x, layer.y, onLayerChanged) {
                            if (onLayerChanged != null && !layer.locked) {
                                var dx = 0f
                                var dy = 0f
                                detectDragGestures(
                                    onDragStart = { onLayerSelected(layer.id) },
                                    onDragEnd = {
                                        val w = canvasWidth.toPx().coerceAtLeast(1f)
                                        val h = canvasHeight.toPx().coerceAtLeast(1f)
                                        onLayerChanged(layer.copy(
                                            x = (layer.x + dx / w).coerceIn(0f, (1f - layer.width).coerceAtLeast(0f)),
                                            y = (layer.y + dy / h).coerceIn(0f, (1f - layer.height).coerceAtLeast(0f))
                                        ))
                                    },
                                    onDrag = { change, drag ->
                                        change.consume()
                                        dx += drag.x
                                        dy += drag.y
                                    }
                                )
                            }
                        }
                        .clickable { onLayerSelected(layer.id) },
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        bitmap != null -> Image(bitmap!!.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
                        layer.type == "Text" -> Text(layer.text, color = Color(0xFFF4F0FF), fontSize = 18.sp)
                        layer.type == "Image" || layer.type == "GIF" -> Text("MISSING IMAGE", color = Color(0xFFFF8A80), fontSize = 9.sp)
                        else -> Text(layer.name, color = Color(0xFFF4F0FF), fontSize = 10.sp)
                    }
                    if (layer.id == selectedLayerId && onLayerChanged != null && !layer.locked) {
                        Box(
                            Modifier.align(Alignment.BottomEnd).size(14.dp)
                                .background(Color(0xFFB36BFF), RoundedCornerShape(3.dp))
                                .pointerInput(layer.id, layer.width, layer.height) {
                                    var dx = 0f
                                    var dy = 0f
                                    detectDragGestures(
                                        onDrag = { change, drag -> change.consume(); dx += drag.x; dy += drag.y },
                                        onDragEnd = {
                                            val w = canvasWidth.toPx().coerceAtLeast(1f)
                                            val h = canvasHeight.toPx().coerceAtLeast(1f)
                                            onLayerChanged(layer.copy(
                                                width = (layer.width + dx / w).coerceIn(.05f, (1f - layer.x).coerceAtLeast(.05f)),
                                                height = (layer.height + dy / h).coerceIn(.05f, (1f - layer.y).coerceAtLeast(.05f))
                                            ))
                                        }
                                    )
                                }
                        )
                    }
                }
            }
        }
    }
}
