package slider.translation.variant

import contracts.i18n.LanguageCatalog
import java.util.Locale

public enum class DeckDefectCode {
    EMPTY_DECK,
    MISSING_TITLE,
    RTL_DIRECTION_MISSING,
    RTL_DIRECTION_UNEXPECTED,
}

public data class DeckDefect(
    val code: DeckDefectCode,
    val message: String,
)

public enum class DeckIncompleteCode {
    MISSING_TITLE,
    MISSING_SLIDES,
    MISSING_SPEAKER_NOTES,
}

public data class DeckIncompleteFinding(
    val code: DeckIncompleteCode,
    val message: String,
)

public data class DeckRefusalFinding(
    val line: Int,
    val marker: String,
)

public data class DeckRepairResult(
    val content: String,
    val changed: Boolean,
    val remaining: List<DeckDefect>,
)

/**
 * Deterministic variant analyzer and repairer (no LLM, no I/O).
 *
 * The three families map to the `SLD-MATURITY-2` maintenance tasks:
 * structural defects (`scanDeckDefects`/`repairDeckDefects`), refusal markers
 * (`scanDeckRefusals`/`reopenDeckRefusals`) and source-relative incompleteness
 * (`scanIncompleteDecks`/`reopenIncompleteDecks`).
 */
public object DeckVariantAnalyzer {
    public const val RTL_DIRECTION_ATTRIBUTE: String = ":revealjs_direction: rtl"

    private val TITLE = Regex("(?m)^=\\s+\\S")
    private val SECTION = Regex("(?m)^==\\s+\\S")

    private val REFUSAL_MARKERS: List<String> =
        listOf(
            "[llm_refusal]",
            "as an ai",
            "i cannot assist",
            "i'm sorry, but i can't",
            "i'm unable to",
            "je ne peux pas vous aider",
            "je suis désolé, mais je",
            "lo siento, pero no puedo",
        )

    public fun defects(
        language: String,
        content: String,
    ): List<DeckDefect> {
        val result = mutableListOf<DeckDefect>()
        if (content.isBlank()) {
            result += DeckDefect(DeckDefectCode.EMPTY_DECK, "deck content is empty")
            return result
        }
        if (!TITLE.containsMatchIn(content)) {
            result += DeckDefect(DeckDefectCode.MISSING_TITLE, "missing level-0 AsciiDoc title ('= ...')")
        }
        val rtl = LanguageCatalog.findByCode(language)?.rtl == true
        val hasRtlAttribute = content.lines().any { it.trim() == RTL_DIRECTION_ATTRIBUTE }
        if (rtl && !hasRtlAttribute) {
            result +=
                DeckDefect(
                    DeckDefectCode.RTL_DIRECTION_MISSING,
                    "RTL language '$language' requires '$RTL_DIRECTION_ATTRIBUTE'",
                )
        }
        if (!rtl && hasRtlAttribute) {
            result +=
                DeckDefect(
                    DeckDefectCode.RTL_DIRECTION_UNEXPECTED,
                    "LTR language '$language' must not carry '$RTL_DIRECTION_ATTRIBUTE'",
                )
        }
        return result
    }

    public fun repair(
        language: String,
        content: String,
    ): DeckRepairResult {
        if (content.isBlank() || refusals(content).isNotEmpty()) {
            return DeckRepairResult(content, changed = false, remaining = defects(language, content))
        }
        val rtl = LanguageCatalog.findByCode(language)?.rtl == true
        val repaired =
            if (rtl) {
                ensureRtlDirection(content)
            } else {
                content.lines().filter { it.trim() != RTL_DIRECTION_ATTRIBUTE }.joinToString("\n")
            }
        val changed = repaired != content
        return DeckRepairResult(repaired, changed, defects(language, repaired))
    }

    public fun refusals(content: String): List<DeckRefusalFinding> {
        val findings = mutableListOf<DeckRefusalFinding>()
        content.lines().forEachIndexed { index, line ->
            val lower = line.lowercase(Locale.ROOT)
            val marker = REFUSAL_MARKERS.firstOrNull { lower.contains(it) }
            if (marker != null) {
                findings += DeckRefusalFinding(line = index + 1, marker = marker)
            }
        }
        return findings
    }

    public fun incomplete(
        source: String,
        variant: String,
    ): List<DeckIncompleteFinding> {
        val result = mutableListOf<DeckIncompleteFinding>()
        if (!TITLE.containsMatchIn(variant)) {
            result += DeckIncompleteFinding(DeckIncompleteCode.MISSING_TITLE, "variant is missing the AsciiDoc title")
        }
        val sourceSections = SECTION.findAll(source).count()
        val variantSections = SECTION.findAll(variant).count()
        if (variantSections < sourceSections) {
            result +=
                DeckIncompleteFinding(
                    DeckIncompleteCode.MISSING_SLIDES,
                    "variant has $variantSections section(s), source has $sourceSections",
                )
        }
        if (source.contains("[NOTE.speaker]") && !variant.contains("[NOTE.speaker]")) {
            result +=
                DeckIncompleteFinding(
                    DeckIncompleteCode.MISSING_SPEAKER_NOTES,
                    "source carries speaker notes but the variant does not",
                )
        }
        return result
    }

    private fun ensureRtlDirection(adoc: String): String {
        if (adoc.lines().any { it.trim() == RTL_DIRECTION_ATTRIBUTE }) return adoc
        val lines = adoc.lines().toMutableList()
        val headerEnd = lines.indexOfFirst { it.isBlank() }.takeIf { it > 0 } ?: lines.size
        lines.add(headerEnd, RTL_DIRECTION_ATTRIBUTE)
        return lines.joinToString("\n")
    }
}
