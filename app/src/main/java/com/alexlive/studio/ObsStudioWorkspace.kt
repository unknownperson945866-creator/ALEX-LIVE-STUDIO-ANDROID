package com.alexlive.studio

import android.view.TextureView
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView

private val StudioSurface = Color(0xFF111820)
private val StudioSurface2 = Color(0xFF18222D)
private val StudioLine = Color(0xFF293744)
private val StudioText = Color(0xFFEAF0F6)
private val StudioMuted = Color(0xFF91A0AE)

@Composable
internal fun ObsStudioWorkspacePage(
    isCapturing: Boolean,
    captureMessage: String,
    onStartCapture: () -> Unit,
    onStopCapture: () -> Unit,
    onOpenScenes: () -> Unit,
    onOpenDestinations: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val engine by StreamEngineBridge.status.collectAsState()
    var preview by remember { mutableStateOf<TextureView?>(null) }
    var selectedScene by remember { mutableStateOf("Gameplay") }
    var mic by remember { mutableFloatStateOf(1f) }
    var system by remember { mutableFloatStateOf(1f) }
    var micMuted by remember { mutableStateOf(false) }
    var systemMuted by remember { mutableStateOf(false) }
    var quality by remember { mutableStateOf("1080p") }
    var frameRate by remember { mutableStateOf("60 FPS") }
    var aspect by remember { mutableStateOf("16:9") }
    var showSettings by remember { mutableStateOf(false) }
    val sceneNames = listOf("Gameplay", "Starting Soon", "BRB", "Ending")
    val capturing = engine.captureActive || isCapturing

    LaunchedEffect(preview, engine.captureActive) {
        val view = preview
        if (view != null && engine.captureActive) StreamEngineBridge.attachPreview(view)
        if (!engine.captureActive) StreamEngineBridge.detachPreview()
    }

    BoxWithConstraints(modifier.fillMaxSize().background(AppBackground).padding(10.dp)) {
        val wide = maxWidth >= 850.dp && maxHeight >= 540.dp
        if (wide) {
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                StudioTopBar(capturing, engine.streaming, onOpenDestinations, onShowSettings = { showSettings = !showSettings })
                if (showSettings) {
                    StudioPanel("OUTPUT / CANVAS SETTINGS", Modifier.fillMaxWidth()) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            StudioChoice("Canvas ratio", aspect, listOf("16:9", "9:16", "1:1")) { aspect = it }
                            StudioChoice("Quality", quality, listOf("720p", "1080p", "1440p")) { quality = it }
                            StudioChoice("Frame rate", frameRate, listOf("30 FPS", "60 FPS")) { frameRate = it }
                        }
                        Text("These are workspace selections; encoder output changes only when supported by the connected stream engine.", color = StudioMuted, fontSize = 9.sp)
                    }
                }
                Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    StudioPanel("LIVE CHAT", Modifier.width(205.dp).fillMaxHeight()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            StudioDot(false)
                            Text(" CHAT CONNECTION PENDING", color = StudioMuted, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                        }
                        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                            ChatPreviewLine("System", "Welcome to your live chat workspace.", true)
                            ChatPreviewLine("ALEX", "Connect a platform to receive messages here.", false)
                            ChatPreviewLine("Tip", "Chat messages shown here are preview examples.", true)
                        }
                        OutlinedTextField(value = "", onValueChange = {}, enabled = false, modifier = Modifier.fillMaxWidth(), placeholder = { Text("Chat unavailable", fontSize = 10.sp) }, singleLine = true)
                    }
                    Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text("LIVE STREAM SCREEN", color = StudioText, fontSize = 11.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                            Spacer(Modifier.weight(1f))
                            StudioPill(if (capturing) "CAPTURE ACTIVE" else "PREVIEW STANDBY", capturing)
                        }
                        Box(Modifier.weight(1f).fillMaxWidth().background(Color.Black, RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                            AndroidView(factory = { TextureView(it).also { view -> preview = view } }, modifier = Modifier.fillMaxSize())
                            if (!engine.captureActive) Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text("ALEX LIVE", color = Accent, fontSize = 25.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
                                Text("LIVE PREVIEW", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                Text("Start screen sharing to display the captured screen", color = StudioMuted, fontSize = 9.sp)
                            }
                            Text(selectedScene.uppercase(), color = Color.White, fontSize = 8.sp, modifier = Modifier.align(Alignment.BottomStart).padding(9.dp).background(Color(0xAA000000), RoundedCornerShape(5.dp)).padding(6.dp))
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Button(onClick = if (capturing) onStopCapture else onStartCapture, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = Accent), shape = RoundedCornerShape(9.dp)) {
                                Text(if (capturing) "STOP SCREEN SHARE" else "START SCREEN SHARE", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(onClick = onOpenDestinations, modifier = Modifier.weight(1f)) { Text("STREAM DESTINATIONS", fontSize = 9.sp) }
                            OutlinedButton(onClick = { if (engine.recording) StreamEngineBridge.stopRecording(context) else StreamEngineBridge.startRecording(context) }, enabled = engine.captureActive, modifier = Modifier.weight(1f)) {
                                Text(if (engine.recording) "STOP REC" else "RECORD", fontSize = 9.sp)
                            }
                        }
                        Text(engine.message.ifBlank { captureMessage }, color = StudioMuted, fontSize = 9.sp, maxLines = 1)
                    }
                    Column(Modifier.width(210.dp).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        StudioPanel("STREAM STATUS", Modifier.weight(0.8f).fillMaxWidth()) {
                            StatusRow("Stream", if (engine.streaming) "LIVE" else "NOT CONNECTED", engine.streaming)
                            StatusRow("Screen", if (capturing) "CAPTURING" else "IDLE", capturing)
                            StatusRow("Recording", if (engine.recording) "RECORDING" else "OFF", engine.recording)
                            StatusRow("Canvas", aspect, false)
                            StatusRow("Output", "$quality • $frameRate", false)
                        }
                        StudioPanel("SCENES", Modifier.weight(1f).fillMaxWidth()) {
                            sceneNames.forEach { name ->
                                val selected = selectedScene == name
                                Row(Modifier.fillMaxWidth().background(if (selected) Color(0xFF3A1722) else Color.Transparent, RoundedCornerShape(7.dp)).clickable { selectedScene = name }.padding(horizontal = 8.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(name, color = if (selected) Color.White else StudioMuted, fontSize = 10.sp, modifier = Modifier.weight(1f), fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
                                    if (selected) StudioDot(true)
                                }
                            }
                            OutlinedButton(onClick = onOpenScenes, modifier = Modifier.fillMaxWidth()) { Text("OPEN SCENE EDITOR", fontSize = 9.sp) }
                        }
                    }
                }
                Row(Modifier.fillMaxWidth().height(150.dp), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    StudioPanel("AUDIO MIXER", Modifier.weight(1.25f).fillMaxHeight()) {
                        AudioChannel("MICROPHONE", mic, micMuted, onMute = { micMuted = !micMuted }, onVolume = { mic = it; StreamEngineBridge.setMicrophoneVolume(if (micMuted) 0f else it) })
                        AudioChannel("SYSTEM / GAME AUDIO", system, systemMuted, onMute = { systemMuted = !systemMuted }, onVolume = { system = it; StreamEngineBridge.setSystemVolume(if (systemMuted) 0f else it) })
                    }
                    StudioPanel("CONNECTED DEVICES", Modifier.weight(1f).fillMaxHeight()) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ConnectionChip("MIC", true)
                            ConnectionChip("DISCORD", false)
                            ConnectionChip("CAMERA", false)
                        }
                        Text("Only the microphone capture control is currently connected. Discord and camera are shown as connection slots, not active integrations.", color = StudioMuted, fontSize = 9.sp)
                    }
                    StudioPanel("STREAMING PLATFORMS", Modifier.weight(1f).fillMaxHeight()) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ConnectionChip("YOUTUBE", false)
                            ConnectionChip("RTMP", false)
                        }
                        Text("Connect a destination in Stream Setup. No platform is currently authenticated.", color = StudioMuted, fontSize = 9.sp)
                        TextButton(onClick = onOpenDestinations) { Text("OPEN DESTINATIONS", color = Accent, fontSize = 9.sp) }
                    }
                }
            }
        } else {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                StudioTopBar(capturing, engine.streaming, onOpenDestinations, onShowSettings = { showSettings = !showSettings })
                if (showSettings) StudioPanel("CANVAS & OUTPUT") {
                    StudioChoice("Ratio", aspect, listOf("16:9", "9:16", "1:1")) { aspect = it }
                    StudioChoice("Quality", quality, listOf("720p", "1080p", "1440p")) { quality = it }
                    StudioChoice("FPS", frameRate, listOf("30 FPS", "60 FPS")) { frameRate = it }
                }
                StudioPanel("LIVE STREAM SCREEN", Modifier.fillMaxWidth().height(235.dp)) {
                    Box(Modifier.fillMaxSize().background(Color.Black, RoundedCornerShape(9.dp)), contentAlignment = Alignment.Center) {
                        AndroidView(factory = { TextureView(it).also { view -> preview = view } }, modifier = Modifier.fillMaxSize())
                        if (!engine.captureActive) Text("PREVIEW STANDBY", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    Button(onClick = if (capturing) onStopCapture else onStartCapture, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = Accent)) { Text(if (capturing) "STOP SHARE" else "START SHARE", fontSize = 10.sp) }
                    OutlinedButton(onClick = onOpenDestinations, modifier = Modifier.weight(1f)) { Text("STREAM SETUP", fontSize = 10.sp) }
                    OutlinedButton(onClick = { if (engine.recording) StreamEngineBridge.stopRecording(context) else StreamEngineBridge.startRecording(context) }, enabled = engine.captureActive, modifier = Modifier.weight(1f)) { Text(if (engine.recording) "STOP REC" else "RECORD", fontSize = 10.sp) }
                }
                StudioPanel("STREAM STATUS") {
                    StatusRow("Stream", if (engine.streaming) "LIVE" else "NOT CONNECTED", engine.streaming)
                    StatusRow("Screen", if (capturing) "CAPTURING" else "IDLE", capturing)
                    StatusRow("Recording", if (engine.recording) "RECORDING" else "OFF", engine.recording)
                }
                StudioPanel("SCENES & SOURCES") {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        sceneNames.forEach { name -> FilterChip(selected = selectedScene == name, onClick = { selectedScene = name }, label = { Text(name, fontSize = 9.sp) }) }
                    }
                    OutlinedButton(onClick = onOpenScenes, modifier = Modifier.fillMaxWidth()) { Text("OPEN SCENE EDITOR") }
                }
                StudioPanel("AUDIO MIXER") {
                    AudioChannel("MICROPHONE", mic, micMuted, onMute = { micMuted = !micMuted }, onVolume = { mic = it; StreamEngineBridge.setMicrophoneVolume(if (micMuted) 0f else it) })
                    AudioChannel("SYSTEM / GAME AUDIO", system, systemMuted, onMute = { systemMuted = !systemMuted }, onVolume = { system = it; StreamEngineBridge.setSystemVolume(if (systemMuted) 0f else it) })
                }
                StudioPanel("LIVE CHAT") {
                    Text("Chat provider not connected yet. This panel becomes live after a platform integration is configured.", color = StudioMuted, fontSize = 10.sp)
                }
                StudioPanel("CONNECTED DEVICES & PLATFORMS") {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { ConnectionChip("MIC", true); ConnectionChip("DISCORD", false); ConnectionChip("CAMERA", false) }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { ConnectionChip("YOUTUBE", false); ConnectionChip("RTMP", false) }
                }
                Text(engine.message.ifBlank { captureMessage }, color = StudioMuted, fontSize = 9.sp)
            }
        }
    }
}

@Composable
private fun StudioTopBar(capturing: Boolean, streaming: Boolean, onOpenDestinations: () -> Unit, onShowSettings: () -> Unit) {
    Row(Modifier.fillMaxWidth().background(StudioSurface, RoundedCornerShape(12.dp)).padding(horizontal = 13.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("ALEX LIVE STUDIO", color = StudioText, fontSize = 15.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
            Text("PRODUCTION CONTROL ROOM", color = StudioMuted, fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.3.sp)
        }
        StudioPill(if (streaming) "LIVE" else if (capturing) "CAPTURING" else "STANDBY", streaming || capturing)
        Spacer(Modifier.width(7.dp))
        TextButton(onClick = onShowSettings) { Text("CANVAS / QUALITY", color = Accent, fontSize = 9.sp) }
        TextButton(onClick = onOpenDestinations) { Text("OUTPUT", color = StudioText, fontSize = 9.sp) }
    }
}

@Composable
private fun StudioPanel(title: String, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Card(modifier = modifier, colors = CardDefaults.cardColors(containerColor = StudioSurface), shape = RoundedCornerShape(12.dp), border = androidx.compose.foundation.BorderStroke(1.dp, StudioLine)) {
        Column(Modifier.fillMaxSize().padding(10.dp), verticalArrangement = Arrangement.spacedBy(7.dp), content = content)
    }
}

@Composable
private fun StudioPill(label: String, active: Boolean) {
    Row(Modifier.background(if (active) Color(0xFF153B2D) else StudioSurface2, RoundedCornerShape(20.dp)).padding(horizontal = 9.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.size(6.dp).background(if (active) Green else StudioMuted, CircleShape))
        Text(label, color = if (active) Green else StudioMuted, fontSize = 8.sp, fontWeight = FontWeight.Black)
    }
}

@Composable
private fun StudioDot(active: Boolean) {
    Box(Modifier.size(6.dp).background(if (active) Accent else StudioMuted, CircleShape))
}

@Composable
private fun StatusRow(label: String, value: String, active: Boolean) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = StudioMuted, fontSize = 9.sp, modifier = Modifier.weight(1f))
        Text(value, color = if (active) Green else StudioText, fontSize = 9.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun ChatPreviewLine(name: String, message: String, system: Boolean) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(name, color = if (system) Accent else StudioText, fontSize = 9.sp, fontWeight = FontWeight.Bold)
        Text(message, color = StudioMuted, fontSize = 9.sp, lineHeight = 13.sp)
    }
}

@Composable
private fun AudioChannel(label: String, value: Float, muted: Boolean, onMute: () -> Unit, onVolume: (Float) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, color = StudioText, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            TextButton(onClick = onMute, contentPadding = PaddingValues(horizontal = 5.dp, vertical = 0.dp)) { Text(if (muted) "UNMUTE" else "MUTE", color = if (muted) Accent else StudioMuted, fontSize = 8.sp) }
            Text(if (muted) "MUTED" else "${(value * 100).toInt()}%", color = StudioMuted, fontSize = 8.sp)
        }
        Slider(value = value, onValueChange = onVolume, enabled = !muted)
    }
}

@Composable
private fun ConnectionChip(name: String, connected: Boolean) {
    Row(Modifier.background(StudioSurface2, RoundedCornerShape(7.dp)).padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        StudioDot(connected)
        Text(name, color = if (connected) Green else StudioMuted, fontSize = 8.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun StudioChoice(label: String, selected: String, options: List<String>, onSelect: (String) -> Unit) {
    Column(Modifier.widthIn(min = 110.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(label, color = StudioMuted, fontSize = 9.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            options.forEach { option ->
                FilterChip(selected = selected == option, onClick = { onSelect(option) }, label = { Text(option, fontSize = 8.sp) })
            }
        }
    }
}
