package slider

import org.gradle.api.DefaultTask
import org.gradle.api.Project
import org.gradle.api.tasks.Exec
import org.gradle.kotlin.dsl.register
import slider.Slides.RevealJsSlides.GROUP_TASK_SLIDER
import slider.Slides.RevealJsSlides.REVEAL_I18N_OUTPUT_DIR
import slider.Slides.RevealJsSlides.TASK_GENERATE_REVEAL_UI_MESSAGES
import slider.i18n.SliderMessages
import slider.translation.registerTranslateDeckTask
import slider.translation.variant.DeckMaintenanceTaskRegistrar

object SliderTasks {
    fun registerTasks(project: Project) {
        with(project) {
            slider.revealjs.RevealJsTaskRegistrar.register(this)
            slider.playwright.PlaywrightTaskRegistrar.register(this)
            slider.repository.PublishTaskRegistrar.register(this)
            slider.export.ExportDeckTaskRegistrar.register(this)
            slider.theme.ListThemesTaskRegistrar.register(this)
            slider.scaffold.ScaffoldVscodeTaskRegistrar.register(this)
            registerReportTestsTask()
            registerReportFunctionalTestsTask()
            registerGenerateRevealUiMessagesTask()
            registerTranslateDeckTask()
            DeckMaintenanceTaskRegistrar.register(this)
        }
    }

    internal fun Project.registerReportTestsTask() {
        val lang = SliderMessages.resolveLanguage(this)
        tasks.register<Exec>("reportTests") {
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
        val lang = SliderMessages.resolveLanguage(this)
        tasks.register<Exec>("reportFunctionalTests") {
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
        val lang = SliderMessages.resolveLanguage(this)
        tasks.register<DefaultTask>(TASK_GENERATE_REVEAL_UI_MESSAGES) {
            group = GROUP_TASK_SLIDER
            description = SliderMessages.get("task.generateRevealUiMessages.description", lang)
            doLast {
                val outputDir =
                    layout.buildDirectory
                        .get()
                        .asFile
                        .resolve(REVEAL_I18N_OUTPUT_DIR)
                outputDir.mkdirs()
                val written = slider.i18n.RevealUiMessagesWriter.writeAll(outputDir)
                logger.lifecycle(
                    SliderMessages.format("task.generateRevealUiMessages.written", lang, written.size, outputDir.absolutePath),
                )
            }
        }
    }
}
