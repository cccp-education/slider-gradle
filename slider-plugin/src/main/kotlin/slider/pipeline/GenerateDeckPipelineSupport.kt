package slider.pipeline

import slider.ai.AuthorResolver
import slider.ai.DeckSlug
import java.io.File

data class PipelineDeckInputs(
    val subject: String,
    val language: String,
    val authorName: String,
    val authorEmail: String,
    val ragContext: String,
)

object PipelineDeckInputsResolver {
    fun resolve(
        subjectProperty: String?,
        languageProperty: String?,
        ragContext: String?,
        explicitName: String?,
        explicitEmail: String?,
        gitName: String?,
        gitEmail: String?,
    ): PipelineDeckInputs {
        val subject =
            subjectProperty
                ?: error(
                    "Missing required property -Psubject.\n" +
                        "Usage: ./gradlew generateDeckPipeline -Psubject=\"Introduction to Kotlin\"",
                )
        val language = languageProperty?.takeIf { it.isNotBlank() } ?: "fr"
        val (authorName, authorEmail) =
            AuthorResolver.resolve(
                explicitName = explicitName,
                explicitEmail = explicitEmail,
                gitName = gitName,
                gitEmail = gitEmail,
            )
        return PipelineDeckInputs(
            subject = subject,
            language = language,
            authorName = authorName,
            authorEmail = authorEmail,
            ragContext = ragContext ?: "",
        )
    }
}

object PipelineDeckPaths {
    fun outputFile(
        projectDir: File,
        overriddenPath: String?,
        subject: String,
        language: String,
    ): File =
        overriddenPath?.let { projectDir.resolve(it) }
            ?: projectDir
                .resolve("slides/misc")
                .resolve("${DeckSlug.of(subject)}-deck_$language.adoc")
}
