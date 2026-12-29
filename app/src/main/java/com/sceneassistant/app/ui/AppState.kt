package com.sceneassistant.app.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.sceneassistant.app.data.SceneRepository
import com.sceneassistant.app.engine.ConditionEvaluator
import com.sceneassistant.app.engine.SceneMonitorService
import com.sceneassistant.app.engine.SystemController
import com.sceneassistant.app.model.DeviceState
import com.sceneassistant.app.model.Scene
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class AppState(val repo: SceneRepository, val controller: SystemController) {
    var scenes by mutableStateOf(repo.loadScenes().map { it.copyDeep() })
    var device by mutableStateOf(repo.loadDevice())
    var logs by mutableStateOf(repo.loadLogs())
    var tab by mutableStateOf(0)
    var editing by mutableStateOf<Scene?>(null)
    var toastText by mutableStateOf("")
    var permissionTick by mutableStateOf(0)

    private var toastJob: Job? = null

    fun toast(msg: String) {
        toastText = msg
        toastJob?.cancel()
        toastJob = MainScope().launch { delay(2200); toastText = "" }
    }

    fun saveScenes() = repo.saveScenes(scenes)

    fun updateDevice(transform: (DeviceState) -> Unit) {
        val d = device.copy()
        transform(d)
        device = d
        repo.saveDevice(d)
    }

    fun check(reason: String, force: Boolean = false): Int {
        val hits = ConditionEvaluator.evaluateAll(scenes, device, repo, controller, reason, force)
        logs = repo.loadLogs().toMutableList()
        scenes = scenes.map { it.copyDeep() }
        device = device.copy()
        return hits
    }

    fun forceRun(scene: Scene) {
        ConditionEvaluator.forceRun(scene, device, repo, controller)
        logs = repo.loadLogs().toMutableList()
        scenes = scenes.map { it.copyDeep() }
        device = device.copy()
    }

    fun refreshDeviceState() {
        controller.readDeviceState(device)
        device = device.copy()
        repo.saveDevice(device)
    }

    fun startMonitor() {
        if (!device.simulated) runCatching { SceneMonitorService.start(repo.context) }
    }

    fun stopMonitor() = SceneMonitorService.stop(repo.context)

    fun notifyPermissionsChanged() {
        permissionTick++
        refreshDeviceState()
    }
}
