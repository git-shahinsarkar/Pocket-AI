package com.pocketai.app.capture

import android.content.Context
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import java.io.File
import java.util.zip.ZipFile

/** Pulls plain text out of saved files so AI can summarize and search them. */
object FileText {
    private const val MAX = 40_000

    fun read(context: Context, file: File, mime: String?): String? = runCatching {
        val name = file.name.lowercase()
        when {
            mime == "application/pdf" || name.endsWith(".pdf") -> pdf(context, file)
            name.endsWith(".docx") -> officeXml(file, Regex("word/document\\.xml"))
            name.endsWith(".pptx") -> officeXml(file, Regex("ppt/slides/slide\\d+\\.xml"))
            name.endsWith(".xlsx") -> officeXml(file, Regex("xl/sharedStrings\\.xml"))
            mime?.startsWith("text/") == true || name.endsWith(".txt") || name.endsWith(".md") || name.endsWith(".csv") ->
                file.readText().take(MAX)
            else -> null
        }
    }.getOrNull()?.trim()?.ifBlank { null }

    private fun pdf(context: Context, file: File): String {
        PDFBoxResourceLoader.init(context.applicationContext)
        PDDocument.load(file).use { doc ->
            val stripper = PDFTextStripper().apply { startPage = 1; endPage = minOf(doc.numberOfPages, 60) }
            return stripper.getText(doc).take(MAX)
        }
    }

    private fun officeXml(file: File, entry: Regex): String {
        val sb = StringBuilder()
        ZipFile(file).use { zip ->
            zip.entries().asSequence().filter { entry.matches(it.name) }.sortedBy { it.name }.forEach { e ->
                val xml = zip.getInputStream(e).bufferedReader().readText()
                val text = xml.replace(Regex("</w:p>|</a:p>|</si>"), "\n").replace(Regex("<[^>]+>"), "")
                sb.append(text).append('\n')
                if (sb.length > MAX) return sb.take(MAX).toString()
            }
        }
        return sb.toString()
    }
}
