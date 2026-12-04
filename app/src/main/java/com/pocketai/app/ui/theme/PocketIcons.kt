package com.pocketai.app.ui.theme

import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color

/**
 * Pocket AI icon set — one consistent 24px grid, 1.75 stroke, round caps.
 * The same path data is used on the design canvas, so app and design match.
 * Icons are drawn in black and tinted by Icon(tint = ...).
 */
object PocketIcons {
    private fun icon(name: String, vararg paths: String, stroke: Float = 1.75f): ImageVector {
        val b = ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f)
        paths.forEach { d ->
            b.addPath(
                pathData = addPathNodes(d),
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = stroke,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
        }
        return b.build()
    }

    val Chat = icon("chat", "M20 11.5a8 8 0 0 1-8 8H4.8a.6.6 0 0 1-.45-1l1.2-1.4A8 8 0 1 1 20 11.5z", "M8.5 11.5h.01 M12 11.5h.01 M15.5 11.5h.01")
    val Vault = icon("vault", "M12 3 3 7.5 12 12l9-4.5z", "M3 12l9 4.5 9-4.5", "M3 16.5 12 21l9-4.5")
    val Research = icon("research", "M17 10.5a6.5 6.5 0 1 1-13 0 6.5 6.5 0 0 1 13 0z", "M20.5 20.5l-5-5", "M10.5 7.6l.85 2.05 2.05.85-2.05.85-.85 2.05-.85-2.05-2.05-.85 2.05-.85z")
    val Schedule = icon("schedule", "M8 3v3 M16 3v3 M4 9h16", "M6 5h12a2 2 0 0 1 2 2v11a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V7a2 2 0 0 1 2-2z", "M9 14.5l2 2 4-4")
    val Connections = icon("connections", "M7.5 12a2.5 2.5 0 1 1-5 0 2.5 2.5 0 0 1 5 0z", "M21.5 6a2.5 2.5 0 1 1-5 0 2.5 2.5 0 0 1 5 0z", "M21.5 18a2.5 2.5 0 1 1-5 0 2.5 2.5 0 0 1 5 0z", "M7.2 10.9l9.6-3.8 M7.2 13.1l9.6 3.8")
    val Menu = icon("menu", "M4 8h16 M4 16h10")
    val Voice = icon("voice", "M4 10v4 M8 6v12 M12 3v18 M16 7v10 M20 10v4")
    val Mic = icon("mic", "M12 3a3 3 0 0 1 3 3v5a3 3 0 0 1-6 0V6a3 3 0 0 1 3-3z", "M18.5 11a6.5 6.5 0 0 1-13 0 M12 17.5V21")
    val Plus = icon("plus", "M12 5v14 M5 12h14", stroke = 2f)
    val Back = icon("back", "M15 6l-6 6 6 6")
    val Forward = icon("forward", "M9 6l6 6-6 6", stroke = 2f)
    val ChevronDown = icon("chevron", "M6 9l6 6 6-6", stroke = 2.2f)
    val ArrowOut = icon("arrowOut", "M7 17 17 7 M8 7h9v9", stroke = 1.9f)
    val Send = icon("send", "M12 19V5 M6 11l6-6 6 6", stroke = 2f)
    val Sparkle = icon("sparkle", "M12 3l1.8 4.2L18 9l-4.2 1.8L12 15l-1.8-4.2L6 9l4.2-1.8z", "M18.5 15.5l.8 1.7 1.7.8-1.7.8-.8 1.7-.8-1.7-1.7-.8 1.7-.8z")
    val Search = icon("search", "M17 10.5a6.5 6.5 0 1 1-13 0 6.5 6.5 0 0 1 13 0z", "M20.5 20.5l-5-5")
    val Clock = icon("clock", "M12 7v5l3 2", "M21 12a9 9 0 1 1-18 0 9 9 0 0 1 18 0z")
    val Check = icon("check", "M5 12.5l4.5 4.5L19 7.5", stroke = 2.4f)
    val Link = icon("link", "M10 13a5 5 0 0 0 7.5.5l3-3a5 5 0 0 0-7-7l-1.7 1.7", "M14 11a5 5 0 0 0-7.5-.5l-3 3a5 5 0 0 0 7 7l1.7-1.7")
    val Video = icon("video", "M4 6a2 2 0 0 1 2-2h12a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2z", "M10 9v6l5-3z")
    val Doc = icon("doc", "M14 3H7a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2V8z", "M14 3v5h5 M9 13h6 M9 17h4")
    val Image = icon("image", "M4 6a2 2 0 0 1 2-2h12a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2z", "M4 16l5-5 4 4 2-2 5 5 M15.5 8.5h.01")
    val Note = icon("note", "M4 20h4L19 9a2.8 2.8 0 0 0-4-4L4 16z", "M13.5 6.5l4 4")
    val Audio = icon("audio", "M9 18V6l10-2v12", "M9 18a3 3 0 1 1-6 0 3 3 0 0 1 6 0z M19 16a3 3 0 1 1-6 0 3 3 0 0 1 6 0z")
    val Star = icon("star", "M12 3.5l2.6 5.3 5.9.9-4.3 4.1 1 5.8L12 16.9l-5.2 2.7 1-5.8L3.5 9.7l5.9-.9z")
    val Share = icon("share", "M12 15V3 M7 8l5-5 5 5", "M5 13v6a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2v-6")
    val Trash = icon("trash", "M4 7h16 M10 11v6 M14 11v6", "M6 7l1 12a2 2 0 0 0 2 2h6a2 2 0 0 0 2-2l1-12 M9 7V4h6v3")
    val More = icon("more", "M6 12h.01 M12 12h.01 M18 12h.01", stroke = 2.4f)
    val Cloud = icon("cloud", "M7 18a4.5 4.5 0 0 1-.5-9 6 6 0 0 1 11.5 1.5 3.75 3.75 0 0 1 0 7.5z", "M12 15V10 M9.5 12.5 12 10l2.5 2.5")
    val Key = icon("key", "M15 9a3 3 0 1 1-6 0 3 3 0 0 1 6 0z", "M12 12v9 M12 17h3 M12 20h2")
    val Pause = icon("pause", "M9 6v12 M15 6v12", stroke = 2.2f)
    val Close = icon("close", "M6 6l12 12 M18 6 6 18", stroke = 2f)
}
