package com.alexlive.studio

import android.content.Intent
import android.Manifest
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.animation.Crossfade
import androidx.compose.runtime.LaunchedEffect
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Monitor
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.zIndex
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext

internal val AppBackground = Color(0xFF090707)
internal val Panel = Color(0xFF151212)
internal val PanelAlt = Color(0xFF241619)
internal val Accent = Color(0xFFE31837)
internal val TextMuted = Color(0xFF91888B)
internal val Green = Color(0xFF39C98A)

private data class PageItem(val id: String, val title: String, val icon: ImageVector)

private val pages = listOf(
    PageItem("home", "Dashboard", Icons.Default.Home),
    PageItem("studio", "Studio", Icons.Default.Videocam),
    PageItem("scenes", "Scenes & Overlays", Icons.Default.Layers),
    PageItem("audio", "Audio Mixer", Icons.Default.Mic),
    PageItem("chat", "Live Chat", Icons.Default.Chat),
    PageItem("recordings", "Recordings", Icons.Default.VideoLibrary),
    PageItem("destinations", "Destinations", Icons.Default.PlayArrow),
    PageItem("settings", "Stream Settings", Icons.Default.Settings),
    PageItem("ai", "AI Tools", Icons.Default.Tune),
    PageItem("avatars", "Avatars", Icons.Default.Videocam),
    PageItem("admin", "Admin Console", Icons.Default.Settings),
    PageItem("diagnostics", "Diagnostics", Icons.Default.CheckCircle)
)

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
            setCaptureState(true, "Android screen sharing permission granted. Capture service starting.")
        } else {
            setCaptureState(false, "Screen sharing permission was not granted.")
        }
    }

    private var captureStateListener: ((Boolean, String) -> Unit)? = null

    private fun setCaptureState(active: Boolean, message: String) {
        captureStateListener?.invoke(active, message)
    }

    private fun requestScreenCapture() {
        val manager = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        capturePermission.launch(manager.createScreenCaptureIntent())
    }

    private fun stopScreenCapture() {
        startService(Intent(this, ScreenCaptureService::class.java).apply {
            action = ScreenCaptureService.ACTION_STOP
        })
        setCaptureState(false, "Screen capture stopped.")
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            var isCapturing by remember { mutableStateOf(false) }
            var captureMessage by remember { mutableStateOf("Ready to share your screen.") }
            captureStateListener = { active, message ->
                isCapturing = active
                captureMessage = message
            }
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = AppBackground) {
                    AlexLiveApp(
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
private fun AlexLiveApp(
    isCapturing: Boolean,
    captureMessage: String,
    onStartCapture: () -> Unit,
    onStopCapture: () -> Unit
) {
    val engineStatus by StreamEngineBridge.status.collectAsState()
    val actualCaptureActive = engineStatus.captureActive
    val actualCaptureMessage = if (engineStatus.ready || engineStatus.captureActive) engineStatus.message else captureMessage
    var selectedPage by remember { mutableStateOf("home") }
    val wideLayout = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp >= 700
    val mobileItems = listOf("home", "studio", "scenes", "audio", "more")
    val morePages = listOf("chat", "recordings", "destinations", "settings", "ai", "avatars", "admin", "diagnostics", "overlays")

    Scaffold(
        containerColor = AppBackground,
        bottomBar = {
            if (!wideLayout) {
                NavigationBar(containerColor = Color(0xFF100809), contentColor = Color.White) {
                    mobileItems.forEach { id ->
                        val item = pages.firstOrNull { it.id == id }
                        val selected = if (id == "more") selectedPage in morePages else selectedPage == id
                        NavigationBarItem(
                            selected = selected,
                            onClick = { selectedPage = if (id == "more") "more" else id },
                            icon = { Icon(if (item == null) Icons.Default.MoreHoriz else item.icon, contentDescription = null) },
                            label = { Text(item?.title ?: "More", fontSize = 10.sp) },
                            colors = androidx.compose.material3.NavigationBarItemDefaults.colors(
                                selectedIconColor = Color.White,
                                selectedTextColor = Color.White,
                                indicatorColor = Color(0xFF3A101B),
                                unselectedIconColor = TextMuted,
                                unselectedTextColor = TextMuted
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Row(Modifier.fillMaxSize().padding(innerPadding)) {
            if (wideLayout) {
                Column(
                    Modifier.width(204.dp).fillMaxSize()
                        .background(Color(0xFF100809))
                        .padding(horizontal = 12.dp, vertical = 15.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 5.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(Modifier.size(40.dp).background(Accent, RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Videocam, contentDescription = null, tint = Color.White)
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("ALEX LIVE", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Black)
                            Text("STUDIO 2.0", color = Accent, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.7.sp)
                        }
                    }
                    Text("WORKSPACE", Modifier.padding(start = 9.dp, top = 15.dp, bottom = 3.dp), color = TextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.6.sp)
                    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        pages.forEach { item ->
                            val selected = selectedPage == item.id
                            Row(
                                Modifier.fillMaxWidth()
                                    .background(if (selected) Color(0xFF310B14) else Color.Transparent, RoundedCornerShape(11.dp))
                                    .clickable { selectedPage = item.id }
                                    .padding(horizontal = 11.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(11.dp)
                            ) {
                                Icon(item.icon, contentDescription = null, tint = if (selected) Color.White else TextMuted, modifier = Modifier.size(18.dp))
                                Text(item.title, color = if (selected) Color.White else TextMuted, fontSize = 12.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
                                if (selected) {
                                    Spacer(Modifier.weight(1f))
                                    Box(Modifier.size(6.dp).background(Accent, CircleShape))
                                }
                            }
                        }
                    }
                    Row(Modifier.fillMaxWidth().padding(horizontal = 7.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(7.dp).background(if (actualCaptureActive) Green else TextMuted, CircleShape))
                        Spacer(Modifier.width(7.dp))
                        Text(if (actualCaptureActive) "CAPTURE ACTIVE" else "ENGINE STANDBY", color = TextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                    Text("ANDROID • BUILD 2.0", Modifier.padding(start = 7.dp), color = TextMuted, fontSize = 8.sp)
                }
            }
            Column(Modifier.weight(1f).fillMaxSize().background(AppBackground)) {
                Row(
                    Modifier.fillMaxWidth().background(Color(0xFF100809)).padding(horizontal = 17.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(pages.firstOrNull { it.id == selectedPage }?.title ?: "Workspace", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        Text("LIVE PRODUCTION WORKSPACE", color = TextMuted, fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(Modifier.size(7.dp).background(if (actualCaptureActive) Green else TextMuted, CircleShape))
                        Text(if (actualCaptureActive) "CAPTURING" else "STANDBY", color = if (actualCaptureActive) Green else TextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Box(Modifier.fillMaxSize()) {
                    // Keep the capture workspace mounted while navigating. Recreating its
                    // TextureView can invalidate the active Android MediaProjection preview.
                    ObsStudioWorkspacePage(
                        actualCaptureActive, actualCaptureMessage, onStartCapture, onStopCapture,
                        onOpenScenes = { selectedPage = "scenes" },
                        onOpenDestinations = { selectedPage = "destinations" },
                        modifier = Modifier.fillMaxSize()
                            .alpha(if (selectedPage == "studio") 1f else 0f)
                            .zIndex(if (selectedPage == "studio") 1f else -1f)
                    )
                    if (selectedPage != "studio") {
                        androidx.compose.animation.Crossfade(
                            targetState = selectedPage,
                            label = "alex-page-transition"
                        ) { page ->
                            when (page) {
                                "home" -> DashboardPage(actualCaptureActive, actualCaptureMessage, onStartCapture, onStopCapture, onNavigate = { selectedPage = it })
                                "scenes" -> VisualSceneEditorPage()
                                "audio" -> AudioMixerPage()
                                "chat" -> ChatPage()
                                "overlays" -> OverlaysPage()
                                "recordings" -> RecordingsPage()
                                "destinations" -> DestinationsPage()
                                "settings" -> SettingsPage()
                                "ai" -> AiToolsPage()
                                "avatars" -> AvatarsPage()
                                "admin" -> AdminConsolePage()
                                "diagnostics" -> DiagnosticsPage()
                                "overlays" -> OverlaysPage()
                                else -> MorePage(onNavigate = { selectedPage = it })
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun PageFrame(title: String, subtitle: String, content: @Composable () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF19090D), AppBackground, AppBackground)))
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(
                when (title) {
                    "ALEX LIVE STUDIO" -> "CONTROL CENTER"
                    "Scenes & Overlays" -> "WORKSPACE / EDITOR"
                    "Audio Mixer" -> "STAGE 4 — CORE"
                    "Live Chat" -> "COMMUNITY"
                    "Recordings" -> "MEDIA LIBRARY"
                    "Destinations" -> "STREAM OUTPUT"
                    "Settings" -> "CONFIGURATION"
                    "AI Tools" -> "STAGE 8"
                    "Avatars" -> "STAGE 6"
                    "Admin Console" -> "ADMINISTRATION"
                    "Diagnostics" -> "SYSTEM HEALTH"
                    else -> "ALEX LIVE STUDIO 2.0"
                }.uppercase(),
                color = Accent, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.2.sp
            )
            Text(title, color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Bold)
            Text(subtitle, color = TextMuted, fontSize = 13.sp, lineHeight = 19.sp)
        }
        content()
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun DashboardPage(
    isCapturing: Boolean,
    captureMessage: String,
    onStartCapture: () -> Unit,
    onStopCapture: () -> Unit,
    onNavigate: (String) -> Unit
) {
    PageFrame("ALEX LIVE STUDIO", "Production control center") {
        Card(
            colors = CardDefaults.cardColors(containerColor = Panel),
            shape = RoundedCornerShape(22.dp)
        ) {
            Column(
                Modifier.fillMaxWidth().padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(13.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("CAPTURE ENGINE", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                        Text(
                            if (isCapturing) "Screen capture active" else "Ready to set up",
                            color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold
                        )
                    }
                    Box(
                        Modifier.size(11.dp).background(if (isCapturing) Green else TextMuted, CircleShape)
                    )
                }
                Text(captureMessage, color = TextMuted, fontSize = 12.sp)
                Button(
                    onClick = if (isCapturing) onStopCapture else onStartCapture,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Accent),
                    shape = RoundedCornerShape(13.dp)
                ) {
                    Icon(if (isCapturing) Icons.Default.CheckCircle else Icons.Default.Monitor, contentDescription = null)
                    Text(
                        if (isCapturing) "  STOP SCREEN CAPTURE" else "  SET UP SCREEN CAPTURE",
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    "Capture status only. This does not mean a live stream is connected.",
                    color = TextMuted, fontSize = 10.sp
                )
            }
        }

        Text("QUICK ACCESS", color = TextMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.6.sp)
        val shortcuts = listOf(
            Triple("Studio", "Open the production workspace", "studio"),
            Triple("Scenes & Overlays", "Edit and arrange scene layers", "scenes"),
            Triple("Audio Mixer", "Microphone and supported playback controls", "audio"),
            Triple("Destinations", "Configure YouTube or custom RTMP", "destinations")
        )
        shortcuts.forEach { (title, description, route) ->
            ClickableRow(title, description, Icons.Default.Tune) { onNavigate(route) }
        }

        Text("SYSTEM CHECK", color = TextMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.6.sp)
        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Android screen capture", color = Color.White, modifier = Modifier.weight(1f), fontSize = 13.sp)
                    Text(if (isCapturing) "ACTIVE" else "NOT STARTED", color = if (isCapturing) Green else TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Live platform connection", color = Color.White, modifier = Modifier.weight(1f), fontSize = 13.sp)
                    Text("NOT VERIFIED", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Camera / overlay output", color = Color.White, modifier = Modifier.weight(1f), fontSize = 13.sp)
                    Text("IN DEVELOPMENT", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        InfoCard(
            "Dashboard verification",
            "This page reports the capture state exposed by the app. Encoder, destination, camera and overlay output must be verified in their own pages and on-device tests."
        )
    }
}

@Composable
private fun StudioPage(isCapturing: Boolean, captureMessage: String, onStartCapture: () -> Unit, onStopCapture: () -> Unit) {
    PageFrame("Studio", "Your live production workspace.") {
        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF050609)), shape = RoundedCornerShape(20.dp)) {
            Column(Modifier.fillMaxWidth().height(230.dp).padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Icon(Icons.Default.Monitor, contentDescription = null, tint = Accent, modifier = Modifier.size(42.dp))
                Spacer(Modifier.height(12.dp))
                Text(if (isCapturing) "SCREEN SHARING ENABLED" else "PREVIEW AREA", color = Color.White, fontWeight = FontWeight.Bold)
                Text(if (isCapturing) "Android is sharing your display." else "Start screen capture to begin.", color = TextMuted, fontSize = 12.sp)
            }
        }
        Button(onClick = if (isCapturing) onStopCapture else onStartCapture, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Accent)) {
            Text(if (isCapturing) "Stop screen capture" else "Start screen capture")
        }
        InfoCard("Capture status", captureMessage)
        InfoCard("Production status", "Preview shell is ready. Camera compositing and the streaming encoder will be added in later phases.")
    }
}

private data class SceneSource(val id: Int, val type: String, val name: String, val visible: Boolean = true)
private data class StudioScene(val id: Int, val name: String, val sources: List<SceneSource>)

@Composable
private fun ScenesPage() {
    var scenes by remember {
        mutableStateOf(
            listOf(
                StudioScene(1, "Starting Soon", listOf(SceneSource(1, "Text", "Starting Soon title"))),
                StudioScene(2, "Main Gameplay", listOf(SceneSource(2, "Screen", "Screen capture"))),
                StudioScene(3, "BRB", listOf(SceneSource(3, "Text", "Be right back"))),
                StudioScene(4, "Ending", listOf(SceneSource(4, "Text", "Thanks for watching")))
            )
        )
    }
    var nextId by remember { mutableStateOf(5) }
    var editingId by remember { mutableStateOf<Int?>(null) }
    var sourceEditorId by remember { mutableStateOf<Int?>(null) }
    val editing = scenes.firstOrNull { it.id == editingId }

    fun updateScene(updated: StudioScene) {
        scenes = scenes.map { if (it.id == updated.id) updated else it }
    }

    if (editing == null) {
        PageFrame("Scenes", "Build separate layouts for every moment of your stream.") {
            Text("YOUR SCENES", color = TextMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            scenes.forEach { scene ->
                Card(
                    modifier = Modifier.fillMaxWidth().clickable { editingId = scene.id },
                    colors = CardDefaults.cardColors(containerColor = Panel),
                    shape = RoundedCornerShape(15.dp)
                ) {
                    Row(Modifier.fillMaxWidth().padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Layers, tint = Accent, contentDescription = null)
                        Column(Modifier.weight(1f).padding(start = 12.dp)) {
                            Text(scene.name, color = Color.White, fontWeight = FontWeight.SemiBold)
                            Text("${scene.sources.size} sources • Tap to edit", color = TextMuted, fontSize = 11.sp)
                        }
                        Text("EDIT  ›", color = Accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Button(
                onClick = {
                    val id = nextId++
                    scenes = scenes + StudioScene(id, "New Scene", emptyList())
                    editingId = id
                },
                colors = ButtonDefaults.buttonColors(containerColor = Accent)
            ) { Icon(Icons.Default.Add, contentDescription = null); Text("  Create scene") }
            InfoCard("Scene editor", "Open any scene to rename it, add sources, edit source names, hide/show sources, and remove items.")
        }
    } else {
        PageFrame("Scene editor", "Editing: ${editing.name}") {
            TextButton(onClick = { editingId = null; sourceEditorId = null }) { Text("‹ Back to all scenes", color = Accent) }
            OutlinedTextField(
                value = editing.name,
                onValueChange = { updateScene(editing.copy(name = it)) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Scene name") },
                singleLine = true
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = {
                    val copyId = nextId++
                    scenes = scenes + editing.copy(id = copyId, name = "${editing.name} Copy")
                    editingId = copyId
                }, colors = ButtonDefaults.buttonColors(containerColor = PanelAlt)) { Text("Duplicate") }
                Button(onClick = {
                    if (scenes.size > 1) {
                        scenes = scenes.filterNot { it.id == editing.id }
                        editingId = null
                    }
                }, enabled = scenes.size > 1, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF8D2630))) { Text("Delete scene") }
            }
            Text("ADD SOURCE", color = TextMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                listOf("Screen", "Camera", "Image").forEach { type ->
                    Button(onClick = {
                        val src = SceneSource(nextId++, type, when(type) {
                            "Screen" -> "Screen capture"
                            "Camera" -> "Camera source"
                            else -> "Image source"
                        })
                        updateScene(editing.copy(sources = editing.sources + src))
                    }, colors = ButtonDefaults.buttonColors(containerColor = PanelAlt)) { Text(type, fontSize = 11.sp) }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                listOf("Text", "Browser").forEach { type ->
                    Button(onClick = {
                        val src = SceneSource(nextId++, type, if (type == "Text") "New text" else "Browser source")
                        updateScene(editing.copy(sources = editing.sources + src))
                    }, colors = ButtonDefaults.buttonColors(containerColor = PanelAlt)) { Text(type, fontSize = 11.sp) }
                }
            }
            Text("SCENE SOURCES", color = TextMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            if (editing.sources.isEmpty()) InfoCard("No sources yet", "Add a source above to start building this scene.")
            editing.sources.forEach { source ->
                Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(13.dp)) {
                    Column(Modifier.fillMaxWidth().padding(13.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Tune, tint = Accent, contentDescription = null)
                            Column(Modifier.weight(1f).padding(start = 9.dp)) {
                                Text(source.name, color = Color.White, fontWeight = FontWeight.SemiBold)
                                Text("${source.type} source", color = TextMuted, fontSize = 10.sp)
                            }
                            Switch(checked = source.visible, onCheckedChange = { visible ->
                                updateScene(editing.copy(sources = editing.sources.map { if (it.id == source.id) it.copy(visible = visible) else it }))
                            })
                        }
                        OutlinedTextField(
                            value = source.name,
                            onValueChange = { name ->
                                updateScene(editing.copy(sources = editing.sources.map { if (it.id == source.id) it.copy(name = name) else it }))
                            },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Source name") },
                            singleLine = true
                        )
                        Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                            TextButton(onClick = {
                                updateScene(editing.copy(sources = editing.sources.filterNot { it.id == source.id }))
                            }) { Text("Remove source", color = Accent) }
                        }
                    }
                }
            }
            InfoCard("Rendering status", "This editor saves scene layout in the current app session. Actual camera, image, browser and text rendering will be connected to the production canvas in a later phase.")
        }
    }
}

@Composable
private fun AudioMixerPage() {
    val context = LocalContext.current
    val engine by StreamEngineBridge.status.collectAsState()
    var micTesting by remember { mutableStateOf(false) }
    var micLevel by remember { mutableStateOf(0f) }
    var micError by remember { mutableStateOf("") }
    var selectedAudioMode by remember { mutableStateOf("Software mode") }
    var micFader by remember { mutableStateOf(0.8f) }
    var systemFader by remember { mutableStateOf(0.7f) }
    var micMuted by remember { mutableStateOf(false) }
    var systemMuted by remember { mutableStateOf(false) }
    var permissionGranted by remember {
        mutableStateOf(context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED)
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        permissionGranted = granted
        if (granted) {
            micError = ""
            micTesting = true
        } else {
            micError = "Microphone permission was denied. Allow it in Android app permissions to test the mic."
        }
    }

    LaunchedEffect(engine.captureActive) {
        if (engine.captureActive) {
            micTesting = false
            StreamEngineBridge.setMicrophoneVolume(if (micMuted) 0f else micFader)
            StreamEngineBridge.setSystemVolume(if (systemMuted) 0f else systemFader)
        }
    }

    LaunchedEffect(micTesting) {
        if (!micTesting) {
            micLevel = 0f
        } else {
            withContext(Dispatchers.IO) {
                var recorder: AudioRecord? = null
                try {
                    val sampleRate = 44100
                    val minBuffer = AudioRecord.getMinBufferSize(
                        sampleRate,
                        AudioFormat.CHANNEL_IN_MONO,
                        AudioFormat.ENCODING_PCM_16BIT
                    )
                    if (minBuffer <= 0) throw IllegalStateException("This device did not provide a supported microphone buffer.")
                    recorder = AudioRecord(
                        MediaRecorder.AudioSource.MIC,
                        sampleRate,
                        AudioFormat.CHANNEL_IN_MONO,
                        AudioFormat.ENCODING_PCM_16BIT,
                        maxOf(minBuffer, 4096)
                    )
                    if (recorder.state != AudioRecord.STATE_INITIALIZED) throw IllegalStateException("The microphone could not be initialized.")
                    recorder.startRecording()
                    val samples = ShortArray(1024)
                    while (currentCoroutineContext().isActive) {
                        val count = recorder.read(samples, 0, samples.size)
                        if (count > 0) {
                            var sum = 0.0
                            for (i in 0 until count) {
                                val value = samples[i].toDouble()
                                sum += value * value
                            }
                            val rms = kotlin.math.sqrt(sum / count).toFloat() / 32768f
                            val normalized = (rms * 5f).coerceIn(0f, 1f)
                            withContext(Dispatchers.Main) { micLevel = normalized }
                        } else if (count < 0) {
                            throw IllegalStateException("Microphone read failed (code $count).")
                        }
                    }
                } catch (error: SecurityException) {
                    withContext(Dispatchers.Main) {
                        micTesting = false
                        micError = "Microphone permission is required. Please allow it and try again."
                    }
                } catch (error: Exception) {
                    withContext(Dispatchers.Main) {
                        micTesting = false
                        micError = error.message ?: "Microphone test could not start."
                    }
                } finally {
                    try { recorder?.stop() } catch (_: Exception) {}
                    recorder?.release()
                }
            }
        }
    }

    PageFrame("Audio mixer", "Test your real microphone input and prepare your audio controls.") {
        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Mic, tint = Accent, contentDescription = null)
                    Text("Microphone test", color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 9.dp))
                    Spacer(Modifier.weight(1f))
                    Text(if (micTesting) "LISTENING" else "STOPPED", color = if (micTesting) Green else TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
                Box(Modifier.fillMaxWidth().height(13.dp).background(PanelAlt, RoundedCornerShape(20.dp))) {
                    Box(Modifier.fillMaxWidth(micLevel.coerceIn(0.02f, 1f)).height(13.dp).background(if (micLevel > 0.8f) Accent else Green, RoundedCornerShape(20.dp)))
                }
                Text(if (micTesting) "Speak normally to see the live input level." else "Start the test and speak to check your microphone.", color = TextMuted, fontSize = 12.sp)
                Button(
                    onClick = {
                        if (micTesting) {
                            micTesting = false
                        } else if (permissionGranted) {
                            micError = ""
                            micTesting = true
                        } else {
                            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Accent)
                ) { Text(if (micTesting) "Stop microphone test" else "Start microphone test") }
                if (micError.isNotBlank()) Text(micError, color = Color(0xFFFF8A80), fontSize = 12.sp)
                Text("The test measures microphone level only. It does not record or upload your voice.", color = TextMuted, fontSize = 11.sp)
            }
        }
        InfoCard("Microphone", "The real microphone input test is available above. Playback monitoring is intentionally off to prevent speaker feedback.")
        InfoCard("System audio", "During screen capture, Android playback capture is mixed with the microphone when the source app permits it. Some apps block playback capture.")
        InfoCard("Mixer status", if (engine.captureActive) "Mixer controls are connected to the active encoder audio source." else "Start screen capture to activate the microphone and supported system-audio mixer.")

        Text("AUDIO MODE", color = TextMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        listOf("Software mode", "External mixer", "Loopback mode").forEach { mode ->
            Row(Modifier.fillMaxWidth().background(if (selectedAudioMode == mode) PanelAlt else Panel, RoundedCornerShape(12.dp)).clickable { selectedAudioMode = mode }.padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(mode, color = Color.White, fontWeight = FontWeight.SemiBold)
                    Text(when (mode) { "Software mode" -> "Uses the built-in encoder mixer for microphone and supported Android playback audio."; "External mixer" -> "External audio-interface routing is not implemented yet."; else -> "A separate loopback routing mode is not implemented yet." }, color = TextMuted, fontSize = 10.sp)
                }
                if (selectedAudioMode == mode) Text("SELECTED", color = Green, fontSize = 9.sp)
            }
        }
        Text("INPUT CHANNELS", color = TextMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(14.dp)) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) { Text("Microphone", color = Color.White, fontWeight = FontWeight.SemiBold); Text("Live level test above • fader controls encoder input", color = TextMuted, fontSize = 10.sp) }
                    Switch(checked = !micMuted, onCheckedChange = { enabled -> micMuted = !enabled; StreamEngineBridge.setMicrophoneVolume(if (enabled) micFader else 0f) })
                }
                Row(verticalAlignment = Alignment.CenterVertically) { Text("Mic level", color = TextMuted, fontSize = 10.sp, modifier = Modifier.weight(1f)); Text("${(micFader * 100).toInt()}%", color = Accent, fontSize = 10.sp) }
                Slider(value = micFader, onValueChange = { micFader = it; StreamEngineBridge.setMicrophoneVolume(if (micMuted) 0f else it) })
            }
        }
        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(14.dp)) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) { Text("System / game audio", color = Color.White, fontWeight = FontWeight.SemiBold); Text("Supported Android playback capture • app policy dependent", color = TextMuted, fontSize = 10.sp) }
                    Switch(checked = !systemMuted, onCheckedChange = { enabled -> systemMuted = !enabled; StreamEngineBridge.setSystemVolume(if (enabled) systemFader else 0f) })
                }
                Row(verticalAlignment = Alignment.CenterVertically) { Text("System level", color = TextMuted, fontSize = 10.sp, modifier = Modifier.weight(1f)); Text("${(systemFader * 100).toInt()}%", color = Accent, fontSize = 10.sp) }
                Slider(value = systemFader, onValueChange = { systemFader = it; StreamEngineBridge.setSystemVolume(if (systemMuted) 0f else it) })
                Text("Playback capture is limited to supported apps and Android capture policy.", color = TextMuted, fontSize = 10.sp)
            }
        }
        InfoCard("Discord / voice chat", "Android normally grants microphone access to one app at a time. A separate Discord app and this studio cannot be assumed to share the mic. External mixer routing or supported device-specific capture needs separate testing.")
        InfoCard("Privacy", "The microphone level test does not record or upload audio. Encoder audio mixing becomes active during screen capture; supported playback audio depends on Android and the source app's capture policy. Dedicated Discord routing is not implemented.")
    }
}

@Composable
private fun ChatPage() {
    var connected by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    PageFrame("Live Chat", "Audience chat workspace.") {
        ToggleCard("Chat connection", if (connected) "Demo connection state" else "Not connected to a platform", connected) { connected = it }
        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(if (connected) "Chat panel ready" else "No messages yet", color = Color.White, fontWeight = FontWeight.Bold)
                Text("YouTube chat API integration will be added with platform authentication.", color = TextMuted, fontSize = 12.sp)
            }
        }
        OutlinedTextField(value = message, onValueChange = { message = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Test message") }, placeholder = { Text("Preview your chat layout") })
        Button(onClick = { message = "" }, enabled = message.isNotBlank(), colors = ButtonDefaults.buttonColors(containerColor = Accent)) { Text("Clear test message") }
    }
}

@Composable
private fun OverlaysPage() {
    var showTitle by remember { mutableStateOf(true) }
    var showAlerts by remember { mutableStateOf(true) }
    var showChat by remember { mutableStateOf(false) }
    PageFrame("Overlays", "Choose which visual elements belong in your scene.") {
        ToggleCard("Stream title", "Title overlay visibility", showTitle) { showTitle = it }
        ToggleCard("Alerts", "New follower and event alert layer", showAlerts) { showAlerts = it }
        ToggleCard("Chat overlay", "On-screen chat layer", showChat) { showChat = it }
        InfoCard("Overlay preview", listOfNotNull(if (showTitle) "Title" else null, if (showAlerts) "Alerts" else null, if (showChat) "Chat" else null).joinToString(" • ").ifBlank { "No overlays selected" })
        InfoCard("Overlay renderer", "These switches configure the Phase 1 interface state. Browser sources, animated alerts and live rendering will follow later.")
    }
}

@Composable
private fun RecordingsPage() {
    val context = LocalContext.current
    val engine by StreamEngineBridge.status.collectAsState()
    PageFrame("Recordings", "Local MP4 recording controls.") {
        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Default.VideoLibrary, contentDescription = null, tint = Accent, modifier = Modifier.size(34.dp))
                Text(if (engine.recording) "RECORDING" else "Recorder ready", color = if (engine.recording) Green else Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text(engine.message, color = TextMuted, fontSize = 12.sp)
                Button(
                    onClick = { if (engine.recording) StreamEngineBridge.stopRecording(context) else StreamEngineBridge.startRecording(context) },
                    enabled = engine.captureActive,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Accent)
                ) { Text(if (engine.recording) "Stop recording" else "Start MP4 recording") }
            }
        }
        InfoCard("Save location", "Recordings are saved in the app-specific Movies/ALEX-LIVE-STUDIO folder on this device. Start screen capture before recording.")
    }
}

@Composable
private fun DestinationsPage() {
    val context = LocalContext.current
    val engine by StreamEngineBridge.status.collectAsState()
    var destination by remember { mutableStateOf("YouTube") }
    var streamKey by remember { mutableStateOf("") }
    var serverUrl by remember { mutableStateOf("") }
    var showKey by remember { mutableStateOf(false) }
    val endpoint = if (destination == "YouTube") {
        "rtmps://a.rtmps.youtube.com/live2/${streamKey.trim()}"
    } else {
        "${serverUrl.trim().trimEnd('/')}/${streamKey.trim()}"
    }
    val validEndpoint = streamKey.isNotBlank() && (destination == "YouTube" || serverUrl.startsWith("rtmp://", true) || serverUrl.startsWith("rtmps://", true))
    PageFrame("Destinations", "RTMP / RTMPS publishing output.") {
        listOf("YouTube", "Custom RTMP").forEach { option ->
            Row(Modifier.fillMaxWidth().background(if (destination == option) PanelAlt else Panel, RoundedCornerShape(13.dp)).clickable { destination = option }.padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(option, color = Color.White, modifier = Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                if (destination == option) Text("SELECTED", color = Green, fontSize = 10.sp)
            }
        }
        if (destination == "Custom RTMP") {
            OutlinedTextField(value = serverUrl, onValueChange = { serverUrl = it }, modifier = Modifier.fillMaxWidth(), label = { Text("RTMP server URL") }, placeholder = { Text("rtmps://server/app") }, singleLine = true)
        } else {
            InfoCard("YouTube Live", "Paste the stream key from your YouTube Live control room. Account linking and chat integration are not included.")
        }
        OutlinedTextField(
            value = streamKey,
            onValueChange = { streamKey = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Stream key") },
            placeholder = { Text("Paste your private stream key") },
            singleLine = true,
            visualTransformation = if (showKey) androidx.compose.ui.text.input.VisualTransformation.None else androidx.compose.ui.text.input.PasswordVisualTransformation(),
            trailingIcon = { TextButton(onClick = { showKey = !showKey }) { Text(if (showKey) "Hide" else "Show") } }
        )
        Text("Your stream key is kept only in this screen's memory and is not saved by the app. Never share it or post screenshots showing it.", color = TextMuted, fontSize = 11.sp)
        Text(engine.message, color = if (engine.streaming) Green else TextMuted, fontSize = 12.sp)
        Button(
            onClick = { StreamEngineBridge.startStream(context, endpoint) },
            enabled = validEndpoint && engine.captureActive && !engine.streaming,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = Accent)
        ) { Text("GO LIVE") }
        OutlinedButton(
            onClick = { StreamEngineBridge.stopStream(context) },
            enabled = engine.streaming,
            modifier = Modifier.fillMaxWidth()
        ) { Text("End stream") }
        if (!engine.captureActive) InfoCard("Before going live", "Start screen capture in Studio first. Android will ask for screen-sharing permission.")
        InfoCard("Privacy", "The stream key is passed to the local encoder service only when you press Go Live. No account login or cloud storage is used.")
    }
}

@Composable
private fun SettingsPage() {
    var notifications by remember { mutableStateOf(true) }
    var keepScreenOn by remember { mutableStateOf(true) }
    var quality by remember { mutableStateOf(0.6f) }
    PageFrame("Settings", "App preferences and defaults.") {
        ToggleCard("Notifications", "Show app status notifications when supported", notifications) { notifications = it }
        ToggleCard("Keep screen awake", "Preference for future studio sessions", keepScreenOn) { keepScreenOn = it }
        SliderCard("Default quality preference", quality) { quality = it }
        InfoCard("App version", "ALEX LIVE STUDIO 1.0.0 • Phase 1 foundation")
        InfoCard("About", "Built for Android phones and tablets. The interface adapts to wider tablet layouts.")
    }
}

@Composable
private fun AiToolsPage() {
    PageFrame("AI Tools", "Creative assistance workspace • visual design preview") {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Card(Modifier.weight(1f), colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("AI", color = Accent, fontSize = 24.sp, fontWeight = FontWeight.Black)
                    Text("ASSISTANT", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                    Text("Studio helper workspace", color = TextMuted, fontSize = 10.sp)
                }
            }
            Card(Modifier.weight(1f), colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("CC", color = Accent, fontSize = 24.sp, fontWeight = FontWeight.Black)
                    Text("CAPTIONS", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                    Text("Caption design workspace", color = TextMuted, fontSize = 10.sp)
                }
            }
        }
        InfoCard("Smart titles", "A dedicated layout for stream title and description suggestions.")
        InfoCard("Voice & cleanup", "A future workspace for supported voice enhancement and noise cleanup.")
        InfoCard("Highlights", "A future workspace for reviewing and organizing stream highlights.")
        InfoCard("Design status", "This is the first visual structure pass. AI processing and external services are not connected.")
    }
}

@Composable
private fun AvatarsPage() {
    PageFrame("Avatars", "Avatar library and scene placement workspace") {
        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.fillMaxWidth().padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.size(92.dp).background(Color(0xFF30202A), CircleShape), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Videocam, contentDescription = null, tint = Accent, modifier = Modifier.size(42.dp))
                }
                Text("AVATAR PREVIEW", color = Color.White, fontWeight = FontWeight.Black)
                Text("Your selected avatar will appear here", color = TextMuted, fontSize = 11.sp)
            }
        }
        Text("AVATAR LIBRARY", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
        InfoCard("My avatars", "A library area for imported and saved avatar assets.")
        InfoCard("Placement", "Position, scale and visibility controls will be arranged here.")
        InfoCard("Scene integration", "Avatar-to-scene rendering is not connected in this design pass.")
    }
}

@Composable
private fun AdminConsolePage() {
    PageFrame("Admin Console", "App health and workspace administration") {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Card(Modifier.weight(1f), colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(14.dp)) {
                Column(Modifier.padding(13.dp)) {
                    Text("APP", color = TextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    Text("2.0", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Black)
                    Text("Design workspace", color = TextMuted, fontSize = 9.sp)
                }
            }
            Card(Modifier.weight(1f), colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(14.dp)) {
                Column(Modifier.padding(13.dp)) {
                    Text("ENGINE", color = TextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    Text("STATUS", color = Accent, fontSize = 18.sp, fontWeight = FontWeight.Black)
                    Text("Live status shown in Studio", color = TextMuted, fontSize = 9.sp)
                }
            }
        }
        InfoCard("Permissions", "A central place for reviewing camera, microphone and screen-capture permission states.")
        InfoCard("Storage", "A future overview for recordings and local app storage.")
        InfoCard("Configuration", "A future workspace for app preferences, backups and diagnostics.")
    }
}

@Composable
private fun DiagnosticsPage() {
    val engine by StreamEngineBridge.status.collectAsState()
    PageFrame("Diagnostics", "System overview and troubleshooting workspace") {
        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text("MEDIA ENGINE", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
                Text(if (engine.ready) "READY" else "STANDBY", color = if (engine.ready) Green else TextMuted, fontSize = 22.sp, fontWeight = FontWeight.Black)
                Text(engine.message, color = TextMuted, fontSize = 11.sp)
            }
        }
        InfoCard("Capture test", "A dedicated guided test area for screen-capture permission and preview checks.")
        InfoCard("Audio test", "A dedicated guided test area for microphone and supported playback input checks.")
        InfoCard("Network & encoder", "A future workspace for connection, bitrate, frame-rate and encoder diagnostics.")
        InfoCard("Logs", "A future area for collecting app and service error details.")
    }
}

@Composable
private fun MorePage(onNavigate: (String) -> Unit) {
    PageFrame("More tools", "Additional studio pages.") {
        pages.filter { it.id !in listOf("home", "studio", "scenes", "audio") }.forEach { item ->
            ClickableRow(item.title, "Open ${item.title.lowercase()}", item.icon) { onNavigate(item.id) }
        }
    }
}

@Composable
private fun ClickableRow(title: String, subtitle: String, icon: ImageVector, onClick: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth().clickable(onClick = onClick), colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(15.dp)) {
        Row(Modifier.padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = Accent)
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text(title, color = Color.White, fontWeight = FontWeight.SemiBold)
                Text(subtitle, color = TextMuted, fontSize = 11.sp)
            }
            Text("›", color = Accent, fontSize = 24.sp)
        }
    }
}

@Composable
internal fun InfoCard(title: String, message: String) {
    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(15.dp)) {
        Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(title, color = Color.White, fontWeight = FontWeight.SemiBold)
            Text(message, color = TextMuted, fontSize = 12.sp)
        }
    }
}

@Composable
private fun ToggleCard(title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(15.dp)) {
        Row(Modifier.fillMaxWidth().padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, color = Color.White, fontWeight = FontWeight.SemiBold)
                Text(subtitle, color = TextMuted, fontSize = 11.sp)
            }
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}

@Composable
private fun SliderCard(title: String, value: Float, onValueChange: (Float) -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(15.dp)) {
        Column(Modifier.fillMaxWidth().padding(15.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, color = Color.White, modifier = Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                Text("${(value * 100).toInt()}%", color = Accent, fontWeight = FontWeight.Bold)
            }
            Slider(value = value, onValueChange = onValueChange)
        }
    }
}
