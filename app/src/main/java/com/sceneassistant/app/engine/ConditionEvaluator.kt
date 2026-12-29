package com.sceneassistant.app.engine

import com.sceneassistant.app.data.SceneRepository
import com.sceneassistant.app.model.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ConditionEvaluator {

    fun nowTime(): String = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
    fun nowFull(): String = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
    fun nowDay(): Int {
        val cal = java.util.Calendar.getInstance()
        return (cal.get(java.util.Calendar.DAY_OF_WEEK) + 6) % 7 // 0=Sun..6=Sat
    }

    private fun minuteOf(t: String): Int {
        val parts = t.split(":")
        return (parts.getOrNull(0)?.toIntOrNull() ?: 0) * 60 + (parts.getOrNull(1)?.toIntOrNull() ?: 0)
    }

    fun evalCondition(c: Condition, d: DeviceState): Boolean = when (c.type) {
        "time" -> {
            val t = minuteOf(d.simTime)
            val s = minuteOf(c.start)
            val e = minuteOf(c.end)
            val inRange = if (s <= e) t in s..e else (t >= s || t <= e)
            val dayOk = if (c.mode == "daily") true else c.days.contains(d.simDay)
            inRange && dayOk
        }
        "wifi" -> {
            val connected = d.wifiOn && d.wifi == c.ssid && d.wifi != "无连接"
            if (c.state == "connected") connected else !connected
        }
        "bluetooth" -> {
            val connected = d.bluetoothOn && d.bluetooth == c.device && d.bluetooth != "无连接"
            if (c.state == "connected") connected else !connected
        }
        "location" -> {
            if (c.state == "arrive") d.location == c.place else d.location != c.place
        }
        "deviceStatus" -> when (c.key) {
            "batteryAbove" -> d.battery >= (c.value.toIntOrNull() ?: 0)
            "batteryBelow" -> d.battery <= (c.value.toIntOrNull() ?: 0)
            "charging" -> d.charging == (c.value == "true")
            "headphones" -> d.headphones == (c.value == "true")
            "screenOff" -> d.screenOff == (c.value == "true")
            else -> false
        }
        else -> false
    }

    /** 边沿触发：条件状态由 false → true 才执行动作，避免重复下发；force=true 时强制重跑 */
    fun evaluateAll(
        scenes: MutableList<Scene>,
        device: DeviceState,
        repo: SceneRepository,
        controller: SystemController,
        reason: String = "自动检测",
        force: Boolean = false,
        onChanged: () -> Unit = {}
    ): Int {
        var hits = 0
        val newLogs = mutableListOf<LogEntry>()
        for (s in scenes) {
            if (!s.enabled) { s.lastHit = false; continue }
            val results = s.conditions.map { ConditionResult(condText(it), evalCondition(it, device)) }
            val hit = results.isNotEmpty() && if (s.join == "OR") results.any { it.ok } else results.all { it.ok }
            val was = s.lastHit
            s.lastHit = hit
            val entry = LogEntry(nowFull(), s.name, s.join, results, emptyList(), hit, false, reason)
            if (hit && (!was || force)) {
                hits++
                s.actions.forEach { controller.apply(it, device) }
                s.lastTriggered = nowTime()
                newLogs.add(entry.copy(actions = s.actions.map(::actText)))
            } else if (hit && was && !force) {
                newLogs.add(entry.copy(skipped = true))
            } else {
                newLogs.add(entry)
            }
        }
        repo.saveScenes(scenes)
        val logs = repo.loadLogs()
        logs.addAll(0, newLogs)
        val trimmed = logs.take(30).toMutableList()
        repo.saveLogs(trimmed)
        onChanged()
        return hits
    }

    /** 单场景手动模拟执行，不依赖条件 */
    fun forceRun(
        scene: Scene,
        device: DeviceState,
        repo: SceneRepository,
        controller: SystemController,
        onChanged: () -> Unit = {}
    ) {
        scene.actions.forEach { controller.apply(it, device) }
        scene.lastTriggered = nowTime()
        val log = LogEntry(nowFull(), scene.name, scene.join, emptyList(), scene.actions.map(::actText), true, false, "手动模拟执行")
        val logs = repo.loadLogs()
        logs.add(0, log)
        repo.saveLogs(logs.take(30))
        onChanged()
    }
}
