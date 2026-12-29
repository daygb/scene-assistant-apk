package com.sceneassistant.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object C {
    val BG = Color(0xFFF4F6FB)
    val SURFACE = Color(0xFFFFFFFF)
    val SURFACE2 = Color(0xFFEEF1F8)
    val SURFACE3 = Color(0xFFF8FAFE)
    val PRIMARY = Color(0xFF4F46E5)
    val PRIMARY_DARK = Color(0xFF3B32C4)
    val PRIMARY_SOFT = Color(0xFFEEF0FF)
    val TEXT = Color(0xFF1B2033)
    val MUTED = Color(0xFF6B7280)
    val FAINT = Color(0xFF9AA1B2)
    val BORDER = Color(0xFFE5E8F2)
    val OK = Color(0xFF16A34A)
    val OK_SOFT = Color(0xFFE8F8EE)
    val WARN = Color(0xFFD97706)
    val WARN_SOFT = Color(0xFFFEF3E2)
    val WARN_TEXT = Color(0xFF92400E)
    val DANGER = Color(0xFFDC2626)
    val DANGER_SOFT = Color(0xFFFDECEC)
}

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = C.PRIMARY,
            onPrimary = Color.White,
            secondary = C.PRIMARY,
            background = C.BG,
            surface = C.SURFACE,
            onSurface = C.TEXT,
            onSurfaceVariant = C.MUTED,
            outline = C.BORDER,
            error = C.DANGER
        ),
        typography = androidx.compose.material3.Typography(
            titleLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp),
            titleMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 15.sp),
            bodyMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 13.sp),
            labelMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 11.sp)
        ),
        content = content
    )
}
