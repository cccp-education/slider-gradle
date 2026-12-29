package slider.ai

import dev.langchain4j.data.message.SystemMessage
import dev.langchain4j.data.message.UserMessage
import dev.langchain4j.model.chat.ChatModel
import slider.DeckContext
import slider.SliderConfig.yamlMapper
import slider.i18n.I18nConfigResolver
import java.io.File

public fun interface RagChat {
    public fun complete(
        systemPrompt: String,
        userPrompt: String,
    ): String
}

public class ChatModelRagChat(
    private val model: ChatModel,
) : RagChat {
    override fun complete(
        systemPrompt: String,
        userPrompt: String,
    ): String =
        model
            .chat(listOf(SystemMessage.from(systemPrompt), UserMessage.from(userPrompt)))
            .aiMessage()
            .text()
}

public data class ProposeDeckInputs(
    val subject: String,
    val language: String,
    val authorName: String,
    val authorEmail: String,
    val outputPath: String,
)

public object ProposeDeckInputsResolver {
    public fun resolve(
        subjectProperty: String?,
        languageProperty: String?,
        dslLanguage: String,
        authorNameProperty: String?,
        authorEmailProperty: String?,
        gitName: String?,
        gitEmail: String?,
        outputOverride: String?,
    ): ProposeDeckInputs {
        val subject =
            subjectProperty
                ?: error(
                    "Missing required property -Psubject.\n" +
                        "Usage: ./gradlew proposeDeckContext -Psubject=\"Introduction to Kotlin\"",
                )
        val languageValue = languageProperty ?: ""
        val props = mapOf("language" to languageValue).filterValues { it.isNotBlank() }
        val i18nConfig =
            I18nConfigResolver.resolve(
                cliProps = props,
                gradleProperties = props,
                dslLanguage = dslLanguage,
                dslSupportedLanguages = emptyList(),
                yamlLanguageCode = null,
                defaultLanguage = "fr",
            )
        val (authorName, authorEmail) =
            AuthorResolver.resolve(
                explicitName = authorNameProperty,
                explicitEmail = authorEmailProperty,
                gitName = gitName,
                gitEmail = gitEmail,
            )
        val outputPath = outputOverride ?: DeckOutputPaths.defaultContextPath(subject)
        return ProposeDeckInputs(
            subject = subject,
            language = i18nConfig.activeLanguage,
            authorName = authorName,
            authorEmail = authorEmail,
            outputPath = outputPath,
        )
    }
}

public data class ProposeDeckOutcome(
    val context: DeckContext,
    val outputFile: File,
)

public object ProposeDeckFlow {
    public fun run(
        projectDir: File,
        inputs: ProposeDeckInputs,
        provider: String,
        ragLookup: (String) -> String,
        chat: RagChat,
        log: (String) -> Unit = {},
    ): ProposeDeckOutcome {
        log("🔍 [1/2] proposeDeckContext — provider: $provider — subject: \"${inputs.subject}\" — lang: ${inputs.language}")
        log("📚 [RAG] Retrieving relevant context chunks…")
        val ragContext = ragLookup(inputs.subject)
        if (ragContext.isNotEmpty()) {
            log("📚 [RAG] ${ragContext.lines().size} lines of context retrieved.")
        } else {
            log("⚠️  [RAG] No relevant chunks found — proceeding without RAG context.")
        }
        val systemPrompt = AssistantManager.PromptManager.contextSystemPrompt
        val userPrompt =
            AssistantManager.PromptManager.contextUserMessage(
                inputs.subject,
                inputs.language,
                inputs.authorName,
                inputs.authorEmail,
                ragContext,
            )
        log("🤖 [LLM] Proposing DeckContext…")
        val rawJson = chat.complete(systemPrompt, userPrompt)
        val ctx = DeckContextParser.parseJson(rawJson)
        val outputFile = projectDir.resolve(inputs.outputPath)
        outputFile.parentFile.mkdirs()
        yamlMapper.writeValue(outputFile, ctx)
        log("✅ [1/2] DeckContext written → ${outputFile.absolutePath}")
        log("   Review and adjust the file, then run:")
        log("   ./gradlew generateDeck -Pdeck.context=${inputs.outputPath} -Pai.provider=$provider")
        return ProposeDeckOutcome(ctx, outputFile)
    }
}

public object GenerateDeckFlow {
    public fun run(
        projectDir: File,
        contextPath: String,
        provider: String,
        ragLookup: (String) -> String,
        chat: RagChat,
        log: (String) -> Unit = {},
    ): File {
        val ctx = DeckContextParser.parseYamlFile(File(contextPath))
        log("🎨 [2/2] generateDeck — provider: $provider — context: $contextPath")
        log("📚 [RAG] Retrieving AsciiDoc syntax examples…")
        val ragContext = ragLookup("AsciiDoc Reveal.js slide syntax ${ctx.subject}")
        if (ragContext.isNotEmpty()) {
            log("📚 [RAG] ${ragContext.lines().size} lines of AsciiDoc examples retrieved.")
        } else {
            log("⚠️  [RAG] No relevant chunks found — relying on system prompt only.")
        }
        log("🤖 [LLM] Generating deck…")
        val adoc =
            chat.complete(
                AssistantManager.PromptManager.deckSystemPrompt,
                AssistantManager.PromptManager.deckUserMessage(ctx, ragContext),
            )
        val outputFile = DeckOutputPaths.deckFile(projectDir, ctx.outputFile)
        outputFile.parentFile.mkdirs()
        outputFile.writeText(adoc)
        log("✅ [2/2] Deck generated → ${outputFile.absolutePath}")
        return outputFile
    }
}
