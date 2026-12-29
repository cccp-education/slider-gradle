package slider.lint

public enum class DeckLintCode {
    BROKEN_INCLUDE,
    BROKEN_IMAGE,
    BROKEN_LINK,
    BROKEN_XREF,
    DUPLICATE_ANCHOR,
    ASCIIDOCTOR_WARNING,
    MISSING_IMAGE_ALT,
    SLIDE_CONTENT_TOO_DENSE,
    CODE_BLOCK_TOO_TALL,
    CODE_LINE_TOO_LONG,
    CONTRAST,
    RENDER_AUDIT,
}

public data class DeckLintFinding(
    val code: DeckLintCode,
    val deck: String,
    val line: Int?,
    val message: String,
) {
    public fun render(): String = "$deck${line?.let { ":$it" }.orEmpty()} $code $message"
}

public data class DeckLintReport(
    val findings: List<DeckLintFinding>,
) {
    public fun render(): String {
        val header = "deck-lint: ${findings.size} finding(s)"
        if (findings.isEmpty()) return "$header\n"
        return (listOf(header) + findings.map { it.render() }).joinToString("\n", postfix = "\n")
    }

    public fun toJson(): String {
        val entries =
            findings.joinToString(",") { finding ->
                val line = finding.line?.toString() ?: "null"
                "{\"code\":\"${finding.code.name}\",\"deck\":\"${escapeJson(finding.deck)}\"," +
                    "\"line\":$line,\"message\":\"${escapeJson(finding.message)}\"}"
            }
        return "{\"findingCount\":${findings.size},\"findings\":[$entries]}"
    }

    private fun escapeJson(value: String): String =
        buildString {
            value.forEach { char ->
                when (char) {
                    '\\' -> append("\\\\")
                    '"' -> append("\\\"")
                    '\n' -> append("\\n")
                    '\r' -> append("\\r")
                    '\t' -> append("\\t")
                    else -> append(char)
                }
            }
        }
}

/**
 * Author-side lint rules for AsciiDoc decks: broken includes, images, links and
 * cross-references, duplicate explicit anchors. Pure filesystem/text logic
 * (no Gradle), usable from tasks and tests.
 */
public object DeckAuthorLinter {
    private val INCLUDE = Regex("""^\s*include::([^\[]+)\[[^\]]*]\s*$""")
    private val IMAGE = Regex("""image::?([^\[\s]+)\[[^\]]*]""")
    private val LINK = Regex("""link:([^\[\s]+)\[[^\]]*]""")
    private val XREF = Regex("""xref:([^\[\s]+)\[[^\]]*]""")
    private val ANGLE_XREF = Regex("""<<([^>,]+)(?:,[^>]*)?>>""")
    private val EXPLICIT_ANCHOR_BLOCK = Regex("""^\s*\[\[([A-Za-z0-9_.:-]+)(?:,[^\]]*)?]]""")
    private val EXPLICIT_ANCHOR_ID = Regex("""^\s*\[#([A-Za-z0-9_.:-]+)""")
    private val INLINE_ANCHOR = Regex("""anchor:([A-Za-z0-9_.:-]+)\[""")
    private val HEADING = Regex("""^\s*(={2,})\s+(.+)$""")
    private val IMAGESDIR = Regex("""^:imagesdir:\s*(.+)$""")
    private val DELIMITER = Regex("""^\s*(-{4,}|\.{4,}|/{4,})\s*$""")
    private val ATTR_REF = Regex("""\{[^}]+}""")

    public fun lint(
        deckFile: java.io.File,
        sourceRoot: java.io.File,
    ): List<DeckLintFinding> = lint(deckFile, sourceRoot, deckFile.readText(), mutableSetOf())

    private fun lint(
        deckFile: java.io.File,
        sourceRoot: java.io.File,
        text: String,
        visited: MutableSet<String>,
    ): List<DeckLintFinding> {
        val deckName = deckFile.name
        val findings = mutableListOf<DeckLintFinding>()
        val anchors = mutableMapOf<String, Int?>()
        collectAnchors(deckFile, sourceRoot, text, anchors, visited, mutableSetOf())
        val imagesMatch = IMAGESDIR.find(text)
        val rawImagesDir = imagesMatch?.groupValues?.get(1)?.trim()
        val imagesDir = rawImagesDir?.trim('"') ?: "./images"

        var inListing = false
        var inCommentBlock = false
        text.lines().forEachIndexed { index, raw ->
            val lineNo = index + 1
            val line = raw.trim()
            if (DELIMITER.matches(raw)) {
                if (line.startsWith("/")) {
                    inCommentBlock = !inCommentBlock
                } else {
                    inListing = !inListing
                }
                return@forEachIndexed
            }
            if (inListing || inCommentBlock || line.startsWith("//") || line.isBlank()) return@forEachIndexed

            INCLUDE.find(raw)?.let { match ->
                val target = match.groupValues[1].trim()
                if (isCheckableTarget(target)) {
                    val resolved = resolveFile(target, deckFile.parentFile, sourceRoot)
                    if (resolved == null || !resolved.isFile) {
                        findings += DeckLintFinding(DeckLintCode.BROKEN_INCLUDE, deckName, lineNo, target)
                    }
                }
            }
            IMAGE.findAll(raw).forEach { match ->
                val target = match.groupValues[1].trim()
                if (isCheckableImage(target) && resolveImage(target, imagesDir, deckFile.parentFile, sourceRoot) == null) {
                    findings += DeckLintFinding(DeckLintCode.BROKEN_IMAGE, deckName, lineNo, target)
                }
            }
            LINK.findAll(raw).forEach { match ->
                val target = match.groupValues[1].trim()
                checkLink(target, deckName, lineNo, deckFile.parentFile, sourceRoot, anchors, findings, DeckLintCode.BROKEN_LINK, false)
            }
            XREF.findAll(raw).forEach { match ->
                val target = match.groupValues[1].trim()
                checkLink(target, deckName, lineNo, deckFile.parentFile, sourceRoot, anchors, findings, DeckLintCode.BROKEN_XREF, false)
            }
            ANGLE_XREF.findAll(raw).forEach { match ->
                val target = match.groupValues[1].trim()
                checkLink(target, deckName, lineNo, deckFile.parentFile, sourceRoot, anchors, findings, DeckLintCode.BROKEN_XREF, true)
            }

            // Duplicate explicit anchors on this line.
            val explicit =
                listOfNotNull(
                    EXPLICIT_ANCHOR_BLOCK.find(raw)?.groupValues?.get(1),
                    EXPLICIT_ANCHOR_ID.find(raw)?.groupValues?.get(1),
                ) + INLINE_ANCHOR.findAll(raw).map { it.groupValues[1] }
            explicit.forEach { id ->
                val previous = anchors[id]
                if (previous != null && previous != lineNo) {
                    val duplicate =
                        DeckLintFinding(
                            DeckLintCode.DUPLICATE_ANCHOR,
                            deckName,
                            lineNo,
                            "anchor '$id' also declared at line $previous",
                        )
                    findings += duplicate
                }
            }
        }
        return findings
    }

    private fun collectAnchors(
        deckFile: java.io.File,
        sourceRoot: java.io.File,
        text: String,
        anchors: MutableMap<String, Int?>,
        visited: MutableSet<String>,
        includeStack: MutableSet<String>,
    ) {
        val key = deckFile.canonicalPath
        if (!visited.add(key)) return
        if (!includeStack.add(key)) return
        var inListing = false
        var inCommentBlock = false
        text.lines().forEachIndexed { index, raw ->
            val lineNo = index + 1
            val line = raw.trim()
            if (DELIMITER.matches(raw)) {
                if (line.startsWith("/")) {
                    inCommentBlock = !inCommentBlock
                } else {
                    inListing = !inListing
                }
                return@forEachIndexed
            }
            if (inListing || inCommentBlock || line.startsWith("//")) return@forEachIndexed
            val explicitIds =
                listOfNotNull(
                    EXPLICIT_ANCHOR_BLOCK.find(raw)?.groupValues?.get(1),
                    EXPLICIT_ANCHOR_ID.find(raw)?.groupValues?.get(1),
                )
            explicitIds.forEach { id -> anchors.putIfAbsent(id, lineNo) }
            INLINE_ANCHOR.findAll(raw).forEach { match -> anchors.putIfAbsent(match.groupValues[1], lineNo) }
            HEADING.find(raw)?.let { match ->
                anchors.putIfAbsent(slug(match.groupValues[2]), lineNo)
            }
            INCLUDE.find(raw)?.let { match ->
                val target = match.groupValues[1].trim()
                if (isCheckableTarget(target)) {
                    val resolved = resolveFile(target, deckFile.parentFile, sourceRoot)
                    if (resolved != null && resolved.isFile) {
                        collectAnchors(resolved, sourceRoot, resolved.readText(), anchors, visited, includeStack)
                    }
                }
            }
        }
        includeStack.remove(key)
    }

    private fun checkLink(
        target: String,
        deckName: String,
        lineNo: Int,
        deckDir: java.io.File?,
        sourceRoot: java.io.File,
        anchors: Map<String, Int?>,
        findings: MutableList<DeckLintFinding>,
        code: DeckLintCode,
        angleSyntax: Boolean,
    ) {
        if (target.isBlank() || target.startsWith("http://") || target.startsWith("https://") || target.startsWith("mailto:")) return
        if (target.contains("{") && target.contains("}")) return
        val hash = target.indexOf('#')
        val filePart = if (hash >= 0) target.substring(0, hash) else target
        val anchorPart = if (hash >= 0) target.substring(hash + 1) else null
        val targetAnchors: Map<String, Int?>
        if (filePart.isNotBlank() && !(angleSyntax && hash < 0)) {
            val resolved = resolveFile(filePart, deckDir, sourceRoot)
            if (resolved == null || !resolved.isFile) {
                if (angleSyntax && anchors.containsKey(target)) return
                findings += DeckLintFinding(code, deckName, lineNo, target)
                return
            }
            targetAnchors = anchorsOf(resolved, sourceRoot)
        } else {
            targetAnchors = anchors
        }
        val anchorToCheck =
            when {
                hash >= 0 -> anchorPart
                angleSyntax -> target
                else -> null
            }
        if (anchorToCheck != null && anchorToCheck.isNotBlank() && !targetAnchors.containsKey(anchorToCheck)) {
            findings += DeckLintFinding(code, deckName, lineNo, target)
        }
    }

    private fun anchorsOf(
        file: java.io.File,
        sourceRoot: java.io.File,
    ): Map<String, Int?> {
        val anchors = mutableMapOf<String, Int?>()
        collectAnchors(file, sourceRoot, file.readText(), anchors, mutableSetOf(), mutableSetOf())
        return anchors
    }

    private fun resolveFile(
        target: String,
        deckDir: java.io.File?,
        sourceRoot: java.io.File,
    ): java.io.File? {
        val clean = target.trim().removePrefix("./")
        val candidates =
            listOfNotNull(
                deckDir?.resolve(clean),
                sourceRoot.resolve(clean),
                java.io.File(sourceRoot, clean),
            )
        return candidates.firstOrNull { it.exists() }
    }

    private fun resolveImage(
        target: String,
        imagesDir: String,
        deckDir: java.io.File?,
        sourceRoot: java.io.File,
    ): java.io.File? {
        val clean = target.trim().removePrefix("./")
        val imageDirs =
            listOf(
                java.io.File(sourceRoot, imagesDir),
                java.io.File(sourceRoot, "images"),
                deckDir?.resolve(imagesDir) ?: java.io.File(sourceRoot, imagesDir),
                deckDir?.resolve("images") ?: java.io.File(sourceRoot, "images"),
            )
        val candidates =
            listOfNotNull(deckDir?.resolve(clean)) +
                imageDirs.map { it.resolve(clean) } +
                sourceRoot.resolve(clean)
        return candidates.firstOrNull { it.exists() }
    }

    private fun isCheckableTarget(target: String): Boolean =
        target.isNotBlank() &&
            !target.startsWith("http://") &&
            !target.startsWith("https://") &&
            !ATTR_REF.containsMatchIn(target)

    private fun isCheckableImage(target: String): Boolean =
        target.isNotBlank() &&
            !target.startsWith("http://") &&
            !target.startsWith("https://") &&
            !target.startsWith("data:") &&
            !ATTR_REF.containsMatchIn(target)

    private fun slug(title: String): String =
        "_" +
            title
                .lowercase()
                .replace(Regex("[^a-z0-9]+"), "_")
                .trim('_')
}
