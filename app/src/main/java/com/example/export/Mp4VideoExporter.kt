package com.example.export

import android.Manifest
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.view.Surface
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.engine.AnimeAssetManager
import com.example.engine.AnimeStageRenderer
import com.example.engine.StageFrameState
import com.example.model.AnimeScene
import com.example.model.ExportConfig
import com.example.model.ExportState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.ceil

class Mp4VideoExporter(
    private val context: Context,
    private val assetManager: AnimeAssetManager
) {
    private data class Profile(val width: Int, val height: Int, val bitrate: Int)

    suspend fun export(
        episodeTitle: String,
        scenes: List<AnimeScene>,
        config: ExportConfig,
        onProgress: (currentFrame: Int, totalFrames: Int, message: String) -> Unit
    ): ExportState = withContext(Dispatchers.IO) {
        if (scenes.isEmpty()) {
            return@withContext ExportState.Error("Add or generate at least one scene before exporting.")
        }

        val fps = config.fps.coerceIn(15, 30)
        val totalDurationSec = scenes.sumOf { it.clampedDuration().toDouble() }.toFloat()
        val totalFrames = ceil(totalDurationSec * fps).toInt().coerceAtLeast(fps)
        val frameDurationUs = 1_000_000L / fps.toLong()

        val tempFile = File(context.cacheDir, "animescript_export_${System.currentTimeMillis()}.mp4")
        val renderer = AnimeStageRenderer(context)

        // Try requested profile, then gracefully fall back to smaller 16:9 (multiple-of-16) profiles on constrained encoders
        val profiles = listOf(
            Profile(config.resolution.width, config.resolution.height, config.resolution.bitrate),
            Profile(1024, 576, 2_500_000),
            Profile(768, 432, 1_500_000)
        ).distinctBy { it.width to it.height }

        var chosenProfile: Profile? = null
        var codec: MediaCodec? = null
        var inputSurface: Surface? = null
        var muxer: MediaMuxer? = null
        var muxerStarted = false

        try {
            var lastConfigureError: Throwable? = null
            for (profile in profiles) {
                runCatching {
                    val format = MediaFormat.createVideoFormat(
                        MediaFormat.MIMETYPE_VIDEO_AVC,
                        profile.width,
                        profile.height
                    ).apply {
                        setInteger(
                            MediaFormat.KEY_COLOR_FORMAT,
                            MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface
                        )
                        setInteger(MediaFormat.KEY_BIT_RATE, profile.bitrate)
                        setInteger(MediaFormat.KEY_FRAME_RATE, fps)
                        setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            setInteger(MediaFormat.KEY_MAX_B_FRAMES, 0)
                        }
                    }
                    val candidate = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
                    candidate.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
                    val surface = candidate.createInputSurface()
                    candidate.start()
                    codec = candidate
                    inputSurface = surface
                    chosenProfile = profile
                }.onFailure { err ->
                    lastConfigureError = err
                    runCatching { codec?.release() }
                    runCatching { inputSurface?.release() }
                    codec = null
                    inputSurface = null
                }
                if (codec != null) break
            }

            val activeCodec = codec ?: return@withContext ExportState.Error(
                "Could not initialize H.264 video encoder on this device (${lastConfigureError?.localizedMessage ?: "unsupported format"})."
            )
            val activeSurface = inputSurface ?: return@withContext ExportState.Error(
                "Could not create encoder input surface."
            )
            val profile = chosenProfile!!

            muxer = MediaMuxer(tempFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            var trackIndex = -1
            var emittedFrames = 0L
            val bufferInfo = MediaCodec.BufferInfo()

            fun drainEncoder(endOfStream: Boolean) {
                if (endOfStream) {
                    runCatching { activeCodec.signalEndOfInputStream() }
                }
                var emptyEosSpins = 0
                while (true) {
                    val timeoutUs = if (endOfStream) 10_000L else 0L
                    val outputIndex = activeCodec.dequeueOutputBuffer(bufferInfo, timeoutUs)
                    when {
                        outputIndex == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                            if (!endOfStream) break
                            emptyEosSpins++
                            if (emptyEosSpins > 150) break // ~1.5s safety guard
                        }
                        outputIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            if (!muxerStarted) {
                                trackIndex = muxer!!.addTrack(activeCodec.outputFormat)
                                muxer!!.start()
                                muxerStarted = true
                            }
                        }
                        outputIndex >= 0 -> {
                            val encodedData = activeCodec.getOutputBuffer(outputIndex)
                            if (encodedData != null) {
                                val isConfig = (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0
                                if (isConfig) {
                                    bufferInfo.size = 0
                                }
                                if (bufferInfo.size > 0 && muxerStarted && trackIndex >= 0) {
                                    encodedData.position(bufferInfo.offset)
                                    encodedData.limit(bufferInfo.offset + bufferInfo.size)
                                    bufferInfo.presentationTimeUs = emittedFrames * frameDurationUs
                                    emittedFrames++
                                    muxer!!.writeSampleData(trackIndex, encodedData, bufferInfo)
                                }
                            }
                            activeCodec.releaseOutputBuffer(outputIndex, false)
                            if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                                break
                            }
                        }
                    }
                }
            }

            onProgress(0, totalFrames, "Encoding ${profile.width}×${profile.height} @ ${fps}fps…")

            // Render every frame deterministically across the scene sequence
            var sceneIdx = 0
            var sceneStartSec = 0f
            for (frame in 0 until totalFrames) {
                coroutineContext.ensureActive()

                val globalSec = frame.toFloat() / fps.toFloat()
                while (sceneIdx < scenes.lastIndex &&
                    globalSec >= sceneStartSec + scenes[sceneIdx].clampedDuration()
                ) {
                    sceneStartSec += scenes[sceneIdx].clampedDuration()
                    sceneIdx++
                }
                val currentScene = scenes[sceneIdx]
                val sceneElapsed = (globalSec - sceneStartSec).coerceIn(0f, currentScene.clampedDuration())

                val canvas = activeSurface.lockCanvas(null)
                try {
                    renderer.drawFrame(
                        canvas = canvas,
                        width = profile.width.toFloat(),
                        height = profile.height.toFloat(),
                        state = StageFrameState(
                            scene = currentScene,
                            sceneElapsedSec = sceneElapsed,
                            globalElapsedSec = globalSec,
                            isPlaying = true,
                            showDialogueBanner = true,
                            showSceneBadge = true
                        ),
                        assetManager = assetManager
                    )
                } finally {
                    activeSurface.unlockCanvasAndPost(canvas)
                }

                drainEncoder(endOfStream = false)

                if (frame % 3 == 0 || frame == totalFrames - 1) {
                    val pct = (((frame + 1).toFloat() / totalFrames.toFloat()) * 100f).toInt()
                    onProgress(
                        frame + 1,
                        totalFrames,
                        "Rendering scene ${sceneIdx + 1}/${scenes.size} · frame ${frame + 1}/$totalFrames ($pct%)"
                    )
                }
            }

            onProgress(totalFrames, totalFrames, "Finalizing MP4 container…")
            drainEncoder(endOfStream = true)

            if (!muxerStarted || emittedFrames == 0L) {
                return@withContext ExportState.Error("Encoder produced zero video frames. Try switching to 576p Fast and exporting again.")
            }

            runCatching { muxer.stop() }
            runCatching { muxer.release() }
            muxer = null
            muxerStarted = false

            runCatching { activeCodec.stop() }
            runCatching { activeCodec.release() }
            codec = null
            runCatching { activeSurface.release() }
            inputSurface = null

            if (!tempFile.exists() || tempFile.length() == 0L) {
                return@withContext ExportState.Error("Exported MP4 file was empty.")
            }

            onProgress(totalFrames, totalFrames, "Saving to Movies/AnimeScript2D/…")
            publishToMovies(tempFile, episodeTitle)
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            ExportState.Error("Video export failed: ${t.localizedMessage ?: "unexpected encoding error"}.")
        } finally {
            runCatching { if (muxerStarted) muxer?.stop() }
            runCatching { muxer?.release() }
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { inputSurface?.release() }
            runCatching { tempFile.delete() }
        }
    }

    private fun publishToMovies(sourceFile: File, episodeTitle: String): ExportState {
        val safeTitle = episodeTitle.trim()
            .replace(Regex("[^a-zA-Z0-9_-]+"), "_")
            .trim('_')
            .take(36)
            .ifEmpty { "AnimeScript2D" }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val fileName = "${safeTitle}_${stamp}.mp4"
        val sizeBytes = sourceFile.length()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/$OUTPUT_SUBFOLDER")
                put(MediaStore.Video.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                ?: return ExportState.Error("Unable to create video entry in Movies/$OUTPUT_SUBFOLDER.")
            return try {
                resolver.openOutputStream(uri)?.use { out ->
                    FileInputStream(sourceFile).use { input -> input.copyTo(out) }
                } ?: throw IllegalStateException("Could not open MediaStore output stream.")
                val done = ContentValues().apply { put(MediaStore.Video.Media.IS_PENDING, 0) }
                resolver.update(uri, done, null, null)
                ExportState.Success(
                    uriString = uri.toString(),
                    displayName = fileName,
                    displayPath = "Movies/$OUTPUT_SUBFOLDER/$fileName",
                    fileSizeBytes = sizeBytes
                )
            } catch (t: Throwable) {
                runCatching { resolver.delete(uri, null, null) }
                ExportState.Error("Failed saving video to Movies/$OUTPUT_SUBFOLDER: ${t.localizedMessage ?: "I/O error"}.")
            }
        } else {
            val hasLegacyWrite = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.WRITE_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED

            val targetDir = if (hasLegacyWrite) {
                @Suppress("DEPRECATION")
                File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES), OUTPUT_SUBFOLDER)
            } else {
                File(context.getExternalFilesDir(Environment.DIRECTORY_MOVIES), OUTPUT_SUBFOLDER)
            }
            if (!targetDir.exists()) targetDir.mkdirs()
            val outFile = File(targetDir, fileName)
            FileInputStream(sourceFile).use { input ->
                FileOutputStream(outFile).use { output -> input.copyTo(output) }
            }
            MediaScannerConnection.scanFile(context, arrayOf(outFile.absolutePath), arrayOf("video/mp4"), null)
            val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outFile
            )
            val displayPath = if (hasLegacyWrite) {
                "Movies/$OUTPUT_SUBFOLDER/$fileName"
            } else {
                "App Movies/$OUTPUT_SUBFOLDER/$fileName"
            }
            return ExportState.Success(
                uriString = contentUri.toString(),
                displayName = fileName,
                displayPath = displayPath,
                fileSizeBytes = outFile.length()
            )
        }
    }

    companion object {
        const val OUTPUT_SUBFOLDER = "AnimeScript2D"

        fun createOpenVideoIntent(uriString: String): Intent {
            val uri = Uri.parse(uriString)
            return Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "video/mp4")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }

        fun createShareVideoIntent(uriString: String, title: String): Intent {
            val uri = Uri.parse(uriString)
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "video/mp4"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, title)
                putExtra(Intent.EXTRA_TEXT, "Created with AnimeScript 2D: $title")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            return Intent.createChooser(send, "Share Anime Video")
        }
    }
}
