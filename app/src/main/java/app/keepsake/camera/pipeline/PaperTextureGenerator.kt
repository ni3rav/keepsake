package app.keepsake.camera.pipeline

import android.graphics.Bitmap
import android.graphics.Color
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/**
 * Generates seamless tileable archival cotton-rag paper texture bitmaps (cold-press tooth,
 * subtle woven fibers, and delicate natural flecks). Cached once in memory and shared by both
 * live Compose preview ([ImageShader]) and exported JPEG ([BitmapShader]) so preview & output
 * match 1:1 with zero polka-dot artifacts and blazing rendering speed.
 */
object PaperTextureGenerator {
    private const val TILE_SIZE = 256

    @Volatile
    private var lightPaperTile: Bitmap? = null

    @Volatile
    private var darkPaperTile: Bitmap? = null

    /** Returns a cached 256x256 seamless ARGB tile tuned for either light or dark paper stock. */
    fun getTile(darkPaper: Boolean): Bitmap {
        val existing = if (darkPaper) darkPaperTile else lightPaperTile
        if (existing != null && !existing.isRecycled) return existing
        synchronized(this) {
            val check = if (darkPaper) darkPaperTile else lightPaperTile
            if (check != null && !check.isRecycled) return check
            val built = buildTile(darkPaper)
            if (darkPaper) darkPaperTile = built else lightPaperTile = built
            return built
        }
    }

    private fun buildTile(darkPaper: Boolean): Bitmap {
        val size = TILE_SIZE
        val rng = Random(if (darkPaper) 2027 else 1998)

        // Precompute periodic value-noise grids at 3 octaves (coarse tooth, medium tooth, fine tooth).
        fun makeGrid(cells: Int): FloatArray = FloatArray(cells * cells) { rng.nextFloat() * 2f - 1f }
        val gCoarse = makeGrid(8)
        val gMed = makeGrid(32)
        val gFine = makeGrid(64)

        fun samplePeriodic(grid: FloatArray, cells: Int, u: Float, v: Float): Float {
            val fx = u * cells
            val fy = v * cells
            val x0 = floor(fx).toInt()
            val y0 = floor(fy).toInt()
            val tx = fx - x0
            val ty = fy - y0
            // Smoothstep for natural organic paper mounds instead of blocky cells.
            val sx = tx * tx * (3f - 2f * tx)
            val sy = ty * ty * (3f - 2f * ty)

            val ix0 = ((x0 % cells) + cells) % cells
            val iy0 = ((y0 % cells) + cells) % cells
            val ix1 = (ix0 + 1) % cells
            val iy1 = (iy0 + 1) % cells

            val n00 = grid[iy0 * cells + ix0]
            val n10 = grid[iy0 * cells + ix1]
            val n01 = grid[iy1 * cells + ix0]
            val n11 = grid[iy1 * cells + ix1]

            val nx0 = n00 + (n10 - n00) * sx
            val nx1 = n01 + (n11 - n01) * sx
            return nx0 + (nx1 - nx0) * sy
        }

        // Subtle laid/woven cotton lines (periodic sine modulation).
        val pixels = IntArray(size * size)
        for (y in 0 until size) {
            val v = y.toFloat() / size
            val laidH = sin(v * Math.PI * 2.0 * 42.0).toFloat() * 0.08f
            for (x in 0 until size) {
                val u = x.toFloat() / size
                val laidV = sin(u * Math.PI * 2.0 * 28.0).toFloat() * 0.05f

                val coarse = samplePeriodic(gCoarse, 8, u, v) * 0.42f
                val med = samplePeriodic(gMed, 32, u, v) * 0.36f
                val fine = samplePeriodic(gFine, 64, u, v) * 0.28f
                val micro = (rng.nextFloat() * 2f - 1f) * 0.34f

                val h = (coarse + med + fine + micro + laidH + laidV).coerceIn(-1f, 1f)

                val shade: Int
                val alpha: Int
                if (darkPaper) {
                    // On dark stocks, subtle warm charcoal/ash tooth shows cleanly.
                    val mag = abs(h)
                    if (h >= 0f) {
                        shade = 245 // warm highlight tooth
                        alpha = (mag * 76f).roundToInt().coerceIn(0, 82)
                    } else {
                        shade = 0 // deeper velvet crease
                        alpha = (mag * 92f).roundToInt().coerceIn(0, 102)
                    }
                    pixels[y * size + x] = Color.argb(alpha, shade, (shade * 0.96f).toInt(), (shade * 0.90f).toInt())
                } else {
                    // On light cotton paper, gentle warm fiber shadows & sunlit paper peaks.
                    val mag = abs(h)
                    if (h >= 0f) {
                        shade = 255
                        alpha = (mag * 64f).roundToInt().coerceIn(0, 72)
                        pixels[y * size + x] = Color.argb(alpha, 255, 251, 243)
                    } else {
                        alpha = (mag * 94f).roundToInt().coerceIn(0, 104)
                        pixels[y * size + x] = Color.argb(alpha, 88, 70, 50)
                    }
                }
            }
        }

        // Sprinkle tiny natural cellulose flecks (strictly 1px organic flecks, NOT big dots!).
        val fleckCount = 85
        repeat(fleckCount) {
            val fx = rng.nextInt(size)
            val fy = rng.nextInt(size)
            val warm = rng.nextBoolean()
            val c = if (darkPaper) {
                Color.argb(46 + rng.nextInt(32), 232, 220, 198)
            } else if (warm) {
                Color.argb(38 + rng.nextInt(34), 130, 102, 72)
            } else {
                Color.argb(34 + rng.nextInt(28), 72, 58, 42)
            }
            pixels[fy * size + fx] = c
            // Occasional tiny 2px hair fiber.
            if (rng.nextInt(3) == 0) {
                val nx = (fx + if (rng.nextBoolean()) 1 else -1 + size) % size
                pixels[fy * size + nx] = c
            }
        }

        return Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888)
    }
}
