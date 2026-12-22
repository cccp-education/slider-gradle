package slider.revealjs

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class DeckContentBudgetTest {
    @Test
    fun `budgets are derived from the rendered geometry`() {
        assertThat(DeckContentBudget.AVAILABLE_CONTENT_PX).isBetween(500.0, 600.0)
        assertThat(DeckContentBudget.MAX_CODE_LINES_PER_BLOCK).isBetween(14, 18)
        assertThat(DeckContentBudget.CODE_LINE_PX).isLessThan(DeckContentBudget.TEXT_LINE_PX)
    }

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
        assertThat(findings.map { it.code }).contains(DeckRenderFindingCode.CODE_LINE_TOO_LONG)
        assertThat(findings.first().message).contains("Slide")
    }

    @Test
    fun `tall code block is flagged beyond the geometric maximum`() {
        val code = (1..DeckContentBudget.MAX_CODE_LINES_PER_BLOCK + 1).joinToString("\n") { "line $it" }
        val source = "= Demo\n\n== Slide\n----\n$code\n----\n"
        assertThat(DeckContentBudget.audit(source).map { it.code })
            .contains(DeckRenderFindingCode.CODE_BLOCK_TOO_TALL)
    }

    @Test
    fun `code block at the geometric maximum still fits`() {
        val code = (1..DeckContentBudget.MAX_CODE_LINES_PER_BLOCK).joinToString("\n") { "line $it" }
        val source = "= Demo\n\n== Slide\n----\n$code\n----\n"
        assertThat(DeckContentBudget.audit(source)).isEmpty()
    }

    @Test
    fun `dense slide is flagged and speaker notes are ignored`() {
        val bullets = (1..9).joinToString("\n") { "* item $it" }
        val dense = "= Demo\n\n== Dense\n$bullets\n"
        assertThat(DeckContentBudget.audit(dense).map { it.code })
            .containsExactly(DeckRenderFindingCode.SLIDE_CONTENT_TOO_DENSE)

        val notesOnly =
            "= Demo\n\n== Notes\n" +
                "[NOTE.speaker]\n--\n" +
                (1..40).joinToString("\n") { "note line $it" } +
                "\n--\n"
        assertThat(DeckContentBudget.audit(notesOnly)).isEmpty()

        val pageNotes =
            "= Demo\n\n== Page notes\n[.notes]\n--\n" +
                (1..40).joinToString("\n") { "page note line $it" } +
                "\n--\n"
        assertThat(DeckContentBudget.audit(pageNotes)).isEmpty()

        val equalsBlockNote =
            "= Demo\n\n== Eq notes\n[NOTE.speaker]\n====\n" +
                (1..40).joinToString("\n") { "note line $it" } +
                "\n====\n"
        assertThat(DeckContentBudget.audit(equalsBlockNote)).isEmpty()

        val oneParagraphNote =
            "= Demo\n\n== Para note\n[NOTE.speaker]\n" +
                "A single paragraph note that spans\nseveral source lines without delimiter.\n\n* visible item\n"
        assertThat(DeckContentBudget.audit(oneParagraphNote)).isEmpty()
    }

    @Test
    fun `weighted mix of code and prose respects the frame`() {
        val code = (1..10).joinToString("\n") { "line $it" }
        val prose = (1..5).joinToString("\n") { "* item $it" }
        val mixed = "= Demo\n\n== Mixed\n----\n$code\n----\n$prose\n"
        assertThat(DeckContentBudget.audit(mixed).map { it.code })
            .contains(DeckRenderFindingCode.SLIDE_CONTENT_TOO_DENSE)
    }

    @Test
    fun `long prose lines are counted with wrapping`() {
        val longBullet = "* " + "word ".repeat(20)
        val source = "= Demo\n\n== Wrapping\n" + (1..3).joinToString("\n") { longBullet }
        assertThat(DeckContentBudget.audit(source).map { it.code })
            .contains(DeckRenderFindingCode.SLIDE_CONTENT_TOO_DENSE)
    }

    @Test
    fun `slides are evaluated independently`() {
        val dense = (1..9).joinToString("\n") { "* item $it" }
        val source = "= Demo\n\n== Dense\n$dense\n\n== Light\n* one\n"
        val findings = DeckContentBudget.audit(source)
        assertThat(findings).hasSize(1)
        assertThat(findings.first().message).contains("Dense")
    }

    @Test
    fun `nested vertical slide headings start a new frame`() {
        val dense = (1..9).joinToString("\n") { "* item $it" }
        val source = "= Demo\n\n== Section\n$dense\n\n=== Vertical A\n* one\n\n=== Vertical B\n* two\n"
        val findings = DeckContentBudget.audit(source)
        assertThat(findings).hasSize(1)
        assertThat(findings.first().message).contains("Section")
    }
}
