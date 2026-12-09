package app.zelton.tools.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import android.net.Uri
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

object AudioEngine {

    private const val MAX_DECODE_SECONDS = 20 * 60

    fun decode(context: Context, uri: Uri): PcmData {
        val extractor = MediaExtractor()
        try {
            extractor.setDataSource(context, uri, null)
            var trackIndex = -1
            var format: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val candidate = extractor.getTrackFormat(i)
                val mime = candidate.getString(MediaFormat.KEY_MIME) ?: continue
                if (mime.startsWith("audio/")) {
                    trackIndex = i
                    format = candidate
                    break
                }
            }
            require(trackIndex >= 0 && format != null) { "No audio track found in this file" }
            extractor.selectTrack(trackIndex)
            val mime = format.getString(MediaFormat.KEY_MIME) ?: error("Missing MIME")
            val codec = MediaCodec.createDecoderByType(mime)
            codec.configure(format, null, null, 0)
            codec.start()
            val raw = ByteArrayOutputStream()
            var sampleRate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            var channels = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
            val maxBytes = MAX_DECODE_SECONDS * sampleRate * channels * 2
            val info = MediaCodec.BufferInfo()
            var sawInputEnd = false
            var sawOutputEnd = false
            while (!sawOutputEnd) {
                if (!sawInputEnd) {
                    val inputIndex = codec.dequeueInputBuffer(10_000)
                    if (inputIndex >= 0) {
                        val buffer = codec.getInputBuffer(inputIndex) ?: continue
                        val size = extractor.readSampleData(buffer, 0)
                        if (size < 0) {
                            codec.queueInputBuffer(inputIndex, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            sawInputEnd = true
                        } else {
                            codec.queueInputBuffer(inputIndex, 0, size, extractor.sampleTime, 0)
                            extractor.advance()
                        }
                    }
                }
                val outputIndex = codec.dequeueOutputBuffer(info, 10_000)
                when {
                    outputIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        val outputFormat = codec.outputFormat
                        sampleRate = outputFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                        channels = outputFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                    }
                    outputIndex >= 0 -> {
                        val buffer = codec.getOutputBuffer(outputIndex)
                        if (buffer != null && info.size > 0) {
                            val chunk = ByteArray(info.size)
                            buffer.position(info.offset)
                            buffer.get(chunk)
                            if (raw.size() < maxBytes) raw.write(chunk)
                        }
                        codec.releaseOutputBuffer(outputIndex, false)
                        if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) sawOutputEnd = true
                    }
                }
            }
            codec.stop()
            codec.release()
            val bytes = raw.toByteArray()
            val shorts = ShortArray(bytes.size / 2)
            ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(shorts)
            return PcmData(sampleRate, channels.coerceAtLeast(1), shorts)
        } finally {
            extractor.release()
        }
    }

    fun encodeAac(context: Context, pcm: PcmData): ByteArray {
        val outputFile = File(context.cacheDir, "audio-export.m4a")
        if (outputFile.exists()) outputFile.delete()
        val format = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, pcm.sampleRate, pcm.channels).apply {
            setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
            setInteger(MediaFormat.KEY_BIT_RATE, 128_000)
            setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 65536)
        }
        val codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
        codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        codec.start()
        val muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        val info = MediaCodec.BufferInfo()
        var trackIndex = -1
        var muxerStarted = false
        var sampleCursor = 0
        val bytes = ByteArray(pcm.samples.size * 2)
        ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().put(pcm.samples)
        var inputOffset = 0
        var eos = false
        while (!eos) {
            if (inputOffset < bytes.size) {
                val inputIndex = codec.dequeueInputBuffer(10_000)
                if (inputIndex >= 0) {
                    val buffer = codec.getInputBuffer(inputIndex)!!
                    buffer.clear()
                    val chunk = (bytes.size - inputOffset).coerceAtMost(buffer.remaining())
                    buffer.put(bytes, inputOffset, chunk)
                    val timeUs = sampleCursor * 1_000_000L / pcm.sampleRate
                    codec.queueInputBuffer(inputIndex, 0, chunk, timeUs, 0)
                    inputOffset += chunk
                    sampleCursor += chunk / 2 / pcm.channels
                }
            } else {
                val inputIndex = codec.dequeueInputBuffer(10_000)
                if (inputIndex >= 0) {
                    codec.queueInputBuffer(inputIndex, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                }
            }
            var outputIndex = codec.dequeueOutputBuffer(info, 10_000)
            while (outputIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                trackIndex = muxer.addTrack(codec.outputFormat)
                muxer.start()
                muxerStarted = true
                outputIndex = codec.dequeueOutputBuffer(info, 10_000)
            }
            if (outputIndex >= 0) {
                val buffer = codec.getOutputBuffer(outputIndex)
                if (buffer != null && info.size > 0 && muxerStarted && info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG == 0) {
                    buffer.position(info.offset)
                    buffer.limit(info.offset + info.size)
                    muxer.writeSampleData(trackIndex, buffer, info)
                }
                codec.releaseOutputBuffer(outputIndex, false)
                if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) eos = true
            } else if (outputIndex == MediaCodec.INFO_TRY_AGAIN_LATER && inputOffset >= bytes.size) {
                eos = true
            }
        }
        try {
            codec.stop()
            codec.release()
        } catch (_: Exception) {
        }
        if (muxerStarted) {
            try {
                muxer.stop()
            } catch (_: Exception) {
            }
        }
        muxer.release()
        val result = outputFile.readBytes()
        outputFile.delete()
        return result
    }

    fun metadata(context: Context, uri: Uri): List<Pair<String, String>> {
        val rows = mutableListOf<Pair<String, String>>()
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            fun add(key: Int, label: String) {
                retriever.extractMetadata(key)?.let { if (it.isNotBlank()) rows.add(label to it) }
            }
            add(MediaMetadataRetriever.METADATA_KEY_TITLE, "Title")
            add(MediaMetadataRetriever.METADATA_KEY_ARTIST, "Artist")
            add(MediaMetadataRetriever.METADATA_KEY_ALBUM, "Album")
            add(MediaMetadataRetriever.METADATA_KEY_ALBUMARTIST, "Album artist")
            add(MediaMetadataRetriever.METADATA_KEY_GENRE, "Genre")
            add(MediaMetadataRetriever.METADATA_KEY_YEAR, "Year")
            add(MediaMetadataRetriever.METADATA_KEY_MIMETYPE, "MIME type")
            add(MediaMetadataRetriever.METADATA_KEY_DURATION, "Duration (ms)")
            add(MediaMetadataRetriever.METADATA_KEY_BITRATE, "Bitrate (bps)")
            add(MediaMetadataRetriever.METADATA_KEY_CD_TRACK_NUMBER, "Track")
            add(MediaMetadataRetriever.METADATA_KEY_COMPOSER, "Composer")
        } catch (e: Exception) {
            rows.add("Error" to (e.message ?: "Could not read metadata"))
        } finally {
            retriever.release()
        }
        val extractor = MediaExtractor()
        try {
            extractor.setDataSource(context, uri, null)
            for (i in 0 until extractor.trackCount) {
                val format = extractor.getTrackFormat(i)
                val mime = format.getString(MediaFormat.KEY_MIME) ?: continue
                if (mime.startsWith("audio/")) {
                    rows.add("Audio codec" to mime)
                    if (format.containsKey(MediaFormat.KEY_SAMPLE_RATE)) rows.add("Sample rate" to format.getInteger(MediaFormat.KEY_SAMPLE_RATE).toString() + " Hz")
                    if (format.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) rows.add("Channels" to format.getInteger(MediaFormat.KEY_CHANNEL_COUNT).toString())
                    if (format.containsKey(MediaFormat.KEY_BIT_RATE)) rows.add("Track bitrate" to format.getInteger(MediaFormat.KEY_BIT_RATE).toString() + " bps")
                    break
                }
            }
        } catch (_: Exception) {
        } finally {
            extractor.release()
        }
        return rows
    }

    fun waveform(context: Context, pcm: PcmData, width: Int = 1400, height: Int = 400): ByteArray {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.parseColor("#0B0C10"))
        val frames = pcm.frameCount()
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#8B5CF6") }
        val centerLine = height / 2f
        val step = (frames.toFloat() / width).coerceAtLeast(1f)
        for (x in 0 until width) {
            val from = (x * step).toInt()
            val to = ((x + 1) * step).toInt().coerceAtMost(frames)
            var peak = 0
            for (frame in from until to) {
                var value = 0
                for (ch in 0 until pcm.channels) {
                    val sample = kotlin.math.abs(pcm.samples[frame * pcm.channels + ch].toInt())
                    if (sample > value) value = sample
                }
                if (value > peak) peak = value
            }
            val amplitude = (peak / 32768f) * (height / 2f)
            canvas.drawLine(x.toFloat(), centerLine - amplitude, x.toFloat(), centerLine + amplitude, paint)
        }
        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        bitmap.recycle()
        return out.toByteArray()
    }
}
