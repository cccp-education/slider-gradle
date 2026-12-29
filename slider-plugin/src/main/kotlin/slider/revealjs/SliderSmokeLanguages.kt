package slider.revealjs

import contracts.i18n.LanguageCatalog

/**
 * Pure description of one language fixture rendered by the deliverable smoke
 * (GBL-019): the language code, its direction (from the N0
 * [LanguageCatalog]), the variant file name and the reduced AsciiDoc source.
 */
public data class SmokeLanguageCase(
    val code: String,
    val rtl: Boolean,
    val sourceFileName: String,
    val fixture: String,
)

/**
 * Pure language matrix for the deliverable smoke: one reduced deck per
 * language of [LanguageCatalog] (22 languages, RTL `ar`/`ur`/`fa`). No I/O,
 * no Gradle, no renderer — [SliderSmokeTask] renders and audits each case.
 */
public object SliderSmokeLanguages {
    public fun cases(): List<SmokeLanguageCase> =
        LanguageCatalog.supportedCodes().sorted().map { code ->
            val rtl = LanguageCatalog.findByCode(code)?.rtl == true
            SmokeLanguageCase(
                code = code,
                rtl = rtl,
                sourceFileName = "smoke_$code-deck.adoc",
                fixture = fixture(code, rtl),
            )
        }

    public fun rtlCodes(cases: List<SmokeLanguageCase> = cases()): List<String> = cases.filter { it.rtl }.map { it.code }

    public fun htmlLangMarker(code: String): String = "lang=\"$code\""

    private fun fixture(
        code: String,
        rtl: Boolean,
    ): String =
        buildString {
            appendLine("= Slider Deliverable Smoke $code")
            appendLine(":revealjs_theme: sky")
            appendLine(":lang: $code")
            if (rtl) {
                appendLine(":revealjs_direction: rtl")
            }
            appendLine()
            appendLine("== Slide $code")
            appendLine("[NOTE.speaker]")
            appendLine("--")
            appendLine("Speaker note $code.")
            appendLine("--")
            appendLine()
            appendLine("Content $code.")
        }
}
