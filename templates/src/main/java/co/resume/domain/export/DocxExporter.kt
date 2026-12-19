package co.resume.domain.export

import co.resume.data.local.entity.ResumeWithDetails
import co.resume.domain.engine.SectionContentBuilder
import co.resume.domain.engine.SectionEntry
import java.io.OutputStream
import java.text.Bidi
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Writes a resume as an editable Word document. A .docx is a zip of XML parts, so this needs no
 * library. The layout is deliberately a single column with real heading and list styles (easy to
 * edit and ATS-friendly) rather than a copy of the PDF template; section order and hidden sections
 * match the PDF because both come from [SectionContentBuilder]. Photo and signature are left out.
 */
object DocxExporter {

    private const val DEFAULT_ACCENT = "1F3864"

    fun write(resume: ResumeWithDetails, output: OutputStream) {
        ZipOutputStream(output).use { zip ->
            fun part(name: String, xml: String) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n$xml").toByteArray())
                zip.closeEntry()
            }
            part("[Content_Types].xml", CONTENT_TYPES)
            part("_rels/.rels", ROOT_RELS)
            part("word/_rels/document.xml.rels", DOCUMENT_RELS)
            part("word/styles.xml", styles(accentOf(resume)))
            part("word/numbering.xml", NUMBERING)
            part("word/document.xml", document(resume))
        }
    }

    private fun accentOf(resume: ResumeWithDetails): String =
        resume.resume.accentColorHex?.removePrefix("#")?.takeLast(6)
            ?.takeIf { it.matches(Regex("[0-9a-fA-F]{6}")) } ?: DEFAULT_ACCENT

    private fun document(details: ResumeWithDetails): String = buildString {
        val r = details.resume
        append("<w:document xmlns:w=\"$W\"><w:body>")
        paragraph("Title", r.name)
        paragraph("Subtitle", r.designation)
        paragraph(null, listOf(r.email, r.phone, r.address, r.qrLink).filter { it.isNotBlank() }.joinToString("  |  "))

        SectionContentBuilder.build(details).forEach { section ->
            paragraph("Heading1", section.heading)
            section.entries.forEach { entry(it) }
        }
        // A4 with 18 mm margins.
        append("<w:sectPr><w:pgSz w:w=\"11906\" w:h=\"16838\"/>")
        append("<w:pgMar w:top=\"1020\" w:right=\"1020\" w:bottom=\"1020\" w:left=\"1020\" w:header=\"0\" w:footer=\"0\" w:gutter=\"0\"/>")
        append("</w:sectPr></w:body></w:document>")
    }

    private fun StringBuilder.entry(entry: SectionEntry) {
        paragraph("Heading2", entry.titleLine.orEmpty())
        paragraph(null, listOfNotNull(entry.subtitleLine, entry.dateLine).filter { it.isNotBlank() }.joinToString("  |  "))
        entry.body.forEach { block ->
            when (block) {
                is RichBlock.Paragraph -> paragraph(null, block.spans)
                is RichBlock.BulletItem -> paragraph("ListBullet", block.spans)
                is RichBlock.NumberedItem -> paragraph(null, listOf(RichSpan("${block.index}. ")) + block.spans)
            }
        }
    }

    private fun StringBuilder.paragraph(style: String?, text: String) = paragraph(style, listOf(RichSpan(text)))

    /** Appends nothing for blank text, so missing fields don't leave empty lines. */
    private fun StringBuilder.paragraph(style: String?, spans: List<RichSpan>) {
        val text = spans.joinToString("") { it.text }
        if (text.isBlank()) return
        // Hebrew and Arabic need the paragraph and its runs marked right-to-left.
        val rtl = !Bidi(text, Bidi.DIRECTION_DEFAULT_LEFT_TO_RIGHT).baseIsLeftToRight()
        append("<w:p><w:pPr>")
        if (style != null) append("<w:pStyle w:val=\"$style\"/>")
        if (rtl) append("<w:bidi/>")
        append("</w:pPr>")
        spans.forEach { span ->
            append("<w:r><w:rPr>")
            if (span.bold) append("<w:b/><w:bCs/>")
            if (span.italic) append("<w:i/><w:iCs/>")
            if (rtl) append("<w:rtl/>")
            append("</w:rPr>")
            span.text.split("\n").forEachIndexed { index, line ->
                if (index > 0) append("<w:br/>")
                append("<w:t xml:space=\"preserve\">").append(escape(line)).append("</w:t>")
            }
            append("</w:r>")
        }
        append("</w:p>")
    }

    /** Escapes markup and drops control characters, any one of which makes Word reject the file. */
    private fun escape(value: String): String = buildString {
        value.forEach { c ->
            when {
                c == '&' -> append("&amp;")
                c == '<' -> append("&lt;")
                c == '>' -> append("&gt;")
                c == '\t' || (c >= ' ' && c != '\uFFFE' && c != '\uFFFF') -> append(c)
            }
        }
    }

    private const val W = "http://schemas.openxmlformats.org/wordprocessingml/2006/main"
    private const val OFFICE_RELS = "http://schemas.openxmlformats.org/officeDocument/2006/relationships"
    private const val WORD_TYPE = "application/vnd.openxmlformats-officedocument.wordprocessingml"

    private const val CONTENT_TYPES =
        "<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">" +
            "<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>" +
            "<Default Extension=\"xml\" ContentType=\"application/xml\"/>" +
            "<Override PartName=\"/word/document.xml\" ContentType=\"$WORD_TYPE.document.main+xml\"/>" +
            "<Override PartName=\"/word/styles.xml\" ContentType=\"$WORD_TYPE.styles+xml\"/>" +
            "<Override PartName=\"/word/numbering.xml\" ContentType=\"$WORD_TYPE.numbering+xml\"/>" +
            "</Types>"

    private const val ROOT_RELS =
        "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">" +
            "<Relationship Id=\"rId1\" Type=\"$OFFICE_RELS/officeDocument\" Target=\"word/document.xml\"/>" +
            "</Relationships>"

    private const val DOCUMENT_RELS =
        "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">" +
            "<Relationship Id=\"rId1\" Type=\"$OFFICE_RELS/styles\" Target=\"styles.xml\"/>" +
            "<Relationship Id=\"rId2\" Type=\"$OFFICE_RELS/numbering\" Target=\"numbering.xml\"/>" +
            "</Relationships>"

    private const val NUMBERING =
        "<w:numbering xmlns:w=\"$W\">" +
            "<w:abstractNum w:abstractNumId=\"0\"><w:lvl w:ilvl=\"0\">" +
            "<w:start w:val=\"1\"/><w:numFmt w:val=\"bullet\"/><w:lvlText w:val=\"•\"/>" +
            "<w:pPr><w:ind w:left=\"357\" w:hanging=\"357\"/></w:pPr>" +
            "</w:lvl></w:abstractNum>" +
            "<w:num w:numId=\"1\"><w:abstractNumId w:val=\"0\"/></w:num>" +
            "</w:numbering>"

    private fun styles(accent: String): String {
        fun style(id: String, name: String, paragraph: String, run: String) =
            "<w:style w:type=\"paragraph\" w:styleId=\"$id\"><w:name w:val=\"$name\"/><w:basedOn w:val=\"Normal\"/>" +
                "<w:next w:val=\"Normal\"/><w:qFormat/><w:pPr>$paragraph</w:pPr><w:rPr>$run</w:rPr></w:style>"
        val bold = "<w:b/><w:bCs/>"
        fun size(halfPoints: Int) = "<w:sz w:val=\"$halfPoints\"/><w:szCs w:val=\"$halfPoints\"/>"
        return "<w:styles xmlns:w=\"$W\">" +
            "<w:docDefaults><w:rPrDefault><w:rPr><w:rFonts w:ascii=\"Calibri\" w:hAnsi=\"Calibri\" w:cs=\"Arial\"/>" +
            "${size(21)}</w:rPr></w:rPrDefault><w:pPrDefault><w:pPr><w:spacing w:after=\"40\"/></w:pPr></w:pPrDefault></w:docDefaults>" +
            "<w:style w:type=\"paragraph\" w:default=\"1\" w:styleId=\"Normal\"><w:name w:val=\"Normal\"/></w:style>" +
            style("Title", "Title", "<w:spacing w:after=\"0\"/>", "$bold<w:color w:val=\"$accent\"/>${size(44)}") +
            style("Subtitle", "Subtitle", "", "<w:color w:val=\"$accent\"/>${size(26)}") +
            style(
                "Heading1", "heading 1",
                "<w:keepNext/><w:pBdr><w:bottom w:val=\"single\" w:sz=\"6\" w:space=\"2\" w:color=\"$accent\"/></w:pBdr>" +
                    "<w:spacing w:before=\"220\" w:after=\"100\"/><w:outlineLvl w:val=\"0\"/>",
                "$bold<w:caps/><w:color w:val=\"$accent\"/>${size(24)}"
            ) +
            style("Heading2", "heading 2", "<w:keepNext/><w:spacing w:before=\"100\" w:after=\"0\"/><w:outlineLvl w:val=\"1\"/>", "$bold${size(22)}") +
            style("ListBullet", "List Bullet", "<w:numPr><w:numId w:val=\"1\"/></w:numPr>", "") +
            "</w:styles>"
    }
}
