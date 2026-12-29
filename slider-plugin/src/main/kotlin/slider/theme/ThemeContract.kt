package slider.theme

import java.io.File

public data class ThemeSpec(
    val id: String,
    val description: String,
    val source: String,
)

/**
 * Deterministic theme contract for consumer CSS files.
 *
 * A slider theme is a Reveal.js custom CSS file carrying metadata comments:
 * `@theme <id>` and `@description <text>` inside CSS block comments.
 *
 * When `@theme` is absent the file name (without `.css`) is used as the id, so
 * existing CSS files remain valid themes.
 */
public object ThemeContract {
    public const val BUNDLED_TALARIA_ID: String = "talaria"

    private val THEME_TAG = Regex("""/\*\s*@theme\s+([A-Za-z0-9_-]+)\s*\*/""")
    private val DESCRIPTION_TAG = Regex("""/\*\s*@description\s+([^\n*]+?)\s*\*/""")

    public fun parse(
        css: String,
        fallbackId: String,
        source: String = "custom",
    ): ThemeSpec {
        val id =
            THEME_TAG
                .find(css)
                ?.groupValues
                ?.get(1)
                ?.takeIf { it.isNotBlank() }
                ?: fallbackId
        val description =
            DESCRIPTION_TAG
                .find(css)
                ?.groupValues
                ?.get(1)
                ?.trim()
                .orEmpty()
        return ThemeSpec(id = id, description = description, source = source)
    }

    public fun validate(spec: ThemeSpec): List<String> {
        val issues = mutableListOf<String>()
        if (spec.id.isBlank()) issues += "theme id must not be blank"
        if (spec.id.any { it.isWhitespace() }) issues += "theme id must not contain whitespace: '${spec.id}'"
        if (spec.id != spec.id.lowercase()) issues += "theme id must be lowercase: '${spec.id}'"
        return issues
    }

    public fun scan(files: List<File>): List<ThemeSpec> =
        files
            .filter { it.isFile && it.extension.equals("css", ignoreCase = true) }
            .map { file -> parse(file.readText(), file.nameWithoutExtension, file.name) }
            .sortedBy { it.id }
}

public object ThemeReport {
    public fun toJson(specs: List<ThemeSpec>): String =
        buildString {
            append("[\n")
            specs.forEachIndexed { index, spec ->
                append("  {\n")
                append("    \"id\": \"${escape(spec.id)}\",\n")
                append("    \"description\": \"${escape(spec.description)}\",\n")
                append("    \"source\": \"${escape(spec.source)}\"\n")
                append("  }")
                if (index < specs.lastIndex) append(',')
                append('\n')
            }
            append("]\n")
        }

    private fun escape(value: String): String =
        value
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\n", "\\n")
}
