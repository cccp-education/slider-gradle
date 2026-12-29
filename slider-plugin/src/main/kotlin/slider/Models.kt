package slider

import contracts.i18n.LanguageCatalog

public data class SlidesConfiguration(
    val srcPath: String? = null,
    val pushSlides: GitPushConfiguration? = null,
    val ai: AiConfiguration? = null,
    val dashboard: Boolean? = null,
)

@JvmRecord
public data class RepositoryConfiguration(
    val name: String,
    val repository: String,
    val credentials: RepositoryCredentials,
)

@JvmRecord
public data class RepositoryCredentials(
    val username: String,
)

@JvmRecord
public data class GitPushConfiguration(
    val from: String,
    val to: String,
    val repo: RepositoryConfiguration,
    val branch: String,
    val message: String,
)

public sealed class WorkspaceError {
    public object FileNotFound : WorkspaceError()

    public data class ParsingError(
        val message: String,
    ) : WorkspaceError()
}

public data class AiConfiguration(
    val gemini: List<String> = emptyList(),
    val huggingface: List<String> = emptyList(),
    val mistral: List<String> = emptyList(),
)

public enum class PageNotesStyle {
    MINIMAL, // just a reference
    DETAILED, // deep content + references
    EXERCISES_ONLY, // practical exercises only
}

public data class NotesConfiguration(
    val speakerNotes: Boolean = true,
    val pageNotes: Boolean = true,
    val pageNotesStyle: PageNotesStyle = PageNotesStyle.DETAILED,
)

public data class SlideHint(
    val title: String,
    val speakerHint: String? = null,
    val pageNotesHint: String? = null,
    val transition: String? = null,
    val autoAnimate: Boolean = false,
    val autoAnimateEasing: String? = null,
    val autoAnimateDuration: Double? = null,
)

public data class AuthorContext(
    val name: String,
    val email: String,
)

public data class RevealJsContext(
    val theme: String = "sky",
    val transition: String = "slide",
    val slideNumber: String = "c/t",
    val width: Int = 1408,
    val height: Int = 792,
    val controls: Boolean = true,
    val controlsLayout: String = "edges",
    val history: Boolean = true,
    val fragmentInURL: Boolean = true,
)

public data class DeckContext(
    val subject: String,
    val audience: String,
    val duration: Int,
    val languageCode: String = "fr",
    val outputFile: String,
    val author: AuthorContext,
    val revealjs: RevealJsContext = RevealJsContext(),
    val notes: NotesConfiguration = NotesConfiguration(),
    // optional — LLM is free to decide slide structure if empty
    val slides: List<SlideHint> = emptyList(),
) {
    public fun requireValidLanguage() {
        require(languageCode in LanguageCatalog.supportedCodes()) {
            "Invalid languageCode '$languageCode' — must be one of ${LanguageCatalog.supportedCodes()}"
        }
    }
}
