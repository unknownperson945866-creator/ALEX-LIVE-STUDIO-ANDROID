package com.alexlive.studio

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.view.TextureView
import org.json.JSONArray
import org.json.JSONObject
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.runtime.DisposableEffect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private data class CanvasLayer(
    val id: Int,
    val name: String,
    val kind: String,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val visible: Boolean = true,
    val data: String? = null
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
    var previewTexture by remember { mutableStateOf<TextureView?>(null) }
    val engineStatus by StreamEngineBridge.status.collectAsState()
    LaunchedEffect(previewTexture, engineStatus.captureActive) {
        val view = previewTexture
        if (view != null && engineStatus.captureActive) StreamEngineBridge.attachPreview(view)
        if (!engineStatus.captureActive) StreamEngineBridge.detachPreview()
    }
    DisposableEffect(Unit) {
        onDispose { StreamEngineBridge.detachPreview() }
    }
    PageFrame("Studio", "ALEX LIVE • Production control room") {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.size(8.dp).background(if (engineStatus.captureActive) Green else TextMuted, RoundedCornerShape(50)))
            Text(if (engineStatus.streaming) "LIVE" else if (engineStatus.captureActive) "CAPTURE ACTIVE" else "STUDIO OFFLINE", color = if (engineStatus.streaming || engineStatus.captureActive) Green else TextMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            Text("720p • 30 FPS", color = TextMuted, fontSize = 10.sp)
        }
        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF05070B)), shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("PROGRAM", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Text(if (engineStatus.captureActive) "ENCODER PREVIEW" else "NO SIGNAL", color = if (engineStatus.captureActive) Green else TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
                Box(
                    Modifier.fillMaxWidth().height(230.dp).background(Color(0xFF111722), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    AndroidView(
                        factory = { viewContext -> TextureView(viewContext).also { previewTexture = it } },
                        modifier = Modifier.fillMaxSize()
                    )
                    if (!engineStatus.captureActive) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            Text("ALEX LIVE STUDIO", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Black)
                            Text("Start screen capture to activate the encoder preview.", color = TextMuted, fontSize = 11.sp)
                        }
                    }
                    Text(activeScene.uppercase(), color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.align(Alignment.BottomStart).padding(9.dp).background(Color(0xCC090B10), RoundedCornerShape(5.dp)).padding(horizontal = 8.dp, vertical = 5.dp))
                }
                Text(engineStatus.message.ifBlank { captureMessage }, color = TextMuted, fontSize = 10.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = if (isCapturing) onStopCapture else onStartCapture,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = Accent),
                        shape = RoundedCornerShape(10.dp)
                    ) { Text(if (isCapturing) "Stop capture" else "Start capture", fontSize = 12.sp) }
                    OutlinedButton(onClick = onOpenScenes, modifier = Modifier.weight(1f), shape = RoundedCornerShape(10.dp)) {
                        Text("Edit layout", fontSize = 12.sp)
                    }
                }
            }
        }
        Text("SCENES", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            listOf("Starting Soon", "Main Gameplay", "BRB", "Ending").forEach { scene ->
                val selected = activeScene == scene
                Card(
                    modifier = Modifier.clickable { activeScene = scene },
                    colors = CardDefaults.cardColors(containerColor = if (selected) Color(0xFF57212B) else Panel),
                    shape = RoundedCornerShape(9.dp)
                ) { Text(scene, color = Color.White, fontSize = 10.sp, modifier = Modifier.padding(horizontal = 11.dp, vertical = 10.dp)) }
            }
        }
        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(14.dp)) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text("PRODUCTION STATUS", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                Text("Native H.264/AAC encoder is prepared for screen capture, RTMP publishing and local MP4 recording. Confirm each feature on your device before relying on it.", color = TextMuted, fontSize = 11.sp)
            }
        }
    }
}

@Composable
internal fun VisualSceneEditorPage() {
    val context = LocalContext.current
    var layers by remember(context) { mutableStateOf(loadSavedLayers(context)) }
    var selectedId by remember { mutableStateOf(layers.firstOrNull()?.id ?: -1) }
    var nextId by remember { mutableStateOf((layers.maxOfOrNull { it.id } ?: 0) + 1) }
    var sceneName by remember { mutableStateOf(loadSavedSceneName(context)) }
    val selected = layers.firstOrNull { it.id == selectedId }
    val density = LocalDensity.current

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: Exception) { }
            val id = nextId++
            layers = layers + CanvasLayer(id, "Image", "Image", 0.12f, 0.12f, 0.42f, 0.34f, data = uri.toString())
            selectedId = id
        }
    }

    LaunchedEffect(layers, sceneName) { saveSceneEditorState(context, sceneName, layers) }

    fun updateLayer(updated: CanvasLayer) {
        layers = layers.map { if (it.id == updated.id) updated else it }
    }

    PageFrame("Scene & source editor", "Drag objects on the canvas. Select a source to edit its properties.") {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("SCENE", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(8.dp))
            OutlinedTextField(
                value = sceneName,
                onValueChange = { sceneName = it },
                modifier = Modifier.weight(1f),
                singleLine = true,
                label = { Text("Scene name") }
            )
        }
        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF05070B)), shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("CANVAS • TOUCH TO MOVE", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Text("16:9", color = Accent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
                BoxWithConstraints(
                    Modifier.fillMaxWidth().height(230.dp).background(Color(0xFF111722), RoundedCornerShape(10.dp))
                ) {
                    val canvasWidth = maxWidth
                    val canvasHeight = 230.dp
                    Box(Modifier.fillMaxSize()) {
                        layers.filter { it.visible }.forEach { layer ->
                            var imageBitmap by remember(layer.id, layer.data) { mutableStateOf<Bitmap?>(null) }
                            LaunchedEffect(layer.data) {
                                imageBitmap = if (layer.kind == "Image" && layer.data != null) {
                                    withContext(Dispatchers.IO) {
                                        try {
                                            context.contentResolver.openInputStream(Uri.parse(layer.data))?.use { BitmapFactory.decodeStream(it) }
                                        } catch (_: Exception) { null }
                                    }
                                } else null
                            }
                            Box(
                                Modifier
                                    .offset(x = canvasWidth * layer.x, y = canvasHeight * layer.y)
                                    .width(canvasWidth * layer.width)
                                    .height(canvasHeight * layer.height)
                                    .background(if (layer.id == selectedId) Color(0xCCB52B3A) else Color(0xAA263449), RoundedCornerShape(7.dp))
                                    .pointerInput(layer.id, canvasWidth, canvasHeight) {
                                        detectDragGestures { change, dragAmount ->
                                            change.consume()
                                            val canvasWpx = with(density) { canvasWidth.toPx() }
                                            val canvasHpx = with(density) { canvasHeight.toPx() }
                                            updateLayer(layer.copy(
                                                x = (layer.x + dragAmount.x / canvasWpx).coerceIn(0f, 1f - layer.width),
                                                y = (layer.y + dragAmount.y / canvasHpx).coerceIn(0f, 1f - layer.height)
                                            ))
                                            selectedId = layer.id
                                        }
                                    }
                                    .clickable { selectedId = layer.id }
                                    .padding(4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (imageBitmap != null) {
                                    Image(imageBitmap!!.asImageBitmap(), contentDescription = layer.name, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
                                } else {
                                    Text(layer.name, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 2)
                                }
                            }
                        }
                    }
                }
                Text("Tip: press and drag any layer to reposition it. Use the controls below for precise sizing.", color = TextMuted, fontSize = 10.sp)
            }
        }
        Text("ADD SOURCE", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("Screen", "Camera", "Text").forEach { kind ->
                Button(onClick = {
                    val id = nextId++
                    layers = layers + CanvasLayer(id, if (kind == "Text") "Edit this text" else "$kind source", kind, 0.12f, 0.12f, 0.40f, 0.24f)
                    selectedId = id
                }, colors = ButtonDefaults.buttonColors(containerColor = PanelAlt), contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 11.dp, vertical = 8.dp)) {
                    Text(kind, fontSize = 11.sp)
                }
            }
            OutlinedButton(onClick = { imagePicker.launch(arrayOf("image/*")) }, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 11.dp, vertical = 8.dp)) {
                Text("Upload image", fontSize = 11.sp)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedButton(onClick = {
                val id = nextId++
                layers = layers + CanvasLayer(id, "Browser source (not connected)", "Browser", 0.18f, 0.20f, 0.55f, 0.30f)
                selectedId = id
            }) { Text("Browser source", fontSize = 11.sp) }
            OutlinedButton(onClick = {
                val id = nextId++
                layers = layers + CanvasLayer(id, "Camera source (not connected)", "Camera", 0.62f, 0.56f, 0.28f, 0.32f)
                selectedId = id
            }) { Text("Camera source", fontSize = 11.sp) }
        }
        Text("SOURCES", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
        if (layers.isEmpty()) InfoCard("No sources", "Add an image, text or source to start building this scene.")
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
                    Text("SOURCE PROPERTIES", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    OutlinedTextField(
                        value = selected.name,
                        onValueChange = { updateLayer(selected.copy(name = it)) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(if (selected.kind == "Text") "Text content" else "Source name") },
                        minLines = if (selected.kind == "Text") 2 else 1,
                        maxLines = 3
                    )
                    TransformSlider("Horizontal position", selected.x) { updateLayer(selected.copy(x = it.coerceIn(0f, 1f - selected.width))) }
                    TransformSlider("Vertical position", selected.y) { updateLayer(selected.copy(y = it.coerceIn(0f, 1f - selected.height))) }
                    TransformSlider("Width", selected.width) { updateLayer(selected.copy(width = it.coerceIn(0.08f, 1f - selected.x))) }
                    TransformSlider("Height", selected.height) { updateLayer(selected.copy(height = it.coerceIn(0.08f, 1f - selected.y))) }
                    TextButton(onClick = {
                        layers = layers.filterNot { it.id == selected.id }
                        selectedId = layers.firstOrNull()?.id ?: -1
                    }) { Text("Remove source", color = Accent) }
                }
            }
        }
        InfoCard("Source support", "Touch dragging, text editing, image upload and local layout saving are implemented here. Screen, camera and browser source tiles are layout placeholders until their capture/render pipelines are connected.")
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
                visible = item.optBoolean("visible", true),
                data = item.optString("data").takeIf { it.isNotBlank() && it != "null" }
            )
        }
    } catch (_: Exception) { defaults }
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
            put("data", layer.data)
        })
    }
    context.getSharedPreferences(SCENE_EDITOR_PREFS, Context.MODE_PRIVATE).edit()
        .putString(SCENE_NAME_KEY, sceneName)
        .putString(SCENE_LAYERS_KEY, array.toString())
        .apply()
}
