package com.sceneassistant.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sceneassistant.app.model.*

@Composable
fun EditorScreen(
    state: AppState,
    original: Scene,
    isNew: Boolean,
    onBack: () -> Unit,
    onSave: (Scene) -> Unit,
    onDelete: (Scene) -> Unit
) {
    var draft by remember(original.id) { mutableStateOf(original.copyDeep()) }
    val installedApps = remember { state.controller.installedLauncherApps().map { it.first } }
    val appOptions = (Options.APPS + installedApps).distinct()

    fun update(transform: (Scene) -> Unit) {
        draft = draft.copyDeep().also(transform)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().background(C.SURFACE).border(1.dp, C.BORDER).padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CircleButton(Icons.Rounded.ArrowBack, onClick = onBack, size = 34.dp)
            Text(if (isNew) "新建场景" else "编辑场景", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f).padding(start = 10.dp))
            SmallButton("取消", onClick = onBack, soft = false)
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                AppCard {
                    FieldLabel("场景名称")
                    InputField(draft.name, { v -> update { it.name = v } }, "例如：到公司自动办公")
                    FieldLabel("图标主题色", top = 12.dp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Options.COLORS.forEach { hex ->
                            val active = draft.color == hex
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(hexColor(hex))
                                    .border(2.dp, if (active) C.TEXT else Color.Transparent, RoundedCornerShape(50))
                                    .clickable { update { it.color = hex } }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("启用自动触发", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                        AppSwitch(draft.enabled, { update { it.enabled = !it.enabled } })
                    }
                }
            }
            item {
                SectionTitle("触发条件 · ${draft.join} 组合")
                Spacer(Modifier.height(8.dp))
                SegControl(listOf("AND" to "AND · 全部满足", "OR" to "OR · 任一满足"), draft.join) { v ->
                    update { it.join = v }
                }
                Text(
                    if (draft.join == "AND") "以下所有条件同时成立时才执行动作" else "以下任一条件成立即执行动作",
                    fontSize = 11.sp, color = C.MUTED, modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                )
            }
            itemsIndexed(draft.conditions, key = { i, _ -> "c$i" }) { i, c ->
                RuleBox(
                    icon = iconFor(Options.COND_TYPES[c.type]?.let { typeIcon(it) } ?: "bolt"),
                    typeValue = c.type,
                    typeOptions = Options.COND_TYPES.toList(),
                    onTypeChange = { v -> update { it.conditions[i] = newCondition(v) } },
                    onDelete = { update { it.conditions.removeAt(i) } }
                ) {
                    ConditionFields(c, i) { transform -> update { transform(it.conditions[i]) } }
                }
            }
            item {
                AddRuleButton("添加触发条件") { update { it.conditions.add(newCondition("time")) } }
            }
            item {
                SectionTitle("执行动作 · 系统控制", right = null)
                Spacer(Modifier.height(4.dp))
            }
            itemsIndexed(draft.actions, key = { i, _ -> "a$i" }) { i, a ->
                RuleBox(
                    icon = iconFor(Options.ACT_TYPES[a.type]?.let { typeIcon(it) } ?: "bolt"),
                    typeValue = a.type,
                    typeOptions = Options.ACT_TYPES.toList(),
                    onTypeChange = { v -> update { it.actions[i] = newAction(v) } },
                    onDelete = { update { it.actions.removeAt(i) } }
                ) {
                    ActionFields(a, appOptions) { transform -> update { transform(it.actions[i]) } }
                }
            }
            item {
                AddRuleButton("添加执行动作") { update { it.actions.add(newAction("hotspot")) } }
                Spacer(Modifier.height(6.dp))
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().background(C.SURFACE).border(1.dp, C.BORDER).padding(horizontal = 16.dp, vertical = 11.dp),
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Box(
                modifier = Modifier.size(42.dp).clip(RoundedCornerShape(13.dp)).background(C.DANGER_SOFT).clickable { onDelete(draft) },
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Rounded.Delete, null, tint = C.DANGER, modifier = Modifier.size(18.dp)) }
            Box(
                modifier = Modifier.weight(1f).height(42.dp).clip(RoundedCornerShape(13.dp)).background(C.PRIMARY).clickable {
                    if (draft.name.isBlank()) draft = draft.copy(name = "未命名场景")
                    onSave(draft)
                },
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Text(" 保存场景", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        }
    }
}

private fun typeIcon(name: String): String = when (name) {
    "定时 / 时间段" -> "clock"
    "WiFi 连接状态" -> "wifi"
    "蓝牙设备连接" -> "bluetooth"
    "地理位置" -> "pin"
    "设备状态" -> "battery"
    "个人热点" -> "hotspot"
    "WiFi 开关" -> "wifi"
    "蓝牙开关" -> "bluetooth"
    "移动数据" -> "signal"
    "飞行模式" -> "phone"
    "打开指定 App" -> "app"
    "铃声音量" -> "bell"
    "屏幕亮度" -> "sun"
    "勿扰模式" -> "moon"
    "响铃模式" -> "settings"
    else -> "bolt"
}

@Composable
private fun FieldLabel(text: String, top: Dp = 0.dp) {
    Text(text, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = C.MUTED, modifier = Modifier.padding(top = top, bottom = 6.dp))
}

@Composable
private fun InputField(value: String, onChange: (String) -> Unit, placeholder: String = "") {
    androidx.compose.foundation.text.BasicTextField(
        value = value, onValueChange = onChange, singleLine = true,
        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp, color = C.TEXT),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(11.dp))
            .background(C.SURFACE3)
            .border(1.dp, C.BORDER, RoundedCornerShape(11.dp))
            .padding(horizontal = 11.dp, vertical = 9.dp),
        decorationBox = { inner ->
            if (value.isEmpty()) Text(placeholder, fontSize = 13.sp, color = C.FAINT)
            inner()
        }
    )
}

@Composable
private fun SelectField(value: String, options: List<Pair<String, String>>, onChange: (String) -> Unit, modifier: Modifier = Modifier) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(11.dp))
                .background(C.SURFACE3)
                .border(1.dp, C.BORDER, RoundedCornerShape(11.dp))
                .clickable { expanded = true }
                .padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(options.firstOrNull { it.first == value }?.second ?: value, fontSize = 12.sp, color = C.TEXT, maxLines = 1, modifier = Modifier.weight(1f))
            Text("▾", fontSize = 11.sp, color = C.MUTED)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { (v, label) ->
                DropdownMenuItem(text = { Text(label, fontSize = 12.sp) }, onClick = { expanded = false; onChange(v) })
            }
        }
    }
}

@Composable
private fun RuleBox(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    typeValue: String,
    typeOptions: List<Pair<String, String>>,
    onTypeChange: (String) -> Unit,
    onDelete: () -> Unit,
    content: @Composable () -> Unit
) {
    AppCard(padding = 10.dp, borderColor = C.BORDER) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(26.dp).clip(RoundedCornerShape(8.dp)).background(C.PRIMARY_SOFT),
                contentAlignment = Alignment.Center
            ) { Icon(icon, null, tint = C.PRIMARY, modifier = Modifier.size(14.dp)) }
            SelectField(typeValue, typeOptions, onTypeChange, modifier = Modifier.weight(1f).padding(start = 8.dp))
            Box(
                modifier = Modifier.size(28.dp).clip(RoundedCornerShape(9.dp)).background(C.DANGER_SOFT).clickable(onClick = onDelete),
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Rounded.Close, null, tint = C.DANGER, modifier = Modifier.size(14.dp)) }
        }
        content()
    }
}

@Composable
private fun AddRuleButton(text: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(C.SURFACE3)
            .border(1.dp, Color(0xFFC9D0E6), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Add, null, tint = C.PRIMARY, modifier = Modifier.size(14.dp))
            Text(" $text", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = C.PRIMARY)
        }
    }
}

@Composable
private fun ConditionFields(c: Condition, index: Int, update: (Condition.() -> Unit) -> Unit) {
    when (c.type) {
        "time" -> {
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                Column(Modifier.weight(1f)) {
                    FieldLabel("重复方式")
                    SelectField(c.mode, listOf("daily" to "每天", "weekdays" to "自定义星期", "once" to "单次定时"), { v -> update { mode = v } })
                }
                Column(Modifier.weight(1f)) {
                    FieldLabel("生效星期")
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        Options.WEEKDAYS.forEachIndexed { k, w ->
                            val on = c.days.contains(k)
                            Box(
                                modifier = Modifier.weight(1f).height(30.dp).clip(RoundedCornerShape(7.dp))
                                    .background(if (on) C.PRIMARY else C.SURFACE2)
                                    .clickable {
                                        update {
                                            if (days.contains(k)) days.remove(k) else days.add(k)
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) { Text(w, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = if (on) Color.White else C.MUTED) }
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                Column(Modifier.weight(1f)) { FieldLabel("开始时间"); InputField(c.start, { v -> update { start = v } }) }
                Column(Modifier.weight(1f)) { FieldLabel("结束时间"); InputField(c.end, { v -> update { end = v } }) }
            }
        }
        "wifi" -> {
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                Column(Modifier.weight(1f)) { FieldLabel("WiFi 名称"); SelectField(c.ssid, Options.WIFIS.map { it to it }, { v -> update { ssid = v } }) }
                Column(Modifier.weight(1f)) {
                    FieldLabel("连接状态")
                    SelectField(c.state, listOf("connected" to "已连接", "disconnected" to "未连接 / 断开"), { v -> update { state = v } })
                }
            }
        }
        "bluetooth" -> {
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                Column(Modifier.weight(1f)) { FieldLabel("蓝牙设备"); SelectField(c.device, Options.BTDEVS.map { it to it }, { v -> update { device = v } }) }
                Column(Modifier.weight(1f)) {
                    FieldLabel("连接状态")
                    SelectField(c.state, listOf("connected" to "已连接", "disconnected" to "未连接 / 断开"), { v -> update { state = v } })
                }
            }
        }
        "location" -> {
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                Column(Modifier.weight(1f)) { FieldLabel("地点"); SelectField(c.place, Options.PLACES.map { it to it }, { v -> update { place = v } }) }
                Column(Modifier.weight(1f)) {
                    FieldLabel("触发方向")
                    SelectField(c.state, listOf("arrive" to "到达该地点", "leave" to "离开该地点"), { v -> update { state = v } })
                }
            }
        }
        "deviceStatus" -> {
            FieldLabel("设备状态", top = 8.dp)
            SelectField(
                c.key,
                listOf("charging" to "正在充电", "headphones" to "插入耳机", "screenOff" to "屏幕锁定", "batteryAbove" to "电量高于等于", "batteryBelow" to "电量低于等于"),
                { v -> update { key = v; value = if (v.startsWith("battery")) "50" else "true" } }
            )
            if (c.key.startsWith("battery")) {
                FieldLabel("电量阈值 ${c.value}%", top = 8.dp)
                Slider(value = (c.value.toIntOrNull() ?: 50).toFloat(), onValueChange = { update { value = it.toInt().toString() } },
                    valueRange = 5f..100f, steps = 18)
            } else {
                FieldLabel("状态值", top = 8.dp)
                SelectField(c.value, listOf("true" to "成立", "false" to "不成立"), { v -> update { value = v } })
            }
        }
    }
}

@Composable
private fun ActionFields(a: Action, appOptions: List<String>, update: (Action.() -> Unit) -> Unit) {
    if (a.type == "hotspot") {
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text(if (a.enabled) "开启个人热点" else "关闭个人热点", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            AppSwitch(a.enabled, { update { enabled = !enabled } })
        }
        if (a.enabled) {
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                Column(Modifier.weight(1f)) { FieldLabel("热点名称 (SSID)"); InputField(a.ssid, { v -> update { ssid = v } }) }
                Column(Modifier.weight(1f)) { FieldLabel("热点密码"); InputField(a.password, { v -> update { password = v } }) }
            }
        }
    } else if (listOf("wifi", "bluetooth", "mobileData", "airplane", "dnd").contains(a.type)) {
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text("${if (a.enabled) "打开 " else "关闭 "}${Options.ACT_TYPES[a.type]}", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            AppSwitch(a.enabled, { update { enabled = !enabled } })
        }
    } else if (a.type == "openApp") {
        FieldLabel("选择要拉起的 App", top = 8.dp)
        SelectField(a.app, appOptions.map { it to it }, { v -> update { app = v } })
    } else if (a.type == "volume" || a.type == "brightness") {
        FieldLabel("${if (a.type == "volume") "铃声音量" else "屏幕亮度"} ${a.value}%", top = 10.dp)
        Slider(value = a.value.toFloat(), onValueChange = { update { value = it.toInt() } }, valueRange = 0f..100f, steps = 19)
    } else if (a.type == "ringMode") {
        FieldLabel("响铃模式", top = 8.dp)
        SelectField(a.mode, listOf("响铃" to "响铃", "振动" to "振动", "静音" to "静音"), { v -> update { mode = v } })
    }
}
