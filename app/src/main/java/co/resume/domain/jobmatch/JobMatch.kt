package co.resume.domain.jobmatch

import co.resume.data.local.entity.ResumeWithDetails
import org.json.JSONArray
import org.json.JSONObject

data class JobMatchResult(
    val score: Int,
    val matchedKeywords: List<String>,
    val missingKeywords: List<String>,
    val tailoredObjective: String
)

object JobMatchParser {

    /** Returns null only when [json] isn't a JSON object at all; missing keys fall back to empty. */
    fun parse(json: String): JobMatchResult? = runCatching {
        val root = JSONObject(json)
        JobMatchResult(
            score = root.optInt("matchScore", 0).coerceIn(0, 100),
            matchedKeywords = root.optJSONArray("matchedKeywords").strings(),
            missingKeywords = root.optJSONArray("missingKeywords").strings(),
            tailoredObjective = root.optString("tailoredObjective").trim()
        )
    }.getOrNull()

    private fun JSONArray?.strings(): List<String> {
        if (this == null) return emptyList()
        return (0 until length()).map { optString(it).trim() }.filter { it.isNotEmpty() }.distinctBy { it.lowercase() }
    }
}

/** Flattens a resume into the plain text handed to the AI for job matching. */
fun ResumeWithDetails.toPlainText(): String = buildString {
    appendLine("Name: ${resume.name}")
    if (resume.designation.isNotBlank()) appendLine("Title: ${resume.designation}")
    if (resume.objective.isNotBlank()) appendLine("Objective: ${resume.objective}")
    if (workExperience.isNotEmpty()) {
        appendLine("Experience:")
        workExperience.forEach { appendLine("- ${it.jobTitle} at ${it.company}: ${it.description}") }
    }
    if (education.isNotEmpty()) {
        appendLine("Education:")
        education.forEach { appendLine("- ${it.course}, ${it.university}") }
    }
    if (skills.isNotEmpty()) appendLine("Skills: ${skills.joinToString { it.skillName }}")
    if (projects.isNotEmpty()) {
        appendLine("Projects:")
        projects.forEach { appendLine("- ${it.projectName}: ${it.description}") }
    }
    if (achievements.isNotEmpty()) appendLine("Achievements: ${achievements.joinToString { it.achievementName }}")
}
