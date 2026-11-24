package network.cardinal.client

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageFormat
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraDevice
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CaptureRequest
import android.hardware.display.DisplayManager
import android.media.Image
import android.media.ImageReader
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaCodecList
import android.media.MediaFormat
import android.os.Handler
import android.os.HandlerThread
import android.util.Log
import android.util.Range
import android.view.Display
import android.view.Surface
import java.io.File
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReference
import kotlin.concurrent.thread
import org.json.JSONObject

/** The draft names of the formats a call offers and takes (core `proposals/video.md`). */
const val VOICE_FORMAT = "voice 1"
const val VIDEO_FORMAT = "video vp8 1"

/** `BLAKE3("cardinal draft format: video vp8 1")`, as the service shows it in `taken`. */
const val VIDEO_FORMAT_ID = "5f9a87a001479485126e0c7c2b6dd8f2efbd5ffafb72960cdd48f021f9142df4"
val VIDEO_FORMAT_BYTES: ByteArray = VIDEO_FORMAT_ID.hexBytes()!!

private const val VP8 = MediaFormat.MIMETYPE_VIDEO_VP8
private const val WIDTH = 640
private const val HEIGHT = 360
private const val FPS = 15
private const val BIT_RATE = 500_000
private const val TAG = "CardinalVideo"

/** Video's threads run behind sound's, though not in the background, which may be held back long. */
private const val LESS_THAN_SOUND = 5

const val NO_CAMERA = "Cardinal cannot use this phone's camera, so they cannot see you."

/** A VP8 codec of this phone's, by name: Android's own software one where there is one. */
private fun vp8Codec(encoder: Boolean): String? {
    val all = MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos
        .filter { it.isEncoder == encoder && it.supportedTypes.any { t -> t.equals(VP8, true) } }
    return (all.firstOrNull { it.name.startsWith("c2.android.") } ?: all.firstOrNull())?.name
}

/** Whether this phone can send and show video: a VP8 encoder and decoder. */
val videoHere: Boolean by lazy {
    runCatching { vp8Codec(true) != null && vp8Codec(false) != null }.getOrDefault(false)
}

/** A picture in I420: all of Y, then U, then V, each a quarter of Y. */
class Yuv(val width: Int, val height: Int, val data: ByteArray = ByteArray(width * height * 3 / 2)) {
    /**
     * How far a camera's picture was turned to stand upright, as the phone
     * was held: a new turn starts the pictures sent again, at a key picture.
     */
    var turn = 0

    /** The part `w`×`h` from (`x`, `y`), all even. */
    fun cut(x: Int, y: Int, w: Int, h: Int): Yuv {
        if (x == 0 && y == 0 && w == width && h == height) return this
        val out = Yuv(w, h)
        for (row in 0 until h) System.arraycopy(data, (y + row) * width + x, out.data, row * w, w)
        val q = width * height / 4
        val oq = w * h / 4
        for (plane in 0 until 2) {
            val from = width * height + plane * q
            val to = w * h + plane * oq
            for (row in 0 until h / 2) {
                System.arraycopy(data, from + (y / 2 + row) * (width / 2) + x / 2, out.data, to + row * (w / 2), w / 2)
            }
        }
        return out
    }

    /**
     * The picture made `w`×`h` at its own shape: its middle cut to the shape
     * of `w`×`h` first, so that scaling stretches nothing, then scaled.
     */
    fun fit(w: Int, h: Int): Yuv {
        val (x, y, cw, ch) = fitCut(width, height, w, h).toList()
        return cut(x, y, cw, ch).scale(w, h)
    }

    /** The picture made `w`×`h` (both even), each place taken from the nearest. */
    fun scale(w: Int, h: Int): Yuv {
        if (w == width && h == height) return this
        val out = Yuv(w, h)
        val xs = IntArray(w) { it * width / w }
        val ys = IntArray(h) { it * height / h }
        for (row in 0 until h) {
            val from = ys[row] * width
            val to = row * w
            for (col in 0 until w) out.data[to + col] = data[from + xs[col]]
        }
        val q = width * height / 4
        val oq = w * h / 4
        val cw = w / 2
        val sw = width / 2
        for (plane in 0 until 2) {
            val from = width * height + plane * q
            val to = w * h + plane * oq
            for (row in 0 until h / 2) {
                val src = from + (ys[row * 2] / 2) * sw
                val dst = to + row * cw
                for (col in 0 until cw) out.data[dst + col] = data[src + xs[col * 2] / 2]
            }
        }
        return out
    }
}

/** Where pictures to send come from: a camera, or a test picture. */
private interface Source {
    /** The newest picture, waiting up to `ms` for one. */
    fun next(ms: Long): Yuv?
    fun close()
    /** Whether its self-view is a mirror: the front camera's, and the test pictures'. */
    val mirrored: Boolean get() = true
}

/**
 * The display's rotation in degrees, kept as it changes: how far the phone is
 * turned from its natural position, which the camera's pictures follow.
 */
private class DisplayTurn(context: Context, handler: Handler) {
    private val displays = context.getSystemService(DisplayManager::class.java)
    @Volatile var degrees = read()
        private set
    private val listener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(id: Int) {}
        override fun onDisplayRemoved(id: Int) {}
        override fun onDisplayChanged(id: Int) {
            if (id == Display.DEFAULT_DISPLAY) degrees = read()
        }
    }

    init {
        displays.registerDisplayListener(listener, handler)
    }

    private fun read(): Int = displayDegrees(displays.getDisplay(Display.DEFAULT_DISPLAY)?.rotation ?: Surface.ROTATION_0)

    fun close() {
        runCatching { displays.unregisterDisplayListener(listener) }
    }
}

/**
 * The turning test picture's scene upright, `w` by `h`, at picture `n`: blue
 * above, green below, a red square at the left just above the middle, and
 * the orange disc going round.
 */
internal fun turningScene(w: Int, h: Int, n: Long): Yuv {
    val f = Yuv(w, h)
    val q = w * h / 4
    for (y in 0 until h) {
        val top = y < h / 2
        java.util.Arrays.fill(f.data, y * w, (y + 1) * w, (if (top) 41 else 145).toByte())
        if (y % 2 == 0) {
            val row = (y / 2) * (w / 2)
            java.util.Arrays.fill(f.data, w * h + row, w * h + row + w / 2, (if (top) 240 else 54).toByte())
            java.util.Arrays.fill(f.data, w * h + q + row, w * h + q + row + w / 2, (if (top) 110 else 34).toByte())
        }
    }
    // The red square, at the left just above the middle, whichever
    // way the phone is held: kept by any receiver's cut of it.
    val side = minOf(w, h) / 6 / 2 * 2
    val y0 = (h / 2 - side - 10) / 2 * 2
    for (y in y0 until y0 + side) {
        val x0 = w / 12 / 2 * 2
        java.util.Arrays.fill(f.data, y * w + x0, y * w + x0 + side, 81.toByte())
        if (y % 2 == 0) {
            val row = (y / 2) * (w / 2) + x0 / 2
            java.util.Arrays.fill(f.data, w * h + row, w * h + row + side / 2, 90.toByte())
            java.util.Arrays.fill(f.data, w * h + q + row, w * h + q + row + side / 2, 240.toByte())
        }
    }
    val cx = w / 2 + (kotlin.math.sin(n * 0.08) * minOf(w, h) / 8).toInt()
    val cy = h / 2 + (kotlin.math.cos(n * 0.05) * minOf(w, h) / 8).toInt()
    disc(f, cx, cy, TestSource.DISC, 150, 44, 200)
    return f
}

/**
 * A test picture as a phone's front camera takes it, so tests turn the phone
 * and never open a camera: a scene that stands still while the phone turns
 * (blue above, green below, a red square at the left just above the middle, the orange disc
 * going round), seen by a sensor fixed in the phone at 270 degrees, as front
 * cameras mostly are, and stood upright again as the camera's are. Its
 * pictures follow the phone: 360 by 640 upright, 640 by 360 on its side.
 */
private class TurningTestSource(context: Context) : Source {
    private val worker = HandlerThread("call-test-turn").also { it.start() }
    private val display = DisplayTurn(context, Handler(worker.looper))
    private val began = System.nanoTime()
    private var count = 0L
    private val upright = Upright(WIDTH, HEIGHT, WIDTH, HEIGHT)
    private val sensor = Yuv(WIDTH, HEIGHT)
    private var seen = IntArray(0)
    private var seenChroma = IntArray(0)
    private var seenFor = -1

    override fun next(ms: Long): Yuv? {
        val due = began + count * 1_000_000_000L / FPS
        val wait = (due - System.nanoTime()) / 1_000_000
        if (wait > ms) {
            Thread.sleep(ms)
            return null
        }
        if (wait > 0) Thread.sleep(wait)
        val turn = uprightTurn(SENSOR, display.degrees, front = true)
        val (uw, uh) = turnedSize(WIDTH, HEIGHT, turn)
        val scene = turningScene(uw, uh, count)
        // What the sensor sees: each of its places from where it stands upright.
        if (turn != seenFor) {
            seen = IntArray(WIDTH * HEIGHT) { i ->
                val (ux, uy) = toUpright(i % WIDTH, i / WIDTH, WIDTH, HEIGHT, turn)
                uy * uw + ux
            }
            seenChroma = IntArray(WIDTH * HEIGHT / 4) { i ->
                val (ux, uy) = toUpright(i % (WIDTH / 2), i / (WIDTH / 2), WIDTH / 2, HEIGHT / 2, turn)
                uy * (uw / 2) + ux
            }
            seenFor = turn
        }
        val q = WIDTH * HEIGHT / 4
        val n = uw * uh
        for (i in seen.indices) sensor.data[i] = scene.data[seen[i]]
        for (i in seenChroma.indices) {
            sensor.data[WIDTH * HEIGHT + i] = scene.data[n + seenChroma[i]]
            sensor.data[WIDTH * HEIGHT + q + i] = scene.data[n + n / 4 + seenChroma[i]]
        }
        count += 1
        val c = WIDTH * HEIGHT
        fun plane(at: Int, n: Int) = java.nio.ByteBuffer.wrap(sensor.data, at, n).slice()
        return upright.convert(turn, plane(0, c), WIDTH, 1, plane(c, q), plane(c + q, q), WIDTH / 2, 1)
    }

    override fun close() {
        display.close()
        worker.quitSafely()
    }

    companion object {
        const val SENSOR = 270
    }
}

/**
 * A moving test picture, so tests never open a camera: colour bars and an
 * orange disc going round, a colour none of the bars has, which stays round
 * wherever the picture is shown at its own shape (cut is fine, stretched is not).
 */
private class TestSource : Source {
    private val began = System.nanoTime()
    private var count = 0L

    /** Colour bars, made once: each picture is these and the disc. */
    private val bars = ByteArray(WIDTH * HEIGHT * 3 / 2).also { f ->
        val ys = intArrayOf(235, 210, 170, 145, 106, 81, 41, 16)
        val us = intArrayOf(128, 16, 166, 54, 202, 90, 240, 128)
        val vs = intArrayOf(128, 146, 16, 34, 222, 240, 110, 128)
        for (y in 0 until HEIGHT) for (x in 0 until WIDTH) f[y * WIDTH + x] = ys[x * 8 / WIDTH].toByte()
        val q = WIDTH * HEIGHT / 4
        for (y in 0 until HEIGHT / 2) for (x in 0 until WIDTH / 2) {
            val bar = x * 16 / WIDTH
            f[WIDTH * HEIGHT + y * WIDTH / 2 + x] = us[bar].toByte()
            f[WIDTH * HEIGHT + q + y * WIDTH / 2 + x] = vs[bar].toByte()
        }
    }

    override fun next(ms: Long): Yuv? {
        val due = began + count * 1_000_000_000L / FPS
        val wait = (due - System.nanoTime()) / 1_000_000
        if (wait > ms) {
            Thread.sleep(ms)
            return null
        }
        if (wait > 0) Thread.sleep(wait)
        val f = Yuv(WIDTH, HEIGHT, bars.copyOf())
        // Round the middle, where even an upright phone's cut (208 of 640) keeps it whole.
        val cx = WIDTH / 2 + (kotlin.math.sin(count * 0.08) * 56).toInt()
        val cy = HEIGHT / 2 + (kotlin.math.cos(count * 0.05) * 100).toInt()
        disc(f, cx, cy, DISC, 150, 44, 200)
        count += 1
        return f
    }

    override fun close() {}

    companion object {
        /** The disc's radius, in pixels of the 640 by 360 picture. */
        const val DISC = 40
    }
}

/** A disc of radius `r` about (`cx`, `cy`) on `f`, of the colour `y`, `u`, `v`: white unless said. */
internal fun disc(f: Yuv, cx: Int, cy: Int, r: Int, y: Int = 235, u: Int = 128, v: Int = 128) {
    val q = f.width * f.height / 4
    for (row in maxOf(0, cy - r) until minOf(f.height, cy + r + 1)) {
        val dy = row - cy
        val half = kotlin.math.sqrt((r * r - dy * dy).toDouble().coerceAtLeast(0.0)).toInt()
        val x0 = maxOf(0, cx - half)
        val x1 = minOf(f.width - 1, cx + half)
        if (x1 < x0) continue
        java.util.Arrays.fill(f.data, row * f.width + x0, row * f.width + x1 + 1, y.toByte())
        if (row % 2 == 0) {
            val c = f.width * f.height + (row / 2) * (f.width / 2)
            java.util.Arrays.fill(f.data, c + x0 / 2, c + x1 / 2 + 1, u.toByte())
            java.util.Arrays.fill(f.data, c + q + x0 / 2, c + q + x1 / 2 + 1, v.toByte())
        }
    }
}

/**
 * The phone's camera, the front one where there is one, through Camera2. Its
 * pictures are turned upright for the way the phone is held now, and cut to
 * 640×360 (360×640 held upright); turned, the next picture follows.
 */
private class CameraSource(context: Context) : Source {
    private val manager = context.getSystemService(CameraManager::class.java)
    private val worker = HandlerThread("call-camera").also { it.start() }
    private val handler = Handler(worker.looper)
    private val latest = AtomicReference<Yuv?>(null)
    private val lock = Object()
    @Volatile private var failed: String? = null
    private var device: CameraDevice? = null
    private var session: CameraCaptureSession? = null
    private val reader: ImageReader
    private var lastAt = 0L
    private val display = DisplayTurn(context, handler)
    private val front: Boolean
    private val sensor: Int
    private val upright: Upright
    override val mirrored: Boolean get() = front

    init {
        val ids = manager.cameraIdList
        require(ids.isNotEmpty()) { "this phone has no camera" }
        val id = ids.firstOrNull {
            manager.getCameraCharacteristics(it).get(CameraCharacteristics.LENS_FACING) ==
                CameraCharacteristics.LENS_FACING_FRONT
        } ?: ids[0]
        val about = manager.getCameraCharacteristics(id)
        front = about.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_FRONT
        sensor = about.get(CameraCharacteristics.SENSOR_ORIENTATION) ?: 0
        val sizes = about.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)!!
            .getOutputSizes(ImageFormat.YUV_420_888)
        // The smallest that holds 640×360, as near to its shape as there is.
        val big = sizes.filter { it.width >= WIDTH && it.height >= HEIGHT }
        val size = big.minWithOrNull(
            compareBy({ kotlin.math.abs(it.width * 9 - it.height * 16) > it.width / 8 }, { it.width * it.height }),
        ) ?: sizes.maxBy { it.width * it.height }
        upright = Upright(size.width, size.height, WIDTH, HEIGHT)
        reader = ImageReader.newInstance(size.width, size.height, ImageFormat.YUV_420_888, 3)
        reader.setOnImageAvailableListener({ r ->
            val image = runCatching { r.acquireLatestImage() }.getOrNull() ?: return@setOnImageAvailableListener
            try {
                val now = System.nanoTime()
                // No more than fifteen a second are sent.
                if (now - lastAt >= 1_000_000_000L / FPS - 5_000_000L) {
                    lastAt = now
                    latest.set(convert(image))
                    synchronized(lock) { lock.notifyAll() }
                }
            } finally {
                image.close()
            }
        }, handler)
        open(id)
    }

    @SuppressLint("MissingPermission")
    private fun open(id: String) {
        manager.openCamera(id, object : CameraDevice.StateCallback() {
            override fun onOpened(camera: CameraDevice) {
                device = camera
                @Suppress("DEPRECATION")
                camera.createCaptureSession(listOf(reader.surface), object : CameraCaptureSession.StateCallback() {
                    override fun onConfigured(s: CameraCaptureSession) {
                        session = s
                        runCatching {
                            val request = camera.createCaptureRequest(CameraDevice.TEMPLATE_RECORD).apply {
                                addTarget(reader.surface)
                                set(CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE, Range(FPS, 30))
                            }
                            s.setRepeatingRequest(request.build(), null, handler)
                        }.onFailure { fail("the camera would not start: ${it.message}") }
                    }

                    override fun onConfigureFailed(s: CameraCaptureSession) = fail("the camera would not start")
                }, handler)
            }

            override fun onDisconnected(camera: CameraDevice) = fail("the camera was taken by something else")

            override fun onError(camera: CameraDevice, error: Int) = fail("the camera failed ($error)")
        }, handler)
    }

    private fun fail(why: String) {
        Log.w(TAG, why)
        failed = why
        synchronized(lock) { lock.notifyAll() }
    }

    /** The camera's picture, upright as the phone is held now. */
    private fun convert(image: Image): Yuv {
        val p = image.planes
        val turn = uprightTurn(sensor, display.degrees, front)
        return upright.convert(
            turn, p[0].buffer, p[0].rowStride, p[0].pixelStride,
            p[1].buffer, p[2].buffer, p[1].rowStride, p[1].pixelStride,
        )
    }

    override fun next(ms: Long): Yuv? {
        failed?.let { throw IllegalStateException(it) }
        latest.getAndSet(null)?.let { return it }
        synchronized(lock) { lock.wait(ms) }
        failed?.let { throw IllegalStateException(it) }
        return latest.getAndSet(null)
    }

    override fun close() {
        display.close()
        runCatching { session?.close() }
        runCatching { device?.close() }
        runCatching { reader.close() }
        worker.quitSafely()
    }
}

/** A VP8 encoder taking I420 pictures and giving VP8 pictures with their time. */
private class Encoder(val width: Int, val height: Int, private val rate: Int = BIT_RATE) {
    private val codec: MediaCodec = MediaCodec.createByCodecName(vp8Codec(true)!!)
    private val info = MediaCodec.BufferInfo()
    private val began = System.nanoTime()

    init {
        fun format(cbr: Boolean) = MediaFormat.createVideoFormat(VP8, width, height).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible)
            setInteger(MediaFormat.KEY_BIT_RATE, rate)
            setInteger(MediaFormat.KEY_FRAME_RATE, FPS)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 2)
            if (cbr) setInteger(MediaFormat.KEY_BITRATE_MODE, MediaCodecInfo.EncoderCapabilities.BITRATE_MODE_CBR)
        }
        try {
            codec.configure(format(true), null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        } catch (_: Exception) {
            codec.reset()
            codec.configure(format(false), null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        }
        codec.start()
    }

    /** Gives a picture to encode; and what the encoder has ready, each with its 90 kHz time. */
    fun encode(picture: Yuv?): List<Pair<ByteArray, Long>> {
        if (picture != null) {
            val input = codec.dequeueInputBuffer(20_000)
            if (input >= 0) {
                val image = codec.getInputImage(input)
                if (image != null) {
                    write(picture, image)
                } else {
                    codec.getInputBuffer(input)!!.apply {
                        clear()
                        put(picture.data, 0, minOf(remaining(), picture.data.size))
                    }
                }
                codec.queueInputBuffer(input, 0, picture.data.size, (System.nanoTime() - began) / 1000, 0)
            }
        }
        val out = ArrayList<Pair<ByteArray, Long>>()
        while (true) {
            val output = codec.dequeueOutputBuffer(info, 0)
            if (output < 0) break
            val config = info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG != 0
            if (!config && info.size > 0) {
                val bytes = ByteArray(info.size)
                codec.getOutputBuffer(output)!!.apply {
                    position(info.offset)
                    get(bytes)
                }
                out.add(bytes to info.presentationTimeUs * 9 / 100)
            }
            codec.releaseOutputBuffer(output, false)
        }
        return out
    }

    /** The next picture is a key picture, which a receiver can start from. */
    fun key(): Boolean = runCatching {
        codec.setParameters(android.os.Bundle().apply { putInt(MediaCodec.PARAMETER_KEY_REQUEST_SYNC_FRAME, 0) })
    }.isSuccess

    private fun write(p: Yuv, image: Image) {
        val w = p.width
        val h = p.height
        val planes = image.planes
        for (plane in 0 until 3) {
            val pw = if (plane == 0) w else w / 2
            val ph = if (plane == 0) h else h / 2
            val from = when (plane) {
                0 -> 0
                1 -> w * h
                else -> w * h + w * h / 4
            }
            val buffer = planes[plane].buffer
            val row = planes[plane].rowStride
            val pixel = planes[plane].pixelStride
            for (y in 0 until ph) {
                if (pixel == 1) {
                    buffer.position(y * row)
                    buffer.put(p.data, from + y * pw, pw)
                } else {
                    for (x in 0 until pw) buffer.put(y * row + x * pixel, p.data[from + y * pw + x])
                }
            }
        }
    }

    fun close() {
        runCatching { codec.stop() }
        runCatching { codec.release() }
    }
}

/** A VP8 decoder giving pictures as bitmaps. */
private class Decoder {
    private val codec: MediaCodec = MediaCodec.createByCodecName(vp8Codec(false)!!).also {
        it.configure(MediaFormat.createVideoFormat(VP8, WIDTH, HEIGHT), null, null, 0)
        it.start()
    }
    private val info = MediaCodec.BufferInfo()
    private var clock = 0L
    private var pixels = IntArray(0)

    fun decode(picture: ByteArray): List<Bitmap> {
        val input = codec.dequeueInputBuffer(50_000)
        if (input >= 0) {
            codec.getInputBuffer(input)!!.apply {
                clear()
                put(picture)
            }
            codec.queueInputBuffer(input, 0, picture.size, clock, 0)
            clock += 1_000_000L / FPS
        }
        val out = ArrayList<Bitmap>()
        while (true) {
            val output = codec.dequeueOutputBuffer(info, 10_000)
            if (output < 0) break
            codec.getOutputImage(output)?.let { image -> out.add(bitmap(image)) }
            codec.releaseOutputBuffer(output, false)
        }
        return out
    }

    private var planes = arrayOf(ByteArray(0), ByteArray(0), ByteArray(0))

    /** A plane's bytes, copied out at once: reading a buffer byte by byte is slow. */
    private fun plane(i: Int, image: Image): ByteArray {
        val b = image.planes[i].buffer
        b.rewind()
        if (planes[i].size != b.remaining()) planes[i] = ByteArray(b.remaining())
        b.get(planes[i])
        return planes[i]
    }

    private fun bitmap(image: Image): Bitmap {
        val crop = image.cropRect
        val w = crop.width()
        val h = crop.height()
        if (pixels.size != w * h) pixels = IntArray(w * h)
        val (yp, up, vp) = image.planes
        val y = plane(0, image)
        val u = plane(1, image)
        val v = plane(2, image)
        val yr = yp.rowStride
        val yx = yp.pixelStride
        val ur = up.rowStride
        val ux = up.pixelStride
        val vr = vp.rowStride
        val vx = vp.pixelStride
        for (row in 0 until h) {
            val sy = row + crop.top
            for (col in 0 until w) {
                val sx = col + crop.left
                val l = (y[sy * yr + sx * yx].toInt() and 0xff) - 16
                val cb = (u[(sy / 2) * ur + (sx / 2) * ux].toInt() and 0xff) - 128
                val cr = (v[(sy / 2) * vr + (sx / 2) * vx].toInt() and 0xff) - 128
                val c = 298 * l
                val r = ((c + 409 * cr + 128) shr 8).coerceIn(0, 255)
                val g = ((c - 100 * cb - 208 * cr + 128) shr 8).coerceIn(0, 255)
                val b = ((c + 516 * cb + 128) shr 8).coerceIn(0, 255)
                pixels[row * w + col] = (0xff shl 24) or (r shl 16) or (g shl 8) or b
            }
        }
        return Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888)
    }

    fun close() {
        runCatching { codec.stop() }
        runCatching { codec.release() }
    }
}

/**
 * The column of what is sent that column `x` of a self-view `w` wide shows:
 * the other side's where it is a mirror (the front camera's), its own where not.
 */
internal fun selfViewColumn(x: Int, w: Int, mirrored: Boolean): Int = if (mirrored) w - 1 - x else x

/**
 * A small picture of what is sent, for the corner: a quarter each way,
 * mirrored as a mirror is where it is the front camera's (`mirrored`).
 */
private fun preview(p: Yuv, mirrored: Boolean = true): Bitmap {
    val w = p.width / 4
    val h = p.height / 4
    val pixels = IntArray(w * h)
    val col = { x: Int -> selfViewColumn(x, w, mirrored) }
    for (y in 0 until h) for (x in 0 until w) {
        val l = p.data[(y * 4) * p.width + col(x) * 4].toInt() and 0xff
        pixels[y * w + x] = (0xff shl 24) or (l shl 16) or (l shl 8) or l
    }
    // In colour: the chroma, a quarter as wide.
    val q = p.width * p.height / 4
    for (y in 0 until h) for (x in 0 until w) {
        val ci = (y * 2) * (p.width / 2) + col(x) * 2
        val cb = (p.data[p.width * p.height + ci].toInt() and 0xff) - 128
        val cr = (p.data[p.width * p.height + q + ci].toInt() and 0xff) - 128
        val c = 298 * ((pixels[y * w + x] and 0xff) - 16)
        val r = ((c + 409 * cr + 128) shr 8).coerceIn(0, 255)
        val g = ((c - 100 * cb - 208 * cr + 128) shr 8).coerceIn(0, 255)
        val b = ((c + 516 * cb + 128) shr 8).coerceIn(0, 255)
        pixels[y * w + x] = (0xff shl 24) or (r shl 16) or (g shl 8) or b
    }
    return Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888)
}

/**
 * A call's video, beside its sound and on threads of its own, so that sound
 * never waits on a picture. While the camera is on, its pictures go out as VP8
 * in RTP packets of the video format; what comes in is put together, decoded,
 * and kept as the newest picture for the call page.
 *
 * In a group (`basics/video.md#groups`) each size asked of this person's
 * camera, small and large, is the whole picture, encoded apart, each its own RTP stream; each sender's size coming in has a
 * decoder of its own, and the page says the level it asks of each sender.
 *
 * Receiving is by consent (`showing`, and in a group `shownVoices`): until
 * the person says Show video nothing of the others' is sent here, decoded or
 * shown. Between two the answer took voice alone, so the service is sent
 * none; in a group no sender is asked for any level. What comes anyway is
 * only counted, for tests. Whether this person's camera is on is told to the
 * service (`basics/video.md#cameras`), which tells the others.
 * Between two this person's camera, though it shows here, is encoded and sent
 * only while the other side takes video (`theyTake`).
 *
 * With a file `camera` beside the service's, a moving test picture stands in
 * for the camera, and `video.json` says how many packets went and pictures
 * were shown, so tests never open a camera.
 */
class CallVideo(
    private val context: Context,
    private val files: File,
    private val write: (ByteArray) -> Unit,
    /** Whether it is a group call's. */
    val group: Boolean = false,
) {
    @Volatile private var stopping = false
    /** Camera words, said in turn off the window's thread. */
    private val saying = java.util.concurrent.Executors.newSingleThreadExecutor()
    /**
     * Whether this person's camera is on: told to the service as it changes
     * (`basics/video.md#cameras`), so that the others know.
     */
    @Volatile var camera = false
        set(on) {
            val changed = field != on
            field = on
            if (changed) sayCamera()
        }

    /** Tells the service whether this person's camera is on, as it is now. */
    fun sayCamera() {
        if (stopping) return
        runCatching { saying.execute { runCatching { write(Frames.camera(camera)) } } }
    }

    /**
     * Whether this person said Show video: the others' pictures are asked for
     * and shown; between two, and from a service that does not say whose
     * camera is on, all of them.
     */
    @Volatile var showing = false
        set(on) {
            field = on
            if (!on) {
                theirs.set(null)
                pictures.keys.retainAll(shownVoices)
            }
        }

    /**
     * In a group, the voices whose pictures are asked for and shown, where
     * the service says whose camera is on: those said yes to, or taken while
     * this person's camera was on, whose camera is on now.
     */
    @Volatile var shownVoices: Set<String> = emptySet()
        set(voices) {
            field = voices
            if (!showing) pictures.keys.retainAll(voices)
        }

    /** Whether `voice`'s pictures are asked for and shown. */
    fun shows(voice: String) = showing || voice in shownVoices

    /** Whether anyone's pictures are asked for and shown. */
    val showingAny: Boolean get() = showing || shownVoices.isNotEmpty()
    /**
     * Between two, whether the other side takes video (`call`'s
     * `they_take`): until it does, this person's camera is not encoded or
     * sent, though it shows here.
     */
    @Volatile var theyTake = false
    /**
     * Packets of theirs that came while not shown: none should, since
     * between two the service is sent none and in a group every sender is
     * asked for none. Counted for tests, and never decoded.
     */
    private val unshown = AtomicLong(0)
    /** Their newest picture, and this person's, for the page to take. */
    val theirs = AtomicReference<Bitmap?>(null)
    val mine = AtomicReference<Bitmap?>(null)
    /** What went wrong with the camera, once, for the page to say. */
    val trouble = AtomicReference<String?>(null)
    val sent = AtomicLong(0)
    val shown = AtomicLong(0)
    /** What those receiving this person's video show it in, as their windows said. */
    val viewports = Viewports()
    /**
     * In a group, the part of the self-view that every receiver sees, for
     * the page to draw a reticle around; null where there is no such part.
     */
    val reticle = AtomicReference<Crop?>(null)
    /** The size of the camera's pictures last sent: whole, whatever the receivers keep. */
    @Volatile private var sentSize = 0 to 0
    /** The viewport last told, so that the same one is not told again and again. */
    private var told: Pair<Int, Int>? = null
    private val testing = File(files, "camera").exists()
    /** The test picture taken as a front camera's that the phone turns (`camera` saying `turning`). */
    private val turning = testing && runCatching { File(files, "camera").readText().contains("turning") }.getOrDefault(false)
    /** How many times the pictures sent turned with the phone, and the last turn, for tests. */
    private val turns = AtomicLong(0)
    @Volatile private var turnNow = -1
    private val incoming = LinkedBlockingQueue<Packet>(512)
    /** Pictures given up on, by assemblers before this one. */
    @Volatile private var droppedBefore = 0
    @Volatile private var assembler = RtpAssembler()

    /** In a group: those on the call as heard, who speaks, who is pinned. */
    val faces = Faces()
    /** In a group: the newest picture of each sender, by voice, for the page to take. */
    val pictures = java.util.concurrent.ConcurrentHashMap<String, Bitmap>()
    /** In a group: the level the page asks of each, as last laid out. */
    val levels = AtomicReference<List<Pair<String, Int>>>(emptyList())
    /** In a group: whether small and large of this person's are asked for. */
    @Volatile private var asked = false to false
    private val keyWanted = arrayOf(java.util.concurrent.atomic.AtomicBoolean(), java.util.concurrent.atomic.AtomicBoolean())
    /** This phone's link is metered: small at most. */
    @Volatile var metered = false
    /** How the page drew the faces, for a test's report. */
    val drawn = AtomicReference<JSONObject?>(null)
    // For tests: pictures shown of each voice, small and large; the levels
    // said; key pictures asked of others and made of this person's; packets
    // sent of each size.
    private val shownOf = java.util.concurrent.ConcurrentHashMap<String, LongArray>()
    private val levelsSaid = java.util.Collections.synchronizedList(ArrayList<String>())
    private val keysAsked = AtomicLong(0)
    private val keysMade = AtomicLong(0)
    private val sentOf = arrayOf(AtomicLong(0), AtomicLong(0))
    /** The size of the last picture of theirs decoded, as "w x h", for a test. */
    private val lastTheirs = AtomicReference<String?>(null)

    /** A packet of a picture that came: in a group, whose and of which size. */
    private class Packet(val bytes: ByteArray, val from: String, val size: Int)

    fun start() {
        // Sound comes first: pictures wait for it, never the other way.
        thread(name = "call-video-out") {
            android.os.Process.setThreadPriority(LESS_THAN_SOUND)
            if (group) sendGroup() else send()
        }
        thread(name = "call-video-in") {
            android.os.Process.setThreadPriority(LESS_THAN_SOUND)
            if (group) showGroup() else show()
        }
        if (testing) {
            thread(name = "call-video-report") {
                while (!stopping) {
                    report()
                    Thread.sleep(1000)
                }
                report()
            }
        }
    }

    fun stop() {
        stopping = true
        saying.shutdown()
    }

    /**
     * The shape of the area their video fills here, told to the service when
     * it is first shown and whenever it changes (`basics/video.md`); in a
     * group, the shape of the largest face.
     */
    fun viewport(width: Int, height: Int) {
        if (width <= 0 || height <= 0 || stopping) return
        val shape = lowest(width, height)
        synchronized(this) {
            if (shape == told) return
            told = shape
        }
        thread(name = "call-viewport") {
            runCatching { write(Frames.viewport(shape.first, shape.second)) }
                .onFailure { synchronized(this) { told = null } }
        }
    }

    /** A packet from the call; dropped when pictures are already behind. */
    fun take(packet: ByteArray, from: ByteArray? = null, size: Int = 0) {
        val voice = from?.toHex().orEmpty()
        if (group) {
            if (from == null || size !in 1..2) return
            faces.heard(voice, now())
        }
        incoming.offer(Packet(packet, voice, size))
    }

    /** A receiver's viewport, by voice: in a group they are on the call. */
    fun viewportOf(from: ByteArray?, w: Int, h: Int) {
        val voice = from?.toHex().orEmpty()
        viewports.put(voice, w, h)
        if (group && from != null) faces.heard(voice, now())
    }

    /** Twenty milliseconds of someone's sound: in a group, sound comes only while they speak. */
    fun spoke(from: ByteArray?) {
        if (group && from != null) faces.spoke(from.toHex(), 0.02, now())
    }

    /** Which sizes of this person's camera are asked for, as the service says. */
    fun asked(small: Boolean, large: Boolean) {
        asked = small to large
    }

    /** Someone asked for a key picture of this size of this person's. */
    fun keyWanted(size: Int) {
        if (size in 1..2) keyWanted[size - 1].set(true)
    }

    private fun now() = System.nanoTime() / 1_000_000

    private fun newSource(): Source = when {
        turning -> TurningTestSource(context)
        testing -> TestSource()
        else -> CameraSource(context)
    }

    /**
     * Whether `p` is turned otherwise than the pictures before it: the phone
     * turned, and what is sent starts again from it, at a key picture.
     */
    private fun turned(p: Yuv?): Boolean {
        if (p == null || p.turn == turnNow) return false
        val first = turnNow < 0
        turnNow = p.turn
        if (!first) turns.incrementAndGet()
        return !first
    }

    private fun report() {
        val r = JSONObject().put("sent", sent.get()).put("shown", shown.get())
            .put("dropped", droppedBefore + assembler.dropped).put("camera", camera)
            .put("viewports", viewports.current().size)
            .put("told", told?.let { "${it.first}:${it.second}" } ?: JSONObject.NULL)
            .put("width", sentSize.first).put("height", sentSize.second)
            .put("reticle", reticle.get()?.let { "%.3f:%.3f".format(it.width, it.height) } ?: JSONObject.NULL)
            .put("showing", showing).put("shown_voices", org.json.JSONArray(shownVoices.toList()))
            .put("unshown", unshown.get()).put("they_take", theyTake)
            .put("theirs", lastTheirs.get() ?: JSONObject.NULL)
            .put("turn", turnNow).put("turns", turns.get())
        if (group) {
            val of = JSONObject()
            for ((v, n) in shownOf) of.put(v, org.json.JSONArray(listOf(n[0], n[1])))
            r.put("group", true).put("shown_of", of)
                .put("levels_said", org.json.JSONArray(synchronized(levelsSaid) { levelsSaid.toList() }))
                .put("keys_asked", keysAsked.get()).put("keys_made", keysMade.get())
                .put("asked", org.json.JSONArray(listOf(asked.first, asked.second)))
                .put("sent_small", sentOf[0].get()).put("sent_large", sentOf[1].get())
                .put("metered", metered)
                .put("drawn", drawn.get() ?: JSONObject.NULL)
        }
        runCatching {
            val tmp = File(files, "video.json.tmp")
            tmp.writeText(r.toString())
            tmp.renameTo(File(files, "video.json"))
        }
    }

    private fun send() {
        var source: Source? = null
        var encoder: Encoder? = null
        val packer = RtpPacker()
        val close = {
            runCatching { source?.close() }
            runCatching { encoder?.close() }
            source = null
            encoder = null
            mine.set(null)
        }
        while (!stopping) {
            if (!camera) {
                if (source != null) close()
                Thread.sleep(100)
                continue
            }
            try {
                val s = source ?: newSource().also { source = it }
                val raw = s.next(100)
                // Turned, the phone sends upright pictures of the new shape
                // at once, from a key picture: a new encoder.
                if (turned(raw)) {
                    runCatching { encoder?.close() }
                    encoder = null
                }
                // Sent whole, whatever shape the other shows it in (`sent`).
                val picture = raw?.let(::sent)
                // Shown here, but encoded and sent only while the other side
                // takes video (`basics/video.md`): a new stream, from a key
                // picture, each time they start.
                if (!theyTake) {
                    runCatching { encoder?.close() }
                    encoder = null
                    if (picture != null) mine.set(preview(kept(picture), s.mirrored))
                    continue
                }
                if (picture != null) {
                    mine.set(preview(kept(picture), s.mirrored))
                    if (encoder?.let { it.width != picture.width || it.height != picture.height } == true) {
                        encoder?.close()
                        encoder = null
                    }
                }
                val e = encoder ?: picture?.let { Encoder(it.width, it.height).also { n -> encoder = n } } ?: continue
                for ((bytes, time) in e.encode(picture)) {
                    for (packet in packer.pack(bytes, time)) {
                        write(Frames.other(packet, VIDEO_FORMAT_BYTES))
                        sent.incrementAndGet()
                    }
                }
            } catch (e: java.io.IOException) {
                break
            } catch (e: Exception) {
                Log.w(TAG, "camera: $e")
                trouble.set(NO_CAMERA)
                camera = false
                close()
            }
        }
        close()
    }

    /**
     * The levels asked of each sender, said as they change; none to one asked
     * before and no longer shown; none of anyone until Show video, and after
     * Hide video.
     */
    private fun sayLevels(said: MutableMap<String, Int>) {
        val now = levels.get().filter { shows(it.first) }
        for ((voice, level) in toSay(said, now)) {
            val from = voice.hexBytes() ?: continue
            write(Frames.level(from, level))
            levelsSaid.add("$voice:$level")
        }
    }

    /**
     * Sends this person's camera on a group call: each size asked of it, the
     * whole picture (`sent`), encoded apart, a key picture when one is asked
     * for; and the level this phone asks of each sender. Each receiver cuts
     * what it shows.
     */
    private fun sendGroup() {
        var source: Source? = null
        val encoders = arrayOfNulls<Encoder>(2)
        val packers = arrayOf(RtpPacker(), RtpPacker())
        val said = HashMap<String, Int>()
        fun closeEncoder(i: Int) {
            runCatching { encoders[i]?.close() }
            encoders[i] = null
        }
        val close = {
            runCatching { source?.close() }
            source = null
            closeEncoder(0)
            closeEncoder(1)
            mine.set(null)
        }
        try {
            while (!stopping) {
                sayLevels(said)
                if (!camera) {
                    if (source != null) close()
                    Thread.sleep(50)
                    continue
                }
                try {
                    val s = source ?: newSource().also { source = it }
                    val raw = s.next(100)
                    // Turned, each size starts again upright at its new shape, from a key picture.
                    if (turned(raw)) {
                        closeEncoder(0)
                        closeEncoder(1)
                    }
                    val picture = raw?.let(::sent)
                    if (picture != null) mine.set(preview(kept(picture), s.mirrored))
                    val (small, large) = asked
                    for (i in 0..1) {
                        val size = i + 1
                        if (!(if (i == 0) small else large)) {
                            closeEncoder(i)
                            continue
                        }
                        val p = picture ?: continue
                        val (w, h) = encodedSize(size, p.width, p.height).let { (w, h) -> aligned(w) to aligned(h) }
                        if (encoders[i]?.let { it.width != w || it.height != h } == true) closeEncoder(i)
                        // A new stream, or a new shape, begins with a key picture of its own.
                        val e = encoders[i] ?: Encoder(w, h, if (size == Level.LARGE) LARGE_RATE else SMALL_RATE)
                            .also { encoders[i] = it; keyWanted[i].set(false) }
                        if (keyWanted[i].getAndSet(false) && e.key()) keysMade.incrementAndGet()
                        // Aligned to sixteens each way, the shape moves a little: the
                        // middle is cut to it first, so that nothing is stretched.
                        for ((bytes, time) in e.encode(p.fit(w, h))) {
                            for (packet in packers[i].pack(bytes, time)) {
                                write(Frames.other(packet, VIDEO_FORMAT_BYTES, size))
                                sent.incrementAndGet()
                                sentOf[i].incrementAndGet()
                            }
                        }
                    }
                } catch (e: java.io.IOException) {
                    throw e
                } catch (e: Exception) {
                    Log.w(TAG, "camera: $e")
                    trouble.set(NO_CAMERA)
                    camera = false
                    close()
                }
            }
        } catch (_: java.io.IOException) {
        } finally {
            close()
        }
    }

    /**
     * What of the camera's picture is sent: all of it, whatever shape the
     * receivers show it in, so that each can cut it to fill its view or show
     * it whole, which a picture cut before it went could not be
     * (`basics/video.md#viewports` lets a sender cut; this one never does).
     * It is the camera's own size, no larger than 640 by 360.
     */
    private fun sent(p: Yuv): Yuv {
        sentSize = p.width to p.height
        return p
    }

    /**
     * The self-view: the picture cut to the union of what its receivers keep,
     * which is all anyone sees unless they show it whole, with the reticle of
     * what everyone sees; the whole picture while no receiver has said its
     * viewport. Viewports are heard for this alone.
     */
    private fun kept(p: Yuv): Yuv {
        val crops = viewports.crops(p.width, p.height)
        val (x, y, w, h) = cropPixels(p.width, p.height, union(crops)).toList()
        reticle.set(network.cardinal.client.reticle(crops, Crop(w.toDouble() / p.width, h.toDouble() / p.height)))
        return p.cut(x, y, w, h)
    }

    private fun show() {
        var decoder: Decoder? = null
        // The assembler and decoder were let go while not shown.
        var fresh = false
        try {
            while (!stopping) {
                val packet = incoming.poll(100, TimeUnit.MILLISECONDS)?.bytes ?: continue
                if (!showing) {
                    // Nothing comes until the person says to show it, the
                    // answer having taken voice alone; what comes on the way
                    // to a Hide is counted, never decoded. Shown later, it
                    // starts again from a key picture.
                    unshown.incrementAndGet()
                    if (!fresh) {
                        decoder?.close()
                        decoder = null
                        droppedBefore += assembler.dropped
                        assembler = RtpAssembler()
                        fresh = true
                    }
                    continue
                }
                fresh = false
                for (picture in assembler.push(packet, System.nanoTime() / 1_000_000)) {
                    try {
                        val d = decoder ?: Decoder().also { decoder = it }
                        for (b in d.decode(picture)) {
                            if (!showing) break
                            theirs.set(b)
                            lastTheirs.set("${b.width}x${b.height}")
                            shown.incrementAndGet()
                        }
                    } catch (e: Exception) {
                        // A decoder that fails starts again, from the next key picture.
                        Log.w(TAG, "decoder: $e")
                        decoder?.close()
                        decoder = null
                        droppedBefore += assembler.dropped
                        assembler = RtpAssembler()
                    }
                }
            }
        } finally {
            decoder?.close()
        }
    }

    /** One size of one sender's pictures coming in on a group call. */
    private class Stream {
        var assembler = RtpAssembler()
        var decoder: Decoder? = null
        /** The RTP sequence number of the last packet, to see one lost. */
        var seq: Int? = null
        var keyAsked = 0L
        var came = 0L
    }

    /**
     * Pictures of a group call: each sender's size put together and decoded
     * apart; a key picture asked for when a size starts or a packet of it was
     * lost, at most once a second; a smaller size shown in place of a larger
     * only once the larger stopped.
     */
    private fun showGroup() {
        val streams = HashMap<Pair<String, Int>, Stream>()
        val sizeShown = HashMap<String, Pair<Int, Long>>()
        try {
            while (!stopping) {
                val p = incoming.poll(100, TimeUnit.MILLISECONDS)
                val now = now()
                streams.entries.removeAll { (_, s) ->
                    (now - s.came > STREAM_GONE_MS).also { gone -> if (gone) s.decoder?.close() }
                }
                if (p == null) continue
                if (!shows(p.from)) {
                    // Nothing is asked of a sender until Show video; what comes anyway is let go.
                    unshown.incrementAndGet()
                    streams.entries.removeAll { (k, s) -> (k.first == p.from).also { if (it) s.decoder?.close() } }
                    sizeShown.remove(p.from)
                    continue
                }
                val s = streams.getOrPut(p.from to p.size) { Stream() }
                s.came = now
                val seq = if (p.bytes.size >= 12) ((p.bytes[2].toInt() and 0xff) shl 8) or (p.bytes[3].toInt() and 0xff) else null
                val lost = when (val last = s.seq) {
                    null -> true
                    else -> seq != null && lostBetween(last, seq)
                }
                if (seq != null) s.seq = seq
                if (lost && now - s.keyAsked >= KEY_EVERY_MS) {
                    s.keyAsked = now
                    val from = p.from.hexBytes()
                    if (from != null && runCatching { write(Frames.key(from, p.size)) }.isSuccess) keysAsked.incrementAndGet()
                }
                for (picture in s.assembler.push(p.bytes, now)) {
                    try {
                        val d = s.decoder ?: Decoder().also { s.decoder = it }
                        for (b in d.decode(picture)) {
                            val had = sizeShown[p.from]
                            // A smaller size takes over from a larger one only once that stopped.
                            if (had != null && p.size < had.first && now - had.second < LARGER_FIRST_MS) continue
                            if (!shows(p.from)) break
                            sizeShown[p.from] = p.size to now
                            pictures[p.from] = b
                            lastTheirs.set("${b.width}x${b.height}")
                            shownOf.getOrPut(p.from) { LongArray(2) }[p.size - 1]++
                            shown.incrementAndGet()
                        }
                    } catch (e: Exception) {
                        Log.w(TAG, "decoder: $e")
                        s.decoder?.close()
                        s.decoder = null
                        droppedBefore += s.assembler.dropped
                        s.assembler = RtpAssembler()
                    }
                }
            }
        } finally {
            for (s in streams.values) s.decoder?.close()
        }
    }

    private companion object {
        /** The rate each size is sent at, in bits a second. */
        const val SMALL_RATE = 150_000
        const val LARGE_RATE = 700_000
        /** A key picture is asked of a sender at most this often for each size. */
        const val KEY_EVERY_MS = 1000L
        /** A size of someone's not come for this long is let go. */
        const val STREAM_GONE_MS = 5000L
        /** A smaller size shows in place of a larger only once the larger has stopped this long. */
        const val LARGER_FIRST_MS = 500L

        /** A side as encoders like it: a multiple of 16, at least 16. */
        fun aligned(side: Int) = maxOf(16, side / 16 * 16)
    }
}

internal fun hex(bytes: ByteArray): String {
    val digits = "0123456789abcdef"
    val out = CharArray(bytes.size * 2)
    for (i in bytes.indices) {
        val b = bytes[i].toInt() and 0xff
        out[2 * i] = digits[b shr 4]
        out[2 * i + 1] = digits[b and 0xf]
    }
    return String(out)
}

internal fun unhex(text: String): ByteArray {
    val out = ByteArray(text.length / 2)
    for (i in out.indices) {
        out[i] = ((Character.digit(text[2 * i], 16) shl 4) or Character.digit(text[2 * i + 1], 16)).toByte()
    }
    return out
}
