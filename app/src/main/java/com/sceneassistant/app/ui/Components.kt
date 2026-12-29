package com.sceneassistant.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

fun iconFor(name: String): ImageVector = when (name) {
    "layers" -> Icons.Rounded.Layers
    "moon" -> Icons.Rounded.DarkMode
    "hotspot" -> Icons.Rounded.WifiTethering
    "clock" -> Icons.Rounded.Schedule
    "wifi" -> Icons.Rounded.Wifi
    "bluetooth" -> Icons.Rounded.Bluetooth
    "pin" -> Icons.Rounded.LocationOn
    "battery" -> Icons.Rounded.BatteryChargingFull
    "shield" -> Icons.Rounded.Shield
    "sliders" -> Icons.Rounded.Tune
    "plus" -> Icons.Rounded.Add
    "play" -> Icons.Rounded.PlayArrow
    "back" -> Icons.Rounded.ArrowBack
    "trash" -> Icons.Rounded.Delete
    "check" -> Icons.Rounded.Check
    "close" -> Icons.Rounded.Close
    "app" -> Icons.Rounded.Apps
    "settings" -> Icons.Rounded.Settings
    "warning" -> Icons.Rounded.Warning
    "phone" -> Icons.Rounded.PhoneAndroid
    "signal" -> Icons.Rounded.SignalCellularAlt
    "bell" -> Icons.Rounded.NotificationsActive
    "sun" -> Icons.Rounded.LightMode
    "headphones" -> Icons.Rounded.Headphones
    "lock" -> Icons.Rounded.Lock
    "car" -> Icons.Rounded.DirectionsCar
    "airplane" -> Icons.Rounded.AirplanemodeActive
    "volume" -> Icons.Rounded.VolumeUp
    "brightness" -> Icons.Rounded.Brightness6
    "dnd" -> Icons.Rounded.DoNotDisturb
    else -> Icons.Rounded.Bolt
}

@Composable
fun hexColor(hex: String, fallback: Color = C.PRIMARY): Color = runCatching {
    Color(android.graphics.Color.parseColor(hex))
}.getOrDefault(fallback)

@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    bg: Color = C.SURFACE,
    borderColor: Color = C.BORDER,
    padding: Dp = 14.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(bg)
            .border(1.dp, borderColor, RoundedCornerShape(20.dp))
            .padding(padding),
        content = content
    )
}

@Composable
fun AppSwitch(checked: Boolean, onToggle: () -> Unit, modifier: Modifier = Modifier) {
    Switch(
        checked = checked,
        onCheckedChange = { onToggle() },
        modifier = modifier.width(52.dp).height(32.dp),
        colors = SwitchDefaults.colors(
            checkedThumbColor = Color.White,
            checkedTrackColor = C.PRIMARY,
            uncheckedThumbColor = Color.White,
            uncheckedTrackColor = Color(0xFFD3D8E6),
            uncheckedBorderColor = Color.Transparent
        )
    )
}

@Composable
fun SectionTitle(text: String, right: (@Composable () -> Unit)? = null) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 6.dp, start = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = C.MUTED, letterSpacing = 0.5.sp)
        right?.invoke()
    }
}

@Composable
fun Chip(text: String, highlight: Boolean = false) {
    Text(
        text = text,
        fontSize = 10.5.sp,
        fontWeight = FontWeight.SemiBold,
        color = if (highlight) C.PRIMARY else Color(0xFF4B5563),
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (highlight) C.PRIMARY_SOFT else C.SURFACE2)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    )
}

@Composable
fun PageHeader(title: String, subtitle: String, action: (@Composable () -> Unit)? = null) {
    Row(
        modifier = Modifier.fillMaxWidth().background(C.SURFACE).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = C.TEXT, letterSpacing = (-0.5).sp)
            Text(subtitle, fontSize = 11.5.sp, color = C.MUTED, modifier = Modifier.padding(top = 2.dp))
        }
        action?.invoke()
    }
}

@Composable
fun CircleButton(
    icon: ImageVector,
    onClick: () -> Unit,
    primary: Boolean = false,
    tint: Color = C.TEXT,
    bg: Color = C.SURFACE2,
    size: Dp = 38.dp
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .background(if (primary) C.PRIMARY else bg)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = if (primary) Color.White else tint, modifier = Modifier.size(19.dp))
    }
}

@Composable
fun SmallButton(text: String, onClick: () -> Unit, soft: Boolean = true) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (soft) C.PRIMARY_SOFT else C.SURFACE2)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = if (soft) C.PRIMARY else C.TEXT)
    }
}

@Composable
fun PrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(13.dp))
            .background(C.PRIMARY)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(5.dp))
        }
        Text(text, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
    }
}

@Composable
fun SegControl(options: List<Pair<String, String>>, selected: String, onSelect: (String) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(11.dp)).background(C.SURFACE2).padding(3.dp)
    ) {
        options.forEach { (value, label) ->
            val active = value == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (active) C.SURFACE else Color.Transparent)
                    .clickable { onSelect(value) }
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (active) C.PRIMARY else C.MUTED)
            }
        }
    }
}
