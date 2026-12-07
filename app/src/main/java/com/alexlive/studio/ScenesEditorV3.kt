package com.alexlive.studio

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import kotlin.math.roundToInt

private val EB = Color(0xFF090812)
private val EP = Color(0xFF141222)
private val ER = Color(0xFF25203A)
private val EA = Color(0xFF853BFF)
private val ET = Color(0xFFF4F0FF)
private val EM = Color(0xFFAAA3BD)

internal data class SceneLayerV3(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val type: String,
    val text: String = "",
    val uri: String? = null,
    val x: Float = .12f, val y: Float = .12f,
    val width: Float = .38f, val height: Float = .24f,
    val rotation: Float = 0f, val opacity: Float = 1f,
    val visible: Boolean = true, val locked: Boolean = false,
    val startMs: Long = 0L, val durationMs: Long = 15000L, val sourceStartMs: Long = 0L
)
internal data class SceneDocV3(
    val id: String, val name: String,
    val background: Long = 0xFF080710, val aspect: String = "16:9",
    val layers: List<SceneLayerV3> = emptyList()
)
private data class EditorSnapshotV3(val docs: List<SceneDocV3>, val activeId: String, val selectedId: String)

internal object SceneDocStoreV3 {
    private const val PREF = "alex_scene_editor_v3"
    fun load(ctx: Context, names: List<String>): List<SceneDocV3> {
        val raw = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getString("docs", null)
            ?: return names.map { SceneDocV3(UUID.randomUUID().toString(), it) }
        return runCatching {
            val a = JSONArray(raw)
            (0 until a.length()).map { i ->
                val o = a.getJSONObject(i); val la = o.optJSONArray("layers") ?: JSONArray()
                val layers = (0 until la.length()).map { j ->
                    val l = la.getJSONObject(j)
                    SceneLayerV3(
                        id=l.optString("id"), name=l.optString("name"), type=l.optString("type"),
                        text=l.optString("text"), uri=l.optString("uri").takeIf { it.isNotBlank() && it != "null" },
                        x=l.optDouble("x",.12).toFloat(), y=l.optDouble("y",.12).toFloat(),
                        width=l.optDouble("w",.38).toFloat(), height=l.optDouble("h",.24).toFloat(),
                        rotation=l.optDouble("r",0.0).toFloat(), opacity=l.optDouble("o",1.0).toFloat(),
                        visible=l.optBoolean("v",true), locked=l.optBoolean("k",false),
                        startMs=l.optLong("start",0), durationMs=l.optLong("duration",15000), sourceStartMs=l.optLong("sourceStart",0)
                    )
                }
                SceneDocV3(o.getString("id"),o.getString("name"),o.optLong("bg",0xFF080710),o.optString("aspect","16:9"),layers)
            }
        }.getOrElse { names.map { SceneDocV3(UUID.randomUUID().toString(), it) } }
    }
    fun save(ctx: Context, docs: List<SceneDocV3>) {
        val a=JSONArray()
        docs.forEach { d ->
            val la=JSONArray()
            d.layers.forEach { l -> la.put(JSONObject().apply {
                put("id",l.id);put("name",l.name);put("type",l.type);put("text",l.text);put("uri",l.uri)
                put("x",l.x.toDouble());put("y",l.y.toDouble());put("w",l.width.toDouble());put("h",l.height.toDouble())
                put("r",l.rotation.toDouble());put("o",l.opacity.toDouble());put("v",l.visible);put("k",l.locked)
                put("start",l.startMs);put("duration",l.durationMs);put("sourceStart",l.sourceStartMs)
            }) }
            a.put(JSONObject().apply { put("id",d.id);put("name",d.name);put("bg",d.background);put("aspect",d.aspect);put("layers",la) })
        }
        ctx.getSharedPreferences(PREF,Context.MODE_PRIVATE).edit().putString("docs",a.toString()).apply()
    }
}

@Composable
internal fun ScenesEditorV3(names: List<String>, activeName: String, onNames: (List<String>)->Unit, onActive: (String)->Unit) {
    val ctx= LocalContext.current
    val density=LocalDensity.current
    val importScope=rememberCoroutineScope()
    SceneRepositoryV3.initialize(ctx, names)
    val repositoryState by SceneRepositoryV3.state.collectAsState()
    val docs = repositoryState.documents
    val activeId = repositoryState.activeSceneId
    val selectedId = repositoryState.selectedLayerId
    var newName by remember { mutableStateOf("") }
    var textDraft by remember { mutableStateOf("") }
    var textDialog by remember { mutableStateOf(false) }
    var mediaError by remember { mutableStateOf("") }
    var zoom by remember { mutableFloatStateOf(1f) }
    var timelinePositionMs by remember { mutableLongStateOf(0L) }
    var timelinePlaying by remember { mutableStateOf(false) }
    var timelineSeekToken by remember { mutableLongStateOf(0L) }
    var timelineZoom by remember { mutableFloatStateOf(1f) }
    val timelineScroll = rememberScrollState()
    var undo by remember { mutableStateOf<List<EditorSnapshotV3>>(emptyList()) }
    var redo by remember { mutableStateOf<List<EditorSnapshotV3>>(emptyList()) }
    val doc=docs.firstOrNull { it.id==activeId } ?: docs.first()
    val selected=doc.layers.firstOrNull { it.id==selectedId }

    fun cleanupManagedMedia(currentDocs: List<SceneDocV3> = docs) {
        val retainedDocs = listOf(currentDocs) + undo.map { it.docs } + redo.map { it.docs }
        val retainedUris = retainedDocs.flatMap { it }.flatMap { it.layers }.mapNotNull { it.uri }.toSet()
        SceneMediaStoreV3.cleanupUnreferenced(ctx, retainedUris)
    }

    fun save(next: List<SceneDocV3>) {
        undo = (undo + EditorSnapshotV3(docs, activeId, selectedId)).takeLast(40)
        redo = emptyList()
        SceneRepositoryV3.publish(next, activeId, selectedId)
        cleanupManagedMedia(next)
        onNames(next.map { it.name })
        next.firstOrNull { it.id == activeId }?.let { onActive(it.name) }
    }
    fun restore(snapshot: EditorSnapshotV3) {
        val restoredActive = snapshot.activeId.takeIf { id -> snapshot.docs.any { it.id == id } } ?: snapshot.docs.first().id
        val restoredLayer = snapshot.selectedId.takeIf { id -> snapshot.docs.any { d -> d.id == restoredActive && d.layers.any { it.id == id } } }.orEmpty()
        SceneRepositoryV3.publish(snapshot.docs, restoredActive, restoredLayer)
        cleanupManagedMedia(snapshot.docs)
        onNames(snapshot.docs.map { it.name })
        snapshot.docs.firstOrNull { it.id == restoredActive }?.let { onActive(it.name) }
    }
    fun undoOnce() {
        if (undo.isNotEmpty()) {
            redo = (redo + EditorSnapshotV3(docs, activeId, selectedId)).takeLast(40)
            val target = undo.last()
            undo = undo.dropLast(1)
            restore(target)
        }
    }
    fun redoOnce() {
        if (redo.isNotEmpty()) {
            undo = (undo + EditorSnapshotV3(docs, activeId, selectedId)).takeLast(40)
            val target = redo.last()
            redo = redo.dropLast(1)
            restore(target)
        }
    }
    fun editLayer(layer: SceneLayerV3) {
        save(docs.map { d -> if(d.id==activeId) d.copy(layers=d.layers.map { if(it.id==layer.id) layer else it }) else d })
    }
    fun commitLayerGesture(before: SceneLayerV3, after: SceneLayerV3) {
        val currentDocs = SceneRepositoryV3.state.value.documents
        val beforeDocs = currentDocs.map { d ->
            if (d.id == activeId) d.copy(layers = d.layers.map { if (it.id == before.id) before else it }) else d
        }
        undo = (undo + EditorSnapshotV3(beforeDocs, activeId, selectedId)).takeLast(40)
        redo = emptyList()
        SceneRepositoryV3.publish(currentDocs, activeId, selectedId)
        cleanupManagedMedia(currentDocs)
        onNames(currentDocs.map { it.name })
    }
    fun addLayer(layer: SceneLayerV3) {
        save(docs.map { if(it.id==activeId) it.copy(layers=it.layers+layer) else it })
        SceneRepositoryV3.selectLayer(layer.id)
    }
    var importLabel by remember { mutableStateOf("Media") }
    val mediaPicker=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            mediaError = "Importing media…"
            importScope.launch {
                val result = withContext(Dispatchers.IO) { runCatching { SceneMediaStoreV3.import(ctx, uri) } }
                result.onSuccess { imported ->
                    val isVisual = imported.type == "Image" || imported.type == "GIF" || imported.type == "Video"
                    addLayer(SceneLayerV3(
                        name="${imported.type} layer", type=imported.type, uri=imported.uri,
                        width=if(imported.type=="Video") .72f else .45f,
                        height=if(imported.type=="Video") .62f else .4f,
                        visible=isVisual, durationMs=imported.durationMs
                    ))
                    mediaError = ""
                }.onFailure { mediaError = "Import failed: ${it.message ?: "unknown error"}" }
            }
        }
    }
    LaunchedEffect(timelinePlaying) {
        while (timelinePlaying) {
            kotlinx.coroutines.delay(50)
            val endMs = docs.flatMap { it.layers }.maxOfOrNull { it.startMs + it.durationMs } ?: 0L
            if (timelinePositionMs >= endMs) timelinePlaying = false
            else timelinePositionMs += 50L
        }
    }
    Column(Modifier.fillMaxSize().background(EB).padding(8.dp), verticalArrangement=Arrangement.spacedBy(6.dp)) {
        Row(Modifier.height(36.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(5.dp)) {
            Text("SCENE COMPOSITOR",color=ET,fontSize=12.sp,fontWeight=FontWeight.Bold)
            Text("• ${doc.layers.size} layers",color=EM,fontSize=9.sp)
            if (mediaError.isNotBlank()) Text(mediaError,color=Color(0xFFFF8A80),fontSize=8.sp,maxLines=2)
            Spacer(Modifier.weight(1f))
            TextButton(onClick={undoOnce()},enabled=undo.isNotEmpty()){Text("Undo")}
            TextButton(onClick={redoOnce()},enabled=redo.isNotEmpty()){Text("Redo")}
            FilledTonalButton(onClick={textDialog=true}){Text("+ Text",fontSize=9.sp)}
            FilledTonalButton(onClick={mediaPicker.launch(arrayOf("video/*"))}){Text("Import Video",fontSize=9.sp)}
            FilledTonalButton(onClick={mediaPicker.launch(arrayOf("image/*"))}){Text("Import Image",fontSize=9.sp)}
            FilledTonalButton(onClick={mediaPicker.launch(arrayOf("audio/*"))}){Text("Import Audio",fontSize=9.sp)}
            FilledTonalButton(onClick={mediaPicker.launch(arrayOf("image/gif"))}){Text("Import GIF",fontSize=9.sp)}
        }
        Row(Modifier.weight(1f),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
            Column(Modifier.weight(.8f).fillMaxHeight().clip(RoundedCornerShape(9.dp)).background(EP).padding(7.dp)) {
                Text("SCENES",color=EM,fontSize=9.sp,fontWeight=FontWeight.Bold)
                LazyColumn(Modifier.weight(1f)) {
                    items(docs,key={it.id}) { d ->
                        Column(Modifier.fillMaxWidth().padding(vertical=3.dp).clip(RoundedCornerShape(6.dp)).background(if(d.id==activeId)ER else Color.Transparent) .clickable { SceneRepositoryV3.selectScene(d.id);SceneRepositoryV3.selectLayer(d.layers.lastOrNull()?.id.orEmpty());onActive(d.name) }.padding(7.dp)) {
                            Box(Modifier.fillMaxWidth().height(38.dp).background(Color(d.background),RoundedCornerShape(4.dp)),contentAlignment=Alignment.Center){Text("${d.layers.size} LAYERS",color=EM,fontSize=8.sp)}
                            Text(d.name,color=ET,fontSize=9.sp,maxLines=1)
                        }
                    }
                }
                OutlinedTextField(newName,{newName=it},label={Text("Scene name")},singleLine=true)
                TextButton(onClick={if(newName.isNotBlank()){val d=SceneDocV3(UUID.randomUUID().toString(),newName.trim());save(docs+d);SceneRepositoryV3.selectScene(d.id);onActive(d.name);newName=""}}){Text("+ Add scene")}
                TextButton(onClick={if(newName.isNotBlank()){val renamed=docs.map{if(it.id==activeId)it.copy(name=newName.trim())else it};save(renamed);onActive(newName.trim());newName=""}}){Text("Rename selected")}
                TextButton(onClick={val d=doc.copy(id=UUID.randomUUID().toString(),name=doc.name+" Copy",layers=doc.layers.map{it.copy(id=UUID.randomUUID().toString())});save(docs+d);SceneRepositoryV3.selectScene(d.id);SceneRepositoryV3.selectLayer(d.layers.lastOrNull()?.id.orEmpty());onActive(d.name)}){Text("Duplicate")}
                Row {
                    val sceneIndex = docs.indexOfFirst { it.id == activeId }
                    TextButton(enabled=sceneIndex>0,onClick={val i=docs.indexOfFirst{it.id==activeId};val reordered=docs.toMutableList().apply{add(i-1,removeAt(i))};save(reordered)}){Text("↑")}
                    TextButton(enabled=sceneIndex>=0 && sceneIndex<docs.lastIndex,onClick={val i=docs.indexOfFirst{it.id==activeId};val reordered=docs.toMutableList().apply{add(i+1,removeAt(i))};save(reordered)}){Text("↓")}
                    TextButton(enabled=docs.size>1,onClick={val rest=docs.filterNot{it.id==activeId};save(rest);SceneRepositoryV3.selectScene(rest.first().id);SceneRepositoryV3.selectLayer(rest.first().layers.lastOrNull()?.id.orEmpty());onActive(rest.first().name)}){Text("Delete",color=Color(0xFFFF647C))}
                }
            }
            Column(Modifier.weight(2.4f).fillMaxHeight().clip(RoundedCornerShape(9.dp)).background(EP).padding(7.dp)) {
                Row(verticalAlignment=Alignment.CenterVertically) {
                    Text("PREVIEW • TOUCH TO MOVE",color=EM,fontSize=9.sp,fontWeight=FontWeight.Bold)
                    Spacer(Modifier.weight(1f));Text(doc.aspect,color=EA,fontSize=9.sp)
                    TextButton(onClick={zoom=(zoom-.1f).coerceAtLeast(.6f)}){Text("−")}
                    TextButton(onClick={zoom=(zoom+.1f).coerceAtMost(1.5f)}){Text("+")}
                }
                SceneCompositionRendererV3(
                    document = doc,
                    modifier = Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(6.dp)),
                    selectedLayerId = selectedId,
                    zoom = zoom,
                    onLayerSelected = { SceneRepositoryV3.selectLayer(it) },
                    onLayerPreview = { SceneRepositoryV3.previewLayer(it) },
                    onLayerGestureFinished = { before, after -> commitLayerGesture(before, after) },
                    timelinePositionMs = timelinePositionMs,
                    isPlaying = timelinePlaying,
                    seekToken = timelineSeekToken
                )
                Row(verticalAlignment=Alignment.CenterVertically) {
                    listOf("16:9","9:16","1:1").forEach { ratio -> FilterChip(doc.aspect==ratio,{save(docs.map{if(it.id==activeId)it.copy(aspect=ratio)else it})},label={Text(ratio,fontSize=8.sp)}) }
                    Spacer(Modifier.weight(1f))
                    listOf(0xFF080710,0xFF17122A,0xFF202020).forEach { c -> Box(Modifier.padding(2.dp).size(17.dp).background(Color(c),RoundedCornerShape(4.dp)).clickable{save(docs.map{if(it.id==activeId)it.copy(background=c)else it})}) }
                }
            }
            Column(Modifier.weight(.95f).fillMaxHeight().clip(RoundedCornerShape(9.dp)).background(EP).padding(8.dp),verticalArrangement=Arrangement.spacedBy(3.dp)) {
                Text("INSPECTOR",color=EM,fontSize=9.sp,fontWeight=FontWeight.Bold)
                if(selected==null) Text("Select a layer",color=EM,fontSize=10.sp)
                else {
                    OutlinedTextField(selected.name,{editLayer(selected.copy(name=it))},label={Text("Name")},singleLine=true)
                    if(selected.type=="Text") OutlinedTextField(selected.text,{editLayer(selected.copy(text=it))},label={Text("Text")},maxLines=3)
                    SceneSlider("X",selected.x){editLayer(selected.copy(x=it.coerceIn(0f,1f-selected.width)))}
                    SceneSlider("Y",selected.y){editLayer(selected.copy(y=it.coerceIn(0f,1f-selected.height)))}
                    SceneSlider("Width",selected.width){editLayer(selected.copy(width=it.coerceIn(.05f,1f-selected.x)))}
                    SceneSlider("Height",selected.height){editLayer(selected.copy(height=it.coerceIn(.05f,1f-selected.y)))}
                    SceneSlider("Rotation",selected.rotation,-180f..180f){editLayer(selected.copy(rotation=it))}
                    SceneSlider("Opacity",selected.opacity){editLayer(selected.copy(opacity=it))}
                    Row(verticalAlignment=Alignment.CenterVertically){Text("Visible",color=ET,modifier=Modifier.weight(1f),fontSize=9.sp);Switch(selected.visible,{editLayer(selected.copy(visible=it))})}
                    Row(verticalAlignment=Alignment.CenterVertically){Text("Locked",color=ET,modifier=Modifier.weight(1f),fontSize=9.sp);Switch(selected.locked,{editLayer(selected.copy(locked=it))})}
                    TextButton(onClick={val copy=selected.copy(id=UUID.randomUUID().toString(),name=selected.name+" Copy",x=(selected.x+.04f).coerceAtMost(.8f));addLayer(copy)}){Text("Duplicate")}
                    TextButton(onClick={save(docs.map{if(it.id==activeId)it.copy(layers=it.layers.filterNot{l->l.id==selected.id})else it});SceneRepositoryV3.selectLayer("")}){Text("Delete",color=Color(0xFFFF647C))}
                }
            }
        }
        Column(Modifier.fillMaxWidth().height(190.dp).clip(RoundedCornerShape(9.dp)).background(EP).padding(7.dp)) {
            val endMs = (doc.layers.maxOfOrNull { it.startMs + it.durationMs } ?: 60000L).coerceAtLeast(60000L)
            val pixelsPerSecond = 80f * timelineZoom
            val timelineContentWidth = (maxOf(60f, endMs / 1000f + 15f) * pixelsPerSecond).dp
            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(5.dp)) {
                Text("TIMELINE",color=EM,fontSize=9.sp,fontWeight=FontWeight.Bold)
                Text("${timelinePositionMs/1000}s / ${endMs/1000}s",color=ET,fontSize=9.sp)
                TextButton(onClick={timelinePlaying=!timelinePlaying}){Text(if(timelinePlaying)"Pause" else "Play")}
                TextButton(onClick={timelineZoom=(timelineZoom/1.2f).coerceAtLeast(.4f)}){Text("−")}
                TextButton(onClick={timelineZoom=(timelineZoom*1.2f).coerceAtMost(3f)}){Text("+")}
                TextButton(enabled=selected!=null,onClick={
                    selected?.let { clip ->
                        if (clip.durationMs>2L) {
                            val splitAt=(timelinePositionMs-clip.startMs).coerceIn(1L,clip.durationMs-1L)
                            val first=clip.copy(durationMs=splitAt)
                            val second=clip.copy(id=UUID.randomUUID().toString(),name=clip.name+" B",startMs=clip.startMs+splitAt,durationMs=clip.durationMs-splitAt,sourceStartMs=clip.sourceStartMs+splitAt)
                            save(docs.map { d -> if(d.id==activeId)d.copy(layers=d.layers.flatMap { if(it.id==clip.id) listOf(first,second) else listOf(it) }) else d })
                            SceneRepositoryV3.selectLayer(second.id)
                        }
                    }
                }){Text("Split")}
                TextButton(enabled=selected!=null,onClick={selected?.let{clip->val copy=clip.copy(id=UUID.randomUUID().toString(),name=clip.name+" Copy",startMs=clip.startMs+clip.durationMs);save(docs.map{d->if(d.id==activeId)d.copy(layers=d.layers+copy)else d});SceneRepositoryV3.selectLayer(copy.id)}}){Text("Duplicate")}
                TextButton(enabled=selected!=null,onClick={selected?.let{clip->save(docs.map{d->if(d.id==activeId)d.copy(layers=d.layers.filterNot{it.id==clip.id})else d});SceneRepositoryV3.selectLayer("")}}){Text("Delete")}
            }
            Slider(value=timelinePositionMs.coerceIn(0L,endMs).toFloat(),onValueChange={timelinePositionMs=it.toLong();timelineSeekToken++},valueRange=0f..endMs.toFloat())
            LazyColumn(Modifier.weight(1f)) {
                items(doc.layers,key={it.id}) { clip ->
                    Row(Modifier.fillMaxWidth().height(30.dp),verticalAlignment=Alignment.CenterVertically) {
                        Text(when(clip.type){"Video"->"VIDEO";"Audio"->"AUDIO";"Image","GIF","Text"->"OVERLAY";else->clip.type.uppercase()},
                            color=if(clip.type=="Audio")Color(0xFF72CFA5) else EM,fontSize=8.sp,modifier=Modifier.width(58.dp))
                        Box(Modifier.weight(1f).height(25.dp).horizontalScroll(timelineScroll)) {
                            Box(Modifier.width(timelineContentWidth).height(25.dp)) {
                                Box(Modifier.offset(x=(clip.startMs/1000f*pixelsPerSecond).dp).width((clip.durationMs/1000f*pixelsPerSecond).coerceAtLeast(28f).dp).fillMaxHeight()
                                    .background(if(clip.id==selectedId)EA else if(clip.type=="Audio")Color(0xFF286C59) else Color(0xFF51446E),RoundedCornerShape(5.dp))
                                    .clickable { SceneRepositoryV3.selectLayer(clip.id) }
                                    .pointerInput(clip.id,timelineZoom) {
                                        var dx=0f
                                        detectDragGestures(onDragStart={SceneRepositoryV3.selectLayer(clip.id);dx=0f},onDragEnd={
                                            val shift=(dx/(density.density*pixelsPerSecond)*1000f).toLong()
                                            if(shift!=0L) save(docs.map{d->if(d.id==activeId)d.copy(layers=d.layers.map{if(it.id==clip.id)it.copy(startMs=(clip.startMs+shift).coerceAtLeast(0L))else it})else d})
                                        },onDrag={change,drag->change.consume();dx+=drag.x})
                                    },contentAlignment=Alignment.CenterStart) {
                                    Row(verticalAlignment=Alignment.CenterVertically) {
                                        SceneClipThumbnailV3(clip)
                                        Text(clip.name+"  ${clip.durationMs/1000}s",color=Color.White,fontSize=8.sp,maxLines=1)
                                    }
                                    Box(Modifier.align(Alignment.CenterStart).width(12.dp).fillMaxHeight().pointerInput(clip.id,timelineZoom) {
                                        var dx=0f
                                        detectDragGestures(onDragStart={SceneRepositoryV3.selectLayer(clip.id);dx=0f},onDragEnd={
                                            val delta=(dx/(density.density*pixelsPerSecond)*1000f).toLong().coerceAtMost(clip.durationMs-100L)
                                            if(delta>0)save(docs.map{d->if(d.id==activeId)d.copy(layers=d.layers.map{if(it.id==clip.id)it.copy(startMs=clip.startMs+delta,durationMs=clip.durationMs-delta,sourceStartMs=clip.sourceStartMs+delta)else it})else d})
                                        },onDrag={change,drag->change.consume();dx+=drag.x})
                                    }.background(Color.White.copy(alpha=.28f),RoundedCornerShape(topStart=5.dp,bottomStart=5.dp)))
                                    Box(Modifier.align(Alignment.CenterEnd).width(12.dp).fillMaxHeight().pointerInput(clip.id,timelineZoom) {
                                        var dx=0f
                                        detectDragGestures(onDragStart={SceneRepositoryV3.selectLayer(clip.id);dx=0f},onDragEnd={
                                            val delta=(dx/(density.density*pixelsPerSecond)*1000f).toLong()
                                            val duration=(clip.durationMs+delta).coerceAtLeast(100L)
                                            if(duration!=clip.durationMs)save(docs.map{d->if(d.id==activeId)d.copy(layers=d.layers.map{if(it.id==clip.id)it.copy(durationMs=duration)else it})else d})
                                        },onDrag={change,drag->change.consume();dx+=drag.x})
                                    }.background(Color.White.copy(alpha=.28f),RoundedCornerShape(topEnd=5.dp,bottomEnd=5.dp)))
                                }
                                Box(Modifier.offset(x=(timelinePositionMs/1000f*pixelsPerSecond).dp).width(2.dp).height(25.dp).background(Color(0xFFFF5D77)))
                            }
                        }
                    }
                }
            }
        }

    }
    if(textDialog) AlertDialog(onDismissRequest={textDialog=false},title={Text("Add text layer")},text={OutlinedTextField(textDraft,{textDraft=it},label={Text("Text")})},confirmButton={TextButton(onClick={if(textDraft.isNotBlank())addLayer(SceneLayerV3(name="Text overlay",type="Text",text=textDraft));textDraft="";textDialog=false}){Text("Add")}},dismissButton={TextButton(onClick={textDialog=false}){Text("Cancel")}})
}

@Composable
private fun SceneSlider(label:String,value:Float,range:ClosedFloatingPointRange<Float> = 0f..1f,onChange:(Float)->Unit) {
    Column {
        Row { Text(label,color=EM,fontSize=8.sp,modifier=Modifier.weight(1f));Text(if(label=="Rotation")"${value.toInt()}°" else "${(value*100).toInt()}%",color=ET,fontSize=8.sp) }
        Slider(value=value.coerceIn(range.start,range.endInclusive),onValueChange=onChange,valueRange=range)
    }
}


@Composable
private fun SceneClipThumbnailV3(layer: SceneLayerV3) {
    val context = LocalContext.current
    val bitmap by produceState<Bitmap?>(null, layer.uri, layer.type) {
        value = if (layer.uri != null && layer.type in setOf("Image","GIF","Video")) {
            withContext(Dispatchers.IO) {
                runCatching {
                    val uri = Uri.parse(layer.uri)
                    if (layer.type == "Video" && uri.scheme == "file") {
                        val retriever = android.media.MediaMetadataRetriever()
                        try {
                            retriever.setDataSource(uri.path)
                            retriever.getFrameAtTime(0L, android.media.MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                        } finally {
                            retriever.release()
                        }
                    } else {
                        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
                    }
                }.getOrNull()
            }
        } else null
    }
    if (bitmap != null) {
        Image(bitmap!!.asImageBitmap(), contentDescription=null, modifier=Modifier.padding(horizontal=3.dp).size(25.dp,19.dp), contentScale=ContentScale.Crop)
    } else {
        Text(if(layer.type=="Audio")"♫" else if(layer.type=="Video")"▶" else "▧",color=Color.White,fontSize=10.sp,modifier=Modifier.padding(horizontal=5.dp))
    }
}
