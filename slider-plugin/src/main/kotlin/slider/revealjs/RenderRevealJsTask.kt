package slider.revealjs

import asciidoc.kernel.revealjs.AsciidocKmpRevealJsRenderer
import asciidoc.kernel.revealjs.AsciidoctorJRevealJsRenderer
import asciidoc.kernel.revealjs.RevealJsRenderer
import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.MapProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import slider.i18n.RevealRtlResolver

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
@CacheableTask
public abstract class RenderRevealJsTask : DefaultTask() {
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    public abstract val sourceDir: DirectoryProperty

    @get:OutputDirectory
    public abstract val outputDir: DirectoryProperty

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

    @get:OutputDirectory
    public abstract val stampDir: DirectoryProperty

    @TaskAction
    public fun render() {
        val engineId = engine.get().ifBlank { RevealJsRenderSettings.ENGINE_ASCIIDOCTORJ }
        val renderer: RevealJsRenderer =
            if (engineId.equals(RevealJsRenderSettings.ENGINE_ASCIIIDOC_KMP, ignoreCase = true)) {
                AsciidocKmpRevealJsRenderer.withBundledRenderer()
            } else {
                AsciidoctorJRevealJsRenderer.withBundledConverter()
            }
        renderWith(renderer)
    }

    internal fun renderWith(renderer: RevealJsRenderer) {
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
        val run = RevealJsDeckPipeline.render(renderer, sourceRoot, output, settings, resolvedLanguage, stamps)
        run.rendered.forEach { logger.info("Rendered {}", it) }
        run.skipped.forEach { logger.info("Skipped (up to date) {}", it) }
        if (!run.passed) {
            throw GradleException("Reveal.js rendering failed:\n${run.failures.joinToString("\n")}")
        }
    }
}
