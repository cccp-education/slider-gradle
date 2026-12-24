package slider.lint

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.gradle.api.GradleException
import org.gradle.api.Task
import org.gradle.api.internal.TaskInternal
import org.gradle.testfixtures.ProjectBuilder
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class LintDeckTaskTest {
    private fun executeActions(task: Task) {
        (task as TaskInternal).actions.forEach { it.execute(task) }
    }

    @Test
    fun `lintDeck writes a report and validateDeck fails on findings`(
        @TempDir dir: File,
    ) {
        val misc = dir.resolve("slides/misc").apply { mkdirs() }
        misc.resolve("broken.adoc").writeText("= Broken\n\nimage::missing.png[]\n")
        val project = ProjectBuilder.builder().withProjectDir(dir).build()
        LintDeckTaskRegistrar.register(project)

        executeActions(project.tasks.getByName("lintDeck"))
        val report = dir.resolve("build/slider/deck-lint.txt")
        assertThat(report).exists()
        assertThat(report.readText()).contains("BROKEN_IMAGE").contains("missing.png")

        assertThatThrownBy { executeActions(project.tasks.getByName("validateDeck")) }
            .isInstanceOf(GradleException::class.java)
            .hasMessageContaining("Deck lint failed")
    }

    @Test
    fun `validateDeck passes on a clean deck`(
        @TempDir dir: File,
    ) {
        val misc = dir.resolve("slides/misc").apply { mkdirs() }
        misc.resolve("clean.adoc").writeText("= Clean\n\n== Slide\n\nHello.\n")
        val project = ProjectBuilder.builder().withProjectDir(dir).build()
        LintDeckTaskRegistrar.register(project)

        executeActions(project.tasks.getByName("validateDeck"))

        assertThat(dir.resolve("build/slider/deck-lint-validate.txt").readText()).contains("0 finding(s)")
    }

    @Test
    fun `lintDeck includes content budget alt text contrast and rendered audit findings`(
        @TempDir dir: File,
    ) {
        val misc = dir.resolve("slides/misc").apply { mkdirs() }
        val dense = (1..9).joinToString("\n") { "* item $it" }
        misc.resolve("dense.adoc").writeText("= Demo\n\n== Dense\n$dense\n\nimage::missing.png[]\n")
        dir.resolve("build/slider/contrast-report.json").apply {
            parentFile.mkdirs()
            writeText("[{\"slide\":\"Dense\",\"ratio\":2.0}]")
        }
        val renderedDir = dir.resolve("build/docs/asciidocRevealJs").apply { mkdirs() }
        val renderedHtml = "<html><body><div class=\"reveal\"><div class=\"slides\"><section></section></div></div></body></html>"
        renderedDir.resolve("dense.html").writeText(renderedHtml)
        val project = ProjectBuilder.builder().withProjectDir(dir).build()
        LintDeckTaskRegistrar.register(project)

        executeActions(project.tasks.getByName("lintDeck"))

        val report = dir.resolve("build/slider/deck-lint.txt").readText()
        assertThat(report)
            .contains("SLIDE_CONTENT_TOO_DENSE")
            .contains("MISSING_IMAGE_ALT")
            .contains("CONTRAST")
            .contains("RENDER_AUDIT")
    }
}
