package slider.revealjs

import org.assertj.core.api.Assertions.assertThat
import org.gradle.testfixtures.ProjectBuilder
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import slider.extension.SliderExtension
import java.io.File

class RevealJsRegistrarTest {
    @Test
    fun `registers render dashboard smoke and audit tasks`(
        @TempDir dir: File,
    ) {
        val project = ProjectBuilder.builder().withProjectDir(dir).build()

        RevealJsTaskRegistrar.register(project)

        assertThat(project.tasks.findByName("asciidoctorRevealJs")).isNotNull()
        assertThat(project.tasks.findByName("generateDashboard")).isNotNull()
        assertThat(project.tasks.findByName("cleanBuild")).isNotNull()
        assertThat(project.tasks.findByName("smokeTest")).isNotNull()
        assertThat(project.tasks.findByName("auditDeckRender")).isNotNull()
    }

    @Test
    fun `render task defaults to the bundled asciidoctorj engine and configured dirs`(
        @TempDir dir: File,
    ) {
        val project = ProjectBuilder.builder().withProjectDir(dir).build()
        RevealJsTaskRegistrar.register(project)

        val task = project.tasks.getByName("asciidoctorRevealJs") as RenderRevealJsTask

        assertThat(task.engine.get()).isEqualTo("asciidoctorj")
        assertThat(task.language.get()).isEqualTo("en")
        val sourceDir = task.sourceDir.get().asFile
        val outputDir = task.outputDir.get().asFile
        assertThat(sourceDir).isEqualTo(File(dir, "slides/misc"))
        assertThat(outputDir.name).isEqualTo("asciidocRevealJs")
    }

    @Test
    fun `render task uses the DSL language when no CLI property is set`(
        @TempDir dir: File,
    ) {
        val project = ProjectBuilder.builder().withProjectDir(dir).build()
        val ext = project.extensions.create("slider", SliderExtension::class.java)
        ext.language.set("fr")
        RevealJsTaskRegistrar.register(project)

        val task = project.tasks.getByName("asciidoctorRevealJs") as RenderRevealJsTask

        assertThat(task.language.get()).isEqualTo("fr")
    }

    @Test
    fun `smoke and audit tasks expose their report files`(
        @TempDir dir: File,
    ) {
        val project = ProjectBuilder.builder().withProjectDir(dir).build()
        RevealJsTaskRegistrar.register(project)

        val smoke = project.tasks.getByName("smokeTest") as SliderSmokeTask
        val smokeReport = smoke.reportFile.get().asFile
        assertThat(smokeReport.name).isEqualTo("report.json")

        val audit = project.tasks.getByName("auditDeckRender") as AuditDeckRenderTask
        val auditReport = audit.reportFile.get().asFile
        assertThat(auditReport.name).isEqualTo("render-audit.txt")
        assertThat(audit.strict.get()).isFalse()
    }
}
