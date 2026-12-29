package slider.dev

import java.io.File

/**
 * Safe static-file route resolution for the local dev server: maps a request
 * path to a file under the served root, rejects path traversal and serves the
 * first rendered deck (or `index.html`) for `/`.
 */
public object DevPathResolver {
    public fun resolve(
        root: File,
        requestPath: String,
    ): File? {
        if (!root.isDirectory) return null
        val clean = requestPath.substringBefore('?').substringBefore('#').trimStart('/')
        val candidate =
            if (clean.isEmpty()) {
                indexFile(root)
            } else {
                File(root, clean)
            } ?: return null
        val canonicalRoot = root.canonicalFile
        val canonical = candidate.canonicalFile
        if (canonical != canonicalRoot && !canonical.path.startsWith(canonicalRoot.path + File.separator)) return null
        return canonical.takeIf { it.isFile }
    }

    public fun listDecks(root: File): List<String> {
        if (!root.isDirectory) return emptyList()
        return root
            .listFiles { file -> file.isFile && file.extension == "html" }
            .orEmpty()
            .sortedBy { it.name }
            .map { it.nameWithoutExtension }
            // Hub sidecars (`index.html`, `lang-<code>.html`) are not decks.
            .filterNot { it == HUB_INDEX || LANG_PAGE.matches(it) }
    }

    private const val HUB_INDEX = "index"
    private val LANG_PAGE = Regex("^lang-[a-z]{2}(?:-[A-Za-z0-9]+)?$")

    public fun resolveDeck(
        root: File,
        deck: String,
    ): File? {
        val clean = deck.trim().removeSuffix(".html")
        if (clean.isBlank() || clean.contains('/') || clean.contains('\\') || clean.contains("..")) return null
        return resolve(root, "/$clean.html")
    }

    private fun indexFile(root: File): File? =
        root.resolve("index.html").takeIf { it.isFile }
            ?: root
                .listFiles { file -> file.isFile && file.extension == "html" }
                .orEmpty()
                .sortedBy { it.name }
                .firstOrNull()
}

public object DevContentType {
    public fun forFile(file: File): String =
        when (file.extension.lowercase()) {
            "html", "htm" -> "text/html; charset=utf-8"
            "css" -> "text/css; charset=utf-8"
            "js", "mjs" -> "application/javascript; charset=utf-8"
            "json" -> "application/json; charset=utf-8"
            "svg" -> "image/svg+xml"
            "png" -> "image/png"
            "jpg", "jpeg" -> "image/jpeg"
            "gif" -> "image/gif"
            "webp" -> "image/webp"
            "woff" -> "font/woff"
            "woff2" -> "font/woff2"
            "ttf" -> "font/ttf"
            "mp3" -> "audio/mpeg"
            "mp4" -> "video/mp4"
            "txt" -> "text/plain; charset=utf-8"
            else -> "application/octet-stream"
        }
}
