package slider.revealjs

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class SlideMetadataRichTest {
    @Test
    fun `scanner walks recursively and parses rich header metadata`(
        @TempDir dir: File,
    ) {
        dir.resolve("demo.adoc").writeText(
            """
            = Demo Deck
            :description: A short summary
            :lang: fr
            :tags: gradle, slides; kotlin
            :date: 2026-12-24
            :thumbnail: images/demo-cover.png

            == Slide
            """.trimIndent(),
        )
        dir.resolve("sub").mkdirs()
        dir.resolve("sub/nested.adoc").writeText("= Nested Deck\n")
        dir.resolve("_partial.adoc").writeText("include fragment\n")
        dir.resolve("sub/_fragment.adoc").writeText("include fragment\n")
        dir.resolve("ignore.txt").writeText("ignored")

        val metas = SlideMetadataScanner.scan(dir)

        assertThat(metas.map { it.name }).containsExactly("demo", "sub/nested")
        val demo = metas.first { it.name == "demo" }
        assertThat(demo.title).isEqualTo("Demo Deck")
        assertThat(demo.description).isEqualTo("A short summary")
        assertThat(demo.language).isEqualTo("fr")
        assertThat(demo.tags).containsExactly("gradle", "slides", "kotlin")
        assertThat(demo.date).isEqualTo("2026-12-24")
        assertThat(demo.thumbnail).isEqualTo("images/demo-cover.png")
        val nested = metas.first { it.name == "sub/nested" }
        assertThat(nested.filename).isEqualTo("sub/nested.html")
        assertThat(nested.title).isEqualTo("Nested Deck")
    }

    @Test
    fun `scanner falls back to a conventional thumbnail image`(
        @TempDir dir: File,
    ) {
        dir.resolve("cover.adoc").writeText("= Cover\n")
        dir.resolve("images").mkdirs()
        dir.resolve("images/cover.png").writeBytes(byteArrayOf(1, 2, 3))

        val meta = SlideMetadataScanner.scan(dir).single()

        assertThat(meta.thumbnail).isEqualTo("images/cover.png")
        assertThat(meta.language).isEmpty()
    }

    @Test
    fun `serializer includes optional metadata while keeping minimal objects unchanged`() {
        val minimal = DashboardJsonSerializer.serialize(listOf(SlideMetadata("intro", "intro.html")))
        assertThat(minimal).contains("""{"name": "intro", "filename": "intro.html"}""").doesNotContain("title")

        val rich =
            DashboardJsonSerializer.serialize(
                listOf(
                    SlideMetadata(
                        name = "demo",
                        filename = "demo.html",
                        title = "Demo \"Deck\"",
                        description = "Line1\nLine2",
                        language = "fr",
                        date = "2026-12-24",
                        tags = listOf("a", "b"),
                        thumbnail = "images/demo.png",
                    ),
                ),
            )
        assertThat(rich)
            .contains("\"title\": \"Demo \\\"Deck\\\"\"")
            .contains("\"description\": \"Line1\\nLine2\"")
            .contains("\"language\": \"fr\"")
            .contains("\"date\": \"2026-12-24\"")
            .contains("\"tags\": [\"a\", \"b\"]")
            .contains("\"thumbnail\": \"images/demo.png\"")
    }

    @Test
    fun `dashboard cards render rich metadata and search text`() {
        val html =
            DashboardHtmlRenderer.render(
                listOf(
                    SlideMetadata(
                        name = "demo",
                        filename = "demo.html",
                        title = "Demo <Deck>",
                        description = "Summary & more",
                        language = "fr",
                        date = "2026-12-24",
                        tags = listOf("gradle", "slides"),
                        thumbnail = "images/demo.png",
                    ),
                ),
            )

        assertThat(html)
            .contains("src=\"images/demo.png\"")
            .contains("Demo &lt;Deck&gt;")
            .contains("Summary &amp; more")
            .contains("card-tag")
            .contains("gradle")
            .contains("slides")
            .contains("data-search=\"demo demo &lt;deck&gt; summary &amp; more gradle slides\"")
            .contains("data-language=\"fr\"")
            .contains("data-base=\"demo\"")
            .contains("id=\"lang-filter\"")
            .contains("<option value=\"fr\">fr</option>")
            .contains("id=\"sort-select\"")
            .contains("value=\"title\"")
            .contains("value=\"date\"")
            .contains("value=\"language\"")
            .contains("applyFilters")
            .contains("applySort")
    }

    @Test
    fun `scanner derives language from variant filename when no attribute exists`(
        @TempDir dir: File,
    ) {
        dir.resolve("talk_en-deck.adoc").writeText("= Talk\n")
        dir.resolve("talk_fr-deck.adoc").writeText("= Talk FR\n")

        val metas = SlideMetadataScanner.scan(dir)
        assertThat(metas.associate { it.name to it.language })
            .containsEntry("talk_en-deck", "en")
            .containsEntry("talk_fr-deck", "fr")
        val variants =
            HubDeckGrouper
                .group(metas)
                .single()
                .variants
                .map { it.name }
        assertThat(variants).containsExactly("talk_en-deck", "talk_fr-deck")
    }
}
