package com.sceneassistant.app.engine

import android.app.KeyguardManager
import android.app.NotificationManager
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.widget.Toast
import androidx.core.content.ContextCompat
import com.sceneassistant.app.model.Action
import com.sceneassistant.app.model.DeviceState

class SystemController(private val context: Context) {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val pkgMap = mapOf(
        "微信" to "com.tencent.mm",
        "企业微信" to "com.tencent.wework",
        "高德地图" to "com.autonavi.minimap",
        "钉钉" to "com.alibaba.android.dingtalk",
        "网易云音乐" to "com.netease.cloudmusic",
        "相机" to "com.android.camera",
        "支付宝" to "com.eg.android.AlipayGphone",
        "备忘录" to "com.android.notes"
    )

    private fun has(permission: String): Boolean =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

    private fun toast(msg: String) {
        runCatching { mainHandler.post { Toast.makeText(context, msg, Toast.LENGTH_SHORT).show() } }
    }

    /** 读取真机当前环境状态，写入 device（仅覆盖可观测字段） */
    fun readDeviceState(d: DeviceState) {
        if (d.simulated) return
        runCatching {
            val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val maxRing = audio.getStreamMaxVolume(AudioManager.STREAM_RING)
            d.volume = (audio.getStreamVolume(AudioManager.STREAM_RING) * 100f / maxRing).toInt()
            d.ringMode = when (audio.ringerMode) {
                AudioManager.RINGER_MODE_SILENT -> "静音"
                AudioManager.RINGER_MODE_VIBRATE -> "振动"
                else -> "响铃"
            }
            @Suppress("DEPRECATION")
            d.headphones = audio.isWiredHeadsetOn || connectedBluetoothNames().any {
                it.contains("耳机", true) || it.contains("AirPods", true) || it.contains("Headset", true)
            }
        }
        runCatching {
            val battery = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            if (battery != null) {
                val level = battery.getIntExtra("level", 0)
                val scale = battery.getIntExtra("scale", 100).coerceAtLeast(1)
                d.battery = level * 100 / scale
                val status = battery.getIntExtra("status", -1)
                d.charging = status == android.os.BatteryManager.BATTERY_STATUS_CHARGING ||
                    status == android.os.BatteryManager.BATTERY_STATUS_FULL
            }
        }
        runCatching {
            val km = context.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
            d.screenOff = km.isKeyguardLocked
        }
        runCatching {
            val wifi = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
            d.wifiOn = wifi.isWifiEnabled
            d.wifi = wifi.connectionInfo?.ssid?.trim('"')?.takeIf { it.isNotEmpty() && it != "0x0" } ?: "无连接"
        }
        runCatching {
            val bt = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
            d.bluetoothOn = bt.adapter?.isEnabled == true
            d.bluetooth = connectedBluetoothNames().firstOrNull() ?: "无连接"
        }
        runCatching {
            d.airplane = Settings.Global.getInt(context.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) == 1
        }
        runCatching {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            d.mobileData = cm.allNetworks.any { net ->
                cm.getNetworkCapabilities(net)?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true
            }
        }
        runCatching {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            d.dnd = nm.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL
        }
        runCatching {
            d.brightness = Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, 128) * 100 / 255
        }
        d.simTime = ConditionEvaluator.nowTime()
        d.simDay = ConditionEvaluator.nowDay()
    }

    @Suppress("MissingPermission")
    private fun connectedBluetoothNames(): List<String> {
        if (Build.VERSION.SDK_INT >= 31 && !has(android.Manifest.permission.BLUETOOTH_CONNECT)) return emptyList()
        return runCatching {
            val bt = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
            val adapter = bt.adapter ?: return@runCatching emptyList()
            val profiles = listOf(BluetoothProfile.GATT, BluetoothProfile.A2DP, BluetoothProfile.HEADSET)
            profiles.flatMap { p -> runCatching { bt.getConnectedDevices(p) }.getOrDefault(emptyList()) }
                .mapNotNull { it.name }
                .distinct()
        }.getOrDefault(emptyList())
    }

    /** 执行动作：模拟模式仅改状态；真机模式按系统能力真实下发 */
    fun apply(a: Action, d: DeviceState) {
        if (d.simulated) {
            applySimulated(a, d)
            return
        }
        when (a.type) {
            "hotspot" -> {
                val ok = setHotspot(a.enabled, a.ssid, a.password)
                if (ok) d.hotspot = a.enabled
                else {
                    toast("系统限制自动开关个人热点，请前往「设置 > 个人热点」手动${if (a.enabled) "开启" else "关闭"}（${a.ssid}）")
                    d.hotspot = a.enabled
                }
            }
            "wifi" -> {
                val wifi = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
                if (Build.VERSION.SDK_INT < 29) {
                    runCatching { wifi.isWifiEnabled = a.enabled; d.wifiOn = a.enabled }
                } else {
                    toast("Android 10+ 限制三方应用直接开关 WiFi，请前往系统设置操作")
                    d.wifiOn = a.enabled
                }
            }
            "bluetooth" -> {
                if (Build.VERSION.SDK_INT >= 31 && !has(android.Manifest.permission.BLUETOOTH_CONNECT)) {
                    toast("缺少蓝牙权限，无法切换蓝牙")
                    return
                }
                val adapter = (context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager).adapter
                runCatching {
                    if (a.enabled) adapter?.enable() else adapter?.disable()
                    d.bluetoothOn = a.enabled
                }.onFailure { toast("系统限制自动切换蓝牙，请前往系统设置操作") }
            }
            "mobileData" -> {
                val ok = runCatching {
                    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
                    val m = ConnectivityManager::class.java.getDeclaredMethod("setMobileDataEnabled", Boolean::class.javaPrimitiveType)
                    m.isAccessible = true
                    m.invoke(cm, a.enabled)
                }.isSuccess
                if (!ok) toast("系统限制自动切换移动数据，请前往系统设置操作")
                d.mobileData = a.enabled
            }
            "airplane" -> {
                val ok = runCatching {
                    Settings.Global.putInt(context.contentResolver, Settings.Global.AIRPLANE_MODE_ON, if (a.enabled) 1 else 0)
                    context.sendBroadcast(Intent(Intent.ACTION_AIRPLANE_MODE_CHANGED))
                }.isSuccess
                if (!ok || !Settings.System.canWrite(context)) toast("需要「修改系统设置」权限才能切换飞行模式")
                d.airplane = a.enabled
                if (a.enabled) { d.wifiOn = false; d.bluetoothOn = false; d.mobileData = false }
            }
            "openApp" -> launchApp(a.app, d)
            "volume" -> {
                runCatching {
                    val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
                    val max = audio.getStreamMaxVolume(AudioManager.STREAM_RING)
                    audio.setStreamVolume(AudioManager.STREAM_RING, (a.value * max / 100f).toInt().coerceIn(0, max), 0)
                    d.volume = a.value
                }
            }
            "brightness" -> {
                if (Settings.System.canWrite(context)) {
                    runCatching {
                        Settings.System.putInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, (a.value * 255 / 100f).toInt().coerceIn(1, 255))
                        d.brightness = a.value
                    }
                } else toast("需要「修改系统设置」权限才能自动调节亮度")
            }
            "dnd" -> {
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                if (has(android.Manifest.permission.ACCESS_NOTIFICATION_POLICY)) {
                    runCatching {
                        nm.setInterruptionFilter(if (a.enabled) NotificationManager.INTERRUPTION_FILTER_NONE else NotificationManager.INTERRUPTION_FILTER_ALL)
                        d.dnd = a.enabled
                    }.onFailure { toast("无法切换勿扰模式，请检查通知使用权") }
                } else toast("需要「勿扰权限」才能自动切换勿扰模式")
            }
            "ringMode" -> {
                runCatching {
                    val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
                    audio.ringerMode = when (a.mode) {
                        "静音" -> AudioManager.RINGER_MODE_SILENT
                        "振动" -> AudioManager.RINGER_MODE_VIBRATE
                        else -> AudioManager.RINGER_MODE_NORMAL
                    }
                    d.ringMode = a.mode
                }
            }
        }
    }

    private fun applySimulated(a: Action, d: DeviceState) {
        when (a.type) {
            "hotspot" -> { d.hotspot = a.enabled; if (a.ssid.isNotBlank()) d.hotspotSsid = a.ssid }
            "wifi" -> { d.wifiOn = a.enabled; if (!a.enabled) d.wifi = "无连接" }
            "bluetooth" -> { d.bluetoothOn = a.enabled; if (!a.enabled) d.bluetooth = "无连接" }
            "mobileData" -> d.mobileData = a.enabled
            "airplane" -> {
                d.airplane = a.enabled
                if (a.enabled) { d.mobileData = false; d.wifiOn = false; d.bluetoothOn = false; d.wifi = "无连接"; d.bluetooth = "无连接" }
            }
            "openApp" -> d.foregroundApp = a.app
            "volume" -> d.volume = a.value
            "brightness" -> d.brightness = a.value
            "dnd" -> d.dnd = a.enabled
            "ringMode" -> d.ringMode = a.mode
        }
    }

    /** 个人热点：Android 8+ 对三方应用关闭反射接口，尝试反射失败后提示用户 */
    private fun setHotspot(enable: Boolean, ssid: String, password: String): Boolean {
        return runCatching {
            val wifi = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
            val method = wifi.javaClass.getDeclaredMethod("setWifiApEnabled", android.net.wifi.WifiConfiguration::class.java, Boolean::class.javaPrimitiveType)
            method.isAccessible = true
            val config = android.net.wifi.WifiConfiguration().apply {
                this.SSID = ssid
                preSharedKey = password
                allowedKeyManagement.set(android.net.wifi.WifiConfiguration.KeyMgmt.WPA_PSK)
            }
            method.invoke(wifi, config, enable) as Boolean
        }.getOrDefault(false)
    }

    private fun launchApp(name: String, d: DeviceState) {
        val pkg = pkgMap[name] ?: installedLauncherApps().firstOrNull { it.first == name }?.second
        if (pkg == null) {
            toast("未找到应用「$name」，请在动作中选择已安装的 App")
            return
        }
        val intent = context.packageManager.getLaunchIntentForPackage(pkg)
        if (intent != null) {
            runCatching {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                d.foregroundApp = name
            }.onFailure { toast("无法拉起「$name」") }
        } else toast("应用「$name」不可启动")
    }

    /** 返回已安装可启动应用 (显示名, 包名) */
    fun installedLauncherApps(): List<Pair<String, String>> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val list = pm.queryIntentActivities(intent, 0)
        return list.mapNotNull { info ->
            val label = info.loadLabel(pm)?.toString()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            label to info.activityInfo.packageName
        }.distinctBy { it.first }.sortedBy { it.first }
    }

    /** 打开系统个人热点设置页 */
    fun openHotspotSettings() {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_MAIN).setClassName("com.android.settings", "com.android.settings.TetherSettings").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }.onFailure {
            runCatching { context.startActivity(Intent(Settings.ACTION_WIFI_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        }
    }
}
