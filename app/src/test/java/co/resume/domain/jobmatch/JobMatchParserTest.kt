package co.resume.domain.jobmatch

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class JobMatchParserTest {

    @Test
    fun parsesFullResponse() {
        val r = JobMatchParser.parse(
            """{"matchScore":72,"matchedKeywords":["Kotlin"],"missingKeywords":["Docker","docker"," "],"tailoredObjective":" Hi "}"""
        )!!
        assertEquals(72, r.score)
        assertEquals(listOf("Kotlin"), r.matchedKeywords)
        assertEquals(listOf("Docker"), r.missingKeywords)
        assertEquals("Hi", r.tailoredObjective)
    }

    @Test
    fun clampsScoreAndToleratesMissingKeys() {
        val r = JobMatchParser.parse("""{"matchScore":150}""")!!
        assertEquals(100, r.score)
        assertEquals(emptyList<String>(), r.missingKeywords)
    }

    @Test
    fun nonJsonReturnsNull() {
        assertNull(JobMatchParser.parse("sorry, I can't"))
    }
}
