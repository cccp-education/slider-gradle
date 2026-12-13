package slider.ai

import com.fasterxml.jackson.module.kotlin.readValue
import dev.langchain4j.data.message.SystemMessage
import dev.langchain4j.data.message.UserMessage
import org.gradle.api.tasks.TaskAction
import org.gradle.work.DisableCachingByDefault
import slider.DeckContext
import slider.SliderConfig.yamlMapper
import slider.SliderPlugin.SliderExtension
import slider.ai.AssistantManager.aiProvider
import slider.ai.AssistantManager.resolveModel
import slider.i18n.I18nConfigResolver
import java.io.File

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
abstract class ReindexRagTask : RagTask() {
    @TaskAction
    fun run() {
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
abstract class ProposeDeckContextTask : RagTask() {
    @TaskAction
    fun run() {
        val pgService = service()

        val subject =
            project.findProperty("subject") as? String
                ?: error(
                    "Missing required property -Psubject.\n" +
                        "Usage: ./gradlew proposeDeckContext -Psubject=\"Introduction to Kotlin\"",
                )

        // Language: cascade 5 couches — CLI -Planguage > gradle.properties > DSL > deck-context.yml > default "fr"
        val ext = project.extensions.findByType(SliderExtension::class.java)
        val cliProps =
            mapOf<String, String>(
                "language" to ((project.findProperty("language") as? String) ?: ""),
            ).filterValues { it.isNotBlank() }
        val gradleProps =
            mapOf<String, String>(
                "language" to ((project.findProperty("language") as? String) ?: ""),
            ).filterValues { it.isNotBlank() }
        val i18nConfig =
            I18nConfigResolver.resolve(
                cliProps = cliProps,
                gradleProperties = gradleProps,
                dslLanguage = ext?.language?.orNull ?: "",
                dslSupportedLanguages = emptyList(),
                yamlLanguageCode = null,
                defaultLanguage = "fr",
            )
        val language = i18nConfig.activeLanguage

        // Author: -Pauthor.name / -Pauthor.email
        // Falls back to git config user.name / user.email if not provided
        val authorName =
            project.findProperty("author.name") as? String
                ?: runCatching {
                    ProcessBuilder("git", "config", "user.name")
                        .directory(project.projectDir)
                        .start()
                        .inputStream
                        .bufferedReader()
                        .readLine()
                }.getOrNull() ?: "Unknown"
        val authorEmail =
            project.findProperty("author.email") as? String
                ?: runCatching {
                    ProcessBuilder("git", "config", "user.email")
                        .directory(project.projectDir)
                        .start()
                        .inputStream
                        .bufferedReader()
                        .readLine()
                }.getOrNull() ?: "unknown@example.com"

        val outputPath =
            project.findProperty("output") as? String
                ?: "slides/misc/${subject.toSlug()}-deck-context.yml"

        val provider = project.aiProvider
        println("🔍 [1/2] proposeDeckContext — provider: $provider — subject: \"$subject\" — lang: $language")

        println("📚 [RAG] Retrieving relevant context chunks…")
        val ragContext = RagManager.run { project.retrieve(subject, pgService) }
        if (ragContext.isNotEmpty()) {
            println("📚 [RAG] ${ragContext.lines().size} lines of context retrieved.")
        } else {
            println("⚠️  [RAG] No relevant chunks found — proceeding without RAG context.")
        }

        val model = project.resolveModel(provider, llmService)
        val systemMsg = SystemMessage.from(AssistantManager.PromptManager.contextSystemPrompt)
        val userMsg = UserMessage.from(AssistantManager.PromptManager.contextUserMessage(subject, language, authorName, authorEmail, ragContext))

        println("🤖 [LLM] Proposing DeckContext…")
        val rawJson = model.chat(listOf(systemMsg, userMsg)).aiMessage().text()

        val ctx: DeckContext =
            runCatching {
                val clean =
                    rawJson
                        .removePrefix("```json")
                        .removePrefix("```")
                        .removeSuffix("```")
                        .trim()
                yamlMapper.readValue<DeckContext>(clean)
            }.getOrElse { e ->
                error("LLM returned invalid JSON for DeckContext: ${e.message}\nRaw response:\n$rawJson")
            }

        val outputFile =
            project.layout.projectDirectory.asFile
                .resolve(outputPath)
        outputFile.parentFile.mkdirs()
        outputFile.writeText(yamlMapper.writeValueAsString(ctx))

        println("✅ [1/2] DeckContext written → ${outputFile.absolutePath}")
        println("   Review and adjust the file, then run:")
        println("   ./gradlew generateDeck -Pdeck.context=$outputPath -Pai.provider=$provider")
    }

    private fun String.toSlug(): String =
        lowercase()
            .replace(Regex("[àáâãäå]"), "a")
            .replace(Regex("[èéêë]"), "e")
            .replace(Regex("[ìíîï]"), "i")
            .replace(Regex("[òóôõö]"), "o")
            .replace(Regex("[ùúûü]"), "u")
            .replace(Regex("ç"), "c")
            .replace(Regex("[^a-z0-9]+"), "-")
            .trim('-')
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
abstract class GenerateDeckTask : RagTask() {
    @TaskAction
    fun run() {
        val pgService = service()

        val contextPath =
            project.findProperty("deck.context") as? String
                ?: error(
                    "Missing required property -Pdeck.context.\n" +
                        "Usage: ./gradlew generateDeck -Pdeck.context=slides/misc/my-deck-context.yml",
                )

        val ctx: DeckContext =
            File(contextPath)
                .also { require(it.exists()) { "Deck context file not found: $contextPath" } }
                .let { yamlMapper.readValue(it, DeckContext::class.java) }

        val provider = project.aiProvider
        println("🎨 [2/2] generateDeck — provider: $provider — context: $contextPath")

        println("📚 [RAG] Retrieving AsciiDoc syntax examples…")
        val ragContext =
            RagManager.run {
                project.retrieve("AsciiDoc Reveal.js slide syntax ${ctx.subject}", pgService)
            }
        if (ragContext.isNotEmpty()) {
            println("📚 [RAG] ${ragContext.lines().size} lines of AsciiDoc examples retrieved.")
        } else {
            println("⚠️  [RAG] No relevant chunks found — relying on system prompt only.")
        }

        val model = project.resolveModel(provider, llmService)
        val systemMsg = SystemMessage.from(AssistantManager.PromptManager.deckSystemPrompt)
        val userMsg = UserMessage.from(AssistantManager.PromptManager.deckUserMessage(ctx, ragContext))

        println("🤖 [LLM] Generating deck…")
        val adocContent = model.chat(listOf(systemMsg, userMsg)).aiMessage().text()

        val outputFile =
            project.layout.projectDirectory.asFile
                .resolve("slides/misc")
                .resolve(ctx.outputFile)
        outputFile.parentFile.mkdirs()
        outputFile.writeText(adocContent)

        println("✅ [2/2] Deck generated → ${outputFile.absolutePath}")
    }
}
