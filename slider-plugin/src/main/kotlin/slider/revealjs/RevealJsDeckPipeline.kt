package slider.revealjs

import asciidoc.kernel.AsciiDocSource
import asciidoc.kernel.revealjs.RevealJsOutcome
import asciidoc.kernel.revealjs.RevealJsRenderer
import asciidoc.kernel.revealjs.RevealJsRequest
import contracts.i18n.LanguageCatalog
import org.gradle.api.GradleException
import slider.translation.variant.DeckVariantLayout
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
            val text = deck.readText()
            val variantLanguage = DeckVariantLayout.languageOf(deck.name)
            val rtlFromSource = text.contains(":revealjs_direction: rtl")
            val rtlFromVariant = variantLanguage != null && LanguageCatalog.findByCode(variantLanguage)?.rtl == true
            val attributes =
                if ((rtlFromSource || rtlFromVariant) && !settings.attributes.containsKey(RevealJsAttributeKeys.REVEALJS_RTL)) {
                    settings.attributes + (RevealJsAttributeKeys.REVEALJS_RTL to "true")
                } else {
                    settings.attributes
                }
            val result =
                renderer.render(
                    RevealJsRequest(
                        source =
                            AsciiDocSource(
                                text = text,
                                path = deck.path,
                                baseDir = sourceRoot,
                                attributes = attributes,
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

    /**
     * Copies consumer custom themes (`slides/themes` CSS files) next to the
     * rendered HTML so `:revealjs_customcss: ocean.css` resolves at runtime.
     * The bundled `talaria.css` is never overwritten by a consumer file.
     */
    fun copyCustomThemes(
        themeFiles: Collection<File>,
        output: File,
    ): List<File> =
        themeFiles
            .filter { file -> file.isFile && file.extension.equals("css", ignoreCase = true) && file.name != TALARIA_CSS }
            .sortedBy { it.name }
            .map { css ->
                val target = output.resolve(css.name)
                css.copyTo(target, overwrite = true)
                target
            }
}
