package slider.ai

import java.io.File

/**
 * Pure output path resolution for the RAG tasks (no Gradle, no I/O).
 */
object DeckOutputPaths {
    fun defaultContextPath(subject: String): String = "slides/misc/${DeckSlug.of(subject)}-deck-context.yml"

    fun deckFile(
        projectDir: File,
        outputFile: String,
    ): File = projectDir.resolve("slides/misc").resolve(outputFile)
}
