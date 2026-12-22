package slider.revealjs

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class DeckContentBudgetTest {
    @Test
    fun `small deck fits the budget`() {
        val source =
            """
            = Demo
            :revealjs_theme: sky

            == Slide one
            * Point A
            * Point B

            [NOTE.speaker]
            --
            Long note that is not displayed on the slide.
            --

            == Slide two
            [source,bash]
            ----
            ./gradlew bake
            ----
            """.trimIndent()
        assertThat(DeckContentBudget.audit(source)).isEmpty()
    }

    @Test
    fun `code line longer than the budget is flagged`() {
        val longLine = "x".repeat(DeckContentBudget.MAX_CODE_LINE_LENGTH + 5)
        val source = "= Demo\n\n== Slide\n----\n$longLine\n----\n"
        val findings = DeckContentBudget.audit(source)
        assertThat(findings.map { it.code }).containsExactly(DeckRenderFindingCode.CODE_LINE_TOO_LONG)
        assertThat(findings.first().message).contains("Slide")
    }

    @Test
    fun `tall code block is flagged once`() {
        val code = (1..DeckContentBudget.MAX_CODE_LINES_PER_BLOCK + 1).joinToString("\n") { "line $it" }
        val source = "= Demo\n\n== Slide\n----\n$code\n----\n"
        assertThat(DeckContentBudget.audit(source).map { it.code })
            .containsExactly(DeckRenderFindingCode.CODE_BLOCK_TOO_TALL)
    }

    @Test
    fun `dense slide is flagged and speaker notes are ignored`() {
        val bullets = (1..DeckContentBudget.MAX_VISIBLE_LINES_PER_SLIDE + 1).joinToString("\n") { "* item $it" }
        val dense = "= Demo\n\n== Dense\n$bullets\n"
        assertThat(DeckContentBudget.audit(dense).map { it.code })
            .containsExactly(DeckRenderFindingCode.SLIDE_CONTENT_TOO_DENSE)

        val notesOnly =
            "= Demo\n\n== Notes\n" +
                "[NOTE.speaker]\n--\n" +
                (1..40).joinToString("\n") { "note line $it" } +
                "\n--\n"
        assertThat(DeckContentBudget.audit(notesOnly)).isEmpty()
    }

    @Test
    fun `slides are evaluated independently`() {
        val dense = (1..DeckContentBudget.MAX_VISIBLE_LINES_PER_SLIDE + 1).joinToString("\n") { "* item $it" }
        val source = "= Demo\n\n== Dense\n$dense\n\n== Light\n* one\n"
        val findings = DeckContentBudget.audit(source)
        assertThat(findings).hasSize(1)
        assertThat(findings.first().message).contains("Dense")
    }
}
