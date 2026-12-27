package com.example.data.cloud

import android.content.Context
import android.os.Build
import java.security.MessageDigest
import com.example.R
import com.example.data.local.ActiveSessionEntity
import com.example.data.local.AdCampaignEntity
import com.example.data.local.ChannelEntity
import com.example.data.local.ChannelPostEntity
import com.example.data.local.ContentReportEntity
import com.example.data.local.DonationChannelEntity
import com.example.data.local.DonationPledgeEntity
import com.example.data.local.MeetingEntity
import com.example.data.local.PostCommentEntity
import com.example.data.local.SavedMessageEntity
import com.example.data.local.SocialStoryEntity
import com.example.data.local.SupportTicketEntity
import com.example.data.local.UserEntity
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.tasks.await

data class CloudSyncStatus(
    val connected: Boolean = false,
    val syncing: Boolean = false,
    val accountEmail: String = "",
    val accountUid: String = "",
    val cloudMeetingsCount: Int = 0,
    val cloudChannelsCount: Int = 0,
    val cloudProfilesCount: Int = 0,
    val cloudMessagesCount: Int = 0,
    val lastSyncedAtMillis: Long = 0L,
    val lastError: String? = null
)

class FirestoreCloudRepository(context: Context) {

    private val databaseId: String = context.getString(R.string.firestore_database_id)
    private val db: FirebaseFirestore by lazy { FirebaseFirestore.getInstance(databaseId) }

    private val _syncStatus = MutableStateFlow(CloudSyncStatus())
    val syncStatus: StateFlow<CloudSyncStatus> = _syncStatus.asStateFlow()

    fun requireUserId(): String {
        return runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
            ?: throw IllegalStateException("يتطلب هذا الإجراء تسجيل الدخول بحساب Google أولاً")
    }

    fun currentUserOrNull(): FirebaseUser? = runCatching { Firebase.auth.currentUser }.getOrNull()

    fun resetSyncStatus() {
        _syncStatus.value = CloudSyncStatus()
    }

    fun sanitizeDocId(raw: String): String {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(120)
        return cleaned.ifBlank { "doc_${System.currentTimeMillis()}" }
    }

    private fun unwrapFirestoreException(t: Throwable): FirebaseFirestoreException? {
        var cursor: Throwable? = t
        while (cursor != null) {
            if (cursor is FirebaseFirestoreException) return cursor
            cursor = cursor.cause
        }
        return null
    }

    private fun <T> Flow<T>.handleListenerErrors(path: String): Flow<T> = catch { t ->
        val firestoreEx = unwrapFirestoreException(t)
        if (t is CancellationException && firestoreEx == null) {
            throw t
        }
        val effective = firestoreEx ?: t
        FirestoreErrorHandler.logFirestoreError(effective, OperationType.LIST, path)
        _syncStatus.update {
            it.copy(
                syncing = false,
                lastError = effective.localizedMessage ?: "تعذر المزامنة مع Firestore"
            )
        }
    }

    suspend fun ensureUserCloudProfiles(firebaseUser: FirebaseUser): Result<CloudPrivateUser> {
        val uid = firebaseUser.uid
        val privatePath = "users/$uid"
        val publicPath = "public_profiles/$uid"
        _syncStatus.update {
            it.copy(
                syncing = true,
                accountEmail = firebaseUser.email.orEmpty(),
                accountUid = uid,
                lastError = null
            )
        }
        return try {
            val isBootstrappedAdmin =
                firebaseUser.email?.equals("skandar.iraqi@gmail.com", ignoreCase = true) == true &&
                    firebaseUser.isEmailVerified
            val defaultRole = if (isBootstrappedAdmin) "مدير" else "مشارك"
            val displayName = firebaseUser.displayName?.trim().takeIf { !it.isNullOrBlank() }
                ?: firebaseUser.email?.substringBefore("@")
                ?: "مستخدم مَدَى سَدْف"
            val email = firebaseUser.email?.trim()?.lowercase() ?: "$uid@madasadaf.cloud"
            val handle = email.substringBefore("@")
                .lowercase()
                .replace(Regex("[^a-z0-9_.]"), "")
                .ifBlank { "user_${uid.take(6)}" }
            val colorIdx = (uid.hashCode().let { if (it < 0) -it else it }) % 6

            val privateRef = db.collection("users").document(uid)
            val privateSnap = privateRef.get().await()
            val privateProfile = if (!privateSnap.exists()) {
                val created = CloudPrivateUser(
                    uid = uid,
                    fullName = displayName,
                    username = handle,
                    email = email,
                    department = if (isBootstrappedAdmin) "الإدارة العليا والتطوير" else "أعضاء مَدَى سَدْف",
                    role = defaultRole,
                    avatarColorIndex = colorIdx,
                    statusEmoji = if (isBootstrappedAdmin) "🛡️" else "🟢",
                    statusText = if (isBootstrappedAdmin) "المدير العام والمطور" else "متصل عبر السحابة",
                    customLabel = if (isBootstrappedAdmin) "المدير العام والمطور" else ""
                )
                privateRef.set(created.toCreateMap()).await()
                created
            } else {
                val loaded = privateSnap.toObject(CloudPrivateUser::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: CloudPrivateUser(uid = uid, fullName = displayName, username = handle, email = email, role = defaultRole)
                if (isBootstrappedAdmin && loaded.role != "مدير") {
                    val upgraded = loaded.copy(
                        role = "مدير",
                        department = loaded.department.ifBlank { "الإدارة العليا والتطوير" },
                        customLabel = loaded.customLabel.ifBlank { "المدير العام والمطور" }
                    )
                    runCatching {
                        privateRef.update(
                            mapOf(
                                "role" to "مدير",
                                "customLabel" to upgraded.customLabel,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                    upgraded
                } else if (isBootstrappedAdmin && loaded.customLabel.isBlank()) {
                    loaded.copy(customLabel = "المدير العام والمطور")
                } else {
                    loaded
                }
            }

            val publicRef = db.collection("public_profiles").document(uid)
            val publicSnap = publicRef.get().await()
            if (!publicSnap.exists()) {
                val pub = CloudPublicProfile(
                    uid = uid,
                    fullName = privateProfile.fullName.ifBlank { displayName },
                    username = privateProfile.username.ifBlank { handle },
                    department = privateProfile.department.ifBlank { if (isBootstrappedAdmin) "الإدارة العليا والتطوير" else "أعضاء مَدَى سَدْف" },
                    bio = privateProfile.bio,
                    role = if (isBootstrappedAdmin) "مدير" else "مشارك",
                    avatarColorIndex = privateProfile.avatarColorIndex.coerceIn(0, 5),
                    statusEmoji = privateProfile.statusEmoji.ifBlank { if (isBootstrappedAdmin) "🛡️" else "🟢" },
                    statusText = privateProfile.statusText.ifBlank { "متصل عبر السحابة" },
                    customLabel = privateProfile.customLabel.ifBlank { if (isBootstrappedAdmin) "المدير العام والمطور" else "" },
                    active = true
                )
                publicRef.set(pub.toCreateMap()).await()
            } else if (isBootstrappedAdmin) {
                runCatching {
                    publicRef.update(
                        mapOf(
                            "role" to "مدير",
                            "customLabel" to privateProfile.customLabel.ifBlank { "المدير العام والمطور" },
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            // Record active device session in cloud
            val sessionId = sanitizeDocId("android_${Build.MODEL}_${uid.take(8)}")
            val sessionRef = db.collection("users").document(uid).collection("active_sessions").document(sessionId)
            val sessionSnap = sessionRef.get().await()
            if (!sessionSnap.exists()) {
                sessionRef.set(
                    CloudActiveSession(
                        ownerUid = uid,
                        deviceName = "${Build.MANUFACTURER} ${Build.MODEL}".trim().take(120),
                        platform = "Android (متصل بالسحابة)",
                        appVersion = "مَدَى سَدْف 2.0",
                        currentDevice = true,
                        lastActiveMillis = System.currentTimeMillis()
                    ).toCreateMap()
                ).await()
            } else {
                sessionRef.update(
                    mapOf(
                        "lastActiveMillis" to System.currentTimeMillis(),
                        "currentDevice" to true
                    )
                ).await()
            }

            _syncStatus.update {
                it.copy(
                    connected = true,
                    syncing = false,
                    lastSyncedAtMillis = System.currentTimeMillis(),
                    lastError = null
                )
            }
            Result.success(privateProfile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logFirestoreError(e, OperationType.WRITE, "$privatePath | $publicPath")
            _syncStatus.update {
                it.copy(syncing = false, lastError = e.localizedMessage ?: "خطأ في تهيئة الملف السحابي")
            }
            Result.failure(e)
        }
    }

    // -----------------------------------------------------------------------
    // Real-Time Scoped Firestore Snapshot Listeners
    // -----------------------------------------------------------------------

    fun observePublicProfiles(): Flow<List<CloudPublicProfile>> {
        val path = "public_profiles"
        return db.collection(path)
            .whereEqualTo("active", true)
            .snapshots()
            .map { snapshot ->
                val list = snapshot.documents.mapNotNull { doc ->
                    doc.toObject(CloudPublicProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                _syncStatus.update {
                    it.copy(
                        connected = true,
                        cloudProfilesCount = list.size,
                        lastSyncedAtMillis = System.currentTimeMillis()
                    )
                }
                list
            }
            .handleListenerErrors(path)
    }

    fun observeUserMeetings(uid: String): Flow<List<CloudMeeting>> {
        val path = "users/$uid/meetings"
        return db.collection("users").document(uid).collection("meetings")
            .snapshots()
            .map { snapshot ->
                val list = snapshot.documents.mapNotNull { doc ->
                    doc.toObject(CloudMeeting::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                _syncStatus.update {
                    it.copy(
                        connected = true,
                        cloudMeetingsCount = list.size,
                        lastSyncedAtMillis = System.currentTimeMillis()
                    )
                }
                list
            }
            .handleListenerErrors(path)
    }

    fun observePublicChannels(): Flow<List<CloudChannel>> {
        val path = "channels"
        return db.collection(path)
            .whereEqualTo("privateChannel", false)
            .snapshots()
            .map { snapshot ->
                val list = snapshot.documents.mapNotNull { doc ->
                    doc.toObject(CloudChannel::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                _syncStatus.update {
                    it.copy(
                        connected = true,
                        cloudChannelsCount = list.size,
                        lastSyncedAtMillis = System.currentTimeMillis()
                    )
                }
                list
            }
            .handleListenerErrors(path)
    }

    fun observeDirectMessages(uid: String): Flow<List<CloudDirectMessage>> {
        val path = "direct_messages"
        return db.collection(path)
            .whereArrayContains("participantUids", uid)
            .snapshots()
            .map { snapshot ->
                val list = snapshot.documents.mapNotNull { doc ->
                    doc.toObject(CloudDirectMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                _syncStatus.update {
                    it.copy(
                        connected = true,
                        cloudMessagesCount = list.size,
                        lastSyncedAtMillis = System.currentTimeMillis()
                    )
                }
                list
            }
            .handleListenerErrors(path)
    }

    fun observeUserSavedMessages(uid: String): Flow<List<CloudSavedMessage>> {
        val path = "users/$uid/saved_messages"
        return db.collection("users").document(uid).collection("saved_messages")
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(CloudSavedMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
            }
            .handleListenerErrors(path)
    }

    fun observeUserSupportTickets(uid: String): Flow<List<CloudSupportTicket>> {
        val path = "users/$uid/support_tickets"
        return db.collection("users").document(uid).collection("support_tickets")
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(CloudSupportTicket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
            }
            .handleListenerErrors(path)
    }

    fun observeChannelPosts(channelInviteCode: String): Flow<List<CloudChannelPost>> {
        val chDocId = sanitizeDocId(channelInviteCode)
        val path = "channels/$chDocId/posts"
        return db.collection("channels").document(chDocId).collection("posts")
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(CloudChannelPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
            }
            .handleListenerErrors(path)
    }

    fun observePostComments(channelInviteCode: String, post: ChannelPostEntity): Flow<List<CloudPostComment>> {
        val chDocId = sanitizeDocId(channelInviteCode)
        val postDocId = deterministicPostDocId(post.authorName, post.content, post.linkedRoomCode)
        val path = "channels/$chDocId/posts/$postDocId/comments"
        return db.collection("channels").document(chDocId)
            .collection("posts").document(postDocId)
            .collection("comments")
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(CloudPostComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
            }
            .handleListenerErrors(path)
    }

    fun observeCallLogs(uid: String): Flow<List<CloudCallLog>> {
        val path = "call_logs"
        return db.collection(path)
            .whereArrayContains("participantUids", uid)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(CloudCallLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
            }
            .handleListenerErrors(path)
    }

    suspend fun updatePresenceHeartbeat(isOnline: Boolean, hideOnlineStatus: Boolean = false): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val publicPath = "public_profiles/$uid"
        return try {
            val emoji = when {
                hideOnlineStatus -> "⚪"
                isOnline -> "🟢"
                else -> "🕒"
            }
            val text = when {
                hideOnlineStatus -> "آخر ظهور مخفي"
                isOnline -> "متصل الآن"
                else -> "آخر ظهور مؤخراً"
            }
            db.collection("public_profiles").document(uid).update(
                mapOf(
                    "statusEmoji" to emoji,
                    "statusText" to text,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logFirestoreError(e, OperationType.UPDATE, publicPath)
            Result.failure(e)
        }
    }

    // -----------------------------------------------------------------------
    // Cloud Write Operations (Result<Unit> + Server Timestamps + Rules Parity)
    // -----------------------------------------------------------------------

    suspend fun syncUserProfileToCloud(user: UserEntity): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val privatePath = "users/$uid"
        val publicPath = "public_profiles/$uid"
        return try {
            val privateRef = db.collection("users").document(uid)
            val publicRef = db.collection("public_profiles").document(uid)

            val currentFirebaseEmail = Firebase.auth.currentUser?.email ?: user.email
            val isDeveloperAdmin = currentFirebaseEmail.equals("skandar.iraqi@gmail.com", ignoreCase = true)
            val effectiveCloudRole = if (isDeveloperAdmin) "مدير" else "مشارك"

            val privateModel = CloudPrivateUser(
                uid = uid,
                fullName = user.fullName,
                username = user.username,
                email = currentFirebaseEmail,
                phone = user.phone,
                bio = user.bio,
                department = user.department,
                role = effectiveCloudRole,
                avatarColorIndex = user.avatarColorIndex,
                statusEmoji = user.statusEmoji,
                statusText = user.statusText,
                customLabel = user.customLabel.ifBlank { if (isDeveloperAdmin) "المدير العام والمطور" else "" },
                phoneVisibility = user.phoneVisibility,
                lastSeenVisibility = user.lastSeenVisibility,
                callsVisibility = user.callsVisibility,
                groupInviteVisibility = user.groupInviteVisibility,
                twoStepEnabled = user.twoStepEnabled,
                twoStepHint = user.twoStepHint,
                e2eKeyFingerprint = user.e2eKeyFingerprint
            )
            if (privateRef.get().await().exists()) {
                privateRef.update(privateModel.toUpdateMap()).await()
            } else {
                privateRef.set(privateModel.toCreateMap()).await()
            }

            val publicModel = CloudPublicProfile(
                uid = uid,
                fullName = user.fullName,
                username = user.username,
                department = user.department,
                bio = user.bio,
                role = effectiveCloudRole,
                avatarColorIndex = user.avatarColorIndex,
                statusEmoji = user.statusEmoji,
                statusText = user.statusText,
                customLabel = user.customLabel.ifBlank { if (isDeveloperAdmin) "المدير العام والمطور" else "" },
                active = user.isActive
            )
            if (publicRef.get().await().exists()) {
                publicRef.update(publicModel.toUpdateMap()).await()
            } else {
                publicRef.set(publicModel.toCreateMap()).await()
            }

            _syncStatus.update { it.copy(lastSyncedAtMillis = System.currentTimeMillis(), lastError = null) }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logFirestoreError(e, OperationType.UPDATE, "$privatePath | $publicPath")
            Result.failure(e)
        }
    }

    suspend fun upsertMeetingToCloud(meeting: MeetingEntity): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val docId = sanitizeDocId(meeting.roomCode)
        val path = "users/$uid/meetings/$docId"
        return try {
            val ref = db.collection("users").document(uid).collection("meetings").document(docId)
            val model = CloudMeeting(
                ownerUid = uid,
                title = meeting.title,
                description = meeting.description,
                roomCode = meeting.roomCode,
                jitsiRoomName = meeting.jitsiRoomName,
                meetingUrl = meeting.meetingUrl,
                category = meeting.category,
                hostName = meeting.hostName,
                scheduledAtMillis = meeting.scheduledAtMillis,
                durationMinutes = meeting.durationMinutes,
                status = meeting.status,
                reminderEnabled = meeting.reminderEnabled,
                passcode = meeting.passcode
            )
            if (ref.get().await().exists()) {
                ref.update(model.toUpdateMap()).await()
            } else {
                ref.set(model.toCreateMap()).await()
            }
            _syncStatus.update { it.copy(lastSyncedAtMillis = System.currentTimeMillis(), lastError = null) }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateMeetingStatusInCloud(roomCode: String, status: String): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val docId = sanitizeDocId(roomCode)
        val path = "users/$uid/meetings/$docId"
        return try {
            val ref = db.collection("users").document(uid).collection("meetings").document(docId)
            if (ref.get().await().exists()) {
                ref.update(
                    mapOf(
                        "status" to if (status in listOf("قادم", "مباشر", "مكتمل")) status else "قادم",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMeetingFromCloud(roomCode: String): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val docId = sanitizeDocId(roomCode)
        val path = "users/$uid/meetings/$docId"
        return try {
            db.collection("users").document(uid).collection("meetings").document(docId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveChannelToCloud(channel: ChannelEntity): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val docId = sanitizeDocId(channel.inviteCode.ifBlank { "ch_${channel.id}" })
        val path = "channels/$docId"
        return try {
            val ref = db.collection("channels").document(docId)
            val model = CloudChannel(
                ownerUid = uid,
                name = channel.name,
                description = channel.description,
                category = channel.category,
                folderTag = channel.folderTag,
                privateChannel = channel.isPrivate,
                broadcastOnly = channel.isBroadcastOnly,
                slowModeSeconds = channel.slowModeSeconds,
                inviteCode = channel.inviteCode.ifBlank { docId },
                createdBy = channel.createdBy,
                memberUids = listOf(uid)
            )
            if (!ref.get().await().exists()) {
                ref.set(model.toCreateMap()).await()
            }
            _syncStatus.update { it.copy(lastSyncedAtMillis = System.currentTimeMillis(), lastError = null) }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun publishChannelPostToCloud(channelInviteCode: String, post: ChannelPostEntity): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val chDocId = sanitizeDocId(channelInviteCode)
        val postDocId = deterministicPostDocId(post.authorName, post.content, post.linkedRoomCode)
        val path = "channels/$chDocId/posts/$postDocId"
        return try {
            val chRef = db.collection("channels").document(chDocId)
            if (!chRef.get().await().exists()) return Result.success(Unit)
            val model = CloudChannelPost(
                channelId = chDocId,
                authorUid = uid,
                authorName = post.authorName,
                authorRole = post.authorRole,
                content = post.content,
                attachedFileName = post.attachedFileName,
                linkedRoomCode = post.linkedRoomCode,
                pinned = post.isPinned,
                silent = post.isSilent,
                viewsCount = post.viewsCount,
                reactionsSummary = post.reactionsSummary,
                likesCount = post.likesCount
            )
            chRef.collection("posts").document(postDocId).set(model.toCreateMap()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveBookmarkToCloud(saved: SavedMessageEntity): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val docId = sanitizeDocId("sav_${System.currentTimeMillis()}_${saved.id}")
        val path = "users/$uid/saved_messages/$docId"
        return try {
            val model = CloudSavedMessage(
                ownerUid = uid,
                title = saved.title,
                content = saved.content,
                sourceLabel = saved.sourceLabel,
                linkedRoomCode = saved.linkedRoomCode
            )
            db.collection("users").document(uid).collection("saved_messages").document(docId)
                .set(model.toCreateMap()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveSupportTicketToCloud(ticket: SupportTicketEntity): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val docId = sanitizeDocId("tkt_${System.currentTimeMillis()}_${ticket.id}")
        val path = "users/$uid/support_tickets/$docId"
        return try {
            val model = CloudSupportTicket(
                ownerUid = uid,
                userName = ticket.userName,
                subject = ticket.subject,
                category = ticket.category,
                message = ticket.message,
                status = "مفتوحة",
                adminReply = ""
            )
            db.collection("users").document(uid).collection("support_tickets").document(docId)
                .set(model.toCreateMap()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun sendDirectMessageToCloud(
        receiverUid: String,
        senderName: String,
        content: String,
        messageType: String = "text",
        attachedFileName: String? = null,
        callRoomCode: String? = null,
        videoCall: Boolean = false,
        replyToSnippet: String? = null,
        expiresAtMillis: Long = 0L,
        voiceAudioBase64: String? = null,
        voiceDurationSec: Long = 0L
    ): Result<Unit> {
        val senderUid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val cleanReceiver = receiverUid.ifBlank { return Result.success(Unit) }
        val sorted = listOf(senderUid, cleanReceiver).sorted()
        val convKey = "${sorted[0]}_${sorted[1]}"
        val docId = sanitizeDocId("dm_${System.currentTimeMillis()}_${senderUid.take(6)}")
        val path = "direct_messages/$docId"
        return try {
            val model = CloudDirectMessage(
                conversationKey = convKey,
                participantUids = listOf(senderUid, cleanReceiver),
                senderUid = senderUid,
                receiverUid = cleanReceiver,
                senderName = senderName,
                content = content,
                messageType = messageType,
                attachedFileName = attachedFileName,
                callRoomCode = callRoomCode,
                videoCall = videoCall,
                read = false,
                replyToSnippet = replyToSnippet,
                expiresAtMillis = expiresAtMillis,
                voiceAudioBase64 = voiceAudioBase64,
                voiceDurationSec = voiceDurationSec
            )
            db.collection("direct_messages").document(docId).set(model.toCreateMap()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun syncCallLogToCloud(
        calleeUid: String,
        callerName: String,
        calleeName: String,
        roomCode: String,
        videoCall: Boolean
    ): Result<Unit> {
        val callerUid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val cleanCallee = calleeUid.ifBlank { return Result.success(Unit) }
        val docId = sanitizeDocId("call_${System.currentTimeMillis()}_${callerUid.take(6)}")
        val path = "call_logs/$docId"
        return try {
            val model = CloudCallLog(
                participantUids = listOf(callerUid, cleanCallee),
                callerUid = callerUid,
                calleeUid = cleanCallee,
                callerName = callerName,
                calleeName = calleeName,
                roomCode = roomCode,
                videoCall = videoCall,
                status = "صادرة"
            )
            db.collection("call_logs").document(docId).set(model.toCreateMap()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun syncSessionToCloud(session: ActiveSessionEntity): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val docId = sanitizeDocId("sess_${session.id}_${session.platform}")
        val path = "users/$uid/active_sessions/$docId"
        return try {
            val model = CloudActiveSession(
                ownerUid = uid,
                deviceName = session.deviceName,
                platform = session.platform,
                appVersion = session.appVersion,
                currentDevice = session.isCurrentDevice,
                lastActiveMillis = session.lastActiveMillis
            )
            db.collection("users").document(uid).collection("active_sessions").document(docId)
                .set(model.toCreateMap()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    /**
     * Permanently deletes the signed-in user's Firestore private profile, public profile,
     * subcollections (active_sessions, saved_messages), and Firebase Auth account when allowed.
     */
    suspend fun deleteCurrentUserCloudAccount(): Result<Unit> {
        val currentUser = Firebase.auth.currentUser ?: return Result.success(Unit)
        val uid = currentUser.uid
        return try {
            val sessionsSnap = db.collection("users").document(uid).collection("active_sessions").get().await()
            sessionsSnap.documents.forEach { doc -> runCatching { doc.reference.delete().await() } }

            val savedSnap = db.collection("users").document(uid).collection("saved_messages").get().await()
            savedSnap.documents.forEach { doc -> runCatching { doc.reference.delete().await() } }

            runCatching { db.collection("public_profiles").document(uid).delete().await() }
            runCatching { db.collection("users").document(uid).delete().await() }
            runCatching { currentUser.delete().await() }
            resetSyncStatus()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logFirestoreError(e, OperationType.DELETE, "users/$uid")
            Result.failure(e)
        }
    }

    // -----------------------------------------------------------------------
    // Cloud Ads, Community Donations, App Config & Web Pairing Sync
    // -----------------------------------------------------------------------

    fun observeCloudAdCampaigns(): Flow<List<CloudAdCampaign>> {
        val path = "ad_campaigns"
        return db.collection(path)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(CloudAdCampaign::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
            }
            .handleListenerErrors(path)
    }

    suspend fun syncAdCampaignToCloud(campaign: AdCampaignEntity): Result<Unit> {
        runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val docId = sanitizeDocId("ad_${campaign.placement}_${campaign.title.hashCode()}")
        val path = "ad_campaigns/$docId"
        return try {
            val model = CloudAdCampaign(
                title = campaign.title,
                subtitle = campaign.subtitle,
                ctaText = campaign.ctaText,
                targetUrl = campaign.targetUrl,
                sponsorName = campaign.sponsorName,
                networkSource = campaign.networkSource,
                externalUnitId = campaign.externalUnitId,
                placement = campaign.placement,
                accentStyle = campaign.accentStyle,
                priority = campaign.priority,
                active = campaign.isActive,
                impressionsCount = campaign.impressionsCount,
                clicksCount = campaign.clicksCount
            )
            db.collection("ad_campaigns").document(docId).set(model.toWriteMap()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAdCampaignFromCloud(campaign: AdCampaignEntity): Result<Unit> {
        runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val docId = sanitizeDocId("ad_${campaign.placement}_${campaign.title.hashCode()}")
        val path = "ad_campaigns/$docId"
        return try {
            db.collection("ad_campaigns").document(docId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeCloudDonationChannels(): Flow<List<CloudDonationChannel>> {
        val path = "donation_channels"
        return db.collection(path)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(CloudDonationChannel::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
            }
            .handleListenerErrors(path)
    }

    suspend fun syncDonationChannelToCloud(channel: DonationChannelEntity): Result<Unit> {
        runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val docId = sanitizeDocId("don_${channel.name.hashCode()}_${channel.accountNumberOrHandle.hashCode()}")
        val path = "donation_channels/$docId"
        return try {
            val model = CloudDonationChannel(
                name = channel.name,
                accountNumberOrHandle = channel.accountNumberOrHandle,
                recipientName = channel.recipientName,
                instructions = channel.instructions,
                externalLink = channel.externalLink,
                iconTag = channel.iconTag,
                active = channel.isActive
            )
            db.collection("donation_channels").document(docId).set(model.toWriteMap()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeCloudDonationPledges(): Flow<List<CloudDonationPledge>> {
        val path = "donation_pledges"
        return db.collection(path)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(CloudDonationPledge::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
            }
            .handleListenerErrors(path)
    }

    suspend fun syncDonationPledgeToCloud(pledge: DonationPledgeEntity): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val docId = sanitizeDocId("pledge_${System.currentTimeMillis()}_${uid.take(6)}")
        val path = "donation_pledges/$docId"
        return try {
            val model = CloudDonationPledge(
                ownerUid = uid,
                supporterName = pledge.supporterName,
                amountUsd = pledge.amountUsd,
                channelName = pledge.channelName,
                note = pledge.note,
                anonymous = pledge.isAnonymous
            )
            db.collection("donation_pledges").document(docId).set(model.toCreateMap()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeCloudOfficialWebUrl(): Flow<String?> {
        val path = "app_config/official_web"
        return db.collection("app_config").document("official_web")
            .snapshots()
            .map { snap ->
                snap.getString("officialWebUrl")?.takeIf { it.startsWith("https://") }
            }
            .handleListenerErrors(path)
    }

    suspend fun syncOfficialWebUrlToCloud(httpsUrl: String): Result<Unit> {
        runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val path = "app_config/official_web"
        return try {
            db.collection("app_config").document("official_web")
                .set(
                    mapOf(
                        "officialWebUrl" to httpsUrl.trim().trimEnd('/'),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun publishWebPairingCodeToCloud(
        code: String,
        displayName: String,
        officialWebUrl: String
    ): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val docId = sanitizeDocId("pair_$uid")
        val path = "web_pairing_codes/$docId"
        return try {
            val model = CloudWebPairingCode(
                ownerUid = uid,
                code = code,
                displayName = displayName,
                officialWebUrl = officialWebUrl,
                deviceLabel = "${Build.MANUFACTURER} ${Build.MODEL}".trim().take(120),
                active = true
            )
            db.collection("web_pairing_codes").document(docId).set(model.toWriteMap()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // -----------------------------------------------------------------------
    // 24-Hour Social Stories, Channel Post Comments, Blocked Users & UGC Reports
    // -----------------------------------------------------------------------

    fun observeCloudStories(): Flow<List<CloudSocialStory>> {
        val path = "stories"
        return db.collection(path)
            .snapshots()
            .map { snapshot ->
                val now = System.currentTimeMillis()
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(CloudSocialStory::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.filter { it.expiresAtMillis > now }
            }
            .handleListenerErrors(path)
    }

    suspend fun publishStoryToCloud(story: SocialStoryEntity): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val docId = sanitizeDocId("story_${System.currentTimeMillis()}_${uid.take(6)}")
        val path = "stories/$docId"
        return try {
            val model = CloudSocialStory(
                authorUid = uid,
                authorName = story.authorName,
                authorAvatarColorIndex = story.authorAvatarColorIndex,
                authorBadge = story.authorBadge,
                caption = story.caption,
                emoji = story.emoji,
                backgroundStyle = story.backgroundStyle,
                viewsCount = story.viewsCount.coerceAtLeast(1),
                likesCount = story.likesCount.coerceAtLeast(0),
                expiresAtMillis = story.expiresAtMillis
            )
            db.collection("stories").document(docId).set(model.toCreateMap()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun publishPostCommentToCloud(
        channelInviteCode: String,
        post: ChannelPostEntity,
        comment: PostCommentEntity
    ): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val chDocId = sanitizeDocId(channelInviteCode)
        val postDocId = deterministicPostDocId(post.authorName, post.content, post.linkedRoomCode)
        val commentDocId = sanitizeDocId("cmt_${System.currentTimeMillis()}_${uid.take(6)}")
        val path = "channels/$chDocId/posts/$postDocId/comments/$commentDocId"
        return try {
            val chRef = db.collection("channels").document(chDocId)
            if (!chRef.get().await().exists()) return Result.success(Unit)
            val model = CloudPostComment(
                channelId = chDocId,
                postId = postDocId,
                authorUid = uid,
                authorName = comment.authorName,
                authorRole = comment.authorRole,
                content = comment.content
            )
            chRef.collection("posts").document(postDocId)
                .collection("comments").document(commentDocId)
                .set(model.toCreateMap()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun syncBlockedUserToCloud(
        blockedUid: String,
        blockedUserName: String,
        reason: String
    ): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val cleanBlocked = sanitizeDocId(blockedUid)
        val path = "users/$uid/blocked_users/$cleanBlocked"
        return try {
            val model = CloudBlockedUser(
                ownerUid = uid,
                blockedUid = cleanBlocked,
                blockedUserName = blockedUserName,
                reason = reason
            )
            db.collection("users").document(uid)
                .collection("blocked_users").document(cleanBlocked)
                .set(model.toCreateMap()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun removeBlockedUserFromCloud(blockedUid: String): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val cleanBlocked = sanitizeDocId(blockedUid)
        val path = "users/$uid/blocked_users/$cleanBlocked"
        return try {
            db.collection("users").document(uid)
                .collection("blocked_users").document(cleanBlocked)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeCloudContentReports(): Flow<List<CloudContentReport>> {
        val path = "content_reports"
        return db.collection(path)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(CloudContentReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
            }
            .handleListenerErrors(path)
    }

    suspend fun submitContentReportToCloud(report: ContentReportEntity): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val docId = sanitizeDocId("rep_${System.currentTimeMillis()}_${uid.take(6)}")
        val path = "content_reports/$docId"
        return try {
            val model = CloudContentReport(
                reporterUid = uid,
                reporterName = report.reporterName,
                targetType = report.targetType,
                targetId = report.targetId.toString(),
                targetOwnerName = report.targetOwnerName,
                contentSnippet = report.contentSnippet,
                reason = report.reason,
                status = "قيد المراجعة",
                adminNotes = ""
            )
            db.collection("content_reports").document(docId).set(model.toCreateMap()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    companion object {
        fun deterministicPostDocId(
            authorName: String,
            content: String,
            linkedRoomCode: String?
        ): String {
            val raw = "${authorName.trim()}|${content.trim()}|${linkedRoomCode.orEmpty().trim()}"
            val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
            val hex = digest.joinToString("") { "%02x".format(it) }
            return "post_${hex.take(24)}"
        }
    }
}

