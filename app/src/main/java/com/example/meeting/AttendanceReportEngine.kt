package com.example.meeting

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.data.local.AttendanceReportEntity
import com.example.data.local.AttendanceSessionEntity
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

data class AttendanceSummaryRow(
    val userId: Long,
    val userName: String,
    val userRole: String,
    val segmentsCount: Int,
    val totalActiveSeconds: Long,
    val activeMinutes: Int,
    val presencePercent: Int,
    val statusLabel: String, // "حاضر", "جزئي / متأخر", "غائب"
    val verifiedQuickCheck: Boolean,
    val handRaisesCount: Int,
    val questionsAskedCount: Int,
    val firstJoinedAtMillis: Long,
    val lastLeftAtMillis: Long
)

data class AttendanceSummaryComputation(
    val totalParticipants: Int,
    val peakParticipants: Int,
    val presentCount: Int,
    val partialCount: Int,
    val absentCount: Int,
    val averageStayMinutes: Int,
    val totalDurationMinutes: Int,
    val rows: List<AttendanceSummaryRow>,
    val rowsJson: String
)

object AttendanceReportEngine {

    private fun encodeRows(rows: List<AttendanceSummaryRow>): String {
        val arr = JSONArray()
        rows.forEach { row ->
            arr.put(
                JSONObject().apply {
                    put("userId", row.userId)
                    put("userName", row.userName)
                    put("userRole", row.userRole)
                    put("segmentsCount", row.segmentsCount)
                    put("totalActiveSeconds", row.totalActiveSeconds)
                    put("activeMinutes", row.activeMinutes)
                    put("presencePercent", row.presencePercent)
                    put("statusLabel", row.statusLabel)
                    put("verifiedQuickCheck", row.verifiedQuickCheck)
                    put("handRaisesCount", row.handRaisesCount)
                    put("questionsAskedCount", row.questionsAskedCount)
                    put("firstJoinedAtMillis", row.firstJoinedAtMillis)
                    put("lastLeftAtMillis", row.lastLeftAtMillis)
                }
            )
        }
        return arr.toString()
    }

    /**
     * Merges fragmented reconnect sessions for the same user into one unified attendance record,
     * sums their actual active minutes, computes peak concurrency, and classifies each participant
     * as "حاضر", "جزئي / متأخر", or "غائب".
     */
    fun computeSummary(
        sessions: List<AttendanceSessionEntity>,
        sessionStartedAtMillis: Long,
        sessionEndedAtMillis: Long,
        presentThresholdRatio: Double = 0.50,
        partialThresholdRatio: Double = 0.20
    ): AttendanceSummaryComputation {
        val safeEnd = max(sessionEndedAtMillis, sessionStartedAtMillis + 60_000L)
        val totalBroadcastSeconds = max(60L, (safeEnd - sessionStartedAtMillis) / 1000L)
        val totalDurationMinutes = max(1, (totalBroadcastSeconds / 60.0).roundToInt())

        if (sessions.isEmpty()) {
            return AttendanceSummaryComputation(
                totalParticipants = 0,
                peakParticipants = 0,
                presentCount = 0,
                partialCount = 0,
                absentCount = 0,
                averageStayMinutes = 0,
                totalDurationMinutes = totalDurationMinutes,
                rows = emptyList(),
                rowsJson = "[]"
            )
        }

        // Compute true peak concurrent participants via sweep-line intervals
        val events = mutableListOf<Pair<Long, Int>>()
        sessions.forEach { seg ->
            val start = seg.joinedAtMillis.coerceIn(sessionStartedAtMillis, safeEnd)
            val end = if (seg.leftAtMillis > start) seg.leftAtMillis.coerceAtMost(safeEnd) else safeEnd
            events += start to 1
            events += end to -1
        }
        events.sortWith(compareBy<Pair<Long, Int>> { it.first }.thenBy { it.second })
        var running = 0
        var peak = 0
        events.forEach { (_, delta) ->
            running += delta
            if (running > peak) peak = running
        }

        // Group by userId (or userName if userId <= 0) to merge all fragmented disconnect/reconnect rows
        val grouped = sessions.groupBy { seg ->
            if (seg.userId > 0L) "uid_${seg.userId}" else "name_${seg.userName.trim().lowercase()}"
        }

        val rows = grouped.values.map { userSegments ->
            val firstSeg = userSegments.minBy { it.joinedAtMillis }
            val lastSeg = userSegments.maxBy { max(it.leftAtMillis, it.joinedAtMillis) }
            val totalSeconds = userSegments.sumOf { seg ->
                if (seg.activeDurationSeconds > 0L) {
                    seg.activeDurationSeconds
                } else {
                    val segEnd = if (seg.leftAtMillis > seg.joinedAtMillis) seg.leftAtMillis else safeEnd
                    max(0L, (segEnd - seg.joinedAtMillis) / 1000L)
                }
            }.coerceAtMost(totalBroadcastSeconds)

            val activeMinutes = max(0, (totalSeconds / 60.0).roundToInt())
            val ratio = (totalSeconds.toDouble() / totalBroadcastSeconds.toDouble()).coerceIn(0.0, 1.0)
            val percent = (ratio * 100.0).roundToInt().coerceIn(0, 100)
            val verified = userSegments.any { it.verifiedQuickCheck }
            val handRaises = userSegments.sumOf { it.handRaisesCount }
            val questionsAsked = userSegments.sumOf { it.questionsAskedCount }

            val status = when {
                ratio >= presentThresholdRatio -> "حاضر"
                verified && ratio >= partialThresholdRatio -> "حاضر"
                ratio >= partialThresholdRatio || verified -> "جزئي / متأخر"
                else -> "غائب"
            }

            AttendanceSummaryRow(
                userId = firstSeg.userId,
                userName = firstSeg.userName,
                userRole = firstSeg.userRole,
                segmentsCount = userSegments.size,
                totalActiveSeconds = totalSeconds,
                activeMinutes = activeMinutes,
                presencePercent = percent,
                statusLabel = status,
                verifiedQuickCheck = verified,
                handRaisesCount = handRaises,
                questionsAskedCount = questionsAsked,
                firstJoinedAtMillis = firstSeg.joinedAtMillis,
                lastLeftAtMillis = if (lastSeg.leftAtMillis > 0L) lastSeg.leftAtMillis else safeEnd
            )
        }.sortedWith(
            compareByDescending<AttendanceSummaryRow> { it.statusLabel == "حاضر" }
                .thenByDescending { it.totalActiveSeconds }
                .thenBy { it.userName }
        )

        val presentCount = rows.count { it.statusLabel == "حاضر" }
        val partialCount = rows.count { it.statusLabel == "جزئي / متأخر" }
        val absentCount = rows.count { it.statusLabel == "غائب" }
        val avgMinutes = if (rows.isEmpty()) 0 else {
            (rows.sumOf { it.activeMinutes }.toDouble() / rows.size.toDouble()).roundToInt()
        }

        return AttendanceSummaryComputation(
            totalParticipants = rows.size,
            peakParticipants = max(peak, if (rows.isNotEmpty()) 1 else 0),
            presentCount = presentCount,
            partialCount = partialCount,
            absentCount = absentCount,
            averageStayMinutes = avgMinutes,
            totalDurationMinutes = totalDurationMinutes,
            rows = rows,
            rowsJson = encodeRows(rows)
        )
    }

    fun decodeRows(rowsJson: String): List<AttendanceSummaryRow> {
        if (rowsJson.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(rowsJson)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(
                        AttendanceSummaryRow(
                            userId = obj.optLong("userId", 0L),
                            userName = obj.optString("userName", ""),
                            userRole = obj.optString("userRole", "مشارك"),
                            segmentsCount = obj.optInt("segmentsCount", 1),
                            totalActiveSeconds = obj.optLong("totalActiveSeconds", 0L),
                            activeMinutes = obj.optInt("activeMinutes", 0),
                            presencePercent = obj.optInt("presencePercent", 0),
                            statusLabel = obj.optString("statusLabel", "حاضر"),
                            verifiedQuickCheck = obj.optBoolean("verifiedQuickCheck", false),
                            handRaisesCount = obj.optInt("handRaisesCount", 0),
                            questionsAskedCount = obj.optInt("questionsAskedCount", 0),
                            firstJoinedAtMillis = obj.optLong("firstJoinedAtMillis", 0L),
                            lastLeftAtMillis = obj.optLong("lastLeftAtMillis", 0L)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    /**
     * Generates an Excel-friendly UTF-8 BOM CSV attendance report with full Arabic headers.
     */
    fun buildCsvContent(
        meetingTitle: String,
        channelName: String,
        roomCode: String,
        hostName: String,
        startedAtMillis: Long,
        endedAtMillis: Long,
        summary: AttendanceSummaryComputation
    ): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
        val sb = StringBuilder()
        // UTF-8 BOM ensures Microsoft Excel opens Arabic text cleanly without garbling
        sb.append('\uFEFF')
        sb.appendLine("تقرير حضور بث مَدَى سَدْف,${csvEscape(meetingTitle)}")
        if (channelName.isNotBlank()) {
            sb.appendLine("القناة / المساحة,${csvEscape(channelName)}")
        }
        sb.appendLine("رمز الغرفة,${csvEscape(roomCode)}")
        sb.appendLine("المحاضر / المضيف,${csvEscape(hostName)}")
        sb.appendLine("وقت البدء,${fmt.format(Date(startedAtMillis))}")
        sb.appendLine("وقت الانتهاء,${fmt.format(Date(endedAtMillis))}")
        sb.appendLine("الإجمالي,${summary.totalParticipants},الذروة,${summary.peakParticipants},حاضر,${summary.presentCount},جزئي/متأخر,${summary.partialCount},غائب,${summary.absentCount},متوسط البقاء (د),${summary.averageStayMinutes}")
        sb.appendLine()
        sb.appendLine("الاسم,الدور,الحالة,مدة البقاء (دقيقة),نسبة الحضور (%),عدد الجلسات المدمجة,تحقق حضور سريع,رفع اليد,الأسئلة")
        summary.rows.forEach { row ->
            sb.appendLine(
                listOf(
                    csvEscape(row.userName),
                    csvEscape(row.userRole),
                    csvEscape(row.statusLabel),
                    row.activeMinutes.toString(),
                    "${row.presencePercent}%",
                    row.segmentsCount.toString(),
                    if (row.verifiedQuickCheck) "تم التحقق" else "—",
                    row.handRaisesCount.toString(),
                    row.questionsAskedCount.toString()
                ).joinToString(",")
            )
        }
        return sb.toString()
    }

    /**
     * Writes the CSV content to an app-private file ready for sharing via FileProvider.
     */
    fun exportCsvFile(context: Context, report: AttendanceReportEntity): File {
        val dir = File(context.filesDir, "attendance_reports").apply { mkdirs() }
        val safeCode = report.roomCode.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val file = File(dir, "MadaSadaf_Attendance_${safeCode}_${report.id}.csv")
        val content = report.csvContent.ifBlank {
            val rows = decodeRows(report.rowsJson)
            buildCsvContent(
                meetingTitle = report.meetingTitle,
                channelName = report.channelName,
                roomCode = report.roomCode,
                hostName = report.hostName,
                startedAtMillis = report.startedAtMillis,
                endedAtMillis = report.endedAtMillis,
                summary = AttendanceSummaryComputation(
                    totalParticipants = report.totalParticipants,
                    peakParticipants = report.peakParticipants,
                    presentCount = report.presentCount,
                    partialCount = report.partialCount,
                    absentCount = report.absentCount,
                    averageStayMinutes = report.averageStayMinutes,
                    totalDurationMinutes = report.totalDurationMinutes,
                    rows = rows,
                    rowsJson = report.rowsJson
                )
            )
        }
        file.writeText(content, Charsets.UTF_8)
        return file
    }

    /**
     * Generates a real, print-ready A4 PDF attendance report using Android PdfDocument.
     */
    fun exportPdfFile(context: Context, report: AttendanceReportEntity): File {
        val dir = File(context.filesDir, "attendance_reports").apply { mkdirs() }
        val safeCode = report.roomCode.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val file = File(dir, "MadaSadaf_Attendance_${safeCode}_${report.id}.pdf")
        val rows = decodeRows(report.rowsJson)
        val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)

        val renderedByAndroid = runCatching {
            val pdf = PdfDocument()
            try {
                val pageWidth = 595
                val pageHeight = 842
                var pageNumber = 1
                var pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
                var page = pdf.startPage(pageInfo)
                var canvas = page.canvas

                val headerBgPaint = Paint().apply { color = Color.parseColor("#0F5132") }
                val cardBgPaint = Paint().apply { color = Color.parseColor("#F8FAFC") }
                val borderPaint = Paint().apply {
                    color = Color.parseColor("#CBD5E1")
                    style = Paint.Style.STROKE
                    strokeWidth = 1f
                }
                val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    textSize = 18f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    textAlign = Paint.Align.RIGHT
                }
                val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#D1F2E2")
                    textSize = 11f
                    textAlign = Paint.Align.RIGHT
                }
                val headingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#0F172A")
                    textSize = 13f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    textAlign = Paint.Align.RIGHT
                }
                val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#0F172A")
                    textSize = 10.5f
                    textAlign = Paint.Align.RIGHT
                }
                val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#475569")
                    textSize = 9.5f
                    textAlign = Paint.Align.RIGHT
                }

                // Emerald Header Banner
                canvas.drawRect(0f, 0f, pageWidth.toFloat(), 96f, headerBgPaint)
                canvas.drawText("مَدَى سَدْف — تقرير الحضور التلقائي", pageWidth - 28f, 38f, titlePaint)
                canvas.drawText(
                    "${report.meetingTitle} • رمز الغرفة: ${report.roomCode}",
                    pageWidth - 28f,
                    60f,
                    subtitlePaint
                )
                canvas.drawText(
                    "المحاضر: ${report.hostName} • المدة: ${report.totalDurationMinutes} دقيقة • ${fmt.format(Date(report.startedAtMillis))}",
                    pageWidth - 28f,
                    78f,
                    subtitlePaint
                )

                // KPI Summary Box
                canvas.drawRoundRect(24f, 112f, pageWidth - 24f, 178f, 10f, 10f, cardBgPaint)
                canvas.drawRoundRect(24f, 112f, pageWidth - 24f, 178f, 10f, 10f, borderPaint)
                canvas.drawText(
                    "ملخص الجلسة: إجمالي المشاركين (${report.totalParticipants}) • الذروة (${report.peakParticipants}) • متوسط البقاء (${report.averageStayMinutes} د)",
                    pageWidth - 36f,
                    138f,
                    headingPaint
                )
                canvas.drawText(
                    "حاضر: ${report.presentCount}    |    جزئي / متأخر: ${report.partialCount}    |    غائب: ${report.absentCount}",
                    pageWidth - 36f,
                    162f,
                    bodyPaint
                )

                var y = 208f
                canvas.drawText("جدول الحضور التفصيلي (مع دمج الجلسات المتقطعة تلقائياً)", pageWidth - 28f, y, headingPaint)
                y += 22f

                fun drawTableHeader() {
                    canvas.drawRect(24f, y - 14f, pageWidth - 24f, y + 8f, cardBgPaint)
                    canvas.drawLine(24f, y + 8f, pageWidth - 24f, y + 8f, borderPaint)
                    canvas.drawText("المشارك", pageWidth - 32f, y, mutedPaint)
                    canvas.drawText("الحالة", pageWidth - 210f, y, mutedPaint)
                    canvas.drawText("المدة / النسبة", pageWidth - 310f, y, mutedPaint)
                    canvas.drawText("تحقق / تفاعل", pageWidth - 430f, y, mutedPaint)
                    y += 22f
                }

                drawTableHeader()

                rows.forEach { row ->
                    if (y > pageHeight - 54f) {
                        pdf.finishPage(page)
                        pageNumber++
                        pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
                        page = pdf.startPage(pageInfo)
                        canvas = page.canvas
                        y = 48f
                        drawTableHeader()
                    }
                    val nameWithRole = "${row.userName} (${row.userRole})".take(32)
                    canvas.drawText(nameWithRole, pageWidth - 32f, y, bodyPaint)
                    canvas.drawText(row.statusLabel, pageWidth - 210f, y, bodyPaint)
                    canvas.drawText("${row.activeMinutes} د (${row.presencePercent}%)", pageWidth - 310f, y, bodyPaint)
                    val interaction = buildString {
                        if (row.verifiedQuickCheck) append("✓ سريع ")
                        if (row.handRaisesCount > 0) append("✋${row.handRaisesCount} ")
                        if (row.questionsAskedCount > 0) append("❓${row.questionsAskedCount}")
                        if (isEmpty()) append("—")
                    }
                    canvas.drawText(interaction, pageWidth - 430f, y, mutedPaint)
                    canvas.drawLine(24f, y + 7f, pageWidth - 24f, y + 7f, borderPaint)
                    y += 22f
                }

                pdf.finishPage(page)
                FileOutputStream(file).use { out ->
                    pdf.writeTo(out)
                }
            } finally {
                runCatching { pdf.close() }
            }
            file.exists() && file.length() > 100
        }.getOrDefault(false)

        if (!renderedByAndroid) {
            writeMinimalPdfFallback(file, report, rows, fmt)
        }
        return file
    }

    private fun writeMinimalPdfFallback(
        file: File,
        report: AttendanceReportEntity,
        rows: List<AttendanceSummaryRow>,
        fmt: SimpleDateFormat
    ) {
        val lines = buildList {
            add("Mada Sadaf Attendance Report - Room: ${report.roomCode}")
            add("Date: ${fmt.format(Date(report.startedAtMillis))} | Duration: ${report.totalDurationMinutes} min")
            add("Total: ${report.totalParticipants} | Peak: ${report.peakParticipants} | Present: ${report.presentCount} | Partial: ${report.partialCount} | Absent: ${report.absentCount}")
            rows.take(40).forEachIndexed { idx, row ->
                add("${idx + 1}. Active: ${row.activeMinutes}m (${row.presencePercent}%) | Segments: ${row.segmentsCount} | QuickCheck: ${row.verifiedQuickCheck}")
            }
        }
        val streamBody = buildString {
            appendLine("BT")
            appendLine("/F1 11 Tf")
            var y = 790
            lines.forEach { line ->
                val escaped = line.replace("\\", "\\\\").replace("(", "\\(").replace(")", "\\)")
                appendLine("1 0 0 1 40 $y Tm ($escaped) Tj")
                y -= 16
            }
            appendLine("ET")
        }
        val streamBytes = streamBody.toByteArray(Charsets.ISO_8859_1)
        val objs = listOf(
            "1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n",
            "2 0 obj\n<< /Type /Pages /Kids [3 0 R] /Count 1 >>\nendobj\n",
            "3 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Resources << /Font << /F1 4 0 R >> >> /Contents 5 0 R >>\nendobj\n",
            "4 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>\nendobj\n",
            "5 0 obj\n<< /Length ${streamBytes.size} >>\nstream\n${streamBody}endstream\nendobj\n"
        )
        val sb = StringBuilder("%PDF-1.4\n")
        val offsets = mutableListOf(0)
        objs.forEach { obj ->
            offsets += sb.length
            sb.append(obj)
        }
        val xrefPos = sb.length
        sb.append("xref\n0 ${objs.size + 1}\n")
        sb.append("0000000000 65535 f \n")
        offsets.drop(1).forEach { off ->
            sb.append(String.format(Locale.US, "%010d 00000 n \n", off))
        }
        sb.append("trailer\n<< /Size ${objs.size + 1} /Root 1 0 R >>\nstartxref\n$xrefPos\n%%EOF\n")
        file.writeBytes(sb.toString().toByteArray(Charsets.ISO_8859_1))
    }

    private fun csvEscape(value: String): String {
        val clean = value.replace("\r", " ").replace("\n", " ")
        return if (clean.contains(",") || clean.contains("\"")) {
            "\"${clean.replace("\"", "\"\"")}\""
        } else {
            clean
        }
    }
}
