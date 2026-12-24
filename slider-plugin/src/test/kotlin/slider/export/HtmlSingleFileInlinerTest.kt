package slider.export

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.util.zip.ZipFile

class HtmlSingleFileInlinerTest {
    @Test
    fun `inlines local css js css url assets and images while preserving external urls`(
        @TempDir dir: File,
    ) {
        val root = dir.resolve("deck").apply { mkdirs() }
        root.resolve("assets").mkdirs()
        root.resolve("assets/style.css").writeText("body { background: url(bg.png); }")
        root.resolve("assets/bg.png").writeBytes(byteArrayOf(1, 2, 3))
        root.resolve("assets/app.js").writeText("console.log('ok');")
        root.resolve("assets/logo.png").writeBytes(byteArrayOf(4, 5, 6))
        val html =
            root.resolve("deck.html").apply {
                writeText(
                    """
                    <html><head>
                    <link rel="stylesheet" href="assets/style.css">
                    <link rel="icon" href="favicon.ico">
                    </head><body>
                    <img src="assets/logo.png" alt="logo">
                    <img src="https://example.com/x.png" alt="external">
                    <script src="assets/app.js"></script>
                    </body></html>
                    """.trimIndent(),
                )
            }

        val result = HtmlSingleFileInliner.inline(html, root)

        assertThat(result)
            .contains("<style>body { background: url(\"data:image/png;base64,")
            .contains("console.log('ok');")
            .contains("src=\"data:image/png;base64,")
            .contains("src=\"https://example.com/x.png\"")
            .contains("href=\"favicon.ico\"")
            .doesNotContain("assets/style.css")
            .doesNotContain("assets/app.js")
            .doesNotContain("assets/logo.png")
    }

    @Test
    fun `packages png slides into a deterministic zip`(
        @TempDir dir: File,
    ) {
        val pngDir = dir.resolve("png").apply { mkdirs() }
        pngDir.resolve("slide-002.png").writeText("two")
        pngDir.resolve("slide-001.png").writeText("one")
        val zip = dir.resolve("zip/deck.zip")

        DeckPngZip.zip(pngDir, zip)

        ZipFile(zip).use { file ->
            val names =
                file
                    .entries()
                    .asSequence()
                    .map { it.name }
                    .toList()
            assertThat(names).containsExactly("slide-001.png", "slide-002.png")
        }
        assertThat(DeckPngZip.zip(pngDir, dir.resolve("zip/deck2.zip")).readBytes())
            .isEqualTo(zip.readBytes())
    }
}
