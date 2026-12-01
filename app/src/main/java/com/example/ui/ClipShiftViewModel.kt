package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.PreferencesRepository
import com.example.data.local.ClipShiftDatabase
import com.example.data.local.RenderedClipEntity
import com.example.data.model.AutoEditConfig
import com.example.data.model.AutoEditPreset
import com.example.data.model.BuiltInStickerType
import com.example.data.model.EditorMode
import com.example.data.model.KeyframeMotionConfig
import com.example.data.model.KeyframeMotionPreset
import com.example.data.model.OverlayVideoConfig
import com.example.data.model.ProjectState
import com.example.data.model.RenderSpeedProfile
import com.example.data.model.RenderState
import com.example.data.model.SpeedCurvePreset
import com.example.data.model.StickerOverlayItem
import com.example.data.model.TextAnimationType
import com.example.data.model.TextOverlayItem
import com.example.data.model.TimelineAudioClip
import com.example.data.model.TimelineVideoClip
import com.example.data.model.TransitionType
import com.example.data.model.WatermarkBlurConfig
import com.example.engine.MediaStoreExporter
import com.example.engine.RenderProgressBus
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

    val renderedClips: StateFlow<List<RenderedClipEntity>> = clipDao.observeAll().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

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
            val newClips = uris.map { uri ->
                val info = VideoMetadataInspector.inspectUri(appContext, uri)
                TimelineVideoClip(
                    uri = info.uri,
                    displayName = info.displayName,
                    sourceDurationMs = info.durationMs,
                    trimStartMs = 0L,
                    trimEndMs = info.durationMs,
                    width = info.width,
                    height = info.height
                )
            }
            if (replaceProject) {
                _undoStack.value = emptyList()
                _redoStack.value = emptyList()
                _playheadPositionMs.value = 0L
                _projectState.value = ProjectState(
                    mode = _projectState.value.mode,
                    videoClips = newClips,
                    selectedVideoClipId = newClips.firstOrNull()?.id,
                    editConfig = _projectState.value.editConfig
                )
            } else {
                commitProjectChange { state ->
                    val updated = state.videoClips + newClips
                    state.copy(
                        videoClips = updated,
                        selectedVideoClipId = newClips.firstOrNull()?.id ?: state.selectedVideoClipId
                    )
                }
            }
            _isInspectingVideo.value = false
        }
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
                        clip.copy(
                            trimStartMs = trimStartMs.coerceIn(0L, clip.sourceDurationMs - 300L),
                            trimEndMs = trimEndMs.coerceIn(trimStartMs + 300L, clip.sourceDurationMs)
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

        // Fallback: split the currently selected clip in half if playhead is right at start/end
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

    // Multi-track Audio (Track 0 & Track 1, side-by-side & layered)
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

    fun startVoiceRecording() {
        voiceRecorder.startRecording(viewModelScope)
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
            endMs = end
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

    // Overlay Video & Chroma Key
    fun onOverlayVideoPicked(uri: Uri) {
        viewModelScope.launch {
            val info = VideoMetadataInspector.inspectUri(appContext, uri)
            val overlay = OverlayVideoConfig(
                uri = info.uri,
                displayName = info.displayName,
                sourceDurationMs = info.durationMs,
                timelineStartMs = _playheadPositionMs.value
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
