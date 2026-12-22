package slider.ai

import org.assertj.core.api.Assertions.assertThat
import org.gradle.testfixtures.ProjectBuilder
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import slider.SliderConfig.yamlMapper
import java.io.File

class RagTaskActionsTest {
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

    @Test
    fun `propose task runWith resolves properties and writes the context`(
        @TempDir dir: File,
    ) {
        val project = ProjectBuilder.builder().withProjectDir(dir).build()
        project.extensions.extraProperties.set("subject", "Kotlin Coroutines")
        project.extensions.extraProperties.set("language", "en")
        project.extensions.extraProperties.set("author.name", "A")
        project.extensions.extraProperties.set("author.email", "a@b.c")
        project.extensions.extraProperties.set("output", "custom/ctx.yml")
        val task = project.tasks.register("propose", ProposeDeckContextTask::class.java).get()

        task.runWith(
            ragLookup = { "chunk" },
            chat = RagChat { _, _ -> validJson },
            projectDir = dir,
        )

        assertThat(File(dir, "custom/ctx.yml")).exists()
    }

    @Test
    fun `generate task runWith reads the context and writes the deck`(
        @TempDir dir: File,
    ) {
        val deck = DeckContextFixture.deck()
        val contextFile = File(dir, "ctx.yml").apply { yamlMapper.writeValue(this, deck) }
        val project = ProjectBuilder.builder().withProjectDir(dir).build()
        project.extensions.extraProperties.set("deck.context", contextFile.absolutePath)
        val task = project.tasks.register("generate", GenerateDeckTask::class.java).get()

        task.runWith(
            ragLookup = { "syntax" },
            chat = RagChat { _, _ -> "= Demo\n\n== Slide\nHello\n" },
            projectDir = dir,
        )

        assertThat(File(dir, "slides/misc/demo-deck.adoc").readText()).contains("Hello")
    }
}
