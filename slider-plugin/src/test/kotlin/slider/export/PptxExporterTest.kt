package slider.export

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.util.zip.ZipFile

class PptxExporterTest {
    @Test
    fun `exports a minimal pptx package with title and slide content`(
        @TempDir dir: File,
    ) {
        val source =
            dir.resolve("demo.adoc").apply {
                writeText(
                    """
                    = Demo Deck

                    == Slide One

                    * Point A
                    * Point B

                    [NOTE.speaker]
                    --
                    Speaker note ignored in v1.
                    --

                    == Slide Two

                    Paragraph <with> & special
                    """.trimIndent(),
                )
            }
        val output = dir.resolve("out/demo.pptx")

        PptxExporter.export(source, output)

        assertThat(output).exists()
        ZipFile(output).use { zip ->
            val names =
                zip
                    .entries()
                    .asSequence()
                    .map { it.name }
                    .toList()
            assertThat(names).contains(
                "[Content_Types].xml",
                "_rels/.rels",
                "ppt/presentation.xml",
                "ppt/_rels/presentation.xml.rels",
                "ppt/slideMasters/slideMaster1.xml",
                "ppt/slideLayouts/slideLayout1.xml",
                "ppt/theme/theme1.xml",
                "ppt/slides/slide1.xml",
                "ppt/slides/slide2.xml",
                "ppt/slides/slide3.xml",
            )
            val presentation = zip.getInputStream(zip.getEntry("ppt/presentation.xml")).readBytes().toString(Charsets.UTF_8)
            assertThat(presentation).contains("r:id=\"rId2\"").contains("r:id=\"rId3\"").contains("r:id=\"rId4\"")
            val slide2 = zip.getInputStream(zip.getEntry("ppt/slides/slide2.xml")).readBytes().toString(Charsets.UTF_8)
            assertThat(slide2).contains("Slide One").contains("Point A").contains("Point B")
            val slide3 = zip.getInputStream(zip.getEntry("ppt/slides/slide3.xml")).readBytes().toString(Charsets.UTF_8)
            assertThat(slide3).contains("Slide Two").contains("Paragraph &lt;with&gt; &amp; special")
            val types = zip.getInputStream(zip.getEntry("[Content_Types].xml")).readBytes().toString(Charsets.UTF_8)
            assertThat(types).contains("/ppt/slides/slide3.xml")
        }
    }

    @Test
    fun `exports a title-only deck when there is no slide`(
        @TempDir dir: File,
    ) {
        val output = dir.resolve("out/title.pptx")

        PptxExporter.exportTitle("Standalone Deck", output)

        ZipFile(output).use { zip ->
            assertThat(zip.getEntry("ppt/slides/slide1.xml")).isNotNull()
            val slide = zip.getInputStream(zip.getEntry("ppt/slides/slide1.xml")).readBytes().toString(Charsets.UTF_8)
            assertThat(slide).contains("Standalone Deck")
        }
    }
}
