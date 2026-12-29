package slider.translation.variant

import org.assertj.core.api.Assertions.assertThat
import org.gradle.testfixtures.ProjectBuilder
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class DeckMaintenanceTaskRegistrarTest {
    @Suppress("UNCHECKED_CAST")
    private fun <T : AbstractDeckMaintenanceTask> configure(
        project: org.gradle.api.Project,
        name: String,
        languages: List<String>,
        report: File,
    ): T {
        val task = project.tasks.getByName(name) as T
        task.deckContextPath.set("")
        task.deckSourcePath.set("demo-deck.adoc")
        task.sourceLanguageOverride.set("")
        task.languages.set(languages)
        task.reportFile.set(report)
        return task
    }

    @Test
    fun `registers and runs all six deck maintenance tasks`(
        @TempDir dir: File,
    ) {
        File(dir, "demo-deck.adoc").writeText("= Source\n\n== One\n[NOTE.speaker]\n--\nnote\n--\n")
        File(dir, "demo_en-deck.adoc").writeText("= Title\n\n== One\n[NOTE.speaker]\n--\nnote\n--\n")
        File(dir, "demo_ar-deck.adoc").writeText("= Titre\n\n== One\n[NOTE.speaker]\n--\nnote\n--\n")
        File(dir, "demo_de-deck.adoc").writeText("= Titel\nI'm sorry, but I can't help.\n")
        File(dir, "demo_es-deck.adoc").writeText("== One\nbody\n")
        val project = ProjectBuilder.builder().withProjectDir(dir).build()
        DeckMaintenanceTaskRegistrar.register(project)
        val languages = listOf("en", "ar", "de", "es")

        val scanDefects = configure<ScanDeckDefectsTask>(project, "scanDeckDefects", languages, File(dir, "r1.txt"))
        scanDefects.run()
        assertThat(File(dir, "r1.txt").readText()).contains("OK demo_en-deck.adoc (en)")

        val repair = configure<RepairDeckDefectsTask>(project, "repairDeckDefects", languages, File(dir, "r2.txt"))
        repair.run()
        assertThat(File(dir, "r2.txt").readText()).contains("REPAIRED demo_ar-deck.adoc (ar)")

        val scanRefusals = configure<ScanDeckRefusalsTask>(project, "scanDeckRefusals", languages, File(dir, "r3.txt"))
        scanRefusals.run()
        assertThat(File(dir, "r3.txt").readText()).contains("demo_de-deck.adoc")

        val reopenRefusals = configure<ReopenDeckRefusalsTask>(project, "reopenDeckRefusals", languages, File(dir, "r4.txt"))
        reopenRefusals.run()
        assertThat(File(dir, "demo_de-deck.adoc.refused")).exists()

        val scanIncomplete = configure<ScanIncompleteDecksTask>(project, "scanIncompleteDecks", languages, File(dir, "r5.txt"))
        scanIncomplete.run()
        assertThat(File(dir, "r5.txt").readText()).contains("MISSING_TITLE")

        val reopenIncomplete = configure<ReopenIncompleteDecksTask>(project, "reopenIncompleteDecks", languages, File(dir, "r6.txt"))
        reopenIncomplete.run()
        assertThat(File(dir, "demo_es-deck.adoc.incomplete")).exists()
    }
}
