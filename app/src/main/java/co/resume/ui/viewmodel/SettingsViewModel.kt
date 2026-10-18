package co.resume.ui.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.resume.data.local.AppDatabase
import co.resume.domain.backup.BackupManager
import co.resume.ui.theme.ThemeManager
import co.resume.ui.theme.ThemeMode
import co.resume.ui.theme.ThemePalette
import co.resume.utils.AppLanguage
import co.resume.utils.LanguageManager
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Outcome of a backup/restore action, shown by the Settings screen. */
sealed interface BackupStatus {
    data object Idle : BackupStatus
    data object Working : BackupStatus
    data object BackupDone : BackupStatus
    data object RestoreStaged : BackupStatus
    data class Failed(val message: String?) : BackupStatus
}

@HiltViewModel
class SettingsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val database: AppDatabase
) : ViewModel() {

    val availableLanguages: List<AppLanguage> = LanguageManager.supportedLanguages

    val currentLanguage: AppLanguage = LanguageManager.getLanguage(
        LanguageManager.getSavedLanguageCode(context)
    )

    val themeMode: ThemeMode get() = ThemeManager.mode

    fun setThemeMode(mode: ThemeMode) = ThemeManager.set(context, mode)

    fun setPalette(palette: ThemePalette) = ThemeManager.setPalette(context, palette)

    private val _backupStatus = MutableStateFlow<BackupStatus>(BackupStatus.Idle)
    val backupStatus: StateFlow<BackupStatus> = _backupStatus.asStateFlow()

    fun dismissBackupStatus() {
        if (_backupStatus.value !is BackupStatus.Working) _backupStatus.value = BackupStatus.Idle
    }

    fun backupTo(uri: Uri) {
        _backupStatus.value = BackupStatus.Working
        viewModelScope.launch {
            _backupStatus.value = BackupManager.createBackup(context, database, uri).fold(
                onSuccess = { BackupStatus.BackupDone },
                onFailure = { BackupStatus.Failed(it.message) }
            )
        }
    }

    fun restoreFrom(uri: Uri) {
        _backupStatus.value = BackupStatus.Working
        viewModelScope.launch {
            _backupStatus.value = BackupManager.stageRestore(context, database, uri).fold(
                onSuccess = { BackupStatus.RestoreStaged },
                onFailure = { BackupStatus.Failed(it.message) }
            )
        }
    }
}
