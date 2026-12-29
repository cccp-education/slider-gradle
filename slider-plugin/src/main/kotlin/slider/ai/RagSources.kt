package slider.ai

import java.io.File
import java.security.MessageDigest

/**
 * Pure source collection and hashing helpers for the RAG index (no Gradle, no
 * store, no embedding model).
 *
 * Indexed sources (relative to the project root): every `adoc` file and every
 * `-deck-context.yml` file found under the project directory.
 */
public object RagSources {
    public fun collect(root: File): List<File> =
        buildList {
            root
                .walkTopDown()
                .filter { it.isFile && it.extension == "adoc" }
                .forEach { add(it) }
            root
                .walkTopDown()
                .filter { it.isFile && it.name.endsWith("-deck-context.yml") }
                .forEach { add(it) }
        }

    public fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(file.readBytes())
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}
