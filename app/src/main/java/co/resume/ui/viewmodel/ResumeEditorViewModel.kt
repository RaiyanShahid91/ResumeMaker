package co.resume.ui.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.resume.analytics.Analytics
import co.resume.data.local.entity.AchievementEntity
import co.resume.data.local.entity.EducationEntity
import co.resume.data.local.entity.HobbyEntity
import co.resume.data.local.entity.InterestEntity
import co.resume.data.local.entity.LanguageEntity
import co.resume.data.local.entity.ProjectEntity
import co.resume.data.local.entity.ResumeWithDetails
import co.resume.data.local.entity.SkillEntity
import co.resume.data.local.entity.WorkExperienceEntity
import co.resume.data.repository.ResumeRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ResumeEditorViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: ResumeRepository,
    private val layoutBuilder: co.resume.domain.engine.ResumeLayoutBuilder
) : ViewModel() {

    val resumeId: Long = savedStateHandle.get<Long>("resumeId") ?: -1L

    val resume: StateFlow<ResumeWithDetails?> = repository.observeResume(resumeId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private fun logSectionSaved(sectionType: String) {
        Analytics.logEvent(Analytics.Event.SECTION_SAVED, mapOf(Analytics.Param.SECTION_TYPE to sectionType))
    }

    fun updatePersonalDetails(name: String, designation: String, email: String, phone: String, address: String) {
        val current = resume.value?.resume ?: return
        viewModelScope.launch {
            repository.updateResume(
                current.copy(name = name, designation = designation, email = email, phone = phone, address = address)
            )
        }
        logSectionSaved("personal")
    }

    fun updateObjective(objective: String) {
        val current = resume.value?.resume ?: return
        viewModelScope.launch { repository.updateResume(current.copy(objective = objective)) }
        logSectionSaved("objective")
    }

    fun updateDeclaration(declaration: String, place: String, date: String) {
        val current = resume.value?.resume ?: return
        viewModelScope.launch {
            repository.updateResume(
                current.copy(declaration = declaration, declarationPlace = place, declarationDate = date)
            )
        }
        logSectionSaved("declaration")
    }

    fun setProfilePhoto(path: String?) {
        val current = resume.value?.resume ?: return
        viewModelScope.launch { repository.updateResume(current.copy(profilePhotoPath = path)) }
    }

    fun setSignature(path: String?) {
        val current = resume.value?.resume ?: return
        viewModelScope.launch { repository.updateResume(current.copy(signaturePath = path)) }
    }

    fun saveEducation(items: List<EducationEntity>) {
        viewModelScope.launch { repository.setEducation(resumeId, items) }
        logSectionSaved("education")
    }

    fun saveWorkExperience(items: List<WorkExperienceEntity>) {
        viewModelScope.launch { repository.setWorkExperience(resumeId, items) }
        logSectionSaved("work_experience")
    }

    fun saveSkills(items: List<SkillEntity>) {
        viewModelScope.launch { repository.setSkills(resumeId, items) }
        logSectionSaved("skills")
    }

    fun saveProjects(items: List<ProjectEntity>) {
        viewModelScope.launch { repository.setProjects(resumeId, items) }
        logSectionSaved("projects")
    }

    fun saveAchievements(items: List<AchievementEntity>) {
        viewModelScope.launch { repository.setAchievements(resumeId, items) }
        logSectionSaved("achievements")
    }

    fun saveLanguages(items: List<LanguageEntity>) {
        viewModelScope.launch { repository.setLanguages(resumeId, items) }
        logSectionSaved("languages")
    }

    fun saveInterests(items: List<InterestEntity>) {
        viewModelScope.launch { repository.setInterests(resumeId, items) }
        logSectionSaved("interests")
    }

    fun saveHobbies(items: List<HobbyEntity>) {
        viewModelScope.launch { repository.setHobbies(resumeId, items) }
        logSectionSaved("hobbies")
    }

    /** Persists the user's section order and which sections are hidden from the exported resume. */
    fun updateSectionLayout(order: List<String>, hidden: Set<String>) {
        val current = resume.value?.resume ?: return
        viewModelScope.launch {
            repository.updateResume(current.copy(sectionOrder = order.joinToString(","), hiddenSections = hidden.joinToString(",")))
        }
    }

    /**
     * Finds the largest text size (down to [MIN_FIT_SCALE]) at which the resume lays out on a single
     * page, saves it as the resume's size override and returns it. If even the smallest size still
     * needs more than one page it saves that smallest size and returns null, so the caller can tell
     * the user to trim content instead of silently shrinking text into something unreadable.
     */
    suspend fun fitToOnePage(): Float? {
        val details = repository.getResumeWithDetails(resumeId) ?: return null
        val candidates = generateSequence(1.0f) { it - FIT_STEP }.takeWhile { it >= MIN_FIT_SCALE - 0.001f }
        val fit = withContext(Dispatchers.Default) {
            candidates.firstOrNull { scale ->
                layoutBuilder.build(details.copy(resume = details.resume.copy(fontSizeScale = scale))).pages.size <= 1
            }
        }
        // Fitting at the template's own size needs no override — store none so "Reset size" stays hidden.
        repository.updateResume(details.resume.copy(fontSizeScale = if (fit == 1.0f) null else fit ?: MIN_FIT_SCALE))
        return fit
    }

    /**
     * Saves the link shown as a QR code on the exported resume. Adds `https://` when the user
     * typed a bare domain; an empty string removes the QR code.
     */
    fun updateQrLink(raw: String) {
        val current = resume.value?.resume ?: return
        val trimmed = raw.trim()
        val link = if (trimmed.isEmpty() || trimmed.contains("://")) trimmed else "https://$trimmed"
        viewModelScope.launch { repository.updateResume(current.copy(qrLink = link)) }
    }

    /** Back to the template's own default text size. */
    fun resetTextSize() {
        val current = resume.value?.resume ?: return
        viewModelScope.launch { repository.updateResume(current.copy(fontSizeScale = null)) }
    }

    private companion object {
        const val MIN_FIT_SCALE = 0.75f
        const val FIT_STEP = 0.05f
    }
}
