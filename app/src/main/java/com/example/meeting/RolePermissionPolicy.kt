package com.example.meeting

import com.example.data.local.AttendanceReportEntity
import com.example.data.local.UserEntity

/**
 * Single source of truth for Mada Sadaf's 4-tier Roles & Permissions Matrix
 * ("مشارك" / "مدرب" / "مشرف" / "مدير") and channel link-spam protection.
 */
object RolePermissionPolicy {

    private val externalLinkRegex = Regex(
        pattern = """(?i)(https?://\S+|www\.\S+|\bt\.me/\S+|\bwa\.me/\S+|\bbit\.ly/\S+)"""
    )

    fun canPostInOfficialChannel(user: UserEntity?): Boolean {
        if (user == null) return false
        return user.role == "مدير" ||
            user.role == "مشرف" ||
            user.role == "مدرب" ||
            user.canBroadcastChannels
    }

    fun canStartStageBroadcast(user: UserEntity?): Boolean {
        if (user == null) return false
        return user.role == "مدير" ||
            user.role == "مشرف" ||
            user.role == "مدرب" ||
            user.canBroadcastChannels
    }

    fun canModerateStage(user: UserEntity?, hostUserId: Long = 0L): Boolean {
        if (user == null) return false
        return user.role == "مدير" ||
            user.role == "مشرف" ||
            user.role == "مدرب" ||
            (hostUserId > 0L && user.id == hostUserId)
    }

    fun canDeleteMessagesOrTempMute(user: UserEntity?): Boolean {
        if (user == null) return false
        return user.role == "مدير" || user.role == "مشرف" || user.canModerateChat
    }

    fun canBanOrAssignRoles(user: UserEntity?): Boolean {
        return user?.role == "مدير"
    }

    fun canExportFullAttendanceReport(user: UserEntity?, report: AttendanceReportEntity): Boolean {
        if (user == null) return false
        return when (user.role) {
            "مدير", "مشرف" -> true
            "مدرب" -> report.hostName.equals(user.fullName, ignoreCase = true) || user.canBroadcastChannels
            else -> false
        }
    }

    /**
     * Filters full attendance reports according to the 4-role matrix:
     * - مدير: all platform reports
     * - مشرف: all channel/space reports
     * - مدرب: reports for their own lectures
     * - مشارك: empty (they see their own personal attendance rows via [extractPersonalAttendanceHistory])
     */
    fun filterVisibleAttendanceReports(
        user: UserEntity?,
        reports: List<AttendanceReportEntity>
    ): List<AttendanceReportEntity> {
        if (user == null) return emptyList()
        return when (user.role) {
            "مدير", "مشرف" -> reports
            "مدرب" -> reports.filter {
                it.hostName.equals(user.fullName, ignoreCase = true)
            }
            else -> emptyList()
        }
    }

    data class PersonalAttendanceEntry(
        val reportId: Long,
        val meetingTitle: String,
        val roomCode: String,
        val startedAtMillis: Long,
        val activeMinutes: Int,
        val presencePercent: Int,
        val statusLabel: String,
        val verifiedQuickCheck: Boolean
    )

    /**
     * Extracts ONLY the signed-in member's own attendance records without revealing other attendees.
     */
    fun extractPersonalAttendanceHistory(
        user: UserEntity?,
        reports: List<AttendanceReportEntity>
    ): List<PersonalAttendanceEntry> {
        if (user == null) return emptyList()
        return reports.mapNotNull { report ->
            val rows = AttendanceReportEngine.decodeRows(report.rowsJson)
            val mine = rows.firstOrNull {
                (user.id > 0L && it.userId == user.id) ||
                    it.userName.equals(user.fullName, ignoreCase = true)
            } ?: return@mapNotNull null
            PersonalAttendanceEntry(
                reportId = report.id,
                meetingTitle = report.meetingTitle,
                roomCode = report.roomCode,
                startedAtMillis = report.startedAtMillis,
                activeMinutes = mine.activeMinutes,
                presencePercent = mine.presencePercent,
                statusLabel = mine.statusLabel,
                verifiedQuickCheck = mine.verifiedQuickCheck
            )
        }
    }

    /**
     * Blocks unsolicited external spam links posted by regular members ("مشارك")
     * when channel link protection is enabled.
     */
    fun isBlockedByLinkFilter(
        content: String,
        author: UserEntity?,
        linkFilterEnabled: Boolean
    ): Boolean {
        if (!linkFilterEnabled) return false
        if (author == null) return false
        if (author.role == "مدير" || author.role == "مشرف" || author.role == "مدرب") {
            return false
        }
        return externalLinkRegex.containsMatchIn(content)
    }
}
