package com.alexlive.studio

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val B=Color(0xFF090812); private val P=Color(0xFF141222); private val P2=Color(0xFF1C1830)
private val E=Color(0xFF25203A); private val A=Color(0xFF853BFF); private val L=Color(0xFFB36BFF)
private val T=Color(0xFFF4F0FF); private val M=Color(0xFFAAA3BD); private val G=Color(0xFF4AD69A)
private val R=Color(0xFFFF647C); private val W=Color(0xFFFFC15A)
private data class Nav(val id:String,val name:String,val icon:ImageVector)
private val navs=listOf(Nav("studio","Studio",Icons.Default.Videocam),Nav("scenes","Scenes & Overlays",Icons.Default.Layers),Nav("sources","Sources",Icons.Default.Tune),Nav("audio","Audio Mixer",Icons.Default.Mic),Nav("stream","Streaming Settings",Icons.Default.CloudUpload),Nav("recordings","Recording Manager",Icons.Default.VideoLibrary),Nav("settings","Settings",Icons.Default.Settings))

@Composable internal fun V3ApplicationShell(isCapturing:Boolean,captureMessage:String,onStartCapture:()->Unit,onStopCapture:()->Unit) {
 var page by remember{mutableStateOf("studio")}
 val defaultSceneNames = remember { listOf("Starting Soon","Main Gameplay","Webcam","Just Chatting","BRB","Ending") }
 val ctx=LocalContext.current
 SceneRepositoryV3.initialize(ctx, defaultSceneNames)
 val sceneState by SceneRepositoryV3.state.collectAsState()
 val scenes = sceneState.documents.map { it.name }
 val scene = sceneState.activeScene?.name ?: scenes.firstOrNull().orEmpty()
 var micMute by remember{mutableStateOf(false)};var sysMute by remember{mutableStateOf(false)}
 var bubble by remember{mutableStateOf(true)};var menu by remember{mutableStateOf(false)}
 var chat by remember{mutableStateOf(false)};var sound by remember{mutableStateOf(false)};var test by remember{mutableStateOf(false)}
 var chatDemo by remember{mutableStateOf(false)};var pad by remember{mutableStateOf("")}
 val engine by StreamEngineBridge.status.collectAsState();val wide=LocalConfiguration.current.screenWidthDp>=850
 MaterialTheme(colorScheme=darkColorScheme(background=B,surface=P,primary=A,secondary=L,onSurface=T,onBackground=T)){
  Row(Modifier.fillMaxSize().background(B)){
   Column(Modifier.width(if(wide)218.dp else 176.dp).fillMaxHeight().background(P).border(1.dp,P2).padding(10.dp),verticalArrangement=Arrangement.spacedBy(7.dp)){
    Row(verticalAlignment=Alignment.CenterVertically,modifier=Modifier.padding(6.dp)){Box(Modifier.size(34.dp).background(A,RoundedCornerShape(10.dp)),contentAlignment=Alignment.Center){Text("A",color=T,fontWeight=FontWeight.Black,fontSize=20.sp)};Column(Modifier.padding(start=9.dp)){Text("ALEX LIVE",color=T,fontWeight=FontWeight.Black,fontSize=13.sp);Text("STUDIO V3",color=L,fontSize=9.sp,fontWeight=FontWeight.Bold)}}
    HorizontalDivider(color=P2);Text("WORKSPACE",color=M,fontSize=9.sp,fontWeight=FontWeight.Bold)
    navs.forEach{n->Row(Modifier.fillMaxWidth().height(43.dp).background(if(page==n.id)P2 else Color.Transparent,RoundedCornerShape(9.dp)).then(if(page==n.id)Modifier.border(1.dp,A.copy(.6f),RoundedCornerShape(9.dp))else Modifier).clickable{page=n.id}.padding(horizontal=9.dp),verticalAlignment=Alignment.CenterVertically){Icon(n.icon,null,tint=if(page==n.id)L else M,modifier=Modifier.size(18.dp));Text(n.name,color=if(page==n.id)T else M,fontSize=if(wide)12.sp else 10.sp,fontWeight=if(page==n.id)FontWeight.Bold else FontWeight.Normal,modifier=Modifier.padding(start=9.dp))}}
    Spacer(Modifier.weight(1f));Text("QUICK TOOLS",color=M,fontSize=9.sp,fontWeight=FontWeight.Bold)
    TextButton(onClick={chat=true}){Icon(Icons.Default.Chat,null,tint=L);Text("Live Chat",color=T)}
    TextButton(onClick={sound=true}){Icon(Icons.Default.GraphicEq,null,tint=L);Text("Soundboard",color=T)}
    TextButton(onClick={test=true}){Icon(Icons.Default.MonitorHeart,null,tint=L);Text("Stream Test",color=T)}
    Text("V3 • Android",color=M,fontSize=9.sp)
   }
   Column(Modifier.weight(1f).fillMaxHeight()){
    Row(Modifier.fillMaxWidth().height(52.dp).background(P2).padding(horizontal=15.dp),verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){Text(navs.first{it.id==page}.name,color=T,fontWeight=FontWeight.Bold,fontSize=14.sp);Text("ALEX LIVE STUDIO • PRODUCTION WORKSPACE",color=M,fontSize=8.sp)};Pill(if(engine.streaming)"LIVE" else "OFFLINE",if(engine.streaming)R else M);Spacer(Modifier.width(7.dp));Pill(if(engine.recording)"REC" else "REC OFF",if(engine.recording)R else M);Spacer(Modifier.width(7.dp));Pill(if(isCapturing)"CAPTURE" else "NO CAPTURE",if(isCapturing)G else M)}
    Box(Modifier.weight(1f).fillMaxWidth()){
     when(page){
      "studio"->StudioV3(isCapturing,captureMessage,onStartCapture,onStopCapture,scene,{SceneRepositoryV3.selectSceneByName(it)},engine.streaming,engine.recording,{if(engine.recording)StreamEngineBridge.stopRecording(ctx)else StreamEngineBridge.startRecording(ctx)},{chat=true},{sound=true},{test=true})
      "scenes"->ScenesEditorV3(scenes,scene,{},{SceneRepositoryV3.selectSceneByName(it)})
      "sources"->SourcesV3(isCapturing,onStartCapture,onStopCapture)
      "audio"->AudioV3(micMute,{micMute=it;StreamEngineBridge.setMicrophoneVolume(if(it)0f else 1f)},sysMute,{sysMute=it;StreamEngineBridge.setSystemVolume(if(it)0f else 1f)},{StreamEngineBridge.setMicrophoneVolume(it)},{StreamEngineBridge.setSystemVolume(it)})
      "stream"->StreamingV3(isCapturing,engine.streaming,ctx)
      "recordings"->RecordingsV3(isCapturing,engine.recording,engine.message){if(engine.recording)StreamEngineBridge.stopRecording(ctx)else StreamEngineBridge.startRecording(ctx)}
      "settings"->SettingsV3(bubble){bubble=it}
     }
     if(bubble)Box(Modifier.align(Alignment.BottomEnd).padding(16.dp)){
      Box(Modifier.size(54.dp).background(A,CircleShape).border(1.dp,L,CircleShape).clickable{menu=!menu},contentAlignment=Alignment.Center){Icon(Icons.Default.Tune,null,tint=T,modifier=Modifier.size(22.dp))}
      DropdownMenu(menu,{menu=false},modifier=Modifier.background(P2)){
       DropdownMenuItem(text={Text("Open Studio")},onClick={page="studio";menu=false})
       DropdownMenuItem(text={Text(if(isCapturing)"Stop Capture" else "Start Capture")},onClick={if(isCapturing)onStopCapture()else onStartCapture();menu=false})
       DropdownMenuItem(text={Text("Scenes: $scene")},onClick={page="scenes";menu=false})
       DropdownMenuItem(text={Text("Live Chat")},onClick={chat=true;menu=false})
       DropdownMenuItem(text={Text("Soundboard")},onClick={sound=true;menu=false})
      }
     }
    }
   }
  }
  if(chat)ToolDialog("Live Chat Manager","Platform API authentication is not connected",{chat=false}){
   var filter by remember{mutableStateOf("All")};Row(horizontalArrangement=Arrangement.spacedBy(5.dp)){listOf("All","YouTube","Twitch","Facebook").forEach{FilterChip(filter==it,{filter=it},label={Text(it)})}}
   Text(if(chatDemo)"Demo connection enabled" else "No platform connected",color=M);Button(onClick={chatDemo=!chatDemo}){Text(if(chatDemo)"Disable demo" else "Preview connection state")};Text("Unified feed, moderation and platform auth require integration.",color=M,fontSize=11.sp)
  }
  if(sound)ToolDialog("Custom Soundboard","UI prototype • no stream audio routing claimed",{sound=false}){
   listOf("Intro","Hype","Alert","BRB","Outro","Custom").chunked(3).forEach{r->Row(horizontalArrangement=Arrangement.spacedBy(7.dp)){r.forEach{p->Button(onClick={pad=p},modifier=Modifier.weight(1f)){Text(p,fontSize=10.sp)}}}}
   Text(if(pad.isBlank())"Choose a pad." else "Selected: $pad",color=L);Text("Audio import, playback engine and stream routing are pending.",color=M,fontSize=11.sp)
  }
  if(test)ToolDialog("Stream Test & Monitoring","Real device metrics only",{test=false}){
   Info("Screen capture",if(isCapturing)"Active" else "Not started",if(isCapturing)G else W);Info("Encoder",if(engine.streaming)"Streaming" else "Idle",if(engine.streaming)G else M);Info("Recording",if(engine.recording)"Recording" else "Idle",if(engine.recording)G else M);Info("Upload / dropped frames","Not measured",M)
  }
 }
}

@Composable private fun Pill(label:String,c:Color){Row(Modifier.background(E,CircleShape).padding(horizontal=8.dp,vertical=5.dp),verticalAlignment=Alignment.CenterVertically){Box(Modifier.size(6.dp).background(c,CircleShape));Text(" $label",color=c,fontSize=8.sp,fontWeight=FontWeight.Bold)}}
@Composable private fun Panel(modifier:Modifier=Modifier,content:@Composable ColumnScope.()->Unit){Column(modifier.background(P,RoundedCornerShape(12.dp)).border(1.dp,P2,RoundedCornerShape(12.dp)).padding(12.dp),verticalArrangement=Arrangement.spacedBy(9.dp),content=content)}
@Composable private fun Info(label:String,value:String,color:Color=M){Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){Text(label,color=M,fontSize=10.sp,modifier=Modifier.weight(1f));Text(value,color=color,fontSize=10.sp,fontWeight=FontWeight.SemiBold)}}
@Composable private fun Action(label:String,icon:ImageVector,color:Color=A,click:()->Unit,modifier:Modifier=Modifier){Button(onClick=click,modifier=modifier.heightIn(min=40.dp),colors=ButtonDefaults.buttonColors(containerColor=color),shape=RoundedCornerShape(9.dp),contentPadding=PaddingValues(8.dp)){Icon(icon,null,modifier=Modifier.size(15.dp));Spacer(Modifier.width(5.dp));Text(label,fontSize=10.sp,maxLines=1)}}
@Composable private fun Metric(label:String,value:String,modifier:Modifier=Modifier){Panel(modifier){Text(label,color=M,fontSize=8.sp,fontWeight=FontWeight.Bold);Text(value,color=T,fontWeight=FontWeight.Bold,fontSize=12.sp)}}

@Composable private fun StudioV3(c:Boolean,msg:String,start:()->Unit,stop:()->Unit,scene:String,setScene:(String)->Unit,streaming:Boolean,rec:Boolean,toggleRec:()->Unit,chat:()->Unit,sound:()->Unit,test:()->Unit){
 Column(Modifier.fillMaxSize().padding(13.dp),verticalArrangement=Arrangement.spacedBy(9.dp)){
  Row(Modifier.weight(1f),horizontalArrangement=Arrangement.spacedBy(9.dp)){
   Column(Modifier.weight(2.5f),verticalArrangement=Arrangement.spacedBy(8.dp)){
    Panel(Modifier.weight(1f).fillMaxWidth()){Box(Modifier.fillMaxSize().background(Color(0xFF080710),RoundedCornerShape(8.dp)),contentAlignment=Alignment.Center){Column(horizontalAlignment=Alignment.CenterHorizontally){Icon(Icons.Default.Monitor,null,tint=A,modifier=Modifier.size(44.dp));Text(if(c)"SCREEN CAPTURE ACTIVE" else "LIVE PREVIEW CANVAS",color=T,fontWeight=FontWeight.Bold);Text("Scene • $scene",color=L,fontSize=10.sp);Text("Preview compositor integration pending",color=M,fontSize=10.sp)}}}
    Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){Action(if(c)"Stop Capture" else "Start Capture",Icons.Default.ScreenShare,if(c)R else A,if(c)stop else start,Modifier.weight(1f));Action(if(rec)"Stop REC" else "Record",Icons.Default.FiberManualRecord,E,toggleRec,Modifier.weight(1f));Action("Chat",Icons.Default.Chat,E,chat,Modifier.weight(1f));Action("Sound",Icons.Default.GraphicEq,E,sound,Modifier.weight(1f))}
    Text(msg,color=M,fontSize=10.sp)
   }
   Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(8.dp)){
    Panel(Modifier.weight(1f)){Text("LIVE STATUS",color=M,fontSize=10.sp,fontWeight=FontWeight.Bold);Info("Stream",if(streaming)"Live" else "Offline",if(streaming)R else M);Info("Capture",if(c)"Active" else "Off",if(c)G else W);Info("Recording",if(rec)"Active" else "Off",if(rec)R else M);Info("Viewers","—");Info("Bitrate / FPS","—")}
    Panel(Modifier.weight(1f)){Text("ACTIVE SCENE",color=M,fontSize=10.sp,fontWeight=FontWeight.Bold);Text(scene,color=T,fontWeight=FontWeight.Bold,fontSize=17.sp);listOf("Starting Soon","Main Gameplay","BRB").forEach{TextButton(onClick={setScene(it)},contentPadding=PaddingValues(0.dp)){Text(it,color=if(scene==it)L else M,fontSize=10.sp)}}}
    Action("Stream Test",Icons.Default.MonitorHeart,E,test,Modifier.fillMaxWidth())
   }
  }
  Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){Metric("CONNECTION",if(c)"Capture active" else "Offline",Modifier.weight(1f));Metric("VIEWERS","—",Modifier.weight(1f));Metric("DROPPED FRAMES","—",Modifier.weight(1f));Metric("CPU / RAM","Unavailable",Modifier.weight(1f))}
 }
}

@Composable private fun ScenesV3(names:List<String>,active:String,setNames:(List<String>)->Unit,setActive:(String)->Unit){
 var selected by remember{mutableStateOf(active)};LaunchedEffect(active){selected=active};var name by remember{mutableStateOf("")};var title by remember{mutableStateOf(true)};var alerts by remember{mutableStateOf(false)}
 Row(Modifier.fillMaxSize().padding(12.dp),horizontalArrangement=Arrangement.spacedBy(9.dp)){
  Panel(Modifier.weight(1f).fillMaxHeight()){Text("SCENES",color=L,fontWeight=FontWeight.Bold,fontSize=10.sp);LazyColumn(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(5.dp)){items(names){n->Text(n,color=T,modifier=Modifier.fillMaxWidth().background(if(n==selected)P2 else E,RoundedCornerShape(7.dp)).clickable{selected=n}.padding(10.dp),fontSize=11.sp)}};OutlinedTextField(name,{name=it},label={Text("Scene name")},singleLine=true);Button(onClick={if(name.isNotBlank()){setNames(names+name.trim());selected=name.trim();name=""}}){Text("Create")};OutlinedButton(onClick={if(names.size>1){val remaining=names.filterNot{it==selected};selected=remaining.first();setNames(remaining);setActive(selected)}},enabled=names.size>1){Text("Delete")}}
  Panel(Modifier.weight(2.2f).fillMaxHeight()){Text("PREVIEW CANVAS",color=M,fontSize=10.sp);Box(Modifier.weight(1f).fillMaxWidth().background(Color(0xFF080710),RoundedCornerShape(8.dp)),contentAlignment=Alignment.Center){Column(horizontalAlignment=Alignment.CenterHorizontally){Icon(Icons.Default.Layers,null,tint=A,modifier=Modifier.size(38.dp));Text(selected,color=T,fontWeight=FontWeight.Bold);Text("Renderer connection pending",color=M,fontSize=10.sp)}};Row(horizontalArrangement=Arrangement.spacedBy(7.dp)){Action("Set Active",Icons.Default.CheckCircle,A,{setActive(selected)},Modifier.weight(1f));Action("Duplicate",Icons.Default.ContentCopy,E,{setNames(names+"$selected Copy")},Modifier.weight(1f))};Text("TIMELINE",color=M,fontSize=10.sp);Text("Overlay track   •   Media track   •   Audio track",color=L,fontSize=10.sp)}
  Panel(Modifier.weight(1f).fillMaxHeight()){Text("OVERLAY PROPERTIES",color=M,fontSize=10.sp);Info("Scene",selected,L);Row(verticalAlignment=Alignment.CenterVertically){Text("Title",color=T,modifier=Modifier.weight(1f));Switch(title,{title=it})};Row(verticalAlignment=Alignment.CenterVertically){Text("Alerts",color=T,modifier=Modifier.weight(1f));Switch(alerts,{alerts=it})};Text("Position, crop, animation and transforms need renderer integration.",color=M,fontSize=10.sp)}
 }
}

@Composable private fun SourcesV3(c:Boolean,start:()->Unit,stop:()->Unit){
 var selected by remember{mutableStateOf("Screen Capture")};var camera by remember{mutableStateOf(false)};var image by remember{mutableStateOf(false)}
 Row(Modifier.fillMaxSize().padding(12.dp),horizontalArrangement=Arrangement.spacedBy(9.dp)){
  Panel(Modifier.weight(1f).fillMaxHeight()){Text("SOURCE LIST",color=M,fontSize=10.sp);listOf("Screen Capture","Microphone","Camera","Image / GIF","Text","Media File","Browser").forEach{Text(it,color=if(it==selected)L else T,modifier=Modifier.fillMaxWidth().clickable{selected=it}.padding(10.dp),fontSize=11.sp)}}
  Panel(Modifier.weight(2f).fillMaxHeight()){Text("SOURCE PREVIEW",color=M,fontSize=10.sp);Box(Modifier.weight(1f).fillMaxWidth().background(Color(0xFF080710),RoundedCornerShape(8.dp)),contentAlignment=Alignment.Center){Column(horizontalAlignment=Alignment.CenterHorizontally){Icon(Icons.Default.ScreenshotMonitor,null,tint=A,modifier=Modifier.size(40.dp));Text(selected,color=T);Text("Android capture permissions apply",color=M,fontSize=10.sp)}};if(selected=="Screen Capture")Action(if(c)"Stop capture" else "Start capture",Icons.Default.ScreenShare,A,{if(c)stop()else start()},Modifier.fillMaxWidth());if(selected=="Camera")Row(verticalAlignment=Alignment.CenterVertically){Text("Camera enabled (UI state)",color=T,modifier=Modifier.weight(1f));Switch(camera,{camera=it})};if(selected=="Image / GIF")Row(verticalAlignment=Alignment.CenterVertically){Text("Image visible (UI state)",color=T,modifier=Modifier.weight(1f));Switch(image,{image=it})};Text("Camera/image/media preview and picker not wired in this screen.",color=M,fontSize=10.sp)}
  Panel(Modifier.weight(1f).fillMaxHeight()){Text("PROPERTIES",color=M,fontSize=10.sp);Info("Source",selected,L);Info("Position","0, 0");Info("Scale","100%");Info("Rotation","0°");Text("Transform editor pending.",color=M,fontSize=10.sp)}
 }
}

@Composable private fun AudioV3(mm:Boolean,setMm:(Boolean)->Unit,sm:Boolean,setSm:(Boolean)->Unit,setMicGain:(Float)->Unit,setSysGain:(Float)->Unit){
 Row(Modifier.fillMaxSize().padding(12.dp),horizontalArrangement=Arrangement.spacedBy(9.dp)){AudioChannel("MICROPHONE","Android RECORD_AUDIO",mm,setMm,setMicGain,Modifier.weight(1f));AudioChannel("SYSTEM / GAME AUDIO","Playback capture policy dependent",sm,setSm,setSysGain,Modifier.weight(1f));Panel(Modifier.weight(1f).fillMaxHeight()){Text("ROUTING",color=M,fontSize=10.sp);Info("Mode","Software",L);Info("Monitoring","Off",W);Info("Sample rate","Engine-defined");Text("Noise suppression, gate, compressor, EQ and limiter are not yet wired.",color=M,fontSize=10.sp);Text("Other apps may restrict microphone and playback capture.",color=M,fontSize=10.sp)}}
}
@Composable private fun AudioChannel(title:String,sub:String,mute:Boolean,onMute:(Boolean)->Unit,onGain:(Float)->Unit,mod:Modifier){var gain by remember{mutableFloatStateOf(.8f)};Panel(mod.fillMaxHeight()){Text(title,color=T,fontWeight=FontWeight.Bold,fontSize=11.sp);Text(sub,color=M,fontSize=9.sp);Box(Modifier.fillMaxWidth().height(12.dp).background(E,CircleShape)){Box(Modifier.fillMaxWidth(if(mute)0f else .45f).fillMaxHeight().background(if(mute)M else G,CircleShape))};Slider(gain,{gain=it;onGain(it)});Text("Gain "+(gain*100).toInt()+"%",color=M,fontSize=10.sp);Row(verticalAlignment=Alignment.CenterVertically){Text("Mute",color=T,modifier=Modifier.weight(1f));Switch(mute,onMute)}}}

@Composable private fun StreamingV3(c:Boolean,live:Boolean,ctx:Context){
 var platform by remember{mutableStateOf("YouTube")};var server by remember{mutableStateOf("rtmps://a.rtmps.youtube.com/live2")};var key by remember{mutableStateOf("")};var reveal by remember{mutableStateOf(false)}
 Row(Modifier.fillMaxSize().padding(14.dp),horizontalArrangement=Arrangement.spacedBy(10.dp)){
  Panel(Modifier.weight(1.5f).fillMaxHeight()){Text("DESTINATION",color=M,fontSize=10.sp);Row(horizontalArrangement=Arrangement.spacedBy(4.dp)){listOf("YouTube","Twitch","Facebook","Custom RTMP").forEach{FilterChip(platform==it,{platform=it},label={Text(it,fontSize=9.sp)})}};OutlinedTextField(server,{server=it},modifier=Modifier.fillMaxWidth(),label={Text("RTMP Server")},singleLine=true);OutlinedTextField(key,{key=it},modifier=Modifier.fillMaxWidth(),label={Text("Stream key")},singleLine=true,visualTransformation=if(reveal)androidx.compose.ui.text.input.VisualTransformation.None else PasswordVisualTransformation(),trailingIcon={TextButton(onClick={reveal=!reveal}){Text(if(reveal)"Hide" else "Show")}});Text("Key remains in screen memory only.",color=W,fontSize=10.sp)}
  Panel(Modifier.weight(1f).fillMaxHeight()){Text("OUTPUT STATUS",color=M,fontSize=10.sp);Info("Platform",platform,L);Info("Capture",if(c)"Ready" else "Required",if(c)G else W);Info("Stream",if(live)"Live" else "Offline",if(live)R else M);Action("Start Stream",Icons.Default.PlayArrow,A,{if(c&&key.isNotBlank())StreamEngineBridge.startStream(ctx,server.trimEnd('/')+"/"+key.trim())},Modifier.fillMaxWidth());Action("End Stream",Icons.Default.Stop,R,{StreamEngineBridge.stopStream(ctx)},Modifier.fillMaxWidth());Text("Valid capture and stream key required. OAuth/chat integrations not included.",color=M,fontSize=10.sp)}
 }
}

@Composable private fun RecordingsV3(c:Boolean,rec:Boolean,msg:String,toggle:()->Unit){Column(Modifier.fillMaxSize().padding(14.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){Metric("RECORDER",if(rec)"Recording" else "Ready",Modifier.weight(1f));Metric("FORMAT","MP4",Modifier.weight(1f));Metric("STORAGE","App-managed",Modifier.weight(1f))};Panel(Modifier.fillMaxSize()){Icon(Icons.Default.VideoLibrary,null,tint=A,modifier=Modifier.size(32.dp));Text(if(rec)"Recording in progress" else "No recording history loaded",color=T,fontSize=18.sp,fontWeight=FontWeight.Bold);Text(msg,color=M,fontSize=11.sp);Action(if(rec)"Stop Recording" else "Start MP4 Recording",Icons.Default.FiberManualRecord,if(rec)R else A,toggle,Modifier.fillMaxWidth());if(!c)Text("Start screen capture before recording.",color=W,fontSize=10.sp);Text("Existing MP4 engine reused. History list, thumbnails, rename, share and delete remain pending.",color=M,fontSize=10.sp)}}}

@Composable private fun SettingsV3(b:Boolean,setB:(Boolean)->Unit){var notify by remember{mutableStateOf(true)};var awake by remember{mutableStateOf(true)};Column(Modifier.fillMaxSize().padding(14.dp),verticalArrangement=Arrangement.spacedBy(9.dp)){Panel(Modifier.fillMaxWidth()){Text("GENERAL",color=L,fontSize=10.sp,fontWeight=FontWeight.Bold);Setting("Notifications","Foreground service notifications",notify){notify=it};Setting("Keep screen awake","Session preference",awake){awake=it}};Panel(Modifier.fillMaxWidth()){Text("STUDIO CONTROLS",color=L,fontSize=10.sp,fontWeight=FontWeight.Bold);Setting("Floating control bubble","Small purple quick-control icon",b,setB)};Panel(Modifier.fillMaxWidth()){Text("ABOUT",color=L,fontSize=10.sp,fontWeight=FontWeight.Bold);Info("Application","ALEX LIVE STUDIO");Info("Design system","Purple / Black",L);Info("UI framework","Jetpack Compose")}}}
@Composable private fun Setting(title:String,sub:String,value:Boolean,onChange:(Boolean)->Unit){Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){Text(title,color=T,fontSize=12.sp);Text(sub,color=M,fontSize=9.sp)};Switch(value,onChange)}}
@Composable private fun ToolDialog(title:String,subtitle:String,close:()->Unit,content:@Composable ColumnScope.()->Unit){AlertDialog(onDismissRequest=close,containerColor=P,title={Column{Text(title,color=T,fontWeight=FontWeight.Bold);Text(subtitle,color=M,fontSize=10.sp)}},text={Column(verticalArrangement=Arrangement.spacedBy(9.dp),content=content)},confirmButton={TextButton(onClick=close){Text("Close",color=L)}})}
