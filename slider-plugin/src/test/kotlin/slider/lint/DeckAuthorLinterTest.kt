package slider.lint

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class DeckAuthorLinterTest {
    @Test
    fun `reports broken include image link xref and duplicate anchors`(
        @TempDir dir: File,
    ) {
        val deck =
            dir.resolve("broken-deck.adoc").apply {
                writeText(
                    """
                    = Broken deck

                    [[dup]]
                    == One

                    [[dup]]
                    == Two

                    include::missing.adoc[]

                    image::missing.png[alt]

                    link:missing.pdf[pdf]

                    xref:missing.adoc#section[xref]

                    <<no_such_anchor>>
                    """.trimIndent(),
                )
            }

        val findings = DeckAuthorLinter.lint(deck, dir)

        assertThat(findings.map { it.code })
            .contains(
                DeckLintCode.BROKEN_INCLUDE,
                DeckLintCode.BROKEN_IMAGE,
                DeckLintCode.BROKEN_LINK,
                DeckLintCode.BROKEN_XREF,
                DeckLintCode.DUPLICATE_ANCHOR,
            )
        assertThat(findings.first { it.code == DeckLintCode.BROKEN_INCLUDE }.message).isEqualTo("missing.adoc")
        assertThat(findings.first { it.code == DeckLintCode.DUPLICATE_ANCHOR }.line).isEqualTo(6)
    }

    @Test
    fun `accepts valid includes images links xrefs and anchors`(
        @TempDir dir: File,
    ) {
        dir.resolve("included.adoc").writeText("[[included-anchor]]\n== Included\n")
        dir.resolve("other.adoc").writeText("[[target]]\n== Target\n")
        dir.resolve("images").mkdirs()
        dir.resolve("images/logo.png").writeText("png")
        val deck =
            dir.resolve("valid-deck.adoc").apply {
                writeText(
                    """
                    = Valid deck
                    :imagesdir: images

                    == First Topic

                    include::included.adoc[]

                    image::logo.png[alt]

                    link:other.adoc[Other]

                    xref:other.adoc#target[Target]

                    <<included-anchor>>

                    <<_first_topic>>
                    """.trimIndent(),
                )
            }

        assertThat(DeckAuthorLinter.lint(deck, dir)).isEmpty()
    }

    @Test
    fun `ignores includes and images inside listing and comment blocks`(
        @TempDir dir: File,
    ) {
        val deck =
            dir.resolve("listing-deck.adoc").apply {
                writeText(
                    """
                    = Listing deck

                    ----
                    include::missing.adoc[]
                    image::missing.png[]
                    ----

                    /////
                    link:missing.pdf[ignored]
                    /////
                    """.trimIndent(),
                )
            }

        assertThat(DeckAuthorLinter.lint(deck, dir)).isEmpty()
    }
}
