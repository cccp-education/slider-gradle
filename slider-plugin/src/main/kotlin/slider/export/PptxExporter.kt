package slider.export

import slider.content.AsciidocContentParser
import slider.content.SlideContent
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Pure PPTX exporter (Open XML Presentation) — builds a minimal valid package
 * from AsciiDoc slide content without any external dependency. Each slide gets
 * a title placeholder and a content placeholder (paragraphs, subtitles and
 * bullet lists); speaker notes are intentionally omitted from the v1 deck.
 */
public object PptxExporter {
    private const val NS_A = "http://schemas.openxmlformats.org/drawingml/2006/main"
    private const val NS_R = "http://schemas.openxmlformats.org/officeDocument/2006/relationships"
    private const val NS_P = "http://schemas.openxmlformats.org/presentationml/2006/main"
    private const val REL_NS = "http://schemas.openxmlformats.org/package/2006/relationships"
    private const val CT_NS = "http://schemas.openxmlformats.org/package/2006/content-types"
    private const val OFFICE_DOC_REL = "http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument"
    private const val SLIDE_REL = "http://schemas.openxmlformats.org/officeDocument/2006/relationships/slide"
    private const val MASTER_REL = "http://schemas.openxmlformats.org/officeDocument/2006/relationships/slideMaster"
    private const val LAYOUT_REL = "http://schemas.openxmlformats.org/officeDocument/2006/relationships/slideLayout"
    private const val THEME_REL = "http://schemas.openxmlformats.org/officeDocument/2006/relationships/theme"

    public fun export(
        sourceAdoc: File,
        outputPptx: File,
    ) {
        val text = sourceAdoc.readText()
        val title =
            text
                .lineSequence()
                .firstOrNull { it.startsWith("= ") && !it.startsWith("== ") }
                ?.removePrefix("= ")
                ?.trim()
        val parsed = if (text.isBlank()) emptyList() else AsciidocContentParser.parseDeck(text)
        write(title ?: sourceAdoc.nameWithoutExtension, parsed, outputPptx)
    }

    public fun exportTitle(
        deckName: String,
        outputPptx: File,
    ) {
        write(deckName, emptyList(), outputPptx)
    }

    private fun write(
        title: String,
        slides: List<SlideContent>,
        outputPptx: File,
    ) {
        outputPptx.parentFile?.mkdirs()
        val slideParts = mutableListOf<List<String>>()
        slideParts += listOf(title)
        slides.forEach { slide ->
            val lines = mutableListOf<String>()
            lines += slide.subtitles
            lines += slide.paragraphs
            slide.lists.forEach { list -> lines += list.map { "• $it" } }
            slideParts += lines.ifEmpty { listOf("") }
        }
        val slideTitles = listOf(title) + slides.map { it.title }
        ZipOutputStream(outputPptx.outputStream()).use { zip ->
            put(zip, "[Content_Types].xml", contentTypes(slideParts.size))
            put(zip, "_rels/.rels", rootRels())
            put(zip, "ppt/presentation.xml", presentation(slideParts.size))
            put(zip, "ppt/_rels/presentation.xml.rels", presentationRels(slideParts.size))
            put(zip, "ppt/slideMasters/slideMaster1.xml", slideMaster())
            put(zip, "ppt/slideMasters/_rels/slideMaster1.xml.rels", slideMasterRels())
            put(zip, "ppt/slideLayouts/slideLayout1.xml", slideLayout())
            put(zip, "ppt/slideLayouts/_rels/slideLayout1.xml.rels", slideLayoutRels())
            put(zip, "ppt/theme/theme1.xml", theme())
            slideTitles.forEachIndexed { index, slideTitle ->
                val number = index + 1
                put(zip, "ppt/slides/slide$number.xml", slide(slideTitle, slideParts[index]))
                put(zip, "ppt/slides/_rels/slide$number.xml.rels", slideRels())
            }
        }
    }

    private fun put(
        zip: ZipOutputStream,
        name: String,
        content: String,
    ) {
        val entry = ZipEntry(name).apply { time = 0L }
        zip.putNextEntry(entry)
        zip.write(content.toByteArray(Charsets.UTF_8))
        zip.closeEntry()
    }

    private fun contentTypes(slideCount: Int): String =
        buildString {
            append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
            append("""<Types xmlns="$CT_NS">""")
            append("""<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>""")
            append("""<Default Extension="xml" ContentType="application/xml"/>""")
            append(
                """<Override PartName="/ppt/presentation.xml" """ +
                    """ContentType="application/vnd.openxmlformats-officedocument.presentationml.presentation.main+xml"/>""",
            )
            append(
                """<Override PartName="/ppt/slideMasters/slideMaster1.xml" """ +
                    """ContentType="application/vnd.openxmlformats-officedocument.presentationml.slideMaster+xml"/>""",
            )
            append(
                """<Override PartName="/ppt/slideLayouts/slideLayout1.xml" """ +
                    """ContentType="application/vnd.openxmlformats-officedocument.presentationml.slideLayout+xml"/>""",
            )
            append(
                """<Override PartName="/ppt/theme/theme1.xml" """ +
                    """ContentType="application/vnd.openxmlformats-officedocument.theme+xml"/>""",
            )
            for (number in 1..slideCount) {
                append(
                    """<Override PartName="/ppt/slides/slide$number.xml" """ +
                        """ContentType="application/vnd.openxmlformats-officedocument.presentationml.slide+xml"/>""",
                )
            }
            append("</Types>")
        }

    private fun rootRels(): String =
        """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""" +
            """<Relationships xmlns="$REL_NS">""" +
            """<Relationship Id="rId1" Type="$OFFICE_DOC_REL" Target="ppt/presentation.xml"/>""" +
            "</Relationships>"

    private fun presentation(slideCount: Int): String =
        buildString {
            append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
            append("""<p:presentation xmlns:a="$NS_A" xmlns:r="$NS_R" xmlns:p="$NS_P">""")
            append("""<p:sldMasterIdLst><p:sldMasterId id="2147483648" r:id="rId1"/></p:sldMasterIdLst>""")
            append("<p:sldIdLst>")
            for (number in 1..slideCount) {
                append("""<p:sldId id="${255 + number}" r:id="rId${number + 1}"/>""")
            }
            append("</p:sldIdLst>")
            append("""<p:sldSz cx="12192000" cy="6858000" type="screen16x9"/>""")
            append("""<p:notesSz cx="6858000" cy="9144000"/>""")
            append("</p:presentation>")
        }

    private fun presentationRels(slideCount: Int): String =
        buildString {
            append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
            append("""<Relationships xmlns="$REL_NS">""")
            append("""<Relationship Id="rId1" Type="$MASTER_REL" Target="slideMasters/slideMaster1.xml"/>""")
            for (number in 1..slideCount) {
                append("""<Relationship Id="rId${number + 1}" Type="$SLIDE_REL" Target="slides/slide$number.xml"/>""")
            }
            append("</Relationships>")
        }

    private fun slideMaster(): String =
        """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""" +
            """<p:sldMaster xmlns:a="$NS_A" xmlns:r="$NS_R" xmlns:p="$NS_P">""" +
            """<p:cSld><p:bg><p:bgPr><a:solidFill><a:srgbClr val="FFFFFF"/></a:solidFill>""" +
            """<a:effectLst/></p:bgPr></p:bg><p:spTree>""" +
            """<p:nvGrpSpPr><p:cNvPr id="1" name=""/><p:cNvGrpSpPr/><p:nvPr/></p:nvGrpSpPr>""" +
            """<p:grpSpPr><a:xfrm><a:off x="0" y="0"/><a:ext cx="0" cy="0"/>""" +
            """<a:chOff x="0" y="0"/><a:chExt cx="0" cy="0"/></a:xfrm></p:grpSpPr>""" +
            """</p:spTree></p:cSld>""" +
            """<p:clrMap bg1="lt1" tx1="dk1" bg2="lt2" tx2="dk2" accent1="accent1" """ +
            """accent2="accent2" accent3="accent3" accent4="accent4" accent5="accent5" """ +
            """accent6="accent6" hlink="hlink" folHlink="folHlink"/>""" +
            """<p:sldLayoutIdLst><p:sldLayoutId id="2147483649" r:id="rId1"/></p:sldLayoutIdLst>""" +
            """<p:txStyles><p:titleStyle><a:lvl1pPr algn="l"><a:defRPr sz="4400" b="1">""" +
            """<a:solidFill><a:srgbClr val="000000"/></a:solidFill><a:latin typeface="Calibri"/>""" +
            """</a:defRPr></a:lvl1pPr></p:titleStyle><p:bodyStyle><a:lvl1pPr>""" +
            """<a:defRPr sz="2800"><a:solidFill><a:srgbClr val="000000"/></a:solidFill>""" +
            """<a:latin typeface="Calibri"/></a:defRPr></a:lvl1pPr></p:bodyStyle>""" +
            """<p:otherStyle/></p:txStyles></p:sldMaster>"""

    private fun slideMasterRels(): String =
        """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""" +
            """<Relationships xmlns="$REL_NS">""" +
            """<Relationship Id="rId1" Type="$LAYOUT_REL" Target="slideLayouts/slideLayout1.xml"/>""" +
            """<Relationship Id="rId2" Type="$THEME_REL" Target="theme/theme1.xml"/>""" +
            "</Relationships>"

    private fun slideLayout(): String =
        """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""" +
            """<p:sldLayout xmlns:a="$NS_A" xmlns:r="$NS_R" xmlns:p="$NS_P" type="blank" preserve="1">""" +
            """<p:cSld name="Blank"><p:spTree>""" +
            """<p:nvGrpSpPr><p:cNvPr id="1" name=""/><p:cNvGrpSpPr/><p:nvPr/></p:nvGrpSpPr>""" +
            """<p:grpSpPr><a:xfrm><a:off x="0" y="0"/><a:ext cx="0" cy="0"/>""" +
            """<a:chOff x="0" y="0"/><a:chExt cx="0" cy="0"/></a:xfrm></p:grpSpPr>""" +
            """</p:spTree></p:cSld><p:clrMapOvr><a:masterClrMapping/></p:clrMapOvr></p:sldLayout>"""

    private fun slideLayoutRels(): String =
        """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""" +
            """<Relationships xmlns="$REL_NS">""" +
            """<Relationship Id="rId1" Type="$MASTER_REL" Target="../slideMasters/slideMaster1.xml"/>""" +
            "</Relationships>"

    private fun slideRels(): String =
        """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""" +
            """<Relationships xmlns="$REL_NS">""" +
            """<Relationship Id="rId1" Type="$LAYOUT_REL" Target="../slideLayouts/slideLayout1.xml"/>""" +
            "</Relationships>"

    private fun slide(
        title: String,
        lines: List<String>,
    ): String =
        buildString {
            append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
            append("""<p:sld xmlns:a="$NS_A" xmlns:r="$NS_R" xmlns:p="$NS_P"><p:cSld><p:spTree>""")
            append("""<p:nvGrpSpPr><p:cNvPr id="1" name=""/><p:cNvGrpSpPr/><p:nvPr/></p:nvGrpSpPr>""")
            append("""<p:grpSpPr><a:xfrm><a:off x="0" y="0"/><a:ext cx="0" cy="0"/>""")
            append("""<a:chOff x="0" y="0"/><a:chExt cx="0" cy="0"/></a:xfrm></p:grpSpPr>""")
            append(titleShape(title))
            append(contentShape(lines))
            append("""</p:spTree></p:cSld><p:clrMapOvr><a:masterClrMapping/></p:clrMapOvr></p:sld>""")
        }

    private fun titleShape(title: String): String =
        """<p:sp><p:nvSpPr><p:cNvPr id="2" name="Title"/><p:cNvSpPr><a:spLocks noGrp="1"/></p:cNvSpPr>""" +
            """<p:nvPr><p:ph type="title"/></p:nvPr></p:nvSpPr><p:spPr>""" +
            """<a:xfrm><a:off x="838200" y="365125"/><a:ext cx="10515600" cy="1325563"/></a:xfrm>""" +
            """<a:prstGeom prst="rect"><a:avLst/></a:prstGeom></p:spPr><p:txBody><a:bodyPr/>""" +
            """<a:lstStyle/><a:p><a:r><a:rPr lang="en-US" sz="3200" b="1"/>""" +
            """<a:t>${xmlEscape(title)}</a:t></a:r><a:endParaRPr lang="en-US"/></a:p></p:txBody></p:sp>"""

    private fun contentShape(lines: List<String>): String =
        buildString {
            append("""<p:sp><p:nvSpPr><p:cNvPr id="3" name="Content"/><p:cNvSpPr><a:spLocks noGrp="1"/></p:cNvSpPr>""")
            append("""<p:nvPr><p:ph idx="1"/></p:nvPr></p:nvSpPr><p:spPr>""")
            append("""<a:xfrm><a:off x="838200" y="1825625"/><a:ext cx="10515600" cy="4351338"/></a:xfrm>""")
            append("""<a:prstGeom prst="rect"><a:avLst/></a:prstGeom></p:spPr><p:txBody><a:bodyPr/>""")
            append("""<a:lstStyle/>""")
            lines.forEach { line ->
                append("""<a:p><a:r><a:rPr lang="en-US" sz="2000"/><a:t>${xmlEscape(line)}</a:t></a:r>""")
                append("""<a:endParaRPr lang="en-US"/></a:p>""")
            }
            append("</p:txBody></p:sp>")
        }

    private fun theme(): String =
        buildString {
            append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
            append("""<a:theme xmlns:a="$NS_A" name="Office"><a:themeElements>""")
            append("""<a:clrScheme name="Office">""")
            append("""<a:dk1><a:sysClr val="windowText" lastClr="000000"/></a:dk1>""")
            append("""<a:lt1><a:sysClr val="window" lastClr="FFFFFF"/></a:lt1>""")
            append("""<a:dk2><a:srgbClr val="44546A"/></a:dk2><a:lt2><a:srgbClr val="E7E6E6"/></a:lt2>""")
            append("""<a:accent1><a:srgbClr val="4472C4"/></a:accent1><a:accent2><a:srgbClr val="ED7D31"/></a:accent2>""")
            append("""<a:accent3><a:srgbClr val="A5A5A5"/></a:accent3><a:accent4><a:srgbClr val="FFC000"/></a:accent4>""")
            append("""<a:accent5><a:srgbClr val="5B9BD5"/></a:accent5><a:accent6><a:srgbClr val="70AD47"/></a:accent6>""")
            append("""<a:hlink><a:srgbClr val="0563C1"/></a:hlink><a:folHlink><a:srgbClr val="954F72"/></a:folHlink>""")
            append("""</a:clrScheme><a:fontScheme name="Office">""")
            append("""<a:majorFont><a:latin typeface="Calibri"/><a:ea typeface=""/><a:cs typeface=""/></a:majorFont>""")
            append("""<a:minorFont><a:latin typeface="Calibri"/><a:ea typeface=""/><a:cs typeface=""/></a:minorFont>""")
            append("""</a:fontScheme><a:fmtScheme name="Office">""")
            append("<a:fillStyleLst>")
            repeat(3) { append("""<a:solidFill><a:schemeClr val="phClr"/></a:solidFill>""") }
            append("</a:fillStyleLst><a:lnStyleLst>")
            repeat(3) {
                append("""<a:ln w="9525" cap="flat" cmpd="sng" algn="ctr"><a:solidFill>""")
                append("""<a:schemeClr val="phClr"/></a:solidFill><a:prstDash val="solid"/></a:ln>""")
            }
            append("</a:lnStyleLst><a:effectStyleLst>")
            repeat(3) { append("""<a:effectStyle><a:effectLst/></a:effectStyle>""") }
            append("</a:effectStyleLst><a:bgFillStyleLst>")
            repeat(3) { append("""<a:solidFill><a:schemeClr val="phClr"/></a:solidFill>""") }
            append("</a:bgFillStyleLst></a:fmtScheme></a:themeElements></a:theme>")
        }

    private fun xmlEscape(value: String): String =
        buildString {
            value.forEach { char ->
                when (char) {
                    '&' -> append("&amp;")
                    '<' -> append("&lt;")
                    '>' -> append("&gt;")
                    '"' -> append("&quot;")
                    '\'' -> append("&apos;")
                    else -> append(char)
                }
            }
        }
}
