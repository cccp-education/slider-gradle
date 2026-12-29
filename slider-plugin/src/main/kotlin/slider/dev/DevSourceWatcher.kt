package slider.dev

import java.io.File
import java.security.MessageDigest

/**
 * Content-based snapshot of the decks under a source root and pure change
 * detection used by the dev server to trigger a targeted re-render only when
 * at least one deck changed (edited, added or removed).
 */
public object DevSourceWatcher {
    public fun snapshot(sourceRoot: File): Map<String, String> {
        if (!sourceRoot.isDirectory) return emptyMap()
        return sourceRoot
            .listFiles { file -> file.isFile && file.extension == "adoc" }
            .orEmpty()
            .sortedBy { it.name }
            .associate { file -> file.name to sha256(file.readBytes()) }
    }

    public fun changedDecks(
        previous: Map<String, String>,
        current: Map<String, String>,
    ): List<String> = (previous.keys + current.keys).filter { previous[it] != current[it] }.sorted()

    private fun sha256(bytes: ByteArray): String =
        MessageDigest
            .getInstance("SHA-256")
            .digest(bytes)
            .joinToString("") { "%02x".format(it) }
}
