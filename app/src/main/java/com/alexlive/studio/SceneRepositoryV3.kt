package com.alexlive.studio

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

internal data class SceneWorkspaceStateV3(
    val documents: List<SceneDocV3> = emptyList(),
    val activeSceneId: String = "",
    val selectedLayerId: String = ""
) {
    val activeScene: SceneDocV3?
        get() = documents.firstOrNull { it.id == activeSceneId }
}

internal object SceneRepositoryV3 {
    private val mutableState = MutableStateFlow(SceneWorkspaceStateV3())
    val state: StateFlow<SceneWorkspaceStateV3> = mutableState.asStateFlow()
    private var appContext: Context? = null

    @Synchronized
    fun initialize(context: Context, defaultNames: List<String>) {
        if (appContext != null) return
        appContext = context.applicationContext
        val docs = SceneDocStoreV3.load(appContext!!, defaultNames)
        val preferences = appContext!!.getSharedPreferences("alex_scene_editor_v3", Context.MODE_PRIVATE)
        val savedActive = preferences.getString("active_scene_id", null)
        val active = savedActive?.takeIf { id -> docs.any { it.id == id } } ?: docs.firstOrNull()?.id.orEmpty()
        val selected = preferences.getString("selected_layer_id", "").orEmpty()
        val safeSelected = selected.takeIf { id -> docs.any { d -> d.id == active && d.layers.any { it.id == id } } }.orEmpty()
        mutableState.value = SceneWorkspaceStateV3(docs, active, safeSelected)
        if (docs.isNotEmpty()) SceneDocStoreV3.save(appContext!!, docs)
    }

    @Synchronized
    fun publish(documents: List<SceneDocV3>, activeSceneId: String, selectedLayerId: String) {
        val safeDocs = documents.ifEmpty {
            listOf(SceneDocV3(java.util.UUID.randomUUID().toString(), "Main Scene"))
        }
        val safeActive = activeSceneId.takeIf { id -> safeDocs.any { it.id == id } } ?: safeDocs.first().id
        val safeLayer = selectedLayerId.takeIf { id -> safeDocs.any { d -> d.id == safeActive && d.layers.any { it.id == id } } }.orEmpty()
        mutableState.value = SceneWorkspaceStateV3(safeDocs, safeActive, safeLayer)
        appContext?.let {
            SceneDocStoreV3.save(it, safeDocs)
            it.getSharedPreferences("alex_scene_editor_v3", Context.MODE_PRIVATE).edit()
                .putString("active_scene_id", safeActive)
                .putString("selected_layer_id", safeLayer)
                .apply()
        }
    }

    private fun persistSelection(activeId: String, selectedId: String) {
        appContext?.getSharedPreferences("alex_scene_editor_v3", Context.MODE_PRIVATE)?.edit()
            ?.putString("active_scene_id", activeId)
            ?.putString("selected_layer_id", selectedId)
            ?.apply()
    }

    fun selectScene(sceneId: String) {
        val current = mutableState.value
        if (current.documents.none { it.id == sceneId }) return
        mutableState.value = current.copy(activeSceneId = sceneId, selectedLayerId = "")
        persistSelection(sceneId, "")
    }

    fun selectSceneByName(name: String) {
        mutableState.value.documents.firstOrNull { it.name == name }?.let { selectScene(it.id) }
    }

    fun selectLayer(layerId: String) {
        val current = mutableState.value
        val active = current.activeScene ?: return
        val safeId = layerId.takeIf { id -> active.layers.any { it.id == id } }.orEmpty()
        mutableState.value = current.copy(selectedLayerId = safeId)
        persistSelection(current.activeSceneId, safeId)
    }

    /** In-memory-only updates used during pointer movement; never writes preferences or history. */
    fun previewLayer(layer: SceneLayerV3) {
        val current = mutableState.value
        val active = current.activeScene ?: return
        if (active.layers.none { it.id == layer.id }) return
        val updated = active.copy(layers = active.layers.map { if (it.id == layer.id) layer else it })
        mutableState.value = current.copy(documents = current.documents.map { if (it.id == active.id) updated else it })
    }
}
