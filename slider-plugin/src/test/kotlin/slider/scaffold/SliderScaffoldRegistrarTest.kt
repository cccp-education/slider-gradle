package slider.scaffold

import org.assertj.core.api.Assertions.assertThat
import org.gradle.api.Task
import org.gradle.api.internal.TaskInternal
import org.gradle.testfixtures.ProjectBuilder
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class SliderScaffoldRegistrarTest {
    private fun project(dir: File) = ProjectBuilder.builder().withProjectDir(dir).build()

    @Test
    fun `scaffold slides context creates the file once`(
        @TempDir dir: File,
    ) {
        val project = project(dir)
        SliderScaffoldRegistrar.scaffoldSlidesContextIfAbsent(project)
        val context = File(dir, "slides-context.yml")
        assertThat(context).exists()
        val initial = context.readText()
        context.writeText("custom: true\n")

        SliderScaffoldRegistrar.scaffoldSlidesContextIfAbsent(project)

        assertThat(context.readText()).isEqualTo("custom: true\n").isNotEqualTo(initial)
    }

    @Test
    fun `scaffold deck context creates slides misc example`(
        @TempDir dir: File,
    ) {
        val project = project(dir)
        SliderScaffoldRegistrar.scaffoldDeckContextIfAbsent(project)
        val context = File(dir, "slides/misc/example-deck-context.yml")
        assertThat(context).exists()
        assertThat(context.readText()).contains("Your presentation subject")
    }

    @Test
    fun `scaffold slides extracts the bundled slides zip`(
        @TempDir dir: File,
    ) {
        val project = project(dir)
        SliderScaffoldRegistrar.scaffoldSlidesIfAbsent(project)
        assertThat(File(dir, "slides")).exists()
        assertThat(File(dir, "slides/misc").isDirectory).isTrue()
    }

    @Test
    fun `initSlides task is registered and scaffolds only when executed`(
        @TempDir dir: File,
    ) {
        val project = project(dir)
        SliderScaffoldRegistrar.registerInitSlidesTask(project)

        val task = project.tasks.getByName("initSlides")
        assertThat(File(dir, "slides")).doesNotExist()
        assertThat(File(dir, "slides-context.yml")).doesNotExist()
        assertThat(File(dir, "slides/misc/example-deck-context.yml")).doesNotExist()

        executeActions(task)

        assertThat(File(dir, "slides/misc").isDirectory).isTrue()
        assertThat(File(dir, "slides-context.yml")).exists()
        assertThat(File(dir, "slides/misc/example-deck-context.yml")).exists()
    }

    private fun executeActions(task: Task) {
        (task as TaskInternal).actions.forEach { it.execute(task) }
    }
}
