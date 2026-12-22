package slider.pipeline

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import java.io.File

class GenerateDeckPipelineSupportTest {
    @Test
    fun `inputs resolve defaults and fallbacks`() {
        val inputs =
            PipelineDeckInputsResolver.resolve(
                subjectProperty = "Kotlin Coroutines",
                languageProperty = "  ",
                ragContext = null,
                explicitName = null,
                explicitEmail = null,
                gitName = null,
                gitEmail = null,
            )
        assertThat(inputs.subject).isEqualTo("Kotlin Coroutines")
        assertThat(inputs.language).isEqualTo("fr")
        assertThat(inputs.authorName).isEqualTo("Unknown")
        assertThat(inputs.authorEmail).isEqualTo("unknown@example.com")
        assertThat(inputs.ragContext).isEmpty()
    }

    @Test
    fun `inputs prefer explicit language author and rag`() {
        val inputs =
            PipelineDeckInputsResolver.resolve(
                subjectProperty = "S",
                languageProperty = "en",
                ragContext = "ctx",
                explicitName = "A",
                explicitEmail = "a@b.c",
                gitName = "G",
                gitEmail = "g@b.c",
            )
        assertThat(inputs.language).isEqualTo("en")
        assertThat(inputs.authorName).isEqualTo("A")
        assertThat(inputs.authorEmail).isEqualTo("a@b.c")
        assertThat(inputs.ragContext).isEqualTo("ctx")
    }

    @Test
    fun `inputs reject a missing subject`() {
        assertThatThrownBy {
            PipelineDeckInputsResolver.resolve(null, "fr", null, null, null, null, null)
        }.isInstanceOf(IllegalStateException::class.java)
            .hasMessageContaining("Missing required property -Psubject")
    }

    @Test
    fun `output paths derive from the slug or an override`() {
        val projectDir = File("/tmp/project")
        assertThat(PipelineDeckPaths.outputFile(projectDir, null, "Kotlin Coroutines", "fr"))
            .isEqualTo(File("/tmp/project/slides/misc/kotlin-coroutines-deck_fr.adoc"))
        assertThat(PipelineDeckPaths.outputFile(projectDir, "custom/out.adoc", "Subject", "en"))
            .isEqualTo(File("/tmp/project/custom/out.adoc"))
    }
}
