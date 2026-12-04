package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.opengl.GLES20
import androidx.annotation.OptIn
import androidx.media3.common.VideoFrameProcessingException
import androidx.media3.common.util.GlProgram
import androidx.media3.common.util.GlUtil
import androidx.media3.common.util.Size
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BaseGlShaderProgram
import androidx.media3.effect.GlEffect
import androidx.media3.effect.GlShaderProgram
import com.example.data.model.AutoBgRemoveMode
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.segmentation.Segmentation
import com.google.mlkit.vision.segmentation.Segmenter
import com.google.mlkit.vision.segmentation.selfie.SelfieSegmenterOptions
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

/**
 * Offline on-device ML Kit Selfie Segmentation GlEffect.
 * Downscales each frame to a tiny 160x160 FBO, runs ML Kit STREAM_MODE segmentation,
 * uploads the smooth confidence mask as an OpenGL luminance texture, and composites
 * foreground subject cleanly over transparent alpha (PiP), studio blur, dark studio, or green screen.
 */
@OptIn(UnstableApi::class)
class AutoBgRemoveGlEffect(
    private val mode: AutoBgRemoveMode,
    private val forPreview: Boolean = false
) : GlEffect {

    override fun isNoOp(inputWidth: Int, inputHeight: Int): Boolean = mode == AutoBgRemoveMode.NONE

    @Throws(VideoFrameProcessingException::class)
    override fun toGlShaderProgram(context: Context, useHdr: Boolean): GlShaderProgram {
        return AutoBgRemoveShaderProgram(useHdr, mode, forPreview)
    }
}

@OptIn(UnstableApi::class)
private class AutoBgRemoveShaderProgram(
    useHdr: Boolean,
    private val mode: AutoBgRemoveMode,
    private val forPreview: Boolean
) : BaseGlShaderProgram(useHdr, 1) {

    private val maskSize = if (forPreview) 128 else 144
    private var downsampleProgram: GlProgram? = null
    private var compositeProgram: GlProgram? = null
    private var downsampleFboId = 0
    private var downsampleTexId = 0
    private var maskTexId = 0

    private val readBuffer: ByteBuffer = ByteBuffer.allocateDirect(maskSize * maskSize * 4)
        .order(ByteOrder.nativeOrder())
    private val smallBitmap: Bitmap = Bitmap.createBitmap(maskSize, maskSize, Bitmap.Config.ARGB_8888)
    private var maskByteBuffer: ByteBuffer = ByteBuffer.allocateDirect(maskSize * maskSize)
        .order(ByteOrder.nativeOrder())
    private var maskWidth = maskSize
    private var maskHeight = maskSize
    private var hasValidMask = false
    private var frameCounter = 0

    private val prevFbo = IntArray(1)
    private val prevViewport = IntArray(4)
    private val texelSizeArray = floatArrayOf(1f, 1f)

    private var outWidth = 1
    private var outHeight = 1

    private val segmenter: Segmenter by lazy {
        val options = SelfieSegmenterOptions.Builder()
            .setDetectorMode(SelfieSegmenterOptions.STREAM_MODE)
            .enableRawSizeMask()
            .build()
        Segmentation.getClient(options)
    }

    init {
        try {
            downsampleProgram = GlProgram(VERTEX_SHADER, DOWNSAMPLE_FRAGMENT).apply {
                setBufferAttribute(
                    "aFramePosition",
                    GlUtil.getNormalizedCoordinateBounds(),
                    GlUtil.HOMOGENEOUS_COORDINATE_VECTOR_SIZE
                )
            }
            compositeProgram = GlProgram(VERTEX_SHADER, COMPOSITE_FRAGMENT).apply {
                setBufferAttribute(
                    "aFramePosition",
                    GlUtil.getNormalizedCoordinateBounds(),
                    GlUtil.HOMOGENEOUS_COORDINATE_VECTOR_SIZE
                )
            }

            // Setup 160x160 FBO for fast GPU->CPU mask readback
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

            // Mask luminance texture
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, maskTexId)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
            val initMask = ByteArray(maskSize * maskSize) { 255.toByte() }
            maskByteBuffer.rewind()
            maskByteBuffer.put(initMask)
            maskByteBuffer.rewind()
            GLES20.glPixelStorei(GLES20.GL_UNPACK_ALIGNMENT, 1)
            GLES20.glTexImage2D(
                GLES20.GL_TEXTURE_2D, 0, GLES20.GL_LUMINANCE,
                maskSize, maskSize, 0, GLES20.GL_LUMINANCE, GLES20.GL_UNSIGNED_BYTE, maskByteBuffer
            )
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, 0)
        } catch (e: Exception) {
            throw VideoFrameProcessingException(e)
        }
    }

    override fun configure(inputWidth: Int, inputHeight: Int): Size {
        outWidth = inputWidth.coerceAtLeast(1)
        outHeight = inputHeight.coerceAtLeast(1)
        texelSizeArray[0] = 1f / outWidth
        texelSizeArray[1] = 1f / outHeight
        return Size(outWidth, outHeight)
    }

    @Throws(VideoFrameProcessingException::class)
    override fun drawFrame(inputTexId: Int, presentationTimeUs: Long) {
        val dsProg = downsampleProgram ?: return
        val compProg = compositeProgram ?: return
        try {
            GLES20.glGetIntegerv(GLES20.GL_FRAMEBUFFER_BINDING, prevFbo, 0)
            GLES20.glGetIntegerv(GLES20.GL_VIEWPORT, prevViewport, 0)

            val sampleInterval = if (forPreview) 3 else 2
            if (frameCounter % sampleInterval == 0 || !hasValidMask) {
                updateSegmentationMask(inputTexId, dsProg)
            }
            frameCounter++

            // Restore output FBO and viewport before drawing final composited frame
            GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, prevFbo[0])
            GLES20.glViewport(prevViewport[0], prevViewport[1], prevViewport[2], prevViewport[3])

            val modeCode = when (mode) {
                AutoBgRemoveMode.NONE -> -1f
                AutoBgRemoveMode.TRANSPARENT_CUTOUT -> 0f
                AutoBgRemoveMode.STUDIO_BLUR -> 1f
                AutoBgRemoveMode.DARK_STUDIO -> 2f
                AutoBgRemoveMode.GREEN_SCREEN -> 3f
            }

            compProg.use()
            compProg.setSamplerTexIdUniform("uTexSampler", inputTexId, 0)
            compProg.setSamplerTexIdUniform("uMaskSampler", maskTexId, 1)
            compProg.setFloatsUniform("uTexelSize", texelSizeArray)
            compProg.setFloatUniform("uMode", modeCode)
            compProg.bindAttributesAndUniforms()

            GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
            GlUtil.checkGlError()
        } catch (e: Exception) {
            throw VideoFrameProcessingException(e, presentationTimeUs)
        }
    }

    private fun updateSegmentationMask(inputTexId: Int, dsProg: GlProgram) {
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, downsampleFboId)
        GLES20.glViewport(0, 0, maskSize, maskSize)
        dsProg.use()
        dsProg.setSamplerTexIdUniform("uTexSampler", inputTexId, 0)
        dsProg.bindAttributesAndUniforms()
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)

        readBuffer.rewind()
        GLES20.glReadPixels(0, 0, maskSize, maskSize, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, readBuffer)
        readBuffer.rewind()
        smallBitmap.copyPixelsFromBuffer(readBuffer)

        val segMask = runCatching {
            val image = InputImage.fromBitmap(smallBitmap, 0)
            Tasks.await(segmenter.process(image), 160L, TimeUnit.MILLISECONDS)
        }.getOrNull() ?: return

        val mw = segMask.width.coerceAtLeast(1)
        val mh = segMask.height.coerceAtLeast(1)
        val floatBuf = segMask.buffer
        floatBuf.rewind()
        val total = mw * mh
        if (maskByteBuffer.capacity() != total) {
            maskByteBuffer = ByteBuffer.allocateDirect(total).order(ByteOrder.nativeOrder())
        }
        maskByteBuffer.rewind()
        for (i in 0 until total) {
            val conf = if (floatBuf.remaining() >= 4) floatBuf.float else 1f
            val byteVal = (conf.coerceIn(0f, 1f) * 255f).roundToInt().toByte()
            maskByteBuffer.put(byteVal)
        }
        maskByteBuffer.rewind()
        maskWidth = mw
        maskHeight = mh
        hasValidMask = true

        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, maskTexId)
        GLES20.glPixelStorei(GLES20.GL_UNPACK_ALIGNMENT, 1)
        GLES20.glTexImage2D(
            GLES20.GL_TEXTURE_2D, 0, GLES20.GL_LUMINANCE,
            maskWidth, maskHeight, 0, GLES20.GL_LUMINANCE, GLES20.GL_UNSIGNED_BYTE, maskByteBuffer
        )
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, 0)
    }

    override fun release() {
        super.release()
        runCatching { downsampleProgram?.delete() }
        runCatching { compositeProgram?.delete() }
        runCatching {
            if (downsampleFboId != 0) GLES20.glDeleteFramebuffers(1, intArrayOf(downsampleFboId), 0)
            val texs = intArrayOf(downsampleTexId, maskTexId).filter { it != 0 }.toIntArray()
            if (texs.isNotEmpty()) GLES20.glDeleteTextures(texs.size, texs, 0)
        }
        runCatching { if (!smallBitmap.isRecycled) smallBitmap.recycle() }
        runCatching { segmenter.close() }
        downsampleProgram = null
        compositeProgram = null
    }

    companion object {
        private const val VERTEX_SHADER = """
            attribute vec4 aFramePosition;
            varying vec2 vTexSamplingCoord;
            void main() {
                gl_Position = aFramePosition;
                vTexSamplingCoord = aFramePosition.xy * 0.5 + 0.5;
            }
        """

        // Flip Y when downsampling into FBO so glReadPixels row 0 corresponds to top of video frame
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
            uniform sampler2D uTexSampler;
            uniform sampler2D uMaskSampler;
            uniform vec2 uTexelSize;
            uniform float uMode;
            varying vec2 vTexSamplingCoord;

            vec3 sampleBlur(vec2 uv) {
                vec2 s1 = uTexelSize * 8.0;
                vec2 s2 = uTexelSize * 16.0;
                vec3 acc = texture2D(uTexSampler, uv).rgb;
                acc += texture2D(uTexSampler, uv + vec2(s1.x, 0.0)).rgb;
                acc += texture2D(uTexSampler, uv - vec2(s1.x, 0.0)).rgb;
                acc += texture2D(uTexSampler, uv + vec2(0.0, s1.y)).rgb;
                acc += texture2D(uTexSampler, uv - vec2(0.0, s1.y)).rgb;
                acc += texture2D(uTexSampler, uv + vec2(s2.x, s2.y)).rgb;
                acc += texture2D(uTexSampler, uv + vec2(-s2.x, s2.y)).rgb;
                acc += texture2D(uTexSampler, uv + vec2(s2.x, -s2.y)).rgb;
                acc += texture2D(uTexSampler, uv + vec2(-s2.x, -s2.y)).rgb;
                return acc / 9.0;
            }

            void main() {
                vec4 src = texture2D(uTexSampler, vTexSamplingCoord);
                vec2 maskUv = vec2(vTexSamplingCoord.x, 1.0 - vTexSamplingCoord.y);
                float conf = texture2D(uMaskSampler, maskUv).r;
                float fg = smoothstep(0.32, 0.72, conf);

                if (uMode < 0.5) {
                    // Transparent Cutout (for PiP overlay over background video)
                    gl_FragColor = vec4(src.rgb, src.a * fg);
                } else if (uMode < 1.5) {
                    // Studio Bokeh Blur background
                    vec3 blurred = sampleBlur(vTexSamplingCoord);
                    gl_FragColor = vec4(mix(blurred * 0.85, src.rgb, fg), src.a);
                } else if (uMode < 2.5) {
                    // Dark Studio Backdrop
                    vec3 studio = vec3(0.05, 0.07, 0.11);
                    gl_FragColor = vec4(mix(studio, src.rgb, fg), src.a);
                } else {
                    // Virtual Green Screen
                    vec3 chromaBg = vec3(0.0, 0.85, 0.25);
                    gl_FragColor = vec4(mix(chromaBg, src.rgb, fg), src.a);
                }
            }
        """
    }
}
