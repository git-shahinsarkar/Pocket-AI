package com.pocketai.app.capture

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jsoup.Jsoup
import java.net.URI

data class Extracted(
    val title: String?,
    val description: String?,
    val image: String?,
    val siteName: String?,
    val text: String?,
    /** Why the full content could not be read, when that happens. */
    val limitation: String? = null,
)

/**
 * Reads only what a page publicly serves (Open Graph tags + readable body text).
 * It never logs in, never bypasses paywalls, DRM or access controls. Content from the
 * web is treated as untrusted data everywhere it is used.
 */
object LinkExtractor {
    private const val MAX_TEXT = 40_000
    private val loginWalled = listOf("facebook.com", "fb.watch", "instagram.com", "x.com", "twitter.com", "threads.net", "linkedin.com")

    fun domainOf(url: String): String? = runCatching { URI(url).host?.removePrefix("www.")?.removePrefix("m.") }.getOrNull()

    fun firstUrl(text: String): String? = Regex("""https?://[^\s<>"]+""").find(text)?.value?.trimEnd('.', ',', ')', ']')

    fun isVideo(url: String): Boolean {
        val d = domainOf(url) ?: return false
        return d.contains("youtube.com") || d == "youtu.be" || d.contains("vimeo.com") || d.contains("tiktok.com") || url.contains("/reel")
    }

    suspend fun extract(url: String): Extracted = withContext(Dispatchers.IO) {
        val domain = domainOf(url).orEmpty()
        try {
            val doc = Jsoup.connect(url)
                .userAgent("Mozilla/5.0 (Linux; Android 14) PocketAI/0.1 (+reader)")
                .timeout(15_000)
                .followRedirects(true)
                .maxBodySize(3_000_000)
                .get()
            fun meta(vararg keys: String): String? = keys.firstNotNullOfOrNull { k ->
                doc.selectFirst("meta[property=$k], meta[name=$k]")?.attr("content")?.takeIf { it.isNotBlank() }
            }
            doc.select("script, style, nav, footer, header, aside, form, noscript, iframe").remove()
            val body = (doc.selectFirst("article") ?: doc.selectFirst("main") ?: doc.body())
            val paragraphs = body?.select("h1, h2, h3, p, li")?.map { it.text().trim() }?.filter { it.length > 2 }.orEmpty()
            val text = paragraphs.joinToString("\n").take(MAX_TEXT).ifBlank { null }
            val walled = loginWalled.any { domain.endsWith(it) }
            Extracted(
                title = meta("og:title", "twitter:title") ?: doc.title().ifBlank { null },
                description = meta("og:description", "description", "twitter:description"),
                image = meta("og:image", "twitter:image"),
                siteName = meta("og:site_name") ?: domain,
                text = if (walled) null else text,
                limitation = if (walled) "This app only shares a link. The post text needs a login, so only the link and preview were saved." else null,
            )
        } catch (e: Exception) {
            Extracted(null, null, null, domain, null, limitation = "Couldn't open the page (${e.javaClass.simpleName}). The link is saved.")
        }
    }
}
