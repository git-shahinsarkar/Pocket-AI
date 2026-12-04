package com.pocketai.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.pocketai.app.ui.theme.PType
import com.pocketai.app.ui.theme.Pocket

/** Small Markdown renderer for AI answers and reports: headings, bullets, numbered lists, **bold**. */
@Composable
fun MarkdownText(md: String, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        md.lines().forEach { raw ->
            val line = raw.trimEnd()
            when {
                line.isBlank() -> {}
                line.startsWith("### ") -> Text(inline(line.removePrefix("### ")), style = PType.bodyStrong, modifier = Modifier.padding(top = 6.dp))
                line.startsWith("## ") -> Text(inline(line.removePrefix("## ")), style = PType.section, modifier = Modifier.padding(top = 10.dp))
                line.startsWith("# ") -> Text(inline(line.removePrefix("# ")), style = PType.title, modifier = Modifier.padding(top = 10.dp))
                line.trimStart().startsWith("- ") || line.trimStart().startsWith("* ") || line.trimStart().startsWith("• ") ->
                    Row { Text("•  ", style = PType.body); Text(inline(line.trimStart().drop(2)), style = PType.body) }
                Regex("""^\s*\d+[.)]\s""").containsMatchIn(line) -> {
                    val num = line.trimStart().substringBefore(' ')
                    Row { Text("$num ", style = PType.body.copy(fontWeight = FontWeight.Bold)); Text(inline(line.trimStart().substringAfter(' ')), style = PType.body) }
                }
                line.startsWith("---") -> {}
                else -> Text(inline(line), style = PType.body)
            }
        }
    }
}

private fun inline(s: String): AnnotatedString = buildAnnotatedString {
    var i = 0
    while (i < s.length) {
        val start = s.indexOf("**", i)
        if (start < 0) { append(s.substring(i)); break }
        val end = s.indexOf("**", start + 2)
        if (end < 0) { append(s.substring(i)); break }
        append(s.substring(i, start))
        withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = Pocket.Ink)) { append(s.substring(start + 2, end)) }
        i = end + 2
    }
}
