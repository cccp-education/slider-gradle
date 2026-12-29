package slider.revealjs

import asciidoc.kernel.AsciiDocSource
import asciidoc.kernel.revealjs.RevealJsOutcome
import asciidoc.kernel.revealjs.RevealJsRenderer
import asciidoc.kernel.revealjs.RevealJsRequest
import contracts.i18n.LanguageCatalog
import org.gradle.api.GradleException
import slider.translation.variant.DeckVariantLayout
import java.io.File

public data class RevealJsDeckRun(
    val rendered: List<String>,
    val failures: List<String>,
    val skipped: List<String> = emptyList(),
) {
    val passed: Boolean get() = failures.isEmpty()
}

/**
 * Per-deck freshness fingerprint: a deck is skipped when its rendered HTML
 * still exists and the recorded stamp matches the deck content plus the global
 * render signature (attributes + language). Changing the signature forces a
 * full re-render; editing one deck re-renders only that deck.
 */
public object RevealJsDeckStamp {
    public fun signature(
        attributes: Map<String, String>,
        language: String,
    ): String =
        sha256(
            attributes.toSortedMap().entries.joinToString("\n") { "${it.key}=${it.value}" } +
                "\nlanguage=$language",
        )

    public fun fingerprint(
        deck: File,
        signature: String,
    ): String = sha256(signature + "\n" + deck.readText())

    public fun stampFile(
        stampDir: File,
        deck: File,
    ): File = File(stampDir, "${deck.name}.sha256")

    public fun isFresh(
        html: File,
        stampFile: File,
        fingerprint: String,
    ): Boolean = html.isFile && stampFile.isFile && stampFile.readText().trim() == fingerprint

    public fun record(
        stampFile: File,
        fingerprint: String,
    ) {
        stampFile.parentFile.mkdirs()
        stampFile.writeText(fingerprint)
    }

    private fun sha256(text: String): String {
        val digest =
            java.security.MessageDigest
                .getInstance("SHA-256")
                .digest(text.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }
}

public object RevealJsDeckPipeline {
    public fun render(
        renderer: RevealJsRenderer,
        sourceRoot: File,
        output: File,
        settings: RevealJsRenderSettings,
        language: String,
        stampDir: File? = null,
    ): RevealJsDeckRun {
        val rendered = mutableListOf<String>()
        val failures = mutableListOf<String>()
        val skipped = mutableListOf<String>()
        val signature = RevealJsDeckStamp.signature(settings.attributes, language)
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
            val htmlName = deck.nameWithoutExtension + ".html"
            val stampFile = stampDir?.let { RevealJsDeckStamp.stampFile(it, deck) }
            val fingerprint = stampDir?.let { RevealJsDeckStamp.fingerprint(deck, signature) }
            if (stampFile != null &&
                fingerprint != null &&
                RevealJsDeckStamp.isFresh(File(output, htmlName), stampFile, fingerprint)
            ) {
                skipped += htmlName
                return@forEach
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
                is RevealJsOutcome.Rendered -> {
                    rendered += outcome.htmlFile.name
                    if (stampFile != null && fingerprint != null) {
                        RevealJsDeckStamp.record(stampFile, fingerprint)
                    }
                }
                is RevealJsOutcome.Degraded -> failures += "${deck.name}: ${outcome.reason}"
            }
        }
        return RevealJsDeckRun(rendered, failures, skipped)
    }
}

public object RevealJsStaticAssets {
    public const val TALARIA_CSS: String = "talaria.css"

    public fun writeTalariaCss(output: File) {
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
    public fun copyCustomThemes(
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
