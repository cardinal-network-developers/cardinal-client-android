package network.cardinal.client

import network.cardinal.client.wire.Asks
import network.cardinal.client.wire.Wire
import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaRecorder
import android.net.LocalSocket
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.TreeMap
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.sin
import org.json.JSONObject

private const val RATE = 48000
private const val FRAME = 960
private const val WAIT_FOR_LOST = 3

/** In a group call, a frame quieter than this is silence, and is not sent once
 * speech has been gone for `HANGOVER` frames (`clients.md`). */
private const val VOICE = 100.0
private const val HANGOVER = 20

/** How much of one voice is held at most, so a late one does not build a delay. */
private const val MOST_HELD = RATE / 3

/** The cushion a voice keeps against frames that come unevenly: 60 ms. */
const val KEEP = 3 * FRAME

/** How much playing a delay is watched over before any of it is let go. */
private const val WATCH = RATE

/**
 * The voices of a call, each kept apart until played, then summed: one in a
 * call between two people.
 *
 * It keeps the delay short. After a stall the frames held up come all at
 * once, and without this they would be played that late for the rest of the
 * call. Over each second of playing, the least a voice held is cushion that
 * was never needed: past [KEEP] and a frame more, it goes.
 */
class Mixer {
    private class Held {
        val q = ArrayDeque<Short>()
        var least = Int.MAX_VALUE
        var taken = 0
    }

    private val voices = HashMap<String, Held>()

    @Synchronized
    fun add(voice: String, samples: ShortArray) {
        val q = voices.getOrPut(voice) { Held() }.q
        samples.forEach { q.addLast(it) }
        while (q.size > MOST_HELD) q.removeFirst()
    }

    /** What one voice has waiting to be played. */
    @Synchronized
    fun held(voice: String): Int = voices[voice]?.q?.size ?: 0

    /** The next `n` samples of all voices summed, or null when none has any. */
    @Synchronized
    fun take(n: Int): ShortArray? {
        if (voices.values.all { it.q.isEmpty() }) return null
        val sum = IntArray(n)
        for (v in voices.values) {
            for (i in 0 until n) sum[i] += (v.q.removeFirstOrNull() ?: 0).toInt()
            v.least = minOf(v.least, v.q.size)
            v.taken += n
            if (v.taken >= WATCH) {
                if (v.least > KEEP + FRAME) repeat(v.least - KEEP) { v.q.removeFirst() }
                v.least = Int.MAX_VALUE
                v.taken = 0
            }
        }
        return ShortArray(n) { sum[it].coerceIn(-32768, 32767).toShort() }
    }
}

/**
 * How far the microphone has got ahead of what is sent. A phone that once
 * fell behind (a slow first encode, a socket that blocked) stays that far
 * behind for the rest of the call, since the microphone keeps recording into
 * its buffer at its own pace: on a Pixel 4a, a call one way had twice the
 * delay of the other. Over each second, the least it was ahead is delay that
 * was never needed: past a frame and a frame more, it goes, from the oldest.
 */
class Behind {
    private var least = Int.MAX_VALUE
    private var taken = 0

    /** After a frame is taken with `ahead` samples still waiting: how many of
     * those to drop now. */
    fun after(ahead: Int, took: Int): Int {
        least = minOf(least, ahead)
        taken += took
        if (taken < WATCH) return 0
        val drop = if (least > 2 * FRAME) least - FRAME else 0
        least = Int.MAX_VALUE
        taken = 0
        return drop
    }
}

/** Whether a frame is speech, for a group call's silence. */
fun loudness(pcm: ShortArray): Double {
    var sum = 0.0
    for (s in pcm) sum += s.toDouble() * s
    return kotlin.math.sqrt(sum / maxOf(1, pcm.size))
}

/** Puts frames back in order, and says which are lost. */
class Jitter {
    private var next: Long? = null
    private val held = TreeMap<Long, ByteArray>()

    /** Takes a frame, and gives what can now be played: null for a lost one. */
    fun push(seq: Long, frame: ByteArray): List<ByteArray?> {
        var at = next ?: seq
        if (seq < at) return emptyList()
        held[seq] = frame
        val play = ArrayList<ByteArray?>()
        while (true) {
            val found = held.remove(at)
            if (found != null) {
                play.add(found)
                at += 1
            } else if (held.size > WAIT_FOR_LOST) {
                play.add(null)
                at += 1
            } else {
                break
            }
        }
        next = at
        return play
    }
}

/**
 * A call's sound, the same on the wire as every client: a four-byte sequence
 * number and an Opus packet of 20 ms at 48 kHz, mono.
 *
 * With a file `tone` beside the service's, it sends a tone in place of the
 * microphone and writes what it heard to `heard.json`, so tests touch no sound
 * hardware.
 */
class CallSound(
    private val socketPath: String,
    private val files: File,
    private val group: Boolean = false,
    context: Context? = null,
) {
    @Volatile private var stopping = false
    @Volatile var muted = false
    private lateinit var socket: LocalSocket
    private val testing = File(files, "tone").exists()
    private val writing = Object()

    /** The call's video, where it took some (`context` given). */
    val video: CallVideo? = context?.let { CallVideo(it, files, ::send, group) }

    /** Sound and video both write on the link, one whole frame to a message. */
    private fun send(frame: ByteArray) {
        synchronized(writing) { ServiceLink.send(socket, frame) }
    }

    /**
     * Turns the connection into the call's frames: the service answers
     * first, and says no where no call is under way.
     */
    fun start() {
        socket = ServiceLink.connect(socketPath)
        val media = Asks.CallMedia()
        // Asked from the window's thread: the answer comes at once, or not at all.
        socket.soTimeout = 5000
        ServiceLink.send(socket, Wire.encode(media))
        ServiceLink.replyTo(media, ServiceLink.receive(socket) ?: throw java.io.IOException("no answer"))
        socket.soTimeout = 0
        // Whether this person's camera is on, said as the connection opens.
        runCatching { send(Frames.camera(video?.camera == true)) }
        thread(name = "call-send") {
            android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_URGENT_AUDIO)
            speak()
        }
        thread(name = "call-listen") {
            android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_URGENT_AUDIO)
            listen()
        }
        video?.start()
    }

    fun stop() {
        stopping = true
        video?.stop()
        if (::socket.isInitialized) runCatching { socket.close() }
    }

    private fun opusFormat(): MediaFormat {
        return MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_OPUS, RATE, 1).apply {
            setInteger(MediaFormat.KEY_BIT_RATE, 32000)
            setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, FRAME * 2)
        }
    }

    @SuppressLint("MissingPermission")
    private fun speak() {
        val encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_OPUS)
        encoder.configure(opusFormat(), null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        encoder.start()
        val record = if (testing) {
            null
        } else {
            AudioRecord(
                MediaRecorder.AudioSource.VOICE_COMMUNICATION,
                RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                FRAME * 8,
            ).also { it.startRecording() }
        }
        val pcm = ShortArray(FRAME)
        val scratch = ShortArray(RATE / 2)
        val behind = Behind()
        val stamp = android.media.AudioTimestamp()
        // Samples read from the microphone so far, to set against how many it
        // has recorded.
        var consumed = 0L
        var seq = 0L
        var phase = 0.0
        val info = MediaCodec.BufferInfo()
        var ticks = 0L
        val began = System.nanoTime()
        // In a group call: frames of speech left to send after it stops.
        var speaking = 0
        try {
            while (!stopping) {
                if (record != null) {
                    var got = 0
                    while (got < FRAME && !stopping) {
                        val n = record.read(pcm, got, FRAME - got)
                        if (n <= 0) break
                        got += n
                    }
                    consumed += got
                    // How far ahead the microphone is, from when it says it
                    // recorded what; where it cannot say, nothing is dropped.
                    if (record.getTimestamp(stamp, android.media.AudioTimestamp.TIMEBASE_MONOTONIC) ==
                        AudioRecord.SUCCESS
                    ) {
                        val since = (System.nanoTime() - stamp.nanoTime) * RATE / 1_000_000_000L
                        val recorded = stamp.framePosition + maxOf(0L, since)
                        val ahead = (recorded - consumed).coerceIn(0L, scratch.size.toLong()).toInt()
                        var drop = behind.after(ahead, got)
                        while (drop > 0) {
                            val n = record.read(scratch, 0, drop, AudioRecord.READ_NON_BLOCKING)
                            if (n <= 0) break
                            consumed += n
                            drop -= n
                        }
                    }
                } else {
                    for (i in pcm.indices) {
                        pcm[i] = (9000 * sin(phase)).toInt().toShort()
                        phase = (phase + 2 * PI * 440 / RATE) % (2 * PI)
                    }
                    ticks += 1
                    val wait = began / 1_000_000 + ticks * 20 - System.nanoTime() / 1_000_000
                    if (wait > 0) Thread.sleep(wait)
                }
                if (muted) pcm.fill(0)
                if (group) {
                    speaking = if (loudness(pcm) >= VOICE) HANGOVER else maxOf(0, speaking - 1)
                }
                val input = encoder.dequeueInputBuffer(20_000)
                if (input >= 0) {
                    val buffer = encoder.getInputBuffer(input)!!
                    buffer.clear()
                    buffer.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().put(pcm)
                    encoder.queueInputBuffer(input, 0, FRAME * 2, System.nanoTime() / 1000, 0)
                }
                // This frame's packet, not the last one's: the encoder is given
                // a moment for it, then whatever else is ready goes too.
                var first = true
                while (true) {
                    val output = encoder.dequeueOutputBuffer(info, if (first) 10_000L else 0L)
                    first = false
                    if (output < 0) break
                    val config = info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG != 0
                    if (!config && info.size > 0 && (!group || speaking > 0)) {
                        val packet = ByteArray(info.size)
                        encoder.getOutputBuffer(output)!!.get(packet)
                        val frame = ByteBuffer.allocate(4 + packet.size)
                            .putInt(seq.toInt()).put(packet).array()
                        seq += 1
                        send(Frames.audio(frame))
                    }
                    encoder.releaseOutputBuffer(output, false)
                }
            }
        } catch (_: java.io.IOException) {
        } finally {
            record?.stop()
            record?.release()
            encoder.stop()
            encoder.release()
        }
    }

    private fun decoderFormat(): MediaFormat {
        val head = ByteBuffer.allocate(19).order(ByteOrder.LITTLE_ENDIAN)
        head.put("OpusHead".toByteArray()).put(1).put(1).putShort(0).putInt(RATE).putShort(0).put(0)
        val nanos = { n: Long -> ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN).putLong(0, n) }
        return MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_OPUS, RATE, 1).apply {
            setByteBuffer("csd-0", ByteBuffer.wrap(head.array()))
            setByteBuffer("csd-1", nanos(0))
            setByteBuffer("csd-2", nanos(0))
        }
    }

    /** One voice's decoder, the order of its frames, and its clock. */
    private inner class Voice {
        val decoder: MediaCodec = MediaCodec.createDecoderByType(MediaFormat.MIMETYPE_AUDIO_OPUS).also {
            it.configure(decoderFormat(), null, null, 0)
            it.start()
        }
        val jitter = Jitter()
        var clock = 0L
    }

    private fun listen() {
        val voices = HashMap<String, Voice>()
        val mixer = Mixer()
        val track = if (testing) {
            null
        } else {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build(),
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build(),
                )
                .setBufferSizeInBytes(FRAME * 8)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build().also { it.play() }
        }
        var frames = 0
        var lost = 0
        val kept = ArrayList<Short>()
        val info = MediaCodec.BufferInfo()
        // The voices are summed and played as the track takes them, so a
        // burst waits here, where its delay can be let go, not in the socket.
        if (track != null) {
            thread(name = "call-mix") {
                android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_URGENT_AUDIO)
                while (!stopping) {
                    val mixed = mixer.take(FRAME)
                    // The track may be stopping as this writes.
                    if (mixed == null) Thread.sleep(5) else runCatching { track.write(mixed, 0, mixed.size) }
                }
            }
        }
        val play = { v: Voice, name: String, packet: ByteArray ->
            val input = v.decoder.dequeueInputBuffer(20_000)
            if (input >= 0) {
                v.decoder.getInputBuffer(input)!!.apply {
                    clear()
                    put(packet)
                }
                v.decoder.queueInputBuffer(input, 0, packet.size, v.clock, 0)
                v.clock += 20_000
            }
            while (true) {
                val output = v.decoder.dequeueOutputBuffer(info, 5_000)
                if (output < 0) break
                val samples = ShortArray(info.size / 2)
                v.decoder.getOutputBuffer(output)!!.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(samples)
                v.decoder.releaseOutputBuffer(output, false)
                frames += 1
                when {
                    track == null -> if (kept.size < RATE * 30) samples.forEach(kept::add)
                    else -> mixer.add(name, samples)
                }
            }
        }
        try {
            // Fifty frames of sound a second, and video's: one buffer for them all.
            val buffer = ByteArray(ServiceLink.BUFFER)
            while (!stopping) {
                val message = ServiceLink.receive(socket, buffer) ?: break
                val said = try {
                    Frames.read(message)
                } catch (_: Malformed) {
                    null
                } ?: continue
                val shape = said.viewport
                if (shape != null) {
                    video?.viewportOf(said.from, shape.first, shape.second)
                    continue
                }
                val sizes = said.asked
                if (sizes != null) {
                    video?.asked(sizes.first, sizes.second)
                    continue
                }
                if (said.key != 0) {
                    // Asked of this person's camera; one this window asks goes the other way.
                    if (said.from == null) video?.keyWanted(said.key)
                    continue
                }
                if (!said.audio) {
                    if (said.format?.contentEquals(VIDEO_FORMAT_BYTES) == true) video?.take(said.bytes, said.from, said.size)
                    continue
                }
                video?.spoke(said.from)
                val frame = said.bytes
                if (frame.size < 4) continue
                val name = said.from?.toHex().orEmpty()
                val v = voices.getOrPut(name) { Voice() }
                val seq = ByteBuffer.wrap(frame).int.toLong() and 0xffffffffL
                for (packet in v.jitter.push(seq, frame.copyOfRange(4, frame.size))) {
                    if (packet != null) play(v, name, packet) else lost += 1
                }
            }
        } catch (_: java.io.IOException) {
        } finally {
            track?.stop()
            track?.release()
            for (v in voices.values) {
                v.decoder.stop()
                v.decoder.release()
            }
            if (testing) {
                val report = JSONObject()
                    .put("frames", frames)
                    .put("lost", lost)
                    .put("hz660", strength(kept, 660.0))
                    .put("hz440", strength(kept, 440.0))
                File(files, "heard.json").writeText(report.toString())
            }
        }
    }

    private fun strength(pcm: List<Short>, hz: Double): Double {
        val w = 2 * PI * hz / RATE
        var re = 0.0
        var im = 0.0
        pcm.forEachIndexed { n, s ->
            re += s * kotlin.math.cos(w * n)
            im += s * sin(w * n)
        }
        return kotlin.math.sqrt(re * re + im * im) / maxOf(1, pcm.size)
    }
}
