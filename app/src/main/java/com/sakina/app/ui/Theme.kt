package com.sakina.app.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.LocalLayoutDirection
import com.sakina.app.data.Cfg

class Sk(
    val dark: Boolean,
    val bg: Color,
    val card: Color,
    val ink: Color,
    val mu: Color,
    val ch: Color,
    val n1: Color,
    val n2: Color,
    val n3: Color,
    val accent: Color,
    val accentLight: Color,
    val sage: Color,
    val sageLight: Color
)

fun makeSk(dark: Boolean, acc: String): Sk {
    val a: Color
    val al: Color
    when (acc) {
        "sage" -> { a = Color(0xFF5E8F7E); al = if (dark) Color(0xFF27403A) else Color(0xFFDCE8E1) }
        "rose" -> { a = Color(0xFFD98F9B); al = if (dark) Color(0xFF3D2A30) else Color(0xFFF6DDE2) }
        "gold" -> { a = Color(0xFFD4AC5B); al = if (dark) Color(0xFF3B3322) else Color(0xFFF5E8C8) }
        else -> { a = Color(0xFFE0A57E); al = if (dark) Color(0xFF3A2F2B) else Color(0xFFF8E4D4) }
    }
    return if (dark) {
        Sk(
            true, Color(0xFF10152A), Color(0xFF1B2240), Color(0xFFEDEFF7), Color(0xFFA9B1CF), Color(0xFF262E52),
            Color(0xFF1B2543), Color(0xFF2E3B6B), Color(0xFF5A6A9A), a, al, Color(0xFF5E8F7E), Color(0xFF27403A)
        )
    } else {
        Sk(
            false, Color(0xFFF7F2EA), Color(0xFFFFFDF9), Color(0xFF1F2745), Color(0xFF5C6488), Color(0xFFEEF0F6),
            Color(0xFF1B2543), Color(0xFF2E3B6B), Color(0xFF5A6A9A), a, al, Color(0xFF5E8F7E), Color(0xFFDCE8E1)
        )
    }
}

val LocalSk = staticCompositionLocalOf { makeSk(false, "pe") }

@Composable
fun SakinaTheme(content: @Composable () -> Unit) {
    val mode = Cfg.str("theme", "auto")
    val dark = when (mode) {
        "dark" -> true
        "light" -> false
        else -> isSystemInDarkTheme()
    }
    val sk = makeSk(dark, Cfg.str("acc", "pe"))
    val scheme = if (dark) {
        darkColorScheme(
            primary = sk.n3, background = sk.bg, surface = sk.card,
            onSurface = sk.ink, onBackground = sk.ink
        )
    } else {
        lightColorScheme(
            primary = sk.n2, background = sk.bg, surface = sk.card,
            onSurface = sk.ink, onBackground = sk.ink
        )
    }
    CompositionLocalProvider(
        LocalSk provides sk,
        LocalLayoutDirection provides LayoutDirection.Rtl
    ) {
        MaterialTheme(colorScheme = scheme) { content() }
    }
}
