package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "users",
    indices = [Index(value = ["email"], unique = true)]
)
data class UserEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fullName: String,
    val username: String = "", // Unique @handle
    val email: String,
    val phone: String = "",
    val bio: String = "",
    val passwordHash: String,
    val passwordSalt: String,
    val role: String, // "مدير", "مشرف", "مدرب", "مشارك"
    val department: String,
    val avatarColorIndex: Int = 0,
    val isActive: Boolean = true,
    val isApproved: Boolean = true,
    val canCreateMeetings: Boolean = true,
    val canBroadcastChannels: Boolean = false,
    val canManageFiles: Boolean = true,
    val canModerateChat: Boolean = false,
    val statusEmoji: String = "🟢",
    val statusText: String = "متاح للتواصل",
    val customLabel: String = "",
    val phoneVisibility: String = "من أتابعهم", // "الكل", "من أتابعهم", "لا أحد"
    val lastSeenVisibility: String = "الكل",
    val callsVisibility: String = "الكل",
    val groupInviteVisibility: String = "الكل",
    val twoStepEnabled: Boolean = false,
    val twoStepHint: String = "",
    val e2eKeyFingerprint: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "meetings",
    indices = [Index(value = ["roomCode"], unique = true)]
)
data class MeetingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String = "",
    val roomCode: String,
    val jitsiRoomName: String,
    val meetingUrl: String,
    val category: String = "اجتماع", // "اجتماع", "تدريب", "ورشة عمل"
    val hostUserId: Long = 0,
    val hostName: String,
    val scheduledAtMillis: Long,
    val durationMinutes: Int = 60,
    val status: String = "قادم", // "قادم", "مباشر", "مكتمل"
    val reminderEnabled: Boolean = true,
    val passcode: String = "",
    val channelId: Long = 0L,
    val isStageBroadcast: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "chat_messages",
    indices = [Index(value = ["roomCode"])]
)
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val roomCode: String,
    val senderName: String,
    val senderRole: String = "مشارك",
    val content: String,
    val isLocalUser: Boolean = true,
    val timestampMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "notifications")
data class NotificationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val body: String,
    val roomCode: String? = null,
    val isRead: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "meeting_polls",
    indices = [Index(value = ["roomCode"])]
)
data class PollEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val roomCode: String,
    val question: String,
    val optionsJoined: String, // pipe-separated options
    val votesJoined: String,   // pipe-separated counts matching options
    val createdBy: String,
    val isClosed: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "meeting_questions",
    indices = [Index(value = ["roomCode"])]
)
data class MeetingQuestionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val roomCode: String,
    val authorName: String,
    val questionText: String,
    val upvotes: Int = 1,
    val isAnswered: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "meeting_notes",
    indices = [Index(value = ["roomCode"])]
)
data class MeetingNoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val roomCode: String,
    val content: String,
    val isActionItem: Boolean = false,
    val isCompleted: Boolean = false,
    val assigneeName: String = "",
    val authorName: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "channels")
data class ChannelEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String = "",
    val category: String = "عام", // "عام", "تدريب", "مكتبة", "فريق", "بث"
    val folderTag: String = "عام", // Chat Folder tag
    val isPrivate: Boolean = false,
    val isBroadcastOnly: Boolean = false, // Broadcast Channel (Admins/Trainers post only)
    val slowModeSeconds: Int = 0, // Slow Mode (0, 10, 30, 60)
    val inviteCode: String = "", // Channel Invite Link code
    val handle: String = "", // Unique public @handle (e.g. "madasadaf_lessons")
    val spaceType: String = "قناة تدريس", // "قناة تدريس", "مجموعة نقاش", "عامة"
    val createdBy: String = "المشرف الرئيسي",
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "channel_posts",
    indices = [Index(value = ["channelId"])]
)
data class ChannelPostEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val channelId: Long,
    val authorName: String,
    val authorRole: String = "عضو",
    val content: String,
    val attachedFileId: Long? = null,
    val attachedFileName: String? = null,
    val linkedRoomCode: String? = null,
    val voiceNotePath: String? = null, // Voice Note .m4a
    val voiceDurationSec: Long = 0L,
    val isPinned: Boolean = false, // Pinned Message
    val isSilent: Boolean = false, // Silent Broadcast
    val viewsCount: Int = 1, // Channel Views Counter
    val reactionsSummary: String = "", // e.g. "👍:2|❤️:1|🔥:3"
    val likesCount: Int = 0,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "library_files",
    indices = [Index(value = ["channelId"])]
)
data class LibraryFileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val channelId: Long = 0,
    val title: String,
    val fileName: String,
    val localPath: String,
    val mimeType: String,
    val fileType: String, // "شرائح", "كتاب PDF", "صورة", "مرفق"
    val fileSizeBytes: Long = 0L,
    val uploadedBy: String = "المشرف الرئيسي",
    val roomCode: String? = null,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "recordings",
    indices = [Index(value = ["roomCode"])]
)
data class RecordingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val roomCode: String,
    val meetingTitle: String,
    val filePath: String,
    val durationSeconds: Long = 0L,
    val fileSizeBytes: Long = 0L,
    val recordedBy: String = "المشرف الرئيسي",
    val createdAtMillis: Long = System.currentTimeMillis()
)

// Saved Messages (Personal Cloud Notes & Bookmarks per user)
@Entity(
    tableName = "saved_messages",
    indices = [Index(value = ["userId"])]
)
data class SavedMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val title: String,
    val content: String,
    val sourceLabel: String = "ملاحظة شخصية",
    val attachedFileId: Long? = null,
    val linkedRoomCode: String? = null,
    val createdAtMillis: Long = System.currentTimeMillis()
)

// Revocable & Timed Invite Links for Admin User Onboarding
@Entity(
    tableName = "invite_links",
    indices = [Index(value = ["code"], unique = true)]
)
data class InviteLinkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val code: String,
    val label: String,
    val assignedRole: String = "مشارك",
    val maxUses: Int = 25,
    val usedCount: Int = 0,
    val autoApprove: Boolean = true,
    val isRevoked: Boolean = false,
    val createdBy: String = "المشرف الرئيسي",
    val createdAtMillis: Long = System.currentTimeMillis()
)

// Admin Audit & Governance Log
@Entity(tableName = "audit_logs")
data class AuditLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val actorName: String,
    val actionTitle: String,
    val details: String,
    val category: String = "إدارة", // "إدارة", "حسابات", "قنوات", "أمان"
    val createdAtMillis: Long = System.currentTimeMillis()
)

// User Follow Relationship (Followers / Following)
@Entity(
    tableName = "user_follows",
    indices = [
        Index(value = ["followerId", "followingId"], unique = true),
        Index(value = ["followerId"]),
        Index(value = ["followingId"])
    ]
)
data class UserFollowEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val followerId: Long,
    val followingId: Long,
    val createdAtMillis: Long = System.currentTimeMillis()
)

// 1-on-1 Private Direct Messages between Users
@Entity(
    tableName = "direct_messages",
    indices = [Index(value = ["conversationKey"]), Index(value = ["receiverId"])]
)
data class DirectMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val conversationKey: String, // canonical "${min(a,b)}_${max(a,b)}"
    val senderId: Long,
    val receiverId: Long,
    val senderName: String,
    val content: String,
    val messageType: String = "text", // "text", "voice", "file", "call"
    val voiceNotePath: String? = null,
    val voiceDurationSec: Long = 0L,
    val attachedFileId: Long? = null,
    val attachedFileName: String? = null,
    val callRoomCode: String? = null,
    val isVideoCall: Boolean = false,
    val isRead: Boolean = false,
    val replyToMessageId: Long? = null,
    val replyToSenderName: String? = null,
    val replyToSnippet: String? = null,
    val reactionsSummary: String = "", // e.g. "❤️:1|👍:2"
    val isEdited: Boolean = false,
    val expiresAtMillis: Long = 0L, // 0 = permanent, >0 = auto-destruct epoch millis
    val createdAtMillis: Long = System.currentTimeMillis()
)

// 1-on-1 Direct Audio & Video Call History
@Entity(
    tableName = "call_logs",
    indices = [Index(value = ["callerId"]), Index(value = ["calleeId"])]
)
data class CallLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val callerId: Long,
    val calleeId: Long,
    val callerName: String,
    val calleeName: String,
    val roomCode: String,
    val isVideo: Boolean,
    val status: String = "صادرة", // "صادرة", "مباشرة", "مكتملة"
    val createdAtMillis: Long = System.currentTimeMillis()
)

// Technical Support Tickets (User Help Center + Admin Replies)
@Entity(
    tableName = "support_tickets",
    indices = [Index(value = ["userId"])]
)
data class SupportTicketEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val userName: String,
    val subject: String,
    val category: String = "الدعم العام",
    val message: String,
    val status: String = "مفتوحة", // "مفتوحة", "قيد المعالجة", "تم الحل"
    val adminReply: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)

// Active Sessions & Connected Devices (Device Manager)
@Entity(
    tableName = "active_sessions",
    indices = [Index(value = ["userId"])]
)
data class ActiveSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val deviceName: String,
    val platform: String, // "Android", "Web PWA", "iPhone/iPad", "Desktop"
    val appVersion: String = "مَدَى سَدْف 2.0",
    val isCurrentDevice: Boolean = false,
    val lastActiveMillis: Long = System.currentTimeMillis()
)

// In-App & External Advertising Campaigns (Custom Sponsor + Ad Network Placements)
@Entity(
    tableName = "ad_campaigns",
    indices = [Index(value = ["placement"]), Index(value = ["isActive"])]
)
data class AdCampaignEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val subtitle: String,
    val ctaText: String = "اعرف المزيد",
    val targetUrl: String = "",
    val sponsorName: String = "إعلان ممول",
    val networkSource: String = "مخصص", // "مخصص", "Google AdMob", "Meta Audience", "AppLovin MAX", "Unity Ads"
    val externalUnitId: String = "",
    val placement: String = "HOME_BANNER", // "HOME_BANNER", "CHANNELS_FEED", "SCHEDULE_TOP", "WEBAPP_FOOTER"
    val accentStyle: Int = 0, // 0=Emerald, 1=Amber, 2=Ocean, 3=Violet
    val priority: Int = 1,
    val isActive: Boolean = true,
    val impressionsCount: Int = 0,
    val clicksCount: Int = 0,
    val createdAtMillis: Long = System.currentTimeMillis()
)

// Community Support & Donation Channels (Sadaf-style configurable payment/wallet options)
@Entity(tableName = "donation_channels")
data class DonationChannelEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String, // e.g., "زين كاش (ZainCash)", "ماستر كارد / كي كارد", "PayPal", "تحويل مصرفي"
    val accountNumberOrHandle: String,
    val recipientName: String = "فريق تطوير مَدَى سَدْف",
    val instructions: String = "",
    val externalLink: String = "",
    val iconTag: String = "wallet", // "wallet", "card", "bank", "globe"
    val isActive: Boolean = true,
    val createdAtMillis: Long = System.currentTimeMillis()
)

// Voluntary Community Support Pledges / Receipts (Sadaf-style Supporter Wall & Goal Tracker)
@Entity(tableName = "donation_pledges")
data class DonationPledgeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val supporterName: String,
    val amountUsd: Double,
    val channelName: String,
    val note: String = "",
    val isAnonymous: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
)

// 24-Hour Social Stories & Moments
@Entity(
    tableName = "social_stories",
    indices = [Index(value = ["expiresAtMillis"]), Index(value = ["authorUserId"])]
)
data class SocialStoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val authorUserId: Long,
    val authorName: String,
    val authorAvatarColorIndex: Int = 0,
    val authorBadge: String = "عضو",
    val caption: String,
    val emoji: String = "✨",
    val backgroundStyle: Int = 0, // 0=EmeraldGold, 1=RoyalBlue, 2=SunsetAmber, 3=Amethyst, 4=RoseNight
    val viewsCount: Int = 1,
    val likesCount: Int = 0,
    val isViewedByMe: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val expiresAtMillis: Long = System.currentTimeMillis() + 24L * 60L * 60L * 1000L
)

// Threaded Comments on Channel Posts (Channel Discussion Comments)
@Entity(
    tableName = "post_comments",
    indices = [Index(value = ["postId"]), Index(value = ["channelId"])]
)
data class PostCommentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val postId: Long,
    val channelId: Long,
    val authorUserId: Long,
    val authorName: String,
    val authorRole: String = "عضو",
    val content: String,
    val createdAtMillis: Long = System.currentTimeMillis()
)

// User Block List (Google Play UGC Social Safety Policy)
@Entity(
    tableName = "blocked_users",
    indices = [
        Index(value = ["blockerUserId", "blockedUserId"], unique = true),
        Index(value = ["blockerUserId"])
    ]
)
data class BlockedUserEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val blockerUserId: Long,
    val blockedUserId: Long,
    val blockedUserName: String,
    val blockedUserHandle: String = "",
    val reason: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)

// User-Generated Content Moderation Reports (Google Play UGC Social Safety Policy)
@Entity(
    tableName = "content_reports",
    indices = [Index(value = ["status"]), Index(value = ["createdAtMillis"])]
)
data class ContentReportEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val reporterUserId: Long,
    val reporterName: String,
    val targetType: String, // "منشور", "حالة", "رسالة", "مستخدم"
    val targetId: Long,
    val targetOwnerName: String,
    val contentSnippet: String,
    val reason: String,
    val status: String = "قيد المراجعة", // "قيد المراجعة", "تم الحذف", "تم التجاهل"
    val adminNotes: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)

// Per-conversation organization (Pin, Archive, Folder) & Disappearing Messages Timer
@Entity(
    tableName = "chat_thread_settings",
    indices = [
        Index(value = ["userId", "peerId"], unique = true),
        Index(value = ["userId"])
    ]
)
data class ChatThreadSettingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val peerId: Long,
    val isPinned: Boolean = false,
    val isArchived: Boolean = false,
    val folderTag: String = "عام", // "عام", "الأصدقاء", "العمل"
    val disappearingDurationMillis: Long = 0L, // 0=Off, 60_000=1m, 3_600_000=1h, 86_400_000=24h, 604_800_000=7d
    val updatedAtMillis: Long = System.currentTimeMillis()
)

// Automatic Background Broadcast Attendance Segment (supports merging reconnects per user)
@Entity(
    tableName = "attendance_sessions",
    indices = [Index(value = ["roomCode"]), Index(value = ["channelId"]), Index(value = ["userId"])]
)
data class AttendanceSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val roomCode: String,
    val channelId: Long = 0L,
    val userId: Long,
    val userName: String,
    val userRole: String = "مشارك",
    val joinedAtMillis: Long = System.currentTimeMillis(),
    val leftAtMillis: Long = 0L,
    val activeDurationSeconds: Long = 0L,
    val verifiedQuickCheck: Boolean = false,
    val handRaisesCount: Int = 0,
    val questionsAskedCount: Int = 0
)

// Auto-generated Post-Broadcast Attendance Summary Report (saved to Channel Library & Live Archive)
@Entity(
    tableName = "attendance_reports",
    indices = [Index(value = ["roomCode"]), Index(value = ["channelId"]), Index(value = ["createdAtMillis"])]
)
data class AttendanceReportEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val roomCode: String,
    val channelId: Long = 0L,
    val channelName: String = "",
    val meetingTitle: String,
    val hostName: String,
    val startedAtMillis: Long,
    val endedAtMillis: Long,
    val totalDurationMinutes: Int = 1,
    val totalParticipants: Int = 0,
    val peakParticipants: Int = 0,
    val presentCount: Int = 0,
    val partialCount: Int = 0,
    val absentCount: Int = 0,
    val averageStayMinutes: Int = 0,
    val rowsJson: String = "[]",
    val csvContent: String = "",
    val pdfFilePath: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)
