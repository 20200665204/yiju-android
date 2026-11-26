package com.yiju.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// 「意居」定制高对比度温润配色（兼顾户外强光可读性与长时间看房复盘护眼）
val YiJuPrimary = Color(0xFF0F766E)        // 意居青黛绿
val YiJuPrimaryDark = Color(0xFF115E59)
val YiJuPrimarySoft = Color(0xFFCCFBF1)
val YiJuBackground = Color(0xFFF5F7FA)     // 清爽柔和灰白背景，凸显白色信息卡片
val YiJuSurface = Color(0xFFFFFFFF)
val YiJuTextPrimary = Color(0xFF0F172A)
val YiJuTextSecondary = Color(0xFF475569)

val DangerRed = Color(0xFFDC2626)          // 录音实况 / 水电刺客预警 / 有坑标记
val DangerRedSoft = Color(0xFFFEE2E2)
val WarningAmber = Color(0xFFD97706)       // 防坑提示卡 / 待商议提醒
val WarningAmberSoft = Color(0xFFFEF3C7)
val SuccessGreen = Color(0xFF15803D)       // 民水民电 / 晋级首选 / 已确认没坑
val SuccessGreenSoft = Color(0xFFDCFCE7)
val PurpleAccent = Color(0xFF6D28D9)       // 终评决胜轮专属色
val PurpleAccentSoft = Color(0xFFEDE9FE)

private val YiJuLightColors = lightColorScheme(
    primary = YiJuPrimary,
    onPrimary = Color.White,
    primaryContainer = YiJuPrimarySoft,
    onPrimaryContainer = YiJuPrimaryDark,
    secondary = Color(0xFF0369A1),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE0F2FE),
    onSecondaryContainer = Color(0xFF0C4A6E),
    tertiary = WarningAmber,
    tertiaryContainer = WarningAmberSoft,
    background = YiJuBackground,
    onBackground = YiJuTextPrimary,
    surface = YiJuSurface,
    onSurface = YiJuTextPrimary,
    surfaceVariant = Color(0xFFF1F5F9),
    onSurfaceVariant = YiJuTextSecondary,
    error = DangerRed,
    errorContainer = DangerRedSoft
)

@Composable
fun YiJuTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = YiJuLightColors,
        content = content
    )
}
