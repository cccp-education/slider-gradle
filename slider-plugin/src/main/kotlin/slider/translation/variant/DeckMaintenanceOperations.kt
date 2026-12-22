package slider.translation.variant

import contracts.i18n.LanguageCatalog
import org.gradle.api.GradleException
import slider.DeckContext
import slider.SliderConfig.yamlMapper
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption

internal object DeckVariantScopeResolver {
    fun resolve(
        projectDir: File,
        contextPath: String?,
        sourcePath: String?,
        sourceLanguageOverride: String?,
        languages: List<String>,
    ): DeckVariantScope {
        val cleanContextPath = contextPath?.takeIf { it.isNotBlank() }
        val cleanSourcePath = sourcePath?.takeIf { it.isNotBlank() }
        val sourceFile: File
        val sourceLanguage: String
        if (cleanContextPath != null) {
            val contextFile = projectDir.resolve(cleanContextPath)
            if (!contextFile.exists()) throw GradleException("Deck context file not found: ${contextFile.absolutePath}")
            val deck = yamlMapper.readValue(contextFile, DeckContext::class.java)
            sourceFile = contextFile.parentFile.resolve(deck.outputFile)
            sourceLanguage = sourceLanguageOverride?.takeIf { it.isNotBlank() } ?: deck.languageCode
        } else if (cleanSourcePath != null) {
            sourceFile = projectDir.resolve(cleanSourcePath)
            sourceLanguage =
                sourceLanguageOverride?.takeIf { it.isNotBlank() }
                    ?: DeckVariantLayout.languageOf(sourceFile.name)
                    ?: "fr"
        } else {
            throw GradleException("Deck maintenance requires -Pdeck.context=<file> or -Pdeck.source=<file>")
        }
        if (!sourceFile.exists()) throw GradleException("Source deck not found: ${sourceFile.absolutePath}")

        val targetLanguages =
            languages.ifEmpty {
                LanguageCatalog.supportedCodes().filter { it != sourceLanguage }
            }
        val variants =
            targetLanguages.map { lang ->
                lang to sourceFile.parentFile.resolve(DeckVariantLayout.variantFileName(sourceFile.name, lang))
            }
        return DeckVariantScope(sourceFile, sourceLanguage, variants)
    }
}

internal object DeckMaintenanceOperations {
    fun scanDefects(scope: DeckVariantScope): List<String> {
        val lines = mutableListOf<String>()
        scope.variants.forEach { (lang, file) ->
            if (!file.exists()) {
                lines += "MISSING ${file.name} ($lang)"
            } else {
                val defects = DeckVariantAnalyzer.defects(lang, file.readText())
                if (defects.isEmpty()) {
                    lines += "OK ${file.name} ($lang)"
                } else {
                    defects.forEach { lines += "${file.name} ($lang): ${it.code} — ${it.message}" }
                }
            }
        }
        return lines
    }

    fun repairDefects(scope: DeckVariantScope): List<String> {
        val lines = mutableListOf<String>()
        scope.variants.forEach { (lang, file) ->
            if (!file.exists()) {
                lines += "MISSING ${file.name} ($lang)"
                return@forEach
            }
            val content = file.readText()
            if (DeckVariantAnalyzer.refusals(content).isNotEmpty()) {
                lines += "SKIPPED_REFUSAL ${file.name} ($lang)"
                return@forEach
            }
            val result = DeckVariantAnalyzer.repair(lang, content)
            if (result.changed) {
                file.writeText(result.content)
                lines += "REPAIRED ${file.name} ($lang)"
            } else {
                lines += "OK ${file.name} ($lang)"
            }
            result.remaining.forEach { lines += "${file.name} ($lang): ${it.code} — ${it.message}" }
        }
        return lines
    }

    fun scanRefusals(scope: DeckVariantScope): List<String> {
        val lines = mutableListOf<String>()
        scope.variants.forEach { (lang, file) ->
            if (!file.exists()) {
                lines += "MISSING ${file.name} ($lang)"
                return@forEach
            }
            val findings = DeckVariantAnalyzer.refusals(file.readText())
            if (findings.isEmpty()) {
                lines += "OK ${file.name} ($lang)"
            } else {
                findings.forEach { lines += "${file.name} ($lang): line ${it.line} — ${it.marker}" }
            }
        }
        return lines
    }

    fun reopenRefusals(scope: DeckVariantScope): List<String> {
        val lines = mutableListOf<String>()
        scope.variants.forEach { (lang, file) ->
            if (!file.exists()) {
                lines += "MISSING ${file.name} ($lang)"
                return@forEach
            }
            val findings = DeckVariantAnalyzer.refusals(file.readText())
            if (findings.isEmpty()) {
                lines += "OK ${file.name} ($lang)"
            } else {
                val backup = File(file.parentFile, "${file.name}.refused")
                Files.move(file.toPath(), backup.toPath(), StandardCopyOption.REPLACE_EXISTING)
                lines += "QUARANTINED ${file.name} -> ${backup.name} ($lang, ${findings.size} finding(s))"
            }
        }
        return lines
    }

    fun scanIncomplete(scope: DeckVariantScope): List<String> {
        val sourceContent = scope.source.readText()
        val lines = mutableListOf<String>()
        scope.variants.forEach { (lang, file) ->
            if (!file.exists()) {
                lines += "MISSING ${file.name} ($lang)"
                return@forEach
            }
            val findings = DeckVariantAnalyzer.incomplete(sourceContent, file.readText())
            if (findings.isEmpty()) {
                lines += "OK ${file.name} ($lang)"
            } else {
                findings.forEach { lines += "${file.name} ($lang): ${it.code} — ${it.message}" }
            }
        }
        return lines
    }

    fun reopenIncomplete(scope: DeckVariantScope): List<String> {
        val sourceContent = scope.source.readText()
        val lines = mutableListOf<String>()
        scope.variants.forEach { (lang, file) ->
            if (!file.exists()) {
                lines += "MISSING ${file.name} ($lang)"
                return@forEach
            }
            val findings = DeckVariantAnalyzer.incomplete(sourceContent, file.readText())
            if (findings.isEmpty()) {
                lines += "OK ${file.name} ($lang)"
            } else {
                val backup = File(file.parentFile, "${file.name}.incomplete")
                Files.move(file.toPath(), backup.toPath(), StandardCopyOption.REPLACE_EXISTING)
                lines += "QUARANTINED ${file.name} -> ${backup.name} ($lang, ${findings.size} finding(s))"
            }
        }
        return lines
    }
}

internal object DeckMaintenanceReportWriter {
    fun write(
        file: File,
        lines: List<String>,
    ) {
        file.parentFile?.mkdirs()
        file.writeText(lines.joinToString("\n", postfix = "\n"))
    }
}
