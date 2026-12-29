package slider.ai

import org.gradle.api.Project
import org.gradle.api.tasks.TaskAction
import org.gradle.work.DisableCachingByDefault
import slider.DeckContext
import slider.SliderPlugin.SliderExtension
import slider.ai.AssistantManager.aiProvider
import slider.ai.AssistantManager.resolveModel

// =============================================================================
// ReindexRagTask
// =============================================================================

/**
 * Gradle task: `reindexRag`
 *
 * Drops the entire pgvector embeddings table and re-indexes all source files
 * from scratch. Use after deleting or renaming source files.
 *
 * Usage:
 *   ./gradlew reindexRag
 */
@DisableCachingByDefault(because = "calls external LLM and vector store services")
public abstract class ReindexRagTask : RagTask() {
    @TaskAction
    public fun run() {
        val pgService = service()
        RagManager.run { project.reindex(pgService) }
    }
}

// =============================================================================
// ProposeDeckContextTask
// =============================================================================

/**
 * Gradle task: `proposeDeckContext`  (step 1/2)
 *
 * Uses RAG + the selected LLM to propose a [DeckContext] for a given subject.
 * Writes a `*-deck-context.yml` file for human review before generation.
 *
 * Required properties:
 *   `-Psubject=<text>`
 *
 * Optional properties:
 *   `-Planguage=<lang>`            ISO 639-1 code, default: fr — used in filename: <slug>_<lang>-deck-context.yml
 *   `-Poutput=<path>`              overrides the auto-generated path
 *   `-Pai.provider=<provider>`     ollama (default) | gemini | mistral | huggingface
 *
 * Usage:
 *   ./gradlew proposeDeckContext -Psubject="Kotlin coroutines" -Pai.provider=gemini
 */
@DisableCachingByDefault(because = "calls external LLM and vector store services")
public abstract class ProposeDeckContextTask : RagTask() {
    @TaskAction
    public fun run() {
        if (project.findProperty("subject") == null) {
            error(
                "Missing required property -Psubject.\n" +
                    "Usage: ./gradlew proposeDeckContext -Psubject=\"Introduction to Kotlin\"",
            )
        }
        val pgService = service()
        val provider = project.aiProvider
        val model = project.resolveModel(provider, llmService)
        runWith(
            ragLookup = { subject -> RagManager.run { project.retrieve(subject, pgService) } },
            chat = ChatModelRagChat(model),
            projectDir = project.layout.projectDirectory.asFile,
        )
    }

    internal fun runWith(
        ragLookup: (String) -> String,
        chat: RagChat,
        projectDir: java.io.File,
    ) {
        val ext = project.extensions.findByType(SliderExtension::class.java)
        val inputs =
            ProposeDeckInputsResolver.resolve(
                subjectProperty = project.findProperty("subject") as? String,
                languageProperty = project.findProperty("language") as? String,
                dslLanguage = ext?.language?.orNull ?: "",
                authorNameProperty = project.findProperty("author.name") as? String,
                authorEmailProperty = project.findProperty("author.email") as? String,
                gitName = project.gitConfig("user.name"),
                gitEmail = project.gitConfig("user.email"),
                outputOverride = project.findProperty("output") as? String,
            )
        ProposeDeckFlow.run(
            projectDir = projectDir,
            inputs = inputs,
            provider = project.aiProvider,
            ragLookup = ragLookup,
            chat = chat,
            log = ::println,
        )
    }
}

// =============================================================================
// GenerateDeckTask
// =============================================================================

/**
 * Gradle task: `generateDeck`  (step 2/2)
 *
 * Reads a validated `*-deck-context.yml` and generates a complete AsciiDoc
 * Reveal.js deck, RAG-augmented with AsciiDoc syntax examples from the project.
 *
 * Required properties:
 *   `-Pdeck.context=<path>`
 *
 * Optional properties:
 *   `-Pai.provider=<provider>`     ollama (default) | gemini | mistral | huggingface
 *
 * Usage:
 *   ./gradlew generateDeck -Pdeck.context=slides/misc/kotlin-coroutines-deck-context.yml
 *   ./gradlew generateDeck -Pdeck.context=slides/misc/kotlin-coroutines-deck-context.yml -Pai.provider=gemini
 */
@DisableCachingByDefault(because = "calls external LLM and vector store services")
public abstract class GenerateDeckTask : RagTask() {
    @TaskAction
    public fun run() {
        val pgService = service()
        val provider = project.aiProvider
        val model = project.resolveModel(provider, llmService)
        runWith(
            ragLookup = { query -> RagManager.run { project.retrieve(query, pgService) } },
            chat = ChatModelRagChat(model),
            projectDir = project.layout.projectDirectory.asFile,
        )
    }

    internal fun runWith(
        ragLookup: (String) -> String,
        chat: RagChat,
        projectDir: java.io.File,
    ) {
        val contextPath =
            project.findProperty("deck.context") as? String
                ?: error(
                    "Missing required property -Pdeck.context.\n" +
                        "Usage: ./gradlew generateDeck -Pdeck.context=slides/misc/my-deck-context.yml",
                )
        GenerateDeckFlow.run(
            projectDir = projectDir,
            contextPath = contextPath,
            provider = project.aiProvider,
            ragLookup = ragLookup,
            chat = chat,
            log = ::println,
        )
    }
}

private fun Project.gitConfig(key: String): String? =
    runCatching {
        ProcessBuilder("git", "config", key)
            .directory(projectDir)
            .start()
            .inputStream
            .bufferedReader()
            .readLine()
    }.getOrNull()
