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
import com.example.data.model.RenderState
import com.example.data.model.SourceVideoInfo
import com.example.engine.MediaStoreExporter
import com.example.engine.VideoMetadataInspector
import com.example.engine.VideoRenderEngine
import com.example.ui.strings.AppLanguage
import com.example.ui.strings.stringsFor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

class ClipShiftViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val prefsRepo = PreferencesRepository(appContext)
    private val clipDao = ClipShiftDatabase.getInstance(appContext).renderedClipDao()
    private val renderEngine = VideoRenderEngine(appContext)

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

    val renderState: StateFlow<RenderState> = renderEngine.renderState

    private val _sourceVideo = MutableStateFlow<SourceVideoInfo?>(null)
    val sourceVideo: StateFlow<SourceVideoInfo?> = _sourceVideo.asStateFlow()

    private val _isInspectingVideo = MutableStateFlow(false)
    val isInspectingVideo: StateFlow<Boolean> = _isInspectingVideo.asStateFlow()

    private val _editConfig = MutableStateFlow(AutoEditConfig.forPreset(AutoEditPreset.AUTO_REMIX))
    val editConfig: StateFlow<AutoEditConfig> = _editConfig.asStateFlow()

    private val _previewWithEffects = MutableStateFlow(true)
    val previewWithEffects: StateFlow<Boolean> = _previewWithEffects.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    fun toggleLanguage() {
        viewModelScope.launch {
            val next = if (language.value == AppLanguage.BENGALI) AppLanguage.ENGLISH else AppLanguage.BENGALI
            prefsRepo.setLanguage(next)
        }
    }

    fun onVideoPicked(uri: Uri) {
        viewModelScope.launch {
            _isInspectingVideo.value = true
            renderEngine.resetState()
            val info = VideoMetadataInspector.inspectUri(appContext, uri)
            _sourceVideo.value = info
            _isInspectingVideo.value = false
        }
    }

    fun clearSourceVideo() {
        renderEngine.cancelRender()
        renderEngine.resetState()
        _sourceVideo.value = null
    }

    fun selectPreset(preset: AutoEditPreset) {
        if (preset == AutoEditPreset.CUSTOM) {
            _editConfig.update { it.copy(preset = AutoEditPreset.CUSTOM) }
        } else {
            val currentOverlay = _editConfig.value.overlayText
            _editConfig.value = AutoEditConfig.forPreset(preset).copy(overlayText = currentOverlay)
        }
    }

    fun updateConfig(transform: (AutoEditConfig) -> AutoEditConfig) {
        _editConfig.update { current ->
            transform(current).copy(preset = AutoEditPreset.CUSTOM)
        }
    }

    fun setPreviewWithEffects(enabled: Boolean) {
        _previewWithEffects.value = enabled
    }

    fun startAutoRender() {
        val source = _sourceVideo.value ?: return
        val config = _editConfig.value
        renderEngine.startRender(source, config) { savedClip ->
            viewModelScope.launch {
                val insertedId = clipDao.insert(savedClip)
                val galleryUri = MediaStoreExporter.saveToGallery(
                    appContext,
                    File(savedClip.outputPath),
                    savedClip.title
                )
                if (galleryUri != null) {
                    clipDao.updateGalleryUri(insertedId, galleryUri)
                }
            }
        }
    }

    fun cancelRender() {
        renderEngine.cancelRender()
    }

    fun dismissRenderResult() {
        renderEngine.resetState()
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

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    override fun onCleared() {
        super.onCleared()
        renderEngine.cancelRender()
    }
}
