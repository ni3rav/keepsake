package app.keepsake.camera.pipeline

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLSurface
import android.opengl.GLES20
import android.opengl.GLUtils
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.max

/**
 * Offscreen EGL14 pbuffer renderer executing the exact same KeepsakeGlProgram fragment shader
 * used in live preview. Handles EXIF orientation, front-camera mirroring, and safe downscaling
 * for very large imported images.
 */
object OffscreenPhotoRenderer {

    private const val MAX_EXPORT_EDGE = 4096

    suspend fun renderJpeg(
        sourceJpeg: ByteArray,
        params: EffectiveShaderParams,
        dateStamp: DateStampConfig,
        takenAtMs: Long,
        mirrorHorizontally: Boolean = false,
        jpegQuality: Int = 92,
        seed: Float = 1.7f,
        maxEdge: Int = MAX_EXPORT_EDGE,
        aspectRatio: AspectRatioOption? = null,
        context: Context? = null,
    ): ByteArray = withContext(Dispatchers.Default) {
        val decoded = decodeOrientedBitmap(sourceJpeg, mirrorHorizontally, maxEdge)
        val cropped = if (aspectRatio != null) {
            val isPortrait = decoded.height >= decoded.width
            val rect = CropUtils.computeCenterCrop(
                decoded.width,
                decoded.height,
                aspectRatio.targetWidthOverHeight(isPortrait),
            )
            if (rect.width == decoded.width && rect.height == decoded.height) {
                decoded
            } else {
                Bitmap.createBitmap(decoded, rect.left, rect.top, rect.width, rect.height)
            }
        } else {
            decoded
        }
        try {
            val shaded = renderBitmapOnGpu(cropped, params, seed)
            val finalBitmap = PhotoOverlayRenderer.applyOverlays(
                source = shaded,
                frame = params.frame,
                dateStamp = dateStamp,
                takenAtMs = takenAtMs,
                context = context,
            )
            try {
                ByteArrayOutputStream().use { out ->
                    finalBitmap.compress(Bitmap.CompressFormat.JPEG, jpegQuality.coerceIn(50, 100), out)
                    out.toByteArray()
                }
            } finally {
                if (finalBitmap !== shaded) finalBitmap.recycle()
                if (shaded !== cropped) shaded.recycle()
            }
        } finally {
            if (cropped !== decoded) cropped.recycle()
            decoded.recycle()
        }
    }

    suspend fun renderPreviewBitmap(
        source: Bitmap,
        params: EffectiveShaderParams,
        dateStamp: DateStampConfig = DateStampConfig(),
        takenAtMs: Long = System.currentTimeMillis(),
        seed: Float = 1.7f,
        context: Context? = null,
    ): Bitmap = withContext(Dispatchers.Default) {
        val shaded = renderBitmapOnGpu(source, params, seed)
        val out = PhotoOverlayRenderer.applyOverlays(
            source = shaded,
            frame = params.frame,
            dateStamp = dateStamp,
            takenAtMs = takenAtMs,
            context = context,
        )
        if (out !== shaded) shaded.recycle()
        out
    }

    fun decodeOrientedBitmap(
        jpegBytes: ByteArray,
        mirrorHorizontally: Boolean,
        maxEdge: Int,
    ): Bitmap {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(jpegBytes, 0, jpegBytes.size, bounds)
        val rawW = bounds.outWidth
        val rawH = bounds.outHeight
        require(rawW > 0 && rawH > 0) { "Invalid image dimensions" }

        var sampleSize = 1
        while (max(rawW / sampleSize, rawH / sampleSize) > maxEdge * 1.5) {
            sampleSize *= 2
        }

        val decodeOptions = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val rawBitmap = BitmapFactory.decodeByteArray(jpegBytes, 0, jpegBytes.size, decodeOptions)
            ?: throw IllegalStateException("Could not decode image")

        val orientation = runCatching {
            ExifInterface(ByteArrayInputStream(jpegBytes)).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL,
            )
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.postScale(-1f, 1f)
            }
        }
        if (mirrorHorizontally) {
            matrix.postScale(-1f, 1f)
        }

        val oriented = if (!matrix.isIdentity) {
            Bitmap.createBitmap(rawBitmap, 0, 0, rawBitmap.width, rawBitmap.height, matrix, true)
                .also { if (it !== rawBitmap) rawBitmap.recycle() }
        } else {
            rawBitmap
        }

        val longest = max(oriented.width, oriented.height)
        return if (longest > maxEdge) {
            val scale = maxEdge.toFloat() / longest
            val tw = max(1, (oriented.width * scale).toInt())
            val th = max(1, (oriented.height * scale).toInt())
            Bitmap.createScaledBitmap(oriented, tw, th, true)
                .also { if (it !== oriented) oriented.recycle() }
        } else {
            oriented
        }
    }

    private fun renderBitmapOnGpu(
        input: Bitmap,
        params: EffectiveShaderParams,
        seed: Float,
    ): Bitmap {
        var display: EGLDisplay = EGL14.EGL_NO_DISPLAY
        var context: EGLContext = EGL14.EGL_NO_CONTEXT
        var surface: EGLSurface = EGL14.EGL_NO_SURFACE
        val texIds = IntArray(1)
        val program = KeepsakeGlProgram()

        try {
            display = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
            check(display != EGL14.EGL_NO_DISPLAY) { "EGL display unavailable" }
            val version = IntArray(2)
            check(EGL14.eglInitialize(display, version, 0, version, 1)) { "EGL init failed" }

            val configAttribs = intArrayOf(
                EGL14.EGL_RED_SIZE, 8,
                EGL14.EGL_GREEN_SIZE, 8,
                EGL14.EGL_BLUE_SIZE, 8,
                EGL14.EGL_ALPHA_SIZE, 8,
                EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
                EGL14.EGL_SURFACE_TYPE, EGL14.EGL_PBUFFER_BIT,
                EGL14.EGL_NONE,
            )
            val configs = arrayOfNulls<EGLConfig>(1)
            val numConfigs = IntArray(1)
            check(EGL14.eglChooseConfig(display, configAttribs, 0, configs, 0, 1, numConfigs, 0) && numConfigs[0] > 0) {
                "No EGL config found"
            }
            val config = configs[0]!!

            val contextAttribs = intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE)
            context = EGL14.eglCreateContext(display, config, EGL14.EGL_NO_CONTEXT, contextAttribs, 0)
            check(context != EGL14.EGL_NO_CONTEXT) { "EGL context creation failed" }

            val maxTexSizeArr = IntArray(1)
            val initPbuffer = intArrayOf(EGL14.EGL_WIDTH, 1, EGL14.EGL_HEIGHT, 1, EGL14.EGL_NONE)
            surface = EGL14.eglCreatePbufferSurface(display, config, initPbuffer, 0)
            check(EGL14.eglMakeCurrent(display, surface, surface, context)) { "eglMakeCurrent failed" }
            GLES20.glGetIntegerv(GLES20.GL_MAX_TEXTURE_SIZE, maxTexSizeArr, 0)
            val gpuMax = max(1024, maxTexSizeArr[0])

            val working = if (max(input.width, input.height) > gpuMax) {
                val s = gpuMax.toFloat() / max(input.width, input.height)
                Bitmap.createScaledBitmap(input, max(1, (input.width * s).toInt()), max(1, (input.height * s).toInt()), true)
            } else {
                input
            }

            val outW = working.width
            val outH = working.height
            EGL14.eglMakeCurrent(display, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
            EGL14.eglDestroySurface(display, surface)

            val surfaceAttribs = intArrayOf(EGL14.EGL_WIDTH, outW, EGL14.EGL_HEIGHT, outH, EGL14.EGL_NONE)
            surface = EGL14.eglCreatePbufferSurface(display, config, surfaceAttribs, 0)
            check(surface != EGL14.EGL_NO_SURFACE) { "EGL pbuffer surface failed" }
            check(EGL14.eglMakeCurrent(display, surface, surface, context)) { "eglMakeCurrent failed" }

            GLES20.glGenTextures(1, texIds, 0)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texIds[0])
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
            GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, working, 0)

            GLES20.glViewport(0, 0, outW, outH)
            GLES20.glClearColor(0f, 0f, 0f, 1f)
            GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)

            program.initialize()
            program.draw(
                inputTexId = texIds[0],
                width = outW,
                height = outH,
                params = params,
                timeSeconds = 0f,
                seed = seed,
                flipY = false,
                mirrorX = false,
            )
            GLES20.glFinish()

            val pixelBuffer = ByteBuffer.allocateDirect(outW * outH * 4).order(ByteOrder.nativeOrder())
            GLES20.glReadPixels(0, 0, outW, outH, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, pixelBuffer)
            pixelBuffer.rewind()

            val outBitmap = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
            outBitmap.copyPixelsFromBuffer(pixelBuffer)

            if (working !== input) working.recycle()
            return outBitmap
        } finally {
            program.release()
            if (texIds[0] != 0) {
                GLES20.glDeleteTextures(1, texIds, 0)
            }
            if (display != EGL14.EGL_NO_DISPLAY) {
                EGL14.eglMakeCurrent(display, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
                if (surface != EGL14.EGL_NO_SURFACE) EGL14.eglDestroySurface(display, surface)
                if (context != EGL14.EGL_NO_CONTEXT) EGL14.eglDestroyContext(display, context)
                EGL14.eglTerminate(display)
            }
        }
    }
}
