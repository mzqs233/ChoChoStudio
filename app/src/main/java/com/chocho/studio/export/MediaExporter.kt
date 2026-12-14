package com.chocho.studio.export

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.chocho.studio.audio.AnimaleseEngine
import com.chocho.studio.audio.TimingEngine
import com.chocho.studio.model.AnimConfig
import com.chocho.studio.model.BubbleItem
import com.chocho.studio.model.CanvasAspect
import com.chocho.studio.model.ExportRootDir
import com.chocho.studio.model.CanvasBackdropPreset
import com.chocho.studio.model.PhotoFilter
import com.chocho.studio.model.SoundConfig
import com.chocho.studio.model.VideoQuality
import com.chocho.studio.render.BubbleRenderer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

data class ExportResult(
    val displayName: String,
    val shareUri: Uri,
    val mimeType: String,
    val savedLocation: String
)

object MediaExporter {

    private fun sanitizeFolder(raw: String): String {
        val cleaned = raw.trim().replace(Regex("[^a-zA-Z0-9_/\\u4e00-\\u9fa5-]"), "").trim('/')
        return cleaned.ifEmpty { "ChoChoStudio" }
    }

    private fun timestamp(): String =
        SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())

    private fun exportsDir(context: Context): File =
        File(context.cacheDir, "exports").apply { mkdirs() }

    private fun shareUriFor(context: Context, file: File): Uri =
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)

    suspend fun exportPng(
        context: Context,
        aspect: CanvasAspect,
        photo: Bitmap?,
        photoFilter: PhotoFilter,
        backdropPreset: CanvasBackdropPreset,
        bubbles: List<BubbleItem>,
        sound: SoundConfig,
        anim: AnimConfig,
        exportRootDir: ExportRootDir = ExportRootDir.AUTO,
        exportFolder: String = "ChoChoStudio",
        exportTreeUri: String? = null,
        exportTreeLabel: String? = null
    ): ExportResult = withContext(Dispatchers.IO) {
        val folder = sanitizeFolder(exportFolder)
        val bmp = Bitmap.createBitmap(aspect.width, aspect.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        BubbleRenderer.renderScene(
            canvas = canvas,
            aspect = aspect,
            photo = photo,
            photoFilter = photoFilter,
            backdropPreset = backdropPreset,
            bubbles = bubbles,
            sound = sound,
            anim = anim,
            timeSec = null
        )

        val name = "ChoCho_${timestamp()}.png"
        val cacheFile = File(exportsDir(context), name)
        FileOutputStream(cacheFile).use { out ->
            bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        bmp.recycle()

        val savedLoc = persistExportFile(
            context = context,
            sourceFile = cacheFile,
            displayName = name,
            mimeType = "image/png",
            defaultCollection = MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            defaultDir = Environment.DIRECTORY_PICTURES,
            defaultLabel = "相册",
            exportRootDir = exportRootDir,
            folder = folder,
            exportTreeUri = exportTreeUri,
            exportTreeLabel = exportTreeLabel
        )

        ExportResult(
            displayName = name,
            shareUri = shareUriFor(context, cacheFile),
            mimeType = "image/png",
            savedLocation = savedLoc
        )
    }

    suspend fun exportWav(
        context: Context,
        audioEngine: AnimaleseEngine,
        bubbles: List<BubbleItem>,
        sound: SoundConfig,
        anim: AnimConfig,
        exportRootDir: ExportRootDir = ExportRootDir.AUTO,
        exportFolder: String = "ChoChoStudio",
        exportTreeUri: String? = null,
        exportTreeLabel: String? = null
    ): ExportResult = withContext(Dispatchers.IO) {
        val folder = sanitizeFolder(exportFolder)
        val pcm = audioEngine.renderPcm(bubbles, sound, anim, 44100)
        val wavBytes = audioEngine.encodeWav(pcm, 44100)
        val name = "ChoCho_Voice_${timestamp()}.wav"
        val cacheFile = File(exportsDir(context), name)
        cacheFile.writeBytes(wavBytes)

        val savedLoc = persistExportFile(
            context = context,
            sourceFile = cacheFile,
            displayName = name,
            mimeType = "audio/wav",
            defaultCollection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            defaultDir = Environment.DIRECTORY_MUSIC,
            defaultLabel = "音乐",
            exportRootDir = exportRootDir,
            folder = folder,
            exportTreeUri = exportTreeUri,
            exportTreeLabel = exportTreeLabel
        )

        ExportResult(
            displayName = name,
            shareUri = shareUriFor(context, cacheFile),
            mimeType = "audio/wav",
            savedLocation = savedLoc
        )
    }

    /**
     * Hardware-accelerated H.264 + AAC MP4 export with synchronized voice & bubble animations.
     */
    suspend fun exportMp4(
        context: Context,
        audioEngine: AnimaleseEngine,
        aspect: CanvasAspect,
        photo: Bitmap?,
        photoFilter: PhotoFilter,
        backdropPreset: CanvasBackdropPreset,
        bubbles: List<BubbleItem>,
        sound: SoundConfig,
        anim: AnimConfig,
        exportRootDir: ExportRootDir = ExportRootDir.AUTO,
        exportFolder: String = "ChoChoStudio",
        exportTreeUri: String? = null,
        exportTreeLabel: String? = null,
        videoQuality: VideoQuality = VideoQuality.FHD_1080,
        videoFps: Int = 30,
        onProgress: (Float) -> Unit
    ): ExportResult = withContext(Dispatchers.IO) {
        val folder = sanitizeFolder(exportFolder)
        onProgress(0.05f)
        val sampleRate = 44100
        val pcmFloat = audioEngine.renderPcm(bubbles, sound, anim, sampleRate)
        val pcmShorts = audioEngine.pcmToInt16(pcmFloat)
        val totalSec = TimingEngine.totalDuration(bubbles, sound, anim).coerceAtLeast(0.8f)

        // Ensure even video dimensions capped cleanly at 720p-1080p for universal hardware encoder compatibility
        val cap = videoQuality.maxDim.toFloat()
        val scaleDown = if (max(aspect.width, aspect.height) > cap) cap / max(aspect.width, aspect.height) else 1f
        val videoW = ((aspect.width * scaleDown).toInt() / 16) * 16
        val videoH = ((aspect.height * scaleDown).toInt() / 16) * 16
        val fps = videoFps.coerceIn(24, 60)
        val totalFrames = max(1, ceil(totalSec * fps).toInt())

        val name = "ChoCho_Video_${timestamp()}.mp4"
        val outFile = File(exportsDir(context), name)
        if (outFile.exists()) outFile.delete()

        val muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)

        // 1. Setup Video Encoder (H.264 via Surface)
        val videoFormat = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, videoW, videoH).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
            setInteger(MediaFormat.KEY_BIT_RATE, videoQuality.bitRate)
            setInteger(MediaFormat.KEY_FRAME_RATE, fps)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
        }
        val videoEncoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
        videoEncoder.configure(videoFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        val inputSurface = videoEncoder.createInputSurface()
        videoEncoder.start()

        // 2. Setup Audio Encoder (AAC LC)
        val includeAudio = sound.enabled && pcmShorts.isNotEmpty()
        var audioEncoder: MediaCodec? = null
        if (includeAudio) {
            val audioFormat = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, sampleRate, 1).apply {
                setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
                setInteger(MediaFormat.KEY_BIT_RATE, 128_000)
                setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16384)
            }
            audioEncoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC).apply {
                configure(audioFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
                start()
            }
        }

        // First buffer video/audio packets until both tracks report output formats, then start muxer
        val pendingVideo = mutableListOf<Pair<ByteArray, MediaCodec.BufferInfo>>()
        val pendingAudio = mutableListOf<Pair<ByteArray, MediaCodec.BufferInfo>>()
        var videoTrackIdx = -1
        var audioTrackIdx = -1
        var muxerStarted = false

        fun tryStartMuxer() {
            if (muxerStarted) return
            val ready = videoTrackIdx >= 0 && (!includeAudio || audioTrackIdx >= 0)
            if (ready) {
                muxer.start()
                muxerStarted = true
                for ((bytes, info) in pendingVideo) {
                    muxer.writeSampleData(videoTrackIdx, ByteBuffer.wrap(bytes), info)
                }
                pendingVideo.clear()
                for ((bytes, info) in pendingAudio) {
                    muxer.writeSampleData(audioTrackIdx, ByteBuffer.wrap(bytes), info)
                }
                pendingAudio.clear()
            }
        }

        val vInfo = MediaCodec.BufferInfo()
        val aInfo = MediaCodec.BufferInfo()

        fun drainVideo(eos: Boolean) {
            if (eos) videoEncoder.signalEndOfInputStream()
            while (true) {
                val outIdx = videoEncoder.dequeueOutputBuffer(vInfo, if (eos) 10_000 else 0)
                when {
                    outIdx == MediaCodec.INFO_TRY_AGAIN_LATER -> if (!eos) break
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        videoTrackIdx = muxer.addTrack(videoEncoder.outputFormat)
                        tryStartMuxer()
                    }
                    outIdx >= 0 -> {
                        val buf = videoEncoder.getOutputBuffer(outIdx)
                        if (buf != null && vInfo.size > 0 && (vInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0) {
                            buf.position(vInfo.offset)
                            buf.limit(vInfo.offset + vInfo.size)
                            if (muxerStarted) {
                                muxer.writeSampleData(videoTrackIdx, buf, vInfo)
                            } else {
                                val copy = ByteArray(vInfo.size)
                                buf.get(copy)
                                val ci = MediaCodec.BufferInfo().apply {
                                    set(0, vInfo.size, vInfo.presentationTimeUs, vInfo.flags)
                                }
                                pendingVideo.add(copy to ci)
                            }
                        }
                        videoEncoder.releaseOutputBuffer(outIdx, false)
                        if ((vInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break
                    }
                }
            }
        }

        fun drainAudio(enc: MediaCodec, eos: Boolean) {
            while (true) {
                val outIdx = enc.dequeueOutputBuffer(aInfo, if (eos) 10_000 else 0)
                when {
                    outIdx == MediaCodec.INFO_TRY_AGAIN_LATER -> if (!eos) break
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        audioTrackIdx = muxer.addTrack(enc.outputFormat)
                        tryStartMuxer()
                    }
                    outIdx >= 0 -> {
                        val buf = enc.getOutputBuffer(outIdx)
                        if (buf != null && aInfo.size > 0 && (aInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0) {
                            buf.position(aInfo.offset)
                            buf.limit(aInfo.offset + aInfo.size)
                            if (muxerStarted) {
                                muxer.writeSampleData(audioTrackIdx, buf, aInfo)
                            } else {
                                val copy = ByteArray(aInfo.size)
                                buf.get(copy)
                                val ci = MediaCodec.BufferInfo().apply {
                                    set(0, aInfo.size, aInfo.presentationTimeUs, aInfo.flags)
                                }
                                pendingAudio.add(copy to ci)
                            }
                        }
                        enc.releaseOutputBuffer(outIdx, false)
                        if ((aInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break
                    }
                }
            }
        }

        try {
            // Encode all audio samples first (fast, ~30ms) so audioTrackIdx is ready immediately
            if (audioEncoder != null) {
                var sampleCursor = 0
                val chunkSamples = 1024
                while (sampleCursor < pcmShorts.size) {
                    val inIdx = audioEncoder.dequeueInputBuffer(10_000)
                    if (inIdx >= 0) {
                        val inBuf = audioEncoder.getInputBuffer(inIdx)!!
                        inBuf.clear()
                        val count = min(chunkSamples, pcmShorts.size - sampleCursor)
                        val bytes = ByteArray(count * 2)
                        val bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
                        for (k in 0 until count) bb.putShort(pcmShorts[sampleCursor + k])
                        inBuf.put(bytes)
                        val ptsUs = (sampleCursor.toLong() * 1_000_000L) / sampleRate
                        audioEncoder.queueInputBuffer(inIdx, 0, bytes.size, ptsUs, 0)
                        sampleCursor += count
                    }
                    drainAudio(audioEncoder, false)
                }
                val eosIdx = audioEncoder.dequeueInputBuffer(10_000)
                if (eosIdx >= 0) {
                    val ptsUs = (pcmShorts.size.toLong() * 1_000_000L) / sampleRate
                    audioEncoder.queueInputBuffer(eosIdx, 0, 0, ptsUs, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                }
                drainAudio(audioEncoder, true)
            }

            onProgress(0.15f)

            // Render and encode every video frame
            val sx = videoW.toFloat() / aspect.width.toFloat()
            val sy = videoH.toFloat() / aspect.height.toFloat()
            for (frame in 0 until totalFrames) {
                val tSec = frame.toFloat() / fps.toFloat()
                val surfaceCanvas = inputSurface.lockCanvas(null)
                try {
                    surfaceCanvas.save()
                    surfaceCanvas.scale(sx, sy)
                    BubbleRenderer.renderScene(
                        canvas = surfaceCanvas,
                        aspect = aspect,
                        photo = photo,
                        photoFilter = photoFilter,
                        backdropPreset = backdropPreset,
                        bubbles = bubbles,
                        sound = sound,
                        anim = anim,
                        timeSec = tSec
                    )
                    surfaceCanvas.restore()
                } finally {
                    inputSurface.unlockCanvasAndPost(surfaceCanvas)
                }
                drainVideo(false)
                if (frame % 3 == 0 || frame == totalFrames - 1) {
                    onProgress(0.15f + 0.80f * (frame.toFloat() / totalFrames))
                }
            }
            drainVideo(true)
        } finally {
            try { videoEncoder.stop() } catch (_: Exception) {}
            try { videoEncoder.release() } catch (_: Exception) {}
            try { inputSurface.release() } catch (_: Exception) {}
            try { audioEncoder?.stop() } catch (_: Exception) {}
            try { audioEncoder?.release() } catch (_: Exception) {}
            if (muxerStarted) {
                try { muxer.stop() } catch (_: Exception) {}
            }
            try { muxer.release() } catch (_: Exception) {}
        }

        val savedLoc = persistExportFile(
            context = context,
            sourceFile = outFile,
            displayName = name,
            mimeType = "video/mp4",
            defaultCollection = MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
            defaultDir = Environment.DIRECTORY_MOVIES,
            defaultLabel = "视频",
            exportRootDir = exportRootDir,
            folder = folder,
            exportTreeUri = exportTreeUri,
            exportTreeLabel = exportTreeLabel
        )
        onProgress(1f)

        ExportResult(
            displayName = name,
            shareUri = shareUriFor(context, outFile),
            mimeType = "video/mp4",
            savedLocation = savedLoc
        )
    }

    private fun persistExportFile(
        context: Context,
        sourceFile: File,
        displayName: String,
        mimeType: String,
        defaultCollection: Uri,
        defaultDir: String,
        defaultLabel: String,
        exportRootDir: ExportRootDir,
        folder: String,
        exportTreeUri: String?,
        exportTreeLabel: String?
    ): String {
        // 1. If user chose a custom system folder via SAF (OpenDocumentTree), write directly there!
        if (!exportTreeUri.isNullOrBlank()) {
            val savedSaf = saveToSafTree(context, Uri.parse(exportTreeUri), sourceFile, displayName, mimeType)
            if (savedSaf) {
                return exportTreeLabel?.takeIf { it.isNotBlank() } ?: "自定义系统目录"
            }
        }

        // 2. Otherwise use Built-in Directory Picker selection via MediaStore
        val (collection, baseDir, labelPrefix) = when (exportRootDir) {
            ExportRootDir.AUTO -> Triple(defaultCollection, defaultDir, defaultLabel)
            ExportRootDir.PICTURES -> Triple(
                if (mimeType.startsWith("image/")) MediaStore.Images.Media.EXTERNAL_CONTENT_URI else MediaStore.Files.getContentUri("external"),
                Environment.DIRECTORY_PICTURES,
                "Pictures"
            )
            ExportRootDir.DCIM -> Triple(
                if (mimeType.startsWith("image/")) MediaStore.Images.Media.EXTERNAL_CONTENT_URI else MediaStore.Files.getContentUri("external"),
                Environment.DIRECTORY_DCIM,
                "DCIM"
            )
            ExportRootDir.MOVIES -> Triple(
                if (mimeType.startsWith("video/")) MediaStore.Video.Media.EXTERNAL_CONTENT_URI else MediaStore.Files.getContentUri("external"),
                Environment.DIRECTORY_MOVIES,
                "Movies"
            )
            ExportRootDir.MUSIC -> Triple(
                if (mimeType.startsWith("audio/")) MediaStore.Audio.Media.EXTERNAL_CONTENT_URI else MediaStore.Files.getContentUri("external"),
                Environment.DIRECTORY_MUSIC,
                "Music"
            )
            ExportRootDir.DOWNLOADS -> Triple(
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) MediaStore.Downloads.EXTERNAL_CONTENT_URI else MediaStore.Files.getContentUri("external"),
                Environment.DIRECTORY_DOWNLOADS,
                "Download"
            )
            ExportRootDir.DOCUMENTS -> Triple(
                MediaStore.Files.getContentUri("external"),
                Environment.DIRECTORY_DOCUMENTS,
                "Documents"
            )
        }

        val relPath = if (folder.isNotEmpty()) "$baseDir/$folder" else baseDir
        saveToMediaStore(
            context = context,
            sourceFile = sourceFile,
            displayName = displayName,
            mimeType = mimeType,
            collection = collection,
            relativePath = relPath
        )
        return "$labelPrefix / $folder"
    }

    private fun saveToSafTree(
        context: Context,
        treeUri: Uri,
        sourceFile: File,
        displayName: String,
        mimeType: String
    ): Boolean {
        return try {
            val resolver = context.contentResolver
            val docId = DocumentsContract.getTreeDocumentId(treeUri)
            val parentDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
            val createdUri = DocumentsContract.createDocument(resolver, parentDocUri, mimeType, displayName)
                ?: return false
            resolver.openOutputStream(createdUri)?.use { out ->
                sourceFile.inputStream().use { input -> input.copyTo(out) }
            } ?: return false
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun saveToMediaStore(
        context: Context,
        sourceFile: File,
        displayName: String,
        mimeType: String,
        collection: Uri,
        relativePath: String
    ) {
        try {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
                put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.MediaColumns.RELATIVE_PATH, relativePath)
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }
            }
            val uri = resolver.insert(collection, values) ?: return
            resolver.openOutputStream(uri)?.use { out ->
                sourceFile.inputStream().use { input -> input.copyTo(out) }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.MediaColumns.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
        } catch (_: Exception) {
            // Fallback: cacheFile + FileProvider ShareSheet always works even on restricted storage
        }
    }
}
