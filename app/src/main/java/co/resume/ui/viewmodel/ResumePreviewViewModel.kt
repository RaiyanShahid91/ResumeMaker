package co.resume.ui.viewmodel

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.resume.ai.ResumeTranslator
import co.resume.ai.aiErrorMessage
import co.resume.analytics.Analytics
import co.resume.data.local.entity.ResumeWithDetails
import co.resume.data.repository.ResumeRepository
import co.resume.domain.engine.ResumeLayout
import co.resume.domain.engine.ResumeLayoutBuilder
import co.resume.domain.export.ResumeDocumentExporter
import co.resume.domain.export.ResumeLayoutHtmlRenderer
import co.resumeai.R
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ResumePreviewUiState(val html: String?, val layout: ResumeLayout?, val fileTitle: String, val details: ResumeWithDetails? = null)

sealed interface TranslateState {
    data object Idle : TranslateState
    data object Working : TranslateState
    data class Done(val resumeId: Long) : TranslateState
    data class Failed(val message: String) : TranslateState
}

@HiltViewModel
class ResumePreviewViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    @ApplicationContext private val context: Context,
    private val repository: ResumeRepository,
    private val layoutBuilder: ResumeLayoutBuilder,
    private val htmlRenderer: ResumeLayoutHtmlRenderer,
    private val documentExporter: ResumeDocumentExporter,
) : ViewModel() {

    private val resumeId: Long = savedStateHandle.get<Long>("resumeId") ?: -1L

    val uiState: StateFlow<ResumePreviewUiState> = repository.observeResume(resumeId)
        .map { details ->
            val defaultTitle = context.getString(R.string.editor_default_title)
            if (details == null) {
                ResumePreviewUiState(html = null, layout = null, fileTitle = defaultTitle)
            } else {
                val title = details.resume.name.ifBlank { defaultTitle }
                // Built once here (not per-renderer) so the WebView preview and the PDF
                // exporter all draw from the exact same ResumeLayout — see LayoutEngine's contract.
                val layout = layoutBuilder.build(details)
                ResumePreviewUiState(html = htmlRenderer.render(layout), layout = layout, fileTitle = "$title's Resume", details = details)
            }
        }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ResumePreviewUiState(null, null, "Resume"))

    // uiContext must be the calling screen's own Context (e.g. LocalContext.current), not this
    // ViewModel's injected @ApplicationContext — see ResumeDocumentExporter for why.
    fun exportPdf(layout: ResumeLayout, fileTitle: String, uiContext: Context) {
        viewModelScope.launch(Dispatchers.IO) { documentExporter.exportAsPdf(layout, fileTitle, uiContext) }
    }

    private val _translation = MutableStateFlow<TranslateState>(TranslateState.Idle)
    val translation = _translation.asStateFlow()
    private var translationJob: Job? = null

    /** Saves a translated copy, leaving the original as it is. [failureMessage] comes from the
     *  screen so that it is in the app's language. */
    fun translate(source: ResumeWithDetails, code: String, failureMessage: String) {
        _translation.value = TranslateState.Working
        translationJob = viewModelScope.launch {
            _translation.value = try {
                val translated = ResumeTranslator.translate(source, code)
                TranslateState.Done(withContext(NonCancellable) { saveCopy(source, translated) })
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Analytics.logError("ResumePreviewViewModel.translate", e)
                TranslateState.Failed(aiErrorMessage(e, failureMessage))
            }
        }
    }

    /** Also clears a finished or failed translation. */
    fun cancelTranslation() {
        translationJob?.cancel()
        _translation.value = TranslateState.Idle
    }

    private suspend fun saveCopy(source: ResumeWithDetails, translated: ResumeWithDetails): Long {
        val id = repository.duplicateResume(source.resume.id)
        check(id > 0) { "Couldn't copy the resume" }
        val copy = checkNotNull(repository.getResumeWithDetails(id))
        val t = translated.resume
        // The name is printed on the resume, so it must not keep the duplicate's "(Copy)" suffix.
        repository.updateResume(
            copy.resume.copy(
                name = source.resume.name, designation = t.designation, objective = t.objective,
                declaration = t.declaration, language = t.language
            )
        )
        repository.setEducation(id, translated.education.map { it.copy(id = 0, resumeId = id) })
        repository.setWorkExperience(id, translated.workExperience.map { it.copy(id = 0, resumeId = id) })
        repository.setProjects(id, translated.projects.map { it.copy(id = 0, resumeId = id) })
        repository.setSkills(id, translated.skills.map { it.copy(id = 0, resumeId = id) })
        repository.setAchievements(id, translated.achievements.map { it.copy(id = 0, resumeId = id) })
        repository.setLanguages(id, translated.languages.map { it.copy(id = 0, resumeId = id) })
        repository.setInterests(id, translated.interests.map { it.copy(id = 0, resumeId = id) })
        repository.setHobbies(id, translated.hobbies.map { it.copy(id = 0, resumeId = id) })
        return id
    }

    fun exportDocx(details: ResumeWithDetails, fileTitle: String, uiContext: Context) {
        viewModelScope.launch(Dispatchers.IO) { documentExporter.exportAsDocx(details, fileTitle, uiContext) }
    }

    fun sharePdf(layout: ResumeLayout, fileTitle: String, chooserTitle: String, uiContext: Context) {
        viewModelScope.launch(Dispatchers.IO) { documentExporter.sharePdf(layout, fileTitle, chooserTitle, uiContext) }
    }
}
