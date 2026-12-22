package slider.translation.variant

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.gradle.api.GradleException
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class DeckMaintenanceOperationsTest {
    private fun writeContext(
        dir: File,
        language: String = "fr",
        outputFile: String = "demo-deck.adoc",
    ): File {
        val context = File(dir, "demo-deck-context.yml")
        context.writeText(
            """
            subject: Demo
            audience: developers
            duration: 30
            languageCode: $language
            outputFile: $outputFile
            author:
              name: A
              email: a@b.c
            """.trimIndent(),
        )
        return context
    }

    private fun sourceDeck(
        dir: File,
        name: String = "demo-deck.adoc",
    ): File =
        File(dir, name).apply {
            writeText("= Source\n\n== One\n[NOTE.speaker]\n--\nnote\n--\n")
        }

    @Test
    fun `resolver reads the deck context and resolves default target languages`(
        @TempDir dir: File,
    ) {
        writeContext(dir)
        sourceDeck(dir)

        val scope =
            DeckVariantScopeResolver.resolve(
                projectDir = dir,
                contextPath = "demo-deck-context.yml",
                sourcePath = null,
                sourceLanguageOverride = null,
                languages = emptyList(),
            )

        assertThat(scope.sourceLanguage).isEqualTo("fr")
        assertThat(scope.source.name).isEqualTo("demo-deck.adoc")
        assertThat(scope.variants).hasSize(21)
        assertThat(scope.variants.map { it.first }).doesNotContain("fr")
        val englishVariant = scope.variants.first { it.first == "en" }
        assertThat(englishVariant.second.name).isEqualTo("demo_en-deck.adoc")
    }

    @Test
    fun `resolver reads a source deck and supports override and explicit languages`(
        @TempDir dir: File,
    ) {
        sourceDeck(dir, "demo_en-deck.adoc")
        val inferred =
            DeckVariantScopeResolver.resolve(dir, null, "demo_en-deck.adoc", null, listOf("fr", "ar"))
        assertThat(inferred.sourceLanguage).isEqualTo("en")
        assertThat(inferred.variants.map { it.first }).containsExactly("fr", "ar")

        val overridden =
            DeckVariantScopeResolver.resolve(dir, null, "demo_en-deck.adoc", "ar", listOf("en"))
        assertThat(overridden.sourceLanguage).isEqualTo("ar")
    }

    @Test
    fun `resolver fails on missing inputs`(
        @TempDir dir: File,
    ) {
        assertThatThrownBy { DeckVariantScopeResolver.resolve(dir, null, null, null, emptyList()) }
            .isInstanceOf(GradleException::class.java)
            .hasMessageContaining("requires -Pdeck.context")
        assertThatThrownBy { DeckVariantScopeResolver.resolve(dir, "missing.yml", null, null, emptyList()) }
            .isInstanceOf(GradleException::class.java)
            .hasMessageContaining("Deck context file not found")
        writeContext(dir)
        assertThatThrownBy { DeckVariantScopeResolver.resolve(dir, "demo-deck-context.yml", null, null, emptyList()) }
            .isInstanceOf(GradleException::class.java)
            .hasMessageContaining("Source deck not found")
    }

    @Test
    fun `scan defects reports missing, valid and defective variants`(
        @TempDir dir: File,
    ) {
        val source = sourceDeck(dir)
        val valid = File(dir, "demo_en-deck.adoc").apply { writeText("= Title\n\n== Slide\nHello\n") }
        val defective = File(dir, "demo_ar-deck.adoc").apply { writeText("= Titre\n\n== Slide\nBonjour\n") }
        val scope = DeckVariantScope(source, "fr", listOf("de" to File(dir, "demo_de-deck.adoc"), "en" to valid, "ar" to defective))

        val lines = DeckMaintenanceOperations.scanDefects(scope)

        assertThat(lines).anyMatch { it.startsWith("MISSING demo_de-deck.adoc") }
        assertThat(lines).contains("OK demo_en-deck.adoc (en)")
        assertThat(lines).anyMatch { it.contains("RTL_DIRECTION_MISSING") }
    }

    @Test
    fun `repair defects repairs fixable variants and skips refusals`(
        @TempDir dir: File,
    ) {
        val source = sourceDeck(dir)
        val defective = File(dir, "demo_ar-deck.adoc").apply { writeText("= Titre\n\n== Slide\nBonjour\n") }
        val refused = File(dir, "demo_en-deck.adoc").apply { writeText("= Title\nI'm sorry, but I can't help.\n") }
        val scope = DeckVariantScope(source, "fr", listOf("ar" to defective, "en" to refused))

        val lines = DeckMaintenanceOperations.repairDefects(scope)

        assertThat(lines).contains("REPAIRED demo_ar-deck.adoc (ar)")
        assertThat(defective.readText()).contains(DeckVariantAnalyzer.RTL_DIRECTION_ATTRIBUTE)
        assertThat(lines).contains("SKIPPED_REFUSAL demo_en-deck.adoc (en)")
    }

    @Test
    fun `refusal scan and reopen quarantine the offending variant`(
        @TempDir dir: File,
    ) {
        val source = sourceDeck(dir)
        val refused = File(dir, "demo_en-deck.adoc").apply { writeText("= Title\nI'm sorry, but I can't help.\n") }
        val clean = File(dir, "demo_de-deck.adoc").apply { writeText("= Titel\n\n== Folie\nHallo\n") }
        val scope = DeckVariantScope(source, "fr", listOf("en" to refused, "de" to clean))

        val scanLines = DeckMaintenanceOperations.scanRefusals(scope)
        assertThat(scanLines).anyMatch { it.contains("line 2") }
        assertThat(scanLines).contains("OK demo_de-deck.adoc (de)")

        val reopenLines = DeckMaintenanceOperations.reopenRefusals(scope)
        assertThat(reopenLines).anyMatch { it.startsWith("QUARANTINED demo_en-deck.adoc -> demo_en-deck.adoc.refused") }
        assertThat(File(dir, "demo_en-deck.adoc")).doesNotExist()
        assertThat(File(dir, "demo_en-deck.adoc.refused")).exists()
    }

    @Test
    fun `incomplete scan and reopen quarantine truncated decks`(
        @TempDir dir: File,
    ) {
        val source = sourceDeck(dir)
        val incomplete = File(dir, "demo_en-deck.adoc").apply { writeText("== One\nbody\n") }
        val complete = File(dir, "demo_de-deck.adoc").apply { writeText("= Source\n\n== One\n[NOTE.speaker]\n--\nnote\n--\n") }
        val scope = DeckVariantScope(source, "fr", listOf("en" to incomplete, "de" to complete))

        val scanLines = DeckMaintenanceOperations.scanIncomplete(scope)
        assertThat(scanLines).anyMatch { it.contains("MISSING_TITLE") }
        assertThat(scanLines).contains("OK demo_de-deck.adoc (de)")

        val reopenLines = DeckMaintenanceOperations.reopenIncomplete(scope)
        assertThat(reopenLines).anyMatch { it.startsWith("QUARANTINED demo_en-deck.adoc -> demo_en-deck.adoc.incomplete") }
        assertThat(File(dir, "demo_en-deck.adoc.incomplete")).exists()
    }

    @Test
    fun `report writer creates parents and writes lines`(
        @TempDir dir: File,
    ) {
        val report = File(dir, "nested/report.txt")
        DeckMaintenanceReportWriter.write(report, listOf("OK a", "MISSING b"))
        assertThat(report.readText()).isEqualTo("OK a\nMISSING b\n")
    }
}
