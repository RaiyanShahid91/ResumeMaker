package co.resume.ui.viewmodel

import org.junit.Assert.assertEquals
import org.junit.Test

class InterviewQuestionParseTest {
    @Test
    fun parsesAndTrims() {
        val q = InterviewPrepViewModel.parseQuestions("""{"questions":[" A? ","","B?"]}""")
        assertEquals(listOf("A?", "B?"), q)
    }

    @Test
    fun badJsonGivesEmpty() {
        assertEquals(emptyList<String>(), InterviewPrepViewModel.parseQuestions("nope"))
    }
}
