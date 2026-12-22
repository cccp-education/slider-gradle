package slider.ai

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.gradle.testfixtures.ProjectBuilder
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class AiTasksSupportTest {
    private val validJson =
        """
        {
          "subject": "Kotlin Coroutines",
          "audience": "developers",
          "duration": 60,
          "languageCode": "fr",
          "outputFile": "kotlin-coroutines-deck_fr.adoc",
          "author": { "name": "cheroliv", "email": "cheroliv@example.com" }
        }
        """.trimIndent()

    @Test
    fun `context parser accepts plain and fenced json`() {
        assertThat(DeckContextParser.parseJson(validJson).subject).isEqualTo("Kotlin Coroutines")
        val fenced = "```json\n$validJson\n```"
        assertThat(DeckContextParser.parseJson(fenced).outputFile).isEqualTo("kotlin-coroutines-deck_fr.adoc")
    }

    @Test
    fun `context parser reports the raw response on invalid json`() {
        assertThatThrownBy { DeckContextParser.parseJson("not-json") }
            .isInstanceOf(IllegalStateException::class.java)
            .hasMessageContaining("LLM returned invalid JSON for DeckContext")
            .hasMessageContaining("not-json")
    }

    @Test
    fun `context parser reads a yaml file and rejects missing files`(
        @TempDir tempDir: File,
    ) {
        val file = File(tempDir, "ctx.yml")
        file.writeText(validJson)
        assertThat(DeckContextParser.parseYamlFile(file).languageCode).isEqualTo("fr")
        assertThatThrownBy { DeckContextParser.parseYamlFile(File(tempDir, "missing.yml")) }
            .isInstanceOf(IllegalArgumentException::class.java)
            .hasMessageContaining("Deck context file not found")
    }

    @Test
    fun `author resolver prefers explicit then git then fallbacks`() {
        assertThat(AuthorResolver.resolve("A", "a@b.c", "G", "g@b.c")).isEqualTo("A" to "a@b.c")
        assertThat(AuthorResolver.resolve(null, null, "G", "g@b.c")).isEqualTo("G" to "g@b.c")
        assertThat(AuthorResolver.resolve(null, null, null, null))
            .isEqualTo(AuthorResolver.UNKNOWN_NAME to AuthorResolver.UNKNOWN_EMAIL)
    }

    @Test
    fun `pgvector spec builds container env and resolves host port`() {
        assertThat(PgVectorSpec.environment("db", "user", "pwd"))
            .containsExactly("POSTGRES_DB=db", "POSTGRES_USER=user", "POSTGRES_PASSWORD=pwd")
        assertThat(PgVectorSpec.resolveHostPort("55432", "cid")).isEqualTo(55432)
        assertThatThrownBy { PgVectorSpec.resolveHostPort(null, "cid") }
            .isInstanceOf(IllegalStateException::class.java)
            .hasMessageContaining("Could not resolve mapped port for container cid")
    }

    @Test
    fun `rag jdbc properties disable ssl and restore previous values`() {
        System.setProperty(RagJdbcProperties.SSL, "original")
        try {
            val seen =
                RagJdbcProperties.withSslDisabled {
                    System.getProperty(RagJdbcProperties.SSL) to System.getProperty(RagJdbcProperties.SSL_MODE)
                }
            assertThat(seen).isEqualTo("false" to "disable")
            assertThat(System.getProperty(RagJdbcProperties.SSL)).isEqualTo("original")
            assertThat(System.getProperty(RagJdbcProperties.SSL_MODE)).isNull()
        } finally {
            System.clearProperty(RagJdbcProperties.SSL)
            System.clearProperty(RagJdbcProperties.SSL_MODE)
        }
    }

    @Test
    fun `ai provider property and ollama model builder are available on a project`() {
        val project = ProjectBuilder.builder().build()
        project.extensions.extraProperties.set("ai.provider", " Gemini ")
        val provider = with(AssistantManager) { project.aiProvider }
        assertThat(provider).isEqualTo("gemini")
        val model = with(AssistantManager) { project.createOllamaChatModel("test-model") }
        assertThat(model).isNotNull()
        assertThat(AssistantManager.localModels).anyMatch { it.first == "smollm:135m" }
    }
}
