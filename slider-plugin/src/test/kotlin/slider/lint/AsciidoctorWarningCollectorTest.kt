package slider.lint

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class AsciidoctorWarningCollectorTest {
    @Test
    fun `promotes missing include warning and tolerates a clean deck`(
        @TempDir dir: File,
    ) {
        val broken =
            dir.resolve("broken.adoc").apply {
                writeText("= Broken\n\ninclude::missing.adoc[]\n")
            }
        val clean =
            dir.resolve("clean.adoc").apply {
                writeText("= Clean\n\n== Slide\n\nHello.\n")
            }

        val brokenFindings = AsciidoctorWarningCollector.collect(broken, dir)
        val cleanFindings = AsciidoctorWarningCollector.collect(clean, dir)

        assertThat(brokenFindings.map { it.code }).contains(DeckLintCode.ASCIIDOCTOR_WARNING)
        assertThat(brokenFindings.joinToString(" ") { it.message }).contains("missing.adoc")
        assertThat(cleanFindings).isEmpty()
    }
}
