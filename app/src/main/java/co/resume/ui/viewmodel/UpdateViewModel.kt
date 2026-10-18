package co.resume.ui.viewmodel

import android.content.Context
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import androidx.lifecycle.ViewModel
import com.google.android.play.core.appupdate.AppUpdateInfo
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.InstallStateUpdatedListener
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.install.model.UpdateAvailability
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

sealed interface UpdateUiState {
    data object Idle : UpdateUiState
    data object Checking : UpdateUiState
    data object UpToDate : UpdateUiState
    /** The Play API isn't usable here (sideloaded/debug build, no Play Store, offline). */
    data object Unavailable : UpdateUiState
    data class Available(val info: AppUpdateInfo, val immediate: Boolean) : UpdateUiState
    data class Downloading(val percent: Int) : UpdateUiState
    data object Downloaded : UpdateUiState
}

/**
 * Drives in-app updates through Play's In-App Updates API. Shared by the Dashboard (automatic
 * check at launch, plus the "update available" / "restart to install" sheets) and Settings (manual
 * "Check for updates") because both resolve it from the Dashboard's back-stack entry.
 *
 * Flexible updates download in the background and finish with a restart prompt. A release whose
 * Play "update priority" is 4 or 5 is forced as an immediate (blocking) update instead.
 */
@HiltViewModel
class UpdateViewModel @Inject constructor(
    @ApplicationContext context: Context
) : ViewModel() {

    private val manager: AppUpdateManager = AppUpdateManagerFactory.create(context)
    private val _state = MutableStateFlow<UpdateUiState>(UpdateUiState.Idle)
    val state: StateFlow<UpdateUiState> = _state.asStateFlow()

    private var autoChecked = false
    private var listening = false

    private val installListener = InstallStateUpdatedListener { install ->
        when (install.installStatus()) {
            InstallStatus.DOWNLOADING -> {
                val total = install.totalBytesToDownload().coerceAtLeast(1L)
                _state.value = UpdateUiState.Downloading((install.bytesDownloaded() * 100 / total).toInt())
            }
            InstallStatus.DOWNLOADED -> _state.value = UpdateUiState.Downloaded
            InstallStatus.FAILED, InstallStatus.CANCELED -> _state.value = UpdateUiState.Idle
            InstallStatus.INSTALLED -> { stopListening(); _state.value = UpdateUiState.Idle }
            else -> Unit
        }
    }

    /** Runs the launch-time check once per process; later calls are no-ops. */
    fun checkAutomatically() {
        if (autoChecked) return
        autoChecked = true
        check(manual = false)
    }

    /**
     * Asks Play whether a newer version exists. [manual] checks report every outcome (up to date,
     * unavailable); automatic ones stay silent unless there is something to install.
     */
    fun check(manual: Boolean) {
        if (_state.value is UpdateUiState.Checking || _state.value is UpdateUiState.Downloading) return
        _state.value = UpdateUiState.Checking
        manager.appUpdateInfo
            .addOnSuccessListener { info -> _state.value = resolve(info, manual) }
            .addOnFailureListener { _state.value = if (manual) UpdateUiState.Unavailable else UpdateUiState.Idle }
    }

    private fun resolve(info: AppUpdateInfo, manual: Boolean): UpdateUiState {
        val quiet = if (manual) UpdateUiState.UpToDate else UpdateUiState.Idle
        // A download finished while the app was closed, or an immediate update was interrupted.
        if (info.installStatus() == InstallStatus.DOWNLOADED) return UpdateUiState.Downloaded
        if (info.updateAvailability() == UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS) {
            return UpdateUiState.Available(info, immediate = true)
        }
        if (info.updateAvailability() != UpdateAvailability.UPDATE_AVAILABLE) return quiet
        val immediate = info.updatePriority() >= HIGH_PRIORITY && info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE)
        val flexible = info.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE)
        return if (immediate || flexible) UpdateUiState.Available(info, immediate) else quiet
    }

    /** Starts the Play update flow for [available]; [launcher] receives Play's confirmation screen result. */
    fun start(available: UpdateUiState.Available, launcher: ActivityResultLauncher<IntentSenderRequest>) {
        val type = if (available.immediate) AppUpdateType.IMMEDIATE else AppUpdateType.FLEXIBLE
        if (type == AppUpdateType.FLEXIBLE && !listening) {
            manager.registerListener(installListener)
            listening = true
        }
        val started = manager.startUpdateFlowForResult(available.info, launcher, AppUpdateOptions.newBuilder(type).build())
        if (!started) _state.value = UpdateUiState.Idle
    }

    /** Called with Play's flow result: anything but "accepted" returns to idle (the user said no). */
    fun onFlowResult(accepted: Boolean) {
        if (!accepted) _state.value = UpdateUiState.Idle
    }

    /** Installs a finished flexible download; the app restarts. */
    fun installDownloaded() {
        manager.completeUpdate()
    }

    fun dismissUnavailable() {
        if (_state.value is UpdateUiState.Unavailable) _state.value = UpdateUiState.Idle
    }

    fun dismiss() {
        if (_state.value is UpdateUiState.Available || _state.value is UpdateUiState.Downloaded) _state.value = UpdateUiState.Idle
    }

    private fun stopListening() {
        if (listening) { manager.unregisterListener(installListener); listening = false }
    }

    override fun onCleared() = stopListening()

    private companion object {
        const val HIGH_PRIORITY = 4
    }
}
