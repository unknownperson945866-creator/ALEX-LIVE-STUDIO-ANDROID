package com.alexlive.studio

import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Monitor
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Background = Color(0xFF090B10)
private val Panel = Color(0xFF151923)
private val Accent = Color(0xFFE53945)
private val Muted = Color(0xFF9AA4B5)

class MainActivity : ComponentActivity() {
    private val capturePermission = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == RESULT_OK && result.data != null) {
            val serviceIntent = Intent(this, ScreenCaptureService::class.java).apply {
                action = ScreenCaptureService.ACTION_START
                putExtra(ScreenCaptureService.EXTRA_RESULT_CODE, result.resultCode)
                putExtra(ScreenCaptureService.EXTRA_RESULT_DATA, result.data)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(serviceIntent)
            else startService(serviceIntent)
            setCaptureState(true)
        } else {
            setCaptureState(false, "Screen capture permission was not granted.")
        }
    }

    private var captureStateListener: ((Boolean, String) -> Unit)? = null

    private fun setCaptureState(active: Boolean, message: String = if (active) "Screen capture session active" else "Screen capture stopped") {
        captureStateListener?.invoke(active, message)
    }

    private fun requestScreenCapture() {
        val manager = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        capturePermission.launch(manager.createScreenCaptureIntent())
    }

    private fun stopScreenCapture() {
        startService(Intent(this, ScreenCaptureService::class.java).apply { action = ScreenCaptureService.ACTION_STOP })
        setCaptureState(false)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            var isCapturing by remember { mutableStateOf(false) }
            var captureMessage by remember { mutableStateOf("Screen capture is ready") }
            captureStateListener = { active, message ->
                isCapturing = active
                captureMessage = message
            }
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = Background) {
                    AlexDashboard(
                        isCapturing = isCapturing,
                        captureMessage = captureMessage,
                        onStartCapture = ::requestScreenCapture,
                        onStopCapture = ::stopScreenCapture
                    )
                }
            }
        }
    }

    override fun onDestroy() {
        captureStateListener = null
        super.onDestroy()
    }
}

@Composable
private fun AlexDashboard(
    isCapturing: Boolean,
    captureMessage: String,
    onStartCapture: () -> Unit,
    onStopCapture: () -> Unit
) {
    var selectedTab by remember { mutableStateOf("Studio") }
    val streamStatus = if (isCapturing) "Screen capture active — streaming is not connected yet." else "Ready to set up"

    Column(
        modifier = Modifier.fillMaxSize().background(Background).verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column {
                Text("ALEX", color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Black)
                Text("LIVE STUDIO", color = Accent, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
            }
            Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(50)) {
                Text(if (isCapturing) "●  CAPTURING" else "●  OFFLINE", color = if (isCapturing) Accent else Muted, modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp), fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Your studio. Your stream.", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Bold)
            Text("Everything you need to go live, in one place.", color = Muted, fontSize = 14.sp)
        }

        Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(22.dp)) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Videocam, contentDescription = null, tint = Accent)
                    Text("  STREAM CONTROL", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
                Text(streamStatus, color = Muted, fontSize = 13.sp)
                Button(
                    onClick = if (isCapturing) onStopCapture else onStartCapture,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Accent),
                    shape = RoundedCornerShape(13.dp)
                ) { Text(if (isCapturing) "STOP SCREEN CAPTURE" else "START SCREEN CAPTURE", fontWeight = FontWeight.Bold) }
            }
        }

        Text("STUDIO TOOLS", color = Muted, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ToolRow(Icons.Default.Monitor, "Screen capture", if (isCapturing) captureMessage else "Tap to share your Android screen", onClick = if (isCapturing) onStopCapture else onStartCapture)
            ToolRow(Icons.Default.CameraAlt, "Camera", "Camera source — coming next")
            ToolRow(Icons.Default.Mic, "Audio mixer", "Microphone and audio controls — coming next")
            ToolRow(Icons.Default.Chat, "Live chat", "Read your audience messages — coming later")
            ToolRow(Icons.Default.Settings, "Settings", "Stream quality and preferences")
        }

        Text("DESTINATIONS", color = Muted, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            DestinationCard("YouTube", "Coming in a later phase", Modifier.weight(1f))
            DestinationCard("Custom RTMP", "Coming in a later phase", Modifier.weight(1f))
        }

        Spacer(modifier = Modifier.height(4.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            listOf("Studio", "Scenes", "Chat", "Settings").forEach { tab ->
                Button(onClick = { selectedTab = tab }, colors = ButtonDefaults.buttonColors(containerColor = if (selectedTab == tab) Accent else Panel)) {
                    Text(tab, fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
private fun ToolRow(icon: ImageVector, title: String, subtitle: String, onClick: (() -> Unit)? = null) {
    Card(
        modifier = Modifier.fillMaxWidth().then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        colors = CardDefaults.cardColors(containerColor = Panel),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(modifier = Modifier.padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = Accent)
            Column(modifier = Modifier.padding(start = 13.dp)) {
                Text(title, color = Color.White, fontWeight = FontWeight.SemiBold)
                Text(subtitle, color = Muted, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun DestinationCard(title: String, subtitle: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier, colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Text(title, color = Color.White, fontWeight = FontWeight.Bold)
            Text(subtitle, color = Muted, fontSize = 11.sp)
        }
    }
}
