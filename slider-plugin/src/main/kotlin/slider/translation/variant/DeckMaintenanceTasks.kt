package slider.translation.variant

import contracts.i18n.LanguageCatalog
import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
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
import slider.DeckContext
import slider.SliderConfig.yamlMapper
import slider.i18n.SliderMessages
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption

internal data class DeckVariantScope(
    val source: File,
    val sourceLanguage: String,
    val variants: List<Pair<String, File>>,
)

@DisableCachingByDefault(because = "Deck maintenance reads and mutates variant sources")
abstract class AbstractDeckMaintenanceTask : DefaultTask() {
    @get:Internal
    abstract val projectDirectory: DirectoryProperty

    @get:Input
    abstract val deckContextPath: Property<String>

    @get:Input
    abstract val deckSourcePath: Property<String>

    @get:Input
    abstract val sourceLanguageOverride: Property<String>

    @get:Input
    abstract val languages: ListProperty<String>

    @get:OutputFile
    abstract val reportFile: RegularFileProperty

    internal fun resolveScope(): DeckVariantScope {
        val projectDir = projectDirectory.get().asFile
        val contextPath = deckContextPath.orNull?.takeIf { it.isNotBlank() }
        val sourcePath = deckSourcePath.orNull?.takeIf { it.isNotBlank() }
        val sourceFile: File
        val sourceLanguage: String
        if (contextPath != null) {
            val contextFile = projectDir.resolve(contextPath)
            if (!contextFile.exists()) throw GradleException("Deck context file not found: ${contextFile.absolutePath}")
            val deck = yamlMapper.readValue(contextFile, DeckContext::class.java)
            sourceFile = contextFile.parentFile.resolve(deck.outputFile)
            sourceLanguage = sourceLanguageOverride.orNull?.takeIf { it.isNotBlank() } ?: deck.languageCode
        } else if (sourcePath != null) {
            sourceFile = projectDir.resolve(sourcePath)
            sourceLanguage =
                sourceLanguageOverride.orNull?.takeIf { it.isNotBlank() }
                    ?: DeckVariantLayout.languageOf(sourceFile.name)
                    ?: "fr"
        } else {
            throw GradleException("Deck maintenance requires -Pdeck.context=<file> or -Pdeck.source=<file>")
        }
        if (!sourceFile.exists()) throw GradleException("Source deck not found: ${sourceFile.absolutePath}")

        val targetLanguages =
            languages.get().ifEmpty {
                LanguageCatalog.supportedCodes().filter { it != sourceLanguage }
            }
        val variants =
            targetLanguages.map { lang ->
                lang to sourceFile.parentFile.resolve(DeckVariantLayout.variantFileName(sourceFile.name, lang))
            }
        return DeckVariantScope(sourceFile, sourceLanguage, variants)
    }

    protected fun writeReport(lines: List<String>) {
        val file = reportFile.get().asFile
        file.parentFile.mkdirs()
        file.writeText(lines.joinToString("\n", postfix = "\n"))
    }
}

@DisableCachingByDefault(because = "Deck maintenance reads variant sources")
abstract class ScanDeckDefectsTask : AbstractDeckMaintenanceTask() {
    @TaskAction
    fun run() {
        val scope = resolveScope()
        val lines = mutableListOf<String>()
        scope.variants.forEach { (lang, file) ->
            if (!file.exists()) {
                lines += "MISSING ${file.name} ($lang)"
            } else {
                val defects = DeckVariantAnalyzer.defects(lang, file.readText())
                if (defects.isEmpty()) {
                    lines += "OK ${file.name} ($lang)"
                } else {
                    defects.forEach { lines += "${file.name} ($lang): ${it.code} — ${it.message}" }
                }
            }
        }
        writeReport(lines)
        logger.lifecycle("scanDeckDefects: ${lines.size} line(s) -> ${reportFile.get().asFile.absolutePath}")
    }
}

@DisableCachingByDefault(because = "Deck maintenance mutates variant sources")
abstract class RepairDeckDefectsTask : AbstractDeckMaintenanceTask() {
    @TaskAction
    fun run() {
        val scope = resolveScope()
        val lines = mutableListOf<String>()
        scope.variants.forEach { (lang, file) ->
            if (!file.exists()) {
                lines += "MISSING ${file.name} ($lang)"
                return@forEach
            }
            val content = file.readText()
            if (DeckVariantAnalyzer.refusals(content).isNotEmpty()) {
                lines += "SKIPPED_REFUSAL ${file.name} ($lang)"
                return@forEach
            }
            val result = DeckVariantAnalyzer.repair(lang, content)
            if (result.changed) {
                file.writeText(result.content)
                lines += "REPAIRED ${file.name} ($lang)"
            } else {
                lines += "OK ${file.name} ($lang)"
            }
            result.remaining.forEach { lines += "${file.name} ($lang): ${it.code} — ${it.message}" }
        }
        writeReport(lines)
        logger.lifecycle("repairDeckDefects: ${lines.size} line(s) -> ${reportFile.get().asFile.absolutePath}")
    }
}

@DisableCachingByDefault(because = "Deck maintenance reads variant sources")
abstract class ScanDeckRefusalsTask : AbstractDeckMaintenanceTask() {
    @TaskAction
    fun run() {
        val scope = resolveScope()
        val lines = mutableListOf<String>()
        scope.variants.forEach { (lang, file) ->
            if (!file.exists()) {
                lines += "MISSING ${file.name} ($lang)"
                return@forEach
            }
            val findings = DeckVariantAnalyzer.refusals(file.readText())
            if (findings.isEmpty()) {
                lines += "OK ${file.name} ($lang)"
            } else {
                findings.forEach { lines += "${file.name} ($lang): line ${it.line} — ${it.marker}" }
            }
        }
        writeReport(lines)
        logger.lifecycle("scanDeckRefusals: ${lines.size} line(s) -> ${reportFile.get().asFile.absolutePath}")
    }
}

@DisableCachingByDefault(because = "Deck maintenance mutates variant sources")
abstract class ReopenDeckRefusalsTask : AbstractDeckMaintenanceTask() {
    @TaskAction
    fun run() {
        val scope = resolveScope()
        val lines = mutableListOf<String>()
        scope.variants.forEach { (lang, file) ->
            if (!file.exists()) {
                lines += "MISSING ${file.name} ($lang)"
                return@forEach
            }
            val findings = DeckVariantAnalyzer.refusals(file.readText())
            if (findings.isEmpty()) {
                lines += "OK ${file.name} ($lang)"
            } else {
                val backup = File(file.parentFile, "${file.name}.refused")
                Files.move(file.toPath(), backup.toPath(), StandardCopyOption.REPLACE_EXISTING)
                lines += "QUARANTINED ${file.name} -> ${backup.name} ($lang, ${findings.size} finding(s))"
            }
        }
        writeReport(lines)
        logger.lifecycle("reopenDeckRefusals: ${lines.size} line(s) -> ${reportFile.get().asFile.absolutePath}")
    }
}

@DisableCachingByDefault(because = "Deck maintenance reads variant sources")
abstract class ScanIncompleteDecksTask : AbstractDeckMaintenanceTask() {
    @TaskAction
    fun run() {
        val scope = resolveScope()
        val sourceContent = scope.source.readText()
        val lines = mutableListOf<String>()
        scope.variants.forEach { (lang, file) ->
            if (!file.exists()) {
                lines += "MISSING ${file.name} ($lang)"
                return@forEach
            }
            val findings = DeckVariantAnalyzer.incomplete(sourceContent, file.readText())
            if (findings.isEmpty()) {
                lines += "OK ${file.name} ($lang)"
            } else {
                findings.forEach { lines += "${file.name} ($lang): ${it.code} — ${it.message}" }
            }
        }
        writeReport(lines)
        logger.lifecycle("scanIncompleteDecks: ${lines.size} line(s) -> ${reportFile.get().asFile.absolutePath}")
    }
}

@DisableCachingByDefault(because = "Deck maintenance mutates variant sources")
abstract class ReopenIncompleteDecksTask : AbstractDeckMaintenanceTask() {
    @TaskAction
    fun run() {
        val scope = resolveScope()
        val sourceContent = scope.source.readText()
        val lines = mutableListOf<String>()
        scope.variants.forEach { (lang, file) ->
            if (!file.exists()) {
                lines += "MISSING ${file.name} ($lang)"
                return@forEach
            }
            val findings = DeckVariantAnalyzer.incomplete(sourceContent, file.readText())
            if (findings.isEmpty()) {
                lines += "OK ${file.name} ($lang)"
            } else {
                val backup = File(file.parentFile, "${file.name}.incomplete")
                Files.move(file.toPath(), backup.toPath(), StandardCopyOption.REPLACE_EXISTING)
                lines += "QUARANTINED ${file.name} -> ${backup.name} ($lang, ${findings.size} finding(s))"
            }
        }
        writeReport(lines)
        logger.lifecycle("reopenIncompleteDecks: ${lines.size} line(s) -> ${reportFile.get().asFile.absolutePath}")
    }
}

object DeckMaintenanceTaskRegistrar {
    fun register(project: Project) {
        val lang = SliderMessages.resolveLanguage(project)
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
