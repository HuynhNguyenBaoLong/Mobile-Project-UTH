package com.example.mymoney.ui.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

object VcnThemeState {
    var isDark by mutableStateOf(false)
    var isStatusBarOnBrandOrange by mutableStateOf(false)
}

// Brand Orange (giữ đồng bộ cả Sáng và Tối)
val VcnOrange = Color(0xFFFF6E1A)
val VcnOrangeGradientStart = Color(0xFFFF7A26)
val VcnOrangeGradientEnd = Color(0xFFFF5500)

// Adaptive Surfaces & Text (tự đổi mượt mà khi bật/tắt Chế độ tối)
val VcnOrangeLight: Color
    get() = if (VcnThemeState.isDark) Color(0xFF332116) else Color(0xFFFFF3EC)
val VcnOrangeBorder: Color
    get() = if (VcnThemeState.isDark) Color(0xFF6B391E) else Color(0xFFFFD8C2)

val VcnDarkSlate: Color
    get() = if (VcnThemeState.isDark) Color(0xFF232A38) else Color(0xFF1E2229)
val VcnDarkCardSurface: Color
    get() = if (VcnThemeState.isDark) Color(0xFF2B3344) else Color(0xFF262B34)

val VcnSoftGray: Color
    get() = if (VcnThemeState.isDark) Color(0xFF11141A) else Color(0xFFF6F7F9)
val VcnCardSurface: Color
    get() = if (VcnThemeState.isDark) Color(0xFF1B202A) else Color(0xFFFFFFFF)
val VcnDividerGray: Color
    get() = if (VcnThemeState.isDark) Color(0xFF2C3444) else Color(0xFFECEFF3)
val VcnTextPrimary: Color
    get() = if (VcnThemeState.isDark) Color(0xFFF3F4F6) else Color(0xFF1A1D21)
val VcnTextSecondary: Color
    get() = if (VcnThemeState.isDark) Color(0xFF9CA3AF) else Color(0xFF6B7280)

val VcnGreen: Color
    get() = if (VcnThemeState.isDark) Color(0xFF4ADE80) else Color(0xFF2E7D32)
val VcnGreenBg: Color
    get() = if (VcnThemeState.isDark) Color(0xFF152C1E) else Color(0xFFEAF7EE)

val VcnRed: Color
    get() = if (VcnThemeState.isDark) Color(0xFFF87171) else Color(0xFFE53935)
val VcnRedBg: Color
    get() = if (VcnThemeState.isDark) Color(0xFF331B1F) else Color(0xFFFFEBEE)

// Category Pastel Background Colors
val PastelOrange: Color
    get() = if (VcnThemeState.isDark) Color(0xFF3A2416) else Color(0xFFFFE6D5)
val PastelBlue: Color
    get() = if (VcnThemeState.isDark) Color(0xFF17293D) else Color(0xFFE3F2FD)
val PastelGreen: Color
    get() = if (VcnThemeState.isDark) Color(0xFF162E20) else Color(0xFFE8F5E9)
val PastelPurple: Color
    get() = if (VcnThemeState.isDark) Color(0xFF2C1D38) else Color(0xFFF3E5F5)
val PastelYellow: Color
    get() = if (VcnThemeState.isDark) Color(0xFF362C15) else Color(0xFFFFF8E1)
val PastelPink: Color
    get() = if (VcnThemeState.isDark) Color(0xFF381B27) else Color(0xFFFCE4EC)
val PastelTeal: Color
    get() = if (VcnThemeState.isDark) Color(0xFF142E2B) else Color(0xFFE0F2F1)
val PastelGray: Color
    get() = if (VcnThemeState.isDark) Color(0xFF252C38) else Color(0xFFF1F5F9)
