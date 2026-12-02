package com.alexlive.studio

import android.view.TextureView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView

private val S2Bg = Color(0xFF090707)
private val S2Panel = Color(0xFF171112)
private val S2Panel2 = Color(0xFF211719)
private val S2Line = Color(0xFF3A2429)
private val S2Red = Color(0xFFE31837)
private val S2Text = Color(0xFFF6EFF0)
private val S2Muted = Color(0xFFAA999D)
private val S2Green = Color(0xFF38C98A)

private data class S2Page(val id: String, val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector)

private val s2Pages = listOf(
    S2Page("studio", "Studio", Icons.Default.LiveTv),
    S2Page("scenes", "Scenes", Icons.Default.Layers),
    S2Page("canvas", "Canvas", Icons.Default.AspectRatio),
    S2Page("audio", "Audio", Icons.Default.Mic),
    S2Page("chat", "Chat", Icons.Default.Chat),
    S2Page("overlays", "Overlays", Icons.Default.Layers),
    S2Page("recordings", "Recordings", Icons.Default.VideoLibrary),
    S2Page("destinations", "Destinations", Icons.Default.Cast),
    S2Page("settings", "Settings", Icons.Default.Settings)
)

@Composable
internal fun AlexStudio2App(
    isCapturing: Boolean,
    captureMessage: String,
    onStartCapture: () -> Unit,
    onStopCapture: () -> Unit
) {
    var page by remember { mutableStateOf("studio") }
    val wide = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp >= 760
    MaterialTheme(colorScheme = darkColorScheme(
        background = S2Bg, surface = S2Panel, primary = S2Red,
        onBackground = S2Text, onSurface = S2Text, onPrimary = Color.White
    )) {
        Row(Modifier.fillMaxSize().background(S2Bg)) {
            if (wide) {
                Column(Modifier.width(190.dp).fillMaxHeight().background(Color(0xFF10090B)).padding(12.dp)) {
                    Text("ALEX LIVE", color = S2Text, fontSize = 17.sp, fontWeight = FontWeight.Black)
                    Text("STUDIO 2.0", color = S2Red, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                    Spacer(Modifier.height(24.dp))
                    s2Pages.forEach { item ->
                        val selected = page == item.id
                        Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)
                            .background(if (selected) Color(0xFF40101B) else Color.Transparent, RoundedCornerShape(9.dp))
                            .clickable { page = item.id }.padding(horizontal = 10.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Icon(item.icon, null, tint = if (selected) Color.White else S2Muted, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(item.label, color = if (selected) Color.White else S2Muted, fontSize = 12.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    Text("ANDROID STUDIO", color = S2Muted, fontSize = 9.sp)
                }
            }
            Column(Modifier.weight(1f).fillMaxHeight()) {
                Row(Modifier.fillMaxWidth().background(S2Panel).padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(s2Pages.first { it.id == page }.label.uppercase(), color = S2Text, fontSize = 15.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                        Text("ALEX LIVE STUDIO 2.0", color = S2Muted, fontSize = 9.sp)
                    }
                    StatusPill(if (isCapturing) "CAPTURE ACTIVE" else "STANDBY", isCapturing)
                }
                when (page) {
                    "studio" -> StudioPage2(isCapturing, captureMessage, onStartCapture, onStopCapture, { page = "scenes" }, { page = "canvas" })
                    "scenes" -> ScenesPage2()
                    "canvas" -> CanvasPage2()
                    "audio" -> AudioPage2()
                    "chat" -> SimplePage2("LIVE CHAT", "Chat provider connection is not configured yet.")
                    "overlays" -> SimplePage2("OVERLAYS", "Overlay sources and visibility controls.")
                    "recordings" -> SimplePage2("RECORDINGS", "Local recording library.")
                    "destinations" -> SimplePage2("STREAMING DESTINATIONS", "Connect a supported RTMP destination in the output setup.")
                    else -> SimplePage2("SETTINGS", "Application and stream preferences.")
                }
                if (!wide) {
                    Row(Modifier.fillMaxWidth().background(S2Panel).padding(horizontal = 2.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly) {
                        s2Pages.take(5).forEach { item ->
                            Column(Modifier.weight(1f).clickable { page = item.id }.padding(3.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(item.icon, null, tint = if (page == item.id) S2Red else S2Muted, modifier = Modifier.size(18.dp))
                                Text(item.label, color = if (page == item.id) S2Text else S2Muted, fontSize = 9.sp)
                            }
                        }
                        Column(Modifier.weight(1f).clickable { page = "settings" }.padding(3.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.MoreHoriz, null, tint = S2Muted, modifier = Modifier.size(18.dp))
                            Text("More", color = S2Muted, fontSize = 9.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioPage2(
    capturing: Boolean, message: String, start: () -> Unit, stop: () -> Unit,
    openScenes: () -> Unit, openCanvas: () -> Unit
) {
    var selectedScene by remember { mutableStateOf("MAIN") }
    var mic by remember { mutableFloatStateOf(0.8f) }
    var system by remember { mutableFloatStateOf(0.7f) }
    var endpoint by remember { mutableStateOf("") }
    val context = LocalContext.current
    val engineStatus by StreamEngineBridge.status.collectAsState()
    val live = engineStatus.streaming
    val recording = engineStatus.recording
    val captureActive = engineStatus.captureActive
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Panel2("CHAT", Modifier.weight(0.95f).height(300.dp)) {
                Text("LIVE CHAT", color = S2Muted, fontSize = 9.sp)
                Spacer(Modifier.height(8.dp))
                Text("Connect a chat source to show messages here.", color = S2Muted, fontSize = 11.sp)
                Spacer(Modifier.weight(1f))
                OutlinedTextField(value = "", onValueChange = {}, enabled = false, modifier = Modifier.fillMaxWidth(), placeholder = { Text("Message", fontSize = 10.sp) }, singleLine = true)
            }
            Panel2("LIVE STREAM SCREEN", Modifier.weight(2.2f).height(300.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("PROGRAM PREVIEW", color = S2Muted, fontSize = 9.sp, modifier = Modifier.weight(1f))
                    Text(if (captureActive) "SIGNAL ACTIVE" else "NO SIGNAL", color = if (captureActive) S2Green else S2Muted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                }
                Box(Modifier.fillMaxWidth().weight(1f).background(Color(0xFF050404), RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
                    if (captureActive) AndroidView(factory = { view -> TextureView(view).also { StreamEngineBridge.attachPreview(it) } }, update = { StreamEngineBridge.attachPreview(it) }, onRelease = { StreamEngineBridge.detachPreview() }, modifier = Modifier.fillMaxSize())
                    else Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.Monitor, null, tint = S2Muted, modifier = Modifier.size(34.dp))
                        Text("LIVE STREAM SCREEN", color = S2Muted, fontSize = 11.sp)
                        Text("Start screen sharing to preview capture", color = S2Muted, fontSize = 9.sp)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(onClick = { if (capturing) stop() else start() }, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = S2Red)) {
                        Icon(if (capturing) Icons.Default.Stop else Icons.Default.PlayArrow, null)
                        Spacer(Modifier.width(4.dp)); Text(if (capturing) "STOP" else "START", fontSize = 11.sp)
                    }
                    OutlinedButton(onClick = openCanvas) { Text("QUALITY / CANVAS", fontSize = 9.sp) }
                }
                OutlinedTextField(value = endpoint, onValueChange = { endpoint = it }, modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("RTMP / RTMPS publishing URL", fontSize = 10.sp) }, placeholder = { Text("rtmps://…", fontSize = 10.sp) })
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(onClick = { if (live) StreamEngineBridge.stopStream(context) else StreamEngineBridge.startStream(context, endpoint.trim()) }, enabled = captureActive && (live || endpoint.startsWith("rtmp://", true) || endpoint.startsWith("rtmps://", true)), modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = if (live) S2Panel2 else S2Red)) { Text(if (live) "END LIVE" else "GO LIVE", fontSize = 10.sp) }
                    OutlinedButton(onClick = { if (recording) StreamEngineBridge.stopRecording(context) else StreamEngineBridge.startRecording(context) }, enabled = captureActive) { Text(if (recording) "STOP REC" else "RECORD", fontSize = 10.sp) }
                }
            }
            Panel2("STATUS", Modifier.weight(0.9f).height(300.dp)) {
                StatusLine2("Capture", if (captureActive) "Active" else "Idle", captureActive)
                StatusLine2("Stream", if (live) "LIVE" else "Not connected", live)
                StatusLine2("Recording", if (recording) "Recording" else "Stopped", recording)
                StatusLine2("Encoder", if (engineStatus.ready) "Ready" else "Standby", engineStatus.ready)
                StatusLine2("Network", "—", false)
                Spacer(Modifier.height(8.dp))
                Text(engineStatus.message.ifBlank { message }, color = S2Muted, fontSize = 9.sp)
                Spacer(Modifier.weight(1f))
                Text("SCENES", color = S2Muted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                listOf("START", "MAIN", "BRB", "END").forEach { name ->
                    Row(Modifier.fillMaxWidth().clickable { selectedScene = name }.background(if (selectedScene == name) Color(0xFF42101C) else Color.Transparent, RoundedCornerShape(6.dp)).padding(7.dp)) {
                        Text(name, color = if (selectedScene == name) S2Text else S2Muted, fontSize = 10.sp)
                    }
                }
                TextButton(onClick = openScenes) { Text("EDIT SCENES", color = S2Red, fontSize = 9.sp) }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Panel2("AUDIO", Modifier.weight(1.1f)) {
                VolumeRow2("MICROPHONE", mic) { mic = it; StreamEngineBridge.setMicrophoneVolume(it) }
                VolumeRow2("SYSTEM AUDIO", system) { system = it; StreamEngineBridge.setSystemVolume(it) }
            }
            Panel2("CONNECTED DEVICES", Modifier.weight(1f)) {
                StatusLine2("Discord", "Not connected", false)
                StatusLine2("Camera", "Not connected", false)
                StatusLine2("Microphone", "Permission dependent", false)
            }
            Panel2("STREAMING APPS", Modifier.weight(1f)) {
                StatusLine2("YouTube", "Not connected", false)
                StatusLine2("Custom RTMP", "Not configured", false)
                StatusLine2("Other platforms", "Not connected", false)
            }
        }
    }
}

@Composable
private fun ScenesPage2() {
    data class Layer2(val id: Int, val name: String, val type: String, val content: String, val visible: Boolean = true)
    val sceneNames = listOf("Starting Soon", "Main Gameplay", "BRB", "Ending")
    var scene by remember { mutableStateOf("Main Gameplay") }
    var nextId by remember { mutableIntStateOf(4) }
    var layers by remember { mutableStateOf(listOf(
        Layer2(1, "Camera", "Camera", "Camera source"),
        Layer2(2, "Stream Title", "Text", "ALEX LIVE STUDIO"),
        Layer2(3, "Gameplay", "Screen", "Screen capture")
    )) }
    var selectedId by remember { mutableIntStateOf(2) }
    var animate by remember { mutableStateOf(false) }
    var scale by remember { mutableFloatStateOf(1f) }
    var rotation by remember { mutableFloatStateOf(0f) }
    var positionX by remember { mutableFloatStateOf(0f) }
    var positionY by remember { mutableFloatStateOf(0f) }
    var textColor by remember { mutableStateOf(S2Text) }
    var fontChoice by remember { mutableStateOf("Sans") }
    var defaultSaved by remember { mutableStateOf(false) }
    val selected = layers.firstOrNull { it.id == selectedId }
    Row(Modifier.fillMaxSize().padding(10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Panel2("SCENES MENU", Modifier.weight(0.82f)) {
            sceneNames.forEach { name ->
                Row(Modifier.fillMaxWidth().clickable { scene = name; defaultSaved = false }
                    .background(if (scene == name) Color(0xFF43111D) else Color.Transparent, RoundedCornerShape(7.dp)).padding(10.dp)) {
                    Text(name, color = if (scene == name) S2Text else S2Muted, fontSize = 11.sp)
                }
            }
            Spacer(Modifier.weight(1f))
            Button(onClick = { defaultSaved = true }, colors = ButtonDefaults.buttonColors(containerColor = S2Red), modifier = Modifier.fillMaxWidth()) {
                Text(if (defaultSaved) "DEFAULT SAVED" else "SAVE AS DEFAULT", fontSize = 9.sp)
            }
            Text("Session-only save indicator", color = S2Muted, fontSize = 8.sp)
        }
        Panel2("SCENE LAYERS", Modifier.weight(1.05f)) {
            Text(scene, color = S2Red, fontWeight = FontWeight.Bold, fontSize = 11.sp)
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                layers.forEach { layer ->
                    Row(Modifier.fillMaxWidth().background(if (selectedId == layer.id) Color(0xFF35131B) else Color.Transparent, RoundedCornerShape(7.dp))
                        .clickable { selectedId = layer.id }.padding(horizontal = 6.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(layer.name, color = S2Text, fontSize = 10.sp)
                            Text(layer.type, color = S2Muted, fontSize = 8.sp)
                        }
                        IconButton(onClick = { layers = layers.map { if (it.id == layer.id) it.copy(visible = !it.visible) else it } }, modifier = Modifier.size(30.dp)) {
                            Icon(if (layer.visible) Icons.Default.Visibility else Icons.Default.VisibilityOff, null,
                                tint = if (layer.visible) S2Red else S2Muted, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
            Text("ADD SOURCE", color = S2Muted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                listOf("Text", "Camera", "Image", "Video", "Screen").forEach { type ->
                    OutlinedButton(onClick = {
                        val id = nextId++
                        layers = layers + Layer2(id, "$type $id", type, if (type == "Text") "New Text" else "$type source placeholder")
                        selectedId = id
                        defaultSaved = false
                    }, contentPadding = PaddingValues(horizontal = 4.dp, vertical = 3.dp), modifier = Modifier.weight(1f)) {
                        Text(type, fontSize = 8.sp, maxLines = 1)
                    }
                }
            }
            OutlinedButton(onClick = {
                if (selected != null) {
                    layers = layers.filterNot { it.id == selectedId }
                    selectedId = layers.firstOrNull()?.id ?: 0
                }
            }, enabled = selected != null, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.Delete, null, modifier = Modifier.size(14.dp))
                Text("REMOVE SELECTED", fontSize = 8.sp)
            }
        }
        Panel2("SELECTED SCENE EDITOR", Modifier.weight(1.65f)) {
            Box(Modifier.fillMaxWidth().weight(1f).background(Color(0xFF050404), RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
                if (selected == null) Text("Select or add a layer", color = S2Muted, fontSize = 10.sp)
                else if (selected.visible) Text(selected.content, color = textColor, fontSize = 18.sp, fontWeight = FontWeight.Bold,
                    fontFamily = when (fontChoice) { "Serif" -> FontFamily.Serif; "Mono" -> FontFamily.Monospace; else -> FontFamily.SansSerif },
                    modifier = Modifier.graphicsLayer { rotationZ = rotation; translationX = positionX; translationY = positionY; scaleX = scale; scaleY = scale })
                else Text("Selected layer is hidden", color = S2Muted, fontSize = 10.sp)
            }
            if (selected != null) {
                Text("LAYER NAME", color = S2Muted, fontSize = 8.sp)
                OutlinedTextField(value = selected.name, onValueChange = { value ->
                    layers = layers.map { if (it.id == selectedId) it.copy(name = value) else it }
                }, singleLine = true, modifier = Modifier.fillMaxWidth())
                if (selected.type == "Text") {
                    OutlinedTextField(value = selected.content, onValueChange = { value ->
                        layers = layers.map { if (it.id == selectedId) it.copy(content = value) else it }
                    }, label = { Text("Text content", fontSize = 9.sp) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    ChoiceRow2("FONT", fontChoice, listOf("Sans", "Serif", "Mono")) { fontChoice = it }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("TEXT COLOUR", color = S2Muted, fontSize = 8.sp)
                        listOf(S2Text, S2Red, Color(0xFFFFC857), Color(0xFF54C7FF), Color(0xFF69D391)).forEach { color ->
                            Box(Modifier.size(22.dp).background(color, RoundedCornerShape(5.dp))
                                .border(if (textColor == color) 2.dp else 0.dp, Color.White, RoundedCornerShape(5.dp)).clickable { textColor = color })
                        }
                    }
                }
                Text("SIZE / SCALE  ${"%.2f".format(scale)}x", color = S2Muted, fontSize = 8.sp)
                Slider(scale, { scale = it }, valueRange = 0.5f..2f)
                Text("ROTATION  ${rotation.toInt()}°", color = S2Muted, fontSize = 8.sp)
                Slider(rotation, { rotation = it }, valueRange = -180f..180f)
                Text("POSITION X", color = S2Muted, fontSize = 8.sp)
                Slider(positionX, { positionX = it }, valueRange = -250f..250f)
                Text("POSITION Y", color = S2Muted, fontSize = 8.sp)
                Slider(positionY, { positionY = it }, valueRange = -150f..150f)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("ANIMATED SCENES", Modifier.weight(1f), color = S2Text, fontSize = 9.sp)
                Switch(animate, { animate = it })
            }
            Text(if (animate) "Animation toggle enabled; motion presets not connected." else "Animation toggle disabled.", color = S2Muted, fontSize = 8.sp)
        }
    }
}

@Composable
private fun CanvasPage2() {
    var title by remember { mutableStateOf("ALEX LIVE STUDIO") }
    var description by remember { mutableStateOf("") }
    var visibility by remember { mutableStateOf("Public") }
    var ratio by remember { mutableStateOf("16:9") }
    var quality by remember { mutableStateOf("1080p") }
    var fps by remember { mutableStateOf("30") }
    var bitrate by remember { mutableFloatStateOf(4500f) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Panel2("LIVE STREAM DETAILS", Modifier.weight(1f)) {
                OutlinedTextField(title, { title = it }, label = { Text("Stream title") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(description, { description = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth(), minLines = 3)
                Text("SUBSCRIBE • COMMENT • STREAM SCHEDULE", color = S2Muted, fontSize = 9.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { listOf("Public", "Unlisted", "Private").forEach { FilterChip(visibility == it, { visibility = it }, label = { Text(it) }) } }
            }
            Panel2("CANVAS / STREAM SETUP", Modifier.weight(1f)) {
                ChoiceRow2("SCREEN RATIO", ratio, listOf("16:9", "9:16", "1:1")) { ratio = it }
                ChoiceRow2("QUALITY", quality, listOf("720p", "1080p", "1440p")) { quality = it }
                ChoiceRow2("FPS", fps, listOf("30", "60")) { fps = it }
                Text("BITRATE  ${bitrate.toInt()} KBPS", color = S2Muted, fontSize = 9.sp)
                Slider(bitrate, { bitrate = it }, valueRange = 1000f..12000f)
            }
        }
        Panel2("TEXT / BRANDING", Modifier.fillMaxWidth()) {
            Text("App name and on-screen text", color = S2Muted, fontSize = 10.sp)
            OutlinedTextField("ALEX LIVE STUDIO", {}, label = { Text("Brand text") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        }
    }
}

@Composable
private fun AudioPage2() {
    var mic by remember { mutableFloatStateOf(.8f) }
    var desktop by remember { mutableFloatStateOf(.7f) }
    var micMute by remember { mutableStateOf(false) }
    var desktopMute by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Panel2("AUDIO MIXER", Modifier.fillMaxWidth()) {
            Text("MICROPHONE", color = S2Text, fontSize = 11.sp); Slider(mic, { mic = it; StreamEngineBridge.setMicrophoneVolume(if (micMute) 0f else it) }, enabled = !micMute)
            Row(verticalAlignment = Alignment.CenterVertically) { Text("Mute microphone", Modifier.weight(1f), color = S2Muted); Switch(micMute, { micMute = it; StreamEngineBridge.setMicrophoneVolume(if (it) 0f else mic) }) }
            Divider(color = S2Line)
            Text("SYSTEM AUDIO", color = S2Text, fontSize = 11.sp); Slider(desktop, { desktop = it; StreamEngineBridge.setSystemVolume(if (desktopMute) 0f else it) }, enabled = !desktopMute)
            Row(verticalAlignment = Alignment.CenterVertically) { Text("Mute system audio", Modifier.weight(1f), color = S2Muted); Switch(desktopMute, { desktopMute = it; StreamEngineBridge.setSystemVolume(if (it) 0f else desktop) }) }
        }
    }
}

@Composable
private fun SimplePage2(title: String, description: String) {
    Column(Modifier.fillMaxSize().padding(14.dp)) {
        Panel2(title, Modifier.fillMaxWidth()) { Text(description, color = S2Muted, fontSize = 12.sp) }
    }
}

@Composable
private fun Panel2(title: String, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Card(modifier = modifier, shape = RoundedCornerShape(10.dp), colors = CardDefaults.cardColors(containerColor = S2Panel),
        border = androidx.compose.foundation.BorderStroke(1.dp, S2Line)) {
        Column(Modifier.fillMaxSize().padding(10.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Text(title, color = S2Text, fontSize = 10.sp, fontWeight = FontWeight.Black, letterSpacing = .8.sp)
            HorizontalDivider(color = S2Line)
            content()
        }
    }
}

@Composable
private fun StatusPill(label: String, active: Boolean) {
    Text(label, Modifier.background(if (active) Color(0xFF153B2D) else S2Panel2, RoundedCornerShape(20.dp)).padding(horizontal = 10.dp, vertical = 6.dp),
        color = if (active) S2Green else S2Muted, fontSize = 8.sp, fontWeight = FontWeight.Bold)
}

@Composable
private fun StatusLine2(label: String, value: String, active: Boolean) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), color = S2Muted, fontSize = 9.sp)
        Text(value, color = if (active) S2Green else S2Text, fontSize = 9.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun VolumeRow2(label: String, value: Float, change: (Float) -> Unit) {
    Text(label, color = S2Text, fontSize = 9.sp)
    Slider(value, change)
}

@Composable
private fun ChoiceRow2(label: String, selected: String, choices: List<String>, onPick: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(label, color = S2Muted, fontSize = 9.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            choices.forEach { choice -> FilterChip(selected == choice, { onPick(choice) }, label = { Text(choice, fontSize = 9.sp) }) }
        }
    }
}
