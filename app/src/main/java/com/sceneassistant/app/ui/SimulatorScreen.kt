package com.sceneassistant.app.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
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
import com.sceneassistant.app.data.PlaceCoord
import com.sceneassistant.app.model.Options

@Composable
fun SimulatorScreen(state: AppState) {
    val ctx = LocalContext.current
    val d = state.device
    val sim = d.simulated
    var placeToCapture by remember { mutableStateOf("公司") }

    fun onEnvChange(reason: String, transform: (com.sceneassistant.app.model.DeviceState) -> Unit) {
        state.updateDevice(transform)
        if (d.autoCheck) {
            val hits = state.check(reason)
            if (hits > 0) state.toast("命中 $hits 个场景，已执行动作")
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        PageHeader(
            title = "环境模拟",
            subtitle = "改变条件，观察自动触发与动作执行",
            action = {
                CircleButton(Icons.Rounded.PlayArrow, onClick = {
                    val hits = state.check("手动立即检测", force = true)
                    state.toast(if (hits > 0) "命中 $hits 个场景并执行动作" else "当前环境未命中任何场景")
                }, primary = true)
            }
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SegControl(listOf("real" to "真机模式（真实执行）", "sim" to "模拟模式（安全演示）"), if (sim) "sim" else "real") { v ->
                    val newSim = v == "sim"
                    state.updateDevice { it.simulated = newSim }
                    if (!newSim) {
                        state.refreshDeviceState()
                        state.startMonitor()
                        state.toast("已切换真机模式，开启后台自动监测")
                    } else {
                        state.stopMonitor()
                        state.toast("已切换模拟模式，动作仅作用于界面")
                    }
                }
            }
            item {
                AppCard(bg = Color(0xFFEEF0FF), borderColor = Color(0xFFD8DCFB)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("自动检测", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                            Text("环境变化时立即评估启用场景", fontSize = 11.sp, color = C.MUTED, modifier = Modifier.padding(top = 2.dp))
                        }
                        AppSwitch(d.autoCheck, { state.updateDevice { it.autoCheck = !it.autoCheck }; if (!d.autoCheck) state.stopMonitor() else state.startMonitor() })
                    }
                    PrimaryButton("立即检测全部场景", onClick = {
                        val hits = state.check("手动立即检测", force = true)
                        state.toast(if (hits > 0) "命中 $hits 个场景并执行动作" else "当前环境未命中任何场景")
                    }, modifier = Modifier.fillMaxWidth().padding(top = 11.dp), icon = Icons.Rounded.PlayArrow)
                    if (!sim) {
                        SmallButton("刷新真机状态", onClick = { state.refreshDeviceState(); state.toast("已读取真机当前状态") })
                    }
                }
            }
            item { SectionTitle("模拟时间与位置") }
            item {
                AppCard(padding = 14.dp) {
                    if (sim) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("模拟时间", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                            InputText(d.simTime, Modifier.width(110.dp)) { v -> onEnvChange("模拟时间变化") { it.simTime = v } }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("模拟星期", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            Options.WEEKDAYS.forEachIndexed { k, w ->
                                ChipButton("周$w", d.simDay == k, Modifier.weight(1f)) { onEnvChange("模拟星期变化") { it.simDay = k } }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("当前位置", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            Options.PLACES.take(4).forEach { p ->
                                ChipButton(p, d.location == p, Modifier.weight(1f)) { onEnvChange("模拟位置变化") { it.location = p } }
                            }
                        }
                    } else {
                        MirrorRow("系统时间", "${d.simTime} · 周${Options.WEEKDAYS.getOrNull(d.simDay) ?: ""}")
                        MirrorRow("识别位置", d.location)
                    }
                }
            }
            item { SectionTitle("模拟网络与设备状态") }
            item {
                AppCard(padding = 14.dp) {
                    if (sim) {
                        SelectRow("连接 WiFi", d.wifi, Options.WIFIS) { v -> onEnvChange("WiFi 变化") { it.wifi = v; it.wifiOn = v != "无连接" } }
                        SelectRow("连接蓝牙", d.bluetooth, Options.BTDEVS) { v -> onEnvChange("蓝牙变化") { it.bluetooth = v; it.bluetoothOn = v != "无连接" } }
                        SwitchRow("充电中", d.charging) { onEnvChange("充电状态变化") { it.charging = !it.charging } }
                        SwitchRow("插入耳机", d.headphones) { onEnvChange("耳机状态变化") { it.headphones = !it.headphones } }
                        SwitchRow("屏幕锁定", d.screenOff) { onEnvChange("屏幕状态变化") { it.screenOff = !it.screenOff } }
                        Column(modifier = Modifier.padding(top = 6.dp)) {
                            Text("电池电量 ${d.battery}%", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                            Slider(value = d.battery.toFloat(), onValueChange = { v -> onEnvChange("电量变化") { it.battery = v.toInt() } },
                                valueRange = 0f..100f)
                        }
                    } else {
                        MirrorRow("连接 WiFi", if (d.wifiOn) d.wifi else "已关闭")
                        MirrorRow("连接蓝牙", if (d.bluetoothOn) d.bluetooth else "已关闭")
                        MirrorRow("充电 / 电量", "${if (d.charging) "充电中" else "未充电"} · ${d.battery}%")
                        MirrorRow("耳机 / 锁屏", "${if (d.headphones) "已插耳机" else "未插耳机"} · ${if (d.screenOff) "已锁屏" else "亮屏"}")
                    }
                }
            }
            item { SectionTitle("地点围栏坐标（真机模式）") }
            item {
                AppCard(padding = 14.dp) {
                    val places = state.repo.loadPlaces()
                    Text("为「公司 / 家」采集 GPS 坐标后，真机模式可按到达 / 离开自动触发。", fontSize = 11.sp, color = C.MUTED, lineHeight = 16.sp)
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("采集地点", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        SelectFieldInline(placeToCapture, Options.PLACES) { placeToCapture = it }
                    }
                    Spacer(Modifier.height(8.dp))
                    SmallButton("采集当前 GPS 作为「$placeToCapture」", onClick = {
                        val ok = captureCurrentLocation(ctx, placeToCapture, state.repo)
                        state.toast(ok)
                    })
                    if (places.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        places.forEach { (name, coord) ->
                            Text("$name：%.5f, %.5f".format(coord.lat, coord.lon), fontSize = 10.5.sp, color = C.FAINT)
                        }
                    }
                }
            }
            item { SectionTitle("当前系统执行结果") }
            item {
                AppCard(padding = 14.dp) {
                    val tiles = listOf(
                        "个人热点" to (if (d.hotspot) "已开启 · ${d.hotspotSsid}" else "已关闭") to d.hotspot,
                        "移动数据" to (if (d.mobileData) "已开启" else "已关闭") to d.mobileData,
                        "WiFi / 蓝牙" to "${if (d.wifiOn) "WiFi 开" else "WiFi 关"} · ${if (d.bluetoothOn) "蓝牙开" else "蓝牙关"}" to (d.wifiOn || d.bluetoothOn),
                        "勿扰 / 响铃" to "${if (d.dnd) "勿扰开" else "勿扰关"} · ${d.ringMode}" to d.dnd,
                        "音量 / 亮度" to "${d.volume}% / ${d.brightness}%" to true,
                        "前台 App" to d.foregroundApp to true
                    )
                    Row(Modifier.fillMaxWidth()) {
                        Column(Modifier.weight(1f)) { tiles.filterIndexed { i, _ -> i % 2 == 0 }.forEach { StateTile(it.first.first, it.first.second, it.second) }; Spacer(Modifier.height(8.dp)) }
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) { tiles.filterIndexed { i, _ -> i % 2 == 1 }.forEach { StateTile(it.first.first, it.first.second, it.second) }; Spacer(Modifier.height(8.dp)) }
                    }
                }
            }
            item {
                SectionTitle("执行日志 · ${state.logs.size}", right = {
                    SmallButton("清空", onClick = { state.repo.saveLogs(emptyList()); state.logs = mutableListOf() }, soft = false)
                })
            }
            items(state.logs) { l ->
                AppCard(padding = 10.dp, borderColor = if (l.hit && !l.skipped) C.PRIMARY else C.BORDER) {
                    Text(
                        "${if (l.hit) (if (l.skipped) "持续命中 · 已跳过重复执行" else "命中 · ${l.scene}") else "未命中 · ${l.scene}"}",
                        fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold, color = if (l.hit && !l.skipped) C.PRIMARY else C.TEXT
                    )
                    Text(l.time + " · " + l.reason, fontSize = 10.sp, color = C.FAINT, modifier = Modifier.padding(top = 2.dp))
                    if (l.results.isNotEmpty()) {
                        Text(
                            l.results.joinToString(" ${l.join} ") { (if (it.ok) "✓ " else "✗ ") + it.text },
                            fontSize = 10.5.sp, color = C.MUTED, modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                    if (l.actions.isNotEmpty()) {
                        Text("执行：" + l.actions.joinToString("、"), fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, color = C.PRIMARY, modifier = Modifier.padding(top = 3.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun InputText(value: String, modifier: Modifier = Modifier, onChange: (String) -> Unit) {
    androidx.compose.foundation.text.BasicTextField(
        value = value, onValueChange = onChange, singleLine = true,
        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 12.sp, color = C.TEXT),
        modifier = modifier.clip(RoundedCornerShape(9.dp)).background(C.SURFACE3).border(1.dp, C.BORDER, RoundedCornerShape(9.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp)
    )
}

@Composable
private fun ChipButton(text: String, active: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier.clip(RoundedCornerShape(8.dp))
            .background(if (active) C.PRIMARY_SOFT else C.SURFACE2)
            .border(1.dp, if (active) Color(0xFFC7CCF5) else Color.Transparent, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick).padding(vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) { Text(text, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = if (active) C.PRIMARY else C.MUTED) }
}

@Composable
private fun SelectRow(label: String, value: String, options: List<String>, onSelect: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        Box {
            Row(
                modifier = Modifier.clip(RoundedCornerShape(9.dp)).background(C.SURFACE3).border(1.dp, C.BORDER, RoundedCornerShape(9.dp))
                    .clickable { expanded = true }.padding(horizontal = 10.dp, vertical = 6.dp)
            ) { Text("$value ▾", fontSize = 12.sp, color = C.TEXT) }
            androidx.compose.material3.DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                options.forEach { o -> androidx.compose.material3.DropdownMenuItem(text = { Text(o, fontSize = 12.sp) }, onClick = { expanded = false; onSelect(o) }) }
            }
        }
    }
}

@Composable
private fun SelectFieldInline(value: String, options: List<String>, onSelect: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        Row(
            modifier = Modifier.clip(RoundedCornerShape(9.dp)).background(C.SURFACE3).border(1.dp, C.BORDER, RoundedCornerShape(9.dp))
                .clickable { expanded = true }.padding(horizontal = 10.dp, vertical = 6.dp)
        ) { Text("$value ▾", fontSize = 12.sp, color = C.TEXT) }
        androidx.compose.material3.DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { o -> androidx.compose.material3.DropdownMenuItem(text = { Text(o, fontSize = 12.sp) }, onClick = { expanded = false; onSelect(o) }) }
        }
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onToggle: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
        AppSwitch(checked, onToggle)
    }
}

@Composable
private fun MirrorRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, fontSize = 12.5.sp, color = C.MUTED)
        Text(value, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = C.TEXT)
    }
}

@Composable
private fun StateTile(label: String, value: String, active: Boolean) {
    Column(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(C.SURFACE3)
            .border(1.dp, C.BORDER, RoundedCornerShape(12.dp)).padding(horizontal = 10.dp, vertical = 9.dp)
    ) {
        Text(label, fontSize = 10.5.sp, color = C.MUTED)
        Text(value, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold, color = if (active) C.OK else C.FAINT, modifier = Modifier.padding(top = 3.dp))
    }
}

private fun captureCurrentLocation(ctx: Context, place: String, repo: com.sceneassistant.app.data.SceneRepository): String {
    val fine = ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
    val coarse = ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
    if (!fine && !coarse) return "缺少定位权限，请先在「权限」页授权"
    return runCatching {
        val lm = ctx.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val loc = lm.getProviders(true).mapNotNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }.maxByOrNull { it.accuracy }
        if (loc == null) "暂未获取到定位，请开启定位并移动到窗边或户外后重试"
        else {
            val map = repo.loadPlaces()
            map[place] = PlaceCoord(loc.latitude, loc.longitude)
            repo.savePlaces(map)
            "已保存「$place」的围栏坐标"
        }
    }.getOrDefault("定位失败，请检查系统定位开关")
}
