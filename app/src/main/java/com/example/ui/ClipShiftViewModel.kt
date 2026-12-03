package com.example.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.PreferencesRepository
import com.example.data.local.ClipShiftDatabase
import com.example.data.local.RenderedClipEntity
import com.example.data.model.AutoEditConfig
import com.example.data.model.AutoEditPreset
import com.example.data.model.AutoPublishSettings
import com.example.data.model.BuiltInStickerType
import com.example.data.model.DefaultLogoConfig
import com.example.data.model.EditorMode
import com.example.data.model.FacebookPageOption
import com.example.data.model.KeyframeMotionConfig
import com.example.data.model.KeyframeMotionPreset
import com.example.data.model.LogoCornerPreset
import com.example.data.model.OverlayMotionPreset
import com.example.data.model.OverlayVideoConfig
import com.example.data.model.ProjectState
import com.example.data.model.RenderSpeedProfile
import com.example.data.model.RenderState
import com.example.data.model.SocialUploadJobStatus
import com.example.data.model.SocialUploadStatusBus
import com.example.data.model.SpeedCurvePreset
import com.example.data.model.StickerOverlayItem
import com.example.data.model.TextAnimationType
import com.example.data.model.TextOverlayItem
import com.example.data.model.TimelineAudioClip
import com.example.data.model.TimelineVideoClip
import com.example.data.model.TransitionType
import com.example.data.model.WatermarkBlurConfig
import com.example.data.model.YouTubePrivacy
import com.example.engine.AudioSfxGenerator
import com.example.engine.BuiltInSfxType
import com.example.engine.MediaStoreExporter
import com.example.engine.OAuthCallbackResult
import com.example.engine.OnlinePackRepository
import com.example.engine.OnlineSfxAsset
import com.example.engine.OnlineStickerAsset
import com.example.engine.RenderProgressBus
import com.example.engine.SecureTokenStore
import com.example.engine.SocialAuthManager
import com.example.engine.SocialPublishWorker
import com.example.engine.VideoMetadataInspector
import com.example.engine.VideoRenderService
import com.example.engine.VoiceRecorderManager
import com.example.engine.VoiceRecordingState
import com.example.ui.strings.AppLanguage
import com.example.ui.strings.stringsFor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

sealed interface OnlineAssetUiState<out T> {
    data object Idle : OnlineAssetUiState<Nothing>
    data object Loading : OnlineAssetUiState<Nothing>
    data class Success<T>(val items: List<T>) : OnlineAssetUiState<T>
    data class Error(val message: String) : OnlineAssetUiState<Nothing>
}

class ClipShiftViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val prefsRepo = PreferencesRepository(appContext)
    private val clipDao = ClipShiftDatabase.getInstance(appContext).renderedClipDao()
    private val voiceRecorder = VoiceRecorderManager(appContext)

    val language: StateFlow<AppLanguage> = prefsRepo.languageFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AppLanguage.BENGALI
    )

    val defaultLogoConfig: StateFlow<DefaultLogoConfig> = prefsRepo.defaultLogoFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DefaultLogoConfig()
    )

    val renderedClips: StateFlow<List<RenderedClipEntity>> = clipDao.observeAll().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val autoPublishSettings: StateFlow<AutoPublishSettings> = prefsRepo.autoPublishFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AutoPublishSettings()
    )

    val uploadJobs: StateFlow<List<SocialUploadJobStatus>> = SocialUploadStatusBus.jobs

    private val _pendingFacebookPages = MutableStateFlow<List<FacebookPageOption>>(emptyList())
    val pendingFacebookPages: StateFlow<List<FacebookPageOption>> = _pendingFacebookPages.asStateFlow()

    private var lastAutoQuickSendOutputPath: String? = null

    val renderState: StateFlow<RenderState> = RenderProgressBus.renderState
    val voiceRecordingState: StateFlow<VoiceRecordingState> = voiceRecorder.state

    private val _projectState = MutableStateFlow(ProjectState())
    val projectState: StateFlow<ProjectState> = _projectState.asStateFlow()

    private val _undoStack = MutableStateFlow<List<ProjectState>>(emptyList())
    private val _redoStack = MutableStateFlow<List<ProjectState>>(emptyList())

    val canUndo: StateFlow<Boolean> = _undoStack.map { it.isNotEmpty() }.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), false
    )
    val canRedo: StateFlow<Boolean> = _redoStack.map { it.isNotEmpty() }.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), false
    )

    private val _isInspectingVideo = MutableStateFlow(false)
    val isInspectingVideo: StateFlow<Boolean> = _isInspectingVideo.asStateFlow()

    private val _playheadPositionMs = MutableStateFlow(0L)
    val playheadPositionMs: StateFlow<Long> = _playheadPositionMs.asStateFlow()

    private val _previewWithEffects = MutableStateFlow(true)
    val previewWithEffects: StateFlow<Boolean> = _previewWithEffects.asStateFlow()

    private val _onlineStickersState = MutableStateFlow<OnlineAssetUiState<OnlineStickerAsset>>(OnlineAssetUiState.Idle)
    val onlineStickersState: StateFlow<OnlineAssetUiState<OnlineStickerAsset>> = _onlineStickersState.asStateFlow()

    private val _onlineSfxState = MutableStateFlow<OnlineAssetUiState<OnlineSfxAsset>>(OnlineAssetUiState.Idle)
    val onlineSfxState: StateFlow<OnlineAssetUiState<OnlineSfxAsset>> = _onlineSfxState.asStateFlow()

    private val _downloadingAssetId = MutableStateFlow<String?>(null)
    val downloadingAssetId: StateFlow<String?> = _downloadingAssetId.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private fun commitProjectChange(recordUndo: Boolean = true, transform: (ProjectState) -> ProjectState) {
        val current = _projectState.value
        val next = transform(current)
        if (next == current) return
        if (recordUndo) {
            _undoStack.value = (_undoStack.value + current).takeLast(30)
            _redoStack.value = emptyList()
        }
        _projectState.value = next
    }

    fun undo() {
        val stack = _undoStack.value
        if (stack.isEmpty()) return
        val previous = stack.last()
        _undoStack.value = stack.dropLast(1)
        _redoStack.value = _redoStack.value + _projectState.value
        _projectState.value = previous
    }

    fun redo() {
        val stack = _redoStack.value
        if (stack.isEmpty()) return
        val next = stack.last()
        _redoStack.value = stack.dropLast(1)
        _undoStack.value = _undoStack.value + _projectState.value
        _projectState.value = next
    }

    fun toggleLanguage() {
        viewModelScope.launch {
            val next = if (language.value == AppLanguage.BENGALI) AppLanguage.ENGLISH else AppLanguage.BENGALI
            prefsRepo.setLanguage(next)
        }
    }

    fun setEditorMode(mode: EditorMode) {
        commitProjectChange(recordUndo = false) { it.copy(mode = mode) }
    }

    fun updatePlayhead(positionMs: Long) {
        _playheadPositionMs.value = positionMs.coerceAtLeast(0L)
    }

    fun setPreviewWithEffects(enabled: Boolean) {
        _previewWithEffects.value = enabled
    }

    fun onVideosPicked(uris: List<Uri>, replaceProject: Boolean) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _isInspectingVideo.value = true
            if (replaceProject) {
                RenderProgressBus.reset()
            }
            val infos = uris.map { VideoMetadataInspector.inspectUri(appContext, it) }
            val newClips = infos.map { info ->
                TimelineVideoClip(
                    uri = info.uri,
                    displayName = info.displayName,
                    sourceDurationMs = info.durationMs,
                    trimStartMs = 0L,
                    trimEndMs = info.durationMs,
                    width = info.width,
                    height = info.height,
                    hasAudio = info.hasAudio,
                    hasCornerLogoDetected = info.hasCornerLogoDetected
                )
            }

            val logoDetected = infos.any { it.hasCornerLogoDetected }
            val suggestedMargin = infos.maxOfOrNull { it.suggestedCornerCropPercent } ?: 0.14f
            val savedLogo = defaultLogoConfig.value
            val hasSavedLogo = savedLogo.autoApply && savedLogo.logoPath != null && File(savedLogo.logoPath).exists()

            if (replaceProject) {
                _undoStack.value = emptyList()
                _redoStack.value = emptyList()
                _playheadPositionMs.value = 0L
                val totalDurMs = newClips.sumOf { it.effectiveDurationMs }.coerceAtLeast(1000L)
                val baseConfig = _projectState.value.editConfig
                val updatedConfig = if (logoDetected) {
                    baseConfig.copy(
                        autoCornerCrop = true,
                        cornerCropPercent = suggestedMargin.coerceAtLeast(baseConfig.cornerCropPercent)
                    )
                } else {
                    baseConfig
                }
                val initialStickers = if (hasSavedLogo) {
                    listOf(buildDefaultLogoSticker(savedLogo, totalDurMs))
                } else {
                    emptyList()
                }
                _projectState.value = ProjectState(
                    mode = _projectState.value.mode,
                    videoClips = newClips,
                    selectedVideoClipId = newClips.firstOrNull()?.id,
                    stickerOverlays = initialStickers,
                    selectedStickerId = initialStickers.firstOrNull()?.id,
                    editConfig = updatedConfig
                )
                if (logoDetected) {
                    _snackbarMessage.value = stringsFor(language.value).autoCornerLogoDetectedToast
                }
            } else {
                commitProjectChange { state ->
                    val updatedClips = state.videoClips + newClips
                    val newTotalDurMs = updatedClips.sumOf { it.effectiveDurationMs }.coerceAtLeast(1000L)
                    val updatedConfig = if (logoDetected && !state.editConfig.autoCornerCrop) {
                        state.editConfig.copy(
                            autoCornerCrop = true,
                            cornerCropPercent = suggestedMargin
                        )
                    } else {
                        state.editConfig
                    }
                    val updatedStickers = state.stickerOverlays.map { s ->
                        if (s.isDefaultLogo) s.copy(endMs = newTotalDurMs) else s
                    }
                    state.copy(
                        videoClips = updatedClips,
                        selectedVideoClipId = newClips.firstOrNull()?.id ?: state.selectedVideoClipId,
                        stickerOverlays = updatedStickers,
                        editConfig = updatedConfig
                    )
                }
                if (logoDetected) {
                    _snackbarMessage.value = stringsFor(language.value).autoCornerLogoDetectedToast
                }
            }
            _isInspectingVideo.value = false
        }
    }

    private fun buildDefaultLogoSticker(logo: DefaultLogoConfig, totalDurMs: Long): StickerOverlayItem {
        return StickerOverlayItem(
            displayName = "Channel Logo",
            localFilePath = logo.logoPath,
            scale = logo.scale,
            anchorX = logo.anchorX,
            anchorY = logo.anchorY,
            opacity = logo.opacity,
            startMs = 0L,
            endMs = totalDurMs.coerceAtLeast(1000L),
            motionPreset = logo.motionPreset,
            isDefaultLogo = true
        )
    }

    fun selectVideoClip(clipId: String) {
        commitProjectChange(recordUndo = false) { it.copy(selectedVideoClipId = clipId) }
    }

    fun trimSelectedVideoClip(trimStartMs: Long, trimEndMs: Long) {
        val selectedId = _projectState.value.primaryClip?.id ?: return
        commitProjectChange { state ->
            state.copy(
                videoClips = state.videoClips.map { clip ->
                    if (clip.id == selectedId) {
                        val maxStart = (clip.sourceDurationMs - 300L).coerceAtLeast(0L)
                        val safeStart = trimStartMs.coerceIn(0L, maxStart)
                        val maxEnd = clip.sourceDurationMs.coerceAtLeast(safeStart + 300L)
                        val safeEnd = trimEndMs.coerceIn(safeStart + 300L, maxEnd)
                        clip.copy(
                            trimStartMs = safeStart,
                            trimEndMs = safeEnd
                        )
                    } else clip
                }
            )
        }
    }

    fun setSelectedVideoSpeed(speed: Float) {
        val selectedId = _projectState.value.primaryClip?.id ?: return
        commitProjectChange { state ->
            state.copy(
                videoClips = state.videoClips.map { clip ->
                    if (clip.id == selectedId) {
                        clip.copy(speedFactor = speed.coerceIn(0.5f, 2.0f), speedCurve = SpeedCurvePreset.CONSTANT)
                    } else clip
                }
            )
        }
    }

    fun setSelectedVideoSpeedCurve(curve: SpeedCurvePreset) {
        val selectedId = _projectState.value.primaryClip?.id ?: return
        commitProjectChange { state ->
            state.copy(
                videoClips = state.videoClips.map { clip ->
                    if (clip.id == selectedId) clip.copy(speedCurve = curve) else clip
                }
            )
        }
    }

    fun setClipTransition(clipId: String, transition: TransitionType) {
        commitProjectChange { state ->
            state.copy(
                videoClips = state.videoClips.map { clip ->
                    if (clip.id == clipId) clip.copy(transitionIn = transition) else clip
                }
            )
        }
    }

    fun splitClipAtPlayhead() {
        val state = _projectState.value
        val playhead = _playheadPositionMs.value
        var cursor = 0L
        var targetIndex = -1
        var localSplitSourceMs = 0L

        for ((index, clip) in state.videoClips.withIndex()) {
            val end = cursor + clip.effectiveDurationMs
            if (playhead in (cursor + 350L)..(end - 350L)) {
                targetIndex = index
                val localEffectiveMs = playhead - cursor
                localSplitSourceMs = clip.trimStartMs + (localEffectiveMs * clip.speedFactor).toLong()
                break
            }
            cursor = end
        }

        if (targetIndex == -1) {
            val selected = state.primaryClip ?: return
            if (selected.trimmedSourceDurationMs < 700L) return
            targetIndex = state.videoClips.indexOfFirst { it.id == selected.id }
            localSplitSourceMs = selected.trimStartMs + selected.trimmedSourceDurationMs / 2L
        }

        val targetClip = state.videoClips[targetIndex]
        val firstHalf = targetClip.copy(trimEndMs = localSplitSourceMs)
        val secondHalf = targetClip.copy(
            id = UUID.randomUUID().toString(),
            trimStartMs = localSplitSourceMs,
            transitionIn = TransitionType.NONE
        )

        commitProjectChange { cur ->
            val updatedList = cur.videoClips.toMutableList().apply {
                removeAt(targetIndex)
                add(targetIndex, secondHalf)
                add(targetIndex, firstHalf)
            }
            cur.copy(videoClips = updatedList, selectedVideoClipId = secondHalf.id)
        }
    }

    fun deleteSelectedVideoClip() {
        val state = _projectState.value
        if (state.videoClips.size <= 1) return
        val targetId = state.primaryClip?.id ?: return
        commitProjectChange { cur ->
            val remaining = cur.videoClips.filterNot { it.id == targetId }
            cur.copy(
                videoClips = remaining,
                selectedVideoClipId = remaining.firstOrNull()?.id
            )
        }
    }

    // Multi-track Audio + Offline & Online SFX
    fun onAudioPicked(uri: Uri, trackIndex: Int) {
        viewModelScope.launch {
            val info = VideoMetadataInspector.inspectAudioUri(appContext, uri)
            val state = _projectState.value
            val trackClips = state.audioClips.filter { it.trackIndex == trackIndex }
            val suggestedStart = (trackClips.maxOfOrNull { it.timelineEndMs } ?: _playheadPositionMs.value)
                .coerceAtMost((state.totalVideoDurationMs - 500L).coerceAtLeast(0L))

            val audioClip = TimelineAudioClip(
                trackIndex = trackIndex.coerceIn(0, 1),
                uri = info.uri,
                displayName = info.displayName,
                sourceDurationMs = info.durationMs,
                trimStartMs = 0L,
                trimEndMs = info.durationMs,
                timelineStartMs = suggestedStart
            )
            commitProjectChange { cur ->
                cur.copy(
                    audioClips = cur.audioClips + audioClip,
                    selectedAudioClipId = audioClip.id
                )
            }
        }
    }

    fun addBuiltInSfx(type: BuiltInSfxType, label: String, trackIndex: Int = 0) {
        viewModelScope.launch {
            val wavFile = AudioSfxGenerator.getOrGenerateSfxFile(appContext, type)
            val totalDur = _projectState.value.totalVideoDurationMs.coerceAtLeast(1000L)
            val startAt = _playheadPositionMs.value.coerceIn(0L, (totalDur - 250L).coerceAtLeast(0L))
            val clip = TimelineAudioClip(
                trackIndex = trackIndex.coerceIn(0, 1),
                uri = Uri.fromFile(wavFile),
                displayName = "SFX: $label",
                sourceDurationMs = type.durationMs,
                trimStartMs = 0L,
                trimEndMs = type.durationMs,
                timelineStartMs = startAt,
                volume = 1.0f
            )
            commitProjectChange { cur ->
                cur.copy(
                    audioClips = cur.audioClips + clip,
                    selectedAudioClipId = clip.id
                )
            }
            _snackbarMessage.value = "${stringsFor(language.value).assetAddedToast}: $label"
        }
    }

    fun startVoiceRecording() {
        val started = voiceRecorder.startRecording(viewModelScope)
        if (!started) {
            _snackbarMessage.value = stringsFor(language.value).micPermissionDenied
        }
    }

    fun stopAndAddVoiceRecording(targetTrack: Int = 1) {
        val result = voiceRecorder.stopRecording() ?: return
        val (file, durationMs) = result
        val state = _projectState.value
        val startMs = _playheadPositionMs.value.coerceIn(0L, (state.totalVideoDurationMs - 300L).coerceAtLeast(0L))
        val clip = TimelineAudioClip(
            trackIndex = targetTrack,
            uri = Uri.fromFile(file),
            displayName = file.nameWithoutExtension,
            sourceDurationMs = durationMs,
            trimStartMs = 0L,
            trimEndMs = durationMs,
            timelineStartMs = startMs,
            volume = 1.15f,
            noiseReduction = true,
            isVoiceover = true
        )
        commitProjectChange { cur ->
            cur.copy(
                audioClips = cur.audioClips + clip,
                selectedAudioClipId = clip.id
            )
        }
    }

    fun cancelVoiceRecording() {
        voiceRecorder.cancelRecording()
    }

    fun selectAudioClip(clipId: String) {
        commitProjectChange(recordUndo = false) { it.copy(selectedAudioClipId = clipId) }
    }

    fun moveAudioClipTimelineOffset(clipId: String, newStartMs: Long, recordUndo: Boolean = true) {
        val maxStart = (_projectState.value.totalVideoDurationMs - 250L).coerceAtLeast(0L)
        commitProjectChange(recordUndo = recordUndo) { cur ->
            cur.copy(
                audioClips = cur.audioClips.map { clip ->
                    if (clip.id == clipId) {
                        clip.copy(timelineStartMs = newStartMs.coerceIn(0L, maxStart))
                    } else clip
                }
            )
        }
    }

    fun toggleAudioClipTrack(clipId: String) {
        commitProjectChange { cur ->
            cur.copy(
                audioClips = cur.audioClips.map { clip ->
                    if (clip.id == clipId) {
                        clip.copy(trackIndex = if (clip.trackIndex == 0) 1 else 0)
                    } else clip
                }
            )
        }
    }

    fun updateSelectedAudioVolume(volume: Float) {
        val id = _projectState.value.primaryAudioClip?.id ?: return
        commitProjectChange { cur ->
            cur.copy(
                audioClips = cur.audioClips.map { clip ->
                    if (clip.id == id) clip.copy(volume = volume.coerceIn(0f, 1.5f)) else clip
                }
            )
        }
    }

    fun toggleAudioNoiseReduction(clipId: String) {
        commitProjectChange { cur ->
            cur.copy(
                audioClips = cur.audioClips.map { clip ->
                    if (clip.id == clipId) clip.copy(noiseReduction = !clip.noiseReduction) else clip
                }
            )
        }
    }

    fun deleteAudioClip(clipId: String) {
        commitProjectChange { cur ->
            val next = cur.audioClips.filterNot { it.id == clipId }
            cur.copy(
                audioClips = next,
                selectedAudioClipId = if (cur.selectedAudioClipId == clipId) next.firstOrNull()?.id else cur.selectedAudioClipId
            )
        }
    }

    // Keyframe Motion (Pan / Zoom Tracking)
    fun selectKeyframeMotionPreset(preset: KeyframeMotionPreset) {
        commitProjectChange { cur ->
            cur.copy(keyframeMotion = KeyframeMotionConfig.fromPreset(preset))
        }
    }

    fun updateKeyframeMotion(transform: (KeyframeMotionConfig) -> KeyframeMotionConfig) {
        commitProjectChange { cur ->
            cur.copy(keyframeMotion = transform(cur.keyframeMotion))
        }
    }

    // Default Channel Logo Persistence & Actions
    fun saveDefaultLogoFromUri(uri: Uri) {
        viewModelScope.launch {
            val savedPath = prefsRepo.copyLogoToInternalStorage(uri) ?: return@launch
            val nextLogo = defaultLogoConfig.value.copy(logoPath = savedPath, autoApply = true)
            prefsRepo.saveDefaultLogoConfig(nextLogo)
            if (_projectState.value.videoClips.isNotEmpty()) {
                val totalDurMs = _projectState.value.totalVideoDurationMs.coerceAtLeast(1000L)
                val newItem = buildDefaultLogoSticker(nextLogo, totalDurMs)
                commitProjectChange { cur ->
                    val filtered = cur.stickerOverlays.filterNot { it.isDefaultLogo }
                    cur.copy(
                        stickerOverlays = filtered + newItem,
                        selectedStickerId = newItem.id
                    )
                }
            }
            _snackbarMessage.value = stringsFor(language.value).defaultLogoSavedToast
        }
    }

    fun updateDefaultLogoCorner(corner: LogoCornerPreset) {
        viewModelScope.launch {
            val updated = defaultLogoConfig.value.copy(
                anchorX = corner.anchorX,
                anchorY = corner.anchorY
            )
            prefsRepo.saveDefaultLogoConfig(updated)
            syncDefaultLogoStickerIfPresent(updated)
        }
    }

    fun updateDefaultLogoSettings(
        autoApply: Boolean? = null,
        scale: Float? = null,
        opacity: Float? = null,
        motionPreset: OverlayMotionPreset? = null
    ) {
        viewModelScope.launch {
            val cur = defaultLogoConfig.value
            val updated = cur.copy(
                autoApply = autoApply ?: cur.autoApply,
                scale = (scale ?: cur.scale).coerceIn(0.12f, 0.55f),
                opacity = (opacity ?: cur.opacity).coerceIn(0.25f, 1.0f),
                motionPreset = motionPreset ?: cur.motionPreset
            )
            prefsRepo.saveDefaultLogoConfig(updated)
            syncDefaultLogoStickerIfPresent(updated)
        }
    }

    private fun syncDefaultLogoStickerIfPresent(updated: DefaultLogoConfig) {
        if (updated.logoPath == null) return
        val hasDefaultOnTimeline = _projectState.value.stickerOverlays.any { it.isDefaultLogo }
        if (!hasDefaultOnTimeline) return
        commitProjectChange(recordUndo = false) { cur ->
            cur.copy(
                stickerOverlays = cur.stickerOverlays.map { s ->
                    if (s.isDefaultLogo) {
                        s.copy(
                            localFilePath = updated.logoPath,
                            anchorX = updated.anchorX,
                            anchorY = updated.anchorY,
                            scale = updated.scale,
                            opacity = updated.opacity,
                            motionPreset = updated.motionPreset
                        )
                    } else s
                }
            )
        }
    }

    fun applyDefaultLogoToTimeline() {
        val logo = defaultLogoConfig.value
        val path = logo.logoPath ?: return
        if (!File(path).exists()) return
        val totalDurMs = _projectState.value.totalVideoDurationMs.coerceAtLeast(1000L)
        val item = buildDefaultLogoSticker(logo, totalDurMs)
        commitProjectChange { cur ->
            val withoutOld = cur.stickerOverlays.filterNot { it.isDefaultLogo }
            cur.copy(
                stickerOverlays = withoutOld + item,
                selectedStickerId = item.id
            )
        }
    }

    fun clearDefaultLogo() {
        viewModelScope.launch {
            prefsRepo.clearDefaultLogo()
            commitProjectChange { cur ->
                val next = cur.stickerOverlays.filterNot { it.isDefaultLogo }
                cur.copy(
                    stickerOverlays = next,
                    selectedStickerId = if (cur.selectedStickerId != null && next.none { it.id == cur.selectedStickerId }) {
                        next.firstOrNull()?.id
                    } else cur.selectedStickerId
                )
            }
        }
    }

    // Online GIF/Sticker & SFX Pack Loader
    fun loadOnlineStickers(category: String = "all", query: String = "") {
        viewModelScope.launch {
            _onlineStickersState.value = OnlineAssetUiState.Loading
            OnlinePackRepository.fetchAnimatedStickers(category, query)
                .onSuccess { list -> _onlineStickersState.value = OnlineAssetUiState.Success(list) }
                .onFailure { err ->
                    _onlineStickersState.value = OnlineAssetUiState.Error(
                        err.localizedMessage ?: "Network unavailable"
                    )
                }
        }
    }

    fun loadOnlineSfx(query: String = "whoosh") {
        viewModelScope.launch {
            _onlineSfxState.value = OnlineAssetUiState.Loading
            OnlinePackRepository.searchOnlineSfx(query)
                .onSuccess { list -> _onlineSfxState.value = OnlineAssetUiState.Success(list) }
                .onFailure { err ->
                    _onlineSfxState.value = OnlineAssetUiState.Error(
                        err.localizedMessage ?: "Network unavailable"
                    )
                }
        }
    }

    fun downloadAndAddOnlineSticker(asset: OnlineStickerAsset) {
        if (_downloadingAssetId.value != null) return
        viewModelScope.launch {
            _downloadingAssetId.value = asset.id
            val ext = if (asset.isGif) "gif" else "png"
            OnlinePackRepository.downloadAssetToCache(appContext, asset.downloadUrl, "stickers", ext)
                .onSuccess { file ->
                    val start = _playheadPositionMs.value
                    val total = _projectState.value.totalVideoDurationMs.coerceAtLeast(4000L)
                    val end = (start + 6000L).coerceAtMost(total).coerceAtLeast(start + 1200L)
                    val item = StickerOverlayItem(
                        displayName = if (asset.isGif) "${asset.title} (GIF)" else asset.title,
                        localFilePath = file.absolutePath,
                        startMs = start,
                        endMs = end,
                        scale = 0.30f,
                        motionPreset = if (asset.isGif) OverlayMotionPreset.NONE else OverlayMotionPreset.POP_BOUNCE
                    )
                    commitProjectChange { cur ->
                        cur.copy(
                            stickerOverlays = cur.stickerOverlays + item,
                            selectedStickerId = item.id
                        )
                    }
                    _snackbarMessage.value = "${stringsFor(language.value).assetAddedToast}: ${asset.title}"
                }
                .onFailure { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "Download failed"
                }
            _downloadingAssetId.value = null
        }
    }

    fun downloadAndAddOnlineSfx(asset: OnlineSfxAsset, trackIndex: Int = 0) {
        if (_downloadingAssetId.value != null) return
        viewModelScope.launch {
            _downloadingAssetId.value = asset.id
            val ext = when {
                asset.mimeType.contains("mpeg") || asset.mimeType.contains("mp3") -> "mp3"
                asset.mimeType.contains("wav") -> "wav"
                else -> "ogg"
            }
            OnlinePackRepository.downloadAssetToCache(appContext, asset.downloadUrl, "sfx", ext)
                .onSuccess { file ->
                    val localUri = Uri.fromFile(file)
                    val info = VideoMetadataInspector.inspectAudioUri(appContext, localUri)
                    val totalDur = _projectState.value.totalVideoDurationMs.coerceAtLeast(1000L)
                    val startAt = _playheadPositionMs.value.coerceIn(0L, (totalDur - 250L).coerceAtLeast(0L))
                    val clip = TimelineAudioClip(
                        trackIndex = trackIndex.coerceIn(0, 1),
                        uri = localUri,
                        displayName = asset.title,
                        sourceDurationMs = info.durationMs,
                        trimStartMs = 0L,
                        trimEndMs = info.durationMs,
                        timelineStartMs = startAt,
                        volume = 1.0f
                    )
                    commitProjectChange { cur ->
                        cur.copy(
                            audioClips = cur.audioClips + clip,
                            selectedAudioClipId = clip.id
                        )
                    }
                    _snackbarMessage.value = "${stringsFor(language.value).assetAddedToast}: ${asset.title}"
                }
                .onFailure { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "Download failed"
                }
            _downloadingAssetId.value = null
        }
    }

    // Custom PNG & Studio Stickers
    fun onCustomPngStickerPicked(uri: Uri) {
        val start = _playheadPositionMs.value
        val total = _projectState.value.totalVideoDurationMs.coerceAtLeast(4000L)
        val end = (start + 6000L).coerceAtMost(total).coerceAtLeast(start + 1000L)
        val item = StickerOverlayItem(
            displayName = "PNG Overlay",
            imageUri = uri,
            startMs = start,
            endMs = end
        )
        commitProjectChange { cur ->
            cur.copy(
                stickerOverlays = cur.stickerOverlays + item,
                selectedStickerId = item.id
            )
        }
    }

    fun addBuiltInSticker(type: BuiltInStickerType) {
        val start = _playheadPositionMs.value
        val total = _projectState.value.totalVideoDurationMs.coerceAtLeast(4000L)
        val end = (start + 5000L).coerceAtMost(total).coerceAtLeast(start + 1000L)
        val item = StickerOverlayItem(
            displayName = type.label,
            builtInType = type,
            startMs = start,
            endMs = end,
            motionPreset = OverlayMotionPreset.POP_BOUNCE
        )
        commitProjectChange { cur ->
            cur.copy(
                stickerOverlays = cur.stickerOverlays + item,
                selectedStickerId = item.id
            )
        }
    }

    fun selectSticker(id: String) {
        commitProjectChange(recordUndo = false) { it.copy(selectedStickerId = id) }
    }

    fun updateSelectedSticker(transform: (StickerOverlayItem) -> StickerOverlayItem) {
        val targetId = _projectState.value.primarySticker?.id ?: return
        commitProjectChange { cur ->
            cur.copy(
                stickerOverlays = cur.stickerOverlays.map { s ->
                    if (s.id == targetId) transform(s) else s
                }
            )
        }
    }

    fun dragSelectedSticker(dxNdc: Float, dyNdc: Float) {
        val targetId = _projectState.value.primarySticker?.id ?: return
        commitProjectChange(recordUndo = false) { cur ->
            cur.copy(
                stickerOverlays = cur.stickerOverlays.map { s ->
                    if (s.id == targetId) {
                        s.copy(
                            anchorX = (s.anchorX + dxNdc).coerceIn(-0.90f, 0.90f),
                            anchorY = (s.anchorY + dyNdc).coerceIn(-0.90f, 0.90f)
                        )
                    } else s
                }
            )
        }
    }

    fun deleteSticker(id: String) {
        commitProjectChange { cur ->
            val next = cur.stickerOverlays.filterNot { it.id == id }
            cur.copy(
                stickerOverlays = next,
                selectedStickerId = if (cur.selectedStickerId == id) next.firstOrNull()?.id else cur.selectedStickerId
            )
        }
    }

    // Overlay Video, Auto BG Remove & Chroma Key
    fun onOverlayVideoPicked(uri: Uri) {
        viewModelScope.launch {
            val info = VideoMetadataInspector.inspectUri(appContext, uri)
            val overlay = OverlayVideoConfig(
                uri = info.uri,
                displayName = info.displayName,
                sourceDurationMs = info.durationMs,
                timelineStartMs = _playheadPositionMs.value,
                hasAudio = info.hasAudio
            )
            commitProjectChange { cur -> cur.copy(overlayVideo = overlay) }
        }
    }

    fun updateOverlayVideo(transform: (OverlayVideoConfig) -> OverlayVideoConfig) {
        commitProjectChange { cur ->
            val current = cur.overlayVideo ?: return@commitProjectChange cur
            cur.copy(overlayVideo = transform(current))
        }
    }

    fun removeOverlayVideo() {
        commitProjectChange { it.copy(overlayVideo = null) }
    }

    // Watermark Blur
    fun updateWatermarkBlur(transform: (WatermarkBlurConfig) -> WatermarkBlurConfig) {
        commitProjectChange { cur ->
            cur.copy(watermarkBlur = transform(cur.watermarkBlur))
        }
    }

    // Text Overlays & Animations
    fun addTextOverlay(text: String, animation: TextAnimationType, colorInt: Int) {
        if (text.isBlank()) return
        val start = _playheadPositionMs.value
        val total = _projectState.value.totalVideoDurationMs.coerceAtLeast(3000L)
        val end = (start + 4000L).coerceAtMost(total)
        val item = TextOverlayItem(
            text = text.trim(),
            colorInt = colorInt,
            startMs = start,
            endMs = end.coerceAtLeast(start + 1000L),
            animation = animation
        )
        commitProjectChange { cur -> cur.copy(textOverlays = cur.textOverlays + item) }
    }

    fun deleteTextOverlay(id: String) {
        commitProjectChange { cur ->
            cur.copy(textOverlays = cur.textOverlays.filterNot { it.id == id })
        }
    }

    // Auto-Edit Presets & Config
    fun selectPreset(preset: AutoEditPreset) {
        commitProjectChange { cur ->
            val currentOverlay = cur.editConfig.overlayText
            val currentRes = cur.editConfig.renderProfile
            val nextConfig = if (preset == AutoEditPreset.CUSTOM) {
                cur.editConfig.copy(preset = AutoEditPreset.CUSTOM)
            } else {
                AutoEditConfig.forPreset(preset).copy(
                    overlayText = currentOverlay,
                    renderProfile = currentRes
                )
            }
            cur.copy(editConfig = nextConfig)
        }
    }

    fun updateConfig(transform: (AutoEditConfig) -> AutoEditConfig) {
        commitProjectChange { cur ->
            cur.copy(editConfig = transform(cur.editConfig).copy(preset = AutoEditPreset.CUSTOM))
        }
    }

    fun setExportResolution(profile: RenderSpeedProfile) {
        commitProjectChange { cur ->
            cur.copy(editConfig = cur.editConfig.copy(renderProfile = profile))
        }
    }

    // Background Hardware Render via ForegroundService
    fun startBackgroundRender() {
        val project = _projectState.value
        if (project.videoClips.isEmpty()) return
        VideoRenderService.start(appContext, project)
    }

    fun cancelRender() {
        VideoRenderService.cancel(appContext)
    }

    fun dismissRenderResult() {
        RenderProgressBus.reset()
    }

    fun saveClipToGallery(clip: RenderedClipEntity) {
        viewModelScope.launch {
            val file = File(clip.outputPath)
            val uri = MediaStoreExporter.saveToGallery(appContext, file, clip.title)
            if (uri != null) {
                clipDao.updateGalleryUri(clip.id, uri)
                _snackbarMessage.value = stringsFor(language.value).savedToGalleryToast
            }
        }
    }

    fun shareClip(clip: RenderedClipEntity) {
        MediaStoreExporter.shareVideo(appContext, clip.outputPath, clip.title)
    }

    fun deleteClip(clip: RenderedClipEntity) {
        viewModelScope.launch {
            runCatching { File(clip.outputPath).delete() }
            clipDao.deleteById(clip.id)
        }
    }

    // Optional One-Time YouTube & Facebook Page OAuth + Silent Background Auto-Publish
    fun connectYouTube() {
        val launched = SocialAuthManager.launchYouTubeConnect(appContext)
        if (!launched) {
            _snackbarMessage.value = stringsFor(language.value).oauthYouTubeConfigHint
        }
    }

    fun connectFacebook() {
        val launched = SocialAuthManager.launchFacebookConnect(appContext)
        if (!launched) {
            _snackbarMessage.value = stringsFor(language.value).oauthFacebookConfigHint
        }
    }

    fun handleOAuthRedirectUri(uri: Uri?) {
        if (uri == null) return
        viewModelScope.launch {
            when (val result = SocialAuthManager.handleOAuthRedirect(appContext, uri)) {
                is OAuthCallbackResult.YouTubeConnected -> {
                    prefsRepo.saveYouTubeChannel(result.account.channelId, result.account.channelName)
                    _snackbarMessage.value = "${stringsFor(language.value).ytConnectedToast} (${result.account.channelName})"
                }
                is OAuthCallbackResult.FacebookPagesLoaded -> {
                    val pages = result.pages
                    if (pages.size == 1) {
                        val page = pages.first()
                        SecureTokenStore.saveFacebookPageToken(appContext, page.pageAccessToken)
                        prefsRepo.saveFacebookPage(page.pageId, page.pageName)
                        _snackbarMessage.value = "${stringsFor(language.value).fbConnectedToast} (${page.pageName})"
                    } else if (pages.size > 1) {
                        _pendingFacebookPages.value = pages
                    }
                }
                is OAuthCallbackResult.Failed -> {
                    _snackbarMessage.value = result.message
                }
                OAuthCallbackResult.Ignored -> Unit
            }
        }
    }

    fun selectFacebookPage(page: FacebookPageOption) {
        viewModelScope.launch {
            SecureTokenStore.saveFacebookPageToken(appContext, page.pageAccessToken)
            prefsRepo.saveFacebookPage(page.pageId, page.pageName)
            _pendingFacebookPages.value = emptyList()
            _snackbarMessage.value = "${stringsFor(language.value).fbConnectedToast} (${page.pageName})"
        }
    }

    fun dismissFacebookPagePicker() {
        _pendingFacebookPages.value = emptyList()
    }

    fun disconnectYouTube() {
        viewModelScope.launch {
            prefsRepo.disconnectYouTube()
        }
    }

    fun disconnectFacebook() {
        viewModelScope.launch {
            prefsRepo.disconnectFacebook()
        }
    }

    fun setQuickSendYouTubeApp(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.updateAutoPublishSettings(quickSendYouTubeApp = enabled)
        }
    }

    fun setQuickSendFacebookApp(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.updateAutoPublishSettings(quickSendFacebookApp = enabled)
        }
    }

    fun updateAutoPublishSettings(
        autoPublishYouTube: Boolean? = null,
        autoPublishFacebook: Boolean? = null,
        skipGallerySave: Boolean? = null,
        youTubePrivacy: YouTubePrivacy? = null,
        titlePrefix: String? = null
    ) {
        viewModelScope.launch {
            prefsRepo.updateAutoPublishSettings(
                autoPublishYouTube = autoPublishYouTube,
                autoPublishFacebook = autoPublishFacebook,
                skipGallerySave = skipGallerySave,
                youTubePrivacy = youTubePrivacy,
                titlePrefix = titlePrefix
            )
        }
    }

    fun maybeAutoQuickSendOnRenderComplete(clip: RenderedClipEntity) {
        if (lastAutoQuickSendOutputPath == clip.outputPath) return
        val settings = autoPublishSettings.value
        val needsYouTubeHandoff = settings.quickSendYouTubeApp && !(settings.autoPublishYouTube && settings.youTubeConnected)
        val needsFacebookHandoff = settings.quickSendFacebookApp && !(settings.autoPublishFacebook && settings.facebookConnected)
        if (!needsYouTubeHandoff && !needsFacebookHandoff) return

        lastAutoQuickSendOutputPath = clip.outputPath
        val titled = formatUploadTitle(clip.title, settings.titlePrefix)
        if (needsYouTubeHandoff) {
            MediaStoreExporter.shareDirectToYouTube(appContext, clip.outputPath, titled)
        } else if (needsFacebookHandoff) {
            MediaStoreExporter.shareDirectToFacebook(appContext, clip.outputPath, titled)
        }
    }

    fun publishClipDirectly(clip: RenderedClipEntity, toYouTube: Boolean, toFacebook: Boolean) {
        val settings = autoPublishSettings.value
        val useApiYt = toYouTube && settings.youTubeConnected
        val useApiFb = toFacebook && settings.facebookConnected

        if (useApiYt || useApiFb) {
            SocialPublishWorker.enqueue(
                context = appContext,
                outputPath = clip.outputPath,
                clipTitle = clip.title,
                editsSummary = clip.appliedEditsSummary,
                settings = settings,
                forceYouTube = useApiYt,
                forceFacebook = useApiFb,
                deleteTempFileAfterSuccess = false
            )
            _snackbarMessage.value = stringsFor(language.value).directPublishStartedToast
            return
        }

        val titled = formatUploadTitle(clip.title, settings.titlePrefix)
        if (toYouTube) {
            MediaStoreExporter.shareDirectToYouTube(appContext, clip.outputPath, titled)
        } else if (toFacebook) {
            MediaStoreExporter.shareDirectToFacebook(appContext, clip.outputPath, titled)
        }
    }

    private fun formatUploadTitle(clipTitle: String, prefix: String): String {
        val trimmed = prefix.trim()
        return if (trimmed.isNotBlank()) "$trimmed - $clipTitle" else clipTitle
    }

    fun dismissCompletedUploadJobs() {
        SocialUploadStatusBus.dismissCompleted()
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    override fun onCleared() {
        super.onCleared()
        voiceRecorder.cancelRecording()
    }
}
