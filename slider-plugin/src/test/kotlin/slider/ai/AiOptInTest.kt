package slider.ai

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.gradle.api.GradleException
import org.gradle.testfixtures.ProjectBuilder
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import slider.extension.SliderExtension
import java.io.File

class AiOptInTest {
    @Test
    fun `ai is disabled by default and enabled by property dsl or explicit mock overrides`(
        @TempDir dir: File,
    ) {
        val project = ProjectBuilder.builder().withProjectDir(dir).build()
        assertThat(AiOptIn.enabled(project)).isFalse()
        assertThatThrownBy { AiOptIn.requireEnabled(project, "reindexRag") }
            .isInstanceOf(GradleException::class.java)
            .hasMessageContaining("reindexRag")
            .hasMessageContaining("slider.ai")
            .hasMessageContaining("opt-in")

        val dslProject = ProjectBuilder.builder().withProjectDir(dir).build()
        val ext = dslProject.extensions.create("slider", SliderExtension::class.java)
        ext.ai.enabled.set(true)
        assertThat(AiOptIn.enabled(dslProject)).isTrue()

        val propProject = ProjectBuilder.builder().withProjectDir(dir).build()
        propProject.extensions.extraProperties.set(AiOptIn.PROPERTY, "true")
        assertThat(AiOptIn.enabled(propProject)).isTrue()

        val mockProject = ProjectBuilder.builder().withProjectDir(dir).build()
        mockProject.extensions.extraProperties.set("ollama.baseUrl", "http://localhost:1")
        assertThat(AiOptIn.enabled(mockProject)).isTrue()
    }

    @Test
    fun `provider resolves from cli then dsl then default`(
        @TempDir dir: File,
    ) {
        val project = ProjectBuilder.builder().withProjectDir(dir).build()
        assertThat(AiOptIn.resolveProvider(project)).isEqualTo("ollama")

        val ext = project.extensions.create("slider", SliderExtension::class.java)
        ext.ai.provider.set("Gemini")
        assertThat(AiOptIn.resolveProvider(project)).isEqualTo("gemini")

        project.extensions.extraProperties.set(AiOptIn.PROVIDER_PROPERTY, "mistral")
        assertThat(AiOptIn.resolveProvider(project)).isEqualTo("mistral")
    }

    @Test
    fun `rag citations keep distinct sources in match order`() {
        val matches =
            listOf(
                "doc-a#intro" to "text 1",
                null to "anonymous",
                "doc-a#intro" to "duplicate",
                "  " to "blank source",
                "doc-b#p2" to "text 2",
            )
        assertThat(RagContextFormatter.format(matches))
            .contains("### source: doc-a#intro")
            .contains("### source: unknown")
        assertThat(RagContextFormatter.citations(matches))
            .containsExactly("doc-a#intro", "unknown", "doc-b#p2")
    }
}
