package com.example.media

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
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

class MeetingAudioRecorder(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var currentFile: File? = null
    private var startTimeMillis: Long = 0L

    fun startRecording(roomCode: String): Result<String> {
        return runCatching {
            stopAndDiscardIfRunning()
            val dir = File(context.filesDir, "recordings").apply { mkdirs() }
            val safeRoom = roomCode.replace(Regex("[^A-Za-z0-9_-]"), "")
            val outFile = File(dir, "rec_${safeRoom}_${System.currentTimeMillis()}.m4a")

            val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }

            mr.setAudioSource(MediaRecorder.AudioSource.MIC)
            mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            mr.setAudioEncodingBitRate(128_000)
            mr.setAudioSamplingRate(44_100)
            mr.setOutputFile(outFile.absolutePath)
            mr.prepare()
            mr.start()

            recorder = mr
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

    private fun stopAndDiscardIfRunning() {
        recorder?.let { mr ->
            runCatching { mr.stop() }
            runCatching { mr.release() }
        }
        recorder = null
        currentFile = null
    }
}

class RecordingAudioPlayer {
    private var player: MediaPlayer? = null
    private var playingId: Long? = null

    fun play(recordingId: Long, filePath: String, onCompleted: () -> Unit): Boolean {
        stop()
        return runCatching {
            val mp = MediaPlayer().apply {
                setDataSource(filePath)
                setOnCompletionListener {
                    playingId = null
                    onCompleted()
                }
                prepare()
                start()
            }
            player = mp
            playingId = recordingId
            true
        }.getOrDefault(false)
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
