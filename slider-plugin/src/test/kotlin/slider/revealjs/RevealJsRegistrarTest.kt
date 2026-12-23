package slider.revealjs

import org.assertj.core.api.Assertions.assertThat
import org.gradle.api.tasks.CacheableTask
import org.gradle.testfixtures.ProjectBuilder
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import slider.extension.SliderExtension
import java.io.File

class RevealJsRegistrarTest {
    private fun isCacheable(type: Class<*>): Boolean = type.isAnnotationPresent(CacheableTask::class.java)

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
        assertThat(project.tasks.getByName("generateDashboard")).isInstanceOf(GenerateDashboardTask::class.java)
        assertThat(isCacheable(GenerateDashboardTask::class.java)).isTrue()
        assertThat(isCacheable(RenderRevealJsTask::class.java)).isTrue()
    }

    @Test
    fun `render no longer depends on cleanBuild and keeps an explicit stamp directory`(
        @TempDir dir: File,
    ) {
        val project = ProjectBuilder.builder().withProjectDir(dir).build()
        RevealJsTaskRegistrar.register(project)

        val task = project.tasks.getByName("asciidoctorRevealJs") as RenderRevealJsTask

        assertThat(task.dependsOn).noneMatch { it.toString().contains("cleanBuild") }
        val stampDir = task.stampDir.get().asFile
        assertThat(stampDir.name).isEqualTo("render-stamps")
        assertThat(project.tasks.findByName("cleanBuild")).isNotNull()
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
    fun `render task exposes an empty neutral endpoint url by default`(
        @TempDir dir: File,
    ) {
        val project = ProjectBuilder.builder().withProjectDir(dir).build()
        RevealJsTaskRegistrar.register(project)

        val task = project.tasks.getByName("asciidoctorRevealJs") as RenderRevealJsTask

        assertThat(task.attributes.get()[RevealJsAttributeKeys.ENDPOINT_URL]).isEmpty()
    }

    @Test
    fun `render task consumes the DSL endpointUrl`(
        @TempDir dir: File,
    ) {
        val project = ProjectBuilder.builder().withProjectDir(dir).build()
        val ext = project.extensions.create("slider", SliderExtension::class.java)
        ext.endpointUrl.set("https://example.org/slides/")
        RevealJsTaskRegistrar.register(project)

        val task = project.tasks.getByName("asciidoctorRevealJs") as RenderRevealJsTask
        assertThat(task.attributes.get()[RevealJsAttributeKeys.ENDPOINT_URL]).isEqualTo("https://example.org/slides/")
    }

    @Test
    fun `render task CLI endpointUrl property wins over the DSL`(
        @TempDir dir: File,
    ) {
        val project = ProjectBuilder.builder().withProjectDir(dir).build()
        val ext = project.extensions.create("slider", SliderExtension::class.java)
        ext.endpointUrl.set("https://example.org/slides/")
        project.extensions.extraProperties.set("slider.endpointUrl", "https://cli.example.org/slides/")
        RevealJsTaskRegistrar.register(project)

        val task = project.tasks.getByName("asciidoctorRevealJs") as RenderRevealJsTask
        assertThat(task.attributes.get()[RevealJsAttributeKeys.ENDPOINT_URL])
            .isEqualTo("https://cli.example.org/slides/")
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
