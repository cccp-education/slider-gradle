package slider.revealjs

import asciidoc.kernel.AsciiDocSource
import asciidoc.kernel.revealjs.RevealJsOutcome
import asciidoc.kernel.revealjs.RevealJsRenderer
import asciidoc.kernel.revealjs.RevealJsRequest
import org.gradle.api.GradleException
import java.io.File

data class RevealJsDeckRun(
    val rendered: List<String>,
    val failures: List<String>,
) {
    val passed: Boolean get() = failures.isEmpty()
}

object RevealJsDeckPipeline {
    fun render(
        renderer: RevealJsRenderer,
        sourceRoot: File,
        output: File,
        settings: RevealJsRenderSettings,
        language: String,
    ): RevealJsDeckRun {
        val rendered = mutableListOf<String>()
        val failures = mutableListOf<String>()
        val decks =
            sourceRoot
                .listFiles { file -> file.isFile && file.extension == "adoc" }
                .orEmpty()
                .sortedBy { it.name }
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
                        language = language,
                    ),
                )
            when (val outcome = result.outcome) {
                is RevealJsOutcome.Rendered -> rendered += outcome.htmlFile.name
                is RevealJsOutcome.Degraded -> failures += "${deck.name}: ${outcome.reason}"
            }
        }
        return RevealJsDeckRun(rendered, failures)
    }
}

object RevealJsStaticAssets {
    const val TALARIA_CSS: String = "talaria.css"

    fun writeTalariaCss(output: File) {
        val resource =
            RevealJsStaticAssets::class.java.getResourceAsStream("/revealjs/theme/talaria.css")
                ?: throw GradleException(
                    "Bundled stylesheet /revealjs/theme/talaria.css is missing from the plugin classpath",
                )
        resource.use { input ->
            output.resolve(TALARIA_CSS).outputStream().use { stream -> input.copyTo(stream) }
        }
    }
}
