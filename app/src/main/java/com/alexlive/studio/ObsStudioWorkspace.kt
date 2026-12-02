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
    var scene by remember { mutableStateOf("Live") }
    var mic by remember { mutableFloatStateOf(1f) }
    var system by remember { mutableFloatStateOf(1f) }
    val scenes = listOf("Live", "Starting Soon", "Be Right Back", "Intermission", "Ending Soon")

    LaunchedEffect(preview, engine.captureActive) {
        if (preview != null && engine.captureActive) StreamEngineBridge.attachPreview(preview!!)
        if (!engine.captureActive) StreamEngineBridge.detachPreview()
    }
    // Keep this workspace composed while other pages are selected. Its TextureView
    // owns the single preview surface for the active MediaProjection session.

    Column(modifier.fillMaxSize().background(AppBackground).padding(8.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Row(Modifier.fillMaxWidth().height(32.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("ALEX LIVE STUDIO", color = Color.White, fontWeight = FontWeight.Black, fontSize = 14.sp)
            Spacer(Modifier.weight(1f))
            Text(if (engine.streaming) "● LIVE" else if (engine.captureActive) "● CAPTURING" else "● OFFLINE",
                color = if (engine.streaming || engine.captureActive) Green else TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
        BoxWithConstraints(Modifier.fillMaxSize()) {
            if (maxWidth >= 760.dp && maxHeight >= 420.dp) {
                Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Row(Modifier.weight(0.66f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        Dock("EVENTS", Modifier.width(135.dp).fillMaxHeight()) {
                            Text("Stream alerts", color = TextMuted, fontSize = 10.sp)
                            Text("No events yet", color = Color.White, fontSize = 11.sp)
                            Text("Alert provider not connected", color = TextMuted, fontSize = 9.sp)
                        }
                        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("PROGRAM PREVIEW", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.weight(1f))
                                Text(if (engine.captureActive) "SCREEN ACTIVE" else "NO SIGNAL", color = if (engine.captureActive) Green else TextMuted, fontSize = 9.sp)
                            }
                            Box(Modifier.weight(1f).fillMaxWidth().background(Color.Black, RoundedCornerShape(7.dp)), contentAlignment = Alignment.Center) {
                                AndroidView(factory = { TextureView(it).also { view -> preview = view } }, modifier = Modifier.fillMaxSize())
                                if (!engine.captureActive) Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("NO LIVE SCREEN", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                                    Text("Start Screen Share to see your display here", color = TextMuted, fontSize = 10.sp)
                                }
                                Text(scene.uppercase(), color = Color.White, fontSize = 9.sp,
                                    modifier = Modifier.align(Alignment.BottomStart).padding(6.dp).background(Color(0xAA000000), RoundedCornerShape(4.dp)).padding(5.dp))
                            }
                            Text(engine.message.ifBlank { captureMessage }, color = TextMuted, fontSize = 9.sp, maxLines = 2)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Button(onClick = if (engine.captureActive || isCapturing) onStopCapture else onStartCapture,
                                    modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = Accent)) {
                                    Text(if (engine.captureActive || isCapturing) "Stop Screen Share" else "Start Screen Share", fontSize = 10.sp)
                                }
                                OutlinedButton(onClick = onOpenScenes, modifier = Modifier.weight(1f)) { Text("Edit Scene", fontSize = 10.sp) }
                            }
                        }
                        Dock("STREAM CHAT", Modifier.width(155.dp).fillMaxHeight()) {
                            Text("Not connected", color = TextMuted, fontSize = 10.sp)
                            Text("Connect YouTube chat to show real messages.", color = Color.White, fontSize = 9.sp)
                        }
                    }
                    Row(Modifier.weight(0.34f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        Dock("SCENES", Modifier.weight(1f).fillMaxHeight()) {
                            scenes.forEach { item ->
                                Text(item, color = if (scene == item) Color.White else TextMuted, fontSize = 9.sp,
                                    modifier = Modifier.fillMaxWidth().background(if (scene == item) Color(0xFF174EAA) else Color.Transparent, RoundedCornerShape(4.dp))
                                        .clickable { scene = item }.padding(5.dp))
                            }
                        }
                        Dock("SOURCES", Modifier.weight(1f).fillMaxHeight()) {
                            Text("◉ Display Capture", color = if (engine.captureActive) Green else Color.White, fontSize = 10.sp)
                            Text(
                                "＋ Add / edit sources",
                                color = Accent,
                                fontSize = 10.sp,
                                modifier = Modifier.clickable(onClick = onOpenScenes).padding(4.dp)
                            )
                            Text("Opens the scene editor. Scene layers are not yet composited into the outgoing stream.", color = TextMuted, fontSize = 9.sp)
                        }
                        Dock("AUDIO MIXER", Modifier.weight(1.2f).fillMaxHeight()) {
                            Text("Microphone", color = Color.White, fontSize = 9.sp)
                            Slider(value = mic, onValueChange = { mic = it; StreamEngineBridge.setMicrophoneVolume(it) })
                            Text("System / game audio", color = Color.White, fontSize = 9.sp)
                            Slider(value = system, onValueChange = { system = it; StreamEngineBridge.setSystemVolume(it) })
                        }
                        Dock("TRANSITIONS", Modifier.weight(0.8f).fillMaxHeight()) {
                            Text("Not connected", color = TextMuted, fontSize = 10.sp)
                            Text("Scene transitions are not applied to the encoder yet.", color = TextMuted, fontSize = 9.sp)
                        }
                        Dock("CONTROLS", Modifier.weight(1f).fillMaxHeight()) {
                            Button(onClick = onOpenDestinations, modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = Accent)) { Text("Go Live Setup", fontSize = 9.sp) }
                            OutlinedButton(onClick = { if (engine.recording) StreamEngineBridge.stopRecording(context) else StreamEngineBridge.startRecording(context) },
                                enabled = engine.captureActive, modifier = Modifier.fillMaxWidth()) {
                                Text(if (engine.recording) "Stop REC" else "Start Recording", fontSize = 9.sp)
                            }
                        }
                    }
                }
            } else {
                Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        scenes.take(3).forEach { item ->
                            Text(item, color = if (scene == item) Color.White else TextMuted, fontSize = 9.sp,
                                modifier = Modifier.background(Panel, RoundedCornerShape(5.dp)).clickable { scene = item }.padding(6.dp))
                        }
                    }
                    Box(Modifier.fillMaxWidth().weight(1f).background(Color.Black, RoundedCornerShape(7.dp)), contentAlignment = Alignment.Center) {
                        AndroidView(factory = { TextureView(it).also { view -> preview = view } }, modifier = Modifier.fillMaxSize())
                        if (!engine.captureActive) Text("NO LIVE SCREEN", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                    Text(engine.message.ifBlank { captureMessage }, color = TextMuted, fontSize = 10.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Button(onClick = if (engine.captureActive || isCapturing) onStopCapture else onStartCapture, modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = Accent)) {
                            Text(if (engine.captureActive || isCapturing) "Stop Share" else "Start Screen Share")
                        }
                        OutlinedButton(onClick = onOpenDestinations, modifier = Modifier.weight(1f)) { Text("Go Live") }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = onOpenScenes, modifier = Modifier.weight(1f)) { Text("Scenes & Sources") }
                        OutlinedButton(onClick = { if (engine.recording) StreamEngineBridge.stopRecording(context) else StreamEngineBridge.startRecording(context) },
                            enabled = engine.captureActive, modifier = Modifier.weight(1f)) { Text(if (engine.recording) "Stop REC" else "Record") }
                    }
                    Text("Chat, events and mixer are available in the expanded tablet workspace.", color = TextMuted, fontSize = 9.sp)
                }
            }
        }
    }
}

@Composable
private fun Dock(title: String, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Card(modifier = modifier, colors = CardDefaults.cardColors(containerColor = Color(0xFF1B202A)), shape = RoundedCornerShape(6.dp)) {
        Column(Modifier.fillMaxSize().padding(7.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 9.sp)
            Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFF303846)))
            content()
        }
    }
}
