package slider

import org.assertj.core.api.Assertions.assertThat
import org.gradle.api.Task
import org.gradle.api.internal.TaskInternal
import org.gradle.api.tasks.Exec
import org.gradle.testfixtures.ProjectBuilder
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import slider.extension.SliderExtension
import java.io.File

class SliderTasksRegistrationTest {
    private fun executeActions(task: Task) {
        (task as TaskInternal).actions.forEach { it.execute(task) }
    }

    @Test
    fun `registers report and reveal ui message tasks`(
        @TempDir dir: File,
    ) {
        val project = ProjectBuilder.builder().withProjectDir(dir).build()
        with(SliderTasks) {
            project.registerReportTestsTask()
            project.registerReportFunctionalTestsTask()
            project.registerGenerateRevealUiMessagesTask()
        }

        val reportTests = project.tasks.getByName("reportTests") as Exec
        assertThat(reportTests.commandLine.joinToString(" ")).contains("reports/tests/test/index.html")

        val functional = project.tasks.getByName("reportFunctionalTests") as Exec
        assertThat(functional.commandLine.joinToString(" ")).contains("functionalTest")

        executeActions(project.tasks.getByName("generateRevealUiMessages"))
        assertThat(File(dir, "build/reveal-i18n")).exists()
        assertThat(File(dir, "build/reveal-i18n").listFiles().orEmpty()).isNotEmpty()
    }

    @Test
    fun `generateRevealUiMessages honours the DSL supportedLanguages subset`(
        @TempDir dir: File,
    ) {
        val project = ProjectBuilder.builder().withProjectDir(dir).build()
        val ext = project.extensions.create("slider", SliderExtension::class.java)
        ext.supportedLanguages.set("fr,en")
        with(SliderTasks) {
            project.registerGenerateRevealUiMessagesTask()
        }

        executeActions(project.tasks.getByName("generateRevealUiMessages"))

        val files =
            File(dir, "build/reveal-i18n")
                .listFiles()
                .orEmpty()
                .map { it.name }
                .toSet()
        assertThat(files).containsExactlyInAnyOrder("messages_fr.js", "messages_en.js")
    }

    @Test
    fun `generateRevealUiMessages CLI property wins over the DSL supportedLanguages`(
        @TempDir dir: File,
    ) {
        val project = ProjectBuilder.builder().withProjectDir(dir).build()
        val ext = project.extensions.create("slider", SliderExtension::class.java)
        ext.supportedLanguages.set("fr")
        project.extensions.extraProperties.set("supportedLanguages", "en,es")
        with(SliderTasks) {
            project.registerGenerateRevealUiMessagesTask()
        }

        executeActions(project.tasks.getByName("generateRevealUiMessages"))

        val files =
            File(dir, "build/reveal-i18n")
                .listFiles()
                .orEmpty()
                .map { it.name }
                .toSet()
        assertThat(files).containsExactlyInAnyOrder("messages_en.js", "messages_es.js")
    }
}
