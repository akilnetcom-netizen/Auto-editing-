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
import com.example.data.model.ChromaKeyColor

@OptIn(UnstableApi::class)
class ChromaKeyGlEffect(
    private val keyColor: ChromaKeyColor,
    private val similarity: Float,
    private val smoothness: Float,
    private val opacity: Float = 1.0f
) : GlEffect {

    override fun isNoOp(inputWidth: Int, inputHeight: Int): Boolean = false

    @Throws(VideoFrameProcessingException::class)
    override fun toGlShaderProgram(context: Context, useHdr: Boolean): GlShaderProgram {
        return ChromaKeyShaderProgram(useHdr, keyColor, similarity, smoothness, opacity)
    }
}

@OptIn(UnstableApi::class)
private class ChromaKeyShaderProgram(
    useHdr: Boolean,
    private val keyColor: ChromaKeyColor,
    private val similarity: Float,
    private val smoothness: Float,
    private val opacity: Float
) : BaseGlShaderProgram(useHdr, 1) {

    private var glProgram: GlProgram? = null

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
        return Size(inputWidth.coerceAtLeast(1), inputHeight.coerceAtLeast(1))
    }

    @Throws(VideoFrameProcessingException::class)
    override fun drawFrame(inputTexId: Int, presentationTimeUs: Long) {
        val program = glProgram ?: return
        try {
            program.use()
            program.setSamplerTexIdUniform("uTexSampler", inputTexId, 0)
            program.setFloatsUniform("uKeyColor", floatArrayOf(keyColor.r, keyColor.g, keyColor.b))
            program.setFloatUniform("uSimilarity", similarity.coerceIn(0.05f, 0.85f))
            program.setFloatUniform("uSmoothness", smoothness.coerceIn(0.02f, 0.40f))
            program.setFloatUniform("uOpacity", opacity.coerceIn(0.05f, 1.0f))
            program.bindAttributesAndUniforms()

            GLES20.glClearColor(0f, 0f, 0f, 0f)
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
            uniform vec3 uKeyColor;
            uniform float uSimilarity;
            uniform float uSmoothness;
            uniform float uOpacity;
            varying vec2 vTexSamplingCoord;

            vec2 rgbToCbCr(vec3 c) {
                float cb = -0.168736 * c.r - 0.331264 * c.g + 0.5 * c.b;
                float cr =  0.5 * c.r - 0.418688 * c.g - 0.081312 * c.b;
                return vec2(cb, cr);
            }

            void main() {
                vec4 tex = texture2D(uTexSampler, vTexSamplingCoord);
                vec2 chromaTex = rgbToCbCr(tex.rgb);
                vec2 chromaKey = rgbToCbCr(uKeyColor);
                // If black screen key, use RGB distance directly
                float dist = (uKeyColor.r + uKeyColor.g + uKeyColor.b) < 0.05
                    ? length(tex.rgb)
                    : distance(chromaTex, chromaKey);

                float alpha = smoothstep(uSimilarity, uSimilarity + uSmoothness, dist);
                // Mild spill suppression for green/blue edges
                vec3 rgb = tex.rgb;
                if (uKeyColor.g > 0.5 && alpha < 0.98) {
                    rgb.g = min(rgb.g, max(rgb.r, rgb.b) * 1.05);
                }
                gl_FragColor = vec4(rgb, tex.a * alpha * uOpacity);
            }
        """
    }
}
