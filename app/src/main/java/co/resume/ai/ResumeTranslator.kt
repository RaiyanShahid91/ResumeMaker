package co.resume.ai

import co.resume.data.local.entity.ResumeWithDetails
import org.json.JSONObject

/**
 * Translates a resume's text. Only languages the PDF fonts can draw are offered: characters they
 * lack are dropped on export, which would leave a Hindi or Japanese resume mostly blank.
 */
object ResumeTranslator {

    /** Code to English name; the codes match SectionHeadings. */
    val languages = listOf(
        "en" to "English", "de" to "German", "es" to "Spanish", "fr" to "French",
        "it" to "Italian", "pt" to "Portuguese", "tr" to "Turkish"
    )

    suspend fun translate(resume: ResumeWithDetails, code: String): ResumeWithDetails {
        val language = languages.first { it.first == code }.second
        val source = JSONObject()
        mapText(resume) { key, text -> text.also { source.put(key, it) } }
        check(source.length() > 0) { "There is no text to translate yet" }

        val prompt = """
            Translate the values of this JSON object, taken from a resume, into $language.
            Return ONLY a JSON object with exactly the same keys.
            Keep line breaks, "- " and "1. " list markers and ** or * formatting as they are.
            Keep names of people, companies, universities, products and technologies unchanged.
            Never add, remove or embellish information.

            $source
        """.trimIndent()
        val maxTokens = (source.toString().length / 2 + 1200).coerceIn(2000, 6000)
        return apply(resume, code, JSONObject(AiClient.generateJson(prompt, maxTokens)))
    }

    /** Fails rather than saving a half-translated copy if any value is missing from [translated]. */
    internal fun apply(resume: ResumeWithDetails, code: String, translated: JSONObject): ResumeWithDetails {
        val result = mapText(resume) { key, _ ->
            translated.optString(key).also { check(it.isNotBlank()) { "The translation came back incomplete" } }
        }
        return result.copy(resume = result.resume.copy(language = code))
    }

    /** Runs [transform] over every non-blank translatable field, the single list of what those are. */
    private fun mapText(d: ResumeWithDetails, transform: (key: String, text: String) -> String): ResumeWithDetails {
        fun t(key: String, text: String) = if (text.isBlank()) text else transform(key, text)
        return d.copy(
            resume = d.resume.copy(
                designation = t("role", d.resume.designation),
                objective = t("objective", d.resume.objective),
                declaration = t("declaration", d.resume.declaration)
            ),
            education = d.education.mapIndexed { i, e ->
                e.copy(
                    course = t("edu$i.course", e.course), grade = t("edu$i.grade", e.grade),
                    durationFrom = t("edu$i.from", e.durationFrom), durationTo = t("edu$i.to", e.durationTo)
                )
            },
            workExperience = d.workExperience.mapIndexed { i, w ->
                w.copy(
                    jobTitle = t("work$i.title", w.jobTitle), description = t("work$i.text", w.description),
                    durationFrom = t("work$i.from", w.durationFrom), durationTo = t("work$i.to", w.durationTo)
                )
            },
            projects = d.projects.mapIndexed { i, p ->
                p.copy(
                    description = t("project$i.text", p.description),
                    durationFrom = t("project$i.from", p.durationFrom), durationTo = t("project$i.to", p.durationTo)
                )
            },
            skills = d.skills.mapIndexed { i, s -> s.copy(skillName = t("skill$i", s.skillName)) },
            achievements = d.achievements.mapIndexed { i, a -> a.copy(achievementName = t("achievement$i", a.achievementName)) },
            languages = d.languages.mapIndexed { i, l -> l.copy(languageName = t("language$i", l.languageName)) },
            interests = d.interests.mapIndexed { i, n -> n.copy(interestName = t("interest$i", n.interestName)) },
            hobbies = d.hobbies.mapIndexed { i, h -> h.copy(hobbyName = t("hobby$i", h.hobbyName)) }
        )
    }
}
