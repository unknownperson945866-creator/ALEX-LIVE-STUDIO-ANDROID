package com.alexlive.studio

import android.view.TextureView
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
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
    var scene by remember { mutableStateOf("Gameplay") }
    var mic by remember { mutableFloatStateOf(1f) }
    var system by remember { mutableFloatStateOf(1f) }
    val scenes = listOf("Gameplay", "Starting Soon", "BRB", "Ending")

    LaunchedEffect(preview, engine.captureActive) {
        val view = preview
        if (view != null && engine.captureActive) StreamEngineBridge.attachPreview(view)
        if (!engine.captureActive) StreamEngineBridge.detachPreview()
    }

    Column(modifier.fillMaxSize().background(AppBackground).padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("PRODUCTION STUDIO", color = Color.White, fontWeight = FontWeight.Black, fontSize = 18.sp)
                Text("Monitor • scenes • audio • output controls", color = TextMuted, fontSize = 10.sp)
            }
            Surface(color = if (engine.streaming) Color(0xFF3B1720) else PanelAlt, shape = RoundedCornerShape(20.dp)) {
                Row(Modifier.padding(horizontal = 10.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(7.dp).background(if (engine.streaming || engine.captureActive) Green else TextMuted, RoundedCornerShape(50)))
                    Spacer(Modifier.width(6.dp))
                    Text(if (engine.streaming) "LIVE" else if (engine.captureActive || isCapturing) "CAPTURING" else "STANDBY",
                        color = if (engine.streaming || engine.captureActive || isCapturing) Green else TextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val compact = maxWidth < 680.dp || maxHeight < 520.dp
            if (!compact) {
                Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Row(Modifier.weight(0.68f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        StudioPanel("SCENE QUEUE", Modifier.width(142.dp).fillMaxHeight()) {
                            scenes.forEach { item ->
                                val active = scene == item
                                Surface(color = if (active) Color(0xFF45202A) else Color.Transparent, shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth().clickable { scene = item }) {
                                    Column(Modifier.padding(9.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(item, color = if (active) Color.White else TextMuted, fontSize = 11.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium)
                                        if (active) Text("PROGRAM", color = Accent, fontSize = 8.sp, fontWeight = FontWeight.Black)
                                    }
                                }
                            }
                            Spacer(Modifier.weight(1f))
                            OutlinedButton(onClick = onOpenScenes, modifier = Modifier.fillMaxWidth()) { Text("EDIT SCENES", fontSize = 9.sp) }
                        }
                        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text("PROGRAM MONITOR", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.weight(1f))
                                Text(if (engine.captureActive) "SIGNAL" else "NO SIGNAL", color = if (engine.captureActive) Green else TextMuted, fontSize = 8.sp)
                            }
                            Box(Modifier.weight(1f).fillMaxWidth().background(Color.Black, RoundedCornerShape(13.dp)), contentAlignment = Alignment.Center) {
                                AndroidView(factory = { TextureView(it).also { view -> preview = view } }, modifier = Modifier.fillMaxSize())
                                if (!engine.captureActive) Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("ALEX", color = Accent, fontSize = 27.sp, fontWeight = FontWeight.Black)
                                    Text("PREVIEW STANDBY", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    Text("Start screen capture to activate monitor", color = TextMuted, fontSize = 9.sp)
                                }
                                Text(scene.uppercase(), color = Color.White, fontSize = 8.sp,
                                    modifier = Modifier.align(Alignment.BottomStart).padding(8.dp).background(Color(0xAA000000), RoundedCornerShape(5.dp)).padding(6.dp))
                            }
                            Text(engine.message.ifBlank { captureMessage }, color = TextMuted, fontSize = 9.sp, maxLines = 2)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = if (engine.captureActive || isCapturing) onStopCapture else onStartCapture,
                                    modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = Accent), shape = RoundedCornerShape(10.dp)) {
                                    Text(if (engine.captureActive || isCapturing) "STOP CAPTURE" else "START SCREEN SHARE", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(onClick = onOpenDestinations, modifier = Modifier.weight(1f), shape = RoundedCornerShape(10.dp)) { Text("STREAM SETUP", fontSize = 10.sp) }
                            }
                        }
                        StudioPanel("OUTPUT", Modifier.width(164.dp).fillMaxHeight()) {
                            MetricLine("Stream", if (engine.streaming) "LIVE" else "OFFLINE", engine.streaming)
                            MetricLine("Capture", if (engine.captureActive) "ACTIVE" else "IDLE", engine.captureActive)
                            MetricLine("Recording", if (engine.recording) "REC" else "STOPPED", engine.recording)
                            Spacer(Modifier.height(6.dp))
                            Text("SESSION", color = TextMuted, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                            Text("Live destination must be configured separately.", color = TextMuted, fontSize = 9.sp)
                            Spacer(Modifier.weight(1f))
                            Button(onClick = onOpenDestinations, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = PanelAlt)) { Text("DESTINATIONS", fontSize = 9.sp) }
                        }
                    }
                    Row(Modifier.weight(0.32f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        StudioPanel("AUDIO MIXER", Modifier.weight(1.2f).fillMaxHeight()) {
                            Text("MICROPHONE", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            Slider(value = mic, onValueChange = { mic = it; StreamEngineBridge.setMicrophoneVolume(it) })
                            Text("SYSTEM / GAME AUDIO", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            Slider(value = system, onValueChange = { system = it; StreamEngineBridge.setSystemVolume(it) })
                        }
                        StudioPanel("SOURCES", Modifier.weight(1f).fillMaxHeight()) {
                            MetricLine("Display capture", if (engine.captureActive) "ACTIVE" else "INACTIVE", engine.captureActive)
                            Text("Scene objects are not yet composited into the outgoing encoder stream.", color = TextMuted, fontSize = 9.sp)
                            Text("OPEN SCENE EDITOR  →", color = Accent, fontSize = 9.sp, fontWeight = FontWeight.Bold,
                                modifier = Modifier.clickable(onClick = onOpenScenes).padding(vertical = 5.dp))
                        }
                        StudioPanel("RECORDING & CHAT", Modifier.weight(1f).fillMaxHeight()) {
                            Button(onClick = { if (engine.recording) StreamEngineBridge.stopRecording(context) else StreamEngineBridge.startRecording(context) },
                                enabled = engine.captureActive, modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = if (engine.recording) Color(0xFF6A2630) else PanelAlt)) {
                                Text(if (engine.recording) "STOP RECORDING" else "START RECORDING", fontSize = 9.sp)
                            }
                            Text("Live chat is not connected yet.", color = TextMuted, fontSize = 9.sp)
                        }
                    }
                }
            } else {
                Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        scenes.forEach { item ->
                            Surface(color = if (scene == item) Color(0xFF45202A) else Panel, shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.clickable { scene = item }) {
                                Text(item, color = Color.White, fontSize = 9.sp, modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp))
                            }
                        }
                    }
                    Box(Modifier.fillMaxWidth().weight(1f).background(Color.Black, RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                        AndroidView(factory = { TextureView(it).also { view -> preview = view } }, modifier = Modifier.fillMaxSize())
                        if (!engine.captureActive) Text("PREVIEW STANDBY", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                    Text(engine.message.ifBlank { captureMessage }, color = TextMuted, fontSize = 9.sp, maxLines = 2)
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        Button(onClick = if (engine.captureActive || isCapturing) onStopCapture else onStartCapture,
                            modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = Accent)) {
                            Text(if (engine.captureActive || isCapturing) "STOP SHARE" else "START SHARE", fontSize = 10.sp)
                        }
                        OutlinedButton(onClick = onOpenScenes, modifier = Modifier.weight(1f)) { Text("SCENE EDITOR", fontSize = 10.sp) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        OutlinedButton(onClick = onOpenDestinations, modifier = Modifier.weight(1f)) { Text("STREAM SETUP", fontSize = 10.sp) }
                        OutlinedButton(onClick = { if (engine.recording) StreamEngineBridge.stopRecording(context) else StreamEngineBridge.startRecording(context) },
                            enabled = engine.captureActive, modifier = Modifier.weight(1f)) { Text(if (engine.recording) "STOP REC" else "RECORD", fontSize = 10.sp) }
                    }
                    StudioPanel("AUDIO LEVELS", Modifier.fillMaxWidth()) {
                        Text("MICROPHONE", color = Color.White, fontSize = 9.sp)
                        Slider(value = mic, onValueChange = { mic = it; StreamEngineBridge.setMicrophoneVolume(it) })
                        Text("SYSTEM / GAME", color = Color.White, fontSize = 9.sp)
                        Slider(value = system, onValueChange = { system = it; StreamEngineBridge.setSystemVolume(it) })
                    }
                    Text("Capture preview is separate from live destination connection.", color = TextMuted, fontSize = 9.sp)
                }
            }
        }
    }
}

@Composable
private fun StudioPanel(title: String, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Card(modifier = modifier, colors = CardDefaults.cardColors(containerColor = Color(0xFF151923)), shape = RoundedCornerShape(13.dp)) {
        Column(Modifier.fillMaxSize().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, color = TextMuted, fontWeight = FontWeight.Black, fontSize = 9.sp, letterSpacing = 1.2.sp)
            Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFF303846)))
            content()
        }
    }
}

@Composable
private fun MetricLine(label: String, value: String, active: Boolean) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = TextMuted, fontSize = 9.sp, modifier = Modifier.weight(1f))
        Text(value, color = if (active) Green else TextMuted, fontSize = 8.sp, fontWeight = FontWeight.Bold)
    }
}
