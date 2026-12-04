package com.pocketai.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.pocketai.app.R

/** Pocket AI palette — taken from the design canvas. */
object Pocket {
    val Paper = Color(0xFFF6F6F3)
    val Surface = Color(0xFFFFFFFF)
    val Soft = Color(0xFFF0F0EC)
    val Chip = Color(0xFFECECE7)
    val Line = Color(0xFFE3E3DE)
    val Ink = Color(0xFF141414)
    val InkRaised = Color(0xFF2A2A2A)
    val Muted = Color(0xFF6B6B66)
    val Faint = Color(0xFFA3A39E)
    val Lime = Color(0xFFCFE07A)
    val LimeSoft = Color(0xFFEEF4D2)
    val LimeDeep = Color(0xFF3F4A0E)
    val Lavender = Color(0xFFB3A9E6)
    val LavenderInk = Color(0xFF1E1838)
    val LavenderDeep = Color(0xFF5A4FB0)
    val Danger = Color(0xFFB4232C)
}

val Jakarta = FontFamily(
    Font(R.font.jakarta_regular, FontWeight.Normal),
    Font(R.font.jakarta_medium, FontWeight.Medium),
    Font(R.font.jakarta_semibold, FontWeight.SemiBold),
    Font(R.font.jakarta_bold, FontWeight.Bold),
    Font(R.font.jakarta_extrabold, FontWeight.ExtraBold),
)

object PType {
    val display = TextStyle(fontFamily = Jakarta, fontWeight = FontWeight.ExtraBold, fontSize = 30.sp, letterSpacing = (-0.8).sp, lineHeight = 34.sp)
    val title = TextStyle(fontFamily = Jakarta, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp, letterSpacing = (-0.4).sp, lineHeight = 27.sp)
    val section = TextStyle(fontFamily = Jakarta, fontWeight = FontWeight.Bold, fontSize = 16.sp)
    val body = TextStyle(fontFamily = Jakarta, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 23.sp)
    val bodyStrong = TextStyle(fontFamily = Jakarta, fontWeight = FontWeight.Bold, fontSize = 14.sp, lineHeight = 19.sp)
    val label = TextStyle(fontFamily = Jakarta, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
    val caption = TextStyle(fontFamily = Jakarta, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp)
    val overline = TextStyle(fontFamily = Jakarta, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, letterSpacing = 0.4.sp)
}

@Composable
fun PocketTheme(content: @Composable () -> Unit) {
    val scheme = lightColorScheme(
        primary = Pocket.Ink,
        onPrimary = Color.White,
        secondary = Pocket.Lime,
        onSecondary = Pocket.Ink,
        background = Pocket.Paper,
        onBackground = Pocket.Ink,
        surface = Pocket.Surface,
        onSurface = Pocket.Ink,
        surfaceVariant = Pocket.Soft,
        onSurfaceVariant = Pocket.Muted,
        outline = Pocket.Line,
        error = Pocket.Danger,
    )
    MaterialTheme(colorScheme = scheme, content = content)
}
