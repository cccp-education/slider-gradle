package slider.revealjs

import asciidoc.kernel.revealjs.RevealJsCapabilities
import asciidoc.kernel.revealjs.RevealJsOption
import asciidoc.kernel.revealjs.RevealJsOptions

/**
 * Pure translation of the slider rendering attributes into the neutral
 * Reveal.js contract plus the residual AsciiDoc attributes.
 *
 * The defaults reproduce the previous `asciidoctor-gradle` behaviour: the
 * options that were never set on the old task keep the `asciidoctor-revealjs`
 * gem defaults (viewport 960x700, controls bottom-right, fragment-in-URL off).
 */
data class RevealJsRenderSettings(
    val options: RevealJsOptions,
    val attributes: Map<String, String>,
) {
    companion object {
        fun from(
            attributes: Map<String, String>,
            rightToLeft: Boolean,
            buildGradleFile: String,
            engine: String = ENGINE_ASCIIDOCTORJ,
        ): RevealJsRenderSettings {
            val kmp = engine.equals(ENGINE_ASCIIIDOC_KMP, ignoreCase = true)
            val capabilities =
                if (kmp) {
                    RevealJsCapabilities(
                        syntaxHighlighting = false,
                        toc = false,
                        icons = false,
                        docInfo = false,
                    )
                } else {
                    RevealJsCapabilities.ALL
                }
            return from(attributes, rightToLeft, buildGradleFile, capabilities)
        }

        /**
         * Builds the render settings from the capabilities declared by the
         * selected renderer (`RevealJsRenderer.capabilities`): an option the
         * engine cannot prove is blanked instead of passed silently.
         */
        fun from(
            attributes: Map<String, String>,
            rightToLeft: Boolean,
            buildGradleFile: String,
            capabilities: RevealJsCapabilities,
        ): RevealJsRenderSettings {
            val options =
                RevealJsOptions(
                    theme = attributes[RevealJsAttributeKeys.REVEALJS_THEME] ?: "black",
                    transition = attributes[RevealJsAttributeKeys.REVEALJS_TRANSITION] ?: "slide",
                    slideNumber = attributes[RevealJsAttributeKeys.REVEALJS_SLIDENUMBER] ?: "false",
                    width = 960,
                    height = 700,
                    controls = true,
                    controlsLayout = "bottom-right",
                    history = attributes[RevealJsAttributeKeys.REVEALJS_HISTORY]?.toBooleanStrictOrNull() ?: false,
                    fragmentInURL = false,
                    customCss = attributes[RevealJsAttributeKeys.REVEALJS_CUSTOMCSS],
                    imagesDir = attributes[RevealJsAttributeKeys.IMAGEDIR] ?: "./images",
                    syntaxHighlighter =
                        if (capabilities.supports(RevealJsOption.SYNTAX_HIGHLIGHTING)) {
                            attributes[RevealJsAttributeKeys.SOURCE_HIGHLIGHTER] ?: "coderay"
                        } else {
                            ""
                        },
                    toc =
                        if (capabilities.supports(RevealJsOption.TOC)) {
                            attributes[RevealJsAttributeKeys.TOC] ?: ""
                        } else {
                            ""
                        },
                    icons =
                        if (capabilities.supports(RevealJsOption.ICONS)) {
                            attributes[RevealJsAttributeKeys.ICONS] ?: ""
                        } else {
                            ""
                        },
                    docInfo =
                        if (capabilities.supports(RevealJsOption.DOC_INFO)) {
                            attributes[RevealJsAttributeKeys.DOCINFO] ?: ""
                        } else {
                            ""
                        },
                )
            val residual = attributes.toMutableMap()
            residual.remove(RevealJsAttributeKeys.REVEALJS_CUSTOMCSS)
            residual[RevealJsAttributeKeys.BUILD_GRADLE] = buildGradleFile
            if (rightToLeft) {
                residual[RevealJsAttributeKeys.REVEALJS_RTL] = "true"
            }
            return RevealJsRenderSettings(options = options, attributes = residual)
        }

        const val ENGINE_ASCIIDOCTORJ: String = "asciidoctorj"
        const val ENGINE_ASCIIIDOC_KMP: String = "kmp"
    }
}
