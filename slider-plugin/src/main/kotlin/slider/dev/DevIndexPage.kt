package slider.dev

import java.net.URLEncoder
import java.nio.charset.StandardCharsets

/**
 * Generated landing page of the dev server: selects a deck and exposes the
 * live share link plus its QR code. Pure HTML rendering.
 */
public object DevIndexPage {
    public fun render(
        host: String,
        port: Int,
        decks: List<String>,
        selected: String?,
    ): String {
        val sorted = decks.sorted()
        val active = selected?.trim()?.takeIf { it.isNotEmpty() && sorted.contains(it) }
        val shareUrl = DevShareLink.deckUrl(host, port, active)
        val qrQuery = active?.let { "?deck=${encode(it)}" }.orEmpty()
        return buildString {
            appendLine("<!DOCTYPE html>")
            appendLine("<html lang=\"en\">")
            appendLine("<head><meta charset=\"utf-8\"><title>Slider Dev</title>")
            appendLine(
                "<style>body{font-family:system-ui,sans-serif;margin:2rem;max-width:760px}" +
                    "li{margin:.35rem 0}a.active{font-weight:700}img{border:1px solid #ddd}</style>",
            )
            appendLine("</head><body>")
            appendLine("<h1>Slider Dev</h1>")
            appendLine("<p>Live server — select a deck and share the live link.</p>")
            appendLine("<ul>")
            if (sorted.isEmpty()) appendLine("<li><em>No rendered deck yet.</em></li>")
            sorted.forEach { deck ->
                val activeClass = if (deck == active) " class=\"active\"" else ""
                appendLine("<li><a$activeClass href=\"/?deck=${encode(deck)}\">${escape(deck)}</a></li>")
            }
            appendLine("</ul>")
            appendLine("<h2>Share live</h2>")
            appendLine("<p>Live link: <a href=\"${escape(shareUrl)}\">${escape(shareUrl)}</a></p>")
            appendLine("<p>QR: <img src=\"/__slider_dev/qr.svg$qrQuery\" alt=\"Share QR code\" width=\"256\" height=\"256\"></p>")
            appendLine("</body></html>")
        }
    }

    private fun encode(value: String): String = URLEncoder.encode(value, StandardCharsets.UTF_8)

    private fun escape(value: String): String =
        value
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&#39;")
}
