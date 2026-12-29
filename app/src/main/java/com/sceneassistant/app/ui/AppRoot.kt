package com.sceneassistant.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.sceneassistant.app.model.Action
import com.sceneassistant.app.model.Condition
import com.sceneassistant.app.model.Scene
import com.sceneassistant.app.model.newAction
import com.sceneassistant.app.model.newCondition

@Composable
fun AppRoot(state: AppState) {
    var pendingDelete by remember { mutableStateOf<Scene?>(null) }
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                state.notifyPermissionsChanged()
                if (!state.device.simulated && state.device.autoCheck) state.startMonitor()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Box(modifier = Modifier.fillMaxSize().background(C.BG)) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.weight(1f)) {
                val editing = state.editing
                if (editing != null) {
                    val isNew = state.scenes.none { it.id == editing.id }
                    EditorScreen(
                        state = state, original = editing, isNew = isNew,
                        onBack = { state.editing = null },
                        onSave = { draft ->
                            state.scenes = if (isNew) (state.scenes + draft).toMutableList()
                            else state.scenes.map { if (it.id == draft.id) draft else it }.toMutableList()
                            state.saveScenes()
                            state.editing = null
                            state.toast("场景已保存")
                        },
                        onDelete = { pendingDelete = it }
                    )
                } else when (state.tab) {
                    0 -> ScenesScreen(
                        state = state,
                        onNew = {
                            state.editing = Scene(
                                id = "s" + System.currentTimeMillis(),
                                name = "新场景",
                                conditions = mutableListOf(newCondition("time")),
                                actions = mutableListOf(newAction("hotspot"))
                            )
                        },
                        onEdit = { state.editing = it }
                    )
                    1 -> PermissionsScreen(state)
                    else -> SimulatorScreen(state)
                }
            }
            if (state.editing == null) BottomTabs(state)
        }

        if (state.toastText.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 86.dp, start = 24.dp, end = 24.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF1B2033))
                    .padding(horizontal = 15.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) { Text(state.toastText, fontSize = 12.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold, color = Color.White) }
        }
    }

    pendingDelete?.let { scene ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("删除场景") },
            text = { Text("确定删除场景「${scene.name}」吗？") },
            confirmButton = {
                TextButton(onClick = {
                    state.scenes = state.scenes.filter { it.id != scene.id }.toMutableList()
                    state.saveScenes()
                    state.editing = null
                    pendingDelete = null
                    state.toast("场景已删除")
                }) { Text("删除", color = C.DANGER) }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("取消") } }
        )
    }
}

@Composable
private fun BottomTabs(state: AppState) {
    val tabs = listOf(
        Triple(0, "场景", Icons.Rounded.Layers),
        Triple(1, "权限", Icons.Rounded.Shield),
        Triple(2, "模拟", Icons.Rounded.Tune)
    )
    Row(
        modifier = Modifier.fillMaxWidth().background(C.SURFACE).border(1.dp, C.BORDER).padding(bottom = 8.dp),
        horizontalArrangement = Arrangement.SpaceAround
    ) {
        tabs.forEach { entry ->
            val idx = entry.first
            val label = entry.second
            val icon: ImageVector = entry.third
            val active = state.tab == idx
            Column(
                modifier = Modifier.weight(1f).clickable { state.tab = idx }.padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier.size(44.dp, 26.dp).clip(RoundedCornerShape(50))
                        .background(if (active) C.PRIMARY_SOFT else Color.Transparent),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, null, tint = if (active) C.PRIMARY else C.FAINT, modifier = Modifier.size(18.dp))
                }
                Text(label, fontSize = 10.5.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                    color = if (active) C.PRIMARY else C.FAINT, modifier = Modifier.padding(top = 3.dp))
            }
        }
    }
}
