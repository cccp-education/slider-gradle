package slider.pipeline

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.gradle.testfixtures.ProjectBuilder
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class PipelineTaskExecuteTest {
    private val validJson =
        """
        {
          "subject": "Demo",
          "audience": "developers",
          "duration": 30,
          "languageCode": "fr",
          "outputFile": "demo-deck.adoc",
          "author": { "name": "A", "email": "a@b.c" }
        }
        """.trimIndent()

    private class FakeDeckLlm(
        private val proposed: String,
    ) : DeckLlm {
        override fun propose(prompt: String): String = proposed

        override fun generate(prompt: String): String = "= Demo\n\n== Slide\nHello\n"
    }

    @Test
    fun `execute runs the graph and writes the deck`(
        @TempDir dir: File,
    ) {
        val project = ProjectBuilder.builder().withProjectDir(dir).build()
        val task = project.tasks.register("pipeline", GenerateDeckPipelineTask::class.java).get()
        val inputs = PipelineDeckInputs("Kotlin Coroutines", "fr", "A", "a@b.c", "")

        val output = task.execute(inputs, FakeDeckLlm(validJson), dir, null)

        assertThat(output).isEqualTo(File(dir, "slides/misc/kotlin-coroutines-deck_fr.adoc"))
        assertThat(output.readText()).contains("Hello")
    }

    @Test
    fun `execute fails when the pipeline fails`(
        @TempDir dir: File,
    ) {
        val project = ProjectBuilder.builder().withProjectDir(dir).build()
        val task = project.tasks.register("pipeline", GenerateDeckPipelineTask::class.java).get()
        val inputs = PipelineDeckInputs("Demo", "fr", "A", "a@b.c", "")

        assertThatThrownBy { task.execute(inputs, FakeDeckLlm("not-json"), dir, "out.adoc") }
            .isInstanceOf(IllegalStateException::class.java)
            .hasMessageContaining("generateDeckPipeline failed")
    }

    @Test
    fun `execute honours an output override`(
        @TempDir dir: File,
    ) {
        val project = ProjectBuilder.builder().withProjectDir(dir).build()
        val task = project.tasks.register("pipeline", GenerateDeckPipelineTask::class.java).get()
        val inputs = PipelineDeckInputs("Demo", "en", "A", "a@b.c", "rag")

        val output = task.execute(inputs, FakeDeckLlm(validJson), dir, "custom/out.adoc")

        assertThat(output).isEqualTo(File(dir, "custom/out.adoc"))
    }
}
