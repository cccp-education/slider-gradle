package slider.lint

import org.asciidoctor.Asciidoctor
import org.asciidoctor.Options
import org.asciidoctor.SafeMode
import org.asciidoctor.log.LogHandler
import org.asciidoctor.log.Severity
import java.io.File

/**
 * Promotes Asciidoctor warnings/errors (missing includes, malformed constructs,
 * unresolved attributes, ...) to [DeckLintFinding]s with source line numbers.
 */
public object AsciidoctorWarningCollector {
    public fun collect(
        deckFile: File,
        sourceRoot: File,
    ): List<DeckLintFinding> {
        val findings = mutableListOf<DeckLintFinding>()
        val asciidoctor = Asciidoctor.Factory.create()
        val handler =
            LogHandler { record ->
                val severity = record.severity
                if (severity == Severity.WARN || severity == Severity.ERROR || severity == Severity.FATAL) {
                    findings +=
                        DeckLintFinding(
                            code = DeckLintCode.ASCIIDOCTOR_WARNING,
                            deck = deckFile.name,
                            line = record.cursor?.lineNumber,
                            message = record.message.orEmpty(),
                        )
                }
            }
        asciidoctor.registerLogHandler(handler)
        try {
            val options =
                Options
                    .builder()
                    .safe(SafeMode.UNSAFE)
                    .baseDir(sourceRoot)
                    .build()
            asciidoctor.loadFile(deckFile, options)
        } catch (e: Exception) {
            findings +=
                DeckLintFinding(
                    DeckLintCode.ASCIIDOCTOR_WARNING,
                    deckFile.name,
                    null,
                    e.message ?: "Asciidoctor failed to load the deck",
                )
        } finally {
            asciidoctor.unregisterLogHandler(handler)
        }
        return findings
    }
}
