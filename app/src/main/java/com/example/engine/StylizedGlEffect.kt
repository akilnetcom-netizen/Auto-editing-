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
import com.example.data.model.VisualStylePreset
import com.example.data.model.WatermarkBlurConfig

@OptIn(UnstableApi::class)
class StylizedGlEffect(
    private val style: VisualStylePreset,
    private val edgeStrength: Float,
    private val vignetteStrength: Float,
    private val watermarkBlur: WatermarkBlurConfig = WatermarkBlurConfig()
) : GlEffect {

    override fun isNoOp(inputWidth: Int, inputHeight: Int): Boolean {
        return style == VisualStylePreset.NONE &&
            vignetteStrength <= 0.01f &&
            !watermarkBlur.enabled
    }

    @Throws(VideoFrameProcessingException::class)
    override fun toGlShaderProgram(context: Context, useHdr: Boolean): GlShaderProgram {
        return StylizedShaderProgram(
            useHdr = useHdr,
            style = style,
            edgeStrength = edgeStrength,
            vignetteStrength = vignetteStrength,
            watermarkBlur = watermarkBlur
        )
    }
}

@OptIn(UnstableApi::class)
private class StylizedShaderProgram(
    useHdr: Boolean,
    private val style: VisualStylePreset,
    private val edgeStrength: Float,
    private val vignetteStrength: Float,
    private val watermarkBlur: WatermarkBlurConfig
) : BaseGlShaderProgram(useHdr, /* texturePoolCapacity= */ 1) {

    private var glProgram: GlProgram? = null
    private var inputWidth = 1
    private var inputHeight = 1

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
        this.inputWidth = inputWidth.coerceAtLeast(1)
        this.inputHeight = inputHeight.coerceAtLeast(1)
        return Size(this.inputWidth, this.inputHeight)
    }

    @Throws(VideoFrameProcessingException::class)
    override fun drawFrame(inputTexId: Int, presentationTimeUs: Long) {
        val program = glProgram ?: return
        try {
            program.use()
            program.setSamplerTexIdUniform("uTexSampler", inputTexId, 0)
            program.setFloatsUniform(
                "uTexelSize",
                floatArrayOf(1.0f / inputWidth.toFloat(), 1.0f / inputHeight.toFloat())
            )
            val modeValue = when (style) {
                VisualStylePreset.NONE -> 0f
                VisualStylePreset.CARTOON_2D -> 1f
                VisualStylePreset.ANIME_CEL -> 2f
                VisualStylePreset.COMIC_INK -> 3f
            }
            program.setFloatUniform("uStyleMode", modeValue)
            program.setFloatUniform("uEdgeStrength", edgeStrength.coerceIn(0f, 1.5f))
            program.setFloatUniform("uVignette", vignetteStrength.coerceIn(0f, 1f))
            program.setFloatUniform("uBlurEnabled", if (watermarkBlur.enabled) 1f else 0f)
            // Note: OpenGL texture V=0 is bottom, UI Y=0 is top -> flip Y via (1.0 - centerY)
            program.setFloatsUniform(
                "uBlurRect",
                floatArrayOf(
                    watermarkBlur.centerX.coerceIn(0f, 1f),
                    (1.0f - watermarkBlur.centerY).coerceIn(0f, 1f),
                    (watermarkBlur.boxWidth * 0.5f).coerceIn(0.02f, 0.45f),
                    (watermarkBlur.boxHeight * 0.5f).coerceIn(0.02f, 0.45f)
                )
            )
            program.setFloatUniform("uBlurRadius", watermarkBlur.blurRadius.coerceIn(0.1f, 1.5f))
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
        try {
            glProgram?.delete()
        } catch (e: Exception) {
            throw VideoFrameProcessingException(e)
        }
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
            uniform vec2 uTexelSize;
            uniform float uStyleMode;
            uniform float uEdgeStrength;
            uniform float uVignette;
            uniform float uBlurEnabled;
            uniform vec4 uBlurRect;
            uniform float uBlurRadius;
            varying vec2 vTexSamplingCoord;

            float luma(vec3 c) {
                return dot(c, vec3(0.299, 0.587, 0.114));
            }

            vec3 boostSaturation(vec3 c, float sat) {
                float g = luma(c);
                return clamp(mix(vec3(g), c, sat), 0.0, 1.0);
            }

            vec3 sampleRegionBlur(vec2 uv, float radiusScale) {
                vec2 step1 = uTexelSize * (5.0 * radiusScale);
                vec2 step2 = uTexelSize * (11.0 * radiusScale);
                vec3 acc = texture2D(uTexSampler, uv).rgb;
                acc += texture2D(uTexSampler, uv + vec2(step1.x, 0.0)).rgb;
                acc += texture2D(uTexSampler, uv - vec2(step1.x, 0.0)).rgb;
                acc += texture2D(uTexSampler, uv + vec2(0.0, step1.y)).rgb;
                acc += texture2D(uTexSampler, uv - vec2(0.0, step1.y)).rgb;
                acc += texture2D(uTexSampler, uv + vec2(step2.x, step2.y)).rgb;
                acc += texture2D(uTexSampler, uv + vec2(-step2.x, step2.y)).rgb;
                acc += texture2D(uTexSampler, uv + vec2(step2.x, -step2.y)).rgb;
                acc += texture2D(uTexSampler, uv + vec2(-step2.x, -step2.y)).rgb;
                return acc / 9.0;
            }

            void main() {
                vec2 uv = vTexSamplingCoord;
                vec4 center = texture2D(uTexSampler, uv);
                vec3 rgb = center.rgb;

                if (uStyleMode > 0.5) {
                    vec2 dx = vec2(uTexelSize.x * 1.5, 0.0);
                    vec2 dy = vec2(0.0, uTexelSize.y * 1.5);

                    vec3 s0 = texture2D(uTexSampler, uv - dx).rgb;
                    vec3 s1 = texture2D(uTexSampler, uv + dx).rgb;
                    vec3 s2 = texture2D(uTexSampler, uv - dy).rgb;
                    vec3 s3 = texture2D(uTexSampler, uv + dy).rgb;

                    float w0 = exp(-dot(s0 - rgb, s0 - rgb) * 28.0);
                    float w1 = exp(-dot(s1 - rgb, s1 - rgb) * 28.0);
                    float w2 = exp(-dot(s2 - rgb, s2 - rgb) * 28.0);
                    float w3 = exp(-dot(s3 - rgb, s3 - rgb) * 28.0);
                    vec3 smoothCol = (rgb + s0 * w0 + s1 * w1 + s2 * w2 + s3 * w3) / (1.0 + w0 + w1 + w2 + w3);

                    vec2 t = uTexelSize * 1.25;
                    float tl = luma(texture2D(uTexSampler, uv + vec2(-t.x, -t.y)).rgb);
                    float tc = luma(texture2D(uTexSampler, uv + vec2( 0.0, -t.y)).rgb);
                    float tr = luma(texture2D(uTexSampler, uv + vec2( t.x, -t.y)).rgb);
                    float ml = luma(texture2D(uTexSampler, uv + vec2(-t.x,  0.0)).rgb);
                    float mr = luma(texture2D(uTexSampler, uv + vec2( t.x,  0.0)).rgb);
                    float bl = luma(texture2D(uTexSampler, uv + vec2(-t.x,  t.y)).rgb);
                    float bc = luma(texture2D(uTexSampler, uv + vec2( 0.0,  t.y)).rgb);
                    float br = luma(texture2D(uTexSampler, uv + vec2( t.x,  t.y)).rgb);

                    float gx = -tl - 2.0 * ml - bl + tr + 2.0 * mr + br;
                    float gy = -tl - 2.0 * tc - tr + bl + 2.0 * bc + br;
                    float edgeMag = sqrt(gx * gx + gy * gy);

                    if (uStyleMode < 1.5) {
                        vec3 cel = floor(smoothCol * 6.0 + 0.45) / 6.0;
                        cel = boostSaturation(cel, 1.32);
                        cel = mix(smoothCol, cel, 0.78);
                        float ink = smoothstep(0.16, 0.42, edgeMag * (0.7 + uEdgeStrength * 0.9));
                        rgb = mix(cel, vec3(0.05, 0.05, 0.07), ink * clamp(uEdgeStrength, 0.0, 1.0));
                    } else if (uStyleMode < 2.5) {
                        vec3 anime = floor(smoothCol * 8.0 + 0.5) / 8.0;
                        anime = boostSaturation(anime, 1.42);
                        anime = pow(clamp(anime * 1.06, vec3(0.001), vec3(1.0)), vec3(0.92));
                        float lineArt = smoothstep(0.22, 0.50, edgeMag * (0.6 + uEdgeStrength * 0.85));
                        rgb = mix(anime, vec3(0.08, 0.07, 0.12), lineArt * 0.85 * clamp(uEdgeStrength, 0.0, 1.0));
                    } else {
                        float lum = luma(smoothCol);
                        float tone = lum > 0.68 ? 0.95 : (lum > 0.38 ? 0.60 : 0.22);
                        vec3 graphic = mix(vec3(tone), boostSaturation(smoothCol, 0.85), 0.42);
                        float ink = smoothstep(0.12, 0.34, edgeMag * (0.8 + uEdgeStrength));
                        rgb = mix(graphic, vec3(0.03, 0.03, 0.04), ink * clamp(uEdgeStrength + 0.15, 0.0, 1.0));
                    }
                }

                // Region Watermark / Logo Blur Mask
                if (uBlurEnabled > 0.5) {
                    vec2 d = abs(uv - uBlurRect.xy);
                    float maskX = 1.0 - smoothstep(uBlurRect.z - 0.015, uBlurRect.z + 0.015, d.x);
                    float maskY = 1.0 - smoothstep(uBlurRect.w - 0.015, uBlurRect.w + 0.015, d.y);
                    float mask = maskX * maskY;
                    if (mask > 0.01) {
                        vec3 blurred = sampleRegionBlur(uv, uBlurRadius);
                        rgb = mix(rgb, blurred, mask);
                    }
                }

                if (uVignette > 0.01) {
                    vec2 dist = uv - vec2(0.5);
                    float vig = smoothstep(0.78, 0.28, length(dist));
                    rgb *= mix(1.0, vig, uVignette * 0.65);
                }

                gl_FragColor = vec4(clamp(rgb, 0.0, 1.0), center.a);
            }
        """
    }
}
