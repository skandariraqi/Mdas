package com.example.media

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.util.Base64
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

data class ImportedFileInfo(
    val fileName: String,
    val localPath: String,
    val mimeType: String,
    val fileType: String,
    val fileSizeBytes: Long
)

data class RecordedFileResult(
    val filePath: String,
    val durationSeconds: Long,
    val fileSizeBytes: Long
)

/**
 * Manages Android communication audio routing (MODE_IN_COMMUNICATION),
 * AudioFocus, and Speakerphone/Earpiece switching during live meetings & calls.
 */
class MeetingAudioSessionController(context: Context) {
    private val audioManager =
        context.applicationContext.getSystemService(AudioManager::class.java)

    private var previousMode: Int = AudioManager.MODE_NORMAL
    private var focusRequest: AudioFocusRequest? = null
    private var acquired: Boolean = false
    private var speakerEnabled: Boolean = true

    fun acquire(defaultSpeakerOn: Boolean): Boolean {
        val am = audioManager ?: return false
        speakerEnabled = defaultSpeakerOn
        return runCatching {
            if (!acquired) {
                previousMode = am.mode
            }
            // Note: Do NOT grab exclusive AUDIOFOCUS_GAIN before Chromium WebView starts WebRTC,
            // as OEM ROMs (EMUI/MagicOS/OneUI) can silence WebView's own AudioRecord capture.
            am.mode = AudioManager.MODE_IN_COMMUNICATION
            applySpeakerRouting(am, defaultSpeakerOn)
            acquired = true
            true
        }.getOrDefault(false)
    }

    fun setSpeakerphone(enabled: Boolean): Boolean {
        speakerEnabled = enabled
        val am = audioManager ?: return false
        return runCatching {
            am.mode = AudioManager.MODE_IN_COMMUNICATION
            applySpeakerRouting(am, enabled)
            true
        }.getOrDefault(false)
    }

    fun isSpeakerphoneEnabled(): Boolean = speakerEnabled

    fun release() {
        val am = audioManager ?: return
        if (!acquired) return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                am.clearCommunicationDevice()
            } else {
                @Suppress("DEPRECATION")
                am.isSpeakerphoneOn = false
            }
            am.mode = previousMode
            abandonFocus(am)
        }
        acquired = false
    }

    private fun applySpeakerRouting(am: AudioManager, speakerOn: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val devices = am.availableCommunicationDevices
            val targetType = if (speakerOn) {
                AudioDeviceInfo.TYPE_BUILTIN_SPEAKER
            } else {
                AudioDeviceInfo.TYPE_BUILTIN_EARPIECE
            }
            val match = devices.firstOrNull { it.type == targetType }
            if (match != null) {
                am.setCommunicationDevice(match)
            } else if (!speakerOn) {
                am.clearCommunicationDevice()
            }
        } else {
            @Suppress("DEPRECATION")
            am.isSpeakerphoneOn = speakerOn
        }
    }

    private fun requestCommunicationFocus(am: AudioManager) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build()
            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(attrs)
                .setWillPauseWhenDucked(false)
                .build()
            focusRequest = req
            am.requestAudioFocus(req)
        } else {
            @Suppress("DEPRECATION")
            am.requestAudioFocus(
                null,
                AudioManager.STREAM_VOICE_CALL,
                AudioManager.AUDIOFOCUS_GAIN
            )
        }
    }

    private fun abandonFocus(am: AudioManager) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            focusRequest?.let { am.abandonAudioFocusRequest(it) }
            focusRequest = null
        } else {
            @Suppress("DEPRECATION")
            am.abandonAudioFocus(null)
        }
    }
}

/**
 * Compact Base64 encoder/decoder for cross-device cloud voice notes (strictly capped <= 185 KB raw).
 */
object VoiceNoteCodec {
    const val MAX_RAW_AUDIO_BYTES = 185_000
    const val MAX_BASE64_LENGTH = 255_000

    fun encodeFileToBase64(filePath: String): String? {
        return runCatching {
            val file = File(filePath)
            if (!file.exists() || file.length() <= 0L || file.length() > MAX_RAW_AUDIO_BYTES) {
                return null
            }
            val bytes = file.readBytes()
            val encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
            if (encoded.length <= MAX_BASE64_LENGTH) encoded else null
        }.getOrNull()
    }

    fun decodeBase64ToFile(cacheDir: File, key: String, base64Payload: String): String? {
        if (base64Payload.isBlank() || base64Payload.length > MAX_BASE64_LENGTH) return null
        return runCatching {
            val dir = File(cacheDir, "cloud_voice_notes").apply { mkdirs() }
            val safeKey = key.replace(Regex("[^A-Za-z0-9_-]"), "").take(48).ifBlank { "vn" }
            val outFile = File(dir, "cvn_${safeKey}.m4a")
            if (outFile.exists() && outFile.length() > 0L) {
                return outFile.absolutePath
            }
            val decoded = Base64.decode(base64Payload, Base64.DEFAULT)
            if (decoded.isEmpty() || decoded.size > MAX_RAW_AUDIO_BYTES) return null
            outFile.writeBytes(decoded)
            outFile.absolutePath
        }.getOrNull()
    }
}

class MeetingAudioRecorder(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var currentFile: File? = null
    private var startTimeMillis: Long = 0L

    fun startRecording(
        roomCode: String,
        forVoiceNote: Boolean = false,
        forLiveCall: Boolean = false
    ): Result<String> {
        return runCatching {
            stopAndDiscardIfRunning()
            val dir = File(context.filesDir, "recordings").apply { mkdirs() }
            val safeRoom = roomCode.replace(Regex("[^A-Za-z0-9_-]"), "")
            val outFile = File(dir, "rec_${safeRoom}_${System.currentTimeMillis()}.m4a")

            val preferredSource = if (forLiveCall) {
                MediaRecorder.AudioSource.VOICE_COMMUNICATION
            } else {
                MediaRecorder.AudioSource.MIC
            }

            fun buildAndStart(audioSource: Int): MediaRecorder {
                val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    MediaRecorder(context)
                } else {
                    @Suppress("DEPRECATION")
                    MediaRecorder()
                }
                mr.setAudioSource(audioSource)
                mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                if (forVoiceNote) {
                    // Compact clear speech (~4 KB/sec -> up to ~45s syncs over Firestore)
                    mr.setAudioEncodingBitRate(32_000)
                    mr.setAudioSamplingRate(22_050)
                } else {
                    mr.setAudioEncodingBitRate(96_000)
                    mr.setAudioSamplingRate(44_100)
                }
                mr.setOutputFile(outFile.absolutePath)
                mr.prepare()
                mr.start()
                return mr
            }

            val startedRecorder = runCatching { buildAndStart(preferredSource) }
                .recoverCatching {
                    if (preferredSource != MediaRecorder.AudioSource.MIC) {
                        buildAndStart(MediaRecorder.AudioSource.MIC)
                    } else {
                        throw it
                    }
                }
                .getOrThrow()

            recorder = startedRecorder
            currentFile = outFile
            startTimeMillis = System.currentTimeMillis()
            outFile.absolutePath
        }
    }

    fun stopRecording(): RecordedFileResult? {
        val mr = recorder ?: return null
        val file = currentFile
        val durationSec = ((System.currentTimeMillis() - startTimeMillis) / 1000L).coerceAtLeast(1L)
        runCatching { mr.stop() }
        runCatching { mr.reset() }
        runCatching { mr.release() }
        recorder = null
        currentFile = null
        if (file == null || !file.exists()) return null
        return RecordedFileResult(
            filePath = file.absolutePath,
            durationSeconds = durationSec,
            fileSizeBytes = file.length()
        )
    }

    fun release() {
        stopAndDiscardIfRunning()
    }

    private fun stopAndDiscardIfRunning() {
        recorder?.let { mr ->
            runCatching { mr.stop() }
            runCatching { mr.release() }
        }
        recorder = null
        currentFile = null
    }
}

class RecordingAudioPlayer(context: Context? = null) {
    private val audioManager: AudioManager? =
        context?.applicationContext?.getSystemService(AudioManager::class.java)
    private var focusRequest: AudioFocusRequest? = null
    private var player: MediaPlayer? = null
    private var playingId: Long? = null

    fun play(recordingId: Long, filePath: String, onCompleted: () -> Unit): Boolean {
        stop()
        return runCatching {
            requestPlaybackFocus()
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                setDataSource(filePath)
                setOnCompletionListener {
                    playingId = null
                    abandonPlaybackFocus()
                    onCompleted()
                }
                setOnErrorListener { _, _, _ ->
                    playingId = null
                    abandonPlaybackFocus()
                    onCompleted()
                    true
                }
                prepare()
                start()
            }
            player = mp
            playingId = recordingId
            true
        }.getOrElse {
            abandonPlaybackFocus()
            false
        }
    }

    fun stop() {
        player?.let { mp ->
            runCatching {
                if (mp.isPlaying) mp.stop()
                mp.release()
            }
        }
        player = null
        playingId = null
        abandonPlaybackFocus()
    }

    private fun requestPlaybackFocus() {
        val am = audioManager ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
                val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                    .setAudioAttributes(attrs)
                    .build()
                focusRequest = req
                am.requestAudioFocus(req)
            } else {
                @Suppress("DEPRECATION")
                am.requestAudioFocus(
                    null,
                    AudioManager.STREAM_MUSIC,
                    AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
                )
            }
        }
    }

    private fun abandonPlaybackFocus() {
        val am = audioManager ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                focusRequest?.let { am.abandonAudioFocusRequest(it) }
                focusRequest = null
            } else {
                @Suppress("DEPRECATION")
                am.abandonAudioFocus(null)
            }
        }
    }
}

object LocalLibraryFileHelper {

    fun importUriToLibrary(context: Context, uri: Uri): Result<ImportedFileInfo> {
        return runCatching {
            val resolver = context.contentResolver
            val mimeType = resolver.getType(uri) ?: "application/octet-stream"
            var displayName = "file_${System.currentTimeMillis()}"
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) {
                        displayName = cursor.getString(idx) ?: displayName
                    }
                }
            }

            val dir = File(context.filesDir, "library").apply { mkdirs() }
            val safeName = "${System.currentTimeMillis()}_${displayName.replace(Regex("[^A-Za-z0-9._\\u0600-\\u06FF-]"), "_")}"
            val destFile = File(dir, safeName)

            resolver.openInputStream(uri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            } ?: error("تعذر قراءة الملف المختار")

            val fileType = classifyFileType(displayName, mimeType)
            ImportedFileInfo(
                fileName = displayName,
                localPath = destFile.absolutePath,
                mimeType = mimeType,
                fileType = fileType,
                fileSizeBytes = destFile.length()
            )
        }
    }

    fun createPdfSlideDeck(
        context: Context,
        deckTitle: String,
        authorName: String,
        slides: List<Pair<String, String>>
    ): Result<ImportedFileInfo> {
        return runCatching {
            val validSlides = slides.filter { it.first.isNotBlank() || it.second.isNotBlank() }
                .ifEmpty { listOf(deckTitle to "عرض شرائح تدريبي جاهز للمناقشة") }

            val document = PdfDocument()
            val pageWidth = 1280
            val pageHeight = 720

            val bgPaint = Paint().apply { color = Color.parseColor("#F5F8F7") }
            val headerPaint = Paint().apply { color = Color.parseColor("#0B6E5C") }
            val accentPaint = Paint().apply { color = Color.parseColor("#E09A32") }
            val headerTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 28f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.RIGHT
            }
            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0E2924")
                textSize = 46f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.RIGHT
            }
            val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#2A3D39")
                textSize = 30f
                textAlign = Paint.Align.RIGHT
            }
            val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#5B706B")
                textSize = 22f
                textAlign = Paint.Align.LEFT
            }

            validSlides.forEachIndexed { index, (slideTitle, slideBody) ->
                val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, index + 1).create()
                val page = document.startPage(pageInfo)
                val canvas = page.canvas

                // Background + Emerald Header Bar + Amber Accent Strip
                canvas.drawRect(0f, 0f, pageWidth.toFloat(), pageHeight.toFloat(), bgPaint)
                canvas.drawRect(0f, 0f, pageWidth.toFloat(), 110f, headerPaint)
                canvas.drawRect(0f, 110f, pageWidth.toFloat(), 118f, accentPaint)

                canvas.drawText(deckTitle, pageWidth - 56f, 68f, headerTextPaint)
                canvas.drawText(
                    slideTitle.ifBlank { "الشريحة ${index + 1}" },
                    pageWidth - 64f,
                    215f,
                    titlePaint
                )

                var yPos = 290f
                slideBody.lines().filter { it.isNotBlank() }.take(8).forEach { line ->
                    canvas.drawText("• $line", pageWidth - 64f, yPos, bodyPaint)
                    yPos += 50f
                }

                canvas.drawText(
                    "منصة مَدَى سَدْف • $authorName • شريحة ${index + 1} / ${validSlides.size}",
                    56f,
                    pageHeight - 36f,
                    footerPaint
                )
                document.finishPage(page)
            }

            val dir = File(context.filesDir, "library").apply { mkdirs() }
            val fileName = "${deckTitle.trim().take(28).ifBlank { "slides" }}.pdf"
            val outFile = File(dir, "deck_${System.currentTimeMillis()}.pdf")
            FileOutputStream(outFile).use { document.writeTo(it) }
            document.close()

            ImportedFileInfo(
                fileName = fileName,
                localPath = outFile.absolutePath,
                mimeType = "application/pdf",
                fileType = "شرائح",
                fileSizeBytes = outFile.length()
            )
        }
    }

    fun shareLocalFile(context: Context, localPath: String, mimeType: String, title: String) {
        runCatching {
            val file = File(localPath)
            if (!file.exists()) return
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType.ifBlank { "*/*" }
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, title)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "مشاركة: $title"))
        }
    }

    fun formatFileSize(bytes: Long): String {
        return when {
            bytes < 1024L -> "$bytes B"
            bytes < 1024L * 1024L -> "${bytes / 1024L} KB"
            else -> String.format("%.1f MB", bytes / (1024f * 1024f))
        }
    }

    private fun classifyFileType(name: String, mime: String): String {
        val lower = name.lowercase()
        return when {
            mime.startsWith("image/") || lower.endsWith(".png") || lower.endsWith(".jpg") || lower.endsWith(".jpeg") -> "صورة"
            lower.endsWith(".ppt") || lower.endsWith(".pptx") || lower.contains("slide") || lower.contains("عرض") -> "شرائح"
            mime == "application/pdf" || lower.endsWith(".pdf") -> "كتاب PDF"
            else -> "مرفق"
        }
    }
}
