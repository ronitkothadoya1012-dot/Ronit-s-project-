package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.components.AudioPlayerCard
import com.example.ui.components.ErrorBanner
import com.example.ui.components.SpeakingStyleSection
import com.example.ui.components.TextEditorCard
import com.example.ui.components.VoiceLanguageSection
import com.example.ui.components.VoicePickerSheet
import com.example.ui.components.VoxTopBar
import com.example.ui.state.VoxViewModel

@Composable
fun MainScreen(
    viewModel: VoxViewModel,
    isDarkTheme: Boolean,
    onNavigateToHistory: () -> Unit,
    onNavigateToSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val clipboardManager = LocalClipboardManager.current
    val snackbarHostState = remember { SnackbarHostState() }
    var showVoicePicker by remember { mutableStateOf(false) }

    val saveWavLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("audio/wav")
    ) { uri ->
        viewModel.saveGeneratedAudioToUri(uri)
    }

    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        viewModel.pauseOnLifecycleStop()
    }

    LaunchedEffect(uiState.snackbarMessage) {
        val message = uiState.snackbarMessage
        if (!message.isNullOrBlank()) {
            snackbarHostState.showSnackbar(message)
            viewModel.consumeSnackbar()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            VoxTopBar(
                isDarkTheme = isDarkTheme,
                onToggleTheme = { viewModel.toggleQuickTheme(isDarkTheme) },
                onOpenHistory = onNavigateToHistory,
                onOpenSettings = onNavigateToSettings
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                TextEditorCard(
                    text = uiState.inputText,
                    onTextChange = viewModel::onTextChanged,
                    onPasteClick = {
                        val pasted = clipboardManager.getText()?.text
                        viewModel.pasteText(pasted)
                    },
                    onClearClick = viewModel::clearText,
                    enabled = !uiState.isGenerating
                )

                VoiceLanguageSection(
                    selectedVoice = uiState.selectedVoice,
                    selectedLanguage = uiState.selectedLanguage,
                    previewingVoiceId = playbackState.previewingVoiceId,
                    previewLoadingVoiceId = uiState.previewLoadingVoiceId,
                    enabled = !uiState.isGenerating,
                    onSelectVoice = viewModel::selectVoice,
                    onPreviewVoice = viewModel::toggleVoicePreview,
                    onBrowseVoices = { showVoicePicker = true },
                    onSelectLanguage = viewModel::selectLanguage
                )

                SpeakingStyleSection(
                    selectedPreset = uiState.selectedStylePreset,
                    customStyleText = uiState.customStyleText,
                    enabled = !uiState.isGenerating,
                    onSelectPreset = viewModel::selectStylePreset,
                    onCustomStyleChanged = viewModel::onCustomStyleChanged
                )

                Button(
                    onClick = viewModel::generateSpeech,
                    enabled = !uiState.isGenerating,
                    shape = MaterialTheme.shapes.large,
                    contentPadding = PaddingValues(vertical = 16.dp, horizontal = 24.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("generate_speech_button")
                ) {
                    if (uiState.isGenerating) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.5.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = uiState.generationProgressText
                                ?: stringResource(R.string.generating_speech),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.generate_speech),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                val activeError = uiState.errorMessage ?: playbackState.errorMessage
                AnimatedVisibility(
                    visible = !activeError.isNullOrBlank(),
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    if (!activeError.isNullOrBlank()) {
                        ErrorBanner(
                            message = activeError,
                            onRetry = if (uiState.errorMessage != null && !uiState.isGenerating) {
                                viewModel::generateSpeech
                            } else {
                                null
                            },
                            onDismiss = viewModel::dismissError
                        )
                    }
                }

                AnimatedVisibility(
                    visible = uiState.generatedAudio != null,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    uiState.generatedAudio?.let { audio ->
                        AudioPlayerCard(
                            audio = audio,
                            playbackState = playbackState,
                            isSaving = uiState.isSavingFile,
                            onTogglePlayPause = viewModel::togglePlayPause,
                            onStop = viewModel::stopPlayback,
                            onSeekTo = viewModel::seekTo,
                            onSelectSpeed = viewModel::setPlaybackSpeed,
                            onDownloadClick = {
                                saveWavLauncher.launch(viewModel.buildSuggestedFilename())
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showVoicePicker) {
        VoicePickerSheet(
            selectedVoiceId = uiState.selectedVoice.id,
            previewingVoiceId = playbackState.previewingVoiceId,
            previewLoadingVoiceId = uiState.previewLoadingVoiceId,
            previewErrorMessage = uiState.previewErrorMessage,
            onSelectVoice = viewModel::selectVoice,
            onPreviewVoice = viewModel::toggleVoicePreview,
            onDismissError = viewModel::dismissError,
            onDismiss = {
                viewModel.stopVoicePreview()
                showVoicePicker = false
            }
        )
    }
}
