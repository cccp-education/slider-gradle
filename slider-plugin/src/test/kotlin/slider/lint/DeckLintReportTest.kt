package slider.lint

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class DeckLintReportTest {
    @Test
    fun `empty report serializes to an empty findings array`() {
        assertThat(DeckLintReport(emptyList()).toJson()).isEqualTo("{\"findingCount\":0,\"findings\":[]}")
    }

    @Test
    fun `findings serialize with line null and escaped strings`() {
        val report =
            DeckLintReport(
                listOf(
                    DeckLintFinding(DeckLintCode.BROKEN_IMAGE, "deck.adoc", 5, "missing \"img\"\nline\\tail"),
                    DeckLintFinding(DeckLintCode.CONTRAST, "Slide A", null, "ratio 2.0 < 4.5"),
                ),
            )

        assertThat(report.toJson()).isEqualTo(
            "{\"findingCount\":2,\"findings\":[" +
                "{\"code\":\"BROKEN_IMAGE\",\"deck\":\"deck.adoc\",\"line\":5," +
                "\"message\":\"missing \\\"img\\\"\\nline\\\\tail\"}," +
                "{\"code\":\"CONTRAST\",\"deck\":\"Slide A\",\"line\":null,\"message\":\"ratio 2.0 < 4.5\"}]}",
        )
    }
}
