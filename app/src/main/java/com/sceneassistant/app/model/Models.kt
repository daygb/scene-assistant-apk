package com.sceneassistant.app.model

data class Condition(
    var type: String = "time",
    var mode: String = "daily",          // daily | weekdays | once
    var start: String = "09:00",
    var end: String = "18:00",
    var days: MutableList<Int> = mutableListOf(1, 2, 3, 4, 5), // 0=Sun..6=Sat
    var ssid: String = "Home-WiFi",
    var state: String = "connected",     // connected | disconnected | arrive | leave
    var device: String = "Car-Bluetooth",
    var place: String = "公司",
    var key: String = "charging",        // charging | headphones | screenOff | batteryAbove | batteryBelow
    var value: String = "true",
    var radius: Int = 100
) {
    fun copyDeep(): Condition = Condition(
        type, mode, start, end, days.toMutableList(), ssid, state, device, place, key, value, radius
    )
}

data class Action(
    var type: String = "hotspot",
    var enabled: Boolean = true,
    var ssid: String = "SceneNet",
    var password: String = "12345678",
    var app: String = "高德地图",
    var value: Int = 50,
    var mode: String = "振动"
) {
    fun copyDeep(): Action = Action(type, enabled, ssid, password, app, value, mode)
}

data class Scene(
    var id: String = "",
    var name: String = "",
    var icon: String = "bolt",
    var color: String = "#4F46E5",
    var enabled: Boolean = true,
    var join: String = "AND",            // AND | OR
    var conditions: MutableList<Condition> = mutableListOf(),
    var actions: MutableList<Action> = mutableListOf(),
    var lastTriggered: String = "",
    var lastHit: Boolean = false
) {
    fun copyDeep(): Scene = Scene(
        id, name, icon, color, enabled, join,
        conditions.map { it.copyDeep() }.toMutableList(),
        actions.map { it.copyDeep() }.toMutableList(),
        lastTriggered, lastHit
    )
}

/** 模拟/真机共用的环境与系统状态快照 */
data class DeviceState(
    var simulated: Boolean = true,       // 默认安全模拟模式；切到真机模式后才读取真机并真实下发动作
    var simTime: String = "09:30",
    var simDay: Int = 2,                 // 0=周日..6=周六
    var wifi: String = "Company-5G",
    var wifiOn: Boolean = true,
    var bluetooth: String = "Car-Bluetooth",
    var bluetoothOn: Boolean = true,
    var location: String = "公司",
    var charging: Boolean = false,
    var headphones: Boolean = false,
    var screenOff: Boolean = false,
    var battery: Int = 78,
    var hotspot: Boolean = false,
    var hotspotSsid: String = "SceneNet",
    var mobileData: Boolean = true,
    var airplane: Boolean = false,
    var volume: Int = 60,
    var brightness: Int = 70,
    var dnd: Boolean = false,
    var ringMode: String = "响铃",
    var foregroundApp: String = "微信",
    var autoCheck: Boolean = true
)

data class ConditionResult(val text: String, val ok: Boolean)

data class LogEntry(
    val time: String,
    val scene: String,
    val join: String,
    val results: List<ConditionResult>,
    val actions: List<String>,
    val hit: Boolean,
    val skipped: Boolean = false,
    val reason: String = ""
)

object Options {
    val COLORS = listOf("#4F46E5", "#0891B2", "#059669", "#D97706", "#DB2777", "#7C3AED")
    val APPS = listOf("企业微信", "高德地图", "微信", "钉钉", "网易云音乐", "相机", "智能生活", "支付宝", "备忘录")
    val PLACES = listOf("公司", "家", "地铁站", "健身房", "其他")
    val WIFIS = listOf("Company-5G", "Home-WiFi", "Coffee-Free", "无连接")
    val BTDEVS = listOf("Car-Bluetooth", "AirPods Pro", "办公蓝牙键盘", "无连接")
    val WEEKDAYS = listOf("一", "二", "三", "四", "五", "六", "日")
    val COND_TYPES = linkedMapOf(
        "time" to "定时 / 时间段",
        "wifi" to "WiFi 连接状态",
        "bluetooth" to "蓝牙设备连接",
        "location" to "地理位置",
        "deviceStatus" to "设备状态"
    )
    val ACT_TYPES = linkedMapOf(
        "hotspot" to "个人热点",
        "wifi" to "WiFi 开关",
        "bluetooth" to "蓝牙开关",
        "mobileData" to "移动数据",
        "airplane" to "飞行模式",
        "openApp" to "打开指定 App",
        "volume" to "铃声音量",
        "brightness" to "屏幕亮度",
        "dnd" to "勿扰模式",
        "ringMode" to "响铃模式"
    )
}

fun condText(c: Condition): String = when (c.type) {
    "time" -> {
        val day = when (c.mode) { "weekdays" -> "工作日"; "once" -> "单次"; else -> "每天" }
        "$day ${c.start}–${c.end}"
    }
    "wifi" -> (if (c.state == "connected") "连上 " else "未连 ") + c.ssid
    "bluetooth" -> (if (c.state == "connected") "连上 " else "断开 ") + c.device
    "location" -> (if (c.state == "arrive") "到达 " else "离开 ") + c.place
    "deviceStatus" -> when (c.key) {
        "charging" -> "充电中"
        "headphones" -> "插入耳机"
        "screenOff" -> "屏幕锁定"
        "batteryAbove" -> "电量 ≥ ${c.value}%"
        "batteryBelow" -> "电量 ≤ ${c.value}%"
        else -> c.key
    }
    else -> "未配置条件"
}

fun actText(a: Action): String = when (a.type) {
    "hotspot" -> "热点" + (if (a.enabled) "开" else "关") + if (a.enabled) "(${a.ssid})" else ""
    "wifi" -> "WiFi" + (if (a.enabled) "开" else "关")
    "bluetooth" -> "蓝牙" + (if (a.enabled) "开" else "关")
    "mobileData" -> "移动数据" + (if (a.enabled) "开" else "关")
    "airplane" -> "飞行模式" + (if (a.enabled) "开" else "关")
    "openApp" -> "打开 ${a.app}"
    "volume" -> "音量 ${a.value}%"
    "brightness" -> "亮度 ${a.value}%"
    "dnd" -> "勿扰" + (if (a.enabled) "开" else "关")
    "ringMode" -> "响铃模式 ${a.mode}"
    else -> "动作"
}

fun newCondition(type: String): Condition = when (type) {
    "time" -> Condition(type = "time")
    "wifi" -> Condition(type = "wifi", ssid = "Home-WiFi", state = "connected")
    "bluetooth" -> Condition(type = "bluetooth", device = "Car-Bluetooth", state = "connected")
    "location" -> Condition(type = "location", place = "公司", state = "arrive")
    "deviceStatus" -> Condition(type = "deviceStatus", key = "charging", value = "true")
    else -> Condition(type = "time")
}

fun newAction(type: String): Action = when (type) {
    "hotspot" -> Action(type = "hotspot", enabled = true)
    "wifi" -> Action(type = "wifi", enabled = true)
    "bluetooth" -> Action(type = "bluetooth", enabled = true)
    "mobileData" -> Action(type = "mobileData", enabled = true)
    "airplane" -> Action(type = "airplane", enabled = true)
    "openApp" -> Action(type = "openApp", app = "高德地图")
    "volume" -> Action(type = "volume", value = 50)
    "brightness" -> Action(type = "brightness", value = 60)
    "dnd" -> Action(type = "dnd", enabled = true)
    "ringMode" -> Action(type = "ringMode", mode = "振动")
    else -> Action(type = "hotspot")
}

fun defaultScenes(): MutableList<Scene> = mutableListOf(
    Scene(
        id = "s1", name = "到达公司 · 自动办公", icon = "layers", color = "#4F46E5",
        enabled = true, join = "AND",
        conditions = mutableListOf(
            Condition(type = "time", mode = "weekdays", start = "09:00", end = "18:00", days = mutableListOf(1, 2, 3, 4, 5)),
            Condition(type = "location", place = "公司", state = "arrive"),
            Condition(type = "wifi", ssid = "Company-5G", state = "connected")
        ),
        actions = mutableListOf(
            Action(type = "hotspot", enabled = false),
            Action(type = "mobileData", enabled = true),
            Action(type = "volume", value = 35),
            Action(type = "openApp", app = "企业微信")
        )
    ),
    Scene(
        id = "s2", name = "外出断网 · 自动开热点", icon = "hotspot", color = "#0891B2",
        enabled = true, join = "AND",
        conditions = mutableListOf(
            Condition(type = "wifi", ssid = "Home-WiFi", state = "disconnected"),
            Condition(type = "location", place = "路上", state = "arrive"),
            Condition(type = "deviceStatus", key = "batteryAbove", value = "50")
        ),
        actions = mutableListOf(
            Action(type = "hotspot", enabled = true, ssid = "SceneNet", password = "12345678"),
            Action(type = "mobileData", enabled = true),
            Action(type = "openApp", app = "高德地图")
        )
    ),
    Scene(
        id = "s3", name = "回家充电 · 夜间免打扰", icon = "moon", color = "#7C3AED",
        enabled = true, join = "AND",
        conditions = mutableListOf(
            Condition(type = "time", mode = "daily", start = "22:00", end = "07:00", days = mutableListOf(0, 1, 2, 3, 4, 5, 6)),
            Condition(type = "deviceStatus", key = "charging", value = "true"),
            Condition(type = "wifi", ssid = "Home-WiFi", state = "connected")
        ),
        actions = mutableListOf(
            Action(type = "hotspot", enabled = false),
            Action(type = "dnd", enabled = true),
            Action(type = "brightness", value = 25),
            Action(type = "ringMode", mode = "振动")
        )
    )
)
