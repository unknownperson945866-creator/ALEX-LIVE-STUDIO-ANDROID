package com.alexlive.studio

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private data class CanvasLayer(
    val id: Int,
    val name: String,
    val kind: String,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val visible: Boolean = true
)

@Composable
internal fun StudioWorkspacePage(
    isCapturing: Boolean,
    captureMessage: String,
    onStartCapture: () -> Unit,
    onStopCapture: () -> Unit,
    onOpenScenes: () -> Unit
) {
    var activeScene by remember { mutableStateOf("Main Gameplay") }
    var showSources by remember { mutableStateOf(true) }
    PageFrame("Studio", "Live production workspace • tablet layout") {
        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF050609)), shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("PROGRAM PREVIEW", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Text(if (isCapturing) "SCREEN SHARING" else "PREVIEW", color = if (isCapturing) Green else TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
                BoxWithConstraints(
                    Modifier.fillMaxWidth().height(235.dp).background(Color(0xFF101722), RoundedCornerShape(12.dp))
                ) {
                    Box(Modifier.fillMaxWidth().height(235.dp).background(Color(0xFF111827))) {
                        Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("ALEX LIVE STUDIO", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Black)
                            Text(if (isCapturing) "Android display permission granted" else "Preview canvas • waiting for source frames", color = TextMuted, fontSize = 10.sp)
                        }
                        Box(Modifier.align(Alignment.BottomStart).padding(10.dp).background(Color(0xCC090B10), RoundedCornerShape(6.dp)).padding(horizontal = 8.dp, vertical = 5.dp)) {
                            Text(activeScene.uppercase(), color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Text(captureMessage, color = TextMuted, fontSize = 11.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = if (isCapturing) onStopCapture else onStartCapture,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = Accent)
                    ) { Text(if (isCapturing) "Stop capture" else "Start screen capture", fontSize = 12.sp) }
                    OutlinedButton(onClick = onOpenScenes, modifier = Modifier.weight(1f)) { Text("Edit scenes", fontSize = 12.sp) }
                }
            }
        }
        Text("SCENES", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            listOf("Starting Soon", "Main Gameplay", "BRB", "Ending").forEach { scene ->
                val selected = activeScene == scene
                Card(
                    modifier = Modifier.clickable { activeScene = scene },
                    colors = CardDefaults.cardColors(containerColor = if (selected) Color(0xFF54202A) else Panel),
                    shape = RoundedCornerShape(10.dp)
                ) { Text(scene, color = Color.White, fontSize = 10.sp, modifier = Modifier.padding(horizontal = 11.dp, vertical = 10.dp)) }
            }
        }
        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(14.dp)) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Sources", color = Color.White, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    Switch(checked = showSources, onCheckedChange = { showSources = it })
                }
                if (showSources) {
                    Text("Screen capture  •  Gameplay title  •  Camera", color = TextMuted, fontSize = 11.sp)
                    Text("Open Edit scenes to add, select and adjust layers on the visual canvas.", color = TextMuted, fontSize = 10.sp)
                }
            }
        }
        InfoCard("Preview status", "This is the interactive production layout. A live video preview will appear after the capture frames are connected to the renderer; this screen does not claim that encoding or streaming is active.")
    }
}

@Composable
internal fun VisualSceneEditorPage() {
    val context = androidx.compose.ui.platform.LocalContext.current
    var layers by remember(context) {
        mutableStateOf(loadSavedLayers(context))
    }
    var selectedId by remember { mutableStateOf(layers.firstOrNull()?.id ?: -1) }
    var nextId by remember { mutableStateOf((layers.maxOfOrNull { it.id } ?: 0) + 1) }
    var sceneName by remember { mutableStateOf(loadSavedSceneName(context)) }
    val selected = layers.firstOrNull { it.id == selectedId }

    LaunchedEffect(layers, sceneName) {
        saveSceneEditorState(context, sceneName, layers)
    }

    fun updateLayer(updated: CanvasLayer) {
        layers = layers.map { if (it.id == updated.id) updated else it }
    }

    PageFrame("Visual scene editor", "Select a layer, then adjust its position and size.") {
        OutlinedButton(onClick = { sceneName = if (sceneName == "Main Gameplay") "Starting Soon" else "Main Gameplay" }) {
            Text("Scene: $sceneName  •  Switch scene")
        }
        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF050609)), shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("CANVAS PREVIEW", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Text("16:9", color = Accent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
                BoxWithConstraints(
                    Modifier.fillMaxWidth().height(230.dp).background(Color(0xFF111827), RoundedCornerShape(10.dp))
                ) {
                    val canvasWidth = maxWidth
                    val canvasHeight = 230.dp
                    Box(Modifier.fillMaxSize()) {
                        layers.filter { it.visible }.forEach { layer ->
                            Box(
                                Modifier
                                    .offset(x = canvasWidth * layer.x, y = canvasHeight * layer.y)
                                    .width(canvasWidth * layer.width)
                                    .height(canvasHeight * layer.height)
                                    .background(
                                        if (layer.id == selectedId) Color(0xCCB52B3A) else Color(0xAA263449),
                                        RoundedCornerShape(7.dp)
                                    )
                                    .clickable { selectedId = layer.id }
                                    .padding(5.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(layer.name, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 2)
                            }
                        }
                    }
                }
                Text("Tap a layer in the canvas or select it from the layer list below.", color = TextMuted, fontSize = 10.sp)
            }
        }
        Text("ADD SOURCE", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("Screen", "Camera", "Image").forEach { kind ->
                Button(onClick = {
                    val id = nextId++
                    val layer = CanvasLayer(id, "$kind source", kind, 0.12f, 0.12f, 0.38f, 0.28f)
                    layers = layers + layer
                    selectedId = id
                }, colors = ButtonDefaults.buttonColors(containerColor = PanelAlt), contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 8.dp)) {
                    Text(kind, fontSize = 10.sp)
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("Text", "Browser").forEach { kind ->
                OutlinedButton(onClick = {
                    val id = nextId++
                    layers = layers + CanvasLayer(id, "$kind source", kind, 0.18f, 0.20f, 0.42f, 0.22f)
                    selectedId = id
                }) { Text(kind, fontSize = 10.sp) }
            }
        }
        Text("LAYERS", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        layers.forEach { layer ->
            Card(
                modifier = Modifier.fillMaxWidth().clickable { selectedId = layer.id },
                colors = CardDefaults.cardColors(containerColor = if (selectedId == layer.id) Color(0xFF34202A) else Panel),
                shape = RoundedCornerShape(11.dp)
            ) {
                Row(Modifier.fillMaxWidth().padding(11.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(layer.name, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                        Text(layer.kind, color = TextMuted, fontSize = 10.sp)
                    }
                    Switch(checked = layer.visible, onCheckedChange = { visible -> updateLayer(layer.copy(visible = visible)) })
                }
            }
        }
        if (selected != null) {
            Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(14.dp)) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("TRANSFORM • ${selected.name}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    TransformSlider("Horizontal position", selected.x) { updateLayer(selected.copy(x = it.coerceIn(0f, 1f - selected.width))) }
                    TransformSlider("Vertical position", selected.y) { updateLayer(selected.copy(y = it.coerceIn(0f, 1f - selected.height))) }
                    TransformSlider("Width", selected.width) { updateLayer(selected.copy(width = it.coerceIn(0.12f, 1f - selected.x))) }
                    TransformSlider("Height", selected.height) { updateLayer(selected.copy(height = it.coerceIn(0.10f, 1f - selected.y))) }
                    Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                        TextButton(onClick = {
                            layers = layers.filterNot { it.id == selected.id }
                            selectedId = layers.firstOrNull()?.id ?: -1
                        }) { Text("Remove layer", color = Accent) }
                    }
                }
            }
        }
        InfoCard("Scene saving", "Layer names, visibility, position, size and the selected scene name are saved on this device and restored when you reopen the editor. These are still layout definitions: live camera, browser, image and screen-frame rendering are not connected yet.")
    }
}

@Composable
private fun TransformSlider(label: String, value: Float, onValueChange: (Float) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, color = Color.White, fontSize = 11.sp, modifier = Modifier.weight(1f))
            Text("${(value * 100).toInt()}%", color = Accent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
        Slider(value = value.coerceIn(0f, 1f), onValueChange = onValueChange, valueRange = 0f..1f)
    }
}


private const val SCENE_EDITOR_PREFS = "alex_scene_editor"
private const val SCENE_LAYERS_KEY = "layers_json"
private const val SCENE_NAME_KEY = "scene_name"

private fun loadSavedSceneName(context: Context): String =
    context.getSharedPreferences(SCENE_EDITOR_PREFS, Context.MODE_PRIVATE)
        .getString(SCENE_NAME_KEY, "Main Gameplay") ?: "Main Gameplay"

private fun loadSavedLayers(context: Context): List<CanvasLayer> {
    val defaults = listOf(
        CanvasLayer(1, "Gameplay capture", "Screen", 0.04f, 0.06f, 0.92f, 0.78f),
        CanvasLayer(2, "Stream title", "Text", 0.08f, 0.72f, 0.50f, 0.16f),
        CanvasLayer(3, "Webcam frame", "Camera", 0.72f, 0.58f, 0.22f, 0.30f)
    )
    return try {
        val raw = context.getSharedPreferences(SCENE_EDITOR_PREFS, Context.MODE_PRIVATE)
            .getString(SCENE_LAYERS_KEY, null) ?: return defaults
        val array = JSONArray(raw)
        if (array.length() == 0) return defaults
        (0 until array.length()).map { index ->
            val item = array.getJSONObject(index)
            CanvasLayer(
                id = item.getInt("id"),
                name = item.getString("name"),
                kind = item.getString("kind"),
                x = item.getDouble("x").toFloat(),
                y = item.getDouble("y").toFloat(),
                width = item.getDouble("width").toFloat(),
                height = item.getDouble("height").toFloat(),
                visible = item.optBoolean("visible", true)
            )
        }
    } catch (_: Exception) {
        defaults
    }
}

private fun saveSceneEditorState(context: Context, sceneName: String, layers: List<CanvasLayer>) {
    val array = JSONArray()
    layers.forEach { layer ->
        array.put(JSONObject().apply {
            put("id", layer.id)
            put("name", layer.name)
            put("kind", layer.kind)
            put("x", layer.x.toDouble())
            put("y", layer.y.toDouble())
            put("width", layer.width.toDouble())
            put("height", layer.height.toDouble())
            put("visible", layer.visible)
        })
    }
    context.getSharedPreferences(SCENE_EDITOR_PREFS, Context.MODE_PRIVATE).edit()
        .putString(SCENE_NAME_KEY, sceneName)
        .putString(SCENE_LAYERS_KEY, array.toString())
        .apply()
}
