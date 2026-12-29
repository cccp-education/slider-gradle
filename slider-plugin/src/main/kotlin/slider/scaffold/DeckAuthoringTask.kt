package slider.scaffold

import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.Project
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.TaskAction
import org.gradle.kotlin.dsl.register
import org.gradle.work.DisableCachingByDefault
import slider.i18n.SliderMessages
import java.io.File

/**
 * `newDeck` / `initDeck` — creates a new `slides/misc/<slug>-deck.adoc` from a
 * starter kit of [DeckStarterKitCatalog]. Values come from Gradle properties
 * (`-PdeckName`, `-PdeckTitle`, `-PdeckTemplate`, `-PdeckAuthor`,
 * `-PdeckLanguage`, `-PdeckForce`); when a terminal console is available the
 * missing name/template/title are prompted interactively.
 */
@DisableCachingByDefault(because = "Authoring scaffold writing a new deck from a starter kit.")
public abstract class NewDeckTask : DefaultTask() {
    @get:Input
    @get:Optional
    public abstract val deckName: Property<String>

    @get:Input
    @get:Optional
    public abstract val deckTitle: Property<String>

    @get:Input
    @get:Optional
    public abstract val templateId: Property<String>

    @get:Input
    @get:Optional
    public abstract val author: Property<String>

    @get:Input
    @get:Optional
    public abstract val language: Property<String>

    @get:Input
    @get:Optional
    public abstract val force: Property<Boolean>

    @get:Internal
    public abstract val outputDir: org.gradle.api.file.DirectoryProperty

    @get:Internal
    public var prompt: (String) -> String? = { message -> System.console()?.readLine(message) }

    @TaskAction
    public fun createDeck() {
        val name =
            resolveValue("Deck name", deckName.orNull)
                ?: throw GradleException(
                    "newDeck: missing deck name — pass -PdeckName=<name> or run interactively.\n" +
                        "Templates:\n${DeckStarterKitCatalog.gallery()}",
                )
        val templateHint = DeckStarterKitCatalog.ids().joinToString(", ")
        val kitId = resolveValue("Template [$templateHint] (default basic)", templateId.orNull) ?: "basic"
        val kit =
            DeckStarterKitCatalog.find(kitId)
                ?: throw GradleException(
                    "newDeck: unknown template '$kitId'.\nTemplates:\n${DeckStarterKitCatalog.gallery()}",
                )
        val words =
            name
                .replace('-', ' ')
                .replace('_', ' ')
                .trim()
                .split(Regex("\\s+"))
        val defaultTitle =
            words.joinToString(" ") { part -> part.replaceFirstChar { char -> char.uppercase() } }
        val title = resolveValue("Deck title [$defaultTitle]", deckTitle.orNull) ?: defaultTitle
        val authorValue = resolveValue("Author (optional)", author.orNull)
        val lang = language.orNull?.takeIf { it.isNotBlank() } ?: "en"
        val slug = DeckSlug.slugify(name)
        if (slug.isBlank()) {
            throw GradleException("newDeck: deck name '$name' produces an empty slug — use letters or digits")
        }
        val target = File(outputDir.get().asFile, "$slug-deck.adoc")
        if (target.exists() && force.orNull != true) {
            throw GradleException("newDeck: ${target.absolutePath} already exists — pass -PdeckForce=true to overwrite")
        }
        target.parentFile.mkdirs()
        target.writeText(DeckStarterKitCatalog.render(kit, title, authorValue, lang))
        logger.lifecycle("newDeck: created ${target.absolutePath} from template '${kit.id}'")
    }

    private fun resolveValue(
        message: String,
        provided: String?,
    ): String? {
        if (!provided.isNullOrBlank()) return provided.trim()
        return prompt("$message: ")?.trim()?.takeIf { it.isNotEmpty() }
    }
}

/**
 * `listDeckTemplates` — writes the starter-kit gallery to
 * `build/slider/deck-templates.txt` and logs it.
 */
@DisableCachingByDefault(because = "Prints the starter kit gallery.")
public abstract class ListDeckTemplatesTask : DefaultTask() {
    @get:OutputFile
    public abstract val reportFile: RegularFileProperty

    @TaskAction
    public fun list() {
        val gallery = DeckStarterKitCatalog.gallery()
        val file = reportFile.get().asFile
        file.parentFile.mkdirs()
        file.writeText(gallery + "\n")
        logger.lifecycle("Deck templates:\n$gallery")
    }
}

public object DeckAuthoringTaskRegistrar {
    public const val TASK_NEW_DECK: String = "newDeck"
    public const val TASK_INIT_DECK: String = "initDeck"
    public const val TASK_LIST_DECK_TEMPLATES: String = "listDeckTemplates"

    public fun register(project: Project) {
        registerNewDeckTask(project, TASK_NEW_DECK, "task.newDeck.description")
        registerNewDeckTask(project, TASK_INIT_DECK, "task.initDeck.description")
        project.tasks.register<ListDeckTemplatesTask>(TASK_LIST_DECK_TEMPLATES) {
            val lang = SliderMessages.resolveLanguage(project)
            group = SliderMessages.get("task.group.setup", lang)
            description = SliderMessages.get("task.listDeckTemplates.description", lang)
            reportFile.set(project.layout.buildDirectory.file("slider/deck-templates.txt"))
        }
    }

    private fun registerNewDeckTask(
        project: Project,
        name: String,
        descriptionKey: String,
    ) {
        project.tasks.register<NewDeckTask>(name) {
            val lang = SliderMessages.resolveLanguage(project)
            group = SliderMessages.get("task.group.setup", lang)
            description = SliderMessages.get(descriptionKey, lang)
            outputDir.set(project.layout.projectDirectory.dir("slides/misc"))
            property(project, "deckName")?.let { deckName.set(it) }
            property(project, "deckTitle")?.let { deckTitle.set(it) }
            property(project, "deckTemplate")?.let { templateId.set(it) }
            property(project, "deckAuthor")?.let { author.set(it) }
            property(project, "deckLanguage")?.let { language.set(it) }
            property(project, "deckForce")?.let { force.set(it.toBooleanStrictOrNull() ?: false) }
        }
    }

    private fun property(
        project: Project,
        name: String,
    ): String? = project.findProperty(name)?.toString()?.takeIf { it.isNotBlank() }
}
