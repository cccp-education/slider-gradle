package slider.playwright

import com.github.gradle.node.npm.task.NpxTask
import com.microsoft.playwright.Playwright
import org.gradle.api.DefaultTask
import org.gradle.api.Project
import org.gradle.kotlin.dsl.register
import slider.Slides.RevealJsSlides.GROUP_TASK_SLIDER
import slider.Slides.Serve.SERVE_DEP
import slider.i18n.SliderMessages
import slider.revealjs.RevealJsOutputDir
import slider.revealjs.RevealJsTaskRegistrar

/**
 * Thin Gradle adapter that registers the three Playwright-related tasks
 * previously declared in `SliderManager.Tasks`:
 *
 * - `serveSlides`        → serves the generated slides via `npx serve`
 * - `installPlaywright`  → installs the Playwright browsers via
 *   `npx playwright install`
 * - `visualTest`         → runs the Playwright visual snapshot tests via
 *   `npx playwright test`
 *
 * Pure command data lives in the `slider.playwright` domain value objects
 * ([ServeCommand], [InstallCommand], [VisualTestCommand], [PlaywrightDir]);
 * this object only translates that data into Gradle `NpxTask` declarations.
 */
public object PlaywrightTaskRegistrar {
    public const val NODE_PLUGIN_ID: String = "com.github.node-gradle.node"
    private const val DEFAULT_PLAYWRIGHT_VERSION: String = "1.52.0"

    /**
     * Registers the Node/Playwright tasks only when the Node plugin is opted in
     * by the consumer (`com.github.node-gradle.node`). The slider plugin no
     * longer applies the Node plugin or imposes repositories by default.
     *
     * `withId` reacts whether the consumer applies the Node plugin before or
     * after the slider plugin.
     */
    public fun register(project: Project) {
        project.plugins.withId(NODE_PLUGIN_ID) {
            registerTasks(project)
        }
    }

    private fun registerTasks(project: Project) {
        registerServeSlidesTask(project)
        registerPreviewDeckTask(project)
        registerInstallPlaywrightTask(project)
        registerVisualTestTask(project)
    }

    /**
     * Registers `previewDeck` — convenience alias rendering then serving the
     * deck. Continuous rebuild stays native Gradle:
     * `./gradlew asciidoctorRevealJs --continuous`.
     */
    public fun registerPreviewDeckTask(project: Project) {
        project.tasks.register<DefaultTask>(PlaywrightTaskNames.PREVIEW_DECK) {
            val lang = SliderMessages.resolveLanguage(project)
            group = SliderMessages.get("task.group.info", lang)
            description = SliderMessages.get("task.previewDeck.description", lang)
            dependsOn(PlaywrightTaskNames.SERVE_SLIDES)
        }
    }

    /**
     * Registers the `serveSlides` task — serves the generated slides via
     * `npx <SERVE_DEP> <outputDir>` using [ServeCommand].
     */
    public fun registerServeSlidesTask(project: Project) {
        val outputDir =
            RevealJsOutputDir(
                project.layout.buildDirectory
                    .get()
                    .asFile,
            ).asFile()
        val serveCommand =
            ServeCommand(
                packageName = SERVE_DEP,
                servedDir = outputDir,
            )
        project.tasks.register<NpxTask>(PlaywrightTaskNames.SERVE_SLIDES) {
            val lang = SliderMessages.resolveLanguage(project)
            group = SliderMessages.get("task.group.info", lang)
            description = SliderMessages.get("task.serveSlides.description", lang)
            dependsOn(RevealJsTaskRegistrar.TASK_ASCIIDOCTOR_REVEALJS)
            command.set(serveCommand.packageName)
            args.set(serveCommand.npxArgs())
            workingDir.set(project.layout.projectDirectory.asFile)
            doFirst { println(SliderMessages.get("task.serveSlides.serving", lang)) }
        }
    }

    /**
     * Registers the `installPlaywright` task — installs the Playwright
     * browsers via `npx playwright install <browsers>` using
     * [InstallCommand.DEFAULT].
     */
    public fun registerInstallPlaywrightTask(project: Project) {
        val playwrightVersion = Playwright::class.java.`package`.implementationVersion ?: DEFAULT_PLAYWRIGHT_VERSION
        val installCommand = InstallCommand.DEFAULT.copy(binary = "playwright@$playwrightVersion")
        project.tasks.register<NpxTask>(PlaywrightTaskNames.INSTALL_PLAYWRIGHT) {
            val lang = SliderMessages.resolveLanguage(project)
            group = SliderMessages.get("task.group.setup", lang)
            description = SliderMessages.get("task.installPlaywright.description", lang)
            command.set(installCommand.binary)
            args.set(installCommand.npxArgs())
            workingDir.set(project.layout.projectDirectory.asFile)
        }
    }

    /**
     * Registers the `visualTest` task — runs the Playwright visual snapshot
     * tests via `npx playwright test --config <configPath>` using
     * [VisualTestCommand].
     */
    public fun registerVisualTestTask(project: Project) {
        val playwrightDir = PlaywrightDir(project.layout.projectDirectory.asFile)
        val visualCommand =
            VisualTestCommand(
                binary = "playwright",
                configPath = playwrightDir.configPath(),
            )
        project.tasks.register<NpxTask>(PlaywrightTaskNames.VISUAL_TEST) {
            val lang = SliderMessages.resolveLanguage(project)
            group = GROUP_TASK_SLIDER
            description = SliderMessages.get("task.visualTest.description", lang)
            dependsOn(RevealJsTaskRegistrar.TASK_ASCIIDOCTOR_REVEALJS)
            command.set(visualCommand.binary)
            args.set(visualCommand.npxArgs())
            workingDir.set(project.file(playwrightDir.asFile()))
        }
    }
}
