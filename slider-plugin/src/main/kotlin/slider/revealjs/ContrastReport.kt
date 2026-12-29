package slider.revealjs

public data class ContrastMeasurement(
    val slide: String,
    val ratio: Double,
) {
    val passes: Boolean get() = ratio >= ContrastReport.MIN_CONTRAST
}

/**
 * Contract between the Playwright contrast measurements
 * (`ContentPlaywrightFunctionalTest` → `ContentRenderAssertion`) and the
 * deterministic `auditDeckRender` report. The Playwright test writes a small
 * JSON array of `{slide, ratio}` entries; the audit task consumes it and
 * emits contrast findings in the same report as the HTML structure audit.
 */
public object ContrastReport {
    public const val MIN_CONTRAST: Double = 4.5
    private val ENTRY = Regex("""\{"slide":"([^"]*)","ratio":([0-9]+(?:\.[0-9]+)?)\}""")

    public fun toJson(entries: List<ContrastMeasurement>): String =
        entries.joinToString(separator = ",", prefix = "[", postfix = "]") { entry ->
            "{\"slide\":\"${entry.slide.replace("\"", "'")}\",\"ratio\":${entry.ratio}}"
        }

    public fun parse(json: String): List<ContrastMeasurement> {
        val trimmed = json.trim()
        if (trimmed.isEmpty() || trimmed == "[]") return emptyList()
        val entries = ENTRY.findAll(trimmed).map { ContrastMeasurement(it.groupValues[1], it.groupValues[2].toDouble()) }.toList()
        require(entries.isNotEmpty()) { "Invalid contrast report: $trimmed" }
        return entries
    }

    public fun finding(entry: ContrastMeasurement): String? =
        if (entry.passes) {
            null
        } else {
            "CONTRAST ${entry.slide}: ratio ${entry.ratio} < $MIN_CONTRAST (WCAG AA)"
        }
}
