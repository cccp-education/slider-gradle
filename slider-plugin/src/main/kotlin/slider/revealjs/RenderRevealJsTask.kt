package slider.revealjs

import asciidoc.kernel.AsciiDocSource
import asciidoc.kernel.revealjs.AsciidocKmpRevealJsRenderer
import asciidoc.kernel.revealjs.AsciidoctorJRevealJsRenderer
import asciidoc.kernel.revealjs.RevealJsOutcome
import asciidoc.kernel.revealjs.RevealJsRenderer
import asciidoc.kernel.revealjs.RevealJsRequest
import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.MapProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.work.DisableCachingByDefault
import slider.i18n.RevealRtlResolver
import java.io.File

/**
 * Renders every `.adoc` deck of [sourceDir] into a Reveal.js HTML presentation
 * with the engine-neutral `asciidoc-kernel` renderer (bundled converter and
 * runtime), then copies the images and the `talaria.css` stylesheet next to the
 * generated HTML.
 *
 * Replaces the former `AsciidoctorJRevealJSTask` from `asciidoctor-gradle`,
 * which pulled `grolifant5` and prevented Isolated Projects. The task keeps the
 * public name `asciidoctorRevealJs` and the same output layout.
 */
@DisableCachingByDefault(
    because = "AsciidoctorJ may embed render-time metadata in the generated HTML; caching could serve stale decks.",
)
abstract class RenderRevealJsTask : DefaultTask() {
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val sourceDir: DirectoryProperty

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @get:Input
    abstract val attributes: MapProperty<String, String>

    @get:Input
    abstract val language: Property<String>

    @get:Input
    abstract val buildGradleFile: Property<String>

    @get:Input
    abstract val engine: Property<String>

    @TaskAction
    fun render() {
        val sourceRoot = sourceDir.get().asFile
        val output = outputDir.get().asFile
        output.mkdirs()
        val requestedLanguage = language.get()
        val resolvedLanguage = requestedLanguage.ifBlank { "en" }
        val engineId = engine.get().ifBlank { RevealJsRenderSettings.ENGINE_ASCIIDOCTORJ }
        val renderer: RevealJsRenderer =
            if (engineId.equals(RevealJsRenderSettings.ENGINE_ASCIIIDOC_KMP, ignoreCase = true)) {
                AsciidocKmpRevealJsRenderer.withBundledRenderer()
            } else {
                AsciidoctorJRevealJsRenderer.withBundledConverter()
            }
        val settings =
            RevealJsRenderSettings.from(
                attributes = attributes.get(),
                rightToLeft = RevealRtlResolver.resolveRtl(requestedLanguage),
                buildGradleFile = buildGradleFile.get(),
                capabilities = renderer.capabilities,
            )
        writeTalariaCss(output)
        RevealJsAssets.copy(sourceRoot, output)
        val failures = mutableListOf<String>()
        val decks = sourceRoot.listFiles { file -> file.isFile && file.extension == "adoc" }.orEmpty().sortedBy { it.name }
        decks.forEach { deck ->
            val result =
                renderer.render(
                    RevealJsRequest(
                        source =
                            AsciiDocSource(
                                text = deck.readText(),
                                path = deck.path,
                                baseDir = sourceRoot,
                                attributes = settings.attributes,
                            ),
                        outputDir = output,
                        options = settings.options,
                        language = resolvedLanguage,
                    ),
                )
            when (val outcome = result.outcome) {
                is RevealJsOutcome.Rendered -> logger.info("Rendered {}", outcome.htmlFile)
                is RevealJsOutcome.Degraded -> failures += "${deck.name}: ${outcome.reason}"
            }
        }
        if (failures.isNotEmpty()) {
            throw GradleException("Reveal.js rendering failed:\n${failures.joinToString("\n")}")
        }
    }

    private fun writeTalariaCss(output: File) {
        val resource =
            javaClass.getResourceAsStream("/revealjs/theme/talaria.css")
                ?: throw GradleException(
                    "Bundled stylesheet /revealjs/theme/talaria.css is missing from the plugin classpath",
                )
        resource.use { input ->
            output.resolve(TALARIA_CSS).outputStream().use { stream -> input.copyTo(stream) }
        }
    }

    private companion object {
        const val TALARIA_CSS = "talaria.css"
    }
}
