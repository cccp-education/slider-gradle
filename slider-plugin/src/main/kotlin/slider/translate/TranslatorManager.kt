@file:Suppress("MemberVisibilityCanBePrivate")

package slider.translate

import arrow.core.Either.Left
import arrow.core.Either.Right
import contracts.i18n.LanguageCatalog
import kotlinx.coroutines.runBlocking
import org.gradle.api.DefaultTask
import org.gradle.api.Project
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.TaskProvider
import org.gradle.api.tasks.options.Option
import org.gradle.kotlin.dsl.register
import org.gradle.work.DisableCachingByDefault
import slider.ai.AssistantManager.createOllamaChatModel
import slider.ai.AssistantManager.createOllamaStreamingChatModel
import slider.ai.AssistantManager.generateStreamingResponse
import slider.ai.AssistantManager.localModels
import slider.translate.TranslatorManager.PromptManager.getTranslatePromptMessage
import java.lang.System.getProperty

public object TranslatorManager {
    @JvmStatic
    public val String.uppercaseFirstChar: String
        get() = replaceFirst(first(), first().uppercaseChar())

    public val MODEL: String =
        localModels
            .find { it.second == "Gemma3Instruct" }
            ?.first ?: ""

    @JvmStatic
    public fun main(args: Array<String>) {
        @Suppress("SimplifyNestedEachInScopeFunction")
        supportedLanguages
            .translationTasks()
            .apply { forEach(::println) }
            .let {
                PromptManager.userLanguage.run { "userLanguage : $this" }.run(::println)
                "Gradle task name : ${it.first().first}".run(::println)
                it
                    .first()
                    .second
                    .getTranslatePromptMessage("SALUT LES AMIS COMMENT CA VA ?")
                    .run { "translateMessage : $this" }
                    .run(::println)
            }
    }

    @JvmStatic
    public val supportedLanguages: Set<String> = LanguageCatalog.supportedCodes()

    // Pair shape: taskName to (from to to), one entry per supported language.
    @JvmStatic
    public fun Set<String>.translationTasks(): Set<Pair<String, Pair<String, String>>> =
        mutableSetOf<Pair<String, Pair<String, String>>>().apply {
            this@translationTasks
                .map { it.uppercaseFirstChar }
                .run langNames@{
                    forEach { from: String ->
                        "${from}To".run task@{
                            this@langNames
                                .filter { it != from }
                                .forEach { add("${this@task}$it" to (from to it)) }
                        }
                    }
                }
        }

    public object PromptManager {
        @JvmStatic
        public val userLanguage: String = getProperty("user.language")!!

        @JvmStatic
        public val fromLanguage: String = getProperty("user.language")!!

        @JvmStatic
        public fun Pair<String, String>.getTranslatePromptMessage(text: String): String {
            val source = LanguageCatalog.findByCode(first)
            val target = LanguageCatalog.findByCode(second)
            val sourceName = source?.nativeName ?: first
            val targetName = target?.nativeName ?: second
            val targetEnglish = target?.name ?: second
            return """Translate this sentence from $sourceName ($first) to $targetName / $targetEnglish ($second) :
$text
                """.trimMargin()
        }
    }

    internal fun Project.registerDisplaySupportedLanguagesTask() =
        tasks.register<DefaultTask>("displaySupportedLanguages") {
            group = "translator"
            description = "Dislpay supported languages"
            doFirst {
                supportedLanguages
                    .mapNotNull { code ->
                        LanguageCatalog.findByCode(code)?.let { "${it.nativeName}(${it.code})" }
                    }.run { "supportedLanguages : $this" }
                    .run(::println)
            }
        }

    @Deprecated(
        message = "Replaced by slider.translation domain (EPIC SLD-5). Use translateDeck task instead.",
        replaceWith = ReplaceWith("slider.translation.DeckTranslator"),
        level = DeprecationLevel.WARNING,
    )
    public fun Project.createDisplaySupportedLanguagesTask(): TaskProvider<DefaultTask> = registerDisplaySupportedLanguagesTask()

    // Creating tasks for each model
    internal fun Project.registerTranslationTasks(): Unit =
        run {
            supportedLanguages
                .translationTasks()
                .forEach {
                    createTranslationChatTask(MODEL, it)
                    createStreamingTranslationChatTask(MODEL, it)
                }
        }

    @Deprecated(
        message = "Replaced by slider.translation domain (EPIC SLD-5). Use translateDeck task instead.",
        replaceWith = ReplaceWith("slider.translation.DeckTranslator"),
        level = DeprecationLevel.WARNING,
    )
    public fun Project.createTranslationTasks(): Unit = registerTranslationTasks()

    @DisableCachingByDefault(because = "jruby")
    public open class InputTranslationTextTask : DefaultTask() {
        @set:Option(option = "text", description = "The text to translate")
        @get:Input
        public lateinit var text: String
    }

    // Generic function for chat model tasks
    public fun Project.createTranslationChatTask(
        model: String,
        taskComponent: Pair<String, Pair<String, String>>,
    ) {
        tasks.register<InputTranslationTextTask>("translate${taskComponent.first}") {
            group = "translator"
            description =
                "Translate using the Ollama $model chatgpt prompt request. gradle translate${taskComponent.first} --text=\"Hello world\""
            doLast {
                project.runTranslationChat(
                    model,
                    taskComponent.second.getTranslatePromptMessage(text),
                )
            }
        }
    }

    // Generic function for streaming chat model tasks
    public fun Project.createStreamingTranslationChatTask(
        model: String,
        taskComponent: Pair<String, Pair<String, String>>,
    ) {
        tasks.register<InputTranslationTextTask>("translateStream${taskComponent.first}") {
            group = "translator"
            description =
                "Translate the Ollama $model chatgpt stream prompt request. gradle translateStream${taskComponent.first} --text=\"Hello world\""
            doLast {
                project.runStreamTranslationChat(
                    model,
                    taskComponent.second.getTranslatePromptMessage(text),
                )
            }
        }
    }

    public fun Project.runTranslationChat(
        model: String,
        text: String,
    ): Unit = createOllamaChatModel(model = model).run { chat(text).let(::println) }

    public fun Project.runStreamTranslationChat(
        model: String,
        text: String,
    ): Unit =
        runBlocking {
            createOllamaStreamingChatModel(model).run {
                when (val answer = generateStreamingResponse(this, text)) {
                    is Right ->
                        "Complete response received:\n${
                            answer.value.aiMessage().text()
                        }".run(::println)

                    is Left -> "Error during response generation:\n${answer.value}".run(::println)
                }
            }
        }
}
