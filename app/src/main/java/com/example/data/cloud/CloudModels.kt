package com.example.data.cloud

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class CloudPrivateUser(
    @DocumentId val id: String = "",
    val uid: String = "",
    val fullName: String = "",
    val username: String = "",
    val email: String = "",
    val phone: String = "",
    val bio: String = "",
    val department: String = "",
    val role: String = "مشارك",
    val avatarColorIndex: Int = 0,
    val statusEmoji: String = "🟢",
    val statusText: String = "متاح للتواصل",
    val customLabel: String = "",
    val phoneVisibility: String = "من أتابعهم",
    val lastSeenVisibility: String = "الكل",
    val callsVisibility: String = "الكل",
    val groupInviteVisibility: String = "الكل",
    val twoStepEnabled: Boolean = false,
    val twoStepHint: String = "",
    val e2eKeyFingerprint: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "uid" to uid,
        "fullName" to fullName.take(120).ifBlank { "مستخدم مَدَى سَدْف" },
        "username" to username.take(64),
        "email" to email.take(254),
        "phone" to phone.take(40),
        "bio" to bio.take(500),
        "department" to department.take(120),
        "role" to role,
        "avatarColorIndex" to avatarColorIndex.coerceIn(0, 5),
        "statusEmoji" to statusEmoji.take(16).ifBlank { "🟢" },
        "statusText" to statusText.take(120).ifBlank { "متاح للتواصل" },
        "customLabel" to customLabel.take(80),
        "phoneVisibility" to phoneVisibility,
        "lastSeenVisibility" to lastSeenVisibility,
        "callsVisibility" to callsVisibility,
        "groupInviteVisibility" to groupInviteVisibility,
        "twoStepEnabled" to twoStepEnabled,
        "twoStepHint" to twoStepHint.take(120),
        "e2eKeyFingerprint" to e2eKeyFingerprint.take(128),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "fullName" to fullName.take(120).ifBlank { "مستخدم مَدَى سَدْف" },
        "username" to username.take(64),
        "phone" to phone.take(40),
        "bio" to bio.take(500),
        "department" to department.take(120),
        "avatarColorIndex" to avatarColorIndex.coerceIn(0, 5),
        "statusEmoji" to statusEmoji.take(16).ifBlank { "🟢" },
        "statusText" to statusText.take(120).ifBlank { "متاح للتواصل" },
        "customLabel" to customLabel.take(80),
        "phoneVisibility" to phoneVisibility,
        "lastSeenVisibility" to lastSeenVisibility,
        "callsVisibility" to callsVisibility,
        "groupInviteVisibility" to groupInviteVisibility,
        "twoStepEnabled" to twoStepEnabled,
        "twoStepHint" to twoStepHint.take(120),
        "e2eKeyFingerprint" to e2eKeyFingerprint.take(128),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class CloudPublicProfile(
    @DocumentId val id: String = "",
    val uid: String = "",
    val fullName: String = "",
    val username: String = "",
    val department: String = "",
    val bio: String = "",
    val role: String = "مشارك",
    val avatarColorIndex: Int = 0,
    val statusEmoji: String = "🟢",
    val statusText: String = "متاح للتواصل",
    val customLabel: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "uid" to uid,
        "fullName" to fullName.take(120).ifBlank { "مستخدم مَدَى سَدْف" },
        "username" to username.take(64),
        "department" to department.take(120),
        "bio" to bio.take(500),
        "role" to role,
        "avatarColorIndex" to avatarColorIndex.coerceIn(0, 5),
        "statusEmoji" to statusEmoji.take(16).ifBlank { "🟢" },
        "statusText" to statusText.take(120).ifBlank { "متاح للتواصل" },
        "customLabel" to customLabel.take(80),
        "active" to active,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "fullName" to fullName.take(120).ifBlank { "مستخدم مَدَى سَدْف" },
        "username" to username.take(64),
        "department" to department.take(120),
        "bio" to bio.take(500),
        "avatarColorIndex" to avatarColorIndex.coerceIn(0, 5),
        "statusEmoji" to statusEmoji.take(16).ifBlank { "🟢" },
        "statusText" to statusText.take(120).ifBlank { "متاح للتواصل" },
        "customLabel" to customLabel.take(80),
        "active" to active,
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class CloudMeeting(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val title: String = "",
    val description: String = "",
    val roomCode: String = "",
    val jitsiRoomName: String = "",
    val meetingUrl: String = "",
    val category: String = "اجتماع",
    val hostName: String = "",
    val scheduledAtMillis: Long = 0L,
    val durationMinutes: Int = 60,
    val status: String = "قادم",
    val reminderEnabled: Boolean = true,
    val passcode: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "ownerUid" to ownerUid,
        "title" to title.take(200).ifBlank { "اجتماع مرئي" },
        "description" to description.take(1000),
        "roomCode" to roomCode.take(64),
        "jitsiRoomName" to jitsiRoomName.take(128),
        "meetingUrl" to meetingUrl.take(512),
        "category" to category.take(60).ifBlank { "اجتماع" },
        "hostName" to hostName.take(120).ifBlank { "مضيف مَدَى سَدْف" },
        "scheduledAtMillis" to scheduledAtMillis.coerceAtLeast(1L),
        "durationMinutes" to durationMinutes.coerceIn(5, 1440),
        "status" to if (status in listOf("قادم", "مباشر", "مكتمل")) status else "قادم",
        "reminderEnabled" to reminderEnabled,
        "passcode" to passcode.take(32),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "title" to title.take(200).ifBlank { "اجتماع مرئي" },
        "description" to description.take(1000),
        "category" to category.take(60).ifBlank { "اجتماع" },
        "scheduledAtMillis" to scheduledAtMillis.coerceAtLeast(1L),
        "durationMinutes" to durationMinutes.coerceIn(5, 1440),
        "status" to if (status in listOf("قادم", "مباشر", "مكتمل")) status else "قادم",
        "reminderEnabled" to reminderEnabled,
        "passcode" to passcode.take(32),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class CloudSavedMessage(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val title: String = "",
    val content: String = "",
    val sourceLabel: String = "ملاحظة شخصية",
    val linkedRoomCode: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf<String, Any?>(
        "ownerUid" to ownerUid,
        "title" to title.take(200).ifBlank { "رسالة محفوظة" },
        "content" to content.take(4000).ifBlank { "ملاحظة" },
        "sourceLabel" to sourceLabel.take(120).ifBlank { "ملاحظة شخصية" },
        "linkedRoomCode" to linkedRoomCode?.take(64)?.ifBlank { null },
        "createdAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null }.mapValues { it.value!! }
}

@Keep
@IgnoreExtraProperties
data class CloudSupportTicket(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val userName: String = "",
    val subject: String = "",
    val category: String = "الدعم العام",
    val message: String = "",
    val status: String = "مفتوحة",
    val adminReply: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "ownerUid" to ownerUid,
        "userName" to userName.take(120).ifBlank { "مستخدم مَدَى سَدْف" },
        "subject" to subject.take(200).ifBlank { "استفسار فني" },
        "category" to category.take(80).ifBlank { "الدعم العام" },
        "message" to message.take(2000).ifBlank { "طلب دعم" },
        "status" to "مفتوحة",
        "adminReply" to "",
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class CloudActiveSession(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val deviceName: String = "",
    val platform: String = "Android",
    val appVersion: String = "مَدَى سَدْف 2.0",
    val currentDevice: Boolean = true,
    val lastActiveMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "ownerUid" to ownerUid,
        "deviceName" to deviceName.take(120).ifBlank { "Android Device" },
        "platform" to platform.take(80).ifBlank { "Android" },
        "appVersion" to appVersion.take(40).ifBlank { "مَدَى سَدْف 2.0" },
        "currentDevice" to currentDevice,
        "lastActiveMillis" to lastActiveMillis.coerceAtLeast(1L),
        "createdAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class CloudChannel(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val name: String = "",
    val description: String = "",
    val category: String = "عام",
    val folderTag: String = "عام",
    val privateChannel: Boolean = false,
    val broadcastOnly: Boolean = false,
    val slowModeSeconds: Int = 0,
    val inviteCode: String = "",
    val createdBy: String = "",
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "ownerUid" to ownerUid,
        "name" to name.take(120).ifBlank { "قناة جديدة" },
        "description" to description.take(600),
        "category" to category.take(60).ifBlank { "عام" },
        "folderTag" to folderTag.take(60).ifBlank { "عام" },
        "privateChannel" to privateChannel,
        "broadcastOnly" to broadcastOnly,
        "slowModeSeconds" to slowModeSeconds.coerceIn(0, 3600),
        "inviteCode" to inviteCode.take(64).ifBlank { "LIQ-CHN-001" },
        "createdBy" to createdBy.take(120).ifBlank { "مستخدم مَدَى سَدْف" },
        "memberUids" to memberUids.distinct().take(100).ifEmpty { listOf(ownerUid) },
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class CloudChannelPost(
    @DocumentId val id: String = "",
    val channelId: String = "",
    val authorUid: String = "",
    val authorName: String = "",
    val authorRole: String = "عضو",
    val content: String = "",
    val attachedFileName: String? = null,
    val linkedRoomCode: String? = null,
    val pinned: Boolean = false,
    val silent: Boolean = false,
    val viewsCount: Int = 1,
    val reactionsSummary: String = "",
    val likesCount: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf<String, Any?>(
        "channelId" to channelId,
        "authorUid" to authorUid,
        "authorName" to authorName.take(120).ifBlank { "مستخدم مَدَى سَدْف" },
        "authorRole" to authorRole.take(60).ifBlank { "عضو" },
        "content" to content.take(4000),
        "attachedFileName" to attachedFileName?.take(255)?.ifBlank { null },
        "linkedRoomCode" to linkedRoomCode?.take(64)?.ifBlank { null },
        "pinned" to pinned,
        "silent" to silent,
        "viewsCount" to viewsCount.coerceAtLeast(0),
        "reactionsSummary" to reactionsSummary.take(500),
        "likesCount" to likesCount.coerceAtLeast(0),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null }.mapValues { it.value!! }
}

@Keep
@IgnoreExtraProperties
data class CloudDirectMessage(
    @DocumentId val id: String = "",
    val conversationKey: String = "",
    val participantUids: List<String> = emptyList(),
    val senderUid: String = "",
    val receiverUid: String = "",
    val senderName: String = "",
    val content: String = "",
    val messageType: String = "text",
    val attachedFileName: String? = null,
    val callRoomCode: String? = null,
    val videoCall: Boolean = false,
    val read: Boolean = false,
    val replyToSnippet: String? = null,
    val reactionsSummary: String? = null,
    val edited: Boolean = false,
    val expiresAtMillis: Long = 0L,
    val voiceAudioBase64: String? = null,
    val voiceDurationSec: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf<String, Any?>(
        "conversationKey" to conversationKey.take(260),
        "participantUids" to listOf(senderUid, receiverUid),
        "senderUid" to senderUid,
        "receiverUid" to receiverUid,
        "senderName" to senderName.take(120).ifBlank { "مستخدم مَدَى سَدْف" },
        "content" to content.take(4000),
        "messageType" to if (messageType in listOf("text", "voice", "file", "call")) messageType else "text",
        "attachedFileName" to attachedFileName?.take(255)?.ifBlank { null },
        "callRoomCode" to callRoomCode?.take(64)?.ifBlank { null },
        "videoCall" to videoCall,
        "read" to read,
        "replyToSnippet" to replyToSnippet?.take(300)?.ifBlank { null },
        "reactionsSummary" to reactionsSummary?.take(500)?.ifBlank { null },
        "edited" to edited,
        "expiresAtMillis" to expiresAtMillis.takeIf { it > 0L },
        "voiceAudioBase64" to voiceAudioBase64?.take(255_000)?.ifBlank { null },
        "voiceDurationSec" to voiceDurationSec.takeIf { it > 0L }?.coerceAtMost(600L),
        "createdAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null }.mapValues { it.value!! }
}

@Keep
@IgnoreExtraProperties
data class CloudFollow(
    @DocumentId val id: String = "",
    val followerUid: String = "",
    val followingUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "followerUid" to followerUid,
        "followingUid" to followingUid,
        "createdAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class CloudCallLog(
    @DocumentId val id: String = "",
    val participantUids: List<String> = emptyList(),
    val callerUid: String = "",
    val calleeUid: String = "",
    val callerName: String = "",
    val calleeName: String = "",
    val roomCode: String = "",
    val videoCall: Boolean = false,
    val status: String = "صادرة",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "participantUids" to listOf(callerUid, calleeUid),
        "callerUid" to callerUid,
        "calleeUid" to calleeUid,
        "callerName" to callerName.take(120).ifBlank { "متصل" },
        "calleeName" to calleeName.take(120).ifBlank { "مستقبل" },
        "roomCode" to roomCode.take(64),
        "videoCall" to videoCall,
        "status" to if (status in listOf("صادرة", "مباشرة", "مكتملة")) status else "صادرة",
        "createdAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class CloudAdCampaign(
    @DocumentId val id: String = "",
    val title: String = "",
    val subtitle: String = "",
    val ctaText: String = "اعرف المزيد",
    val targetUrl: String = "",
    val sponsorName: String = "إعلان ممول",
    val networkSource: String = "مخصص",
    val externalUnitId: String = "",
    val placement: String = "HOME_BANNER",
    val accentStyle: Int = 0,
    val priority: Int = 1,
    val active: Boolean = true,
    val impressionsCount: Int = 0,
    val clicksCount: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toWriteMap(): Map<String, Any> = mapOf(
        "title" to title.take(200).ifBlank { "إعلان ممول" },
        "subtitle" to subtitle.take(500),
        "ctaText" to ctaText.take(80).ifBlank { "اعرف المزيد" },
        "targetUrl" to targetUrl.take(512),
        "sponsorName" to sponsorName.take(120).ifBlank { "إعلان ممول" },
        "networkSource" to networkSource.take(80).ifBlank { "مخصص" },
        "externalUnitId" to externalUnitId.take(160),
        "placement" to placement.take(64).ifBlank { "HOME_BANNER" },
        "accentStyle" to accentStyle.coerceIn(0, 5),
        "priority" to priority.coerceIn(1, 10),
        "active" to active,
        "impressionsCount" to impressionsCount.coerceAtLeast(0),
        "clicksCount" to clicksCount.coerceAtLeast(0),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class CloudDonationChannel(
    @DocumentId val id: String = "",
    val name: String = "",
    val accountNumberOrHandle: String = "",
    val recipientName: String = "",
    val instructions: String = "",
    val externalLink: String = "",
    val iconTag: String = "wallet",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toWriteMap(): Map<String, Any> = mapOf(
        "name" to name.take(140).ifBlank { "قناة دعم" },
        "accountNumberOrHandle" to accountNumberOrHandle.take(200).ifBlank { "—" },
        "recipientName" to recipientName.take(160).ifBlank { "فريق مَدَى سَدْف" },
        "instructions" to instructions.take(500),
        "externalLink" to externalLink.take(512),
        "iconTag" to iconTag.take(32).ifBlank { "wallet" },
        "active" to active,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class CloudDonationPledge(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val supporterName: String = "",
    val amountUsd: Double = 5.0,
    val channelName: String = "",
    val note: String = "",
    val anonymous: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "ownerUid" to ownerUid,
        "supporterName" to supporterName.take(120).ifBlank { "صديق المنصة" },
        "amountUsd" to amountUsd.coerceIn(1.0, 100000.0),
        "channelName" to channelName.take(120).ifBlank { "دعم مباشر" },
        "note" to note.take(400),
        "anonymous" to anonymous,
        "createdAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class CloudWebPairingCode(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val code: String = "",
    val displayName: String = "",
    val officialWebUrl: String = "",
    val deviceLabel: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun toWriteMap(): Map<String, Any> = mapOf(
        "ownerUid" to ownerUid,
        "code" to code.take(32),
        "displayName" to displayName.take(120).ifBlank { "مستخدم مَدَى سَدْف" },
        "officialWebUrl" to officialWebUrl.take(256).ifBlank { "https://web.madasadaf.com" },
        "deviceLabel" to deviceLabel.take(120),
        "active" to active,
        "createdAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class CloudSocialStory(
    @DocumentId val id: String = "",
    val authorUid: String = "",
    val authorName: String = "",
    val authorAvatarColorIndex: Int = 0,
    val authorBadge: String = "عضو",
    val caption: String = "",
    val emoji: String = "✨",
    val backgroundStyle: Int = 0,
    val viewsCount: Int = 1,
    val likesCount: Int = 0,
    val expiresAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "authorUid" to authorUid,
        "authorName" to authorName.take(120).ifBlank { "عضو مَدَى سَدْف" },
        "authorAvatarColorIndex" to authorAvatarColorIndex.coerceIn(0, 5),
        "authorBadge" to authorBadge.take(60),
        "caption" to caption.take(300).ifBlank { "حالة يومية" },
        "emoji" to emoji.take(16).ifBlank { "✨" },
        "backgroundStyle" to backgroundStyle.coerceIn(0, 4),
        "viewsCount" to viewsCount.coerceAtLeast(1),
        "likesCount" to likesCount.coerceAtLeast(0),
        "expiresAtMillis" to expiresAtMillis.coerceAtLeast(System.currentTimeMillis() + 60_000L),
        "createdAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class CloudPostComment(
    @DocumentId val id: String = "",
    val channelId: String = "",
    val postId: String = "",
    val authorUid: String = "",
    val authorName: String = "",
    val authorRole: String = "عضو",
    val content: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "channelId" to channelId.take(128),
        "postId" to postId.take(128),
        "authorUid" to authorUid,
        "authorName" to authorName.take(120).ifBlank { "عضو مَدَى سَدْف" },
        "authorRole" to authorRole.take(60).ifBlank { "عضو" },
        "content" to content.take(2000).ifBlank { "تعليق" },
        "createdAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class CloudBlockedUser(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val blockedUid: String = "",
    val blockedUserName: String = "",
    val reason: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "ownerUid" to ownerUid,
        "blockedUid" to blockedUid,
        "blockedUserName" to blockedUserName.take(120).ifBlank { "مستخدم" },
        "reason" to reason.take(300),
        "createdAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class CloudContentReport(
    @DocumentId val id: String = "",
    val reporterUid: String = "",
    val reporterName: String = "",
    val targetType: String = "منشور",
    val targetId: String = "",
    val targetOwnerName: String = "",
    val contentSnippet: String = "",
    val reason: String = "",
    val status: String = "قيد المراجعة",
    val adminNotes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "reporterUid" to reporterUid,
        "reporterName" to reporterName.take(120).ifBlank { "عضو مَدَى سَدْف" },
        "targetType" to if (targetType in listOf("منشور", "حالة", "رسالة", "مستخدم")) targetType else "منشور",
        "targetId" to targetId.take(128).ifBlank { "item" },
        "targetOwnerName" to targetOwnerName.take(120).ifBlank { "مستخدم" },
        "contentSnippet" to contentSnippet.take(500),
        "reason" to reason.take(300).ifBlank { "محتوى مخالف" },
        "status" to "قيد المراجعة",
        "adminNotes" to "",
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}


