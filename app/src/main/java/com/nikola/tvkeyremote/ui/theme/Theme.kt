package com.nikola.tvkeyremote.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Teal = Color(0xFF4FD1C5)
val Bg = Color(0xFF0C1218)
val Surface1 = Color(0xFF141E28)
val Surface2 = Color(0xFF1E2E3E)
val TextMain = Color(0xFFE9EFF4)
val TextDim = Color(0xFF93A6B5)
val Danger = Color(0xFFE06A6A)
val Warn = Color(0xFFE2B34C)

/** One accent color per profile, assigned round-robin. */
val profileColors = listOf(
    Teal,
    Color(0xFFE2A54C),
    Color(0xFF7D9BE8),
    Color(0xFFE07A7A),
    Color(0xFF9BC978),
    Color(0xFFC98BD9),
)

@Composable
fun TvTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Teal,
            onPrimary = Color(0xFF06282B),
            background = Bg,
            onBackground = TextMain,
            surface = Surface1,
            onSurface = TextMain,
            surfaceVariant = Surface2,
            onSurfaceVariant = TextDim,
            error = Danger,
        ),
        content = content,
    )
}
