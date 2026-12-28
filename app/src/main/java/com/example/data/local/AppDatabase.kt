package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        UserEntity::class,
        MeetingEntity::class,
        ChatMessageEntity::class,
        NotificationEntity::class,
        PollEntity::class,
        MeetingQuestionEntity::class,
        MeetingNoteEntity::class,
        ChannelEntity::class,
        ChannelPostEntity::class,
        LibraryFileEntity::class,
        RecordingEntity::class,
        SavedMessageEntity::class,
        InviteLinkEntity::class,
        AuditLogEntity::class,
        UserFollowEntity::class,
        DirectMessageEntity::class,
        CallLogEntity::class,
        SupportTicketEntity::class,
        ActiveSessionEntity::class,
        AdCampaignEntity::class,
        DonationChannelEntity::class,
        DonationPledgeEntity::class,
        SocialStoryEntity::class,
        PostCommentEntity::class,
        BlockedUserEntity::class,
        ContentReportEntity::class,
        ChatThreadSettingEntity::class,
        AttendanceSessionEntity::class,
        AttendanceReportEntity::class
    ],
    version = 11,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun meetingDao(): MeetingDao
    abstract fun chatMessageDao(): ChatMessageDao
    abstract fun notificationDao(): NotificationDao
    abstract fun pollDao(): PollDao
    abstract fun meetingQuestionDao(): MeetingQuestionDao
    abstract fun meetingNoteDao(): MeetingNoteDao
    abstract fun channelDao(): ChannelDao
    abstract fun channelPostDao(): ChannelPostDao
    abstract fun libraryFileDao(): LibraryFileDao
    abstract fun recordingDao(): RecordingDao
    abstract fun savedMessageDao(): SavedMessageDao
    abstract fun inviteLinkDao(): InviteLinkDao
    abstract fun auditLogDao(): AuditLogDao
    abstract fun userFollowDao(): UserFollowDao
    abstract fun directMessageDao(): DirectMessageDao
    abstract fun callLogDao(): CallLogDao
    abstract fun supportTicketDao(): SupportTicketDao
    abstract fun activeSessionDao(): ActiveSessionDao
    abstract fun adCampaignDao(): AdCampaignDao
    abstract fun donationDao(): DonationDao
    abstract fun socialStoryDao(): SocialStoryDao
    abstract fun postCommentDao(): PostCommentDao
    abstract fun blockedUserDao(): BlockedUserDao
    abstract fun contentReportDao(): ContentReportDao
    abstract fun chatThreadSettingDao(): ChatThreadSettingDao
    abstract fun attendanceDao(): AttendanceDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "liqaa_local_db"
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
