package slider.translation.variant

import org.gradle.api.DefaultTask
import org.gradle.api.Project
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.TaskAction
import org.gradle.kotlin.dsl.register
import org.gradle.work.DisableCachingByDefault
import slider.i18n.SliderMessages
import java.io.File

internal data class DeckVariantScope(
    val source: File,
    val sourceLanguage: String,
    val variants: List<Pair<String, File>>,
)

@DisableCachingByDefault(because = "Deck maintenance reads and mutates variant sources")
public abstract class AbstractDeckMaintenanceTask : DefaultTask() {
    @get:Internal
    public abstract val projectDirectory: DirectoryProperty

    @get:Input
    public abstract val deckContextPath: Property<String>

    @get:Input
    public abstract val deckSourcePath: Property<String>

    @get:Input
    public abstract val sourceLanguageOverride: Property<String>

    @get:Input
    public abstract val languages: ListProperty<String>

    @get:OutputFile
    public abstract val reportFile: RegularFileProperty

    internal fun resolveScope(): DeckVariantScope =
        DeckVariantScopeResolver.resolve(
            projectDir = projectDirectory.get().asFile,
            contextPath = deckContextPath.orNull,
            sourcePath = deckSourcePath.orNull,
            sourceLanguageOverride = sourceLanguageOverride.orNull,
            languages = languages.get(),
        )

    protected fun writeReport(lines: List<String>) {
        DeckMaintenanceReportWriter.write(reportFile.get().asFile, lines)
    }
}

@DisableCachingByDefault(because = "Deck maintenance reads variant sources")
public abstract class ScanDeckDefectsTask : AbstractDeckMaintenanceTask() {
    @TaskAction
    public fun run() {
        val lines = DeckMaintenanceOperations.scanDefects(resolveScope())
        writeReport(lines)
        logger.lifecycle("scanDeckDefects: ${lines.size} line(s) -> ${reportFile.get().asFile.absolutePath}")
    }
}

@DisableCachingByDefault(because = "Deck maintenance mutates variant sources")
public abstract class RepairDeckDefectsTask : AbstractDeckMaintenanceTask() {
    @TaskAction
    public fun run() {
        val lines = DeckMaintenanceOperations.repairDefects(resolveScope())
        writeReport(lines)
        logger.lifecycle("repairDeckDefects: ${lines.size} line(s) -> ${reportFile.get().asFile.absolutePath}")
    }
}

@DisableCachingByDefault(because = "Deck maintenance reads variant sources")
public abstract class ScanDeckRefusalsTask : AbstractDeckMaintenanceTask() {
    @TaskAction
    public fun run() {
        val lines = DeckMaintenanceOperations.scanRefusals(resolveScope())
        writeReport(lines)
        logger.lifecycle("scanDeckRefusals: ${lines.size} line(s) -> ${reportFile.get().asFile.absolutePath}")
    }
}

@DisableCachingByDefault(because = "Deck maintenance mutates variant sources")
public abstract class ReopenDeckRefusalsTask : AbstractDeckMaintenanceTask() {
    @TaskAction
    public fun run() {
        val lines = DeckMaintenanceOperations.reopenRefusals(resolveScope())
        writeReport(lines)
        logger.lifecycle("reopenDeckRefusals: ${lines.size} line(s) -> ${reportFile.get().asFile.absolutePath}")
    }
}

@DisableCachingByDefault(because = "Deck maintenance reads variant sources")
public abstract class ScanIncompleteDecksTask : AbstractDeckMaintenanceTask() {
    @TaskAction
    public fun run() {
        val lines = DeckMaintenanceOperations.scanIncomplete(resolveScope())
        writeReport(lines)
        logger.lifecycle("scanIncompleteDecks: ${lines.size} line(s) -> ${reportFile.get().asFile.absolutePath}")
    }
}

@DisableCachingByDefault(because = "Deck maintenance mutates variant sources")
public abstract class ReopenIncompleteDecksTask : AbstractDeckMaintenanceTask() {
    @TaskAction
    public fun run() {
        val lines = DeckMaintenanceOperations.reopenIncomplete(resolveScope())
        writeReport(lines)
        logger.lifecycle("reopenIncompleteDecks: ${lines.size} line(s) -> ${reportFile.get().asFile.absolutePath}")
    }
}

public object DeckMaintenanceTaskRegistrar {
    public fun register(project: Project) {
        val context =
            project.providers
                .gradleProperty("deck.context")
                .orNull
                .orEmpty()
        val source =
            project.providers
                .gradleProperty("deck.source")
                .orNull
                .orEmpty()
        val sourceLanguage =
            project.providers
                .gradleProperty("deck.sourceLanguage")
                .orNull
                .orEmpty()
        val targetLanguages =
            project.providers
                .gradleProperty("deck.languages")
                .orNull
                .orEmpty()
                .split(",")
                .map { it.trim().lowercase() }
                .filter { it.isNotEmpty() }

        fun <T : AbstractDeckMaintenanceTask> registerTask(
            name: String,
            type: Class<T>,
            descriptionKey: String,
            reportName: String,
        ) {
            project.tasks.register(name, type) { task ->
                val lang = SliderMessages.resolveLanguage(project)
                task.group = SliderMessages.get("task.group.verify", lang)
                task.description = SliderMessages.get(descriptionKey, lang)
                task.projectDirectory.set(project.layout.projectDirectory)
                task.deckContextPath.set(context)
                task.deckSourcePath.set(source)
                task.sourceLanguageOverride.set(sourceLanguage)
                task.languages.set(targetLanguages)
                task.reportFile.set(project.layout.buildDirectory.file("slider/deck-maintenance/$reportName"))
            }
        }

        registerTask(
            "scanDeckDefects",
            ScanDeckDefectsTask::class.java,
            "task.scanDeckDefects.description",
            "scan-deck-defects.txt",
        )
        registerTask(
            "repairDeckDefects",
            RepairDeckDefectsTask::class.java,
            "task.repairDeckDefects.description",
            "repair-deck-defects.txt",
        )
        registerTask(
            "scanDeckRefusals",
            ScanDeckRefusalsTask::class.java,
            "task.scanDeckRefusals.description",
            "scan-deck-refusals.txt",
        )
        registerTask(
            "reopenDeckRefusals",
            ReopenDeckRefusalsTask::class.java,
            "task.reopenDeckRefusals.description",
            "reopen-deck-refusals.txt",
        )
        registerTask(
            "scanIncompleteDecks",
            ScanIncompleteDecksTask::class.java,
            "task.scanIncompleteDecks.description",
            "scan-incomplete-decks.txt",
        )
        registerTask(
            "reopenIncompleteDecks",
            ReopenIncompleteDecksTask::class.java,
            "task.reopenIncompleteDecks.description",
            "reopen-incomplete-decks.txt",
        )
    }
}
