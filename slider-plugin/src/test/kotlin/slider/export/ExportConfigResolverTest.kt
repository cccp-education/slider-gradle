package slider.export

import org.assertj.core.api.Assertions.assertThat
import org.gradle.testfixtures.ProjectBuilder
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import slider.extension.SliderExtension
import java.io.File

class ExportConfigResolverTest {
    @Test
    fun `cascade defaults property over dsl`() {
        assertThat(ExportConfigResolver.resolveFormats(null, null))
            .isEqualTo("html,pdf,png,pptx,handout,single,zip")
        assertThat(ExportConfigResolver.resolveFormats(null, listOf("html", "pdf"))).isEqualTo("html,pdf")
        assertThat(ExportConfigResolver.resolveFormats("pptx,handout", listOf("html"))).isEqualTo("pptx,handout")
        assertThat(ExportConfigResolver.resolvePrintTheme(null, null)).isEqualTo("print")
        assertThat(ExportConfigResolver.resolvePrintTheme(null, "high-contrast")).isEqualTo("high-contrast")
        assertThat(ExportConfigResolver.resolvePrintTheme("print", "high-contrast")).isEqualTo("print")
    }

    @Test
    fun `exportDeck task resolves typed export dsl`(
        @TempDir dir: File,
    ) {
        val project = ProjectBuilder.builder().withProjectDir(dir).build()
        val ext = project.extensions.create("slider", SliderExtension::class.java)
        ext.export.formats.set(listOf("html", "handout"))
        ext.export.printTheme.set("high-contrast")
        ExportDeckTaskRegistrar.register(project)

        val task = project.tasks.getByName(ExportDeckTaskRegistrar.TASK_EXPORT_DECK) as ExportDeckTask

        assertThat(task.formats.get()).isEqualTo("html,handout")
        assertThat(task.printTheme.get()).isEqualTo("high-contrast")
    }

    @Test
    fun `cli property overrides typed export dsl`(
        @TempDir dir: File,
    ) {
        val project = ProjectBuilder.builder().withProjectDir(dir).build()
        val ext = project.extensions.create("slider", SliderExtension::class.java)
        ext.export.formats.set(listOf("html"))
        project.extensions.extraProperties.set(ExportConfigResolver.FORMATS_PROPERTY, "pptx")
        project.extensions.extraProperties.set(ExportConfigResolver.PRINT_THEME_PROPERTY, "print")
        ExportDeckTaskRegistrar.register(project)

        val task = project.tasks.getByName(ExportDeckTaskRegistrar.TASK_EXPORT_DECK) as ExportDeckTask

        assertThat(task.formats.get()).isEqualTo("pptx")
        assertThat(task.printTheme.get()).isEqualTo("print")
    }
}
