package slider.pipeline

import codebase.koog.llm.service.LlmBuildService
import org.gradle.api.DefaultTask
import org.gradle.api.provider.Property
import org.gradle.api.services.ServiceReference
import org.gradle.api.tasks.TaskAction
import org.gradle.work.DisableCachingByDefault
import slider.ai.AssistantManager.aiProvider
import slider.ai.AssistantManager.resolveModel

/**
 * Gradle task: `generateDeckPipeline`
 *
 * Thin adapter that orchestrates the koog [DeckPipelineGraph]
 * (propose-context → validate-context → generate-deck) in a single
 * invocation — the SLD-8 US-8.3 pipeline entry point.
 *
 * Unlike [slider.ai.ProposeDeckContextTask] + [slider.ai.GenerateDeckTask]
 * (the two-step RAG pipeline), this task runs the whole graph in one shot
 * and does not touch pgvector — RAG context can be supplied via
 * `-Pdeck.ragContext` for tests but the pipeline itself stays RAG-free
 * (the graph is pure LLM orchestration).
 *
 * Required properties:
 *   `-Psubject=<text>`
 *
 * Optional properties:
 *   `-Planguage=<lang>`           ISO 639-1 code, default: fr
 *   `-Pauthor.name=<text>`        default: git config user.name
 *   `-Pauthor.email=<text>`       default: git config user.email
 *   `-Pdeck.output=<path>`        overrides the auto-generated path
 *   `-Pdeck.ragContext=<text>`    RAG context to feed the LLM prompts
 *   `-Pai.provider=<provider>`   ollama (default) | gemini | mistral | huggingface
 *
 * Usage:
 *   ./gradlew generateDeckPipeline -Psubject="Kotlin coroutines"
 */
@DisableCachingByDefault(because = "LLM orchestration")
public abstract class GenerateDeckPipelineTask : DefaultTask() {
    @get:ServiceReference
    public abstract val llmService: Property<LlmBuildService>

    @TaskAction
    public fun run() {
        val gitName =
            runCatching {
                ProcessBuilder("git", "config", "user.name")
                    .directory(project.projectDir)
                    .start()
                    .inputStream
                    .bufferedReader()
                    .readLine()
            }.getOrNull()
        val gitEmail =
            runCatching {
                ProcessBuilder("git", "config", "user.email")
                    .directory(project.projectDir)
                    .start()
                    .inputStream
                    .bufferedReader()
                    .readLine()
            }.getOrNull()
        val inputs =
            PipelineDeckInputsResolver.resolve(
                subjectProperty = project.findProperty("subject") as? String,
                languageProperty = project.findProperty("language") as? String,
                ragContext = project.findProperty("deck.ragContext") as? String,
                explicitName = project.findProperty("author.name") as? String,
                explicitEmail = project.findProperty("author.email") as? String,
                gitName = gitName,
                gitEmail = gitEmail,
            )
        slider.ai.AiOptIn.requireEnabled(project, "generateDeckPipeline")
        val provider = project.aiProvider

        println("🎨 [pipeline] generateDeckPipeline — provider: $provider — subject: \"${inputs.subject}\" — lang: ${inputs.language}")

        val model = project.resolveModel(provider, llmService)
        val outputFile =
            execute(
                inputs = inputs,
                llm = ChatModelDeckLlm(model),
                projectDir = project.layout.projectDirectory.asFile,
                outputOverride = project.findProperty("deck.output") as? String,
            )
        println("✅ [pipeline] Deck generated → ${outputFile.absolutePath}")
    }

    internal fun execute(
        inputs: PipelineDeckInputs,
        llm: DeckLlm,
        projectDir: java.io.File,
        outputOverride: String?,
    ): java.io.File {
        val graph =
            DeckPipelineGraph(
                promptBuilder = PromptManagerDeckPromptBuilder(),
                llm = llm,
            )
        val initial =
            DeckState(
                subject = inputs.subject,
                language = inputs.language,
                authorName = inputs.authorName,
                authorEmail = inputs.authorEmail,
                ragContext = inputs.ragContext,
                deckContextJson = "",
            )
        val result = graph.execute(initial)
        if (result.stage == DeckStage.FAILED) {
            error("generateDeckPipeline failed at stage ${result.stage}: ${result.error}")
        }
        val outputFile =
            PipelineDeckPaths.outputFile(
                projectDir = projectDir,
                overriddenPath = outputOverride,
                subject = inputs.subject,
                language = inputs.language,
            )
        outputFile.parentFile.mkdirs()
        outputFile.writeText(result.deckAdoc)
        return outputFile
    }
}
