package app.keepsake.camera.pipeline

import android.opengl.GLES20
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer

/**
 * Single GLSL ES 2.0 shader program used by BOTH live Media3 preview and offscreen photo export
 * so rendered photos match what the viewfinder shows.
 */
class KeepsakeGlProgram {

    private var programId = 0
    private var aPosition = -1
    private var aTexCoord = -1

    private var uTexSampler = -1
    private var uResolution = -1
    private var uTime = -1
    private var uSeed = -1
    private var uFlipY = -1
    private var uMirrorX = -1

    private var uExposure = -1
    private var uContrast = -1
    private var uSaturation = -1
    private var uTemperature = -1
    private var uFade = -1
    private var uMonochrome = -1
    private var uSepia = -1
    private var uShadowTint = -1
    private var uHighlightTint = -1
    private var uGrain = -1
    private var uVignette = -1
    private var uBloom = -1
    private var uSoftBlur = -1
    private var uChromaticAberration = -1
    private var uLightLeak = -1
    private var uDust = -1
    private var uScratches = -1
    private var uScanlines = -1
    private var uChromaBleed = -1
    private var uLineJitter = -1
    private var uFlashLook = -1

    private val vertexBuffer: FloatBuffer = floatBufferOf(
        -1f, -1f,
        1f, -1f,
        -1f, 1f,
        1f, 1f,
    )
    private val texCoordBuffer: FloatBuffer = floatBufferOf(
        0f, 0f,
        1f, 0f,
        0f, 1f,
        1f, 1f,
    )

    fun initialize() {
        if (programId != 0) return
        val vs = compileShader(GLES20.GL_VERTEX_SHADER, VERTEX_SHADER)
        val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, FRAGMENT_SHADER)
        programId = GLES20.glCreateProgram()
        GLES20.glAttachShader(programId, vs)
        GLES20.glAttachShader(programId, fs)
        GLES20.glLinkProgram(programId)
        val status = IntArray(1)
        GLES20.glGetProgramiv(programId, GLES20.GL_LINK_STATUS, status, 0)
        if (status[0] == 0) {
            val log = GLES20.glGetProgramInfoLog(programId)
            GLES20.glDeleteProgram(programId)
            programId = 0
            GLES20.glDeleteShader(vs)
            GLES20.glDeleteShader(fs)
            throw IllegalStateException("Shader link failed: $log")
        }
        GLES20.glDeleteShader(vs)
        GLES20.glDeleteShader(fs)

        aPosition = GLES20.glGetAttribLocation(programId, "aPosition")
        aTexCoord = GLES20.glGetAttribLocation(programId, "aTexCoord")

        uTexSampler = GLES20.glGetUniformLocation(programId, "uTexSampler")
        uResolution = GLES20.glGetUniformLocation(programId, "uResolution")
        uTime = GLES20.glGetUniformLocation(programId, "uTime")
        uSeed = GLES20.glGetUniformLocation(programId, "uSeed")
        uFlipY = GLES20.glGetUniformLocation(programId, "uFlipY")
        uMirrorX = GLES20.glGetUniformLocation(programId, "uMirrorX")

        uExposure = GLES20.glGetUniformLocation(programId, "uExposure")
        uContrast = GLES20.glGetUniformLocation(programId, "uContrast")
        uSaturation = GLES20.glGetUniformLocation(programId, "uSaturation")
        uTemperature = GLES20.glGetUniformLocation(programId, "uTemperature")
        uFade = GLES20.glGetUniformLocation(programId, "uFade")
        uMonochrome = GLES20.glGetUniformLocation(programId, "uMonochrome")
        uSepia = GLES20.glGetUniformLocation(programId, "uSepia")
        uShadowTint = GLES20.glGetUniformLocation(programId, "uShadowTint")
        uHighlightTint = GLES20.glGetUniformLocation(programId, "uHighlightTint")
        uGrain = GLES20.glGetUniformLocation(programId, "uGrain")
        uVignette = GLES20.glGetUniformLocation(programId, "uVignette")
        uBloom = GLES20.glGetUniformLocation(programId, "uBloom")
        uSoftBlur = GLES20.glGetUniformLocation(programId, "uSoftBlur")
        uChromaticAberration = GLES20.glGetUniformLocation(programId, "uChromaticAberration")
        uLightLeak = GLES20.glGetUniformLocation(programId, "uLightLeak")
        uDust = GLES20.glGetUniformLocation(programId, "uDust")
        uScratches = GLES20.glGetUniformLocation(programId, "uScratches")
        uScanlines = GLES20.glGetUniformLocation(programId, "uScanlines")
        uChromaBleed = GLES20.glGetUniformLocation(programId, "uChromaBleed")
        uLineJitter = GLES20.glGetUniformLocation(programId, "uLineJitter")
        uFlashLook = GLES20.glGetUniformLocation(programId, "uFlashLook")
    }

    fun draw(
        inputTexId: Int,
        width: Int,
        height: Int,
        params: EffectiveShaderParams,
        timeSeconds: Float,
        seed: Float,
        flipY: Boolean = false,
        mirrorX: Boolean = false,
    ) {
        if (programId == 0) initialize()
        GLES20.glUseProgram(programId)

        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, inputTexId)
        GLES20.glUniform1i(uTexSampler, 0)

        GLES20.glUniform2f(uResolution, width.toFloat(), height.toFloat())
        GLES20.glUniform1f(uTime, timeSeconds)
        GLES20.glUniform1f(uSeed, seed)
        GLES20.glUniform1f(uFlipY, if (flipY) 1f else 0f)
        GLES20.glUniform1f(uMirrorX, if (mirrorX) 1f else 0f)

        GLES20.glUniform1f(uExposure, params.exposure)
        GLES20.glUniform1f(uContrast, params.contrast)
        GLES20.glUniform1f(uSaturation, params.saturation)
        GLES20.glUniform1f(uTemperature, params.temperature)
        GLES20.glUniform1f(uFade, params.fade)
        GLES20.glUniform1f(uMonochrome, params.monochrome)
        GLES20.glUniform1f(uSepia, params.sepia)
        GLES20.glUniform3f(uShadowTint, params.shadowTintR, params.shadowTintG, params.shadowTintB)
        GLES20.glUniform3f(uHighlightTint, params.highlightTintR, params.highlightTintG, params.highlightTintB)
        GLES20.glUniform1f(uGrain, params.grain)
        GLES20.glUniform1f(uVignette, params.vignette)
        GLES20.glUniform1f(uBloom, params.bloom)
        GLES20.glUniform1f(uSoftBlur, params.softBlur)
        GLES20.glUniform1f(uChromaticAberration, params.chromaticAberration)
        GLES20.glUniform1f(uLightLeak, params.lightLeak)
        GLES20.glUniform1f(uDust, params.dust)
        GLES20.glUniform1f(uScratches, params.scratches)
        GLES20.glUniform1f(uScanlines, params.scanlines)
        GLES20.glUniform1f(uChromaBleed, params.chromaBleed)
        GLES20.glUniform1f(uLineJitter, params.lineJitter)
        GLES20.glUniform1f(uFlashLook, params.flashLook)

        vertexBuffer.position(0)
        GLES20.glEnableVertexAttribArray(aPosition)
        GLES20.glVertexAttribPointer(aPosition, 2, GLES20.GL_FLOAT, false, 0, vertexBuffer)

        texCoordBuffer.position(0)
        GLES20.glEnableVertexAttribArray(aTexCoord)
        GLES20.glVertexAttribPointer(aTexCoord, 2, GLES20.GL_FLOAT, false, 0, texCoordBuffer)

        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)

        GLES20.glDisableVertexAttribArray(aPosition)
        GLES20.glDisableVertexAttribArray(aTexCoord)
    }

    fun release() {
        if (programId != 0) {
            GLES20.glDeleteProgram(programId)
            programId = 0
        }
    }

    private fun compileShader(type: Int, source: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, source)
        GLES20.glCompileShader(shader)
        val status = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, status, 0)
        if (status[0] == 0) {
            val log = GLES20.glGetShaderInfoLog(shader)
            GLES20.glDeleteShader(shader)
            throw IllegalStateException("Shader compile failed: $log")
        }
        return shader
    }

    private fun floatBufferOf(vararg values: Float): FloatBuffer =
        ByteBuffer.allocateDirect(values.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .apply {
                put(values)
                position(0)
            }

    companion object {
        private const val VERTEX_SHADER = """
            attribute vec2 aPosition;
            attribute vec2 aTexCoord;
            varying vec2 vTexCoord;
            void main() {
                gl_Position = vec4(aPosition, 0.0, 1.0);
                vTexCoord = aTexCoord;
            }
        """

        private const val FRAGMENT_SHADER = """
            precision mediump float;
            varying vec2 vTexCoord;

            uniform sampler2D uTexSampler;
            uniform vec2 uResolution;
            uniform float uTime;
            uniform float uSeed;
            uniform float uFlipY;
            uniform float uMirrorX;

            uniform float uExposure;
            uniform float uContrast;
            uniform float uSaturation;
            uniform float uTemperature;
            uniform float uFade;
            uniform float uMonochrome;
            uniform float uSepia;
            uniform vec3 uShadowTint;
            uniform vec3 uHighlightTint;
            uniform float uGrain;
            uniform float uVignette;
            uniform float uBloom;
            uniform float uSoftBlur;
            uniform float uChromaticAberration;
            uniform float uLightLeak;
            uniform float uDust;
            uniform float uScratches;
            uniform float uScanlines;
            uniform float uChromaBleed;
            uniform float uLineJitter;
            uniform float uFlashLook;

            float hash12(vec2 p) {
                vec3 p3 = fract(vec3(p.xyx) * 0.1031);
                p3 += dot(p3, p3.yzx + 33.33);
                return fract((p3.x + p3.y) * p3.z);
            }

            vec3 sampleBase(vec2 uv) {
                return texture2D(uTexSampler, clamp(uv, 0.001, 0.999)).rgb;
            }

            float luma(vec3 c) {
                return dot(c, vec3(0.299, 0.587, 0.114));
            }

            void main() {
                vec2 uv = vTexCoord;
                if (uFlipY > 0.5) uv.y = 1.0 - uv.y;
                if (uMirrorX > 0.5) uv.x = 1.0 - uv.x;

                vec2 centered = uv - 0.5;
                float dist = length(centered * vec2(1.0, 1.0));
                float shortSide = max(1.0, min(uResolution.x, uResolution.y));
                vec2 texel = 1.0 / max(uResolution, vec2(1.0));

                // Analog camcorder horizontal line jitter.
                if (uLineJitter > 0.001) {
                    float lineBucket = floor(uv.y * 240.0);
                    float jitterNoise = hash12(vec2(lineBucket, floor(uTime * 12.0) + uSeed)) - 0.5;
                    float wave = sin(uv.y * 90.0 + uTime * 8.0) * 0.35;
                    uv.x += (jitterNoise * 0.009 + wave * 0.002) * uLineJitter;
                }

                // Chromatic aberration & chroma bleed.
                vec3 col;
                float caAmount = uChromaticAberration * 0.008 * dist + uChromaBleed * 0.0045;
                if (caAmount > 0.0002) {
                    vec2 dir = (uChromaBleed > 0.01) ? vec2(1.0, 0.0) : normalize(centered + vec2(0.0001));
                    float r = sampleBase(uv + dir * caAmount).r;
                    float g = sampleBase(uv).g;
                    float b = sampleBase(uv - dir * caAmount).b;
                    col = vec3(r, g, b);
                } else {
                    col = sampleBase(uv);
                }

                // Soft blur / halation bloom using resolution-independent taps so photo matches preview.
                if (uSoftBlur > 0.001 || uBloom > 0.001) {
                    float radiusNorm = (uSoftBlur * 0.0045 + uBloom * 0.0075);
                    vec2 o = vec2(radiusNorm * (shortSide / max(uResolution.x, 1.0)),
                                  radiusNorm * (shortSide / max(uResolution.y, 1.0)));
                    vec3 blurSum = vec3(0.0);
                    blurSum += sampleBase(uv + vec2( o.x,  0.0));
                    blurSum += sampleBase(uv + vec2(-o.x,  0.0));
                    blurSum += sampleBase(uv + vec2( 0.0,  o.y));
                    blurSum += sampleBase(uv + vec2( 0.0, -o.y));
                    blurSum += sampleBase(uv + vec2( o.x,  o.y) * 0.7);
                    blurSum += sampleBase(uv + vec2(-o.x,  o.y) * 0.7);
                    blurSum += sampleBase(uv + vec2( o.x, -o.y) * 0.7);
                    blurSum += sampleBase(uv + vec2(-o.x, -o.y) * 0.7);
                    vec3 blurred = blurSum * 0.125;

                    if (uSoftBlur > 0.001) {
                        col = mix(col, blurred, clamp(uSoftBlur * 0.55, 0.0, 0.65));
                    }
                    if (uBloom > 0.001) {
                        vec3 bright = max(blurred - vec3(0.55), vec3(0.0));
                        col += bright * uBloom * 0.95;
                    }
                }

                // Exposure.
                col *= pow(2.0, uExposure * 0.9);

                // Flash look: warm bright center with sharper edge falloff.
                if (uFlashLook > 0.001) {
                    float flashMask = smoothstep(0.92, 0.05, dist);
                    col *= 1.0 + flashMask * 0.28 * uFlashLook;
                    col = mix(col, col * vec3(1.03, 1.01, 0.98), flashMask * uFlashLook * 0.5);
                }

                // Temperature.
                col.r += uTemperature * 0.095;
                col.g += uTemperature * 0.015;
                col.b -= uTemperature * 0.105;

                // Contrast (pivot at mid-gray).
                float cFactor = 1.0 + uContrast * 0.75;
                col = (col - 0.5) * cFactor + 0.5;

                // Saturation.
                float gray = luma(clamp(col, 0.0, 1.0));
                float sFactor = 1.0 + uSaturation;
                col = mix(vec3(gray), col, sFactor);

                // Split toning.
                float lum = clamp(luma(col), 0.0, 1.0);
                float shadowW = 1.0 - smoothstep(0.0, 0.55, lum);
                float highW = smoothstep(0.45, 1.0, lum);
                col += uShadowTint * shadowW + uHighlightTint * highW;

                // Monochrome / Sepia.
                if (uMonochrome > 0.001) {
                    float bw = clamp(luma(col), 0.0, 1.0);
                    col = mix(col, vec3(bw), uMonochrome);
                }
                if (uSepia > 0.001) {
                    float sLum = clamp(luma(col), 0.0, 1.0);
                    vec3 sep = vec3(
                        sLum * 1.09 + 0.03,
                        sLum * 0.95 + 0.01,
                        sLum * 0.74 - 0.02
                    );
                    col = mix(col, sep, uSepia);
                }

                // Faded blacks / film toe lift.
                if (uFade > 0.001) {
                    col = col * (1.0 - uFade * 0.22) + vec3(uFade * 0.105, uFade * 0.098, uFade * 0.090);
                    col = min(col, vec3(1.0 - uFade * 0.03));
                }

                // Analog scanlines.
                if (uScanlines > 0.001) {
                    float scan = sin(uv.y * 540.0 * 3.14159) * 0.5 + 0.5;
                    col *= 1.0 - (1.0 - scan) * 0.20 * uScanlines;
                }

                // Light leak (warm orange-red edge flare).
                if (uLightLeak > 0.001) {
                    vec2 leakOrigin = vec2(0.08 + 0.06 * sin(uSeed * 2.1), 0.18 + 0.08 * cos(uSeed * 1.7));
                    float lDist = length((uv - leakOrigin) * vec2(0.85, 1.25));
                    float leak1 = smoothstep(0.75, 0.0, lDist);
                    float leak2 = smoothstep(0.65, 0.0, length((uv - vec2(0.95, 0.85)) * vec2(1.0, 1.1)));
                    vec3 leakColor = vec3(1.0, 0.42, 0.14) * leak1 + vec3(0.95, 0.24, 0.18) * leak2 * 0.45;
                    col = 1.0 - (1.0 - clamp(col, 0.0, 1.0)) * (1.0 - leakColor * uLightLeak * 0.55);
                }

                // Procedural film grain (normalized coordinate grid so photo matches preview scale).
                if (uGrain > 0.001) {
                    vec2 grainUv = floor(uv * vec2(680.0, 680.0 * (uResolution.y / max(uResolution.x, 1.0))));
                    float n = hash12(grainUv + vec2(uTime * 3.7 + uSeed * 11.3, uSeed * 7.1)) - 0.5;
                    float midWeight = 0.55 + 0.45 * (1.0 - abs(lum - 0.5) * 2.0);
                    col += n * uGrain * 0.16 * midWeight;
                }

                // Procedural dust specks.
                if (uDust > 0.001) {
                    vec2 dCell = floor(uv * 220.0);
                    float dRand = hash12(dCell + vec2(uSeed * 5.7, floor(uTime * 2.0) * 0.13));
                    if (dRand > 1.0 - 0.0022 * uDust) {
                        col = mix(col, vec3(0.92, 0.89, 0.82), 0.72 * uDust);
                    } else if (dRand < 0.0014 * uDust) {
                        col = mix(col, vec3(0.08, 0.07, 0.06), 0.62 * uDust);
                    }
                }

                // Procedural vertical film scratches.
                if (uScratches > 0.001) {
                    float sx = floor(uv.x * 260.0);
                    float sr = hash12(vec2(sx, floor(uTime * 1.5) * 0.19 + uSeed));
                    if (sr > 1.0 - 0.018 * uScratches) {
                        float seg = hash12(vec2(sx * 3.1, floor(uv.y * 8.0) + uSeed));
                        if (seg > 0.45) {
                            col = mix(col, vec3(0.90, 0.86, 0.78), 0.42 * uScratches);
                        }
                    }
                }

                // Vignette.
                if (uVignette > 0.001) {
                    float v = smoothstep(0.32, 0.92, dist);
                    col *= 1.0 - v * uVignette * 0.68;
                }

                gl_FragColor = vec4(clamp(col, 0.0, 1.0), 1.0);
            }
        """
    }
}
