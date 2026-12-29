package slider

import org.gradle.api.DefaultTask
import org.gradle.api.Project
import org.gradle.api.tasks.Exec
import org.gradle.kotlin.dsl.register
import slider.Slides.RevealJsSlides.GROUP_TASK_SLIDER
import slider.Slides.RevealJsSlides.REVEAL_I18N_OUTPUT_DIR
import slider.Slides.RevealJsSlides.TASK_GENERATE_REVEAL_UI_MESSAGES
import slider.config.PluginConfigurationResolver
import slider.i18n.SliderMessages
import slider.translation.registerTranslateDeckTask
import slider.translation.variant.DeckMaintenanceTaskRegistrar

public object SliderTasks {
    public fun registerTasks(project: Project) {
        with(project) {
            slider.revealjs.RevealJsTaskRegistrar.register(this)
            slider.playwright.PlaywrightTaskRegistrar.register(this)
            slider.repository.PublishTaskRegistrar.register(this)
            slider.export.ExportDeckTaskRegistrar.register(this)
            slider.theme.ListThemesTaskRegistrar.register(this)
            slider.scaffold.ScaffoldVscodeTaskRegistrar.register(this)
            slider.scaffold.SliderScaffoldRegistrar.registerInitSlidesTask(this)
            slider.scaffold.DeckAuthoringTaskRegistrar.register(this)
            if (reportTasksEnabled(this)) {
                registerReportTestsTask()
                registerReportFunctionalTestsTask()
            }
            registerGenerateRevealUiMessagesTask()
            registerTranslateDeckTask()
            DeckMaintenanceTaskRegistrar.register(this)
            slider.lint.LintDeckTaskRegistrar.register(this)
            slider.dev.DevTaskRegistrar.register(this)
        }
    }

    /**
     * The Firefox HTML report tasks are opt-in (non-portable, they open a
     * browser on `check`): enable with `-Pslider.reportTasks=true`.
     */
    internal fun reportTasksEnabled(project: Project): Boolean {
        val raw = project.findProperty(PluginConfigurationResolver.REPORT_TASKS_PROPERTY)?.toString()
        return raw?.toBooleanStrictOrNull() == true
    }

    internal fun Project.registerReportTestsTask() {
        tasks.register<Exec>("reportTests") {
            val lang = SliderMessages.resolveLanguage(this@registerReportTestsTask)
            group = SliderMessages.get("task.group.verify", lang)
            description = SliderMessages.get("task.reportTests.description", lang)
            dependsOn("check")
            commandLine(
                "firefox",
                "--new-tab",
                layout.buildDirectory.asFile
                    .get()
                    .resolve("reports")
                    .resolve("tests")
                    .resolve("test")
                    .resolve("index.html")
                    .absolutePath,
            )
        }
    }

    internal fun Project.registerReportFunctionalTestsTask() {
        tasks.register<Exec>("reportFunctionalTests") {
            val lang = SliderMessages.resolveLanguage(this@registerReportFunctionalTestsTask)
            group = SliderMessages.get("task.group.verify", lang)
            description = SliderMessages.get("task.reportFunctionalTests.description", lang)
            dependsOn("check")
            commandLine(
                "firefox",
                "--new-tab",
                layout.buildDirectory
                    .get()
                    .asFile
                    .resolve("reports")
                    .resolve("tests")
                    .resolve("functionalTest")
                    .resolve("index.html")
                    .absolutePath,
            )
        }
    }

    internal fun Project.registerGenerateRevealUiMessagesTask() {
        val project = this
        tasks.register<DefaultTask>(TASK_GENERATE_REVEAL_UI_MESSAGES) {
            val lang = SliderMessages.resolveLanguage(project)
            group = GROUP_TASK_SLIDER
            description = SliderMessages.get("task.generateRevealUiMessages.description", lang)
            val requestedLanguages =
                slider.config.PluginConfigurationResolver.resolveString(
                    project.findProperty("supportedLanguages")?.toString(),
                    project.extensions
                        .findByType(slider.extension.SliderExtension::class.java)
                        ?.supportedLanguages
                        ?.orNull,
                )
            val languages =
                requestedLanguages
                    ?.split(",")
                    ?.map { it.trim().lowercase() }
                    ?.filter { it.isNotEmpty() }
            val outputDir =
                project.layout.buildDirectory
                    .get()
                    .asFile
                    .resolve(REVEAL_I18N_OUTPUT_DIR)
            doLast {
                outputDir.mkdirs()
                val written = slider.i18n.RevealUiMessagesWriter.writeAll(outputDir, languages)
                logger.lifecycle(
                    SliderMessages.format("task.generateRevealUiMessages.written", lang, written.size, outputDir.absolutePath),
                )
            }
        }
    }
}
