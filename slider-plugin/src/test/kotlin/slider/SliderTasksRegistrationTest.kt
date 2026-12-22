package slider

import org.assertj.core.api.Assertions.assertThat
import org.gradle.api.Task
import org.gradle.api.internal.TaskInternal
import org.gradle.api.tasks.Exec
import org.gradle.testfixtures.ProjectBuilder
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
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
}
