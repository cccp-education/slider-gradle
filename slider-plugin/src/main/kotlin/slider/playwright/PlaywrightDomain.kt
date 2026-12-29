package slider.playwright

import java.io.File

/**
 * Value object describing the Playwright directory under a consumer project
 * (`<projectDir>/src/test/playwright`).
 *
 * Centralises the path resolution so the adapter [PlaywrightTaskRegistrar] no
 * longer needs a private `Project.playwrightDir()` extension.
 */
public data class PlaywrightDir(
    val projectDir: File,
) {
    init {
        require(projectDir.path.isNotBlank()) { "projectDir must not be blank" }
    }

    /**
     * Resolves the concrete Playwright directory file.
     */
    public fun asFile(): File = projectDir.resolve("src").resolve("test").resolve("playwright")

    /**
     * Resolves the absolute path of the `playwright.config.ts` file used as
     * the `--config` argument of the `playwright test` command.
     */
    public fun configPath(): String = asFile().resolve("playwright.config.ts").absolutePath
}

/**
 * Value object describing the `npx serve` command used by the `serveSlides`
 * task.
 *
 * @property packageName  npm package spec executed via npx (e.g. `serve@14`)
 * @property servedDir     directory served by the `serve` package
 */
public data class ServeCommand(
    val packageName: String,
    val servedDir: File,
) {
    init {
        require(packageName.isNotBlank()) { "packageName must not be blank" }
        require(servedDir.path.isNotBlank()) { "servedDir must not be blank" }
    }

    /**
     * Renders the npx args passed to `NpxTask.args` — a single-element list
     * containing the absolute path of the served directory.
     */
    public fun npxArgs(): List<String> = listOf(servedDir.absolutePath)
}

/**
 * Value object describing the `npx playwright install` command used by the
 * `installPlaywright` task.
 *
 * @property binary   npm binary to execute (always `playwright`)
 * @property browsers list of browsers to install (e.g. `["chromium"]`)
 */
public data class InstallCommand(
    val binary: String,
    val browsers: List<String>,
) {
    init {
        require(binary.isNotBlank()) { "binary must not be blank" }
        require(browsers.isNotEmpty()) { "browsers must not be empty" }
    }

    public companion object {
        /**
         * Default install command — installs only the chromium browser.
         */
        public val DEFAULT: InstallCommand =
            InstallCommand(
                binary = "playwright",
                browsers = listOf("chromium"),
            )
    }

    /**
     * Renders the npx args passed to `NpxTask.args` — `install <browsers>`.
     */
    public fun npxArgs(): List<String> = listOf("install") + browsers
}

/**
 * Value object describing the `npx playwright test` command used by the
 * `visualTest` task.
 *
 * @property binary     npm binary to execute (always `playwright`)
 * @property configPath absolute path of the `playwright.config.ts` file
 */
public data class VisualTestCommand(
    val binary: String,
    val configPath: String,
) {
    init {
        require(binary.isNotBlank()) { "binary must not be blank" }
        require(configPath.isNotBlank()) { "configPath must not be blank" }
    }

    /**
     * Renders the npx args passed to `NpxTask.args` —
     * `test --config <configPath>`.
     */
    public fun npxArgs(): List<String> = listOf("test", "--config", configPath)
}

/**
 * Stable task names owned by the `slider.playwright` domain.
 *
 * Kept here so the adapter [PlaywrightTaskRegistrar] no longer imports the
 * `RevealJsSlides` constants just for these three task identifiers.
 */
public object PlaywrightTaskNames {
    public const val SERVE_SLIDES: String = "serveSlides"
    public const val PREVIEW_DECK: String = "previewDeck"
    public const val VISUAL_TEST: String = "visualTest"
    public const val INSTALL_PLAYWRIGHT: String = "installPlaywright"
}
