package slider.translate

import org.assertj.core.api.Assertions.assertThat
import org.gradle.testfixtures.ProjectBuilder
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class TranslatorTasksTest {
    @Test
    fun `registers the legacy translation and display tasks`(
        @TempDir dir: File,
    ) {
        val project = ProjectBuilder.builder().withProjectDir(dir).build()
        with(TranslatorManager) {
            project.registerDisplaySupportedLanguagesTask()
            project.createTranslationChatTask("test-model", "FrToEn" to ("fr" to "en"))
            project.createStreamingTranslationChatTask("test-model", "FrToEn" to ("fr" to "en"))
        }

        assertThat(project.tasks.findByName("translateFrToEn")).isNotNull()
        assertThat(project.tasks.findByName("translateStreamFrToEn")).isNotNull()
        val display = project.tasks.getByName("displaySupportedLanguages")
        assertThat(display.group).isEqualTo("translator")
    }
}
