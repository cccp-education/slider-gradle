package slider.product

import org.assertj.core.api.Assertions.assertThat
import org.gradle.api.Task
import org.gradle.api.internal.TaskInternal
import org.gradle.testfixtures.ProjectBuilder
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import slider.export.DeckExportBackend
import slider.export.ExportDeckTask
import slider.export.ExportDeckTaskRegistrar
import slider.scaffold.ScaffoldVscodeTaskRegistrar
import slider.theme.ListThemesTaskRegistrar
import java.io.File

class ProductMaturityTaskTest {
    private fun executeActions(task: Task) {
        (task as TaskInternal).actions.forEach { it.execute(task) }
    }

    @Test
    fun `exportDeck task delegates to backend and writes report`(
        @TempDir dir: File,
    ) {
        val project = ProjectBuilder.builder().withProjectDir(dir).build()
        val html = dir.resolve("build/docs/asciidocRevealJs").apply { mkdirs() }
        html.resolve("deck.html").writeText("<html/>")
        val source = dir.resolve("slides/misc").apply { mkdirs() }
        source.resolve("deck.adoc").writeText("= Deck\n")
        ExportDeckTaskRegistrar.register(project)
        val task = project.tasks.getByName("exportDeck") as ExportDeckTask
        task.formats.set("html,pdf")
        val calls = mutableListOf<String>()
        task.backendFactory = {
            object : DeckExportBackend {
                override fun exportPdf(
                    html: File,
                    pdf: File,
                ) {
                    calls += "pdf:${pdf.name}"
                }

                override fun exportPng(
                    html: File,
                    pngDir: File,
                ) {
                    calls += "png:${pngDir.name}"
                }
            }
        }

        executeActions(task)

        assertThat(calls).containsExactly("pdf:deck.pdf")
        val report = dir.resolve("build/slider/export/export-report.txt")
        assertThat(report).exists()
        assertThat(report.readText()).contains("OK html").contains("OK pdf deck")
        assertThat(dir.resolve("build/slider/export/export-report.json").readText())
            .contains("\"exportedCount\":2")
            .contains("\"OK html html\"")
    }

    @Test
    fun `listThemes task scans project themes and bundled talaria`(
        @TempDir dir: File,
    ) {
        val project = ProjectBuilder.builder().withProjectDir(dir).build()
        val themes = dir.resolve("slides/themes").apply { mkdirs() }
        themes.resolve("ocean.css").writeText("/* @theme ocean */\n/* @description Ocean */\n")
        ListThemesTaskRegistrar.register(project)

        executeActions(project.tasks.getByName("listThemes"))

        val report = dir.resolve("build/slider/themes.json")
        assertThat(report).exists()
        assertThat(report.readText()).contains("\"id\": \"ocean\"").contains("\"id\": \"talaria\"")
    }

    @Test
    fun `scaffoldVscode task writes workspace configuration`(
        @TempDir dir: File,
    ) {
        val project = ProjectBuilder.builder().withProjectDir(dir).build()
        ScaffoldVscodeTaskRegistrar.register(project)

        executeActions(project.tasks.getByName("scaffoldVscode"))

        assertThat(dir.resolve(".vscode/tasks.json")).exists()
        assertThat(dir.resolve(".vscode/slider.code-snippets")).exists()
        assertThat(dir.resolve(".vscode/extensions.json")).exists()
        assertThat(dir.resolve(".vscode/slider-extension/package.json")).exists()
        assertThat(dir.resolve(".vscode/slider-extension/extension.js")).exists()
    }
}
