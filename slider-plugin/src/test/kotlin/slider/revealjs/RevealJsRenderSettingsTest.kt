package slider.revealjs

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class RevealJsRenderSettingsTest {
    private val defaults = RevealJsAttributesSpec.DEFAULT.attributes

    @Test
    fun `the default attributes reproduce the previous rendering`() {
        val settings = RevealJsRenderSettings.from(defaults, rightToLeft = false, buildGradleFile = "/tmp/build.gradle.kts")

        assertEquals("black", settings.options.theme)
        assertEquals("slide", settings.options.transition)
        assertEquals("true", settings.options.slideNumber)
        assertEquals(960, settings.options.width)
        assertEquals(700, settings.options.height)
        assertEquals(true, settings.options.history)
        assertEquals("talaria.css", settings.options.customCss)
        assertEquals("./images", settings.options.imagesDir)
        assertEquals("coderay", settings.options.syntaxHighlighter)
        assertEquals("left", settings.options.toc)
        assertEquals("font", settings.options.icons)
        assertEquals("shared", settings.options.docInfo)
    }

    @Test
    fun `the residual attributes keep the document level keys and add the build path`() {
        val attributes = defaults + mapOf(RevealJsAttributeKeys.ENDPOINT_URL to "https://github.com/pages-content/slides/")
        val settings = RevealJsRenderSettings.from(attributes, rightToLeft = false, buildGradleFile = "/tmp/build.gradle.kts")

        assertEquals("/tmp/build.gradle.kts", settings.attributes[RevealJsAttributeKeys.BUILD_GRADLE])
        assertEquals("style", settings.attributes[RevealJsAttributeKeys.CODERAY_CSS])
        assertEquals("", settings.attributes[RevealJsAttributeKeys.SETANCHORS])
        assertEquals("slide-", settings.attributes[RevealJsAttributeKeys.IDPREFIX])
        assertEquals("-", settings.attributes[RevealJsAttributeKeys.IDSEPARATOR])
        assertEquals("https://github.com/pages-content/slides/", settings.attributes[RevealJsAttributeKeys.ENDPOINT_URL])
        assertFalse(settings.attributes.containsKey(RevealJsAttributeKeys.REVEALJS_CUSTOMCSS))
    }

    @Test
    fun `right to left adds the revealjs rtl attribute`() {
        val settings = RevealJsRenderSettings.from(defaults, rightToLeft = true, buildGradleFile = "/tmp/build.gradle.kts")

        assertEquals("true", settings.attributes[RevealJsAttributeKeys.REVEALJS_RTL])
    }

    @Test
    fun `left to right omits the revealjs rtl attribute`() {
        val settings = RevealJsRenderSettings.from(defaults, rightToLeft = false, buildGradleFile = "/tmp/build.gradle.kts")

        assertFalse(settings.attributes.containsKey(RevealJsAttributeKeys.REVEALJS_RTL))
    }

    @Test
    fun `explicit attributes override the defaults`() {
        val settings =
            RevealJsRenderSettings.from(
                defaults + mapOf(RevealJsAttributeKeys.REVEALJS_THEME to "sky"),
                rightToLeft = false,
                buildGradleFile = "/tmp/build.gradle.kts",
            )

        assertEquals("sky", settings.options.theme)
        assertEquals("slide", settings.options.transition)
    }

    @Test
    fun `the kmp engine blanks the option surface it does not support`() {
        val settings =
            RevealJsRenderSettings.from(
                defaults,
                rightToLeft = false,
                buildGradleFile = "/tmp/build.gradle.kts",
                engine = RevealJsRenderSettings.ENGINE_ASCIIIDOC_KMP,
            )

        assertEquals("", settings.options.syntaxHighlighter)
        assertEquals("", settings.options.toc)
        assertEquals("", settings.options.icons)
        assertEquals("", settings.options.docInfo)
        assertEquals("black", settings.options.theme)
        assertEquals("./images", settings.options.imagesDir)
    }

    @Test
    fun `an explicit capability snapshot blanks unsupported options`() {
        val capabilities =
            asciidoc.kernel.revealjs.RevealJsCapabilities(
                syntaxHighlighting = false,
                toc = false,
                icons = false,
                docInfo = false,
            )
        val settings =
            RevealJsRenderSettings.from(
                defaults,
                rightToLeft = false,
                buildGradleFile = "/tmp/build.gradle.kts",
                capabilities = capabilities,
            )

        assertEquals("", settings.options.syntaxHighlighter)
        assertEquals("", settings.options.toc)
        assertEquals("", settings.options.icons)
        assertEquals("", settings.options.docInfo)
        assertEquals("", settings.options.icons)
        assertEquals("sky", settings.options.theme)
        assertEquals("talaria.css", settings.options.customCss)
    }

    @Test
    fun `missing optional attributes fall back to the gem defaults`() {
        val settings = RevealJsRenderSettings.from(emptyMap(), rightToLeft = false, buildGradleFile = "/tmp/build.gradle.kts")

        assertEquals("black", settings.options.theme)
        assertEquals("false", settings.options.slideNumber)
        assertEquals(false, settings.options.history)
        assertEquals(null, settings.options.customCss)
        assertEquals("./images", settings.options.imagesDir)
        assertEquals("", settings.options.toc)
        assertEquals("", settings.options.icons)
        assertEquals("", settings.options.docInfo)
        assertTrue(settings.attributes.containsKey(RevealJsAttributeKeys.BUILD_GRADLE))
    }
}
