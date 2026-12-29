package slider.export

import java.io.File
import java.util.Base64

/**
 * Produces a self-contained single-file HTML deck from a rendered Reveal.js
 * HTML file: stylesheets, scripts and images referenced locally are inlined
 * (CSS `url(...)` assets included as data URIs). External URLs are preserved.
 */
public object HtmlSingleFileInliner {
    private val LINK = Regex("""<link\b[^>]*\bhref\s*=\s*["']([^"']+)["'][^>]*>""", RegexOption.IGNORE_CASE)
    private val SCRIPT =
        Regex(
            """<script\b([^>]*)\bsrc\s*=\s*["']([^"']+)["']([^>]*)>\s*</script>""",
            RegexOption.IGNORE_CASE,
        )
    private val IMG = Regex("""<img\b([^>]*)\bsrc\s*=\s*["']([^"']+)["']([^>]*)>""", RegexOption.IGNORE_CASE)
    private val CSS_URL = Regex("""url\(\s*(['"]?)([^'")]+)\1\s*\)""")

    public fun inline(
        htmlFile: File,
        rootDir: File,
    ): String {
        val root = rootDir.canonicalFile
        val baseDir = htmlFile.parentFile ?: root
        var html = htmlFile.readText()
        html =
            LINK.replace(html) { match ->
                val tag = match.value
                if (!tag.contains("stylesheet", ignoreCase = true)) return@replace tag
                val href = match.groupValues[1]
                val cssFile = resolveLocal(baseDir, root, href) ?: return@replace tag
                val css = inlineCss(cssFile, root)
                "<style>$css</style>"
            }
        html =
            SCRIPT.replace(html) { match ->
                val before = match.groupValues[1]
                val src = match.groupValues[2]
                val after = match.groupValues[3]
                val scriptFile =
                    resolveLocal(baseDir, root, src)
                        ?: return@replace match.value
                "<script$before$after>${scriptFile.readText()}</script>"
            }
        html =
            IMG.replace(html) { match ->
                val before = match.groupValues[1]
                val src = match.groupValues[2]
                val after = match.groupValues[3]
                val imageFile = resolveLocal(baseDir, root, src) ?: return@replace match.value
                val uri = dataUri(imageFile)
                "<img$before src=\"$uri\"$after>"
            }
        return html
    }

    private fun inlineCss(
        cssFile: File,
        root: File,
    ): String {
        val css = cssFile.readText()
        return CSS_URL.replace(css) { match ->
            val target = match.groupValues[2]
            val asset = resolveLocal(cssFile.parentFile ?: root, root, target)
            if (asset == null) match.value else "url(\"${dataUri(asset)}\")"
        }
    }

    private fun resolveLocal(
        baseDir: File,
        root: File,
        reference: String,
    ): File? {
        val clean = reference.trim().substringBefore('?').substringBefore('#')
        if (clean.isBlank() ||
            clean.startsWith("http://") ||
            clean.startsWith("https://") ||
            clean.startsWith("data:") ||
            clean.startsWith("//") ||
            clean.contains("{")
        ) {
            return null
        }
        val file = File(baseDir, clean).canonicalFile
        if (file != root && !file.path.startsWith(root.path + File.separator)) return null
        return file.takeIf { it.isFile }
    }

    private fun dataUri(file: File): String {
        val encoded = Base64.getEncoder().encodeToString(file.readBytes())
        return "data:${mimeType(file)};base64,$encoded"
    }

    private fun mimeType(file: File): String =
        when (file.extension.lowercase()) {
            "css" -> "text/css"
            "js", "mjs" -> "application/javascript"
            "svg" -> "image/svg+xml"
            "png" -> "image/png"
            "jpg", "jpeg" -> "image/jpeg"
            "gif" -> "image/gif"
            "webp" -> "image/webp"
            "woff" -> "font/woff"
            "woff2" -> "font/woff2"
            "ttf" -> "font/ttf"
            "html", "htm" -> "text/html"
            else -> "application/octet-stream"
        }
}
