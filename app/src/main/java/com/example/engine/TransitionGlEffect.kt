package com.example.engine

import android.content.Context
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
import com.example.data.model.TransitionType

@OptIn(UnstableApi::class)
class TransitionGlEffect(
    private val type: TransitionType,
    private val durationMs: Long = 600L
) : GlEffect {

    override fun isNoOp(inputWidth: Int, inputHeight: Int): Boolean = type == TransitionType.NONE

    @Throws(VideoFrameProcessingException::class)
    override fun toGlShaderProgram(context: Context, useHdr: Boolean): GlShaderProgram {
        return TransitionShaderProgram(useHdr, type, durationMs.coerceAtLeast(200L))
    }
}

@OptIn(UnstableApi::class)
private class TransitionShaderProgram(
    useHdr: Boolean,
    private val type: TransitionType,
    private val durationMs: Long
) : BaseGlShaderProgram(useHdr, 1) {

    private var glProgram: GlProgram? = null
    private var width = 1
    private var height = 1

    init {
        try {
            val program = GlProgram(VERTEX_SHADER, FRAGMENT_SHADER)
            program.setBufferAttribute(
                "aFramePosition",
                GlUtil.getNormalizedCoordinateBounds(),
                GlUtil.HOMOGENEOUS_COORDINATE_VECTOR_SIZE
            )
            glProgram = program
        } catch (e: Exception) {
            throw VideoFrameProcessingException(e)
        }
    }

    override fun configure(inputWidth: Int, inputHeight: Int): Size {
        width = inputWidth.coerceAtLeast(1)
        height = inputHeight.coerceAtLeast(1)
        return Size(width, height)
    }

    @Throws(VideoFrameProcessingException::class)
    override fun drawFrame(inputTexId: Int, presentationTimeUs: Long) {
        val program = glProgram ?: return
        try {
            val progress = (presentationTimeUs.toFloat() / (durationMs * 1000f)).coerceIn(0f, 1f)
            val mode = when (type) {
                TransitionType.NONE -> 0f
                TransitionType.FADE_BLACK -> 1f
                TransitionType.WHITE_FLASH -> 2f
                TransitionType.ZOOM_CUT -> 3f
                TransitionType.SLIDE_WIPE -> 4f
            }

            program.use()
            program.setSamplerTexIdUniform("uTexSampler", inputTexId, 0)
            program.setFloatUniform("uMode", mode)
            program.setFloatUniform("uProgress", progress)
            program.bindAttributesAndUniforms()

            GLES20.glClearColor(0f, 0f, 0f, 1f)
            GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)
            GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
            GlUtil.checkGlError()
        } catch (e: Exception) {
            throw VideoFrameProcessingException(e, presentationTimeUs)
        }
    }

    override fun release() {
        super.release()
        runCatching { glProgram?.delete() }
        glProgram = null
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

        private const val FRAGMENT_SHADER = """
            precision mediump float;
            uniform sampler2D uTexSampler;
            uniform float uMode;
            uniform float uProgress;
            varying vec2 vTexSamplingCoord;

            void main() {
                vec2 uv = vTexSamplingCoord;
                float p = clamp(uProgress, 0.0, 1.0);
                float inv = 1.0 - p;
                float ease = 1.0 - (inv * inv * inv);

                if (uMode > 2.5 && uMode < 3.5 && p < 0.999) {
                    // Zoom Cut
                    float zoom = mix(1.38, 1.0, ease);
                    uv = (uv - 0.5) / zoom + 0.5;
                }

                vec4 col = texture2D(uTexSampler, clamp(uv, 0.0, 1.0));

                if (uMode > 0.5 && uMode < 1.5) {
                    // Fade from Black
                    col.rgb *= ease;
                } else if (uMode > 1.5 && uMode < 2.5) {
                    // White Flash
                    col.rgb = mix(vec3(1.0), col.rgb, ease);
                } else if (uMode > 3.5 && p < 0.999) {
                    // Horizontal Slide Wipe
                    if (uv.x > ease) {
                        col.rgb *= 0.08;
                    }
                }

                gl_FragColor = col;
            }
        """
    }
}
