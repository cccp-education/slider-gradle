package slider.revealjs

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.gradle.api.Task
import org.gradle.api.internal.TaskInternal
import org.gradle.testfixtures.ProjectBuilder
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class RevealJsTaskExecutionTest {
    private fun executeActions(task: Task) {
        val actions = (task as TaskInternal).actions
        actions.forEach { it.execute(task) }
    }

    @Test
    fun `generateDashboard writes slides json and generated index html`(
        @TempDir dir: File,
    ) {
        val misc = File(dir, "slides/misc").apply { mkdirs() }
        File(misc, "demo.adoc").writeText("= Demo\n")
        val project = ProjectBuilder.builder().withProjectDir(dir).build()
        project.extensions.extraProperties.set("slider.dashboard", "true")
        RevealJsTaskRegistrar.register(project)

        executeActions(project.tasks.getByName("generateDashboard"))

        val output = File(dir, "build/docs/asciidocRevealJs")
        assertThat(File(output, "slides.json")).exists()
        assertThat(File(output, "slides.json").readText()).contains("demo.html")
        assertThat(File(output, "index.html").readText())
            .contains("Presentations")
            .contains("href=\"demo.html\"")
            .contains("1 presentation")
            .contains("print.css")
        assertThat(File(output, "feed.xml")).exists()
        assertThat(File(output, "feed.xml").readText()).contains("demo.html")
        assertThat(File(output, "print.css")).exists()
        assertThat(File(output, "print.css").readText()).contains("@media print")
    }

    @Test
    fun `generateDashboard is disabled by default and removes stale hub files`(
        @TempDir dir: File,
    ) {
        val misc = File(dir, "slides/misc").apply { mkdirs() }
        File(misc, "demo.adoc").writeText("= Demo\n")
        val output = File(dir, "build/docs/asciidocRevealJs").apply { mkdirs() }
        File(output, "index.html").writeText("stale")
        File(output, "slides.json").writeText("stale")
        File(output, "feed.xml").writeText("stale")
        File(output, "print.css").writeText("stale")
        File(output, "lang-fr.html").writeText("stale")
        val project = ProjectBuilder.builder().withProjectDir(dir).build()
        RevealJsTaskRegistrar.register(project)

        executeActions(project.tasks.getByName("generateDashboard"))

        assertThat(File(output, "index.html")).doesNotExist()
        assertThat(File(output, "slides.json")).doesNotExist()
        assertThat(File(output, "feed.xml")).doesNotExist()
        assertThat(File(output, "print.css")).doesNotExist()
        assertThat(File(output, "lang-fr.html")).doesNotExist()
    }

    @Test
    fun `generateDashboard uses a custom dashboard template when configured`(
        @TempDir dir: File,
    ) {
        val misc = File(dir, "slides/misc").apply { mkdirs() }
        File(misc, "demo.adoc").writeText("= Demo\n")
        val template = File(dir, "custom-dashboard.html").apply { writeText("<html>custom</html>") }
        val project = ProjectBuilder.builder().withProjectDir(dir).build()
        project.extensions.extraProperties.set("slider.dashboard", "true")
        project.extensions.extraProperties.set("deck.dashboardTemplate", template.absolutePath)
        RevealJsTaskRegistrar.register(project)

        executeActions(project.tasks.getByName("generateDashboard"))

        assertThat(File(dir, "build/docs/asciidocRevealJs/index.html").readText()).isEqualTo("<html>custom</html>")
    }

    @Test
    fun `cleanBuild removes generated html slides json and images`(
        @TempDir dir: File,
    ) {
        val output = File(dir, "build/docs/asciidocRevealJs").apply { mkdirs() }
        File(output, "slides.json").writeText("{}")
        File(output, "demo.html").writeText("<html/>")
        File(output, "images/logo.svg").also { it.parentFile.mkdirs() }.writeText("<svg/>")
        val project = ProjectBuilder.builder().withProjectDir(dir).build()
        RevealJsTaskRegistrar.register(project)

        executeActions(project.tasks.getByName("cleanBuild"))

        assertThat(File(output, "slides.json")).doesNotExist()
        assertThat(File(output, "demo.html")).doesNotExist()
        assertThat(File(output, "images")).doesNotExist()
    }

    @Test
    fun `auditDeckRender writes a report and fails only in strict mode`(
        @TempDir dir: File,
    ) {
        val htmlDir = File(dir, "build/docs/asciidocRevealJs").apply { mkdirs() }
        val sourceDir = File(dir, "slides/misc").apply { mkdirs() }
        File(htmlDir, "deck_en-deck.html").writeText("<html></html>")
        File(sourceDir, "deck_en-deck.adoc").writeText("= Deck\n")
        val project = ProjectBuilder.builder().withProjectDir(dir).build()
        RevealJsTaskRegistrar.register(project)
        val task = project.tasks.getByName("auditDeckRender") as AuditDeckRenderTask

        task.audit()
        val report = task.reportFile.get().asFile
        assertThat(report).exists()
        assertThat(report.readText()).contains("MISSING_REVEAL_CONTAINER")

        task.strict.set(true)
        assertThatThrownBy { task.audit() }
            .isInstanceOf(org.gradle.api.GradleException::class.java)
            .hasMessageContaining("Deck render audit failed")
    }
}
