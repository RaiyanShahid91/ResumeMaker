package co.resume.ui.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.resume.ai.AiClient
import co.resume.ai.ResumeAiService
import co.resume.ai.aiErrorMessage
import co.resume.data.local.entity.SkillEntity
import co.resume.data.repository.ResumeRepository
import co.resume.domain.jobmatch.JobMatchParser
import co.resume.domain.jobmatch.JobMatchResult
import co.resume.domain.jobmatch.toPlainText
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class JobMatchUiState(
    val jobDescription: String = "",
    val isAnalyzing: Boolean = false,
    val result: JobMatchResult? = null,
    val selectedKeywords: Set<String> = emptySet(),
    val applyObjective: Boolean = true,
    val error: String? = null
)

@HiltViewModel
class JobMatchViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: ResumeRepository
) : ViewModel() {

    private val resumeId: Long = savedStateHandle.get<Long>("resumeId") ?: -1L

    private val _state = MutableStateFlow(JobMatchUiState())
    val state: StateFlow<JobMatchUiState> = _state.asStateFlow()

    fun setJobDescription(text: String) = _state.update { it.copy(jobDescription = text.take(MAX_JD_CHARS)) }

    fun toggleKeyword(keyword: String) = _state.update {
        it.copy(selectedKeywords = if (keyword in it.selectedKeywords) it.selectedKeywords - keyword else it.selectedKeywords + keyword)
    }

    fun setApplyObjective(apply: Boolean) = _state.update { it.copy(applyObjective = apply) }

    fun analyze(genericError: String, notConfiguredError: String) {
        val jd = _state.value.jobDescription.trim()
        if (jd.isEmpty() || _state.value.isAnalyzing) return
        _state.update { it.copy(isAnalyzing = true, error = null, result = null) }
        viewModelScope.launch {
            try {
                check(AiClient.isConfigured) { notConfiguredError }
                val details = repository.getResumeWithDetails(resumeId) ?: error(genericError)
                val raw = ResumeAiService.analyzeJobMatch(details.toPlainText(), jd)
                val result = JobMatchParser.parse(raw) ?: error(genericError)
                _state.update {
                    it.copy(
                        isAnalyzing = false,
                        result = result,
                        selectedKeywords = result.missingKeywords.toSet(),
                        applyObjective = result.tailoredObjective.isNotBlank()
                    )
                }
            } catch (e: Exception) {
                _state.update { it.copy(isAnalyzing = false, error = aiErrorMessage(e, e.message ?: genericError)) }
            }
        }
    }

    /**
     * Applies the selected keywords (as new skills) and the tailored objective, either to this
     * resume or — when [asCopy] — to a fresh duplicate so the original stays untouched. Calls
     * [onDone] with the id of the resume that was changed.
     */
    fun apply(asCopy: Boolean, copySuffix: String, onDone: (Long) -> Unit) {
        val s = _state.value
        val result = s.result ?: return
        viewModelScope.launch {
            val targetId = if (asCopy) repository.duplicateResume(resumeId) else resumeId
            if (targetId < 0) return@launch
            val details = repository.getResumeWithDetails(targetId) ?: return@launch
            var resume = details.resume
            if (asCopy) resume = resume.copy(name = resume.name.removeSuffix(" (Copy)") + " – $copySuffix")
            if (s.applyObjective && result.tailoredObjective.isNotBlank()) resume = resume.copy(objective = result.tailoredObjective)
            repository.updateResume(resume)

            val existing = details.skills.map { it.skillName.lowercase() }.toSet()
            val newSkills = s.selectedKeywords.filter { it.lowercase() !in existing }
            if (newSkills.isNotEmpty()) {
                val base = details.skills.size
                repository.setSkills(
                    targetId,
                    details.skills.map { it.copy(id = 0, resumeId = targetId) } +
                        newSkills.mapIndexed { i, name -> SkillEntity(resumeId = targetId, orderIndex = base + i, skillName = name) }
                )
            }
            onDone(targetId)
        }
    }

    private companion object {
        const val MAX_JD_CHARS = 6000
    }
}
