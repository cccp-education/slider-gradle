package slider.lint

import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.Project
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.kotlin.dsl.register
import org.gradle.work.DisableCachingByDefault
import slider.config.PluginConfigurationResolver
import slider.i18n.SliderMessages
import slider.revealjs.RevealJsTaskRegistrar

/**
 * Author lint task (`lintDeck` advisory / `validateDeck` strict):
 * broken includes/images/links/xrefs, duplicate anchors, Asciidoctor warnings,
 * accessibility (image alt text), content budget ([slider.revealjs.DeckContentBudget])
 * and — when available — rendered-HTML audit ([slider.revealjs.DeckRenderAudit])
 * and WCAG contrast ([slider.revealjs.ContrastReport]) findings, written to
 * `build/slider/deck-lint.txt` and `build/slider/deck-lint.json`.
 */
@DisableCachingByDefault(because = "Lint resolves include graphs and Asciidoctor diagnostics not fully captured as declared inputs.")
public abstract class LintDeckTask : DefaultTask() {
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    public abstract val sourceDir: DirectoryProperty

    @get:Input
    public abstract val strict: Property<Boolean>

    @get:OutputFile
    public abstract val reportFile: RegularFileProperty

    @get:OutputFile
    public abstract val jsonReportFile: RegularFileProperty

    @get:InputFiles
    @get:Optional
    @get:PathSensitive(PathSensitivity.RELATIVE)
    public abstract val renderedHtmlFiles: ConfigurableFileCollection

    @get:InputFiles
    @get:Optional
    @get:PathSensitive(PathSensitivity.RELATIVE)
    public abstract val contrastReportFiles: ConfigurableFileCollection

    @TaskAction
    public fun lint() {
        val root = sourceDir.get().asFile
        val decks =
            root
                .listFiles { file -> file.isFile && file.extension == "adoc" }
                .orEmpty()
                .sortedBy { it.name }
        val findings = mutableListOf<DeckLintFinding>()
        decks.forEach { deck ->
            findings += DeckAuthorLinter.lint(deck, root)
            findings += AsciidoctorWarningCollector.collect(deck, root)
            findings += DeckA11yLinter.lintSource(deck, root)
        }
        findings += DeckA11yLinter.lintContrast(contrastReportFiles.files.firstOrNull { it.isFile }?.readText())
        renderedHtmlFiles.files
            .filter { it.isDirectory }
            .sortedBy { it.absolutePath }
            .forEach { htmlRoot -> findings += DeckA11yLinter.lintRendered(htmlRoot, root) }
        val report = DeckLintReport(findings)
        val file = reportFile.get().asFile
        file.parentFile.mkdirs()
        file.writeText(report.render())
        val jsonFile = jsonReportFile.get().asFile
        jsonFile.parentFile.mkdirs()
        jsonFile.writeText(report.toJson() + "\n")
        logger.lifecycle("lintDeck: ${decks.size} deck(s), ${findings.size} finding(s) -> ${file.absolutePath}")
        if (findings.isNotEmpty() && strict.get()) {
            throw GradleException("Deck lint failed with ${findings.size} finding(s):\n${report.render()}")
        }
    }
}

public object LintDeckTaskRegistrar {
    public const val TASK_LINT_DECK: String = "lintDeck"
    public const val TASK_VALIDATE_DECK: String = "validateDeck"
    public const val LINT_STRICT_PROPERTY: String = "deck.lintStrict"

    public fun register(project: Project) {
        val strictProperty =
            project.providers
                .gradleProperty(LINT_STRICT_PROPERTY)
                .orNull
                ?.toBooleanStrictOrNull()
                ?: false
        registerTask(
            project,
            TASK_LINT_DECK,
            strictProperty,
            "task.lintDeck.description",
            "slider/deck-lint.txt",
            "slider/deck-lint.json",
        )
        registerTask(
            project,
            TASK_VALIDATE_DECK,
            true,
            "task.validateDeck.description",
            "slider/deck-lint-validate.txt",
            "slider/deck-lint-validate.json",
        )
        if (lintCheckEnabled(project)) {
            project.tasks.matching { it.name == "check" }.configureEach { task ->
                task.dependsOn(TASK_LINT_DECK)
            }
        }
    }

    internal fun lintCheckEnabled(project: Project): Boolean =
        PluginConfigurationResolver.parseBoolean(
            project.findProperty(PluginConfigurationResolver.LINT_CHECK_PROPERTY)?.toString(),
        ) == true

    private fun registerTask(
        project: Project,
        name: String,
        strictValue: Boolean,
        descriptionKey: String,
        reportPath: String,
        jsonReportPath: String,
    ) {
        project.tasks.register<LintDeckTask>(name) {
            val lang = SliderMessages.resolveLanguage(project)
            group = SliderMessages.get("task.group.verify", lang)
            description = SliderMessages.get(descriptionKey, lang)
            sourceDir.set(project.layout.projectDirectory.dir("slides/misc"))
            strict.set(strictValue)
            reportFile.set(project.layout.buildDirectory.file(reportPath))
            jsonReportFile.set(project.layout.buildDirectory.file(jsonReportPath))
            renderedHtmlFiles.from(project.layout.buildDirectory.dir("docs/asciidocRevealJs"))
            contrastReportFiles.from(project.layout.buildDirectory.file("slider/contrast-report.json"))
            mustRunAfter(RevealJsTaskRegistrar.TASK_ASCIIDOCTOR_REVEALJS)
        }
    }
}
