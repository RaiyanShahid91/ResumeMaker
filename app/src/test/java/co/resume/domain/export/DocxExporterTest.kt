package co.resume.domain.export

import co.resume.data.local.entity.ResumeEntity
import co.resume.data.local.entity.ResumeWithDetails
import co.resume.data.local.entity.SkillEntity
import co.resume.data.local.entity.WorkExperienceEntity
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipInputStream
import javax.xml.parsers.DocumentBuilderFactory

class DocxExporterTest {

    private val resume = ResumeWithDetails(
        resume = ResumeEntity(
            name = "Asha <Test> & Co", designation = "Developer", email = "asha@example.com",
            objective = "Builds **fast** apps.\u0001", accentColorHex = "#AA3300",
            hiddenSections = "skills"
        ),
        workExperience = listOf(
            WorkExperienceEntity(
                resumeId = 0, orderIndex = 0, jobTitle = "Engineer", company = "Acme",
                durationFrom = "2020", durationTo = "Present", description = "- Shipped it\n- *Fixed* it\n1. First"
            )
        ),
        skills = listOf(SkillEntity(resumeId = 0, orderIndex = 0, skillName = "HiddenSkill"))
    )

    @Test
    fun writesWellFormedPartsWithTheResumeContent() {
        val bytes = ByteArrayOutputStream().also { DocxExporter.write(resume, it) }.toByteArray()
        System.getProperty("java.io.tmpdir")?.let { File(it, "docx-exporter-test.docx").writeBytes(bytes) }

        val parts = mutableMapOf<String, String>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                parts[entry.name] = zip.readBytes().toString(Charsets.UTF_8)
            }
        }
        val parser = DocumentBuilderFactory.newInstance().newDocumentBuilder()
        parts.values.forEach { parser.parse(ByteArrayInputStream(it.toByteArray())) }

        val document = parts.getValue("word/document.xml")
        listOf("Asha &lt;Test&gt; &amp; Co", "Work Experience", "Engineer", "Shipped it", "1. ").forEach {
            assertTrue(it, document.contains(it))
        }
        assertFalse(document.contains("HiddenSkill"))
        assertTrue(parts.getValue("word/styles.xml").contains("AA3300"))
    }
}
