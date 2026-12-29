package slider.revealjs

import slider.translation.variant.DeckVariantLayout
import java.io.File

/**
 * AsciiDoc / Reveal.js attribute keys consumed by the slider plugin when
 * configuring the `asciidoctorRevealJs` task.
 *
 * The keys mirror the constants previously declared in
 * `slider.Slides.RevealJsSlides` but are grouped here so the domain owns its
 * rendering contract.
 */
public object RevealJsAttributeKeys {
    public const val BUILD_GRADLE: String = "build-gradle"
    public const val ENDPOINT_URL: String = "endpoint-url"
    public const val SOURCE_HIGHLIGHTER: String = "source-highlighter"
    public const val CODERAY_CSS: String = "coderay-css"
    public const val IMAGEDIR: String = "imagesdir"
    public const val TOC: String = "toc"
    public const val ICONS: String = "icons"
    public const val SETANCHORS: String = "setanchors"
    public const val IDPREFIX: String = "idprefix"
    public const val IDSEPARATOR: String = "idseparator"
    public const val DOCINFO: String = "docinfo"
    public const val REVEALJS_THEME: String = "revealjs_theme"
    public const val REVEALJS_CUSTOMCSS: String = "revealjs_customcss"
    public const val REVEALJS_TRANSITION: String = "revealjs_transition"
    public const val REVEALJS_HISTORY: String = "revealjs_history"
    public const val REVEALJS_SLIDENUMBER: String = "revealjs_slideNumber"
    public const val REVEALJS_RTL: String = "revealjs_rtl"
}

/**
 * Value object describing the AsciiDoc + Reveal.js rendering attributes
 * applied to the `asciidoctorRevealJs` task.
 *
 * Pure data — no Gradle dependency. The Gradle adapter [RevealJsTaskRegistrar]
 * turns the [attributes] map into the `attributes(mapOf(...))` call.
 */
public data class RevealJsAttributesSpec(
    val attributes: Map<String, String>,
) {
    init {
        // Empty strings are allowed (Asciidoctor uses them to disable a flag),
        // but whitespace-only values are rejected as accidental blanks.
        require(attributes.values.none { it.isNotEmpty() && it.trim().isEmpty() }) {
            "attribute values must not be blank"
        }
    }

    /**
     * Returns a new spec with the supplied [overrides] applied on top of this
     * spec's [attributes]. Useful for a consumer overriding only the theme
     * while keeping the other defaults.
     */
    public fun withOverrides(overrides: Map<String, String>): RevealJsAttributesSpec = copy(attributes = attributes + overrides)

    public companion object {
        /**
         * Default rendering attributes used by [slider.SliderManager]:
         * coderay syntax highlighting, talaria.css custom CSS, black theme,
         * history + slide numbering enabled, left TOC, font icons, slide
         * anchor configuration.
         *
         * The dynamic `build-gradle` and `endpoint-url` attributes are NOT
         * included here — they are injected by the Gradle adapter
         * [RevealJsTaskRegistrar] because they depend on the consumer
         * project's layout (`endpoint-url` defaults to an empty neutral value
         * and is configurable through `slider { endpointUrl }`).
         */
        public val DEFAULT: RevealJsAttributesSpec =
            RevealJsAttributesSpec(
                attributes =
                    mapOf(
                        RevealJsAttributeKeys.SOURCE_HIGHLIGHTER to "coderay",
                        RevealJsAttributeKeys.CODERAY_CSS to "style",
                        RevealJsAttributeKeys.IMAGEDIR to "./images",
                        RevealJsAttributeKeys.TOC to "left",
                        RevealJsAttributeKeys.ICONS to "font",
                        RevealJsAttributeKeys.SETANCHORS to "",
                        RevealJsAttributeKeys.IDPREFIX to "slide-",
                        RevealJsAttributeKeys.IDSEPARATOR to "-",
                        RevealJsAttributeKeys.DOCINFO to "shared",
                        RevealJsAttributeKeys.REVEALJS_THEME to "black",
                        RevealJsAttributeKeys.REVEALJS_CUSTOMCSS to "talaria.css",
                        RevealJsAttributeKeys.REVEALJS_TRANSITION to "slide",
                        RevealJsAttributeKeys.REVEALJS_HISTORY to "true",
                        RevealJsAttributeKeys.REVEALJS_SLIDENUMBER to "true",
                    ),
            )
    }
}

/**
 * Value object describing the Reveal.js output directory
 * (`<buildDir>/docs/asciidocRevealJs`).
 */
public data class RevealJsOutputDir(
    val buildDir: File,
) {
    init {
        require(buildDir.path.isNotBlank()) { "buildDir must not be blank" }
    }

    /**
     * Resolves the concrete output directory file.
     */
    public fun asFile(): File = buildDir.resolve("docs").resolve("asciidocRevealJs")
}

/**
 * Value object describing the slide source directory
 * (`<projectDir>/slides/misc`).
 */
public data class SlideSourceDir(
    val projectDir: File,
) {
    init {
        require(projectDir.path.isNotBlank()) { "projectDir must not be blank" }
    }

    /**
     * Resolves the concrete source directory file.
     */
    public fun asFile(): File = projectDir.resolve("slides").resolve("misc")

    /**
     * Resolves the images/ subdirectory under the source dir.
     */
    public fun imagesDir(): File = asFile().resolve("images")
}

/**
 * Value object describing a single slide presentation metadata entry
 * (name + generated HTML filename).
 */
public data class SlideMetadata(
    val name: String,
    val filename: String,
    val title: String = "",
    val description: String = "",
    val language: String = "",
    val date: String = "",
    val tags: List<String> = emptyList(),
    val thumbnail: String = "",
) {
    init {
        require(name.isNotBlank()) { "name must not be blank" }
        require(filename.isNotBlank()) { "filename must not be blank" }
    }
}

/**
 * Domain service that scans a directory for `.adoc` files and returns the
 * corresponding [SlideMetadata] list, sorted by name.
 *
 * Pure — no Gradle dependency. Returns an empty list when the directory does
 * not exist or contains no `.adoc` files.
 */
public object SlideMetadataScanner {
    private val ATTRIBUTE = Regex("""^:([A-Za-z0-9_-]+):\s*(.*)$""")

    /**
     * Recursively scans [dir] and returns the sorted slide metadata list with
     * rich metadata parsed from the AsciiDoc header attributes (`:description:`,
     * `:lang:`, `:tags:`, `:date:`, `:thumbnail:`) and the document title.
     */
    public fun scan(dir: File): List<SlideMetadata> {
        if (!dir.exists() || !dir.isDirectory) return emptyList()
        return dir
            .walkTopDown()
            // Leading-underscore files are AsciiDoc include fragments/partials,
            // not standalone decks: they have no rendered HTML and would produce
            // dead hub cards.
            .filter { file -> file.isFile && file.extension == "adoc" && !file.name.startsWith("_") }
            .map { file -> metadata(dir, file) }
            .sortedBy { it.name }
            .toList()
    }

    private fun metadata(
        root: File,
        file: File,
    ): SlideMetadata {
        val relative = file.relativeTo(root).invariantSeparatorsPath
        val name = relative.removeSuffix(".adoc")
        val lines = file.readLines()
        val title =
            lines
                .firstOrNull { line -> line.startsWith("= ") && !line.startsWith("== ") }
                ?.removePrefix("= ")
                ?.trim()
                .orEmpty()
        val attributes =
            lines
                .mapNotNull { line -> ATTRIBUTE.matchEntire(line.trim()) }
                .associate { match -> match.groupValues[1].lowercase() to match.groupValues[2].trim() }
        val tags =
            attributes["tags"]
                ?.split(',', ';')
                ?.map { tag -> tag.trim() }
                ?.filter { tag -> tag.isNotEmpty() }
                .orEmpty()
        val thumbnail =
            attributes["thumbnail"]?.takeIf { it.isNotBlank() }
                ?: findThumbnail(root, file)
        return SlideMetadata(
            name = name,
            filename = "$name.html",
            title = title,
            description = attributes["description"].orEmpty(),
            language =
                attributes["lang"]
                    ?: attributes["language"]
                    ?: DeckVariantLayout.languageOf("$name.html").orEmpty(),
            date = attributes["date"].orEmpty(),
            tags = tags,
            thumbnail = thumbnail,
        )
    }

    private fun findThumbnail(
        root: File,
        file: File,
    ): String {
        val base = file.nameWithoutExtension
        val candidates = listOf("images/$base.png", "images/$base.jpg", "images/$base.svg", "$base-thumb.png")
        return candidates.firstOrNull { candidate -> root.resolve(candidate).isFile }.orEmpty()
    }
}

/**
 * Domain service that serialises a list of [SlideMetadata] into the
 * `slides.json` dashboard payload.
 *
 * Pure — no Gradle dependency, no external JSON library. Renders a compact
 * JSON array with one object per slide.
 */
public object DashboardJsonSerializer {
    /**
     * Serialises [slides] into the `slides.json` payload.
     */
    public fun serialize(slides: List<SlideMetadata>): String {
        if (slides.isEmpty()) return "[]"
        return buildString {
            appendLine("[")
            slides.forEachIndexed { index, slide ->
                append("  {")
                append("\"name\": \"")
                append(escape(slide.name))
                append("\", ")
                append("\"filename\": \"")
                append(escape(slide.filename))
                append("\"")
                appendOptional("title", slide.title)
                appendOptional("description", slide.description)
                appendOptional("language", slide.language)
                appendOptional("date", slide.date)
                if (slide.tags.isNotEmpty()) {
                    append(", \"tags\": [")
                    append(slide.tags.joinToString(", ") { tag -> "\"${escape(tag)}\"" })
                    append("]")
                }
                appendOptional("thumbnail", slide.thumbnail)
                append("}")
                if (index < slides.size - 1) append(",")
                appendLine()
            }
            append("]")
        }
    }

    private fun StringBuilder.appendOptional(
        key: String,
        value: String,
    ) {
        if (value.isNotBlank()) append(", \"$key\": \"${escape(value)}\"")
    }

    private fun escape(value: String): String =
        value
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\n", "\\n")
}

/**
 * Value object describing the target output directory to clean before a
 * fresh `asciidoctorRevealJs` run.
 *
 * Reports the deletions performed via [CleanReport] so the Gradle adapter can
 * log a concise summary.
 */
public data class CleanBuildTarget(
    val outputDir: File,
) {
    /**
     * Collects and deletes the artifacts under [outputDir]:
     * - `slides.json` file
     * - `images/` directory (recursive)
     * - all top-level `.html` files
     *
     * Other files (CSS, data) are preserved. Returns a [CleanReport]
     * describing what was deleted. Safe to call when [outputDir] does not
     * exist — returns an all-false report.
     */
    public fun collect(): CleanReport {
        if (!outputDir.exists() || !outputDir.isDirectory) {
            return CleanReport(
                slidesJsonDeleted = false,
                imagesDirDeleted = false,
                htmlFilesDeleted = emptyList(),
            )
        }
        val slidesJsonDeleted =
            outputDir.resolve("slides.json").let { f ->
                if (f.exists()) {
                    f.delete()
                } else {
                    false
                }
            }
        val imagesDirDeleted =
            outputDir.resolve("images").let { d ->
                if (d.exists() && d.isDirectory) {
                    d.deleteRecursively()
                } else {
                    false
                }
            }
        val htmlFiles =
            outputDir
                .listFiles { f ->
                    f.isFile && f.name.endsWith(".html")
                }?.filter { f -> f.delete() } ?: emptyList()
        return CleanReport(
            slidesJsonDeleted = slidesJsonDeleted,
            imagesDirDeleted = imagesDirDeleted,
            htmlFilesDeleted = htmlFiles.map { it.name },
        )
    }
}

/**
 * Report of the deletions performed by [CleanBuildTarget.collect].
 */
public data class CleanReport(
    val slidesJsonDeleted: Boolean,
    val imagesDirDeleted: Boolean,
    val htmlFilesDeleted: List<String>,
) {
    /**
     * Total number of artifacts deleted (slides.json + images dir + html files).
     */
    public fun cleanedCount(): Int =
        (if (slidesJsonDeleted) 1 else 0) +
            (if (imagesDirDeleted) 1 else 0) +
            htmlFilesDeleted.size
}
