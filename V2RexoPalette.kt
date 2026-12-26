package com.v2ray.ang.ui.mobile.v2rexo

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.v2ray.ang.AppConfig
import com.v2ray.ang.handler.MmkvManager

/** یک پالت رنگی که کاربر از تنظیمات انتخاب می‌کنه. */
data class V2Palette(
    val key: String,
    val name: String,
    val accent: Color,
    val primary: Color,
    val primaryDark: Color,
)

fun contrastOn(c: Color): Color = if (c.luminance() > 0.5f) Color.Black else Color.White

object V2Palettes {
    val items: List<V2Palette> = listOf(
        V2Palette("blue", "آبی V2Rexo", Color(0xFF1A8CFF), Color(0xFF0A6CFF), Color(0xFF4DA3FF)),
        V2Palette("cyan", "فیروزه‌ای", Color(0xFF06B6D4), Color(0xFF0E7490), Color(0xFF67E8F9)),
        V2Palette("violet", "بنفش", Color(0xFF8B5CF6), Color(0xFF6D28D9), Color(0xFFC4B5FD)),
        V2Palette("emerald", "سبز", Color(0xFF10B981), Color(0xFF047857), Color(0xFF6EE7B7)),
        V2Palette("orange", "نارنجی", Color(0xFFF97910), Color(0xFFC2570C), Color(0xFFFDBA74)),
        V2Palette("rose", "صورتی", Color(0xFFF43F5E), Color(0xFFBE123C), Color(0xFFFDA4AF)),
    )

    var currentKey: String by mutableStateOf(
        MmkvManager.decodeSettingsString(AppConfig.PREF_THEME_PALETTE, "blue") ?: "blue"
    )
        private set

    val current: V2Palette
        get() = items.firstOrNull { it.key == currentKey } ?: items[0]

    fun select(key: String) {
        currentKey = key
        MmkvManager.encodeSettings(AppConfig.PREF_THEME_PALETTE, key)
    }
}
