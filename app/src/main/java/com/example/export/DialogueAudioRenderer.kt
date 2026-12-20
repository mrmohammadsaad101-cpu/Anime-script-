package com.example.export

import android.content.Context
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.example.engine.AnimeAssetManager
import com.example.model.AnimeScene
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.DataOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.nio.ByteBuffer
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.ceil
import kotlin.math.min

/** Synthesizes dialogue to an AAC-only MP4 track for muxing alongside the rendered video. */
internal class DialogueAudioRenderer(private val context: Context) : TextToSpeech.OnInitListener {
    private data class Clip(val text: String, val pitch: Float, val rate: Float, val startSec: Float)
    private data class PcmWave(val sampleRate: Int, val channels: Int, val samples: ShortArray)

    private val initialized = CompletableDeferred<Int>()
    private var engine: TextToSpeech? = null

    override fun onInit(status: Int) {
        if (!initialized.isCompleted) initialized.complete(status)
    }

    suspend fun renderToAacMp4(
        scenes: List<AnimeScene>,
        assetManager: AnimeAssetManager,
        outputMp4: File,
        totalDurationSec: Float,
        onProgress: (String) -> Unit
    ): File = withContext(Dispatchers.IO) {
        val sampleCountLong = (totalDurationSec.coerceAtLeast(0f) * OUTPUT_SAMPLE_RATE).toLong()
        require(totalDurationSec <= MAX_AUDIO_DURATION_SEC) {
            "Dialogue audio is limited to ${MAX_AUDIO_DURATION_SEC / 60} minutes per export. Disable audio or export shorter sections."
        }
        require(sampleCountLong in 1..Int.MAX_VALUE.toLong()) { "Audio duration is outside supported bounds." }
        val mix = ShortArray(sampleCountLong.toInt())
        val scratch = File(context.cacheDir, "anime_audio_${System.currentTimeMillis()}").apply { mkdirs() }
        val wavOutput = File(scratch, "dialogue_mix.wav")
        try {
            engine = TextToSpeech(context.applicationContext, this@DialogueAudioRenderer)
            val status = withTimeout(25_000L) { initialized.await() }
            require(status == TextToSpeech.SUCCESS) { "No working Android speech engine is available." }
            val tts = engine ?: throw IllegalStateException("Speech engine was not initialized.")
            val languageResult = runCatching { tts.setLanguage(Locale.getDefault()) }.getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
            require(languageResult != TextToSpeech.LANG_MISSING_DATA && languageResult != TextToSpeech.LANG_NOT_SUPPORTED) {
                "The installed speech engine has no voice data for the device language. Install a voice or turn off dialogue audio."
            }

            val clips = mutableListOf<Clip>()
            var sceneStart = 0f
            scenes.forEach { scene ->
                val dialogue = scene.characters.filter { it.dialogueLine.isNotBlank() }
                dialogue.forEachIndexed { index, character ->
                    val definition = assetManager.getCharacterDefinition(character.characterId)
                    val spacing = scene.clampedDuration() / dialogue.size.coerceAtLeast(1)
                    clips += Clip(
                        text = character.dialogueLine.trim(),
                        pitch = definition.voicePitch,
                        rate = definition.voiceRate,
                        startSec = sceneStart + index * spacing
                    )
                }
                sceneStart += scene.clampedDuration()
            }
            require(clips.isNotEmpty()) { "There are no dialogue lines to synthesize." }

            clips.forEachIndexed { index, clip ->
                coroutineContext.ensureActive()
                onProgress("Synthesizing dialogue ${index + 1}/${clips.size}…")
                val clipFile = File(scratch, "line_$index.wav")
                tts.setPitch(clip.pitch.coerceIn(0.6f, 1.6f))
                tts.setSpeechRate(clip.rate.coerceIn(0.6f, 1.5f))
                synthesizeToFile(tts, clip.text, clipFile, "anime_export_$index")
                val pcm = readPcmWave(clipFile)
                mixPcm(mix, pcm, (clip.startSec * OUTPUT_SAMPLE_RATE).toInt().coerceAtLeast(0))
                clipFile.delete()
            }

            writePcmWave(wavOutput, mix)
            onProgress("Encoding synthesized dialogue to AAC…")
            encodeWaveToAacMp4(wavOutput, outputMp4)
            outputMp4
        } finally {
            runCatching { engine?.stop() }
            runCatching { engine?.shutdown() }
            engine = null
            scratch.listFiles()?.forEach { runCatching { it.delete() } }
            scratch.delete()
        }
    }

    private suspend fun synthesizeToFile(tts: TextToSpeech, text: String, file: File, utteranceId: String) =
        suspendCancellableCoroutine<Unit> { continuation ->
            tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(id: String) = Unit

                override fun onDone(id: String) {
                    if (id == utteranceId && continuation.isActive) {
                        if (file.exists() && file.length() > WAV_HEADER_BYTES) continuation.resume(Unit)
                        else continuation.resumeWithException(IOException("Speech engine produced an empty audio clip."))
                    }
                }

                override fun onError(id: String) {
                    if (id == utteranceId && continuation.isActive) {
                        continuation.resumeWithException(IOException("Speech synthesis failed."))
                    }
                }

                override fun onError(id: String, errorCode: Int) {
                    if (id == utteranceId && continuation.isActive) {
                        continuation.resumeWithException(IOException("Speech synthesis failed (engine error $errorCode)."))
                    }
                }
            })
            continuation.invokeOnCancellation {
                runCatching { tts.stop() }
                runCatching { file.delete() }
            }
            val result = runCatching { tts.synthesizeToFile(text, Bundle(), file, utteranceId) }
                .getOrElse { error ->
                    if (continuation.isActive) continuation.resumeWithException(error)
                    TextToSpeech.ERROR
                }
            if (result != TextToSpeech.SUCCESS && continuation.isActive) {
                continuation.resumeWithException(IOException("Speech engine rejected the dialogue line."))
            }
        }

    private fun readPcmWave(file: File): PcmWave {
        val bytes = FileInputStream(file).use { it.readBytes() }
        if (bytes.size < WAV_HEADER_BYTES || ascii(bytes, 0, 4) != "RIFF" || ascii(bytes, 8, 4) != "WAVE") {
            throw IOException("Speech engine did not create a readable WAV file.")
        }
        var sampleRate = 0
        var channels = 0
        var bitsPerSample = 0
        var audioFormat = 0
        var dataOffset = -1
        var dataLength = 0
        var offset = 12
        while (offset + 8 <= bytes.size) {
            val chunkId = ascii(bytes, offset, 4)
            val chunkSize = uint32le(bytes, offset + 4).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
            val chunkStart = offset + 8
            if (chunkStart + chunkSize > bytes.size) break
            when (chunkId) {
                "fmt " -> if (chunkSize >= 16) {
                    audioFormat = uint16le(bytes, chunkStart)
                    channels = uint16le(bytes, chunkStart + 2)
                    sampleRate = uint32le(bytes, chunkStart + 4).toInt()
                    bitsPerSample = uint16le(bytes, chunkStart + 14)
                }
                "data" -> {
                    dataOffset = chunkStart
                    dataLength = chunkSize
                }
            }
            offset = chunkStart + chunkSize + (chunkSize and 1)
        }
        if (audioFormat != 1 || channels !in 1..2 || sampleRate !in 8_000..96_000 || bitsPerSample != 16 || dataOffset < 0) {
            throw IOException("Speech engine returned unsupported audio. Expected 16-bit PCM WAV.")
        }
        val frameCount = dataLength / (channels * 2)
        val samples = ShortArray(frameCount)
        var inputOffset = dataOffset
        for (frame in 0 until frameCount) {
            val left = uint16le(bytes, inputOffset).toShort()
            val sample = if (channels == 1) left.toInt() else {
                val right = uint16le(bytes, inputOffset + 2).toShort().toInt()
                (left.toInt() + right) / 2
            }
            samples[frame] = sample.toShort()
            inputOffset += channels * 2
        }
        return PcmWave(sampleRate, 1, samples)
    }

    private fun mixPcm(target: ShortArray, source: PcmWave, startIndex: Int) {
        if (source.samples.isEmpty() || startIndex >= target.size) return
        val outputFrames = min(
            target.size - startIndex,
            ceil(source.samples.size.toDouble() * OUTPUT_SAMPLE_RATE / source.sampleRate).toInt()
        )
        for (index in 0 until outputFrames) {
            val sourceIndex = index.toDouble() * source.sampleRate / OUTPUT_SAMPLE_RATE
            val low = sourceIndex.toInt().coerceIn(0, source.samples.lastIndex)
            val high = (low + 1).coerceAtMost(source.samples.lastIndex)
            val fraction = (sourceIndex - low).toFloat()
            val value = (source.samples[low] * (1f - fraction) + source.samples[high] * fraction) * 0.72f
            target[startIndex + index] = (target[startIndex + index].toInt() + value.toInt()).coerceIn(-32768, 32767).toShort()
        }
    }

    private fun writePcmWave(file: File, samples: ShortArray) {
        val dataBytes = samples.size * 2
        DataOutputStream(BufferedOutputStream(FileOutputStream(file))).use { out ->
            out.writeBytes("RIFF")
            writeIntLe(out, 36 + dataBytes)
            out.writeBytes("WAVE")
            out.writeBytes("fmt ")
            writeIntLe(out, 16)
            writeShortLe(out, 1)
            writeShortLe(out, 1)
            writeIntLe(out, OUTPUT_SAMPLE_RATE)
            writeIntLe(out, OUTPUT_SAMPLE_RATE * 2)
            writeShortLe(out, 2)
            writeShortLe(out, 16)
            out.writeBytes("data")
            writeIntLe(out, dataBytes)
            val buffer = ByteArray(8192)
            var cursor = 0
            while (cursor < samples.size) {
                val count = min(samples.size - cursor, buffer.size / 2)
                for (i in 0 until count) {
                    val value = samples[cursor + i].toInt()
                    buffer[i * 2] = (value and 0xFF).toByte()
                    buffer[i * 2 + 1] = ((value ushr 8) and 0xFF).toByte()
                }
                out.write(buffer, 0, count * 2)
                cursor += count
            }
        }
    }

    private fun encodeWaveToAacMp4(wavFile: File, outputFile: File) {
        var codec: MediaCodec? = null
        var muxer: MediaMuxer? = null
        var muxerStarted = false
        var audioTrack = -1
        var writtenSamples = 0
        val bufferInfo = MediaCodec.BufferInfo()
        try {
            val format = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, OUTPUT_SAMPLE_RATE, 1).apply {
                setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
                setInteger(MediaFormat.KEY_BIT_RATE, 64_000)
                setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16_384)
            }
            codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
            codec!!.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            codec!!.start()
            muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)

            fun drain(endOfStream: Boolean) {
                var eosSpins = 0
                while (true) {
                    val index = codec!!.dequeueOutputBuffer(bufferInfo, if (endOfStream) 10_000 else 0)
                    when {
                        index == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                            if (!endOfStream) return
                            if (++eosSpins > 200) throw IOException("Timed out while finalizing AAC dialogue audio.")
                        }
                        index == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            if (muxerStarted) throw IllegalStateException("Audio encoder changed format after muxer start.")
                            audioTrack = muxer!!.addTrack(codec!!.outputFormat)
                            muxer!!.start()
                            muxerStarted = true
                        }
                        index >= 0 -> {
                            val encoded = codec!!.getOutputBuffer(index)
                            if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0) bufferInfo.size = 0
                            if (encoded != null && bufferInfo.size > 0 && muxerStarted && audioTrack >= 0) {
                                encoded.position(bufferInfo.offset)
                                encoded.limit(bufferInfo.offset + bufferInfo.size)
                                muxer!!.writeSampleData(audioTrack, encoded, bufferInfo)
                                writtenSamples++
                            }
                            val reachedEos = (bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0
                            codec!!.releaseOutputBuffer(index, false)
                            if (reachedEos) return
                        }
                    }
                }
            }

            FileInputStream(wavFile).use { stream ->
                var remainingHeader = WAV_HEADER_BYTES
                while (remainingHeader > 0) {
                    val skipped = stream.skip(remainingHeader.toLong()).toInt()
                    if (skipped <= 0) throw IOException("Could not read mixed dialogue WAV header.")
                    remainingHeader -= skipped
                }
                var presentationTimeUs = 0L
                var inputEos = false
                val pcmChunk = ByteArray(16_384)
                while (!inputEos) {
                    val inputIndex = codec!!.dequeueInputBuffer(10_000)
                    if (inputIndex >= 0) {
                        val inputBuffer = codec!!.getInputBuffer(inputIndex)
                            ?: throw IOException("AAC encoder returned no input buffer.")
                        inputBuffer.clear()
                        val limit = min(inputBuffer.remaining(), pcmChunk.size)
                        val bytesRead = stream.read(pcmChunk, 0, limit)
                        if (bytesRead <= 0) {
                            codec!!.queueInputBuffer(inputIndex, 0, 0, presentationTimeUs, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputEos = true
                        } else {
                            val alignedBytes = bytesRead - (bytesRead % 2)
                            inputBuffer.put(pcmChunk, 0, alignedBytes)
                            codec!!.queueInputBuffer(inputIndex, 0, alignedBytes, presentationTimeUs, 0)
                            presentationTimeUs += (alignedBytes / 2L) * 1_000_000L / OUTPUT_SAMPLE_RATE
                        }
                    }
                    drain(endOfStream = false)
                }
            }
            drain(endOfStream = true)
            if (!muxerStarted || writtenSamples == 0) throw IOException("AAC encoder produced no audio samples.")
            muxer!!.stop()
            muxerStarted = false
        } finally {
            runCatching { if (muxerStarted) muxer?.stop() }
            runCatching { muxer?.release() }
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
        }
    }

    private fun ascii(bytes: ByteArray, offset: Int, length: Int) =
        String(bytes, offset, length, Charsets.US_ASCII)

    private fun uint16le(bytes: ByteArray, offset: Int): Int =
        (bytes[offset].toInt() and 0xFF) or ((bytes[offset + 1].toInt() and 0xFF) shl 8)

    private fun uint32le(bytes: ByteArray, offset: Int): Long =
        (bytes[offset].toLong() and 0xFF) or
            ((bytes[offset + 1].toLong() and 0xFF) shl 8) or
            ((bytes[offset + 2].toLong() and 0xFF) shl 16) or
            ((bytes[offset + 3].toLong() and 0xFF) shl 24)

    private fun writeShortLe(out: DataOutputStream, value: Int) {
        out.writeByte(value and 0xFF)
        out.writeByte((value ushr 8) and 0xFF)
    }

    private fun writeIntLe(out: DataOutputStream, value: Int) {
        out.writeByte(value and 0xFF)
        out.writeByte((value ushr 8) and 0xFF)
        out.writeByte((value ushr 16) and 0xFF)
        out.writeByte((value ushr 24) and 0xFF)
    }

    companion object {
        private const val OUTPUT_SAMPLE_RATE = 24_000
        private const val WAV_HEADER_BYTES = 44
        private const val MAX_AUDIO_DURATION_SEC = 10 * 60f
    }
}
