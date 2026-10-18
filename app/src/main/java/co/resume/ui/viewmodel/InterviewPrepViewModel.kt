package co.resume.ui.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.resume.ai.AiClient
import co.resume.ai.ResumeAiService
import co.resume.ai.aiErrorMessage
import co.resume.data.repository.ResumeRepository
import co.resume.domain.jobmatch.toPlainText
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONObject
import javax.inject.Inject

data class InterviewQuestion(
    val text: String,
    val answer: String = "",
    val feedback: String? = null,
    val isEvaluating: Boolean = false
)

data class InterviewPrepState(
    val role: String = "",
    val isGenerating: Boolean = false,
    val questions: List<InterviewQuestion> = emptyList(),
    val expandedIndex: Int? = null,
    val error: String? = null
)

@HiltViewModel
class InterviewPrepViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: ResumeRepository
) : ViewModel() {

    private val resumeId: Long = savedStateHandle.get<Long>("resumeId") ?: -1L

    private val _state = MutableStateFlow(InterviewPrepState())
    val state: StateFlow<InterviewPrepState> = _state.asStateFlow()

    // Resume text is flattened once and reused for every feedback request.
    private var resumeText: String? = null

    init {
        viewModelScope.launch {
            repository.getResumeWithDetails(resumeId)?.let { details ->
                resumeText = details.toPlainText()
                _state.update { if (it.role.isBlank()) it.copy(role = details.resume.designation) else it }
            }
        }
    }

    fun setRole(role: String) = _state.update { it.copy(role = role) }

    fun toggleExpanded(index: Int) = _state.update { it.copy(expandedIndex = if (it.expandedIndex == index) null else index) }

    fun setAnswer(index: Int, answer: String) = updateQuestion(index) { it.copy(answer = answer) }

    fun generate(genericError: String, notConfiguredError: String) {
        if (_state.value.isGenerating) return
        _state.update { it.copy(isGenerating = true, error = null) }
        viewModelScope.launch {
            try {
                check(AiClient.isConfigured) { notConfiguredError }
                val text = resumeText ?: repository.getResumeWithDetails(resumeId)?.toPlainText()?.also { resumeText = it }
                    ?: error(genericError)
                val raw = ResumeAiService.generateInterviewQuestions(text, _state.value.role)
                val questions = parseQuestions(raw)
                if (questions.isEmpty()) error(genericError)
                _state.update {
                    it.copy(isGenerating = false, questions = questions.map(::InterviewQuestion), expandedIndex = 0)
                }
            } catch (e: Exception) {
                _state.update { it.copy(isGenerating = false, error = aiErrorMessage(e, e.message ?: genericError)) }
            }
        }
    }

    fun getFeedback(index: Int, genericError: String) {
        val q = _state.value.questions.getOrNull(index) ?: return
        if (q.answer.isBlank() || q.isEvaluating) return
        updateQuestion(index) { it.copy(isEvaluating = true, feedback = null) }
        viewModelScope.launch {
            val feedback = try {
                ResumeAiService.evaluateInterviewAnswer(q.text, q.answer, resumeText.orEmpty())
            } catch (e: Exception) {
                aiErrorMessage(e, genericError)
            }
            updateQuestion(index) { it.copy(isEvaluating = false, feedback = feedback) }
        }
    }

    private fun updateQuestion(index: Int, transform: (InterviewQuestion) -> InterviewQuestion) = _state.update { s ->
        s.copy(questions = s.questions.mapIndexed { i, q -> if (i == index) transform(q) else q })
    }

    internal companion object {
        fun parseQuestions(json: String): List<String> = runCatching {
            val arr = JSONObject(json).optJSONArray("questions") ?: return emptyList()
            (0 until arr.length()).map { arr.optString(it).trim() }.filter { it.isNotEmpty() }.take(12)
        }.getOrDefault(emptyList())
    }
}
