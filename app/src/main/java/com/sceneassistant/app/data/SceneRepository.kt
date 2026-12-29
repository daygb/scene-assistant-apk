package com.sceneassistant.app.data

import android.content.Context
import com.sceneassistant.app.model.*
import org.json.JSONArray
import org.json.JSONObject

data class PlaceCoord(val lat: Double, val lon: Double)

class SceneRepository(val context: Context) {
    private val sp = context.getSharedPreferences("scene_assistant_v1", Context.MODE_PRIVATE)

    fun loadScenes(): MutableList<Scene> {
        val raw = sp.getString("scenes", null) ?: return defaultScenes()
        return runCatching {
            val arr = JSONArray(raw)
            val list = mutableListOf<Scene>()
            for (i in 0 until arr.length()) list.add(parseScene(arr.getJSONObject(i)))
            list
        }.getOrElse { defaultScenes() }
    }

    fun saveScenes(scenes: List<Scene>) {
        val arr = JSONArray()
        scenes.forEach { arr.put(sceneJson(it)) }
        sp.edit().putString("scenes", arr.toString()).apply()
    }

    fun loadDevice(): DeviceState {
        val raw = sp.getString("device", null) ?: return DeviceState()
        return runCatching {
            val o = JSONObject(raw)
            DeviceState(
                simulated = o.optBoolean("simulated", false),
                simTime = o.optString("simTime", "09:30"),
                simDay = o.optInt("simDay", 2),
                wifi = o.optString("wifi", "Company-5G"),
                wifiOn = o.optBoolean("wifiOn", true),
                bluetooth = o.optString("bluetooth", "Car-Bluetooth"),
                bluetoothOn = o.optBoolean("bluetoothOn", true),
                location = o.optString("location", "公司"),
                charging = o.optBoolean("charging", false),
                headphones = o.optBoolean("headphones", false),
                screenOff = o.optBoolean("screenOff", false),
                battery = o.optInt("battery", 78),
                hotspot = o.optBoolean("hotspot", false),
                hotspotSsid = o.optString("hotspotSsid", "SceneNet"),
                mobileData = o.optBoolean("mobileData", true),
                airplane = o.optBoolean("airplane", false),
                volume = o.optInt("volume", 60),
                brightness = o.optInt("brightness", 70),
                dnd = o.optBoolean("dnd", false),
                ringMode = o.optString("ringMode", "响铃"),
                foregroundApp = o.optString("foregroundApp", "微信"),
                autoCheck = o.optBoolean("autoCheck", true)
            )
        }.getOrElse { DeviceState() }
    }

    fun saveDevice(d: DeviceState) {
        val o = JSONObject().apply {
            put("simulated", d.simulated); put("simTime", d.simTime); put("simDay", d.simDay)
            put("wifi", d.wifi); put("wifiOn", d.wifiOn)
            put("bluetooth", d.bluetooth); put("bluetoothOn", d.bluetoothOn)
            put("location", d.location); put("charging", d.charging)
            put("headphones", d.headphones); put("screenOff", d.screenOff)
            put("battery", d.battery); put("hotspot", d.hotspot); put("hotspotSsid", d.hotspotSsid)
            put("mobileData", d.mobileData); put("airplane", d.airplane)
            put("volume", d.volume); put("brightness", d.brightness)
            put("dnd", d.dnd); put("ringMode", d.ringMode)
            put("foregroundApp", d.foregroundApp); put("autoCheck", d.autoCheck)
        }
        sp.edit().putString("device", o.toString()).apply()
    }

    fun loadLogs(): MutableList<LogEntry> {
        val raw = sp.getString("logs", null) ?: return mutableListOf()
        return runCatching {
            val arr = JSONArray(raw)
            val list = mutableListOf<LogEntry>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val res = mutableListOf<ConditionResult>()
                val ra = o.optJSONArray("results")
                if (ra != null) for (j in 0 until ra.length()) {
                    val ro = ra.getJSONObject(j)
                    res.add(ConditionResult(ro.optString("text"), ro.optBoolean("ok")))
                }
                val acts = mutableListOf<String>()
                val aa = o.optJSONArray("actions")
                if (aa != null) for (j in 0 until aa.length()) acts.add(aa.getString(j))
                list.add(LogEntry(
                    o.optString("time"), o.optString("scene"), o.optString("join"),
                    res, acts, o.optBoolean("hit"), o.optBoolean("skipped"), o.optString("reason")
                ))
            }
            list
        }.getOrElse { mutableListOf() }
    }

    fun saveLogs(logs: List<LogEntry>) {
        val arr = JSONArray()
        logs.forEach { l ->
            val ra = JSONArray()
            l.results.forEach { ra.put(JSONObject().put("text", it.text).put("ok", it.ok)) }
            val aa = JSONArray()
            l.actions.forEach { aa.put(it) }
            arr.put(JSONObject()
                .put("time", l.time).put("scene", l.scene).put("join", l.join)
                .put("results", ra).put("actions", aa).put("hit", l.hit)
                .put("skipped", l.skipped).put("reason", l.reason))
        }
        sp.edit().putString("logs", arr.toString()).apply()
    }

    fun loadPlaces(): MutableMap<String, PlaceCoord> {
        val raw = sp.getString("places", null) ?: return mutableMapOf()
        return runCatching {
            val o = JSONObject(raw)
            val map = mutableMapOf<String, PlaceCoord>()
            o.keys().forEach { key ->
                val v = o.getJSONObject(key)
                map[key] = PlaceCoord(v.optDouble("lat"), v.optDouble("lon"))
            }
            map
        }.getOrElse { mutableMapOf() }
    }

    fun savePlaces(map: Map<String, PlaceCoord>) {
        val o = JSONObject()
        map.forEach { (k, v) -> o.put(k, JSONObject().put("lat", v.lat).put("lon", v.lon)) }
        sp.edit().putString("places", o.toString()).apply()
    }

    private fun sceneJson(s: Scene): JSONObject = JSONObject().apply {
        put("id", s.id); put("name", s.name); put("icon", s.icon); put("color", s.color)
        put("enabled", s.enabled); put("join", s.join); put("lastTriggered", s.lastTriggered)
        put("lastHit", s.lastHit)
        val ca = JSONArray(); s.conditions.forEach { c ->
            ca.put(JSONObject().apply {
                put("type", c.type); put("mode", c.mode); put("start", c.start); put("end", c.end)
                val da = JSONArray(); c.days.forEach { da.put(it) }; put("days", da)
                put("ssid", c.ssid); put("state", c.state); put("device", c.device)
                put("place", c.place); put("key", c.key); put("value", c.value); put("radius", c.radius)
            })
        }; put("conditions", ca)
        val aa = JSONArray(); s.actions.forEach { a ->
            aa.put(JSONObject().apply {
                put("type", a.type); put("enabled", a.enabled); put("ssid", a.ssid)
                put("password", a.password); put("app", a.app); put("value", a.value); put("mode", a.mode)
            })
        }; put("actions", aa)
    }

    private fun parseScene(o: JSONObject): Scene {
        val conds = mutableListOf<Condition>()
        val ca = o.optJSONArray("conditions")
        if (ca != null) for (i in 0 until ca.length()) {
            val c = ca.getJSONObject(i)
            val days = mutableListOf<Int>()
            val da = c.optJSONArray("days")
            if (da != null) for (j in 0 until da.length()) days.add(da.getInt(j))
            conds.add(Condition(
                type = c.optString("type", "time"), mode = c.optString("mode", "daily"),
                start = c.optString("start", "09:00"), end = c.optString("end", "18:00"),
                days = days, ssid = c.optString("ssid", "Home-WiFi"),
                state = c.optString("state", "connected"), device = c.optString("device", "Car-Bluetooth"),
                place = c.optString("place", "公司"), key = c.optString("key", "charging"),
                value = c.optString("value", "true"), radius = c.optInt("radius", 100)
            ))
        }
        val acts = mutableListOf<Action>()
        val aa = o.optJSONArray("actions")
        if (aa != null) for (i in 0 until aa.length()) {
            val a = aa.getJSONObject(i)
            acts.add(Action(
                type = a.optString("type", "hotspot"), enabled = a.optBoolean("enabled", true),
                ssid = a.optString("ssid", "SceneNet"), password = a.optString("password", "12345678"),
                app = a.optString("app", "高德地图"), value = a.optInt("value", 50),
                mode = a.optString("mode", "振动")
            ))
        }
        return Scene(
            id = o.optString("id"), name = o.optString("name"), icon = o.optString("icon", "bolt"),
            color = o.optString("color", "#4F46E5"), enabled = o.optBoolean("enabled", true),
            join = o.optString("join", "AND"), conditions = conds, actions = acts,
            lastTriggered = o.optString("lastTriggered"), lastHit = o.optBoolean("lastHit")
        )
    }
}
