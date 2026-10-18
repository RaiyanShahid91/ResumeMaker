package co.resume.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.resume.data.local.entity.CoverLetterEntity
import co.resume.data.local.entity.JobApplicationEntity
import co.resume.data.local.entity.JobStatus
import co.resume.data.local.entity.ResumeEntity
import co.resume.data.repository.CoverLetterRepository
import co.resume.data.repository.JobApplicationRepository
import co.resume.data.repository.ResumeRepository
import co.resume.domain.reminder.FollowUpReminder
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class JobTrackerViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repository: JobApplicationRepository,
    resumeRepository: ResumeRepository,
    coverLetterRepository: CoverLetterRepository
) : ViewModel() {

    val applications: StateFlow<List<JobApplicationEntity>> = repository.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** The user's resumes/cover letters, for the "sent with" pickers and for labelling cards. */
    val resumes: StateFlow<List<ResumeEntity>> = resumeRepository.observeAllResumes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val coverLetters: StateFlow<List<CoverLetterEntity>> = coverLetterRepository.observeAllCoverLetters()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        // Alarms are lost on reboot, so re-arm every still-pending follow-up when the tracker opens.
        viewModelScope.launch {
            repository.observeAll().first().forEach { app ->
                app.followUpAt?.let { FollowUpReminder.schedule(context, app.id, app.company, app.role, it) }
            }
        }
    }

    fun save(application: JobApplicationEntity) {
        viewModelScope.launch {
            val id = repository.save(application)
            syncReminder(application.copy(id = id))
        }
    }

    fun moveTo(application: JobApplicationEntity, status: JobStatus) {
        if (application.statusEnum == status) return
        save(application.copy(status = status.name))
    }

    fun delete(application: JobApplicationEntity) {
        viewModelScope.launch {
            FollowUpReminder.cancel(context, application.id)
            repository.delete(application.id)
        }
    }

    private fun syncReminder(application: JobApplicationEntity) {
        val at = application.followUpAt
        // A finished application (offer/rejected) has nothing left to follow up on.
        val wantsReminder = at != null && application.statusEnum.let { it == JobStatus.APPLIED || it == JobStatus.INTERVIEW }
        if (wantsReminder && at != null) {
            FollowUpReminder.schedule(context, application.id, application.company, application.role, at)
        } else {
            FollowUpReminder.cancel(context, application.id)
        }
    }
}
