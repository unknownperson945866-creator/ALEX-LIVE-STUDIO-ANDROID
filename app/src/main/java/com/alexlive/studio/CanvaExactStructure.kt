package com.alexlive.studio

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.flow.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val CBg = Color(0xFF101820)
private val CPanel = Color(0xFF29313C)
private val CPanel2 = Color(0xFF46535F)
private val CPanel3 = Color(0xFF4A5864)
private val CText = Color(0xFFFFFFFF)
private val CMuted = Color(0xFFCBD3DA)
private val CAccent = Color(0xFFEF3340)

@Composable
internal fun CanvaExactStructureApp(
    isCapturing: Boolean,
    captureMessage: String,
    onStartCapture: () -> Unit,
    onStopCapture: () -> Unit
) {
    val context = LocalContext.current
    val engineStatus by StreamEngineBridge.status.collectAsState()
    val captureActive = engineStatus.captureActive || isCapturing
    var page by remember { mutableStateOf(1) }
    var streamTitle by remember { mutableStateOf("ALEX LIVE STUDIO") }
    var description by remember { mutableStateOf("") }
    var visibility by remember { mutableStateOf("Public") }
    var ratio by remember { mutableStateOf("16:9") }
    var quality by remember { mutableStateOf("1080p") }
    var fps by remember { mutableStateOf("30") }
    var bitrate by remember { mutableFloatStateOf(4500f) }
    var selectedScene by remember { mutableStateOf("MAIN") }
    var animated by remember { mutableStateOf(false) }
    var mic by remember { mutableFloatStateOf(.8f) }
    var micMuted by remember { mutableStateOf(false) }
    var chatText by remember { mutableStateOf("") }
    var endpoint by remember { mutableStateOf("") }
    var font by remember { mutableStateOf("Sans") }
    var textColour by remember { mutableStateOf(Color.White) }
    var sceneText by remember { mutableStateOf("ALEX LIVE") }
    var scale by remember { mutableFloatStateOf(1f) }
    var rotation by remember { mutableFloatStateOf(0f) }
    var posX by remember { mutableFloatStateOf(0f) }
    var posY by remember { mutableFloatStateOf(0f) }
    var layers by remember { mutableStateOf(listOf("Camera", "Text", "Screen Capture")) }
    var visibleLayers by remember { mutableStateOf(setOf("Camera", "Text", "Screen Capture")) }

    MaterialTheme(colorScheme = darkColorScheme(
        background = CBg, surface = CPanel, primary = CAccent,
        onBackground = CText, onSurface = CText
    )) {
        BoxWithConstraints(Modifier.fillMaxSize().background(CBg)) {
            val sx = maxWidth.value / 2560f
            val sy = maxHeight.value / 1600f
            if (maxWidth >= 700.dp && maxHeight >= 420.dp) {
                // The approved Canva canvas is 2560 × 1600. Every major panel below
                // is placed against those source coordinates and scaled uniformly.
                if (page == 1) {
                    PlacedPanel("ALEX LIVE STUDIO", 0f, 160f, 349f, 1103f, sx, sy, CPanel) {
                        Text("STUDIO 2.0", color = CAccent, fontSize = 12.sp, fontWeight = FontWeight.Black)
                        Spacer(Modifier.height(20.dp))
                        listOf("CHAT", "STATUS", "AUDIO", "SCENES", "CONNECTED DEVICES", "STREAMING APPS", "CANVAS").forEachIndexed { index, label ->
                            TextButton(onClick = { page = if (label == "SCENES") 2 else if (label == "CANVAS") 3 else 1 }, modifier = Modifier.fillMaxWidth()) {
                                Text(label, color = if ((page == 2 && label == "SCENES") || (page == 3 && label == "CANVAS")) CAccent else CText, fontSize = 10.sp)
                            }
                        }
                        Spacer(Modifier.weight(1f))
                        Text("READY • ANDROID", color = CMuted, fontSize = 9.sp)
                    }
                    PlacedPanel("CHAT", 2038f, 36f, 467f, 820f, sx, sy, CPanel2) {
                        Text("LIVE CHAT", color = CMuted, fontSize = 10.sp)
                        Spacer(Modifier.weight(1f))
                        OutlinedTextField(chatText, { chatText = it }, modifier = Modifier.fillMaxWidth(), singleLine = true, placeholder = { Text("Write a message…") })
                        Text("Chat provider connection required", color = CMuted, fontSize = 9.sp)
                    }
                    PlacedPanel("CONNECTED DEVICES", 1247f, 5f, 301f, 375f, sx, sy, CPanel2) {
                        Text("DISCORD", color = CText, fontSize = 10.sp)
                        Text("Connect device / service", color = CMuted, fontSize = 9.sp)
                    }
                    PlacedPanel("STREAMING APPS", 1655f, 5f, 301f, 375f, sx, sy, CPanel2) {
                        Text("YOUTUBE", color = CText, fontSize = 10.sp)
                        Text("RTMP destination", color = CMuted, fontSize = 9.sp)
                    }
                    PlacedPanel("LIVE STREAM SCREEN", 382f, 362f, 1623f, 783f, sx, sy, CPanel) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(if (captureActive) "CAPTURE ACTIVE" else "LIVE PREVIEW", color = if (captureActive) Color(0xFF58D69A) else CMuted, fontSize = 10.sp)
                            Spacer(Modifier.weight(1f))
                            Text("16:9  •  30 FPS", color = CMuted, fontSize = 9.sp)
                        }
                        Box(Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(Color(0xFF080C10)), contentAlignment = Alignment.Center) {
                            Text(if (captureActive) "SCREEN CAPTURE CONNECTED" else "LIVE STREAM SCREEN", color = CMuted, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { if (captureActive) onStopCapture() else onStartCapture() }, colors = ButtonDefaults.buttonColors(containerColor = CAccent)) {
                                Text(if (captureActive) "STOP" else "START")
                            }
                            OutlinedTextField(endpoint, { endpoint = it }, modifier = Modifier.weight(1f), singleLine = true, label = { Text("RTMP / RTMPS URL") })
                        }
                        Text(engineStatus.message.ifBlank { captureMessage }, color = CMuted, fontSize = 9.sp, maxLines = 2)
                        Button(onClick = { if (engineStatus.streaming) StreamEngineBridge.stopStream(context) else StreamEngineBridge.startStream(context, endpoint) }, enabled = captureActive && (engineStatus.streaming || endpoint.startsWith("rtmp://", true) || endpoint.startsWith("rtmps://", true)), modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = if (engineStatus.streaming) Color(0xFF8B1E2D) else CAccent)) { Text(if (engineStatus.streaming) "STOP LIVE" else "GO LIVE") }
                        Text(if (engineStatus.streaming) "STREAM CONNECTED" else "NOT LIVE", color = if (engineStatus.streaming) Color(0xFF58D69A) else CMuted, fontSize = 9.sp)
                    }
                    PlacedPanel("STATUS", 629f, 970f, 400f, 300f, sx, sy, CPanel2) {
                        StatusEntry("Capture", if (isCapturing) "ACTIVE" else "IDLE", isCapturing)
                        StatusEntry("Stream", if (engineStatus.streaming) "LIVE" else "NOT LIVE", engineStatus.streaming)
                        StatusEntry("Recording", if (engineStatus.recording) "RECORDING" else "STOPPED", engineStatus.recording)
                        StatusEntry("Network", "—", false)
                    }
                    PlacedPanel("AUDIO", 1050f, 1170f, 400f, 300f, sx, sy, CPanel2) {
                        Text("MICROPHONE", color = CText, fontSize = 10.sp)
                        Slider(mic, { mic = it; StreamEngineBridge.setMicrophoneVolume(if (micMuted) 0f else it) }, enabled = !micMuted)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("MUTE", color = CMuted, modifier = Modifier.weight(1f))
                            Switch(micMuted, { micMuted = it; StreamEngineBridge.setMicrophoneVolume(if (it) 0f else mic) })
                        }
                    }
                    PlacedPanel("SCENES", 2038f, 893f, 467f, 675f, sx, sy, CPanel2) {
                        listOf("START", "MAIN", "BRB", "END").forEach { name ->
                            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)).background(if (selectedScene == name) CPanel else Color.Transparent).clickable { selectedScene = name }.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(name, color = CText, fontSize = 11.sp)
                                Spacer(Modifier.weight(1f))
                                if (selectedScene == name) Text("SELECTED", color = CAccent, fontSize = 8.sp)
                            }
                        }
                        Spacer(Modifier.weight(1f))
                        Button(onClick = { page = 2 }, modifier = Modifier.fillMaxWidth()) { Text("OPEN SCENES EDITOR") }
                        Button(onClick = { page = 3 }, modifier = Modifier.fillMaxWidth()) { Text("CANVAS / QUALITY") }
                    }
                } else if (page == 2) {
                    PlacedPanel("SCENES MENU", 422f, 73f, 1253f, 612f, sx, sy, CPanel) {
                        Text("SCENE PREVIEW", color = CMuted, fontSize = 10.sp)
                        Box(Modifier.fillMaxWidth().weight(1f).background(Color(0xFF0B1016), RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
                            Text(sceneText, color = textColour, fontSize = 26.sp, fontWeight = FontWeight.Bold,
                                modifier = Modifier.graphicsLayer(rotationZ = rotation, scaleX = scale, scaleY = scale, translationX = posX, translationY = posY))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { layers = layers + "Text"; visibleLayers = visibleLayers + "Text" }) { Text("ADD TEXT") }
                            OutlinedButton(onClick = { layers = layers + "Camera"; visibleLayers = visibleLayers + "Camera" }) { Text("ADD CAMERA") }
                            OutlinedButton(onClick = { layers = layers + "Image"; visibleLayers = visibleLayers + "Image" }) { Text("ADD IMAGE") }
                            OutlinedButton(onClick = { layers = layers + "Video"; visibleLayers = visibleLayers + "Video" }) { Text("ADD VIDEO") }
                        }
                    }
                    PlacedPanel("SCENE LAYERS", 1732f, 34f, 800f, 690f, sx, sy, CPanel3) {
                        Text("ON / OFF • SOURCE ORDER", color = CMuted, fontSize = 9.sp)
                        layers.forEach { layer ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(layer, Modifier.weight(1f), color = CText, fontSize = 11.sp)
                                Switch(layer in visibleLayers, { on -> visibleLayers = if (on) visibleLayers + layer else visibleLayers - layer })
                            }
                        }
                        Spacer(Modifier.weight(1f))
                        Text("Select a layer to edit", color = CMuted, fontSize = 9.sp)
                    }
                    PlacedPanel("SAVE SCENES", 422f, 769f, 585f, 291f, sx, sy, CPanel3) {
                        Text("Save current scene as default", color = CMuted, fontSize = 10.sp)
                        Button(onClick = { selectedScene = "MAIN" }, modifier = Modifier.fillMaxWidth()) { Text("SAVE DEFAULT SCENE") }
                    }
                    PlacedPanel("ANIMATED SCENES", 1090f, 769f, 585f, 291f, sx, sy, CPanel3) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("ANIMATION", Modifier.weight(1f), color = CText)
                            Switch(animated, { animated = it })
                        }
                        Text(if (animated) "Scene animation enabled" else "Enable animated scenes", color = CMuted, fontSize = 9.sp)
                    }
                    PlacedPanel("SELECTED SCENE EDITOR", 422f, 1105f, 1253f, 465f, sx, sy, CPanel3) {
                        OutlinedTextField(sceneText, { sceneText = it }, label = { Text("Text content") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Sans", "Serif", "Mono").forEach { f -> FilterChip(font == f, { font = f }, label = { Text(f) }) }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(Color.White, CAccent, Color(0xFFFFC857), Color(0xFF54C7FF)).forEach { c ->
                                Box(Modifier.size(25.dp).clip(RoundedCornerShape(5.dp)).background(c).clickable { textColour = c })
                            }
                        }
                        Text("SIZE / SCALE", color = CMuted, fontSize = 9.sp); Slider(scale, { scale = it }, valueRange = .5f..2f)
                        Text("ROTATE", color = CMuted, fontSize = 9.sp); Slider(rotation, { rotation = it }, valueRange = -180f..180f)
                        Text("POSITION X / Y", color = CMuted, fontSize = 9.sp)
                        Row { Slider(posX, { posX = it }, modifier = Modifier.weight(1f), valueRange = -250f..250f); Slider(posY, { posY = it }, modifier = Modifier.weight(1f), valueRange = -150f..150f) }
                    }
                } else {
                    PlacedPanel("CANVAS", 452f, 229f, 1253f, 612f, sx, sy, CPanel) {
                        Text("LIVE STREAM TITLE / DESCRIPTION", color = CMuted, fontSize = 10.sp)
                        OutlinedTextField(streamTitle, { streamTitle = it }, label = { Text("Stream title") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        OutlinedTextField(description, { description = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            listOf("Public", "Unlisted", "Private").forEach { v -> FilterChip(visibility == v, { visibility = v }, label = { Text(v) }) }
                        }
                        Text("SUBSCRIBE • COMMENT • STREAM SCHEDULE", color = CMuted, fontSize = 9.sp)
                    }
                    PlacedPanel("STREAM DETAILS", 1783f, 61f, 694f, 948f, sx, sy, CPanel2) {
                        Text("SCREEN RATIO", color = CMuted, fontSize = 9.sp)
                        listOf("16:9", "9:16", "1:1").forEach { v -> FilterChip(ratio == v, { ratio = v }, label = { Text(v) }) }
                        Text("QUALITY", color = CMuted, fontSize = 9.sp)
                        listOf("720p", "1080p", "1440p").forEach { v -> FilterChip(quality == v, { quality = v }, label = { Text(v) }) }
                        Text("FPS", color = CMuted, fontSize = 9.sp)
                        listOf("30", "60").forEach { v -> FilterChip(fps == v, { fps = v }, label = { Text(v) }) }
                        Text("BITRATE  ${bitrate.toInt()} KBPS", color = CMuted, fontSize = 9.sp)
                        Slider(bitrate, { bitrate = it }, valueRange = 1000f..12000f)
                    }
                    PlacedPanel("SCREEN SETUP", 452f, 1088f, 1253f, 480f, sx, sy, CPanel3) {
                        Text("SCREEN RATIO  •  QUALITY  •  BITRATE  •  FPS", color = CMuted, fontSize = 11.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("APP NAME / BRAND TEXT", color = CMuted, fontSize = 10.sp)
                            Text("ALEX LIVE STUDIO", color = CText, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                // Source page switcher is kept within the original left rail.
                Row(Modifier.offset(x = 12.dp, y = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (1..3).forEach { p ->
                        FilterChip(page == p, { page = p }, label = { Text(listOf("STUDIO", "SCENES", "CANVAS")[p - 1], fontSize = 9.sp) })
                    }
                }
            } else {
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("ALEX LIVE STUDIO 2.0", color = CText, fontWeight = FontWeight.Black)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        (1..3).forEach { p -> FilterChip(page == p, { page = p }, label = { Text(listOf("Studio", "Scenes", "Canvas")[p - 1]) }) }
                    }
                    if (page == 1) {
                        Text("CHAT • STATUS • AUDIO • SCENES • CONNECTED DEVICES • STREAMING APPS", color = CMuted)
                        Button(onClick = { if (isCapturing) onStopCapture() else onStartCapture() }) { Text(if (isCapturing) "STOP CAPTURE" else "START CAPTURE") }
                        Text("LIVE STREAM SCREEN", color = CText)
                        Text(engineStatus.message.ifBlank { captureMessage }, color = CMuted)
                    } else if (page == 2) {
                        Text("SCENES MENU • SCENE LAYERS • SELECTED SCENE EDITOR", color = CText)
                        Text("Layers: ${layers.joinToString()}", color = CMuted)
                    } else {
                        OutlinedTextField(streamTitle, { streamTitle = it }, label = { Text("Stream title") })
                        OutlinedTextField(description, { description = it }, label = { Text("Description") })
                        Text("SCREEN RATIO • QUALITY • FPS • BITRATE", color = CMuted)
                    }
                }
            }
        }
    }
}

@Composable
private fun PlacedPanel(
    title: String, left: Float, top: Float, width: Float, height: Float,
    sx: Float, sy: Float, colour: Color, content: @Composable ColumnScope.() -> Unit
) {
    Column(
        Modifier.offset(x = (left * sx).dp, y = (top * sy).dp)
            .size(width = (width * sx).dp, height = (height * sy).dp)
            .clip(RoundedCornerShape(10.dp))
            .background(colour)
            .border(1.dp, Color(0xFF65717C), RoundedCornerShape(10.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Text(title, color = CText, fontSize = 11.sp, fontWeight = FontWeight.Black)
        HorizontalDivider(color = Color(0xFF74818D))
        content()
    }
}

@Composable
private fun StatusEntry(label: String, value: String, active: Boolean) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), color = CMuted, fontSize = 10.sp)
        Text(value, color = if (active) Color(0xFF65D6A2) else CText, fontSize = 10.sp, fontWeight = FontWeight.Bold)
    }
}
