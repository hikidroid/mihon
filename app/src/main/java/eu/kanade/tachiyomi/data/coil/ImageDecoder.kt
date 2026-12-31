package eu.kanade.tachiyomi.data.coil

import android.graphics.Bitmap
import android.graphics.Matrix
import androidx.core.graphics.createBitmap
import ca.mpreg.imagedecoder.ImageDecoder
import coil3.Canvas
import coil3.Image
import coil3.ImageLoader
import coil3.asImage
import coil3.decode.DecodeResult
import coil3.decode.DecodeUtils
import coil3.decode.Decoder
import coil3.decode.ImageSource
import coil3.fetch.SourceFetchResult
import coil3.request.Options
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import okio.BufferedSource
import tachiyomi.core.common.util.system.ImageUtil
import java.nio.ByteBuffer
import kotlin.math.min
import kotlin.math.sqrt

/**
 * A [Decoder] that uses [ImageDecoder] to decode image formats not supported
 * by the Android system decoder (AVIF, JXL, HEIF, etc.).
 */
class ImageDecoder(private val resources: ImageSource, private val options: Options) : Decoder {

    /**
     * Wraps a raw [ImageDecoder.Frame] as a Coil [Image] for callers that want
     * direct access to the RGBA [java.nio.ByteBuffer] (e.g. the new-decoder path).
     */
    class DecodeResultImage(
        val frame: ImageDecoder.Frame,
        val isHdr: Boolean,
        val hdrHeadroom: Float,
        val gainmap: ImageDecoder.Gainmap?,
    ) : Image {
        val image: java.nio.ByteBuffer get() = frame.image

        // Taken now: a caller may close the frame once it has the pixels.
        override val size: Long = frame.image.capacity().toLong()
        override val width: Int get() = frame.width
        override val height: Int get() = frame.height
        override val shareable: Boolean get() = true
        override fun draw(canvas: Canvas) {}
    }

    /**
     * A page cut into immutable strips of about [STRIP_BYTES] each. The renderer uploads an
     * immutable bitmap only when it is drawn, so only the strips on screen reach the GPU instead of
     * the whole page as one texture.
     */
    class StripsImage(val strips: List<Bitmap>) : Image {
        override val size: Long = strips.sumOf { it.allocationByteCount.toLong() }
        override val width: Int = strips.firstOrNull()?.width ?: 0
        override val height: Int = strips.sumOf { it.height }
        override val shareable: Boolean get() = false
        override fun draw(canvas: Canvas) {}
    }

    override suspend fun decode(): DecodeResult {
        if (options.webtoonStrips) return decodeStrips()

        return resources.source().use {
            ImageDecoder.open(it.inputStream()).use { dec ->
                // Raw frame for custom rendering; sampling is the caller's.
                if (options.newDecoder) {
                    return@use DecodeResult(
                        image = DecodeResultImage(
                            dec.decodeNext(),
                            dec.isHdr,
                            dec.hdrHeadroom,
                            if (dec.hdrKind == ImageDecoder.HdrKind.GAINMAP) dec.getGainmap() else null,
                        ),
                        isSampled = false,
                    )
                }

                // Shrunk while decoding. Sizes round up, so may be a pixel over BitmapFactory's.
                val sampleSize = DecodeUtils.calculateInSampleSize(
                    srcWidth = dec.width,
                    srcHeight = dec.height,
                    dstWidth = options.size.widthPx(options.scale) { dec.width },
                    dstHeight = options.size.heightPx(options.scale) { dec.height },
                    scale = options.scale,
                )
                DecodeResult(
                    image = dec.decodeToBitmap(null, sampleSize).asImage(),
                    isSampled = sampleSize > 1,
                )
            }
        }
    }

    /**
     * Copies bands of rows straight from the native frame into strips, so the page never exists as
     * one Java bitmap on top of the frame. The frame is decoded once, at the largest whole fraction
     * still at least the strip width: per-strip regions would re-decode the rows above each.
     *
     * Strips keep the resolution a power-of-two sample size leaves, like the other paths, so zooming
     * in still shows the page's detail, unless that would make the page take more than
     * [MAX_PAGE_BYTES]. They are never narrower than the view, so the page stays sharp unzoomed.
     */
    private suspend fun decodeStrips(): DecodeResult = stripDecodes.withPermit {
        val (frame, isHdr, widths) = resources.source().use {
            ImageDecoder.open(it.inputStream()).use { dec ->
                val bytesPerPixel = if (dec.isHdr) 8 else 4
                val viewWidth = options.size.widthPx(options.scale) { dec.width }
                val sampleSize = DecodeUtils.calculateInSampleSize(
                    srcWidth = dec.width,
                    srcHeight = dec.height,
                    dstWidth = viewWidth,
                    dstHeight = options.size.heightPx(options.scale) { dec.height },
                    scale = options.scale,
                )
                val budgetWidth = sqrt(MAX_PAGE_BYTES.toDouble() / bytesPerPixel * dec.width / dec.height).toInt()
                val stripWidth = maxOf(viewWidth, min(dec.width / sampleSize, budgetWidth))
                    // Older GPUs can't draw a texture wider than this
                    .coerceAtMost(MAX_STRIP_WIDTH)
                    .coerceIn(1, dec.width)
                // ceil(width / decodeSample) >= stripWidth: strips only scale down
                val decodeSample = (dec.width / stripWidth).coerceAtLeast(1)
                Triple(dec.decode(null, decodeSample), dec.isHdr, stripWidth to dec.width)
            }
        }
        val (stripWidth, pageWidth) = widths
        frame.use {
            val config = if (isHdr) Bitmap.Config.RGBA_F16 else Bitmap.Config.ARGB_8888
            val bytesPerPixel = if (isHdr) 8 else 4
            val rowBytes = frame.width * bytesPerPixel
            val scale = stripWidth.toFloat() / frame.width

            // "Crop borders": leave out the plain white or black margins around the page
            val borders = if (options.cropBorders && !isHdr) {
                findBorders(frame.image, frame.width, frame.height)
            } else {
                null
            }
            val cropLeft = borders?.get(0) ?: 0
            val cropTop = borders?.get(1) ?: 0
            val cropRight = borders?.get(2) ?: frame.width
            val cropBottom = borders?.get(3) ?: frame.height
            val contentWidth = cropRight - cropLeft

            // Strips of about the same size in bytes, so each takes about as long to upload
            val stripRows = (STRIP_BYTES / (stripWidth * bytesPerPixel)).coerceAtLeast(1)
            val bandRows = (stripRows / scale).toInt().coerceIn(1, cropBottom - cropTop)
            val matrix = Matrix().apply { setScale(scale, scale) }
            val band = createBitmap(frame.width, bandRows, config)
            val strips = (cropTop..<cropBottom step bandRows).map { top ->
                val rows = min(bandRows, cropBottom - top)
                if (rows != band.height) band.reconfigure(frame.width, rows, config)
                band.copyPixelsFromBuffer(
                    frame.image.duplicate().apply {
                        position(top * rowBytes)
                        limit((top + rows) * rowBytes)
                    },
                )
                val strip = if (stripWidth < frame.width || contentWidth < frame.width) {
                    Bitmap.createBitmap(band, cropLeft, 0, contentWidth, rows, matrix, true)
                } else {
                    band
                }
                // createBitmap returns a mutable bitmap despite its docs, and copy is the only way to an immutable one
                strip.copy(config, false).also { if (strip !== band) strip.recycle() }
            }
            band.recycle()
            DecodeResult(image = StripsImage(strips), isSampled = stripWidth < pageWidth)
        }
    }

    /**
     * Finds the plain white or black margins around a page, for "Crop borders".
     * Returns the content as left, top, right and bottom (exclusive) in pixels, or null when there is
     * nothing to crop: a blank page, or a crop that would leave almost nothing.
     * Rows and columns are sampled, so a large page is still checked quickly.
     */
    private fun findBorders(pixels: ByteBuffer, width: Int, height: Int): IntArray? {
        val rowStep = (height / SAMPLES_PER_COLUMN).coerceAtLeast(1)
        val colStep = (width / SAMPLES_PER_ROW).coerceAtLeast(1)

        // 1 = white, 2 = black, 0 = anything else
        fun kind(x: Int, y: Int): Int {
            val i = (y * width + x) * 4
            val r = pixels.get(i).toInt() and 0xFF
            val g = pixels.get(i + 1).toInt() and 0xFF
            val b = pixels.get(i + 2).toInt() and 0xFF
            return when {
                r >= WHITE_MIN && g >= WHITE_MIN && b >= WHITE_MIN -> 1
                r <= BLACK_MAX && g <= BLACK_MAX && b <= BLACK_MAX -> 2
                else -> 0
            }
        }

        fun rowBlank(y: Int): Boolean {
            var white = 0
            var black = 0
            var count = 0
            var x = 0
            while (x < width) {
                when (kind(x, y)) {
                    1 -> white++
                    2 -> black++
                }
                count++
                x += colStep
            }
            return white >= count * BLANK_RATIO || black >= count * BLANK_RATIO
        }

        var top = 0
        while (top < height && rowBlank(top)) top++
        if (top == height) return null
        var bottom = height - 1
        while (bottom > top && rowBlank(bottom)) bottom--

        fun columnBlank(x: Int): Boolean {
            var white = 0
            var black = 0
            var count = 0
            var y = top
            while (y <= bottom) {
                when (kind(x, y)) {
                    1 -> white++
                    2 -> black++
                }
                count++
                y += rowStep
            }
            return white >= count * BLANK_RATIO || black >= count * BLANK_RATIO
        }

        var left = 0
        while (left < width && columnBlank(left)) left++
        var right = width - 1
        while (right > left && columnBlank(right)) right--

        val contentWidth = right + 1 - left
        val contentHeight = bottom + 1 - top
        if (contentWidth < width / MIN_CONTENT_DIVISOR || contentHeight < MIN_CONTENT_HEIGHT) return null
        return intArrayOf(left, top, right + 1, bottom + 1)
    }

    class Factory : Decoder.Factory {
        override fun create(result: SourceFetchResult, options: Options, imageLoader: ImageLoader): Decoder? {
            return if (options.newDecoder || options.webtoonStrips || isApplicable(result.source.source())) {
                ImageDecoder(result.source, options)
            } else {
                null
            }
        }

        private fun isApplicable(source: BufferedSource): Boolean {
            val type = source.peek().inputStream().use {
                ImageUtil.findImageType(it)
            }
            return when (type) {
                ImageUtil.ImageType.AVIF,
                ImageUtil.ImageType.JXL,
                ImageUtil.ImageType.HEIF,
                ImageUtil.ImageType.JP2,
                -> true

                else -> false
            }
        }

        override fun equals(other: Any?) = other is Factory

        override fun hashCode() = javaClass.hashCode()
    }
}

private const val STRIP_BYTES = 4 * 1024 * 1024

private const val MAX_PAGE_BYTES = 128 * 1024 * 1024

private const val MAX_STRIP_WIDTH = 4096

// Crop borders: what counts as a blank margin
private const val WHITE_MIN = 235

private const val BLACK_MAX = 20

private const val BLANK_RATIO = 0.985

private const val SAMPLES_PER_ROW = 200

private const val SAMPLES_PER_COLUMN = 400

private const val MIN_CONTENT_DIVISOR = 4

private const val MIN_CONTENT_HEIGHT = 8

// Each decode holds the whole native frame until its strips are copied, and the reader loads pages ahead in parallel
private val stripDecodes = Semaphore(1)
