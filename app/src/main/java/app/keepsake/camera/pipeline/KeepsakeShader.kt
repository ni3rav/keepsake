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
    private var uHighlights = -1
    private var uShadows = -1
    private var uSaturation = -1
    private var uVibrance = -1
    private var uTemperature = -1
    private var uTint = -1
    private var uSharpness = -1
    private var uFade = -1
    private var uMonochrome = -1
    private var uSepia = -1
    private var uShadowTint = -1
    private var uHighlightTint = -1
    private var uGrain = -1
    private var uGrainSize = -1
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
        uHighlights = GLES20.glGetUniformLocation(programId, "uHighlights")
        uShadows = GLES20.glGetUniformLocation(programId, "uShadows")
        uSaturation = GLES20.glGetUniformLocation(programId, "uSaturation")
        uVibrance = GLES20.glGetUniformLocation(programId, "uVibrance")
        uTemperature = GLES20.glGetUniformLocation(programId, "uTemperature")
        uTint = GLES20.glGetUniformLocation(programId, "uTint")
        uSharpness = GLES20.glGetUniformLocation(programId, "uSharpness")
        uFade = GLES20.glGetUniformLocation(programId, "uFade")
        uMonochrome = GLES20.glGetUniformLocation(programId, "uMonochrome")
        uSepia = GLES20.glGetUniformLocation(programId, "uSepia")
        uShadowTint = GLES20.glGetUniformLocation(programId, "uShadowTint")
        uHighlightTint = GLES20.glGetUniformLocation(programId, "uHighlightTint")
        uGrain = GLES20.glGetUniformLocation(programId, "uGrain")
        uGrainSize = GLES20.glGetUniformLocation(programId, "uGrainSize")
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
        GLES20.glUniform1f(uSeed, if (seed != 1.7f) seed else params.lightLeakSeed)
        GLES20.glUniform1f(uFlipY, if (flipY) 1f else 0f)
        GLES20.glUniform1f(uMirrorX, if (mirrorX) 1f else 0f)

        GLES20.glUniform1f(uExposure, params.exposure)
        GLES20.glUniform1f(uContrast, params.contrast)
        GLES20.glUniform1f(uHighlights, params.highlights)
        GLES20.glUniform1f(uShadows, params.shadows)
        GLES20.glUniform1f(uSaturation, params.saturation)
        GLES20.glUniform1f(uVibrance, params.vibrance)
        GLES20.glUniform1f(uTemperature, params.temperature)
        GLES20.glUniform1f(uTint, params.tint)
        GLES20.glUniform1f(uSharpness, params.sharpness)
        GLES20.glUniform1f(uFade, params.fade)
        GLES20.glUniform1f(uMonochrome, params.monochrome)
        GLES20.glUniform1f(uSepia, params.sepia)
        GLES20.glUniform3f(uShadowTint, params.shadowTintR, params.shadowTintG, params.shadowTintB)
        GLES20.glUniform3f(uHighlightTint, params.highlightTintR, params.highlightTintG, params.highlightTintB)
        GLES20.glUniform1f(uGrain, params.grain)
        GLES20.glUniform1f(uGrainSize, params.grainSize)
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
            uniform float uHighlights;
            uniform float uShadows;
            uniform float uSaturation;
            uniform float uVibrance;
            uniform float uTemperature;
            uniform float uTint;
            uniform float uSharpness;
            uniform float uFade;
            uniform float uMonochrome;
            uniform float uSepia;
            uniform vec3 uShadowTint;
            uniform vec3 uHighlightTint;
            uniform float uGrain;
            uniform float uGrainSize;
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

                vec2 aspect = vec2(uResolution.x / max(uResolution.y, 1.0), 1.0);
                vec2 centered = uv - 0.5;
                float dist = length(centered * vec2(1.0, 1.0));
                float shortSide = max(1.0, min(uResolution.x, uResolution.y));
                vec2 normStep = vec2(shortSide / max(uResolution.x, 1.0), shortSide / max(uResolution.y, 1.0));

                // Analog camcorder horizontal line jitter + subtle VHS tracking wave.
                if (uLineJitter > 0.001) {
                    float lineBucket = floor(uv.y * 210.0);
                    float jitterNoise = hash12(vec2(lineBucket, floor(uTime * 14.0) + uSeed)) - 0.5;
                    float wave = sin(uv.y * 70.0 + uTime * 7.5) * 0.45;
                    float band = smoothstep(0.08, 0.0, abs(fract(uv.y + uTime * 0.06) - 0.85));
                    uv.x += (jitterNoise * 0.015 + wave * 0.004 + band * 0.012 * jitterNoise) * uLineJitter;
                }

                // Radial chromatic aberration + horizontal VHS chroma bleed.
                vec3 col;
                float caAmount = uChromaticAberration * 0.015 * dist + uChromaBleed * 0.0085;
                if (caAmount > 0.0002) {
                    vec2 dir = (uChromaBleed > 0.05) ? vec2(1.0, 0.0) : normalize(centered + vec2(0.0001));
                    float r = sampleBase(uv + dir * caAmount).r;
                    float g = sampleBase(uv).g;
                    float b = sampleBase(uv - dir * caAmount).b;
                    col = vec3(r, g, b);
                } else {
                    col = sampleBase(uv);
                }

                // Sharpness / Clarity (resolution-independent unsharp mask).
                if (uSharpness > 0.001) {
                    vec2 sOff = normStep * 0.0022;
                    vec3 sBlur = (
                        sampleBase(uv + vec2( sOff.x, 0.0)) +
                        sampleBase(uv + vec2(-sOff.x, 0.0)) +
                        sampleBase(uv + vec2(0.0,  sOff.y)) +
                        sampleBase(uv + vec2(0.0, -sOff.y))
                    ) * 0.25;
                    col += (col - sBlur) * uSharpness * 1.45;
                }

                // Soft blur & two-ring film halation bloom.
                if (uSoftBlur > 0.001 || uBloom > 0.001) {
                    vec2 o1 = normStep * (uSoftBlur * 0.0065 + uBloom * 0.008);
                    vec2 o2 = normStep * (uBloom * 0.019 + uSoftBlur * 0.002);
                    vec3 blur1 = (
                        sampleBase(uv + vec2( o1.x,  0.0)) +
                        sampleBase(uv + vec2(-o1.x,  0.0)) +
                        sampleBase(uv + vec2( 0.0,  o1.y)) +
                        sampleBase(uv + vec2( 0.0, -o1.y)) +
                        sampleBase(uv + vec2( o1.x,  o1.y) * 0.7) +
                        sampleBase(uv + vec2(-o1.x,  o1.y) * 0.7) +
                        sampleBase(uv + vec2( o1.x, -o1.y) * 0.7) +
                        sampleBase(uv + vec2(-o1.x, -o1.y) * 0.7)
                    ) * 0.125;
                    vec3 blur2 = (
                        sampleBase(uv + vec2( o2.x,  o2.y) * 0.7) +
                        sampleBase(uv + vec2(-o2.x,  o2.y) * 0.7) +
                        sampleBase(uv + vec2( o2.x, -o2.y) * 0.7) +
                        sampleBase(uv + vec2(-o2.x, -o2.y) * 0.7)
                    ) * 0.25;

                    if (uSoftBlur > 0.001) {
                        col = mix(col, mix(blur1, blur2, 0.35), clamp(uSoftBlur * 0.78, 0.0, 0.85));
                    }
                    if (uBloom > 0.001) {
                        vec3 halation = max(blur1 * 0.6 + blur2 * 0.4 - vec3(0.46), vec3(0.0));
                        col += halation * vec3(1.18, 0.92, 0.78) * uBloom * 1.25;
                    }
                }

                // Photographic Exposure with smooth highlight roll-off.
                col = max(col, vec3(0.0)) * pow(2.0, uExposure * 1.35);
                if (uExposure > 0.05) {
                    col = col / (vec3(1.0) + max(col - vec3(0.85), vec3(0.0)) * 0.45);
                }

                // Flash pop: brighter center with sharper falloff at edges.
                if (uFlashLook > 0.001) {
                    float flashMask = smoothstep(0.88, 0.04, dist);
                    col *= 1.0 + flashMask * 0.42 * uFlashLook;
                    col = mix(col, col * vec3(1.04, 1.02, 0.97), flashMask * uFlashLook * 0.55);
                }

                // Highlights & Shadows recovery / lift (luminance-masked).
                if (abs(uHighlights) > 0.001 || abs(uShadows) > 0.001) {
                    float baseL = clamp(luma(col), 0.0, 1.0);
                    float sMask = (1.0 - smoothstep(0.0, 0.58, baseL));
                    float hMask = smoothstep(0.38, 1.0, baseL);
                    col += sMask * sMask * uShadows * 0.46;
                    col += hMask * uHighlights * 0.42;
                }

                // White balance: Temperature (amber/blue) + Tint (magenta/green).
                col.r += uTemperature * 0.14 + uTint * 0.06;
                col.g += uTemperature * 0.02 - uTint * 0.10;
                col.b -= uTemperature * 0.16 - uTint * 0.06;

                // Filmic contrast: blend of S-curve and mid-gray pivot.
                col = clamp(col, 0.0, 1.0);
                if (abs(uContrast) > 0.001) {
                    vec3 sCurve = col * col * (3.0 - 2.0 * col);
                    vec3 linearC = (col - 0.5) * (1.0 + uContrast * 0.95) + 0.5;
                    if (uContrast > 0.0) {
                        col = mix(linearC, mix(col, sCurve, clamp(uContrast * 1.1, 0.0, 1.0)), 0.45);
                    } else {
                        col = linearC;
                    }
                }

                // Saturation + skin-friendly Vibrance.
                col = clamp(col, 0.0, 1.0);
                float gray = luma(col);
                float maxC = max(col.r, max(col.g, col.b));
                float minC = min(col.r, min(col.g, col.b));
                float chroma = maxC - minC;
                float vibFactor = 1.0 + uVibrance * (1.0 - chroma) * 1.25;
                float totalSat = clamp((1.0 + uSaturation) * vibFactor, 0.0, 2.5);
                col = mix(vec3(gray), col, totalSat);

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
                        sLum * 1.12 + 0.04,
                        sLum * 0.94 + 0.01,
                        sLum * 0.70 - 0.03
                    );
                    col = mix(col, sep, uSepia);
                }

                // Faded blacks / milky matte toe lift.
                if (uFade > 0.001) {
                    col = col * (1.0 - uFade * 0.30) + vec3(uFade * 0.145, uFade * 0.136, uFade * 0.125);
                    col = min(col, vec3(1.0 - uFade * 0.04));
                }

                // Analog VHS scanlines.
                if (uScanlines > 0.001) {
                    float scan = sin(uv.y * 420.0 * 3.14159) * 0.5 + 0.5;
                    col *= 1.0 - (1.0 - scan) * 0.30 * uScanlines;
                }

                // Light leak (rich multi-lobe amber/orange/crimson film edge burn).
                if (uLightLeak > 0.001) {
                    vec2 origin1 = vec2(0.06 + 0.12 * sin(uSeed * 2.1), 0.16 + 0.18 * cos(uSeed * 1.7));
                    vec2 origin2 = vec2(0.96 - 0.08 * cos(uSeed * 1.3), 0.84 - 0.14 * sin(uSeed * 2.4));
                    float leak1 = smoothstep(0.72, 0.0, length((uv - origin1) * vec2(0.9, 1.2)));
                    float leak2 = smoothstep(0.62, 0.0, length((uv - origin2) * vec2(1.05, 1.1)));
                    vec3 leakCol = vec3(1.0, 0.44, 0.10) * leak1 * 1.1 + vec3(0.96, 0.20, 0.16) * leak2 * 0.65;
                    col = 1.0 - (1.0 - clamp(col, 0.0, 1.0)) * (1.0 - leakCol * uLightLeak * 0.78);
                }

                // Multi-scale organic film grain (fine + medium clumped) with adjustable grain size.
                if (uGrain > 0.001) {
                    float gridBase = mix(920.0, 320.0, clamp(uGrainSize, 0.0, 1.0));
                    vec2 fineUv = floor(uv * vec2(gridBase, gridBase * (uResolution.y / max(uResolution.x, 1.0))));
                    vec2 clumpUv = floor(uv * vec2(gridBase * 0.48, gridBase * 0.48 * (uResolution.y / max(uResolution.x, 1.0))));
                    float nFine = hash12(fineUv + vec2(uTime * 3.7 + uSeed * 11.3, uSeed * 7.1)) - 0.5;
                    float nClump = hash12(clumpUv + vec2(uTime * 2.1 + uSeed * 4.9, uSeed * 9.3)) - 0.5;
                    float grainSample = nFine * 0.62 + nClump * 0.58;
                    float toneMask = 0.52 + 0.48 * (1.0 - abs(lum - 0.45) * 1.8);
                    col += grainSample * uGrain * 0.28 * toneMask;
                }

                // Procedural dust specks (bright & dark).
                if (uDust > 0.001) {
                    vec2 dCell = floor(uv * vec2(190.0, 190.0 * (uResolution.y / max(uResolution.x, 1.0))));
                    float dRand = hash12(dCell + vec2(uSeed * 5.7, floor(uTime * 2.0) * 0.13));
                    if (dRand > 1.0 - 0.0042 * uDust) {
                        col = mix(col, vec3(0.95, 0.91, 0.84), 0.85 * uDust);
                    } else if (dRand < 0.0028 * uDust) {
                        col = mix(col, vec3(0.05, 0.04, 0.03), 0.78 * uDust);
                    }
                }

                // Procedural vertical film scratches.
                if (uScratches > 0.001) {
                    float sx = floor(uv.x * 230.0);
                    float sr = hash12(vec2(sx, floor(uTime * 1.5) * 0.19 + uSeed));
                    if (sr > 1.0 - 0.028 * uScratches) {
                        float seg = hash12(vec2(sx * 3.1, floor(uv.y * 6.0) + uSeed));
                        if (seg > 0.35) {
                            col = mix(col, vec3(0.92, 0.88, 0.80), 0.58 * uScratches);
                        }
                    }
                }

                // Deep smooth vignette.
                if (uVignette > 0.001) {
                    float v = smoothstep(0.28, 0.88, length(centered * mix(vec2(1.0), aspect * 0.85, 0.2)));
                    col *= 1.0 - v * uVignette * 0.84;
                }

                gl_FragColor = vec4(clamp(col, 0.0, 1.0), 1.0);
            }
        """
    }
}
