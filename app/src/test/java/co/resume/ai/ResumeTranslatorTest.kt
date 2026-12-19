package co.resume.ai

import co.resume.data.local.entity.ResumeEntity
import co.resume.data.local.entity.ResumeWithDetails
import co.resume.data.local.entity.WorkExperienceEntity
import co.resume.domain.engine.SectionContentBuilder
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test

class ResumeTranslatorTest {

    private val resume = ResumeWithDetails(
        resume = ResumeEntity(name = "Asha", objective = "I build apps"),
        workExperience = listOf(WorkExperienceEntity(resumeId = 0, orderIndex = 0, jobTitle = "Engineer", company = "Acme"))
    )

    @Test
    fun translatesTextAndHeadingsButKeepsNames() {
        val result = ResumeTranslator.apply(resume, "de", JSONObject("""{"objective":"Ich baue Apps","work0.title":"Ingenieur"}"""))
        assertEquals("Asha", result.resume.name)
        assertEquals("Acme", result.workExperience[0].company)
        assertEquals("Ingenieur", result.workExperience[0].jobTitle)
        assertEquals(listOf("Profil", "Berufserfahrung"), SectionContentBuilder.build(result).map { it.heading })
    }

    @Test(expected = IllegalStateException::class)
    fun rejectsAnIncompleteTranslation() {
        ResumeTranslator.apply(resume, "de", JSONObject("""{"objective":"Ich baue Apps"}"""))
    }
}
