package slider.dev

import asciidoc.kernel.revealjs.AsciidocKmpRevealJsRenderer
import asciidoc.kernel.revealjs.AsciidoctorJRevealJsRenderer
import asciidoc.kernel.revealjs.RevealJsRenderer
import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.Project
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.MapProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.kotlin.dsl.register
import org.gradle.work.DisableCachingByDefault
import slider.config.PluginConfigurationResolver
import slider.i18n.RevealRtlResolver
import slider.i18n.SliderMessages
import slider.revealjs.RevealJsAssets
import slider.revealjs.RevealJsAttributeKeys
import slider.revealjs.RevealJsAttributesSpec
import slider.revealjs.RevealJsDeckPipeline
import slider.revealjs.RevealJsRenderSettings
import slider.revealjs.RevealJsStaticAssets
import slider.revealjs.RevealJsTaskRegistrar
import java.io.File

/**
 * `sliderDev` — local dev loop: renders the decks once, serves the output
 * directory over HTTP with the live-reload snippet injected, watches the
 * source root and re-renders only changed decks (incremental per-deck stamps)
 * before pushing an SSE `reload` event to connected browsers.
 */
@DisableCachingByDefault(because = "Long-running local dev server watching sources and serving live-reloaded HTML.")
public abstract class SliderDevTask : DefaultTask() {
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    public abstract val sourceDir: DirectoryProperty

    @get:Internal
    public abstract val outputDir: DirectoryProperty

    @get:Internal
    public abstract val stampDir: DirectoryProperty

    @get:Input
    public abstract val attributes: MapProperty<String, String>

    @get:Input
    public abstract val language: Property<String>

    @get:Input
    public abstract val buildGradleFile: Property<String>

    @get:Input
    public abstract val engine: Property<String>

    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    public abstract val themeFiles: ConfigurableFileCollection

    @get:Input
    public abstract val port: Property<Int>

    @get:Input
    public abstract val host: Property<String>

    @get:Internal
    public var serverFactory: (File, Int, String) -> DevServer = { root, requestedPort, hostValue ->
        SliderDevServer(root, requestedPort, hostValue)
    }

    @get:Internal
    public var maxPolls: Long = Long.MAX_VALUE

    @get:Internal
    public var pollIntervalMillis: Long = 500L

    @get:Internal
    public var pollHook: (Long) -> Unit = {}

    @TaskAction
    public fun serve() {
        val engineId = engine.get().ifBlank { RevealJsRenderSettings.ENGINE_ASCIIDOCTORJ }
        val renderer: RevealJsRenderer =
            if (engineId.equals(RevealJsRenderSettings.ENGINE_ASCIIIDOC_KMP, ignoreCase = true)) {
                AsciidocKmpRevealJsRenderer.withBundledRenderer()
            } else {
                AsciidoctorJRevealJsRenderer.withBundledConverter()
            }
        serveWith(renderer)
    }

    internal fun serveWith(renderer: RevealJsRenderer) {
        val sourceRoot = sourceDir.get().asFile
        val output = outputDir.get().asFile
        output.mkdirs()
        val requestedLanguage = language.get()
        val resolvedLanguage = requestedLanguage.ifBlank { "en" }
        val settings =
            RevealJsRenderSettings.from(
                attributes = attributes.get(),
                rightToLeft = RevealRtlResolver.resolveRtl(requestedLanguage),
                buildGradleFile = buildGradleFile.get(),
                capabilities = renderer.capabilities,
            )
        RevealJsStaticAssets.writeTalariaCss(output)
        RevealJsStaticAssets.copyCustomThemes(themeFiles.files, output)
        RevealJsAssets.copy(sourceRoot, output)
        val stamps = stampDir.orNull?.asFile
        val initial = RevealJsDeckPipeline.render(renderer, sourceRoot, output, settings, resolvedLanguage, stamps)
        if (!initial.passed) {
            throw GradleException("Reveal.js rendering failed:\n${initial.failures.joinToString("\n")}")
        }
        val server = serverFactory(output, port.get(), host.get())
        server.start()
        logger.lifecycle("sliderDev: serving ${output.absolutePath} at http://${host.get()}:${server.port} (Ctrl+C to stop)")
        try {
            var snapshot = DevSourceWatcher.snapshot(sourceRoot)
            var polls = 0L
            while (polls < maxPolls && !Thread.currentThread().isInterrupted) {
                pollHook(polls)
                if (pollIntervalMillis > 0) Thread.sleep(pollIntervalMillis)
                val next = DevSourceWatcher.snapshot(sourceRoot)
                val changed = DevSourceWatcher.changedDecks(snapshot, next)
                if (changed.isNotEmpty()) {
                    val run = RevealJsDeckPipeline.render(renderer, sourceRoot, output, settings, resolvedLanguage, stamps)
                    if (!run.passed) {
                        logger.warn("sliderDev: render failures: ${run.failures.joinToString("\n")}")
                    }
                    server.broadcastReload()
                    logger.lifecycle("sliderDev: reload (${changed.joinToString(", ")})")
                }
                snapshot = next
                polls++
            }
        } catch (_: InterruptedException) {
            Thread.currentThread().interrupt()
        } finally {
            server.close()
        }
    }
}

public object DevTaskRegistrar {
    public const val TASK_SLIDER_DEV: String = "sliderDev"
    public const val PORT_PROPERTY: String = "slider.dev.port"
    public const val HOST_PROPERTY: String = "slider.dev.host"
    public const val DEFAULT_PORT: Int = 8080
    public const val DEFAULT_HOST: String = "127.0.0.1"

    public fun register(project: Project) {
        project.tasks.register<SliderDevTask>(TASK_SLIDER_DEV) {
            val lang = SliderMessages.resolveLanguage(project)
            group = SliderMessages.get("task.group.info", lang)
            description = SliderMessages.get("task.sliderDev.description", lang)
            dependsOn(RevealJsTaskRegistrar.TASK_ASCIIDOCTOR_REVEALJS)
            sourceDir.set(project.layout.projectDirectory.dir("slides/misc"))
            outputDir.set(project.layout.buildDirectory.dir("docs/asciidocRevealJs"))
            stampDir.set(project.layout.buildDirectory.dir("slider/render-stamps"))
            val endpointUrl =
                PluginConfigurationResolver.resolveString(
                    project.findProperty(PluginConfigurationResolver.ENDPOINT_URL_PROPERTY)?.toString(),
                    project.extensions
                        .findByType(slider.extension.SliderExtension::class.java)
                        ?.endpointUrl
                        ?.orNull,
                ) ?: ""
            attributes.set(
                RevealJsAttributesSpec.DEFAULT
                    .withOverrides(
                        mapOf(RevealJsAttributeKeys.ENDPOINT_URL to endpointUrl),
                    ).attributes,
            )
            language.set(SliderMessages.resolveLanguage(project))
            engine.set(project.findProperty("prevealjs.engine") as? String ?: RevealJsRenderSettings.ENGINE_ASCIIDOCTORJ)
            buildGradleFile.set(
                project.layout.projectDirectory
                    .file("build.gradle.kts")
                    .asFile.absolutePath,
            )
            val themesDir =
                project.layout.projectDirectory
                    .dir("slides/themes")
                    .asFile
            val themesTree = project.fileTree(themesDir)
            themesTree.setIncludes(listOf("*.css"))
            themeFiles.from(themesTree)
            val configuredPort =
                project.providers
                    .gradleProperty(PORT_PROPERTY)
                    .orNull
                    ?.trim()
                    ?.toIntOrNull()
                    ?: DEFAULT_PORT
            port.set(configuredPort)
            val configuredHost =
                project.providers
                    .gradleProperty(HOST_PROPERTY)
                    .orNull
                    ?.trim()
                    ?.takeIf { it.isNotEmpty() }
                    ?: DEFAULT_HOST
            host.set(configuredHost)
        }
    }
}
