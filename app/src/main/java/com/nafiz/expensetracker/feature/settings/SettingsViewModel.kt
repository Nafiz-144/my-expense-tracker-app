package com.nafiz.expensetracker.feature.settings

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nafiz.expensetracker.core.common.DateUtils
import com.nafiz.expensetracker.core.datastore.UserPreferencesDataStore
import com.nafiz.expensetracker.data.repository.BackupRepositoryImpl
import com.nafiz.expensetracker.domain.model.BackupPayload
import com.nafiz.expensetracker.domain.model.DateFormatPreference
import com.nafiz.expensetracker.domain.model.RestoreMode
import com.nafiz.expensetracker.domain.model.ThemePreference
import com.nafiz.expensetracker.domain.model.UserProfileAndPreferences
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject

data class SettingsUiState(
    val prefs: UserProfileAndPreferences = UserProfileAndPreferences(),
    val pendingRestorePayload: BackupPayload? = null,
    val statusMessage: String? = null
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferencesDataStore: UserPreferencesDataStore,
    private val backupRepository: BackupRepositoryImpl
) : ViewModel() {

    private val pendingRestoreFlow = MutableStateFlow<BackupPayload?>(null)
    private val statusMessageFlow = MutableStateFlow<String?>(null)

    val uiState: StateFlow<SettingsUiState> = combine(
        preferencesDataStore.preferencesFlow,
        pendingRestoreFlow,
        statusMessageFlow
    ) { prefs, pending, msg ->
        SettingsUiState(
            prefs = prefs,
            pendingRestorePayload = pending,
            statusMessage = msg
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState()
    )

    fun setTheme(theme: ThemePreference) {
        viewModelScope.launch { preferencesDataStore.setThemePreference(theme) }
    }

    fun setDateFormat(format: DateFormatPreference) {
        viewModelScope.launch { preferencesDataStore.setDateFormat(format) }
    }

    fun setBudgetAlertThreshold(threshold: Int) {
        viewModelScope.launch { preferencesDataStore.setBudgetAlertThreshold(threshold) }
    }

    fun saveProfile(name: String, subtitle: String, savingsGoalPaisa: Long) {
        viewModelScope.launch {
            preferencesDataStore.saveProfileDetails(name, subtitle, savingsGoalPaisa)
            statusMessageFlow.value = "Profile updated."
        }
    }

    fun saveProfilePhoto(uri: Uri) {
        viewModelScope.launch {
            val savedPath = copyPickerImageToInternal(uri, "profile_avatar.jpg")
            if (savedPath != null) {
                preferencesDataStore.setProfileAvatarPath(savedPath)
                statusMessageFlow.value = "Profile photo updated."
            } else {
                statusMessageFlow.value = "Unable to read selected image."
            }
        }
    }

    fun removeProfilePhoto() {
        viewModelScope.launch {
            deleteInternalMediaFile("profile_avatar.jpg")
            preferencesDataStore.setProfileAvatarPath(null)
            statusMessageFlow.value = "Profile photo removed."
        }
    }

    fun saveWallpaper(uri: Uri) {
        viewModelScope.launch {
            val savedPath = copyPickerImageToInternal(uri, "app_wallpaper.jpg")
            if (savedPath != null) {
                preferencesDataStore.setWallpaperPath(savedPath)
                statusMessageFlow.value = "Wallpaper applied."
            } else {
                statusMessageFlow.value = "Unable to read selected wallpaper."
            }
        }
    }

    fun removeWallpaper() {
        viewModelScope.launch {
            deleteInternalMediaFile("app_wallpaper.jpg")
            preferencesDataStore.setWallpaperPath(null)
            statusMessageFlow.value = "Wallpaper removed."
        }
    }

    fun setWallpaperOpacity(opacity: Float) {
        viewModelScope.launch { preferencesDataStore.setWallpaperOpacity(opacity) }
    }

    fun clearIgnoredSuggestions() {
        viewModelScope.launch {
            preferencesDataStore.clearIgnoredSuggestions()
            statusMessageFlow.value = "Ignored suggestions reset."
        }
    }

    fun exportBackupJson(onReadyToShare: (Uri, String) -> Unit) {
        viewModelScope.launch {
            runCatching {
                val payload = backupRepository.createBackupPayload()
                val jsonText = backupRepository.encodeBackupToJson(payload)
                val fileName = "my-expense-tracker-backup-${DateUtils.getTodayBangladeshDate()}.json"
                writeCacheExportFile(fileName, jsonText)
            }.onSuccess { uri ->
                onReadyToShare(uri, "application/json")
            }.onFailure {
                statusMessageFlow.value = it.localizedMessage ?: "Export failed."
            }
        }
    }

    fun exportTransactionsCsv(onReadyToShare: (Uri, String) -> Unit) {
        viewModelScope.launch {
            runCatching {
                val csv = backupRepository.generateTransactionsCsv(uiState.value.prefs.dateFormat.pattern)
                val fileName = "my-expense-tracker-${DateUtils.getTodayBangladeshDate()}.csv"
                writeCacheExportFile(fileName, csv)
            }.onSuccess { uri ->
                onReadyToShare(uri, "text/csv")
            }.onFailure {
                statusMessageFlow.value = it.localizedMessage ?: "CSV export failed."
            }
        }
    }

    fun loadBackupFromUri(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val raw = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                        ?: throw IllegalArgumentException("Unable to open selected file.")
                }
                backupRepository.parseAndValidateBackupJson(raw)
            }.onSuccess { payload ->
                pendingRestoreFlow.value = payload
            }.onFailure {
                statusMessageFlow.value = it.localizedMessage ?: "Invalid backup file."
            }
        }
    }

    fun confirmRestore(mode: RestoreMode) {
        val payload = pendingRestoreFlow.value ?: return
        pendingRestoreFlow.value = null
        viewModelScope.launch {
            runCatching {
                backupRepository.restoreBackup(payload, mode)
            }.onSuccess { summary ->
                statusMessageFlow.value =
                    "Restored ${summary.transactionsCount} transactions, ${summary.categoriesCount} categories, ${summary.budgetsCount} budgets."
            }.onFailure {
                statusMessageFlow.value = it.localizedMessage ?: "Restore failed."
            }
        }
    }

    fun dismissRestoreDialog() {
        pendingRestoreFlow.value = null
    }

    fun clearStatusMessage() {
        statusMessageFlow.value = null
    }

    private suspend fun copyPickerImageToInternal(uri: Uri, fileName: String): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                val mediaDir = File(context.filesDir, "media").apply { mkdirs() }
                val dest = File(mediaDir, fileName)
                context.contentResolver.openInputStream(uri)?.use { input ->
                    dest.outputStream().use { output -> input.copyTo(output) }
                } ?: return@withContext null
                dest.absolutePath
            }.getOrNull()
        }

    private suspend fun deleteInternalMediaFile(fileName: String) = withContext(Dispatchers.IO) {
        val file = File(File(context.filesDir, "media"), fileName)
        if (file.exists()) file.delete()
    }

    private suspend fun writeCacheExportFile(fileName: String, content: String): Uri =
        withContext(Dispatchers.IO) {
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val outFile = File(exportDir, fileName)
            outFile.writeText(content, Charsets.UTF_8)
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        }
}
