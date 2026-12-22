package slider.repository

import org.assertj.core.api.Assertions.assertThat
import org.gradle.testfixtures.ProjectBuilder
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class PublishTaskRegistrarTest {
    @Test
    fun `registers the deploySlides task wired to the render task`(
        @TempDir dir: File,
    ) {
        val project = ProjectBuilder.builder().withProjectDir(dir).build()

        PublishTaskRegistrar.register(project)

        val task = project.tasks.getByName("deploySlides")
        assertThat(task.group).isEqualTo("deploy")
        assertThat(task.description).isNotBlank()
        assertThat(task.dependsOn).anyMatch { it.toString().contains("asciidoctorRevealJs") }
    }
}
