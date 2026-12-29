package com.sceneassistant.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sceneassistant.app.engine.ConditionEvaluator
import com.sceneassistant.app.model.Scene
import com.sceneassistant.app.model.actText
import com.sceneassistant.app.model.condText

@Composable
fun ScenesScreen(state: AppState, onNew: () -> Unit, onEdit: (Scene) -> Unit) {
    val enabled = state.scenes.count { it.enabled }
    Column(modifier = Modifier.fillMaxSize()) {
        PageHeader(
            title = "我的场景",
            subtitle = "已启用 $enabled 个 · 条件满足时自动执行",
            action = { CircleButton(Icons.Rounded.Add, onClick = onNew, primary = true) }
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(Brush.horizontalGradient(listOf(Color(0xFF4F46E5), Color(0xFF6D5CE7))))
                        .padding(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Bolt, null, tint = Color.White, modifier = Modifier.size(15.dp))
                                Text(" 自动触发引擎运行中", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                            }
                            Text(
                                "最近检测：${state.logs.firstOrNull()?.time ?: "尚未检测"} · ${if (state.device.simulated) "模拟时间" else "当前时间"} ${ConditionEvaluator.nowTime()}",
                                fontSize = 11.sp, color = Color.White.copy(alpha = 0.82f), modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                        SmallButton("去模拟", onClick = { state.tab = 2 }, soft = false)
                    }
                }
            }
            items(state.scenes, key = { it.id }) { s ->
                SceneCard(
                    scene = s,
                    device = state.device,
                    onToggle = {
                        val updated = s.copyDeep().apply { this.enabled = !this.enabled }
                        state.scenes = state.scenes.map { if (it.id == s.id) updated else it }
                        state.saveScenes()
                        state.toast("${s.name} ${if (updated.enabled) "已启用" else "已停用"}")
                    },
                    onForce = { state.forceRun(s); state.toast("已模拟执行「${s.name}」") },
                    onClick = { onEdit(s) }
                )
            }
            if (state.scenes.isEmpty()) {
                item {
                    Text("还没有场景，点击右上角 + 创建第一个自动场景", fontSize = 12.5.sp, color = C.MUTED, modifier = Modifier.padding(vertical = 30.dp))
                }
            }
        }
    }
}

@Composable
private fun SceneCard(
    scene: Scene,
    device: com.sceneassistant.app.model.DeviceState,
    onToggle: () -> Unit,
    onForce: () -> Unit,
    onClick: () -> Unit
) {
    val results = scene.conditions.map { condText(it) to ConditionEvaluator.evalCondition(it, device) }
    val hit = results.isNotEmpty() && if (scene.join == "OR") results.any { it.second } else results.all { it.second }
    AppCard(modifier = Modifier.clickable(onClick = onClick), padding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(hexColor(scene.color).copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(iconFor(scene.icon), null, tint = hexColor(scene.color), modifier = Modifier.size(20.dp))
            }
            Column(modifier = Modifier.weight(1f).padding(start = 11.dp)) {
                Text(scene.name, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = C.TEXT, maxLines = 1)
                Text("${scene.conditions.size} 个条件 · ${scene.join} 组合 · ${scene.actions.size} 个动作", fontSize = 11.sp, color = C.FAINT, modifier = Modifier.padding(top = 3.dp))
            }
            AppSwitch(scene.enabled, onToggle)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 11.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(C.SURFACE3)
                .border(1.dp, C.BORDER, RoundedCornerShape(12.dp))
                .padding(horizontal = 10.dp, vertical = 9.dp)
        ) {
            Text(buildAnnotatedString {
                if (results.isEmpty()) append("未设置触发条件")
                else results.forEachIndexed { i, (text, ok) ->
                    if (i > 0) withStyle(SpanStyle(color = C.PRIMARY, fontWeight = FontWeight.ExtraBold)) { append(" ${scene.join} ") }
                    withStyle(SpanStyle(color = if (ok) C.OK else C.MUTED, fontWeight = if (ok) FontWeight.Bold else FontWeight.Normal)) { append(text) }
                }
                if (hit) withStyle(SpanStyle(color = C.OK, fontWeight = FontWeight.ExtraBold)) { append(" · 已命中") }
            }, fontSize = 11.5.sp, lineHeight = 17.sp)
        }
        Row(modifier = Modifier.fillMaxWidth().padding(top = 9.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            scene.actions.forEach { a -> Chip(actText(a), highlight = a.type == "hotspot") }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                "${if (scene.enabled) "自动监测中" else "已停用"}${if (scene.lastTriggered.isNotEmpty()) " · 上次 " + scene.lastTriggered else ""}",
                fontSize = 10.5.sp, color = C.FAINT
            )
            SmallButton("▶ 模拟执行", onClick = onForce)
        }
    }
}
