package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.SurfaceTexture
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.opengl.GLES11Ext
import android.opengl.GLES20
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.SystemClock
import android.view.Surface
import androidx.annotation.OptIn
import androidx.media3.common.VideoFrameProcessingException
import androidx.media3.common.util.GlProgram
import androidx.media3.common.util.GlUtil
import androidx.media3.common.util.Size
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BaseGlShaderProgram
import androidx.media3.effect.GlEffect
import androidx.media3.effect.GlShaderProgram
import com.example.data.model.OverlayVideoConfig
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.segmentation.Segmentation
import com.google.mlkit.vision.segmentation.Segmenter
import com.google.mlkit.vision.segmentation.selfie.SelfieSegmenterOptions
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.util.concurrent.TimeUnit
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Single-input GPU Picture-in-Picture (PiP) GlEffect for overlay videos.
 *
 * Replaces Media3's dual-sequence MultipleInputVideoGraph compositor (which suffers from
 * sequence-0 duration truncation, ColorInfo mismatch blank/white frames, and anchor scaling bugs)
 * with a self-contained hardware MediaCodec -> SurfaceTexture -> GL_TEXTURE_2D compositor
 * that keeps the main timeline at sequences[0] and supports both ExoPlayer & CompositionPlayer
 * preview as well as hardware Transformer export.
 */
@OptIn(UnstableApi::class)
class PipVideoGlEffect(
    private val overlay: OverlayVideoConfig,
    private val totalMainDurationMs: Long,
    private val forPreview: Boolean = false
) : GlEffect {

    override fun isNoOp(inputWidth: Int, inputHeight: Int): Boolean = false

    @Throws(VideoFrameProcessingException::class)
    override fun toGlShaderProgram(context: Context, useHdr: Boolean): GlShaderProgram {
        return PipVideoShaderProgram(
            context = context.applicationContext,
            useHdr = useHdr,
            overlay = overlay,
            totalMainDurationMs = totalMainDurationMs,
            forPreview = forPreview
        )
    }

    companion object {
        /**
         * Computes aspect-preserving OpenGL UV rectangle [minU, minV, maxU, maxV] in 0..1
         * for placing an overlay inside the main video frame without stretching or collapsing.
         */
        internal fun computePipUvRect(
            mainWidth: Int,
            mainHeight: Int,
            ovDisplayWidth: Int,
            ovDisplayHeight: Int,
            scale: Float,
            anchorX: Float,
            anchorY: Float
        ): FloatArray {
            val mainAspect = mainWidth.coerceAtLeast(1).toFloat() / mainHeight.coerceAtLeast(1).toFloat()
            val ovAspect = ovDisplayWidth.coerceAtLeast(1).toFloat() / ovDisplayHeight.coerceAtLeast(1).toFloat()
            val box = scale.coerceIn(0.15f, 0.95f)

            val uvW: Float
            val uvH: Float
            if (ovAspect >= mainAspect) {
                uvW = box
                uvH = (box * (mainAspect / ovAspect)).coerceIn(0.08f, 0.95f)
            } else {
                uvH = box
                uvW = (box * (ovAspect / mainAspect)).coerceIn(0.08f, 0.95f)
            }

            val halfW = uvW * 0.5f
            val halfH = uvH * 0.5f
            val rawCenterU = ((anchorX.coerceIn(-1f, 1f) + 1f) * 0.5f)
            val rawCenterV = ((anchorY.coerceIn(-1f, 1f) + 1f) * 0.5f)
            val centerU = rawCenterU.coerceIn(halfW.coerceAtMost(0.5f), (1f - halfW).coerceAtLeast(0.5f))
            val centerV = rawCenterV.coerceIn(halfH.coerceAtMost(0.5f), (1f - halfH).coerceAtLeast(0.5f))

            return floatArrayOf(
                (centerU - halfW).coerceIn(0f, 1f),
                (centerV - halfH).coerceIn(0f, 1f),
                (centerU + halfW).coerceIn(0f, 1f),
                (centerV + halfH).coerceIn(0f, 1f)
            )
        }

        internal fun computeTargetSourceUs(
            presentationTimeUs: Long,
            overlay: OverlayVideoConfig
        ): Long = computeTargetSourceUs(
            presentationTimeUs = presentationTimeUs,
            overlayStartMs = overlay.timelineStartMs,
            trimStartMs = overlay.trimStartMs,
            speedFactor = overlay.speedFactor
        )

        internal fun computeTargetSourceUs(
            presentationTimeUs: Long,
            overlayStartMs: Long,
            trimStartMs: Long,
            speedFactor: Float
        ): Long {
            val overlayStartUs = overlayStartMs.coerceAtLeast(0L) * 1000L
            val trimStartUs = trimStartMs.coerceAtLeast(0L) * 1000L
            val speed = speedFactor.coerceIn(0.5f, 2.0f)
            val elapsedUs = (presentationTimeUs - overlayStartUs).coerceAtLeast(0L)
            return trimStartUs + (elapsedUs * speed).toLong()
        }
    }
}

@OptIn(UnstableApi::class)
private class PipVideoShaderProgram(
    private val context: Context,
    useHdr: Boolean,
    private val overlay: OverlayVideoConfig,
    totalMainDurationMs: Long,
    private val forPreview: Boolean
) : BaseGlShaderProgram(useHdr, 1) {

    private var outWidth = 1
    private var outHeight = 1

    // Composite shader (sampler2D + sampler2D + mask sampler2D -> output FBO)
    private var compositeProgram: GlProgram? = null

    // OES -> GL_TEXTURE_2D blit shader (raw GLES20 so GL_TEXTURE_EXTERNAL_OES binds safely)
    private var oesProgramId = 0
    private var oesPosAttrib = -1
    private var oesTexAttrib = -1
    private var oesTexUniform = -1
    private var oesMatrixUniform = -1
    private val quadPosBuffer: FloatBuffer = ByteBuffer.allocateDirect(QUAD_POS.size * 4)
        .order(ByteOrder.nativeOrder()).asFloatBuffer().apply { put(QUAD_POS); position(0) }
    private val quadUvBuffer: FloatBuffer = ByteBuffer.allocateDirect(QUAD_UV.size * 4)
        .order(ByteOrder.nativeOrder()).asFloatBuffer().apply { put(QUAD_UV); position(0) }

    // Overlay OES & 2D FBO textures
    private var oesTexId = 0
    private var ov2dTexId = 0
    private var ov2dFboId = 0
    private var ov2dWidth = 320
    private var ov2dHeight = 180
    private var ovDisplayWidth = 16
    private var ovDisplayHeight = 9
    private val stMatrix = FloatArray(16) { idx -> if (idx % 5 == 0) 1f else 0f }

    // SurfaceTexture + MediaCodec decoder
    private var surfaceThread: HandlerThread? = null
    private var surfaceHandler: Handler? = null
    private var surfaceTexture: SurfaceTexture? = null
    private var decoderSurface: Surface? = null
    private var extractor: MediaExtractor? = null
    private var codec: MediaCodec? = null
    private var videoTrackIndex = -1
    private var decoderReady = false
    private var decoderFailed = false
    private var hasDecodedFrame = false
    private var currentFramePtsUs = -1L
    private var inputEos = false
    private var outputEos = false

    private val frameSyncLock = Object()
    @Volatile
    private var frameAvailable = false

    // Offline ML Kit Auto BG Remove resources (used only when overlay.autoBgRemove == true)
    private val maskSize = if (forPreview) 128 else 144
    private var downsampleProgram: GlProgram? = null
    private var downsampleFboId = 0
    private var downsampleTexId = 0
    private var maskTexId = 0
    private var maskReadBuffer: ByteBuffer? = null
    private var maskSmallBitmap: Bitmap? = null
    private var maskByteBuffer: ByteBuffer? = null
    private var maskWidth = maskSize
    private var maskHeight = maskSize
    private var hasValidMask = false
    private var maskFrameCounter = 0
    private var segmenter: Segmenter? = null

    // Pre-allocated per-frame scratch buffers to avoid GC overhead over long renders
    private val prevFbo = IntArray(1)
    private val prevViewport = IntArray(4)
    private val keyColorArray = floatArrayOf(
        overlay.chromaKeyColor.r,
        overlay.chromaKeyColor.g,
        overlay.chromaKeyColor.b
    )
    private val codecBufferInfo = MediaCodec.BufferInfo()

    private val totalMainDurationMsSafe = totalMainDurationMs
    private val trimStartUs = overlay.trimStartMs.coerceAtLeast(0L) * 1000L
    private val overlayWindowDurUs: Long = run {
        val effDurMs = overlay.effectiveDurationMs.coerceAtLeast(300L)
        val availMainMs = (totalMainDurationMs - overlay.timelineStartMs).coerceAtLeast(effDurMs)
        effDurMs.coerceAtMost(availMainMs).coerceAtLeast(300L) * 1000L
    }

    init {
        try {
            compositeProgram = GlProgram(VERTEX_SHADER, COMPOSITE_FRAGMENT).apply {
                setBufferAttribute(
                    "aFramePosition",
                    GlUtil.getNormalizedCoordinateBounds(),
                    GlUtil.HOMOGENEOUS_COORDINATE_VECTOR_SIZE
                )
            }
            initOesBlitProgram()
            initDecoderPipeline()
            if (overlay.autoBgRemove && !decoderFailed) {
                initAutoBgMaskResources()
            }
        } catch (e: Exception) {
            throw VideoFrameProcessingException(e)
        }
    }

    private fun initOesBlitProgram() {
        val vs = compileShader(GLES20.GL_VERTEX_SHADER, OES_VERTEX_SHADER)
        val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, OES_FRAGMENT_SHADER)
        val prog = GLES20.glCreateProgram()
        GLES20.glAttachShader(prog, vs)
        GLES20.glAttachShader(prog, fs)
        GLES20.glLinkProgram(prog)
        val linkStatus = IntArray(1)
        GLES20.glGetProgramiv(prog, GLES20.GL_LINK_STATUS, linkStatus, 0)
        GLES20.glDeleteShader(vs)
        GLES20.glDeleteShader(fs)
        if (linkStatus[0] != GLES20.GL_TRUE) {
            val log = GLES20.glGetProgramInfoLog(prog)
            GLES20.glDeleteProgram(prog)
            throw IllegalStateException("OES blit shader link failed: $log")
        }
        oesProgramId = prog
        oesPosAttrib = GLES20.glGetAttribLocation(prog, "aPosition")
        oesTexAttrib = GLES20.glGetAttribLocation(prog, "aTexCoord")
        oesTexUniform = GLES20.glGetUniformLocation(prog, "uOesTex")
        oesMatrixUniform = GLES20.glGetUniformLocation(prog, "uSTMatrix")
    }

    private fun compileShader(type: Int, src: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, src)
        GLES20.glCompileShader(shader)
        val compiled = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, compiled, 0)
        if (compiled[0] != GLES20.GL_TRUE) {
            val log = GLES20.glGetShaderInfoLog(shader)
            GLES20.glDeleteShader(shader)
            throw IllegalStateException("Shader compile failed: $log")
        }
        return shader
    }

    private fun initDecoderPipeline() {
        runCatching {
            val mediaExtractor = MediaExtractor().apply {
                setDataSource(context, overlay.uri, null)
            }
            var foundTrack = -1
            var foundFormat: MediaFormat? = null
            for (i in 0 until mediaExtractor.trackCount) {
                val fmt = mediaExtractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME) ?: ""
                if (mime.startsWith("video/")) {
                    foundTrack = i
                    foundFormat = fmt
                    break
                }
            }
            if (foundTrack < 0 || foundFormat == null) {
                mediaExtractor.release()
                decoderFailed = true
                return
            }
            mediaExtractor.selectTrack(foundTrack)
            if (trimStartUs > 0L) {
                mediaExtractor.seekTo(trimStartUs, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
            }

            val rawW = if (foundFormat.containsKey(MediaFormat.KEY_WIDTH)) {
                foundFormat.getInteger(MediaFormat.KEY_WIDTH).coerceAtLeast(16)
            } else 640
            val rawH = if (foundFormat.containsKey(MediaFormat.KEY_HEIGHT)) {
                foundFormat.getInteger(MediaFormat.KEY_HEIGHT).coerceAtLeast(16)
            } else 360

            val rotation = if (foundFormat.containsKey(MediaFormat.KEY_ROTATION)) {
                foundFormat.getInteger(MediaFormat.KEY_ROTATION)
            } else {
                val mmr = MediaMetadataRetriever()
                try {
                    mmr.setDataSource(context, overlay.uri)
                    mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
                } catch (_: Throwable) {
                    0
                } finally {
                    runCatching { mmr.release() }
                }
            }

            if (rotation == 90 || rotation == 270) {
                ovDisplayWidth = rawH
                ovDisplayHeight = rawW
            } else {
                ovDisplayWidth = rawW
                ovDisplayHeight = rawH
            }

            val maxCap = if (forPreview) 420 else 640
            val maxSide = max(ovDisplayWidth, ovDisplayHeight).coerceAtLeast(1)
            val scaleDown = if (maxSide > maxCap) maxCap.toFloat() / maxSide.toFloat() else 1f
            ov2dWidth = (ovDisplayWidth * scaleDown).roundToInt().coerceAtLeast(32)
            ov2dHeight = (ovDisplayHeight * scaleDown).roundToInt().coerceAtLeast(32)

            // Allocate OES texture and 2D target FBO texture
            val texs = IntArray(2)
            GLES20.glGenTextures(2, texs, 0)
            oesTexId = texs[0]
            ov2dTexId = texs[1]

            GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, oesTexId)
            GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
            GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
            GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
            GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
            GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, 0)

            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, ov2dTexId)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
            GLES20.glTexImage2D(
                GLES20.GL_TEXTURE_2D, 0, GLES20.GL_RGBA,
                ov2dWidth, ov2dHeight, 0, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, null
            )
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, 0)

            val fbos = IntArray(1)
            GLES20.glGenFramebuffers(1, fbos, 0)
            ov2dFboId = fbos[0]
            GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, ov2dFboId)
            GLES20.glFramebufferTexture2D(
                GLES20.GL_FRAMEBUFFER, GLES20.GL_COLOR_ATTACHMENT0,
                GLES20.GL_TEXTURE_2D, ov2dTexId, 0
            )
            GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0)

            val thread = HandlerThread("ClipShiftPipSurface").apply { start() }
            val handler = Handler(thread.looper)
            surfaceThread = thread
            surfaceHandler = handler

            val st = SurfaceTexture(oesTexId).apply {
                setDefaultBufferSize(rawW, rawH)
                setOnFrameAvailableListener({
                    synchronized(frameSyncLock) {
                        frameAvailable = true
                        frameSyncLock.notifyAll()
                    }
                }, handler)
            }
            surfaceTexture = st
            val surf = Surface(st)
            decoderSurface = surf

            val mime = foundFormat.getString(MediaFormat.KEY_MIME) ?: "video/avc"
            if (!forPreview && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                runCatching { foundFormat.setInteger(MediaFormat.KEY_PRIORITY, 1) }
            }
            val mc = MediaCodec.createDecoderByType(mime).apply {
                configure(foundFormat, surf, null, 0)
                start()
            }

            extractor = mediaExtractor
            codec = mc
            videoTrackIndex = foundTrack
            decoderReady = true
        }.onFailure {
            decoderFailed = true
            releaseDecoderOnly()
        }
    }

    private fun initAutoBgMaskResources() {
        downsampleProgram = GlProgram(VERTEX_SHADER, DOWNSAMPLE_FRAGMENT).apply {
            setBufferAttribute(
                "aFramePosition",
                GlUtil.getNormalizedCoordinateBounds(),
                GlUtil.HOMOGENEOUS_COORDINATE_VECTOR_SIZE
            )
        }
        maskReadBuffer = ByteBuffer.allocateDirect(maskSize * maskSize * 4).order(ByteOrder.nativeOrder())
        maskSmallBitmap = Bitmap.createBitmap(maskSize, maskSize, Bitmap.Config.ARGB_8888)
        val buf = ByteBuffer.allocateDirect(maskSize * maskSize).order(ByteOrder.nativeOrder())
        buf.put(ByteArray(maskSize * maskSize) { 255.toByte() })
        buf.rewind()
        maskByteBuffer = buf

        val texs = IntArray(2)
        GLES20.glGenTextures(2, texs, 0)
        downsampleTexId = texs[0]
        maskTexId = texs[1]

        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, downsampleTexId)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexImage2D(
            GLES20.GL_TEXTURE_2D, 0, GLES20.GL_RGBA,
            maskSize, maskSize, 0, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, null
        )

        val fbos = IntArray(1)
        GLES20.glGenFramebuffers(1, fbos, 0)
        downsampleFboId = fbos[0]
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, downsampleFboId)
        GLES20.glFramebufferTexture2D(
            GLES20.GL_FRAMEBUFFER, GLES20.GL_COLOR_ATTACHMENT0,
            GLES20.GL_TEXTURE_2D, downsampleTexId, 0
        )
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0)

        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, maskTexId)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glPixelStorei(GLES20.GL_UNPACK_ALIGNMENT, 1)
        GLES20.glTexImage2D(
            GLES20.GL_TEXTURE_2D, 0, GLES20.GL_LUMINANCE,
            maskSize, maskSize, 0, GLES20.GL_LUMINANCE, GLES20.GL_UNSIGNED_BYTE, buf
        )
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, 0)

        val options = SelfieSegmenterOptions.Builder()
            .setDetectorMode(SelfieSegmenterOptions.STREAM_MODE)
            .enableRawSizeMask()
            .build()
        segmenter = Segmentation.getClient(options)
    }

    override fun configure(inputWidth: Int, inputHeight: Int): Size {
        outWidth = inputWidth.coerceAtLeast(1)
        outHeight = inputHeight.coerceAtLeast(1)
        return Size(outWidth, outHeight)
    }

    @Throws(VideoFrameProcessingException::class)
    override fun drawFrame(inputTexId: Int, presentationTimeUs: Long) {
        val compProg = compositeProgram ?: return
        try {
            GLES20.glGetIntegerv(GLES20.GL_FRAMEBUFFER_BINDING, prevFbo, 0)
            GLES20.glGetIntegerv(GLES20.GL_VIEWPORT, prevViewport, 0)

            val activeStartMs = if (forPreview) LivePreviewOverrides.ovTimelineStartMs else overlay.timelineStartMs
            val activeScale = if (forPreview) LivePreviewOverrides.ovScale else overlay.scale
            val activeAnchorX = if (forPreview) LivePreviewOverrides.ovAnchorX else overlay.anchorX
            val activeAnchorY = if (forPreview) LivePreviewOverrides.ovAnchorY else overlay.anchorY
            val activeOpacity = if (forPreview) LivePreviewOverrides.ovOpacity else overlay.opacity
            val activeMirror = if (forPreview) LivePreviewOverrides.ovMirrorHorizontal else overlay.mirrorHorizontal
            val activeAutoBg = if (forPreview) LivePreviewOverrides.ovAutoBgRemove else overlay.autoBgRemove
            val activeChroma = if (forPreview) LivePreviewOverrides.ovChromaEnabled else overlay.chromaKeyEnabled
            val activeChromaColor = if (forPreview) LivePreviewOverrides.ovChromaColor else overlay.chromaKeyColor
            val activeChromaSim = if (forPreview) LivePreviewOverrides.ovChromaSim else overlay.chromaSimilarity
            val activeChromaSmooth = if (forPreview) LivePreviewOverrides.ovChromaSmooth else overlay.chromaSmoothness

            keyColorArray[0] = activeChromaColor.r
            keyColorArray[1] = activeChromaColor.g
            keyColorArray[2] = activeChromaColor.b

            val activeStartUs = activeStartMs.coerceAtLeast(0L) * 1000L
            val activeWinDurUs = if (totalMainDurationMsSafe > 0L) {
                val effDurMs = overlay.effectiveDurationMs.coerceAtLeast(300L)
                val availMainMs = (totalMainDurationMsSafe - activeStartMs).coerceAtLeast(300L)
                effDurMs.coerceAtMost(availMainMs).coerceAtLeast(300L) * 1000L
            } else {
                overlayWindowDurUs
            }
            val activeEndUs = activeStartUs + activeWinDurUs

            val inOverlayWindow = decoderReady && !decoderFailed &&
                presentationTimeUs in activeStartUs..activeEndUs

            if (inOverlayWindow) {
                if (activeAutoBg && segmenter == null) {
                    runCatching { initAutoBgMaskResources() }
                }
                val targetSourceUs = PipVideoGlEffect.computeTargetSourceUs(
                    presentationTimeUs = presentationTimeUs,
                    overlayStartMs = activeStartMs,
                    trimStartMs = overlay.trimStartMs,
                    speedFactor = overlay.speedFactor
                )
                val updatedNewFrame = advanceDecoderTo(targetSourceUs)
                if (updatedNewFrame) {
                    blitOesTo2D()
                }
                if (hasDecodedFrame && activeAutoBg) {
                    val sampleInterval = if (forPreview) 3 else 2
                    if (maskFrameCounter % sampleInterval == 0 || !hasValidMask) {
                        updateSegmentationMask()
                    }
                    maskFrameCounter++
                }
            }

            GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, prevFbo[0])
            GLES20.glViewport(prevViewport[0], prevViewport[1], prevViewport[2], prevViewport[3])
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
            GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)

            val showOverlay = inOverlayWindow && hasDecodedFrame
            val pipRect = PipVideoGlEffect.computePipUvRect(
                mainWidth = outWidth,
                mainHeight = outHeight,
                ovDisplayWidth = ovDisplayWidth,
                ovDisplayHeight = ovDisplayHeight,
                scale = activeScale,
                anchorX = activeAnchorX,
                anchorY = activeAnchorY
            )
            val useMaskTex = if (maskTexId != 0) maskTexId else ov2dTexId

            compProg.use()
            compProg.setSamplerTexIdUniform("uMainTex", inputTexId, 0)
            compProg.setSamplerTexIdUniform("uOvTex", if (ov2dTexId != 0) ov2dTexId else inputTexId, 1)
            compProg.setSamplerTexIdUniform("uMaskTex", if (useMaskTex != 0) useMaskTex else inputTexId, 2)
            compProg.setFloatUniform("uHasOverlay", if (showOverlay) 1f else 0f)
            compProg.setFloatsUniform("uOvRect", pipRect)
            compProg.setFloatUniform("uOpacity", activeOpacity.coerceIn(0.05f, 1.0f))
            compProg.setFloatUniform("uMirrorHorizontal", if (activeMirror) 1f else 0f)
            compProg.setFloatUniform("uAutoBgEnabled", if (activeAutoBg && hasValidMask) 1f else 0f)
            compProg.setFloatUniform("uChromaEnabled", if (activeChroma) 1f else 0f)
            compProg.setFloatsUniform("uKeyColor", keyColorArray)
            compProg.setFloatUniform("uChromaSim", activeChromaSim.coerceIn(0.05f, 0.85f))
            compProg.setFloatUniform("uChromaSmooth", activeChromaSmooth.coerceIn(0.02f, 0.40f))
            compProg.bindAttributesAndUniforms()

            GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
            GlUtil.checkGlError()
        } catch (e: Exception) {
            throw VideoFrameProcessingException(e, presentationTimeUs)
        }
    }

    private fun advanceDecoderTo(targetUs: Long): Boolean {
        val ext = extractor ?: return false
        val mc = codec ?: return false
        var decodedNewTexture = false

        runCatching {
            // Backward seek OR large forward scrub/cold jump -> seek MediaExtractor to nearest sync frame
            val needsSeek = (!hasDecodedFrame && targetUs > trimStartUs + 300_000L) ||
                (currentFramePtsUs >= 0L && (targetUs < currentFramePtsUs - 200_000L || targetUs > currentFramePtsUs + 650_000L))
            if (needsSeek) {
                mc.flush()
                ext.seekTo(targetUs.coerceAtLeast(0L), MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
                inputEos = false
                outputEos = false
                currentFramePtsUs = -1L
            }

            if (hasDecodedFrame && currentFramePtsUs >= targetUs) {
                return false
            }

            val info = codecBufferInfo
            // Give hardware decoder sufficient steps on first frame / seek warmup so paused scrubs never draw blank
            val isWarmingUp = !hasDecodedFrame
            val maxSteps = when {
                isWarmingUp -> 96
                forPreview -> 24
                else -> 48
            }
            val outputTimeoutUs = if (isWarmingUp) 2_500L else 1_000L
            var steps = 0
            while (!outputEos && currentFramePtsUs < targetUs && steps < maxSteps) {
                steps++

                if (!inputEos) {
                    val inIdx = mc.dequeueInputBuffer(if (isWarmingUp) 1_000L else 500L)
                    if (inIdx >= 0) {
                        val buf = mc.getInputBuffer(inIdx)
                        val sampleSize = if (buf != null) ext.readSampleData(buf, 0) else -1
                        if (sampleSize < 0) {
                            mc.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputEos = true
                        } else {
                            val samplePts = ext.sampleTime.coerceAtLeast(0L)
                            mc.queueInputBuffer(inIdx, 0, sampleSize, samplePts, 0)
                            ext.advance()
                        }
                    }
                }

                val outIdx = mc.dequeueOutputBuffer(info, outputTimeoutUs)
                when {
                    outIdx >= 0 -> {
                        if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            outputEos = true
                        }
                        val pts = info.presentationTimeUs
                        val closeEnoughForFirstFrame = isWarmingUp && (pts >= targetUs - 120_000L || outputEos || steps >= maxSteps - 4)
                        val catchingUpFast = !closeEnoughForFirstFrame &&
                            pts < targetUs - 35_000L && !outputEos && steps < maxSteps - 1
                        if (info.size > 0 && !catchingUpFast) {
                            synchronized(frameSyncLock) { frameAvailable = false }
                            mc.releaseOutputBuffer(outIdx, true)
                            if (awaitSurfaceFrame()) {
                                currentFramePtsUs = pts
                                hasDecodedFrame = true
                                decodedNewTexture = true
                            }
                        } else {
                            mc.releaseOutputBuffer(outIdx, false)
                            if (info.size > 0 && pts > currentFramePtsUs) {
                                currentFramePtsUs = pts
                            }
                        }
                    }
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        val outFmt = mc.outputFormat
                        if (outFmt.containsKey(MediaFormat.KEY_WIDTH) &&
                            outFmt.containsKey(MediaFormat.KEY_HEIGHT)
                        ) {
                            // Keep configured OES buffer geometry consistent
                        }
                    }
                }
            }
        }.onFailure {
            decoderFailed = true
        }
        return decodedNewTexture
    }

    private fun awaitSurfaceFrame(): Boolean {
        synchronized(frameSyncLock) {
            val deadline = SystemClock.uptimeMillis() + 65L
            while (!frameAvailable) {
                val remain = deadline - SystemClock.uptimeMillis()
                if (remain <= 0L) return false
                frameSyncLock.wait(remain)
            }
            frameAvailable = false
        }
        val st = surfaceTexture ?: return false
        st.updateTexImage()
        st.getTransformMatrix(stMatrix)
        return true
    }

    private fun blitOesTo2D() {
        if (oesProgramId == 0 || ov2dFboId == 0 || oesTexId == 0) return
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, ov2dFboId)
        GLES20.glViewport(0, 0, ov2dWidth, ov2dHeight)
        GLES20.glDisable(GLES20.GL_BLEND)
        GLES20.glDisable(GLES20.GL_SCISSOR_TEST)
        GLES20.glDisable(GLES20.GL_DEPTH_TEST)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)

        GLES20.glUseProgram(oesProgramId)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, oesTexId)
        GLES20.glUniform1i(oesTexUniform, 0)
        GLES20.glUniformMatrix4fv(oesMatrixUniform, 1, false, stMatrix, 0)

        quadPosBuffer.position(0)
        GLES20.glEnableVertexAttribArray(oesPosAttrib)
        GLES20.glVertexAttribPointer(oesPosAttrib, 2, GLES20.GL_FLOAT, false, 0, quadPosBuffer)

        quadUvBuffer.position(0)
        GLES20.glEnableVertexAttribArray(oesTexAttrib)
        GLES20.glVertexAttribPointer(oesTexAttrib, 2, GLES20.GL_FLOAT, false, 0, quadUvBuffer)

        GLES20.glClearColor(0f, 0f, 0f, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)

        GLES20.glDisableVertexAttribArray(oesPosAttrib)
        GLES20.glDisableVertexAttribArray(oesTexAttrib)
        GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, 0)
        GLES20.glUseProgram(0)
    }

    private fun updateSegmentationMask() {
        val dsProg = downsampleProgram ?: return
        val readBuf = maskReadBuffer ?: return
        val bmp = maskSmallBitmap ?: return
        val seg = segmenter ?: return
        if (ov2dTexId == 0 || downsampleFboId == 0 || maskTexId == 0) return

        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, downsampleFboId)
        GLES20.glViewport(0, 0, maskSize, maskSize)
        dsProg.use()
        dsProg.setSamplerTexIdUniform("uTexSampler", ov2dTexId, 0)
        dsProg.bindAttributesAndUniforms()
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)

        readBuf.rewind()
        GLES20.glReadPixels(0, 0, maskSize, maskSize, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, readBuf)
        readBuf.rewind()
        bmp.copyPixelsFromBuffer(readBuf)

        val segMask = runCatching {
            val image = InputImage.fromBitmap(bmp, 0)
            Tasks.await(seg.process(image), 160L, TimeUnit.MILLISECONDS)
        }.getOrNull() ?: return

        val mw = segMask.width.coerceAtLeast(1)
        val mh = segMask.height.coerceAtLeast(1)
        val floatBuf = segMask.buffer
        floatBuf.rewind()
        val total = mw * mh
        var byteBuf = maskByteBuffer
        if (byteBuf == null || byteBuf.capacity() != total) {
            byteBuf = ByteBuffer.allocateDirect(total).order(ByteOrder.nativeOrder())
            maskByteBuffer = byteBuf
        }
        byteBuf.rewind()
        for (i in 0 until total) {
            val conf = if (floatBuf.remaining() >= 4) floatBuf.float else 1f
            byteBuf.put((conf.coerceIn(0f, 1f) * 255f).roundToInt().toByte())
        }
        byteBuf.rewind()
        maskWidth = mw
        maskHeight = mh
        hasValidMask = true

        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, maskTexId)
        GLES20.glPixelStorei(GLES20.GL_UNPACK_ALIGNMENT, 1)
        GLES20.glTexImage2D(
            GLES20.GL_TEXTURE_2D, 0, GLES20.GL_LUMINANCE,
            maskWidth, maskHeight, 0, GLES20.GL_LUMINANCE, GLES20.GL_UNSIGNED_BYTE, byteBuf
        )
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, 0)
    }

    private fun releaseDecoderOnly() {
        runCatching { codec?.stop() }
        runCatching { codec?.release() }
        codec = null
        runCatching { extractor?.release() }
        extractor = null
        runCatching { decoderSurface?.release() }
        decoderSurface = null
        runCatching { surfaceTexture?.release() }
        surfaceTexture = null
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR2) {
                surfaceThread?.quitSafely()
            } else {
                surfaceThread?.quit()
            }
        }
        surfaceThread = null
        surfaceHandler = null
    }

    override fun release() {
        super.release()
        releaseDecoderOnly()
        runCatching { compositeProgram?.delete() }
        compositeProgram = null
        runCatching { downsampleProgram?.delete() }
        downsampleProgram = null
        runCatching {
            if (oesProgramId != 0) GLES20.glDeleteProgram(oesProgramId)
        }
        oesProgramId = 0
        runCatching {
            val fbos = intArrayOf(ov2dFboId, downsampleFboId).filter { it != 0 }.toIntArray()
            if (fbos.isNotEmpty()) GLES20.glDeleteFramebuffers(fbos.size, fbos, 0)
            val texs = intArrayOf(oesTexId, ov2dTexId, downsampleTexId, maskTexId).filter { it != 0 }.toIntArray()
            if (texs.isNotEmpty()) GLES20.glDeleteTextures(texs.size, texs, 0)
        }
        runCatching {
            maskSmallBitmap?.let { if (!it.isRecycled) it.recycle() }
        }
        maskSmallBitmap = null
        runCatching { segmenter?.close() }
        segmenter = null
    }

    companion object {
        private val QUAD_POS = floatArrayOf(
            -1f, -1f,
            1f, -1f,
            -1f, 1f,
            1f, 1f
        )
        private val QUAD_UV = floatArrayOf(
            0f, 0f,
            1f, 0f,
            0f, 1f,
            1f, 1f
        )

        private const val VERTEX_SHADER = """
            attribute vec4 aFramePosition;
            varying vec2 vTexSamplingCoord;
            void main() {
                gl_Position = aFramePosition;
                vTexSamplingCoord = aFramePosition.xy * 0.5 + 0.5;
            }
        """

        private const val OES_VERTEX_SHADER = """
            attribute vec2 aPosition;
            attribute vec2 aTexCoord;
            uniform mat4 uSTMatrix;
            varying vec2 vOesCoord;
            void main() {
                gl_Position = vec4(aPosition, 0.0, 1.0);
                vOesCoord = (uSTMatrix * vec4(aTexCoord, 0.0, 1.0)).xy;
            }
        """

        private const val OES_FRAGMENT_SHADER = """
            #extension GL_OES_EGL_image_external : require
            precision mediump float;
            uniform samplerExternalOES uOesTex;
            varying vec2 vOesCoord;
            void main() {
                gl_FragColor = texture2D(uOesTex, vOesCoord);
            }
        """

        private const val DOWNSAMPLE_FRAGMENT = """
            precision mediump float;
            uniform sampler2D uTexSampler;
            varying vec2 vTexSamplingCoord;
            void main() {
                vec2 flippedUv = vec2(vTexSamplingCoord.x, 1.0 - vTexSamplingCoord.y);
                gl_FragColor = texture2D(uTexSampler, flippedUv);
            }
        """

        private const val COMPOSITE_FRAGMENT = """
            precision mediump float;
            uniform sampler2D uMainTex;
            uniform sampler2D uOvTex;
            uniform sampler2D uMaskTex;
            uniform float uHasOverlay;
            uniform vec4 uOvRect;
            uniform float uOpacity;
            uniform float uMirrorHorizontal;
            uniform float uAutoBgEnabled;
            uniform float uChromaEnabled;
            uniform vec3 uKeyColor;
            uniform float uChromaSim;
            uniform float uChromaSmooth;
            varying vec2 vTexSamplingCoord;

            vec2 rgbToCbCr(vec3 c) {
                float cb = -0.168736 * c.r - 0.331264 * c.g + 0.5 * c.b;
                float cr =  0.5 * c.r - 0.418688 * c.g - 0.081312 * c.b;
                return vec2(cb, cr);
            }

            void main() {
                vec4 mainColor = texture2D(uMainTex, vTexSamplingCoord);
                if (uHasOverlay < 0.5) {
                    gl_FragColor = mainColor;
                    return;
                }

                if (vTexSamplingCoord.x < uOvRect.x || vTexSamplingCoord.x > uOvRect.z ||
                    vTexSamplingCoord.y < uOvRect.y || vTexSamplingCoord.y > uOvRect.w) {
                    gl_FragColor = mainColor;
                    return;
                }

                vec2 rectSize = max(uOvRect.zw - uOvRect.xy, vec2(0.0001));
                vec2 ovUv = (vTexSamplingCoord - uOvRect.xy) / rectSize;
                if (uMirrorHorizontal > 0.5) {
                    ovUv.x = 1.0 - ovUv.x;
                }
                vec4 ovColor = texture2D(uOvTex, ovUv);
                vec3 ovRgb = ovColor.rgb;
                float alpha = uOpacity;

                if (uAutoBgEnabled > 0.5) {
                    vec2 maskUv = vec2(ovUv.x, 1.0 - ovUv.y);
                    float conf = texture2D(uMaskTex, maskUv).r;
                    alpha *= smoothstep(0.32, 0.72, conf);
                }

                if (uChromaEnabled > 0.5) {
                    vec2 chromaTex = rgbToCbCr(ovRgb);
                    vec2 chromaKey = rgbToCbCr(uKeyColor);
                    float dist = (uKeyColor.r + uKeyColor.g + uKeyColor.b) < 0.05
                        ? length(ovRgb)
                        : distance(chromaTex, chromaKey);
                    float keyAlpha = smoothstep(uChromaSim, uChromaSim + uChromaSmooth, dist);
                    if (uKeyColor.g > 0.5 && keyAlpha < 0.98) {
                        ovRgb.g = min(ovRgb.g, max(ovRgb.r, ovRgb.b) * 1.05);
                    }
                    alpha *= keyAlpha;
                }

                gl_FragColor = vec4(mix(mainColor.rgb, ovRgb, clamp(alpha, 0.0, 1.0)), mainColor.a);
            }
        """
    }
}
