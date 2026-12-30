package app.keepsake.camera.pipeline

import android.content.Context
import android.opengl.GLES20
import androidx.annotation.OptIn
import androidx.media3.common.VideoFrameProcessingException
import androidx.media3.common.util.Size
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BaseGlShaderProgram
import androidx.media3.effect.GlEffect
import androidx.media3.effect.GlShaderProgram
import java.util.concurrent.atomic.AtomicReference

/**
 * Media3 GlEffect adapter driving live CameraX preview from the exact same GLSL shader
 * used for offscreen full-resolution photo rendering.
 */
@OptIn(UnstableApi::class)
class KeepsakeGlEffect(
    private val paramsRef: AtomicReference<EffectiveShaderParams>,
    private val mirrorPreviewRef: AtomicReference<Boolean> = AtomicReference(false),
) : GlEffect {

    override fun toGlShaderProgram(context: Context, useHdr: Boolean): GlShaderProgram {
        return KeepsakeShaderProgram(paramsRef, mirrorPreviewRef, useHdr)
    }

    override fun isNoOp(inputWidth: Int, inputHeight: Int): Boolean = false
}

@OptIn(UnstableApi::class)
private class KeepsakeShaderProgram(
    private val paramsRef: AtomicReference<EffectiveShaderParams>,
    private val mirrorPreviewRef: AtomicReference<Boolean>,
    useHdr: Boolean,
) : BaseGlShaderProgram(useHdr, 1) {

    private val glProgram = KeepsakeGlProgram()
    private var width = 0
    private var height = 0

    override fun configure(inputWidth: Int, inputHeight: Int): Size {
        width = inputWidth
        height = inputHeight
        try {
            glProgram.initialize()
        } catch (e: Exception) {
            throw VideoFrameProcessingException(e)
        }
        return Size(inputWidth, inputHeight)
    }

    override fun drawFrame(inputTexId: Int, presentationTimeUs: Long) {
        try {
            val timeSeconds = (presentationTimeUs / 1_000_000.0 % 100.0).toFloat()
            GLES20.glViewport(0, 0, width, height)
            glProgram.draw(
                inputTexId = inputTexId,
                width = width,
                height = height,
                params = paramsRef.get(),
                timeSeconds = timeSeconds,
                seed = 1.7f,
                flipY = false,
                mirrorX = mirrorPreviewRef.get(),
            )
        } catch (e: Exception) {
            throw VideoFrameProcessingException(e)
        }
    }

    override fun release() {
        super.release()
        glProgram.release()
    }
}
