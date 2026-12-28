package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    @Query("SELECT * FROM users ORDER BY createdAtMillis DESC")
    fun observeAllUsers(): Flow<List<UserEntity>>

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    fun observeUserById(id: Long): Flow<UserEntity?>

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    suspend fun getUserById(id: Long): UserEntity?

    @Query("SELECT * FROM users WHERE LOWER(email) = LOWER(:email) LIMIT 1")
    suspend fun getUserByEmail(email: String): UserEntity?

    @Query("SELECT * FROM users WHERE LOWER(username) = LOWER(:username) LIMIT 1")
    suspend fun getUserByUsername(username: String): UserEntity?

    @Query("SELECT COUNT(*) FROM users")
    suspend fun countUsers(): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertUser(user: UserEntity): Long

    @Update
    suspend fun updateUser(user: UserEntity)

    @Query("DELETE FROM users WHERE id = :id")
    suspend fun deleteUserById(id: Long)
}

@Dao
interface MeetingDao {
    @Query("SELECT * FROM meetings ORDER BY scheduledAtMillis ASC")
    fun observeAllMeetings(): Flow<List<MeetingEntity>>

    @Query("SELECT * FROM meetings WHERE roomCode = :roomCode LIMIT 1")
    suspend fun getMeetingByRoomCode(roomCode: String): MeetingEntity?

    @Query("SELECT * FROM meetings WHERE id = :id LIMIT 1")
    suspend fun getMeetingById(id: Long): MeetingEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMeeting(meeting: MeetingEntity): Long

    @Update
    suspend fun updateMeeting(meeting: MeetingEntity)

    @Query("UPDATE meetings SET status = :status WHERE roomCode = :roomCode")
    suspend fun updateMeetingStatus(roomCode: String, status: String)

    @Query("UPDATE meetings SET passcode = :passcode WHERE roomCode = :roomCode")
    suspend fun updateMeetingPasscode(roomCode: String, passcode: String)

    @Query("DELETE FROM meetings WHERE id = :id")
    suspend fun deleteMeetingById(id: Long)
}

@Dao
interface ChatMessageDao {
    @Query("SELECT * FROM chat_messages WHERE roomCode = :roomCode ORDER BY timestampMillis ASC")
    fun observeMessagesForRoom(roomCode: String): Flow<List<ChatMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: ChatMessageEntity): Long

    @Query("DELETE FROM chat_messages WHERE roomCode = :roomCode")
    suspend fun clearRoomMessages(roomCode: String)
}

@Dao
interface NotificationDao {
    @Query("SELECT * FROM notifications ORDER BY createdAtMillis DESC")
    fun observeAllNotifications(): Flow<List<NotificationEntity>>

    @Query("SELECT COUNT(*) FROM notifications WHERE isRead = 0")
    fun observeUnreadCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotification(notification: NotificationEntity): Long

    @Query("UPDATE notifications SET isRead = 1")
    suspend fun markAllRead()

    @Query("DELETE FROM notifications")
    suspend fun clearAll()
}

@Dao
interface PollDao {
    @Query("SELECT * FROM meeting_polls WHERE roomCode = :roomCode ORDER BY createdAtMillis DESC")
    fun observePollsForRoom(roomCode: String): Flow<List<PollEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPoll(poll: PollEntity): Long

    @Update
    suspend fun updatePoll(poll: PollEntity)
}

@Dao
interface MeetingQuestionDao {
    @Query("SELECT * FROM meeting_questions WHERE roomCode = :roomCode ORDER BY isAnswered ASC, upvotes DESC, createdAtMillis DESC")
    fun observeQuestionsForRoom(roomCode: String): Flow<List<MeetingQuestionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuestion(question: MeetingQuestionEntity): Long

    @Update
    suspend fun updateQuestion(question: MeetingQuestionEntity)
}

@Dao
interface MeetingNoteDao {
    @Query("SELECT * FROM meeting_notes WHERE roomCode = :roomCode ORDER BY createdAtMillis DESC")
    fun observeNotesForRoom(roomCode: String): Flow<List<MeetingNoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(note: MeetingNoteEntity): Long

    @Update
    suspend fun updateNote(note: MeetingNoteEntity)

    @Query("DELETE FROM meeting_notes WHERE id = :id")
    suspend fun deleteNoteById(id: Long)
}

@Dao
interface ChannelDao {
    @Query("SELECT * FROM channels ORDER BY createdAtMillis ASC")
    fun observeAllChannels(): Flow<List<ChannelEntity>>

    @Query("SELECT * FROM channels WHERE id = :id LIMIT 1")
    suspend fun getChannelById(id: Long): ChannelEntity?

    @Query("SELECT COUNT(*) FROM channels")
    suspend fun countChannels(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChannel(channel: ChannelEntity): Long

    @Update
    suspend fun updateChannel(channel: ChannelEntity)

    @Query("DELETE FROM channels WHERE id = :id")
    suspend fun deleteChannelById(id: Long)
}

@Dao
interface ChannelPostDao {
    @Query("SELECT * FROM channel_posts WHERE channelId = :channelId ORDER BY createdAtMillis DESC")
    fun observePostsForChannel(channelId: Long): Flow<List<ChannelPostEntity>>

    @Query("SELECT * FROM channel_posts WHERE id = :id LIMIT 1")
    suspend fun getPostById(id: Long): ChannelPostEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPost(post: ChannelPostEntity): Long

    @Update
    suspend fun updatePost(post: ChannelPostEntity)

    @Query("UPDATE channel_posts SET likesCount = likesCount + 1 WHERE id = :id")
    suspend fun incrementLikes(id: Long)

    @Query("UPDATE channel_posts SET viewsCount = viewsCount + 1 WHERE channelId = :channelId")
    suspend fun incrementChannelViews(channelId: Long)

    @Query("DELETE FROM channel_posts WHERE id = :id")
    suspend fun deletePostById(id: Long)
}

@Dao
interface LibraryFileDao {
    @Query("SELECT * FROM library_files ORDER BY createdAtMillis DESC")
    fun observeAllFiles(): Flow<List<LibraryFileEntity>>

    @Query("SELECT * FROM library_files WHERE channelId = :channelId ORDER BY createdAtMillis DESC")
    fun observeFilesForChannel(channelId: Long): Flow<List<LibraryFileEntity>>

    @Query("SELECT * FROM library_files WHERE id = :id LIMIT 1")
    suspend fun getFileById(id: Long): LibraryFileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFile(file: LibraryFileEntity): Long

    @Query("DELETE FROM library_files WHERE id = :id")
    suspend fun deleteFileById(id: Long)
}

@Dao
interface RecordingDao {
    @Query("SELECT * FROM recordings ORDER BY createdAtMillis DESC")
    fun observeAllRecordings(): Flow<List<RecordingEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecording(recording: RecordingEntity): Long

    @Query("DELETE FROM recordings WHERE id = :id")
    suspend fun deleteRecordingById(id: Long)
}

@Dao
interface SavedMessageDao {
    @Query("SELECT * FROM saved_messages WHERE userId = :userId ORDER BY createdAtMillis DESC")
    fun observeSavedMessages(userId: Long): Flow<List<SavedMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSavedMessage(item: SavedMessageEntity): Long

    @Query("DELETE FROM saved_messages WHERE id = :id")
    suspend fun deleteSavedMessageById(id: Long)
}

@Dao
interface InviteLinkDao {
    @Query("SELECT * FROM invite_links ORDER BY createdAtMillis DESC")
    fun observeAllInviteLinks(): Flow<List<InviteLinkEntity>>

    @Query("SELECT * FROM invite_links WHERE UPPER(code) = UPPER(:code) LIMIT 1")
    suspend fun getByCode(code: String): InviteLinkEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInviteLink(link: InviteLinkEntity): Long

    @Update
    suspend fun updateInviteLink(link: InviteLinkEntity)

    @Query("DELETE FROM invite_links WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface AuditLogDao {
    @Query("SELECT * FROM audit_logs ORDER BY createdAtMillis DESC LIMIT 120")
    fun observeAuditLogs(): Flow<List<AuditLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: AuditLogEntity): Long

    @Query("DELETE FROM audit_logs")
    suspend fun clearLogs()
}

@Dao
interface UserFollowDao {
    @Query("SELECT * FROM user_follows")
    fun observeAllFollows(): Flow<List<UserFollowEntity>>

    @Query("SELECT followingId FROM user_follows WHERE followerId = :userId")
    fun observeFollowingIds(userId: Long): Flow<List<Long>>

    @Query("SELECT followerId FROM user_follows WHERE followingId = :userId")
    fun observeFollowerIds(userId: Long): Flow<List<Long>>

    @Query("SELECT EXISTS(SELECT 1 FROM user_follows WHERE followerId = :followerId AND followingId = :followingId)")
    suspend fun isFollowing(followerId: Long, followingId: Long): Boolean

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertFollow(follow: UserFollowEntity): Long

    @Query("DELETE FROM user_follows WHERE followerId = :followerId AND followingId = :followingId")
    suspend fun deleteFollow(followerId: Long, followingId: Long)
}

@Dao
interface DirectMessageDao {
    @Query("SELECT * FROM direct_messages WHERE conversationKey = :conversationKey ORDER BY createdAtMillis ASC")
    fun observeConversation(conversationKey: String): Flow<List<DirectMessageEntity>>

    @Query("SELECT * FROM direct_messages WHERE senderId = :userId OR receiverId = :userId ORDER BY createdAtMillis DESC")
    fun observeAllForUser(userId: Long): Flow<List<DirectMessageEntity>>

    @Query("SELECT COUNT(*) FROM direct_messages WHERE receiverId = :userId AND isRead = 0")
    fun observeUnreadCountForUser(userId: Long): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: DirectMessageEntity): Long

    @Update
    suspend fun updateMessage(message: DirectMessageEntity)

    @Query("UPDATE direct_messages SET isRead = 1 WHERE conversationKey = :conversationKey AND receiverId = :userId AND isRead = 0")
    suspend fun markConversationRead(conversationKey: String, userId: Long)

    @Query("DELETE FROM direct_messages WHERE id = :id")
    suspend fun deleteMessageById(id: Long)

    @Query("DELETE FROM direct_messages WHERE expiresAtMillis > 0 AND expiresAtMillis <= :nowMillis")
    suspend fun deleteExpiredMessages(nowMillis: Long = System.currentTimeMillis())
}

@Dao
interface CallLogDao {
    @Query("SELECT * FROM call_logs WHERE callerId = :userId OR calleeId = :userId ORDER BY createdAtMillis DESC LIMIT 80")
    fun observeCallsForUser(userId: Long): Flow<List<CallLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCall(call: CallLogEntity): Long

    @Query("DELETE FROM call_logs WHERE id = :id")
    suspend fun deleteCallById(id: Long)
}

@Dao
interface SupportTicketDao {
    @Query("SELECT * FROM support_tickets ORDER BY createdAtMillis DESC")
    fun observeAllTickets(): Flow<List<SupportTicketEntity>>

    @Query("SELECT * FROM support_tickets WHERE userId = :userId ORDER BY createdAtMillis DESC")
    fun observeTicketsForUser(userId: Long): Flow<List<SupportTicketEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTicket(ticket: SupportTicketEntity): Long

    @Update
    suspend fun updateTicket(ticket: SupportTicketEntity)

    @Query("DELETE FROM support_tickets WHERE id = :id")
    suspend fun deleteTicketById(id: Long)
}

@Dao
interface ActiveSessionDao {
    @Query("SELECT * FROM active_sessions WHERE userId = :userId ORDER BY isCurrentDevice DESC, lastActiveMillis DESC")
    fun observeSessionsForUser(userId: Long): Flow<List<ActiveSessionEntity>>

    @Query("SELECT COUNT(*) FROM active_sessions WHERE userId = :userId")
    suspend fun countSessionsForUser(userId: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: ActiveSessionEntity): Long

    @Query("DELETE FROM active_sessions WHERE id = :id")
    suspend fun terminateSessionById(id: Long)

    @Query("DELETE FROM active_sessions WHERE userId = :userId AND isCurrentDevice = 0")
    suspend fun terminateOtherSessions(userId: Long)

    @Query("DELETE FROM active_sessions WHERE userId = :userId")
    suspend fun deleteAllForUser(userId: Long)
}

@Dao
interface AdCampaignDao {
    @Query("SELECT * FROM ad_campaigns ORDER BY priority DESC, createdAtMillis DESC")
    fun observeAllCampaigns(): Flow<List<AdCampaignEntity>>

    @Query("SELECT COUNT(*) FROM ad_campaigns")
    suspend fun countCampaigns(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCampaign(campaign: AdCampaignEntity): Long

    @Update
    suspend fun updateCampaign(campaign: AdCampaignEntity)

    @Query("UPDATE ad_campaigns SET impressionsCount = impressionsCount + 1 WHERE id = :id")
    suspend fun incrementImpressions(id: Long)

    @Query("UPDATE ad_campaigns SET clicksCount = clicksCount + 1 WHERE id = :id")
    suspend fun incrementClicks(id: Long)

    @Query("DELETE FROM ad_campaigns WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface DonationDao {
    @Query("SELECT * FROM donation_channels ORDER BY createdAtMillis ASC")
    fun observeAllChannels(): Flow<List<DonationChannelEntity>>

    @Query("SELECT COUNT(*) FROM donation_channels")
    suspend fun countChannels(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChannel(channel: DonationChannelEntity): Long

    @Update
    suspend fun updateChannel(channel: DonationChannelEntity)

    @Query("DELETE FROM donation_channels WHERE id = :id")
    suspend fun deleteChannelById(id: Long)

    @Query("SELECT * FROM donation_pledges ORDER BY createdAtMillis DESC LIMIT 60")
    fun observeAllPledges(): Flow<List<DonationPledgeEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPledge(pledge: DonationPledgeEntity): Long

    @Query("DELETE FROM donation_pledges WHERE id = :id")
    suspend fun deletePledgeById(id: Long)
}

@Dao
interface SocialStoryDao {
    @Query("SELECT * FROM social_stories ORDER BY createdAtMillis DESC LIMIT 60")
    fun observeAllStories(): Flow<List<SocialStoryEntity>>

    @Query("SELECT COUNT(*) FROM social_stories")
    suspend fun countStories(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStory(story: SocialStoryEntity): Long

    @Query("UPDATE social_stories SET viewsCount = viewsCount + 1, isViewedByMe = 1 WHERE id = :id")
    suspend fun markViewed(id: Long)

    @Query("UPDATE social_stories SET likesCount = likesCount + 1 WHERE id = :id")
    suspend fun incrementLike(id: Long)

    @Query("DELETE FROM social_stories WHERE id = :id")
    suspend fun deleteStoryById(id: Long)
}

@Dao
interface PostCommentDao {
    @Query("SELECT * FROM post_comments ORDER BY createdAtMillis ASC")
    fun observeAllComments(): Flow<List<PostCommentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertComment(comment: PostCommentEntity): Long

    @Query("DELETE FROM post_comments WHERE id = :id")
    suspend fun deleteCommentById(id: Long)
}

@Dao
interface BlockedUserDao {
    @Query("SELECT * FROM blocked_users WHERE blockerUserId = :userId ORDER BY createdAtMillis DESC")
    fun observeBlockedForUser(userId: Long): Flow<List<BlockedUserEntity>>

    @Query("SELECT blockedUserId FROM blocked_users WHERE blockerUserId = :userId")
    fun observeBlockedIdsForUser(userId: Long): Flow<List<Long>>

    @Query("SELECT EXISTS(SELECT 1 FROM blocked_users WHERE blockerUserId = :blockerId AND blockedUserId = :blockedId)")
    suspend fun isBlocked(blockerId: Long, blockedId: Long): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBlock(block: BlockedUserEntity): Long

    @Query("DELETE FROM blocked_users WHERE blockerUserId = :blockerId AND blockedUserId = :blockedId")
    suspend fun deleteBlock(blockerId: Long, blockedId: Long)
}

@Dao
interface ContentReportDao {
    @Query("SELECT * FROM content_reports ORDER BY createdAtMillis DESC LIMIT 200")
    fun observeAllReports(): Flow<List<ContentReportEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReport(report: ContentReportEntity): Long

    @Update
    suspend fun updateReport(report: ContentReportEntity)

    @Query("DELETE FROM content_reports WHERE id = :id")
    suspend fun deleteReportById(id: Long)
}

@Dao
interface ChatThreadSettingDao {
    @Query("SELECT * FROM chat_thread_settings WHERE userId = :userId")
    fun observeSettingsForUser(userId: Long): Flow<List<ChatThreadSettingEntity>>

    @Query("SELECT * FROM chat_thread_settings WHERE userId = :userId AND peerId = :peerId LIMIT 1")
    suspend fun getSetting(userId: Long, peerId: Long): ChatThreadSettingEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSetting(setting: ChatThreadSettingEntity): Long
}

@Dao
interface AttendanceDao {
    @Query("SELECT * FROM attendance_sessions WHERE roomCode = :roomCode ORDER BY joinedAtMillis ASC")
    suspend fun getSessionsForRoom(roomCode: String): List<AttendanceSessionEntity>

    @Query("SELECT * FROM attendance_sessions WHERE roomCode = :roomCode ORDER BY joinedAtMillis ASC")
    fun observeSessionsForRoom(roomCode: String): Flow<List<AttendanceSessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: AttendanceSessionEntity): Long

    @Update
    suspend fun updateSession(session: AttendanceSessionEntity)

    @Query("SELECT * FROM attendance_sessions WHERE roomCode = :roomCode AND userId = :userId AND leftAtMillis = 0 ORDER BY joinedAtMillis DESC LIMIT 1")
    suspend fun getOpenSessionForUser(roomCode: String, userId: Long): AttendanceSessionEntity?

    @Query("SELECT * FROM attendance_reports ORDER BY createdAtMillis DESC")
    fun observeAllReports(): Flow<List<AttendanceReportEntity>>

    @Query("SELECT * FROM attendance_reports WHERE channelId = :channelId ORDER BY createdAtMillis DESC")
    fun observeReportsForChannel(channelId: Long): Flow<List<AttendanceReportEntity>>

    @Query("SELECT * FROM attendance_reports WHERE id = :id LIMIT 1")
    suspend fun getReportById(id: Long): AttendanceReportEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReport(report: AttendanceReportEntity): Long

    @Update
    suspend fun updateReport(report: AttendanceReportEntity)

    @Query("DELETE FROM attendance_reports WHERE id = :id")
    suspend fun deleteReportById(id: Long)
}





