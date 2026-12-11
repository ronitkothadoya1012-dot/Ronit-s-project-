package com.example.ui.state

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.AudioFileManager
import com.example.audio.AudioPlaybackState
import com.example.audio.TextChunker
import com.example.audio.VoxAudioPlayer
import com.example.data.LanguageCatalog
import com.example.data.SettingsRepository
import com.example.data.StyleCatalog
import com.example.data.VoiceCatalog
import com.example.data.local.HistoryRepository
import com.example.data.local.SpeechHistoryEntity
import com.example.data.local.VoxDatabase
import com.example.model.AppSettings
import com.example.model.GeneratedSpeechAudio
import com.example.model.SaveFilenameMode
import com.example.model.SpeakingStylePreset
import com.example.model.SpeechLanguage
import com.example.model.ThemeMode
import com.example.model.VoiceProfile
import com.example.tts.GeminiTtsClient
import com.example.tts.NetworkMonitor
import com.example.tts.TtsRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

data class MainUiState(
    val inputText: String = "",
    val selectedVoice: VoiceProfile = VoiceCatalog.findById("Kore"),
    val selectedStylePreset: SpeakingStylePreset = StyleCatalog.findById("natural"),
    val customStyleText: String = "",
    val selectedLanguage: SpeechLanguage = LanguageCatalog.findById("auto"),
    val isGenerating: Boolean = false,
    val generationProgressText: String? = null,
    val generatedAudio: GeneratedSpeechAudio? = null,
    val errorMessage: String? = null,
    val previewLoadingVoiceId: String? = null,
    val previewErrorMessage: String? = null,
    val isSavingFile: Boolean = false,
    val snackbarMessage: String? = null
)

class VoxViewModel(application: Application) : AndroidViewModel(application) {
    private val settingsRepository = SettingsRepository(application)
    private val audioFileManager = AudioFileManager(application)
    private val networkMonitor = NetworkMonitor(application)
    private val ttsClient = GeminiTtsClient()
    private val ttsRepository = TtsRepository(ttsClient, audioFileManager, networkMonitor)
    private val historyRepository = HistoryRepository(
        historyDao = VoxDatabase.getInstance(application).speechHistoryDao(),
        audioFileManager = audioFileManager
    )
    private val audioPlayer = VoxAudioPlayer(application)

    val settings: StateFlow<AppSettings> = settingsRepository.settings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = AppSettings()
    )

    val playbackState: StateFlow<AudioPlaybackState> = audioPlayer.state

    private val _historySearchQuery = MutableStateFlow("")
    val historySearchQuery: StateFlow<String> = _historySearchQuery.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val historyItems: StateFlow<List<SpeechHistoryEntity>> = _historySearchQuery
        .flatMapLatest { query -> historyRepository.searchHistory(query) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private var defaultsApplied = false

    init {
        viewModelScope.launch {
            val initial = settingsRepository.settings.first()
            if (!defaultsApplied) {
                defaultsApplied = true
                _uiState.update { state ->
                    state.copy(
                        selectedVoice = VoiceCatalog.findById(initial.defaultVoiceId),
                        selectedStylePreset = StyleCatalog.findById(initial.defaultStylePresetId)
                    )
                }
                audioPlayer.setPlaybackSpeed(initial.defaultPlaybackSpeed)
            }
        }
    }

    fun onTextChanged(newText: String) {
        _uiState.update { state ->
            val clearValidationError = state.errorMessage != null &&
                newText.trim().isNotEmpty() &&
                newText.length <= TextChunker.MAX_INPUT_CHARACTERS
            state.copy(
                inputText = newText,
                errorMessage = if (clearValidationError) null else state.errorMessage
            )
        }
    }

    fun clearText() {
        _uiState.update { it.copy(inputText = "", errorMessage = null) }
    }

    fun pasteText(clipboardText: String?) {
        if (clipboardText.isNullOrBlank()) {
            showSnackbar("Clipboard is empty.")
            return
        }
        _uiState.update {
            it.copy(
                inputText = clipboardText,
                errorMessage = null
            )
        }
    }

    fun selectVoice(voice: VoiceProfile) {
        _uiState.update { it.copy(selectedVoice = voice, previewErrorMessage = null) }
    }

    fun selectStylePreset(preset: SpeakingStylePreset) {
        _uiState.update { it.copy(selectedStylePreset = preset) }
    }

    fun onCustomStyleChanged(customStyle: String) {
        _uiState.update { it.copy(customStyleText = customStyle) }
    }

    fun selectLanguage(language: SpeechLanguage) {
        _uiState.update { it.copy(selectedLanguage = language) }
    }

    fun generateSpeech() {
        val current = _uiState.value
        if (current.isGenerating) return

        audioPlayer.stopPreview()
        audioPlayer.pauseIfPlaying()

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isGenerating = true,
                    generationProgressText = "Preparing speech synthesis...",
                    errorMessage = null
                )
            }

            val result = ttsRepository.generateSpeech(
                rawText = current.inputText,
                voice = current.selectedVoice,
                stylePreset = current.selectedStylePreset,
                customStyle = current.customStyleText,
                language = current.selectedLanguage,
                onChunkProgress = { chunkIndex, totalChunks ->
                    val label = if (totalChunks > 1) {
                        "Generating part $chunkIndex of $totalChunks..."
                    } else {
                        "Synthesizing ${current.selectedVoice.displayName}..."
                    }
                    _uiState.update { it.copy(generationProgressText = label) }
                }
            )

            when (result) {
                is TtsRepository.GenerationResult.Success -> {
                    historyRepository.recordGeneratedSpeech(
                        rawText = current.inputText,
                        voice = current.selectedVoice,
                        stylePreset = current.selectedStylePreset,
                        customStyle = current.customStyleText,
                        language = current.selectedLanguage,
                        audio = result.audio
                    )
                    val speed = playbackState.value.playbackSpeed
                    audioPlayer.loadSpeech(
                        filePath = result.audio.filePath,
                        fallbackDurationMs = result.audio.durationMs,
                        speed = speed,
                        autoPlay = true
                    )
                    _uiState.update {
                        it.copy(
                            isGenerating = false,
                            generationProgressText = null,
                            generatedAudio = result.audio,
                            errorMessage = null
                        )
                    }
                }
                is TtsRepository.GenerationResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isGenerating = false,
                            generationProgressText = null,
                            errorMessage = result.message
                        )
                    }
                }
            }
        }
    }

    fun toggleVoicePreview(voice: VoiceProfile) {
        val currentlyPreviewing = playbackState.value.previewingVoiceId
        if (currentlyPreviewing == voice.id) {
            audioPlayer.stopPreview()
            return
        }
        if (_uiState.value.previewLoadingVoiceId == voice.id) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    previewLoadingVoiceId = voice.id,
                    previewErrorMessage = null
                )
            }
            val result = ttsRepository.getOrGeneratePreview(voice)
            result.fold(
                onSuccess = { path ->
                    _uiState.update { it.copy(previewLoadingVoiceId = null) }
                    audioPlayer.playPreview(voice.id, path)
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            previewLoadingVoiceId = null,
                            previewErrorMessage = error.message ?: "Unable to preview ${voice.displayName}."
                        )
                    }
                }
            )
        }
    }

    fun stopVoicePreview() {
        audioPlayer.stopPreview()
    }

    fun togglePlayPause() = audioPlayer.togglePlayPause()

    fun stopPlayback() = audioPlayer.stop()

    fun pauseOnLifecycleStop() = audioPlayer.pauseIfPlaying()

    fun seekTo(positionMs: Long) = audioPlayer.seekTo(positionMs)

    fun setPlaybackSpeed(speed: Float) = audioPlayer.setPlaybackSpeed(speed)

    fun buildSuggestedFilename(): String {
        return audioFileManager.buildDefaultFilename(settings.value.saveFilenameMode)
    }

    fun saveGeneratedAudioToUri(uri: Uri?) {
        if (uri == null) return
        val audio = _uiState.value.generatedAudio ?: run {
            showSnackbar("No generated audio available to save.")
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSavingFile = true) }
            val result = audioFileManager.saveWavToUri(audio.filePath, uri)
            result.fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            isSavingFile = false,
                            snackbarMessage = "WAV audio saved successfully."
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isSavingFile = false,
                            errorMessage = error.message ?: "Failed to save WAV file."
                        )
                    }
                }
            )
        }
    }

    fun dismissError() {
        _uiState.update { it.copy(errorMessage = null, previewErrorMessage = null) }
        audioPlayer.clearError()
    }

    fun consumeSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    fun showSnackbar(message: String) {
        _uiState.update { it.copy(snackbarMessage = message) }
    }

    fun toggleQuickTheme(isCurrentlyDark: Boolean) {
        val next = if (isCurrentlyDark) ThemeMode.LIGHT else ThemeMode.DARK
        viewModelScope.launch {
            settingsRepository.setThemeMode(next)
        }
    }

    // Settings updates
    fun updateThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsRepository.setThemeMode(mode) }
    }

    fun updateDefaultVoice(voiceId: String) {
        val voice = VoiceCatalog.findById(voiceId)
        viewModelScope.launch {
            settingsRepository.setDefaultVoice(voice.id)
            _uiState.update { it.copy(selectedVoice = voice) }
        }
    }

    fun updateDefaultStylePreset(styleId: String) {
        val style = StyleCatalog.findById(styleId)
        viewModelScope.launch {
            settingsRepository.setDefaultStylePreset(style.id)
            _uiState.update { it.copy(selectedStylePreset = style) }
        }
    }

    fun updateDefaultPlaybackSpeed(speed: Float) {
        viewModelScope.launch {
            settingsRepository.setDefaultPlaybackSpeed(speed)
            audioPlayer.setPlaybackSpeed(speed)
        }
    }

    fun updateSaveFilenameMode(mode: SaveFilenameMode) {
        viewModelScope.launch { settingsRepository.setSaveFilenameMode(mode) }
    }

    // History management
    fun onHistorySearchQueryChanged(query: String) {
        _historySearchQuery.value = query
    }

    fun playHistoryItem(item: SpeechHistoryEntity) {
        val currentLoaded = playbackState.value.loadedFilePath
        if (currentLoaded == item.audioFilePath && playbackState.value.previewingVoiceId == null) {
            audioPlayer.togglePlayPause()
            return
        }

        val file = File(item.audioFilePath)
        if (!file.exists()) {
            showSnackbar("Audio file is no longer available on device.")
            return
        }

        audioPlayer.stopPreview()
        val speechAudio = item.toGeneratedSpeechAudio()
        val speed = playbackState.value.playbackSpeed
        audioPlayer.loadSpeech(
            filePath = item.audioFilePath,
            fallbackDurationMs = item.durationMs,
            speed = speed,
            autoPlay = true
        )
        _uiState.update { it.copy(generatedAudio = speechAudio, errorMessage = null) }
    }

    fun loadHistoryItemIntoStudio(item: SpeechHistoryEntity) {
        val voice = VoiceCatalog.findById(item.voiceId)
        val stylePreset = StyleCatalog.findById(item.stylePresetId)
        val language = LanguageCatalog.findById(item.languageId)
        val fileExists = File(item.audioFilePath).exists()
        val loadedAudio = if (fileExists) item.toGeneratedSpeechAudio() else null

        audioPlayer.stopPreview()
        if (loadedAudio != null) {
            audioPlayer.loadSpeech(
                filePath = loadedAudio.filePath,
                fallbackDurationMs = loadedAudio.durationMs,
                speed = playbackState.value.playbackSpeed,
                autoPlay = false
            )
        } else {
            audioPlayer.stop()
        }

        _uiState.update {
            it.copy(
                inputText = item.text,
                selectedVoice = voice,
                selectedStylePreset = stylePreset,
                customStyleText = item.customStyle,
                selectedLanguage = language,
                generatedAudio = loadedAudio,
                errorMessage = null
            )
        }
    }

    fun saveHistoryItemToUri(item: SpeechHistoryEntity, uri: Uri?) {
        if (uri == null) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSavingFile = true) }
            val result = audioFileManager.saveWavToUri(item.audioFilePath, uri)
            result.fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            isSavingFile = false,
                            snackbarMessage = "WAV audio saved successfully."
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isSavingFile = false,
                            snackbarMessage = error.message ?: "Failed to save WAV file."
                        )
                    }
                }
            )
        }
    }

    fun deleteHistoryItem(item: SpeechHistoryEntity) {
        viewModelScope.launch {
            if (playbackState.value.loadedFilePath == item.audioFilePath) {
                audioPlayer.stop()
                _uiState.update { it.copy(generatedAudio = null) }
            }
            historyRepository.deleteEntry(item)
            showSnackbar("Removed from history.")
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            audioPlayer.stop()
            _uiState.update { it.copy(generatedAudio = null) }
            historyRepository.clearAll()
            showSnackbar("Speech history cleared.")
        }
    }

    private fun SpeechHistoryEntity.toGeneratedSpeechAudio(): GeneratedSpeechAudio {
        return GeneratedSpeechAudio(
            filePath = audioFilePath,
            durationMs = durationMs,
            voiceName = voiceName,
            styleSummary = styleSummary,
            languageLabel = languageLabel,
            chunkCount = chunkCount,
            byteSize = byteSize
        )
    }

    override fun onCleared() {
        audioPlayer.release()
        super.onCleared()
    }
}
