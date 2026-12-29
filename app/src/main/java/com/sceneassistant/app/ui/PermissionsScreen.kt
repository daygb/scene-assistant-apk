package com.sceneassistant.app.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.sceneassistant.app.model.Options

private data class PermItem(
    val key: String, val name: String, val icon: String, val color: String,
    val desc: String, val tech: String, val kind: Kind
) {
    enum class Kind { RUNTIME, SETTINGS, HYBRID }
}

private fun permItems() = listOf(
    PermItem("location", "后台定位与地理围栏", "pin", "#4F46E5",
        "用于「到达 / 离开公司、家」等位置条件，在后台持续监听围栏。",
        "ACCESS_FINE_LOCATION · ACCESS_BACKGROUND_LOCATION", PermItem.Kind.RUNTIME),
    PermItem("nearbyWifi", "附近 WiFi 与网络状态", "wifi", "#0891B2",
        "读取当前连接的 WiFi 名称与状态变化，判断网络条件。",
        "ACCESS_FINE_LOCATION (≤32) · NEARBY_WIFI_DEVICES (33+) · ACCESS_NETWORK_STATE", PermItem.Kind.RUNTIME),
    PermItem("bluetooth", "蓝牙连接状态", "bluetooth", "#059669",
        "识别已连接的蓝牙耳机、车载蓝牙等设备。",
        "BLUETOOTH_CONNECT · BLUETOOTH_SCAN", PermItem.Kind.RUNTIME),
    PermItem("background", "后台常驻与自启动", "bolt", "#D97706",
        "关闭电池优化并允许通知，保证条件监听不被系统冻结；部分厂商需额外加入自启动白名单。",
        "REQUEST_IGNORE_BATTERY_OPTIMIZATIONS · POST_NOTIFICATIONS · 前台服务", PermItem.Kind.SETTINGS),
    PermItem("settings", "系统设置修改能力", "settings", "#DB2777",
        "调整音量、亮度、勿扰、热点与连接开关；原生版按系统限制分级实现。",
        "WRITE_SETTINGS · ACCESS_NOTIFICATION_POLICY · 热点受 Android 8+ 限制", PermItem.Kind.SETTINGS),
    PermItem("apps", "读取已安装应用列表", "app", "#7C3AED",
        "在动作配置中选择要拉起的 App，并按包名执行启动。",
        "QUERY_ALL_PACKAGES · PackageManager.getLaunchIntentForPackage", PermItem.Kind.RUNTIME)
)

@Composable
fun PermissionsScreen(state: AppState) {
    val ctx = LocalContext.current
    @Suppress("UNUSED_VARIABLE") val tick = state.permissionTick
    val items = remember { permItems() }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        if (result.values.any { it }) {
            state.startMonitor()
            state.notifyPermissionsChanged()
            state.toast("权限已更新")
        } else state.toast("部分权限未授予，相关条件可能不可用")
    }

    fun runtimePerms(): Array<String> {
        val list = mutableListOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
        if (Build.VERSION.SDK_INT >= 31) {
            list.add(Manifest.permission.BLUETOOTH_CONNECT)
            list.add(Manifest.permission.BLUETOOTH_SCAN)
        }
        if (Build.VERSION.SDK_INT >= 33) {
            list.add(Manifest.permission.POST_NOTIFICATIONS)
            list.add(Manifest.permission.NEARBY_WIFI_DEVICES)
        }
        return list.toTypedArray()
    }

    fun granted(key: String): Boolean = when (key) {
        "location" -> has(ctx, Manifest.permission.ACCESS_FINE_LOCATION) && bgLocationGranted(ctx)
        "nearbyWifi" -> has(ctx, Manifest.permission.ACCESS_FINE_LOCATION) &&
            (Build.VERSION.SDK_INT < 33 || has(ctx, Manifest.permission.NEARBY_WIFI_DEVICES))
        "bluetooth" -> Build.VERSION.SDK_INT < 31 || has(ctx, Manifest.permission.BLUETOOTH_CONNECT)
        "background" -> isIgnoringBattery(ctx) && (Build.VERSION.SDK_INT < 33 || has(ctx, Manifest.permission.POST_NOTIFICATIONS))
        "settings" -> Settings.System.canWrite(ctx) && dndGranted(ctx)
        "apps" -> has(ctx, Manifest.permission.QUERY_ALL_PACKAGES)
        else -> false
    }

    fun requestItem(item: PermItem) {
        when (item.key) {
            "location" -> {
                if (!has(ctx, Manifest.permission.ACCESS_FINE_LOCATION)) launcher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                else openAppDetails(ctx)
            }
            "nearbyWifi" -> {
                val perms = mutableListOf(Manifest.permission.ACCESS_FINE_LOCATION)
                if (Build.VERSION.SDK_INT >= 33) perms.add(Manifest.permission.NEARBY_WIFI_DEVICES)
                launcher.launch(perms.toTypedArray())
            }
            "bluetooth" -> {
                if (Build.VERSION.SDK_INT >= 31) launcher.launch(arrayOf(Manifest.permission.BLUETOOTH_CONNECT, Manifest.permission.BLUETOOTH_SCAN))
                else openAppDetails(ctx)
            }
            "background" -> {
                if (!isIgnoringBattery(ctx)) runCatching {
                    ctx.startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:${ctx.packageName}")))
                }.onFailure { openAppDetails(ctx) }
                else openAppDetails(ctx)
            }
            "settings" -> runCatching {
                ctx.startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
            }.onFailure {
                runCatching { ctx.startActivity(Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:${ctx.packageName}"))) }
            }
            "apps" -> openAppDetails(ctx)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        PageHeader(
            title = "权限与后台",
            subtitle = "已授权 ${items.count { granted(it.key) }} / ${items.size} 项 · 点击条目申请或跳转设置",
            action = { CircleButton(iconFor("shield"), onClick = {}, tint = C.WARN, bg = C.WARN_SOFT) }
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                AppCard(bg = C.WARN_SOFT, borderColor = Color(0xFFFCE0B6)) {
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(iconFor("warning"), null, tint = C.WARN, modifier = Modifier.size(18.dp))
                        Column(modifier = Modifier.padding(start = 8.dp)) {
                            Text("原生落地边界提示", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = C.WARN_TEXT)
                            Text(
                                "个人热点开关、勿扰模式、飞行模式等受 Android 版本与厂商 ROM 限制，普通三方 App 无法静默写入，需通过「系统设置跳转」或「无障碍服务」引导用户确认。",
                                fontSize = 11.sp, lineHeight = 16.sp, color = C.WARN_TEXT, modifier = Modifier.padding(top = 3.dp)
                            )
                        }
                    }
                }
            }
            items(items) { p ->
                val ok = granted(p.key)
                AppCard(padding = 13.dp, modifier = Modifier.clickable { requestItem(p) }) {
                    Row(verticalAlignment = Alignment.Top) {
                        Box(
                            modifier = Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(hexColor(p.color).copy(alpha = 0.1f)),
                            contentAlignment = Alignment.Center
                        ) { Icon(iconFor(p.icon), null, tint = hexColor(p.color), modifier = Modifier.size(18.dp)) }
                        Column(modifier = Modifier.weight(1f).padding(start = 11.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(p.name, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold, color = C.TEXT, modifier = Modifier.weight(1f))
                                Box(
                                    modifier = Modifier.clip(RoundedCornerShape(50))
                                        .background(if (ok) C.OK_SOFT else C.WARN_SOFT)
                                        .padding(horizontal = 7.dp, vertical = 3.dp)
                                ) {
                                    Text(if (ok) "已授权" else "点击授权", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = if (ok) C.OK else C.WARN)
                                }
                            }
                            Text(p.desc, fontSize = 11.5.sp, lineHeight = 16.sp, color = C.MUTED, modifier = Modifier.padding(top = 3.dp))
                            Text(p.tech, fontSize = 9.5.sp, lineHeight = 13.sp, color = C.FAINT, modifier = Modifier.padding(top = 5.dp))
                        }
                    }
                }
            }
            item {
                Box(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(13.dp)).background(C.SURFACE2)
                        .clickable { launcher.launch(runtimePerms()); state.toast("已发起运行时权限申请") }
                        .padding(vertical = 12.dp), contentAlignment = Alignment.Center
                ) { Text("一键申请运行时权限", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = C.TEXT) }
                Spacer(Modifier.height(8.dp))
                SmallButton("打开个人热点系统设置", onClick = { state.controller.openHotspotSettings() })
            }
        }
    }
}

private fun has(ctx: Context, perm: String): Boolean =
    ContextCompat.checkSelfPermission(ctx, perm) == PackageManager.PERMISSION_GRANTED

private fun bgLocationGranted(ctx: Context): Boolean =
    Build.VERSION.SDK_INT < 29 || has(ctx, Manifest.permission.ACCESS_BACKGROUND_LOCATION)

private fun isIgnoringBattery(ctx: Context): Boolean =
    (ctx.getSystemService(Context.POWER_SERVICE) as PowerManager).isIgnoringBatteryOptimizations(ctx.packageName)

private fun dndGranted(ctx: Context): Boolean =
    (ctx.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager).isNotificationPolicyAccessGranted

private fun openAppDetails(ctx: Context) {
    runCatching {
        ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}")))
    }
}
