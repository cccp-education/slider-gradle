package slider.theme

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class ThemeContractTest {
    @Test
    fun `parses theme id and description tags`() {
        val css =
            """
            /* @theme ocean */
            /* @description Deep blue palette for technical decks */
            .reveal { color: #fff; }
            """.trimIndent()
        val spec = ThemeContract.parse(css, "fallback", "ocean.css")
        assertThat(spec).isEqualTo(ThemeSpec("ocean", "Deep blue palette for technical decks", "ocean.css"))
    }

    @Test
    fun `falls back to file name when theme tag is absent`() {
        val spec = ThemeContract.parse(".reveal {}", "custom-theme", "custom-theme.css")
        assertThat(spec.id).isEqualTo("custom-theme")
        assertThat(spec.description).isEmpty()
    }

    @Test
    fun `validates blank whitespace and uppercase ids`() {
        assertThat(ThemeContract.validate(ThemeSpec("", "", "x"))).isNotEmpty()
        assertThat(ThemeContract.validate(ThemeSpec("two words", "", "x"))).isNotEmpty()
        assertThat(ThemeContract.validate(ThemeSpec("Upper", "", "x"))).isNotEmpty()
        assertThat(ThemeContract.validate(ThemeSpec("ocean", "", "x"))).isEmpty()
    }

    @Test
    fun `scans css files sorted by id`(
        @TempDir dir: File,
    ) {
        dir.resolve("paper.css").writeText("/* @theme paper */\n/* @description Light paper */\n")
        dir.resolve("ocean.css").writeText("/* @theme ocean */\n")
        dir.resolve("notes.txt").writeText("ignored")

        val specs = ThemeContract.scan(dir.listFiles().orEmpty().toList())

        assertThat(specs.map { it.id }).containsExactly("ocean", "paper")
        assertThat(specs.first { it.id == "paper" }.description).isEqualTo("Light paper")
    }

    @Test
    fun `report renders deterministic json with escaped values`() {
        val json = ThemeReport.toJson(listOf(ThemeSpec("ocean", "quote \" and \\ slash", "ocean.css")))
        assertThat(json).contains("\"id\": \"ocean\"")
        assertThat(json).contains("\"description\": \"quote \\\" and \\\\ slash\"")
        assertThat(ThemeReport.toJson(emptyList())).isEqualTo("[\n]\n")
    }
}
