package com.example.ui.state

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import android.os.Build
import com.example.data.cloud.CloudSyncStatus
import com.example.data.cloud.FirestoreCloudRepository
import com.example.data.cloud.GoogleAuthManager
import com.example.data.cloud.NetworkConnectivityMonitor
import com.example.data.local.AccentPalette
import com.google.firebase.auth.FirebaseUser
import com.example.data.local.ActiveSessionEntity
import com.example.data.local.AdCampaignEntity
import com.example.data.local.AdNetworkSettings
import com.example.data.local.AppearanceSettings
import com.example.data.local.AttendanceReportEntity
import com.example.data.local.AuditLogEntity
import com.example.data.local.BlockedUserEntity
import com.example.data.local.CallLogEntity
import com.example.data.local.ChannelEntity
import com.example.data.local.ChannelPostEntity
import com.example.data.local.ChatMessageEntity
import com.example.data.local.ChatThreadSettingEntity
import com.example.data.local.ContentReportEntity
import com.example.data.local.DirectMessageEntity
import com.example.data.local.DonationChannelEntity
import com.example.data.local.DonationGoalSettings
import com.example.data.local.DonationPledgeEntity
import com.example.data.local.InviteLinkEntity
import com.example.data.local.LibraryFileEntity
import com.example.data.local.MeetingEntity
import com.example.data.local.MeetingNoteEntity
import com.example.data.local.MeetingQuestionEntity
import com.example.data.local.NotificationEntity
import com.example.data.local.PasswordHasher
import com.example.data.local.PollEntity
import com.example.data.local.PostCommentEntity
import com.example.data.local.RecordingEntity
import com.example.data.local.SavedMessageEntity
import com.example.data.local.SecuritySettings
import com.example.data.local.SocialStoryEntity
import com.example.data.local.SupportTicketEntity
import com.example.data.local.ThemeMode
import com.example.data.local.UserEntity
import com.example.data.local.UserFollowEntity
import com.example.data.local.WorkspacePolicies
import com.example.data.repository.LiqaaRepository
import com.example.media.LocalLibraryFileHelper
import com.example.media.MeetingAudioRecorder
import com.example.media.RecordingAudioPlayer
import com.example.media.VoiceNoteCodec
import com.example.meeting.JitsiHtmlBuilder
import com.example.meeting.PreJoinConfig
import com.example.meeting.VideoQualityPreset
import com.example.data.local.DEFAULT_MEETING_SERVER_DOMAIN
import com.example.data.local.DEFAULT_OFFICIAL_WEB_URL
import com.example.notifications.NotificationHelper
import com.example.ui.components.SafeUrlHelper
import com.example.webapp.LocalWebAppServer
import java.security.SecureRandom
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class AttendeeUiModel(
    val id: String,
    val displayName: String,
    val roleLabel: String,
    val isLocal: Boolean = false,
    val isAudioMuted: Boolean = false,
    val isVideoMuted: Boolean = false,
    val isHandRaised: Boolean = false,
    val isOnStage: Boolean = true,
    val handRaisedAtMillis: Long = 0L
)

data class BreakoutRoomModel(
    val id: String,
    val name: String,
    val jitsiSubRoomName: String
)

data class FloatingReaction(
    val id: Long,
    val emoji: String,
    val senderName: String
)

data class MeetingRecap(
    val title: String,
    val roomCode: String,
    val durationSeconds: Long,
    val attendeeCount: Int,
    val messagesCount: Int,
    val pollsCount: Int,
    val notesCount: Int,
    val completedActionsCount: Int,
    val formattedReport: String,
    val attendanceReport: AttendanceReportEntity? = null
)

enum class AppTab(val route: String) {
    HOME("home"),
    CONNECT("connect"),
    CHANNELS("channels"),
    SCHEDULE("schedule"),
    WEBAPP("webapp"),
    USERS("users")
}

@OptIn(ExperimentalCoroutinesApi::class)
class LiqaaViewModel(
    application: Application,
    private val repository: LiqaaRepository,
    val webAppServer: LocalWebAppServer,
    private val cloudRepository: FirestoreCloudRepository
) : AndroidViewModel(application) {

    val cloudSyncStatus: StateFlow<CloudSyncStatus> = cloudRepository.syncStatus
    private val networkMonitor = NetworkConnectivityMonitor(application)
    val isNetworkOnline: StateFlow<Boolean> = networkMonitor.isOnline
    private var cloudSyncJob: Job? = null
    private var boundFirebaseUid: String? = null

    private val audioRecorder = MeetingAudioRecorder(application)
    private val voiceNoteRecorder = MeetingAudioRecorder(application)
    private val recordingPlayer = RecordingAudioPlayer(application)

    val themeMode: StateFlow<ThemeMode> = repository.themeMode.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        ThemeMode.SYSTEM
    )

    val appearanceSettings: StateFlow<AppearanceSettings> = repository.appearanceSettings.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        AppearanceSettings()
    )

    val securitySettings: StateFlow<SecuritySettings> = repository.securitySettings.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        SecuritySettings()
    )

    val notificationsEnabled: StateFlow<Boolean> = repository.notificationsEnabled.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        true
    )

    val isSignedOut: StateFlow<Boolean> = repository.isSignedOut.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        false
    )

    val workspacePolicies: StateFlow<WorkspacePolicies> = repository.workspacePolicies.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        WorkspacePolicies()
    )

    val adNetworkSettings: StateFlow<AdNetworkSettings> = repository.adNetworkSettings.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        AdNetworkSettings()
    )

    val donationGoalSettings: StateFlow<DonationGoalSettings> = repository.donationGoalSettings.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        DonationGoalSettings()
    )

    val adCampaigns: StateFlow<List<AdCampaignEntity>> = repository.allAdCampaigns.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val donationChannels: StateFlow<List<DonationChannelEntity>> = repository.allDonationChannels.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val donationPledges: StateFlow<List<DonationPledgeEntity>> = repository.allDonationPledges.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val socialStories: StateFlow<List<SocialStoryEntity>> = repository.allSocialStories
        .map { stories ->
            val now = System.currentTimeMillis()
            stories.filter { it.expiresAtMillis > now }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allPostComments: StateFlow<List<PostCommentEntity>> = repository.allPostComments.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    private val _showProfileCenter = MutableStateFlow(false)
    val showProfileCenter: StateFlow<Boolean> = _showProfileCenter.asStateFlow()

    private val _showDonationsHub = MutableStateFlow(false)
    val showDonationsHub: StateFlow<Boolean> = _showDonationsHub.asStateFlow()

    private val _isAppLocked = MutableStateFlow(false)
    val isAppLocked: StateFlow<Boolean> = _isAppLocked.asStateFlow()

    val users: StateFlow<List<UserEntity>> = repository.allUsers.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val currentUser: StateFlow<UserEntity?> = repository.currentUserId
        .flatMapLatest { id ->
            if (id <= 0L) flowOf(null) else repository.observeUserById(id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val savedMessages: StateFlow<List<SavedMessageEntity>> = currentUser
        .flatMapLatest { user ->
            if (user == null) flowOf(emptyList()) else repository.observeSavedMessages(user.id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeSessions: StateFlow<List<ActiveSessionEntity>> = currentUser
        .flatMapLatest { user ->
            if (user == null) flowOf(emptyList()) else repository.observeActiveSessions(user.id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val supportTickets: StateFlow<List<SupportTicketEntity>> = currentUser
        .flatMapLatest { user ->
            if (user == null) flowOf(emptyList())
            else if (user.role == "مدير" || user.role == "مشرف") repository.allSupportTickets
            else repository.observeSupportTicketsForUser(user.id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val inviteLinks: StateFlow<List<InviteLinkEntity>> = repository.allInviteLinks.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val auditLogs: StateFlow<List<AuditLogEntity>> = repository.allAuditLogs.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    // --- Social Following, Private Direct Messaging & 1-on-1 Calls ---
    val allFollows: StateFlow<List<UserFollowEntity>> = repository.allFollows.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val followingIds: StateFlow<List<Long>> = currentUser
        .flatMapLatest { u -> if (u == null) flowOf(emptyList()) else repository.observeFollowingIds(u.id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val followerIds: StateFlow<List<Long>> = currentUser
        .flatMapLatest { u -> if (u == null) flowOf(emptyList()) else repository.observeFollowerIds(u.id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val blockedUsers: StateFlow<List<BlockedUserEntity>> = currentUser
        .flatMapLatest { u -> if (u == null) flowOf(emptyList()) else repository.observeBlockedUsers(u.id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val blockedUserIds: StateFlow<List<Long>> = currentUser
        .flatMapLatest { u -> if (u == null) flowOf(emptyList()) else repository.observeBlockedUserIds(u.id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val contentReports: StateFlow<List<ContentReportEntity>> = repository.allContentReports.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val pendingReportsCount: StateFlow<Int> = contentReports
        .map { list -> list.count { it.status == "قيد المراجعة" } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val allUserDirectMessages: StateFlow<List<DirectMessageEntity>> = currentUser
        .flatMapLatest { u -> if (u == null) flowOf(emptyList()) else repository.observeAllDirectMessagesForUser(u.id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val unreadDirectMessagesCount: StateFlow<Int> = currentUser
        .flatMapLatest { u -> if (u == null) flowOf(0) else repository.observeUnreadDirectMessagesCount(u.id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val chatThreadSettings: StateFlow<List<ChatThreadSettingEntity>> = currentUser
        .flatMapLatest { u -> if (u == null) flowOf(emptyList()) else repository.observeChatThreadSettings(u.id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val callLogs: StateFlow<List<CallLogEntity>> = currentUser
        .flatMapLatest { u -> if (u == null) flowOf(emptyList()) else repository.observeCallLogsForUser(u.id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _activeDirectChatPeerId = MutableStateFlow<Long?>(null)
    val activeDirectChatPeerId: StateFlow<Long?> = _activeDirectChatPeerId.asStateFlow()

    val activeDirectMessages: StateFlow<List<DirectMessageEntity>> = combine(currentUser, _activeDirectChatPeerId) { u, peerId ->
        u?.id to peerId
    }.flatMapLatest { (myId, peerId) ->
        if (myId == null || peerId == null) flowOf(emptyList())
        else repository.observeDirectConversation(myId, peerId)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _playingDirectVoiceMsgId = MutableStateFlow<Long?>(null)
    val playingDirectVoiceMsgId: StateFlow<Long?> = _playingDirectVoiceMsgId.asStateFlow()

    private val _isRecordingDirectVoice = MutableStateFlow(false)
    val isRecordingDirectVoice: StateFlow<Boolean> = _isRecordingDirectVoice.asStateFlow()

    private val _directVoiceElapsedSec = MutableStateFlow(0L)
    val directVoiceElapsedSec: StateFlow<Long> = _directVoiceElapsedSec.asStateFlow()
    private var directVoiceTimerJob: Job? = null

    val meetings: StateFlow<List<MeetingEntity>> = repository.allMeetings.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val notifications: StateFlow<List<NotificationEntity>> = repository.allNotifications.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val unreadNotificationCount: StateFlow<Int> = repository.unreadNotificationCount.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        0
    )

    // Channels, Groups, Library Files & Recordings
    val channels: StateFlow<List<ChannelEntity>> = repository.allChannels.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    private val _selectedChannelId = MutableStateFlow<Long>(0L)
    val selectedChannelId: StateFlow<Long> = _selectedChannelId.asStateFlow()

    private val _channelHubTargetTab = MutableStateFlow(0)
    val channelHubTargetTab: StateFlow<Int> = _channelHubTargetTab.asStateFlow()

    private val _openChannelRoomEvent = MutableStateFlow<Long?>(null)
    val openChannelRoomEvent: StateFlow<Long?> = _openChannelRoomEvent.asStateFlow()

    val selectedChannelPosts: StateFlow<List<ChannelPostEntity>> = _selectedChannelId
        .flatMapLatest { cid ->
            if (cid <= 0L) flowOf(emptyList()) else repository.observePostsForChannel(cid)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val libraryFiles: StateFlow<List<LibraryFileEntity>> = repository.allLibraryFiles.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val recordings: StateFlow<List<RecordingEntity>> = repository.allRecordings.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    private val _playingRecordingId = MutableStateFlow<Long?>(null)
    val playingRecordingId: StateFlow<Long?> = _playingRecordingId.asStateFlow()

    private val _playingVoicePostId = MutableStateFlow<Long?>(null)
    val playingVoicePostId: StateFlow<Long?> = _playingVoicePostId.asStateFlow()

    private val _isRecordingVoiceNote = MutableStateFlow(false)
    val isRecordingVoiceNote: StateFlow<Boolean> = _isRecordingVoiceNote.asStateFlow()

    private val _voiceNoteElapsedSec = MutableStateFlow(0L)
    val voiceNoteElapsedSec: StateFlow<Long> = _voiceNoteElapsedSec.asStateFlow()
    private var voiceNoteTimerJob: Job? = null

    private val _slowModeCooldownSec = MutableStateFlow(0)
    val slowModeCooldownSec: StateFlow<Int> = _slowModeCooldownSec.asStateFlow()
    private var slowModeJob: Job? = null

    // Admin Console Overlay Navigation
    private val _showAdminConsole = MutableStateFlow(false)
    val showAdminConsole: StateFlow<Boolean> = _showAdminConsole.asStateFlow()

    // Live Recording State
    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _recordingElapsedSec = MutableStateFlow(0L)
    val recordingElapsedSec: StateFlow<Long> = _recordingElapsedSec.asStateFlow()
    private var recordingTimerJob: Job? = null

    // Live Presenting Slide / Book / Attachment inside Meeting Room
    private val _presentingFile = MutableStateFlow<LibraryFileEntity?>(null)
    val presentingFile: StateFlow<LibraryFileEntity?> = _presentingFile.asStateFlow()

    val officialWebAppUrl: StateFlow<String> = repository.officialWebAppUrl.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        DEFAULT_OFFICIAL_WEB_URL
    )

    val meetingServerDomain: StateFlow<String> = repository.meetingServerDomain.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        DEFAULT_MEETING_SERVER_DOMAIN
    )

    fun updateMeetingServerDomain(rawDomain: String) {
        viewModelScope.launch {
            val normalized = JitsiHtmlBuilder.normalizeMeetingDomain(rawDomain)
            repository.setMeetingServerDomain(normalized)
            _snackbarMessage.value = "تم تعيين خادم الاجتماعات والبث إلى: $normalized"
        }
    }

    val hasSeenOnboarding: StateFlow<Boolean> = repository.hasSeenOnboarding.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        true
    )

    fun markOnboardingCompleted() {
        viewModelScope.launch {
            repository.markOnboardingCompleted(true)
        }
    }

    private val _webPairingCode = MutableStateFlow(generateWebPairingCode())
    val webPairingCode: StateFlow<String> = _webPairingCode.asStateFlow()

    fun readBundledWebAppHtml(): String = webAppServer.readWebAppHtml()

    val attendanceReports: StateFlow<List<AttendanceReportEntity>> = repository.allAttendanceReports.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    private val _selectedTab = MutableStateFlow(AppTab.CONNECT)
    val selectedTab: StateFlow<AppTab> = _selectedTab.asStateFlow()

    private val _pendingPreJoinMeeting = MutableStateFlow<MeetingEntity?>(null)
    val pendingPreJoinMeeting: StateFlow<MeetingEntity?> = _pendingPreJoinMeeting.asStateFlow()

    private val _activeMeeting = MutableStateFlow<MeetingEntity?>(null)
    val activeMeeting: StateFlow<MeetingEntity?> = _activeMeeting.asStateFlow()

    private val _activePreJoinConfig = MutableStateFlow(PreJoinConfig(displayName = "أنت"))
    val activePreJoinConfig: StateFlow<PreJoinConfig> = _activePreJoinConfig.asStateFlow()

    private var activeMeetingStartMillis: Long = 0L

    val activeRoomMessages: StateFlow<List<ChatMessageEntity>> = _activeMeeting
        .flatMapLatest { meeting ->
            if (meeting == null) flowOf(emptyList())
            else repository.observeChatMessages(meeting.roomCode)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeRoomPolls: StateFlow<List<PollEntity>> = _activeMeeting
        .flatMapLatest { meeting ->
            if (meeting == null) flowOf(emptyList())
            else repository.observePolls(meeting.roomCode)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeRoomQuestions: StateFlow<List<MeetingQuestionEntity>> = _activeMeeting
        .flatMapLatest { meeting ->
            if (meeting == null) flowOf(emptyList())
            else repository.observeQuestions(meeting.roomCode)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeRoomNotes: StateFlow<List<MeetingNoteEntity>> = _activeMeeting
        .flatMapLatest { meeting ->
            if (meeting == null) flowOf(emptyList())
            else repository.observeNotes(meeting.roomCode)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _liveAttendees = MutableStateFlow<List<AttendeeUiModel>>(emptyList())
    val liveAttendees: StateFlow<List<AttendeeUiModel>> = _liveAttendees.asStateFlow()

    private val _isAudioMuted = MutableStateFlow(false)
    val isAudioMuted: StateFlow<Boolean> = _isAudioMuted.asStateFlow()

    private val _isVideoMuted = MutableStateFlow(false)
    val isVideoMuted: StateFlow<Boolean> = _isVideoMuted.asStateFlow()

    private val _isScreenSharing = MutableStateFlow(false)
    val isScreenSharing: StateFlow<Boolean> = _isScreenSharing.asStateFlow()

    private val _isTileViewEnabled = MutableStateFlow(false)
    val isTileViewEnabled: StateFlow<Boolean> = _isTileViewEnabled.asStateFlow()

    private val _isHandRaised = MutableStateFlow(false)
    val isHandRaised: StateFlow<Boolean> = _isHandRaised.asStateFlow()

    private val _breakoutRooms = MutableStateFlow<List<BreakoutRoomModel>>(emptyList())
    val breakoutRooms: StateFlow<List<BreakoutRoomModel>> = _breakoutRooms.asStateFlow()

    private val _activeBreakoutRoom = MutableStateFlow<BreakoutRoomModel?>(null)
    val activeBreakoutRoom: StateFlow<BreakoutRoomModel?> = _activeBreakoutRoom.asStateFlow()

    private val _activityTimerRemainingSec = MutableStateFlow(0)
    val activityTimerRemainingSec: StateFlow<Int> = _activityTimerRemainingSec.asStateFlow()
    private var timerJob: Job? = null

    private val _isStageBroadcastMode = MutableStateFlow(false)
    val isStageBroadcastMode: StateFlow<Boolean> = _isStageBroadcastMode.asStateFlow()

    private val _isLocalOnStage = MutableStateFlow(true)
    val isLocalOnStage: StateFlow<Boolean> = _isLocalOnStage.asStateFlow()

    private val _quickCheckSecondsRemaining = MutableStateFlow(0)
    val quickCheckSecondsRemaining: StateFlow<Int> = _quickCheckSecondsRemaining.asStateFlow()
    private var quickCheckJob: Job? = null

    private val _hasConfirmedQuickCheck = MutableStateFlow(false)
    val hasConfirmedQuickCheck: StateFlow<Boolean> = _hasConfirmedQuickCheck.asStateFlow()

    private val _floatingReactions = MutableStateFlow<List<FloatingReaction>>(emptyList())
    val floatingReactions: StateFlow<List<FloatingReaction>> = _floatingReactions.asStateFlow()

    private val _lastMeetingRecap = MutableStateFlow<MeetingRecap?>(null)
    val lastMeetingRecap: StateFlow<MeetingRecap?> = _lastMeetingRecap.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    init {
        viewModelScope.launch {
            NotificationHelper.ensureChannel(getApplication())
            repository.ensureDefaultWorkspaceReady()
            val sec = repository.securitySettings.first()
            if (sec.appLockEnabled && sec.appLockPinHash.isNotBlank()) {
                _isAppLocked.value = true
            }
            val uid = repository.currentUserId.first()
            if (uid > 0L) {
                val modelName = listOfNotNull(Build.MANUFACTURER, Build.MODEL)
                    .joinToString(" ")
                    .ifBlank { "جهاز Android" }
                repository.ensureCurrentDeviceSession(uid, modelName)
            }
            val firstChannel = repository.allChannels.first().firstOrNull()
            if (firstChannel != null) {
                _selectedChannelId.value = firstChannel.id
            }
            repository.purgeExpiredDirectMessages()
        }
        viewModelScope.launch {
            while (true) {
                delay(15_000L)
                repository.purgeExpiredDirectMessages()
            }
        }
    }

    fun onFirebaseUserAuthenticated(firebaseUser: FirebaseUser) {
        val uid = firebaseUser.uid
        if (uid.isBlank() || boundFirebaseUid == uid) return
        boundFirebaseUid = uid
        cloudSyncJob?.cancel()
        cloudSyncJob = viewModelScope.launch {
            val profileResult = cloudRepository.ensureUserCloudProfiles(firebaseUser)
            val cloudProfile = profileResult.getOrNull()
            val localUser = repository.upsertCloudSignedInUser(
                uid = uid,
                fullName = cloudProfile?.fullName ?: firebaseUser.displayName ?: "مستخدم مَدَى سَدْف",
                username = cloudProfile?.username ?: firebaseUser.email?.substringBefore("@") ?: "user_${uid.take(6)}",
                email = firebaseUser.email ?: "$uid@madasadaf.cloud",
                department = cloudProfile?.department ?: "أعضاء مَدَى سَدْف",
                role = cloudProfile?.role ?: "مشارك",
                avatarColorIndex = cloudProfile?.avatarColorIndex ?: 0,
                bio = cloudProfile?.bio ?: "",
                statusEmoji = cloudProfile?.statusEmoji ?: "🟢",
                statusText = cloudProfile?.statusText ?: "متصل عبر السحابة",
                customLabel = cloudProfile?.customLabel ?: ""
            )

            launch {
                cloudRepository.observeUserMeetings(uid).collect { cloudMeetings ->
                    repository.mergeCloudMeetings(cloudMeetings, localUser.id)
                }
            }
            launch {
                cloudRepository.observePublicChannels().collect { cloudChannels ->
                    repository.mergeCloudChannels(cloudChannels)
                }
            }
            launch {
                cloudRepository.observePublicProfiles().collect { profiles ->
                    repository.mergeCloudPublicProfiles(profiles)
                }
            }
            launch {
                var initialDmSnapshotProcessed = false
                cloudRepository.observeDirectMessages(uid).collect { cloudDms ->
                    val newlyIncoming = repository.mergeCloudDirectMessages(
                        cloudMessages = cloudDms,
                        myUid = uid,
                        myLocalUserId = localUser.id,
                        voiceCacheDir = getApplication<Application>().filesDir
                    )
                    if (!initialDmSnapshotProcessed) {
                        initialDmSnapshotProcessed = true
                        return@collect
                    }
                    val blockedIds = blockedUserIds.value
                    val canNotify = notificationsEnabled.value
                    newlyIncoming.forEach { incoming ->
                        if (incoming.senderId in blockedIds) return@forEach
                        if (incoming.messageType == "call" && !incoming.callRoomCode.isNullOrBlank()) {
                            repository.addNotificationRecord(
                                title = if (incoming.isVideoCall) "مكالمة فيديو واردة من ${incoming.senderName}" else "مكالمة صوتية واردة من ${incoming.senderName}",
                                body = "اضغط للرد والانضمام إلى غرفة الاتصال (${incoming.callRoomCode})",
                                roomCode = incoming.callRoomCode
                            )
                            if (canNotify) {
                                NotificationHelper.showIncomingCallNotification(
                                    context = getApplication(),
                                    callerName = incoming.senderName,
                                    roomCode = incoming.callRoomCode,
                                    isVideo = incoming.isVideoCall
                                )
                            }
                        } else if (_activeDirectChatPeerId.value != incoming.senderId) {
                            val preview = when (incoming.messageType) {
                                "voice" -> "🎤 رسالة صوتية جديدة"
                                "file" -> "📎 ملف مرفق: ${incoming.attachedFileName ?: incoming.content}"
                                else -> incoming.content.ifBlank { "رسالة جديدة" }
                            }
                            repository.addNotificationRecord(
                                title = "رسالة جديدة من ${incoming.senderName}",
                                body = preview,
                                roomCode = null
                            )
                            if (canNotify) {
                                NotificationHelper.showDirectMessageNotification(
                                    context = getApplication(),
                                    peerId = incoming.senderId,
                                    senderName = incoming.senderName,
                                    preview = preview
                                )
                            }
                        }
                    }
                }
            }
            launch {
                cloudRepository.observeUserSavedMessages(uid).collect { cloudSaved ->
                    repository.mergeCloudSavedMessages(cloudSaved, localUser.id)
                }
            }
            launch {
                cloudRepository.observeUserSupportTickets(uid).collect { cloudTickets ->
                    repository.mergeCloudSupportTickets(cloudTickets, localUser.id)
                }
            }
            launch {
                cloudRepository.observeCallLogs(uid).collect { cloudCalls ->
                    repository.mergeCloudCallLogs(cloudCalls, uid, localUser.id)
                }
            }
            launch {
                combine(_selectedChannelId, channels) { chId, list ->
                    list.firstOrNull { it.id == chId }
                }.flatMapLatest { channel ->
                    if (channel == null || channel.inviteCode.isBlank()) {
                        flowOf(null to emptyList<com.example.data.cloud.CloudChannelPost>())
                    } else {
                        cloudRepository.observeChannelPosts(channel.inviteCode).map { posts ->
                            channel to posts
                        }
                    }
                }.collect { (channel, cloudPosts) ->
                    if (channel != null && cloudPosts.isNotEmpty()) {
                        repository.mergeCloudChannelPosts(channel.id, cloudPosts)
                    }
                }
            }
            launch {
                combine(_selectedChannelId, channels, selectedChannelPosts) { chId, chList, posts ->
                    val ch = chList.firstOrNull { it.id == chId }
                    ch to posts.take(8)
                }.flatMapLatest { (channel, recentPosts) ->
                    if (channel == null || channel.inviteCode.isBlank() || recentPosts.isEmpty()) {
                        flowOf(emptyList<Triple<Long, Long, List<com.example.data.cloud.CloudPostComment>>>())
                    } else {
                        val commentFlows = recentPosts.map { post ->
                            cloudRepository.observePostComments(channel.inviteCode, post)
                                .map { comments -> Triple(channel.id, post.id, comments) }
                        }
                        combine(commentFlows) { arr -> arr.toList() }
                    }
                }.collect { triples ->
                    triples.forEach { (channelId, postId, cloudComments) ->
                        if (cloudComments.isNotEmpty()) {
                            repository.mergeCloudPostComments(channelId, postId, cloudComments)
                        }
                    }
                }
            }
            launch {
                while (true) {
                    val meNow = currentUser.value ?: localUser
                    val hideOnline = meNow.lastSeenVisibility == "لا أحد"
                    repository.updateLocalUserPresence(meNow.id, isOnline = true, hideOnlineStatus = hideOnline)
                    cloudRepository.updatePresenceHeartbeat(isOnline = true, hideOnlineStatus = hideOnline)
                    delay(60_000L)
                }
            }
            launch {
                cloudRepository.observeCloudAdCampaigns().collect { cloudAds ->
                    repository.mergeCloudAdCampaigns(cloudAds)
                }
            }
            launch {
                cloudRepository.observeCloudDonationChannels().collect { cloudChannels ->
                    repository.mergeCloudDonationChannels(cloudChannels)
                }
            }
            launch {
                cloudRepository.observeCloudDonationPledges().collect { cloudPledges ->
                    repository.mergeCloudDonationPledges(cloudPledges)
                }
            }
            launch {
                cloudRepository.observeCloudOfficialWebUrl().collect { cloudUrl ->
                    if (!cloudUrl.isNullOrBlank()) {
                        repository.applyCloudOfficialWebUrl(cloudUrl)
                    }
                }
            }
            launch {
                cloudRepository.observeCloudStories().collect { cloudStories ->
                    repository.mergeCloudStories(cloudStories)
                }
            }
            if (localUser.role == "مدير" || localUser.role == "مشرف") {
                launch {
                    cloudRepository.observeCloudContentReports().collect { cloudReports ->
                        repository.mergeCloudContentReports(cloudReports)
                    }
                }
            }
            // Publish active pairing code so مَدَى سَدْف ويب can pair immediately across devices
            cloudRepository.publishWebPairingCodeToCloud(
                code = _webPairingCode.value,
                displayName = localUser.fullName,
                officialWebUrl = officialWebAppUrl.value
            )
        }
    }

    fun onFirebaseUserSignedOut() {
        boundFirebaseUid = null
        cloudSyncJob?.cancel()
        cloudSyncJob = null
        cloudRepository.resetSyncStatus()
    }

    fun joinAsGuestByCode(guestName: String, rawRoomCode: String) {
        if (rawRoomCode.isBlank()) {
            _snackbarMessage.value = "يرجى إدخال رمز الغرفة أو رابط الاجتماع"
            return
        }
        viewModelScope.launch {
            val cleanName = guestName.trim().ifBlank { "ضيف مَدَى سَدْف" }
            val meeting = repository.getOrCreateJoinedMeeting(
                rawInput = rawRoomCode,
                hostUserId = currentUser.value?.id ?: 0L,
                hostName = cleanName
            )
            _pendingPreJoinMeeting.value = meeting
        }
    }

    fun selectTab(tab: AppTab) {
        _selectedTab.value = tab
    }

    fun selectChannel(channelId: Long) {
        _selectedChannelId.value = channelId
        viewModelScope.launch {
            repository.incrementChannelViews(channelId)
        }
    }

    fun openAdminConsole() {
        val u = currentUser.value
        if (u?.role == "مدير" || u?.role == "مشرف") {
            _showAdminConsole.value = true
        } else {
            _snackbarMessage.value = "لوحة الإدارة متاحة لحسابات المدير أو المشرف فقط"
        }
    }

    fun closeAdminConsole() {
        _showAdminConsole.value = false
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun dismissRecap() {
        _lastMeetingRecap.value = null
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repository.setThemeMode(mode) }
    }

    fun cycleDarkMode(currentlyDark: Boolean) {
        viewModelScope.launch {
            repository.setThemeMode(if (currentlyDark) ThemeMode.LIGHT else ThemeMode.DARK)
        }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setNotificationsEnabled(enabled) }
    }

    // --- Admin Console & Governance Operations ---

    fun updateWorkspacePolicies(policies: WorkspacePolicies) {
        viewModelScope.launch {
            repository.updateWorkspacePolicies(policies)
            repository.recordAudit(
                actorName = currentUser.value?.fullName ?: "المدير",
                actionTitle = "تحديث سياسات التطبيق",
                details = "التسجيل الذاتي: ${if (policies.allowSelfRegistration) "مفعل" else "موقوف"} • موافقة الإدارة: ${if (policies.requireAdminApproval) "مطلوبة" else "تلقائية"}",
                category = "أمان"
            )
            _snackbarMessage.value = "تم حفظ سياسات إدارة التطبيق بنجاح"
        }
    }

    fun createInviteLink(label: String, assignedRole: String, maxUses: Int, autoApprove: Boolean) {
        viewModelScope.launch {
            val actor = currentUser.value?.fullName ?: "المدير"
            val created = repository.createInviteLink(label, assignedRole, maxUses, autoApprove, actor)
            repository.recordAudit(
                actorName = actor,
                actionTitle = "إنشاء رابط دعوة مؤقت",
                details = "${created.code} (${created.assignedRole} • حد الاستخدام: ${created.maxUses})",
                category = "أمان"
            )
            _snackbarMessage.value = "تم توليد رمز الدعوة: ${created.code}"
        }
    }

    fun toggleInviteLinkRevoked(link: InviteLinkEntity) {
        viewModelScope.launch {
            repository.toggleInviteLinkRevoked(link)
            val status = if (!link.isRevoked) "إلغاء صلاحية" else "إعادة تفعيل"
            repository.recordAudit(
                actorName = currentUser.value?.fullName ?: "المدير",
                actionTitle = "$status رمز دعوة",
                details = link.code,
                category = "أمان"
            )
            _snackbarMessage.value = "تم $status رمز الدعوة ${link.code}"
        }
    }

    fun deleteInviteLink(link: InviteLinkEntity) {
        viewModelScope.launch {
            repository.deleteInviteLink(link.id)
            _snackbarMessage.value = "تم حذف رابط الدعوة"
        }
    }

    fun sendGlobalBroadcast(title: String, message: String, pinInChannels: Boolean) {
        if (message.isBlank()) return
        viewModelScope.launch {
            val actor = currentUser.value
            val allCh = channels.value
            val content = if (title.isNotBlank()) "📢 $title\n$message" else "📢 $message"
            val targetChannels = allCh.filter { it.isBroadcastOnly }.ifEmpty { allCh.take(1) }
            targetChannels.forEach { ch ->
                repository.addChannelPost(
                    channelId = ch.id,
                    authorName = actor?.fullName ?: "إدارة مَدَى سَدْف",
                    authorRole = actor?.role ?: "مدير",
                    content = content,
                    isPinned = pinInChannels,
                    isSilent = false
                )
            }
            emitAlert(
                title = title.ifBlank { "إعلان رسمي من الإدارة" },
                body = message.trim(),
                roomCode = null
            )
            repository.recordAudit(
                actorName = actor?.fullName ?: "المدير",
                actionTitle = "إرسال تعميم وإعلان عام",
                details = title.ifBlank { message.take(50) },
                category = "قنوات"
            )
            _snackbarMessage.value = "تم بث الإعلان العام وتثبيته بنجاح"
        }
    }

    fun approveUser(user: UserEntity) {
        viewModelScope.launch {
            repository.updateUser(user.copy(isApproved = true, isActive = true))
            repository.recordAudit(
                actorName = currentUser.value?.fullName ?: "المدير",
                actionTitle = "الموافقة على حساب مستخدم",
                details = "${user.fullName} (${user.email})",
                category = "حسابات"
            )
            _snackbarMessage.value = "تمت الموافقة وتفعيل حساب ${user.fullName}"
        }
    }

    fun toggleUserActive(user: UserEntity) {
        if (user.id == currentUser.value?.id) {
            _snackbarMessage.value = "لا يمكنك تجميد حسابك النشط حالياً"
            return
        }
        viewModelScope.launch {
            val next = !user.isActive
            repository.updateUser(user.copy(isActive = next))
            repository.recordAudit(
                actorName = currentUser.value?.fullName ?: "المدير",
                actionTitle = if (next) "تفعيل حساب مستخدم" else "تجميد حساب مستخدم",
                details = "${user.fullName} (${user.email})",
                category = "حسابات"
            )
            _snackbarMessage.value = if (next) "تم تفعيل حساب ${user.fullName}" else "تم تجميد حساب ${user.fullName}"
        }
    }

    fun updateUserPermissions(
        user: UserEntity,
        canCreateMeetings: Boolean,
        canBroadcastChannels: Boolean,
        canManageFiles: Boolean,
        canModerateChat: Boolean
    ) {
        viewModelScope.launch {
            repository.updateUser(
                user.copy(
                    canCreateMeetings = canCreateMeetings,
                    canBroadcastChannels = canBroadcastChannels,
                    canManageFiles = canManageFiles,
                    canModerateChat = canModerateChat
                )
            )
            repository.recordAudit(
                actorName = currentUser.value?.fullName ?: "المدير",
                actionTitle = "تعديل صلاحيات مستخدم",
                details = "${user.fullName} (@${user.username})",
                category = "حسابات"
            )
            _snackbarMessage.value = "تم تحديث صلاحيات ${user.fullName}"
        }
    }

    fun updateUserProfile(
        user: UserEntity,
        fullName: String,
        username: String,
        phone: String,
        bio: String,
        department: String
    ) {
        viewModelScope.launch {
            val cleanHandle = username.trim().removePrefix("@").lowercase().replace(Regex("[^a-z0-9_.]"), "")
            repository.updateUser(
                user.copy(
                    fullName = fullName.trim().ifBlank { user.fullName },
                    username = cleanHandle.ifBlank { user.username },
                    phone = phone.trim(),
                    bio = bio.trim(),
                    department = department.trim().ifBlank { user.department }
                )
            )
            _snackbarMessage.value = "تم تحديث بيانات الحساب بنجاح"
        }
    }

    fun adminResetPassword(user: UserEntity, newPassword: String) {
        viewModelScope.launch {
            repository.resetUserPassword(user, newPassword)
                .onSuccess {
                    repository.recordAudit(
                        actorName = currentUser.value?.fullName ?: "المدير",
                        actionTitle = "إعادة تعيين كلمة المرور",
                        details = "${user.fullName} (${user.email})",
                        category = "أمان"
                    )
                    _snackbarMessage.value = "تم تحديث كلمة مرور ${user.fullName}"
                }
                .onFailure { err ->
                    _snackbarMessage.value = err.message ?: "تعذر تحديث كلمة المرور"
                }
        }
    }

    fun clearAuditLogs() {
        viewModelScope.launch {
            repository.clearAuditLogs()
            _snackbarMessage.value = "تم مسح سجل نشاط الإدارة"
        }
    }

    // --- Channels & Community Features ---

    fun createChannel(
        name: String,
        description: String,
        category: String,
        isPrivate: Boolean,
        isBroadcastOnly: Boolean = false,
        slowModeSeconds: Int = 0,
        folderTag: String = category,
        handle: String = "",
        spaceType: String = ""
    ) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val creator = currentUser.value?.fullName ?: "المشرف الرئيسي"
            val id = repository.createChannel(
                name = name,
                description = description,
                category = category,
                folderTag = folderTag,
                isPrivate = isPrivate,
                isBroadcastOnly = isBroadcastOnly,
                slowModeSeconds = slowModeSeconds,
                createdBy = creator,
                handle = handle,
                spaceType = spaceType
            )
            _selectedChannelId.value = id
            val createdChannel = channels.value.firstOrNull { it.id == id }
                ?: ChannelEntity(
                    id = id,
                    name = name.trim(),
                    description = description.trim(),
                    category = category,
                    folderTag = folderTag.ifBlank { category },
                    isPrivate = isPrivate,
                    isBroadcastOnly = isBroadcastOnly,
                    slowModeSeconds = slowModeSeconds,
                    inviteCode = repository.generateInviteCode("MSF"),
                    handle = handle.trim().removePrefix("@").lowercase(),
                    spaceType = spaceType.ifBlank { if (isBroadcastOnly) "قناة تدريس" else "مجموعة نقاش" },
                    createdBy = creator
                )
            if (cloudRepository.currentUserOrNull() != null) {
                cloudRepository.saveChannelToCloud(createdChannel)
            }
            repository.recordAudit(
                actorName = creator,
                actionTitle = "إنشاء قناة جديدة",
                details = "#$name (${createdChannel.spaceType})",
                category = "قنوات"
            )
            _snackbarMessage.value = if (cloudRepository.currentUserOrNull() != null) {
                "تم إنشاء قناة #$name ومزامنتها سحابياً بنجاح"
            } else {
                "تم إنشاء قناة #$name بنجاح"
            }
        }
    }

    fun updateChannelSettings(
        channel: ChannelEntity,
        isBroadcastOnly: Boolean,
        slowModeSeconds: Int,
        isPrivate: Boolean,
        folderTag: String
    ) {
        viewModelScope.launch {
            repository.updateChannel(
                channel.copy(
                    isBroadcastOnly = isBroadcastOnly,
                    slowModeSeconds = slowModeSeconds,
                    isPrivate = isPrivate,
                    folderTag = folderTag.ifBlank { channel.folderTag }
                )
            )
            repository.recordAudit(
                actorName = currentUser.value?.fullName ?: "المدير",
                actionTitle = "تعديل إعدادات قناة",
                details = "#${channel.name} • البث فقط: $isBroadcastOnly • الوضع البطيء: ${slowModeSeconds}ث",
                category = "قنوات"
            )
            _snackbarMessage.value = "تم تحديث إعدادات قناة #${channel.name}"
        }
    }

    fun deleteChannel(channel: ChannelEntity) {
        viewModelScope.launch {
            if (channels.value.size <= 1) {
                _snackbarMessage.value = "يجب إبقاء قناة واحدة على الأقل"
                return@launch
            }
            repository.deleteChannel(channel.id)
            val fallback = channels.value.firstOrNull { it.id != channel.id }
            if (fallback != null && _selectedChannelId.value == channel.id) {
                _selectedChannelId.value = fallback.id
            }
            repository.recordAudit(
                actorName = currentUser.value?.fullName ?: "المدير",
                actionTitle = "حذف قناة",
                details = "#${channel.name}",
                category = "قنوات"
            )
            _snackbarMessage.value = "تم حذف قناة #${channel.name}"
        }
    }

    fun addChannelPost(
        content: String,
        attachedFile: LibraryFileEntity? = null,
        isSilent: Boolean = false,
        isPinned: Boolean = false
    ) {
        val cid = _selectedChannelId.value
        if (cid <= 0L) return
        val channel = channels.value.firstOrNull { it.id == cid }
        val user = currentUser.value

        if (channel?.isBroadcastOnly == true && !com.example.meeting.RolePermissionPolicy.canPostInOfficialChannel(user)) {
            _snackbarMessage.value = "هذه قناة بث رسمية — النشر متاح للمشرفين والأساتذة فقط"
            return
        }

        if (com.example.meeting.RolePermissionPolicy.isBlockedByLinkFilter(
                content = content,
                author = user,
                linkFilterEnabled = workspacePolicies.value.filterChannelSpamLinks
            )
        ) {
            _snackbarMessage.value = "تصفية الروابط المزعجة مفعّلة — يُسمح بنشر الروابط الخارجية للمشرفين والأساتذة فقط"
            return
        }

        if ((channel?.slowModeSeconds ?: 0) > 0 && _slowModeCooldownSec.value > 0 && user?.role != "مدير") {
            _snackbarMessage.value = "الوضع البطيء مفعّل: انتظر ${_slowModeCooldownSec.value} ثانية قبل الإرسال التالي"
            return
        }

        viewModelScope.launch {
            repository.addChannelPost(
                channelId = cid,
                authorName = user?.fullName ?: "مستخدم مَدَى سَدْف",
                authorRole = user?.role ?: "عضو",
                content = content,
                attachedFileId = attachedFile?.id,
                attachedFileName = attachedFile?.title,
                isPinned = isPinned,
                isSilent = isSilent
            )
            if (cloudRepository.currentUserOrNull() != null && channel != null && channel.inviteCode.isNotBlank()) {
                cloudRepository.publishChannelPostToCloud(
                    channelInviteCode = channel.inviteCode,
                    post = ChannelPostEntity(
                        channelId = cid,
                        authorName = user?.fullName ?: "مستخدم مَدَى سَدْف",
                        authorRole = user?.role ?: "عضو",
                        content = content.trim(),
                        attachedFileName = attachedFile?.title,
                        isPinned = isPinned,
                        isSilent = isSilent
                    )
                )
            }
            if (!isSilent && channel != null) {
                repository.addNotificationRecord(
                    title = "منشور جديد في #${channel.name}",
                    body = "${user?.fullName ?: "عضو"}: ${content.take(70)}"
                )
            }
            val slowSec = channel?.slowModeSeconds ?: 0
            if (slowSec > 0 && user?.role != "مدير") {
                startSlowModeCooldown(slowSec)
            }
        }
    }

    private fun startSlowModeCooldown(seconds: Int) {
        slowModeJob?.cancel()
        _slowModeCooldownSec.value = seconds
        slowModeJob = viewModelScope.launch {
            while (_slowModeCooldownSec.value > 0) {
                delay(1000L)
                _slowModeCooldownSec.value = (_slowModeCooldownSec.value - 1).coerceAtLeast(0)
            }
        }
    }

    // Voice Note Recording directly inside Channels
    fun startChannelVoiceNote(): Boolean {
        val cid = _selectedChannelId.value
        val channel = channels.value.firstOrNull { it.id == cid }
        val user = currentUser.value
        if (channel?.isBroadcastOnly == true && user?.canBroadcastChannels != true && user?.role != "مدير") {
            _snackbarMessage.value = "النشر الصوتي في قناة البث متاح للمشرفين والمدربين فقط"
            return false
        }
        if (_isRecordingVoiceNote.value) return true
        val res = voiceNoteRecorder.startRecording("VN_${cid}", forVoiceNote = true)
        return res.fold(
            onSuccess = {
                _isRecordingVoiceNote.value = true
                _voiceNoteElapsedSec.value = 0L
                voiceNoteTimerJob?.cancel()
                voiceNoteTimerJob = viewModelScope.launch {
                    while (_isRecordingVoiceNote.value) {
                        delay(1000L)
                        _voiceNoteElapsedSec.value += 1L
                    }
                }
                true
            },
            onFailure = {
                _snackbarMessage.value = "يرجى منح إذن الميكروفون لتسجيل رسالة صوتية"
                false
            }
        )
    }

    fun stopAndPublishChannelVoiceNote(isSilent: Boolean = false) {
        if (!_isRecordingVoiceNote.value) return
        _isRecordingVoiceNote.value = false
        voiceNoteTimerJob?.cancel()
        voiceNoteTimerJob = null
        val result = voiceNoteRecorder.stopRecording() ?: return
        val cid = _selectedChannelId.value
        if (cid <= 0L) return
        val user = currentUser.value
        viewModelScope.launch {
            repository.addChannelPost(
                channelId = cid,
                authorName = user?.fullName ?: "مستخدم",
                authorRole = user?.role ?: "عضو",
                content = "رسالة صوتية (${result.durationSeconds} ثانية)",
                voiceNotePath = result.filePath,
                voiceDurationSec = result.durationSeconds,
                isSilent = isSilent
            )
            _snackbarMessage.value = "تم نشر الرسالة الصوتية في القناة"
        }
    }

    fun togglePlayVoicePost(post: ChannelPostEntity) {
        val path = post.voiceNotePath ?: return
        if (_playingVoicePostId.value == post.id) {
            recordingPlayer.stop()
            _playingVoicePostId.value = null
        } else {
            _playingRecordingId.value = null
            val ok = recordingPlayer.play(post.id, path) {
                _playingVoicePostId.value = null
            }
            if (ok) {
                _playingVoicePostId.value = post.id
            } else {
                _snackbarMessage.value = "تعذر تشغيل الرسالة الصوتية"
            }
        }
    }

    fun togglePinChannelPost(post: ChannelPostEntity) {
        viewModelScope.launch {
            repository.togglePinChannelPost(post)
            _snackbarMessage.value = if (!post.isPinned) "تم تثبيت الرسالة أعلى القناة" else "تم إلغاء تثبيت الرسالة"
        }
    }

    fun reactToChannelPost(post: ChannelPostEntity, emoji: String) {
        viewModelScope.launch {
            repository.reactToChannelPost(post, emoji)
        }
    }

    fun deleteChannelPost(post: ChannelPostEntity) {
        viewModelScope.launch {
            if (_playingVoicePostId.value == post.id) {
                recordingPlayer.stop()
                _playingVoicePostId.value = null
            }
            post.voiceNotePath?.let { path ->
                withContext(Dispatchers.IO) { runCatching { File(path).delete() } }
            }
            repository.deleteChannelPost(post.id)
            _snackbarMessage.value = "تم حذف المنشور"
        }
    }

    fun likeChannelPost(postId: Long) {
        viewModelScope.launch { repository.likeChannelPost(postId) }
    }

    // Personal Saved Messages
    fun bookmarkPostToSavedMessages(post: ChannelPostEntity, channelName: String) {
        val uid = currentUser.value?.id ?: return
        viewModelScope.launch {
            repository.savePersonalBookmark(
                userId = uid,
                title = "من قناة #$channelName — ${post.authorName}",
                content = post.content,
                sourceLabel = "قناة #$channelName",
                attachedFileId = post.attachedFileId,
                linkedRoomCode = post.linkedRoomCode
            )
            _snackbarMessage.value = "تم الحفظ في الرسائل المحفوظة"
        }
    }

    fun addPersonalSavedNote(title: String, content: String) {
        val uid = currentUser.value?.id ?: return
        viewModelScope.launch {
            repository.savePersonalBookmark(
                userId = uid,
                title = title.ifBlank { "ملاحظة سريعة" },
                content = content,
                sourceLabel = "الرسائل المحفوظة"
            )
            if (cloudRepository.currentUserOrNull() != null) {
                cloudRepository.saveBookmarkToCloud(
                    SavedMessageEntity(
                        userId = uid,
                        title = title.ifBlank { "ملاحظة سريعة" },
                        content = content,
                        sourceLabel = "الرسائل المحفوظة"
                    )
                )
            }
            _snackbarMessage.value = "تم حفظ الملاحظة في المحفوظات"
        }
    }

    fun deleteSavedMessage(id: Long) {
        viewModelScope.launch {
            repository.deleteSavedMessage(id)
            _snackbarMessage.value = "تم حذف العنصر من الرسائل المحفوظة"
        }
    }

    fun startMeetingInChannel(channel: ChannelEntity) {
        viewModelScope.launch {
            val user = currentUser.value
            val canStartStage = user == null ||
                user.role == "مدير" ||
                user.role == "مشرف" ||
                user.role == "مدرب" ||
                user.canBroadcastChannels
            if (!canStartStage) {
                _snackbarMessage.value = "بدء البث المباشر داخل القناة متاح للأستاذ أو المشرف أو المدير"
                return@launch
            }
            val meeting = repository.createOrScheduleMeeting(
                title = "بث مباشر: ${channel.name}",
                description = "بث مسرح مدمج داخل مساحة ${channel.name} (سعة حتى 1000 عضو مع تسجيل حضور تلقائي)",
                category = "بث مسرح",
                hostUserId = user?.id ?: 0L,
                hostName = user?.fullName ?: "المضيف",
                scheduledAtMillis = System.currentTimeMillis(),
                durationMinutes = 60,
                status = "مباشر",
                reminderEnabled = false,
                channelId = channel.id,
                isStageBroadcast = true
            )
            repository.addChannelPost(
                channelId = channel.id,
                authorName = user?.fullName ?: "المضيف",
                authorRole = user?.role ?: "مدرب",
                content = "🔴 بدأ بث مباشر (المسرح والمستمعون) داخل القناة الآن! انضم بنقرة واحدة عبر الرمز ${meeting.roomCode}",
                linkedRoomCode = meeting.roomCode,
                isPinned = true
            )
            emitAlert(
                title = "بث مباشر الآن في #${channel.name}",
                body = "انضم بنقرة واحدة • الرمز: ${meeting.roomCode}",
                roomCode = meeting.roomCode
            )
            _pendingPreJoinMeeting.value = meeting
        }
    }

    fun importFileToLibrary(
        uri: Uri,
        channelId: Long = _selectedChannelId.value,
        customTitle: String? = null,
        alsoShareInChannel: Boolean = false,
        alsoPresentInMeeting: Boolean = false
    ) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                LocalLibraryFileHelper.importUriToLibrary(getApplication(), uri)
            }
            result.onSuccess { info ->
                val user = currentUser.value
                val title = customTitle?.trim()?.ifBlank { info.fileName } ?: info.fileName
                val entity = LibraryFileEntity(
                    channelId = channelId,
                    title = title,
                    fileName = info.fileName,
                    localPath = info.localPath,
                    mimeType = info.mimeType,
                    fileType = info.fileType,
                    fileSizeBytes = info.fileSizeBytes,
                    uploadedBy = user?.fullName ?: "المشرف الرئيسي",
                    roomCode = _activeMeeting.value?.roomCode
                )
                val id = repository.addLibraryFile(entity)
                val saved = entity.copy(id = id)
                if (alsoShareInChannel && channelId > 0L) {
                    repository.addChannelPost(
                        channelId = channelId,
                        authorName = user?.fullName ?: "مستخدم",
                        authorRole = user?.role ?: "عضو",
                        content = "تمت مشاركة ملف جديد في المكتبة: $title (${info.fileType})",
                        attachedFileId = id,
                        attachedFileName = title
                    )
                }
                if (alsoPresentInMeeting) {
                    _presentingFile.value = saved
                    _activeMeeting.value?.let { m ->
                        repository.saveChatMessage(
                            roomCode = m.roomCode,
                            senderName = user?.fullName ?: "المقدم",
                            senderRole = user?.role ?: "مدرب",
                            content = "تمت مشاركة وعرض الملف: $title (${info.fileType})",
                            isLocalUser = true
                        )
                    }
                }
                _snackbarMessage.value = "تمت إضافة \"$title\" إلى المكتبة المحلية بنجاح"
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "تعذر استيراد الملف"
            }
        }
    }

    fun createPdfSlideDeck(
        deckTitle: String,
        slides: List<Pair<String, String>>,
        channelId: Long = _selectedChannelId.value,
        openForPresentation: Boolean = false
    ) {
        viewModelScope.launch {
            val user = currentUser.value
            val result = withContext(Dispatchers.IO) {
                LocalLibraryFileHelper.createPdfSlideDeck(
                    context = getApplication(),
                    deckTitle = deckTitle.ifBlank { "عرض شرائح تدريبي" },
                    authorName = user?.fullName ?: "المدرب",
                    slides = slides
                )
            }
            result.onSuccess { info ->
                val entity = LibraryFileEntity(
                    channelId = channelId,
                    title = deckTitle.ifBlank { info.fileName },
                    fileName = info.fileName,
                    localPath = info.localPath,
                    mimeType = info.mimeType,
                    fileType = "شرائح",
                    fileSizeBytes = info.fileSizeBytes,
                    uploadedBy = user?.fullName ?: "المدرب",
                    roomCode = _activeMeeting.value?.roomCode
                )
                val id = repository.addLibraryFile(entity)
                val saved = entity.copy(id = id)
                if (channelId > 0L) {
                    repository.addChannelPost(
                        channelId = channelId,
                        authorName = user?.fullName ?: "المدرب",
                        authorRole = user?.role ?: "مدرب",
                        content = "تم نشر عرض شرائح PDF جديد: ${saved.title}",
                        attachedFileId = id,
                        attachedFileName = saved.title
                    )
                }
                if (openForPresentation) {
                    _presentingFile.value = saved
                }
                _snackbarMessage.value = "تم إنشاء عرض الشرائح PDF وحفظه في المكتبة"
            }.onFailure {
                _snackbarMessage.value = "تعذر إنشاء عرض الشرائح"
            }
        }
    }

    fun deleteLibraryFile(file: LibraryFileEntity) {
        viewModelScope.launch {
            if (_presentingFile.value?.id == file.id) {
                _presentingFile.value = null
            }
            withContext(Dispatchers.IO) { runCatching { File(file.localPath).delete() } }
            repository.deleteLibraryFile(file.id)
            _snackbarMessage.value = "تم حذف الملف من المكتبة"
        }
    }

    fun presentFileInMeeting(file: LibraryFileEntity) {
        _presentingFile.value = file
        val active = _activeMeeting.value
        if (active == null) {
            createInstantMeeting("عرض: ${file.title}", "تدريب")
        }
    }

    fun stopPresentingFile() {
        _presentingFile.value = null
    }

    // --- Live Meeting Recording ---

    fun startLocalRecording(): Boolean {
        val meeting = _activeMeeting.value ?: return false
        if (_isRecording.value) return true
        val res = audioRecorder.startRecording(meeting.roomCode, forLiveCall = true)
        return res.fold(
            onSuccess = {
                _isRecording.value = true
                _recordingElapsedSec.value = 0L
                recordingTimerJob?.cancel()
                recordingTimerJob = viewModelScope.launch {
                    while (_isRecording.value) {
                        delay(1000L)
                        _recordingElapsedSec.value += 1L
                    }
                }
                viewModelScope.launch {
                    emitAlert(
                        title = "بدأ تسجيل الاجتماع",
                        body = "جاري حفظ تسجيل الجلسة (${meeting.title}) محلياً.",
                        roomCode = meeting.roomCode
                    )
                }
                _snackbarMessage.value = "بدأ تسجيل الاجتماع وحفظه في مكتبة التسجيلات"
                true
            },
            onFailure = {
                _snackbarMessage.value = "تعذر تسجيل الصوت بالتزامن مع المكالمة المباشرة على هذا الجهاز؛ تحقق من إذن الميكروفون أو جرّب بعد إنهاء الاتصال"
                false
            }
        )
    }

    fun stopLocalRecording() {
        if (!_isRecording.value) return
        _isRecording.value = false
        recordingTimerJob?.cancel()
        recordingTimerJob = null
        val result = audioRecorder.stopRecording() ?: return
        val meeting = _activeMeeting.value
        val user = currentUser.value
        viewModelScope.launch {
            val rec = RecordingEntity(
                roomCode = meeting?.roomCode ?: "LIQ",
                meetingTitle = meeting?.title ?: "تسجيل اجتماع",
                filePath = result.filePath,
                durationSeconds = result.durationSeconds,
                fileSizeBytes = result.fileSizeBytes,
                recordedBy = user?.fullName ?: "المضيف"
            )
            repository.saveRecording(rec)
            emitAlert(
                title = "تم حفظ تسجيل الاجتماع",
                body = "${rec.meetingTitle} (${result.durationSeconds} ثانية) متاح الآن في مكتبة التسجيلات.",
                roomCode = rec.roomCode
            )
            _snackbarMessage.value = "تم حفظ التسجيل بنجاح في تبويب القنوات والمكتبة"
        }
    }

    fun togglePlayRecording(recording: RecordingEntity) {
        if (_playingRecordingId.value == recording.id) {
            recordingPlayer.stop()
            _playingRecordingId.value = null
        } else {
            _playingVoicePostId.value = null
            val started = recordingPlayer.play(recording.id, recording.filePath) {
                _playingRecordingId.value = null
            }
            if (started) {
                _playingRecordingId.value = recording.id
            } else {
                _snackbarMessage.value = "تعذر تشغيل ملف التسجيل"
            }
        }
    }

    fun deleteRecording(recording: RecordingEntity) {
        viewModelScope.launch {
            if (_playingRecordingId.value == recording.id) {
                recordingPlayer.stop()
                _playingRecordingId.value = null
            }
            withContext(Dispatchers.IO) { runCatching { File(recording.filePath).delete() } }
            repository.deleteRecording(recording.id)
            _snackbarMessage.value = "تم حذف التسجيل من الأرشيف المحلي"
        }
    }

    // --- Core Meeting Lifecycle ---

    fun createInstantMeeting(title: String, category: String) {
        val user = currentUser.value
        if (user != null && !user.canCreateMeetings && user.role != "مدير") {
            _snackbarMessage.value = "ليس لديك صلاحية إنشاء اجتماعات جديدة — راجع مدير التطبيق"
            return
        }
        viewModelScope.launch {
            val meeting = repository.createOrScheduleMeeting(
                title = title,
                description = "اجتماع مرئي فوري مباشر",
                category = category,
                hostUserId = user?.id ?: 0L,
                hostName = user?.fullName ?: "المضيف",
                scheduledAtMillis = System.currentTimeMillis(),
                durationMinutes = 60,
                status = "مباشر",
                reminderEnabled = false
            )
            if (cloudRepository.currentUserOrNull() != null) {
                cloudRepository.upsertMeetingToCloud(meeting)
            }
            emitAlert(
                title = "تم إنشاء غرفة اجتماع جديدة",
                body = "${meeting.title} • رمز الغرفة: ${meeting.roomCode}",
                roomCode = meeting.roomCode
            )
            _pendingPreJoinMeeting.value = meeting
        }
    }

    fun joinMeetingByCode(rawInput: String) {
        viewModelScope.launch {
            if (rawInput.isBlank()) {
                _snackbarMessage.value = "يرجى إدخال رمز الغرفة أو رابط الاجتماع"
                return@launch
            }
            val user = currentUser.value
            val meeting = repository.getOrCreateJoinedMeeting(
                rawInput = rawInput,
                hostUserId = user?.id ?: 0L,
                hostName = user?.fullName ?: "مشارك"
            )
            _pendingPreJoinMeeting.value = meeting
        }
    }

    fun joinScheduledMeeting(meeting: MeetingEntity) {
        _pendingPreJoinMeeting.value = meeting
    }

    fun cancelPreJoinLobby() {
        _pendingPreJoinMeeting.value = null
    }

    fun confirmJoinFromLobby(config: PreJoinConfig) {
        val meeting = _pendingPreJoinMeeting.value ?: return
        viewModelScope.launch {
            _pendingPreJoinMeeting.value = null
            repository.updateMeetingStatus(meeting.roomCode, "مباشر")
            if (cloudRepository.currentUserOrNull() != null) {
                cloudRepository.updateMeetingStatusInCloud(meeting.roomCode, "مباشر")
            }
            if (config.passcode.isNotBlank()) {
                repository.updateMeetingPasscode(meeting.roomCode, config.passcode)
            }
            val updated = meeting.copy(
                status = "مباشر",
                passcode = config.passcode.ifBlank { meeting.passcode }
            )
            _activePreJoinConfig.value = config
            emitAlert(
                title = "بدأت الجلسة المرئية",
                body = "${updated.title} • رمز الغرفة: ${updated.roomCode}",
                roomCode = updated.roomCode
            )
            enterMeetingRoom(updated, config)
        }
    }

    fun scheduleMeeting(
        title: String,
        description: String,
        category: String,
        scheduledAtMillis: Long,
        durationMinutes: Int,
        reminderEnabled: Boolean
    ) {
        val user = currentUser.value
        if (user != null && !user.canCreateMeetings && user.role != "مدير") {
            _snackbarMessage.value = "ليس لديك صلاحية جدولة اجتماعات جديدة — راجع مدير التطبيق"
            return
        }
        viewModelScope.launch {
            val meeting = repository.createOrScheduleMeeting(
                title = title,
                description = description,
                category = category,
                hostUserId = user?.id ?: 0L,
                hostName = user?.fullName ?: "المدرب",
                scheduledAtMillis = scheduledAtMillis,
                durationMinutes = durationMinutes,
                status = "قادم",
                reminderEnabled = reminderEnabled
            )
            if (cloudRepository.currentUserOrNull() != null) {
                cloudRepository.upsertMeetingToCloud(meeting)
            }
            if (reminderEnabled) {
                NotificationHelper.scheduleMeetingReminder(
                    context = getApplication(),
                    meetingId = meeting.id,
                    title = meeting.title,
                    roomCode = meeting.roomCode,
                    triggerAtMillis = scheduledAtMillis
                )
            }
            emitAlert(
                title = "تمت جدولة الاجتماع بنجاح",
                body = "${meeting.title} • رمز الغرفة: ${meeting.roomCode}",
                roomCode = meeting.roomCode
            )
            _snackbarMessage.value = "تم حفظ الموعد ومزامنته سحابياً (${meeting.roomCode})"
        }
    }

    fun sendInstantMeetingReminder(meeting: MeetingEntity) {
        viewModelScope.launch {
            emitAlert(
                title = "تذكير فوري: ${meeting.title}",
                body = "رمز الغرفة: ${meeting.roomCode} — اضغط للانضمام فوراً إلى غرفة الاجتماع.",
                roomCode = meeting.roomCode
            )
            _snackbarMessage.value = "تم إرسال إشعار التذكير الفوري"
        }
    }

    fun deleteMeeting(meetingId: Long) {
        viewModelScope.launch {
            val target = meetings.value.firstOrNull { it.id == meetingId }
            repository.deleteMeeting(meetingId)
            if (target != null && cloudRepository.currentUserOrNull() != null) {
                cloudRepository.deleteMeetingFromCloud(target.roomCode)
            }
            _snackbarMessage.value = "تم حذف الاجتماع بنجاح"
        }
    }

    private suspend fun enterMeetingRoom(meeting: MeetingEntity, config: PreJoinConfig) {
        val user = currentUser.value
        val localName = config.displayName.ifBlank { user?.fullName ?: "أنت" }
        val localRole = user?.role ?: "مضيف"
        val isStage = meeting.isStageBroadcast || meeting.category == "بث مسرح" || meeting.channelId > 0L
        val isPrivilegedSpeaker = user == null ||
            meeting.hostUserId == user.id ||
            localRole == "مدير" ||
            localRole == "مشرف" ||
            localRole == "مدرب"

        activeMeetingStartMillis = System.currentTimeMillis()
        _isStageBroadcastMode.value = isStage
        _isLocalOnStage.value = !isStage || isPrivilegedSpeaker
        _hasConfirmedQuickCheck.value = false
        quickCheckJob?.cancel()
        _quickCheckSecondsRemaining.value = 0

        // In Stage vs Audience mode, Audience members enter silently (mic & camera off) to prevent noise & save bandwidth
        val startMutedAudio = if (isStage && !isPrivilegedSpeaker) true else config.startAudioMuted
        val startMutedVideo = if (isStage && !isPrivilegedSpeaker) true else (config.startVideoMuted || config.qualityPreset.audioOnly)

        _isAudioMuted.value = startMutedAudio
        _isVideoMuted.value = startMutedVideo
        _isScreenSharing.value = false
        _isTileViewEnabled.value = false
        _isHandRaised.value = false
        _activeBreakoutRoom.value = null
        _breakoutRooms.value = listOf(
            BreakoutRoomModel("br_1", "المجموعة التدريبية 1", "${meeting.jitsiRoomName}_Group1"),
            BreakoutRoomModel("br_2", "المجموعة التدريبية 2", "${meeting.jitsiRoomName}_Group2")
        )
        _liveAttendees.value = listOf(
            AttendeeUiModel(
                id = "local_self",
                displayName = localName,
                roleLabel = if (isStage && !isPrivilegedSpeaker) "مستمع (أنت)" else "$localRole (أنت)",
                isLocal = true,
                isAudioMuted = startMutedAudio,
                isVideoMuted = startMutedVideo,
                isOnStage = _isLocalOnStage.value
            )
        )
        _activePreJoinConfig.value = config.copy(
            startAudioMuted = startMutedAudio,
            startVideoMuted = startMutedVideo
        )
        _activeMeeting.value = meeting

        // Background automatic attendance join logging (merges fragmented reconnects per user)
        repository.recordAttendanceJoin(
            roomCode = meeting.roomCode,
            channelId = meeting.channelId,
            userId = user?.id ?: 0L,
            userName = localName,
            userRole = localRole
        )

        val existingMessages = repository.observeChatMessages(meeting.roomCode).first()
        if (existingMessages.isEmpty()) {
            val modeNotice = if (isStage) {
                "تم تفعيل قاعة البث بنمط «المسرح والمستمعين» (${meeting.roomCode}) مع تسجيل الحضور التلقائي في الخلفية."
            } else {
                "تم تفعيل غرفة مَدَى سَدْف (${meeting.roomCode}) بجودة (${config.qualityPreset.labelAr}) مع تسجيل الحضور التلقائي."
            }
            repository.saveChatMessage(
                roomCode = meeting.roomCode,
                senderName = "نظام مَدَى سَدْف",
                senderRole = "النظام",
                content = modeNotice,
                isLocalUser = false
            )
        }
    }

    fun leaveActiveMeeting() {
        if (_isRecording.value) {
            stopLocalRecording()
        }
        viewModelScope.launch {
            val current = _activeMeeting.value
            val user = currentUser.value
            stopActivityTimer()
            quickCheckJob?.cancel()
            _quickCheckSecondsRemaining.value = 0
            if (current != null) {
                val endedAtMillis = System.currentTimeMillis()
                val durationSec = ((endedAtMillis - activeMeetingStartMillis) / 1000L).coerceAtLeast(1L)
                // Record automatic leave & generate post-broadcast attendance report
                repository.recordAttendanceLeave(current.roomCode, user?.id ?: 0L)
                val channelName = channels.value.firstOrNull { it.id == current.channelId }?.name.orEmpty()
                val savedAttendanceReport = repository.generateAndSaveAttendanceReport(
                    meeting = current,
                    channelName = channelName,
                    startedAtMillis = activeMeetingStartMillis,
                    endedAtMillis = endedAtMillis
                )
                // Auto-archive summary inside the channel's stream if launched from a Teaching Space / Channel
                if (current.channelId > 0L) {
                    repository.addChannelPost(
                        channelId = current.channelId,
                        authorName = user?.fullName ?: current.hostName,
                        authorRole = user?.role ?: "مدرب",
                        content = "📊 تم حفظ تقرير حضور «${current.title}» تلقائياً في مكتبة القناة — الإجمالي: ${savedAttendanceReport.totalParticipants} • حاضر: ${savedAttendanceReport.presentCount} • متوسط البقاء: ${savedAttendanceReport.averageStayMinutes} د",
                        isSilent = true
                    )
                }

                val msgs = activeRoomMessages.value
                val polls = activeRoomPolls.value
                val notes = activeRoomNotes.value
                val attendeesCount = maxOf(_liveAttendees.value.size, savedAttendanceReport.totalParticipants)
                val completedActions = notes.count { it.isActionItem && it.isCompleted }
                val report = buildMeetingMinutesText(current, durationSec, _liveAttendees.value, polls, notes)
                _lastMeetingRecap.value = MeetingRecap(
                    title = current.title,
                    roomCode = current.roomCode,
                    durationSeconds = durationSec,
                    attendeeCount = attendeesCount,
                    messagesCount = msgs.size,
                    pollsCount = polls.size,
                    notesCount = notes.size,
                    completedActionsCount = completedActions,
                    formattedReport = report,
                    attendanceReport = savedAttendanceReport
                )
                repository.updateMeetingStatus(current.roomCode, "مكتمل")
            }
            _activeMeeting.value = null
            _activeBreakoutRoom.value = null
            _presentingFile.value = null
            _isStageBroadcastMode.value = false
            _isLocalOnStage.value = true
            _liveAttendees.value = emptyList()
        }
    }

    fun buildCurrentMinutesReport(): String {
        val current = _activeMeeting.value ?: return ""
        val durationSec = ((System.currentTimeMillis() - activeMeetingStartMillis) / 1000L).coerceAtLeast(1L)
        return buildMeetingMinutesText(
            meeting = current,
            durationSeconds = durationSec,
            attendees = _liveAttendees.value,
            polls = activeRoomPolls.value,
            notes = activeRoomNotes.value
        )
    }

    private fun buildMeetingMinutesText(
        meeting: MeetingEntity,
        durationSeconds: Long,
        attendees: List<AttendeeUiModel>,
        polls: List<PollEntity>,
        notes: List<MeetingNoteEntity>
    ): String = buildString {
        appendLine("محضر جلسة منصة مَدَى سَدْف")
        appendLine("العنوان: ${meeting.title}")
        appendLine("رمز الغرفة: ${meeting.roomCode}")
        appendLine("المدة: ${durationSeconds / 60} دقيقة و ${durationSeconds % 60} ثانية")
        appendLine("عدد الحضور (${attendees.size}): ${attendees.joinToString("، ") { it.displayName }}")
        appendLine()
        if (notes.isNotEmpty()) {
            appendLine("الملاحظات ومهام المتابعة:")
            notes.forEach { n ->
                val prefix = if (n.isActionItem) {
                    if (n.isCompleted) "[تم] مهمة:" else "[قيد التنفيذ] مهمة:"
                } else "• ملاحظة:"
                val assignee = if (n.assigneeName.isNotBlank()) " (المسؤول: ${n.assigneeName})" else ""
                appendLine("$prefix ${n.content}$assignee")
            }
            appendLine()
        }
        if (polls.isNotEmpty()) {
            appendLine("نتائج استطلاعات الرأي:")
            polls.forEach { p ->
                appendLine("- ${p.question}")
                val opts = p.optionsJoined.split("|")
                val votes = p.votesJoined.split("|").map { it.toIntOrNull() ?: 0 }
                opts.forEachIndexed { idx, opt ->
                    appendLine("   * $opt: ${votes.getOrElse(idx) { 0 }} صوت")
                }
            }
        }
    }

    fun sendLiveReaction(emoji: String) {
        val sender = _activePreJoinConfig.value.displayName.ifBlank { currentUser.value?.fullName ?: "أنت" }
        val reaction = FloatingReaction(System.nanoTime(), emoji, sender)
        _floatingReactions.value = (_floatingReactions.value + reaction).takeLast(12)
        viewModelScope.launch {
            delay(2600L)
            _floatingReactions.value = _floatingReactions.value.filterNot { it.id == reaction.id }
        }
    }

    fun createPoll(question: String, options: List<String>) {
        val roomCode = _activeMeeting.value?.roomCode ?: return
        val creator = _activePreJoinConfig.value.displayName
        viewModelScope.launch {
            repository.createPoll(roomCode, question, options, creator)
            _snackbarMessage.value = "تم نشر استطلاع الرأي بنجاح"
        }
    }

    fun votePoll(poll: PollEntity, optionIndex: Int) {
        viewModelScope.launch { repository.votePoll(poll, optionIndex) }
    }

    fun togglePollClosed(poll: PollEntity) {
        viewModelScope.launch { repository.togglePollClosed(poll) }
    }

    fun addQuestion(text: String) {
        val roomCode = _activeMeeting.value?.roomCode ?: return
        val author = _activePreJoinConfig.value.displayName
        val userId = currentUser.value?.id ?: 0L
        viewModelScope.launch {
            repository.addQuestion(roomCode, author, text)
            repository.incrementAttendanceQuestion(roomCode, userId)
            _snackbarMessage.value = "تمت إضافة السؤال إلى تبويب الأسئلة والأجوبة (Q&A)"
        }
    }

    fun upvoteQuestion(q: MeetingQuestionEntity) {
        viewModelScope.launch { repository.upvoteQuestion(q) }
    }

    fun toggleQuestionAnswered(q: MeetingQuestionEntity) {
        viewModelScope.launch { repository.toggleQuestionAnswered(q) }
    }

    fun addMeetingNote(content: String, isActionItem: Boolean, assigneeName: String) {
        val roomCode = _activeMeeting.value?.roomCode ?: return
        val author = _activePreJoinConfig.value.displayName
        viewModelScope.launch {
            repository.addNote(roomCode, content, isActionItem, assigneeName, author)
        }
    }

    fun toggleNoteCompleted(note: MeetingNoteEntity) {
        viewModelScope.launch { repository.toggleNoteCompleted(note) }
    }

    fun deleteNote(noteId: Long) {
        viewModelScope.launch { repository.deleteNote(noteId) }
    }

    fun createBreakoutRoom(name: String) {
        val meeting = _activeMeeting.value ?: return
        val cleanName = name.trim().ifBlank { "مجموعة ${_breakoutRooms.value.size + 1}" }
        val idx = _breakoutRooms.value.size + 1
        val model = BreakoutRoomModel(
            id = "br_${System.currentTimeMillis()}",
            name = cleanName,
            jitsiSubRoomName = "${meeting.jitsiRoomName}_Breakout$idx"
        )
        _breakoutRooms.value = _breakoutRooms.value + model
        _snackbarMessage.value = "تم إنشاء الغرفة الفرعية: $cleanName"
    }

    fun switchToBreakoutRoom(room: BreakoutRoomModel) {
        _activeBreakoutRoom.value = room
        _snackbarMessage.value = "تم الانتقال إلى ${room.name}"
    }

    fun returnToMainRoom() {
        _activeBreakoutRoom.value = null
        _snackbarMessage.value = "تمت العودة إلى الغرفة الرئيسية"
    }

    fun updateActiveRoomPasscode(passcode: String) {
        val current = _activeMeeting.value ?: return
        viewModelScope.launch {
            repository.updateMeetingPasscode(current.roomCode, passcode.trim())
            _activeMeeting.value = current.copy(passcode = passcode.trim())
            _snackbarMessage.value = if (passcode.isBlank()) {
                "تم إلغاء قفل كلمة مرور الغرفة"
            } else {
                "تم قفل الغرفة بكلمة مرور: ${passcode.trim()}"
            }
        }
    }

    fun startActivityTimer(minutes: Int) {
        timerJob?.cancel()
        _activityTimerRemainingSec.value = minutes * 60
        timerJob = viewModelScope.launch {
            while (_activityTimerRemainingSec.value > 0) {
                delay(1000L)
                _activityTimerRemainingSec.value = (_activityTimerRemainingSec.value - 1).coerceAtLeast(0)
            }
            val room = _activeMeeting.value?.roomCode
            emitAlert(
                title = "انتهى وقت النشاط التدريبي",
                body = "اكتمل المؤقت المحدد ($minutes دقيقة) في الغرفة ${room.orEmpty()}.",
                roomCode = room
            )
        }
    }

    fun stopActivityTimer() {
        timerJob?.cancel()
        timerJob = null
        _activityTimerRemainingSec.value = 0
    }

    fun toggleLocalHandRaised() {
        val next = !_isHandRaised.value
        val now = System.currentTimeMillis()
        _isHandRaised.value = next
        _liveAttendees.value = _liveAttendees.value.map {
            if (it.isLocal) it.copy(
                isHandRaised = next,
                handRaisedAtMillis = if (next) now else 0L
            ) else it
        }
        if (next) {
            sendLiveReaction("✋")
            val roomCode = _activeMeeting.value?.roomCode
            val userId = currentUser.value?.id ?: 0L
            if (roomCode != null) {
                viewModelScope.launch {
                    repository.incrementAttendanceHandRaise(roomCode, userId)
                }
            }
            _snackbarMessage.value = "تم رفع اليد وإدراج طلبك في قائمة التحدث"
        }
    }

    fun promoteAttendeeToStage(attendeeId: String) {
        _liveAttendees.value = _liveAttendees.value.map {
            if (it.id == attendeeId) {
                if (it.isLocal) _isLocalOnStage.value = true
                it.copy(
                    isOnStage = true,
                    isHandRaised = false,
                    handRaisedAtMillis = 0L,
                    isAudioMuted = false,
                    roleLabel = if (it.isLocal) "متحدث على المسرح (أنت)" else "متحدث على المسرح"
                )
            } else it
        }
        val target = _liveAttendees.value.firstOrNull { it.id == attendeeId }
        if (target != null) {
            _snackbarMessage.value = "تم تصعيد ${target.displayName} إلى المسرح"
        }
    }

    fun demoteAttendeeToAudience(attendeeId: String) {
        _liveAttendees.value = _liveAttendees.value.map {
            if (it.id == attendeeId) {
                if (it.isLocal) {
                    _isLocalOnStage.value = false
                    _isAudioMuted.value = true
                    _isVideoMuted.value = true
                }
                it.copy(
                    isOnStage = false,
                    isAudioMuted = true,
                    isVideoMuted = true,
                    roleLabel = if (it.isLocal) "مستمع (أنت)" else "مستمع"
                )
            } else it
        }
        val target = _liveAttendees.value.firstOrNull { it.id == attendeeId }
        if (target != null) {
            _snackbarMessage.value = "تم إنزال ${target.displayName} إلى قائمة المستمعين بصمت"
        }
    }

    fun muteAllAudience() {
        _liveAttendees.value = _liveAttendees.value.map { attendee ->
            if (!attendee.isOnStage || !attendee.isLocal) {
                attendee.copy(isAudioMuted = true)
            } else attendee
        }
        _snackbarMessage.value = "تم كتم صوت جميع المستمعين والمشاركين"
    }

    fun launchQuickAttendanceCheck(durationSeconds: Int = 30) {
        quickCheckJob?.cancel()
        _hasConfirmedQuickCheck.value = false
        _quickCheckSecondsRemaining.value = durationSeconds
        _snackbarMessage.value = "تم إطلاق تأكيد الحضور السريع لمدة $durationSeconds ثانية"
        quickCheckJob = viewModelScope.launch {
            while (_quickCheckSecondsRemaining.value > 0) {
                delay(1000L)
                _quickCheckSecondsRemaining.value = (_quickCheckSecondsRemaining.value - 1).coerceAtLeast(0)
            }
        }
    }

    fun confirmQuickAttendanceCheck() {
        if (_hasConfirmedQuickCheck.value) return
        _hasConfirmedQuickCheck.value = true
        val roomCode = _activeMeeting.value?.roomCode ?: return
        val userId = currentUser.value?.id ?: 0L
        viewModelScope.launch {
            repository.markAttendanceQuickCheckVerified(roomCode, userId)
            sendLiveReaction("✅")
            _snackbarMessage.value = "تم توثيق حضورك السريع بنجاح في تقرير الجلسة"
        }
    }

    fun deleteAttendanceReport(id: Long) {
        viewModelScope.launch {
            repository.deleteAttendanceReport(id)
            _snackbarMessage.value = "تم حذف تقرير الحضور"
        }
    }

    fun onJitsiParticipantJoined(id: String, name: String) {
        val safeId = id.ifBlank { "p_${System.currentTimeMillis()}" }
        val current = _liveAttendees.value
        val isStage = _isStageBroadcastMode.value
        if (current.none { it.id == safeId }) {
            _liveAttendees.value = current + AttendeeUiModel(
                id = safeId,
                displayName = name.ifBlank { "مشارك" },
                roleLabel = if (isStage) "مستمع" else "مشارك مباشر",
                isLocal = false,
                isAudioMuted = isStage,
                isVideoMuted = isStage,
                isOnStage = !isStage
            )
            viewModelScope.launch {
                val meeting = _activeMeeting.value
                if (meeting != null) {
                    repository.recordAttendanceJoin(
                        roomCode = meeting.roomCode,
                        channelId = meeting.channelId,
                        userId = safeId.hashCode().toLong().let { if (it < 0) -it else it }.coerceAtLeast(10_000L),
                        userName = name.ifBlank { "مشارك" },
                        userRole = if (isStage) "مستمع" else "مشارك"
                    )
                }
                val room = meeting?.roomCode
                emitAlert(
                    title = "انضمام مشارك جديد",
                    body = "انضم $name إلى الغرفة ${room.orEmpty()}",
                    roomCode = room
                )
            }
        }
    }

    fun onJitsiParticipantLeft(id: String) {
        val roomCode = _activeMeeting.value?.roomCode
        _liveAttendees.value = _liveAttendees.value.filterNot { it.id == id }
        if (roomCode != null) {
            val remoteUid = id.hashCode().toLong().let { if (it < 0) -it else it }.coerceAtLeast(10_000L)
            viewModelScope.launch {
                repository.recordAttendanceLeave(roomCode, remoteUid)
            }
        }
    }

    fun onJitsiAudioMuteChanged(muted: Boolean) {
        _isAudioMuted.value = muted
        _liveAttendees.value = _liveAttendees.value.map {
            if (it.isLocal) it.copy(isAudioMuted = muted) else it
        }
    }

    fun onJitsiVideoMuteChanged(muted: Boolean) {
        _isVideoMuted.value = muted
        _liveAttendees.value = _liveAttendees.value.map {
            if (it.isLocal) it.copy(isVideoMuted = muted) else it
        }
    }

    fun onJitsiScreenShareChanged(sharing: Boolean) {
        _isScreenSharing.value = sharing
    }

    fun onJitsiTileViewChanged(enabled: Boolean) {
        _isTileViewEnabled.value = enabled
    }

    fun onIncomingJitsiMessage(sender: String, text: String) {
        val roomCode = _activeMeeting.value?.roomCode ?: return
        viewModelScope.launch {
            repository.saveChatMessage(
                roomCode = roomCode,
                senderName = sender.ifBlank { "مشارك" },
                senderRole = "مشارك",
                content = text,
                isLocalUser = false
            )
        }
    }

    fun sendRoomChatMessage(content: String) {
        val roomCode = _activeMeeting.value?.roomCode ?: return
        val user = currentUser.value
        val name = _activePreJoinConfig.value.displayName.ifBlank { user?.fullName ?: "أنت" }
        viewModelScope.launch {
            repository.saveChatMessage(
                roomCode = roomCode,
                senderName = name,
                senderRole = user?.role ?: "مشارك",
                content = content,
                isLocalUser = true
            )
        }
    }

    // --- User Accounts, Registration, Sign-In & Sign-Out ---

    fun registerUser(
        fullName: String,
        username: String = "",
        email: String,
        phone: String = "",
        password: String,
        role: String,
        department: String,
        inviteCode: String = "",
        avatarColorIndex: Int? = null,
        createdByAdmin: Boolean = false,
        switchImmediately: Boolean = true,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val result = repository.registerUser(
                fullName = fullName,
                username = username,
                email = email,
                phone = phone,
                password = password,
                role = role,
                department = department,
                avatarColorIndex = avatarColorIndex,
                inviteCode = inviteCode,
                createdByAdmin = createdByAdmin,
                switchImmediately = switchImmediately
            )
            result.onSuccess { user ->
                repository.recordAudit(
                    actorName = if (createdByAdmin) (currentUser.value?.fullName ?: "المدير") else user.fullName,
                    actionTitle = if (createdByAdmin) "إنشاء حساب مستخدم بواسطة الإدارة" else "تسجيل حساب مستخدم جديد",
                    details = "${user.fullName} (@${user.username}) • ${user.role}",
                    category = "حسابات"
                )
                _snackbarMessage.value = if (!user.isApproved) {
                    "تم إنشاء حساب ${user.fullName} وهو بانتظار موافقة مدير التطبيق"
                } else if (switchImmediately) {
                    "تم إنشاء الحساب وتفعيله: ${user.fullName}"
                } else {
                    "تمت إضافة حساب ${user.fullName} إلى قاعدة البيانات بنجاح"
                }
                onSuccess()
            }.onFailure { err ->
                _snackbarMessage.value = err.message ?: "تعذر إنشاء الحساب"
            }
        }
    }

    fun loginUser(identifier: String, password: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            val result = repository.loginUser(identifier, password)
            result.onSuccess { user ->
                _snackbarMessage.value = "مرحباً بك مجدداً، ${user.fullName}"
                onSuccess()
            }.onFailure { err ->
                _snackbarMessage.value = err.message ?: "فشل تسجيل الدخول"
            }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            _showAdminConsole.value = false
            _showProfileCenter.value = false
            onFirebaseUserSignedOut()
            GoogleAuthManager.signOut(getApplication())
            repository.signOutCurrentUser()
            _snackbarMessage.value = "تم تسجيل الخروج من الحساب السحابي بنجاح"
        }
    }

    fun switchActiveUser(user: UserEntity) {
        viewModelScope.launch {
            repository.switchActiveUser(user.id)
                .onSuccess {
                    if (it.role != "مدير" && it.role != "مشرف") {
                        _showAdminConsole.value = false
                    }
                    _snackbarMessage.value = "تم التبديل إلى حساب ${it.fullName}"
                }
                .onFailure { err ->
                    _snackbarMessage.value = err.message ?: "تعذر التبديل إلى هذا الحساب"
                }
        }
    }

    fun updateUserRole(user: UserEntity, newRole: String) {
        viewModelScope.launch {
            val isPriv = newRole == "مدير" || newRole == "مشرف"
            val isTrainer = newRole == "مدرب"
            repository.updateUser(
                user.copy(
                    role = newRole,
                    canBroadcastChannels = isPriv || isTrainer,
                    canManageFiles = isPriv || isTrainer,
                    canModerateChat = isPriv
                )
            )
            repository.recordAudit(
                actorName = currentUser.value?.fullName ?: "المدير",
                actionTitle = "تغيير دور مستخدم",
                details = "${user.fullName} -> $newRole",
                category = "حسابات"
            )
            _snackbarMessage.value = "تم تحديث دور ${user.fullName} إلى $newRole"
        }
    }

    fun deleteUser(user: UserEntity) {
        viewModelScope.launch {
            val deleted = repository.deleteUser(user.id)
            if (deleted) {
                repository.recordAudit(
                    actorName = currentUser.value?.fullName ?: "المدير",
                    actionTitle = "حذف حساب مستخدم",
                    details = "${user.fullName} (${user.email})",
                    category = "حسابات"
                )
            }
            _snackbarMessage.value = if (deleted) {
                "تم حذف المستخدم ${user.fullName}"
            } else {
                "لا يمكن حذف آخر مستخدم متبقٍ في النظام"
            }
        }
    }

    fun markAllNotificationsRead() {
        viewModelScope.launch { repository.markAllNotificationsRead() }
    }

    fun clearNotifications() {
        viewModelScope.launch { repository.clearAllNotifications() }
    }

    fun regenerateWebPairingCode() {
        val fresh = generateWebPairingCode()
        _webPairingCode.value = fresh
        viewModelScope.launch {
            if (cloudRepository.currentUserOrNull() != null) {
                cloudRepository.publishWebPairingCodeToCloud(
                    code = fresh,
                    displayName = currentUser.value?.fullName ?: "مستخدم مَدَى سَدْف",
                    officialWebUrl = officialWebAppUrl.value
                )
            }
        }
        _snackbarMessage.value = "تم توليد رمز ربط سحابي جديد لتطبيق مَدَى سَدْف ويب"
    }

    fun updateOfficialWebAppUrl(rawUrl: String) {
        val safeHttps = SafeUrlHelper.sanitizeHttpsUrl(rawUrl)?.trimEnd('/')
        if (safeHttps == null) {
            _snackbarMessage.value = "يرجى إدخال رابط HTTPS رسمي صحيح (مثل https://web.madasadaf.com)"
            return
        }
        viewModelScope.launch {
            repository.updateOfficialWebAppUrl(
                httpsUrl = safeHttps,
                actorName = currentUser.value?.fullName ?: "المدير"
            )
            if (cloudRepository.currentUserOrNull() != null) {
                cloudRepository.syncOfficialWebUrlToCloud(safeHttps)
            }
            _snackbarMessage.value = "تم حفظ النطاق الرسمي ومزامنته لتطبيق مَدَى سَدْف ويب"
        }
    }

    private fun generateWebPairingCode(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val random = SecureRandom()
        val part = (1..4).map { alphabet[random.nextInt(alphabet.length)] }.joinToString("")
        val digits = (1..4).map { random.nextInt(10) }.joinToString("")
        return "MSDF-$part-$digits"
    }

    private suspend fun emitAlert(title: String, body: String, roomCode: String?) {
        repository.addNotificationRecord(title, body, roomCode)
        if (notificationsEnabled.value) {
            NotificationHelper.showInstantNotification(
                context = getApplication(),
                title = title,
                body = body,
                roomCode = roomCode
            )
        }
    }

    // --- Social Following, 1-on-1 Direct Messaging & Direct Audio/Video Calling ---

    fun openDirectChat(peerUserId: Long) {
        _activeDirectChatPeerId.value = peerUserId
        val myId = currentUser.value?.id ?: return
        viewModelScope.launch {
            repository.purgeExpiredDirectMessages()
            repository.markConversationRead(myId, peerUserId)
        }
    }

    fun togglePinConversation(peerUserId: Long) {
        val myId = currentUser.value?.id ?: return
        viewModelScope.launch {
            val nowPinned = repository.togglePinConversation(myId, peerUserId)
            _snackbarMessage.value = if (nowPinned) "تم تثبيت المحادثة في الأعلى" else "تم إلغاء تثبيت المحادثة"
        }
    }

    fun toggleArchiveConversation(peerUserId: Long) {
        val myId = currentUser.value?.id ?: return
        viewModelScope.launch {
            val nowArchived = repository.toggleArchiveConversation(myId, peerUserId)
            _snackbarMessage.value = if (nowArchived) "تم نقل المحادثة إلى المؤرشفة" else "تمت استعادة المحادثة من الأرشيف"
        }
    }

    fun setConversationFolder(peerUserId: Long, folderTag: String) {
        val myId = currentUser.value?.id ?: return
        viewModelScope.launch {
            repository.setConversationFolder(myId, peerUserId, folderTag)
            _snackbarMessage.value = "تم نقل المحادثة إلى مجلد ($folderTag)"
        }
    }

    fun setDisappearingTimer(peerUserId: Long, durationMillis: Long) {
        val myId = currentUser.value?.id ?: return
        viewModelScope.launch {
            repository.setDisappearingTimer(myId, peerUserId, durationMillis)
            val label = formatDisappearingDuration(durationMillis)
            _snackbarMessage.value = if (durationMillis > 0L) {
                "تم تفعيل الرسائل ذاتية الاختفاء بعد $label"
            } else {
                "تم إيقاف مؤقت الرسائل ذاتية الاختفاء"
            }
        }
    }

    private fun formatDisappearingDuration(durationMillis: Long): String = when (durationMillis) {
        60_000L -> "دقيقة واحدة"
        3_600_000L -> "ساعة واحدة"
        86_400_000L -> "24 ساعة"
        604_800_000L -> "7 أيام"
        else -> "إيقاف"
    }

    fun closeDirectChat() {
        _activeDirectChatPeerId.value = null
        if (_isRecordingDirectVoice.value) {
            _isRecordingDirectVoice.value = false
            directVoiceTimerJob?.cancel()
            voiceNoteRecorder.stopRecording()
        }
    }

    fun toggleFollowUser(target: UserEntity) {
        val me = currentUser.value ?: return
        if (me.id == target.id) return
        viewModelScope.launch {
            val nowFollowing = repository.toggleFollow(me.id, target.id)
            if (nowFollowing) {
                emitAlert(
                    title = "متابعة جديدة",
                    body = "بدأت متابعة ${target.fullName} (@${target.username.ifBlank { target.email.substringBefore("@") }})",
                    roomCode = null
                )
            }
            _snackbarMessage.value = if (nowFollowing) {
                "تمت متابعة ${target.fullName}"
            } else {
                "تم إلغاء متابعة ${target.fullName}"
            }
        }
    }

    fun sendDirectTextMessage(
        peer: UserEntity,
        text: String,
        replyTo: DirectMessageEntity? = null
    ) {
        val me = currentUser.value ?: return
        if (text.isBlank()) return
        val replySnippet = replyTo?.let { "${it.senderName}: ${it.content.take(90)}" }
        viewModelScope.launch {
            val expiresAt = repository.computeDisappearingExpiryMillis(me.id, peer.id)
            repository.sendDirectMessage(
                senderId = me.id,
                receiverId = peer.id,
                senderName = me.fullName,
                content = text,
                messageType = "text",
                replyToMessageId = replyTo?.id,
                replyToSenderName = replyTo?.senderName,
                replyToSnippet = replyTo?.content?.take(120),
                expiresAtMillis = expiresAt
            )
            repository.markConversationRead(me.id, peer.id)
            if (cloudRepository.currentUserOrNull() != null) {
                val peerUid = peer.email.removePrefix("cloud_").substringBefore("@")
                if (peerUid.isNotBlank()) {
                    cloudRepository.sendDirectMessageToCloud(
                        receiverUid = peerUid,
                        senderName = me.fullName,
                        content = text.trim(),
                        messageType = "text",
                        replyToSnippet = replySnippet,
                        expiresAtMillis = expiresAt
                    )
                }
            }
        }
    }

    fun reactToDirectMessage(msg: DirectMessageEntity, emoji: String) {
        viewModelScope.launch {
            repository.reactToDirectMessage(msg, emoji)
        }
    }

    fun editDirectMessage(msg: DirectMessageEntity, newContent: String) {
        if (newContent.isBlank()) return
        viewModelScope.launch {
            repository.editDirectMessage(msg, newContent)
            _snackbarMessage.value = "تم تعديل الرسالة"
        }
    }

    fun blockUser(target: UserEntity, reason: String = "حظر بواسطة المستخدم") {
        val me = currentUser.value ?: return
        if (me.id == target.id) return
        viewModelScope.launch {
            repository.blockUser(me.id, target, reason)
            if (_activeDirectChatPeerId.value == target.id) {
                closeDirectChat()
            }
            if (cloudRepository.currentUserOrNull() != null) {
                cloudRepository.syncBlockedUserToCloud(
                    blockedUid = "u_${target.id}_${target.username}",
                    blockedUserName = target.fullName,
                    reason = reason
                )
            }
            _snackbarMessage.value = "تم حظر ${target.fullName} وإخفاء محتواه من محادثاتك"
        }
    }

    fun unblockUser(blockedUserId: Long) {
        val me = currentUser.value ?: return
        viewModelScope.launch {
            val target = blockedUsers.value.firstOrNull { it.blockedUserId == blockedUserId }
            repository.unblockUser(me.id, blockedUserId)
            if (cloudRepository.currentUserOrNull() != null && target != null) {
                cloudRepository.removeBlockedUserFromCloud("u_${target.blockedUserId}_${target.blockedUserHandle}")
            }
            _snackbarMessage.value = "تم إلغاء الحظر عن ${target?.blockedUserName ?: "المستخدم"}"
        }
    }

    fun submitContentReport(
        targetType: String,
        targetId: Long,
        targetOwnerName: String,
        contentSnippet: String,
        reason: String
    ) {
        val me = currentUser.value ?: return
        viewModelScope.launch {
            val created = repository.submitContentReport(
                reporterUserId = me.id,
                reporterName = me.fullName,
                targetType = targetType,
                targetId = targetId,
                targetOwnerName = targetOwnerName,
                contentSnippet = contentSnippet,
                reason = reason
            )
            if (cloudRepository.currentUserOrNull() != null) {
                cloudRepository.submitContentReportToCloud(created)
            }
            repository.recordAudit(
                actorName = me.fullName,
                actionTitle = "بلاغ عن محتوى ($targetType)",
                details = "ضد $targetOwnerName — السبب: $reason",
                category = "إشراف"
            )
            _snackbarMessage.value = "شكراً لك، تم إرسال البلاغ للإدارة لمراجعته واتخاذ الإجراء اللازم"
        }
    }

    fun resolveContentReport(
        report: ContentReportEntity,
        newStatus: String,
        adminNotes: String,
        deleteTargetContent: Boolean
    ) {
        val actor = currentUser.value?.fullName ?: "المدير العام"
        viewModelScope.launch {
            repository.resolveContentReport(report, newStatus, adminNotes, deleteTargetContent)
            repository.recordAudit(
                actorName = actor,
                actionTitle = "معالجة بلاغ محتوى ($newStatus)",
                details = "${report.targetType} • ${report.targetOwnerName} (${if (deleteTargetContent) "تم حذف/تجميد الهدف" else "دون حذف"})",
                category = "إشراف"
            )
            _snackbarMessage.value = if (deleteTargetContent) {
                "تم حذف المحتوى المخالف وتحديث حالة البلاغ"
            } else {
                "تم تحديث حالة البلاغ إلى ($newStatus)"
            }
        }
    }

    fun deleteContentReport(reportId: Long) {
        viewModelScope.launch {
            repository.deleteContentReport(reportId)
            _snackbarMessage.value = "تم حذف سجل البلاغ"
        }
    }

    fun sendDirectFileAttachment(peer: UserEntity, uri: Uri) {
        val me = currentUser.value ?: return
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                LocalLibraryFileHelper.importUriToLibrary(getApplication(), uri)
            }
            result.onSuccess { info ->
                val fileEntity = LibraryFileEntity(
                    channelId = 0L,
                    title = info.fileName,
                    fileName = info.fileName,
                    localPath = info.localPath,
                    mimeType = info.mimeType,
                    fileType = info.fileType,
                    fileSizeBytes = info.fileSizeBytes,
                    uploadedBy = me.fullName
                )
                val fileId = repository.addLibraryFile(fileEntity)
                val expiresAt = repository.computeDisappearingExpiryMillis(me.id, peer.id)
                val fileText = "أرسل ملفاً: ${info.fileName} (${info.fileType})"
                repository.sendDirectMessage(
                    senderId = me.id,
                    receiverId = peer.id,
                    senderName = me.fullName,
                    content = fileText,
                    messageType = "file",
                    attachedFileId = fileId,
                    attachedFileName = info.fileName,
                    expiresAtMillis = expiresAt
                )
                if (cloudRepository.currentUserOrNull() != null) {
                    val peerUid = peer.email.removePrefix("cloud_").substringBefore("@")
                    if (peerUid.isNotBlank()) {
                        cloudRepository.sendDirectMessageToCloud(
                            receiverUid = peerUid,
                            senderName = me.fullName,
                            content = fileText,
                            messageType = "file",
                            attachedFileName = info.fileName,
                            expiresAtMillis = expiresAt
                        )
                    }
                }
                _snackbarMessage.value = "تم إرسال الملف إلى ${peer.fullName}"
            }.onFailure {
                _snackbarMessage.value = "تعذر إرفاق الملف"
            }
        }
    }

    fun startDirectVoiceNote(peer: UserEntity): Boolean {
        if (_isRecordingDirectVoice.value) return true
        val res = voiceNoteRecorder.startRecording("DM_${peer.id}", forVoiceNote = true)
        return res.fold(
            onSuccess = {
                _isRecordingDirectVoice.value = true
                _directVoiceElapsedSec.value = 0L
                directVoiceTimerJob?.cancel()
                directVoiceTimerJob = viewModelScope.launch {
                    while (_isRecordingDirectVoice.value) {
                        delay(1000L)
                        _directVoiceElapsedSec.value += 1L
                    }
                }
                true
            },
            onFailure = {
                _snackbarMessage.value = "يرجى منح إذن الميكروفون لتسجيل رسالة صوتية"
                false
            }
        )
    }

    fun stopAndSendDirectVoiceNote(peer: UserEntity) {
        if (!_isRecordingDirectVoice.value) return
        _isRecordingDirectVoice.value = false
        directVoiceTimerJob?.cancel()
        directVoiceTimerJob = null
        val result = voiceNoteRecorder.stopRecording() ?: return
        val me = currentUser.value ?: return
        viewModelScope.launch {
            val expiresAt = repository.computeDisappearingExpiryMillis(me.id, peer.id)
            val voiceText = "رسالة صوتية خاصة (${result.durationSeconds} ثانية)"
            repository.sendDirectMessage(
                senderId = me.id,
                receiverId = peer.id,
                senderName = me.fullName,
                content = voiceText,
                messageType = "voice",
                voiceNotePath = result.filePath,
                voiceDurationSec = result.durationSeconds,
                expiresAtMillis = expiresAt
            )
            var syncedAudioCloud = false
            if (cloudRepository.currentUserOrNull() != null) {
                val peerUid = peer.email.removePrefix("cloud_").substringBefore("@")
                if (peerUid.isNotBlank()) {
                    val encodedAudio = withContext(Dispatchers.IO) {
                        VoiceNoteCodec.encodeFileToBase64(result.filePath)
                    }
                    syncedAudioCloud = encodedAudio != null
                    cloudRepository.sendDirectMessageToCloud(
                        receiverUid = peerUid,
                        senderName = me.fullName,
                        content = voiceText,
                        messageType = "voice",
                        expiresAtMillis = expiresAt,
                        voiceAudioBase64 = encodedAudio,
                        voiceDurationSec = result.durationSeconds
                    )
                }
            }
            _snackbarMessage.value = if (syncedAudioCloud) {
                "تم إرسال ومزامنة الرسالة الصوتية سحابياً"
            } else {
                "تم إرسال الرسالة الصوتية (حُفظ الملف الصوتي محلياً)"
            }
        }
    }

    fun togglePlayDirectVoiceMessage(msg: DirectMessageEntity) {
        val path = msg.voiceNotePath ?: return
        if (_playingDirectVoiceMsgId.value == msg.id) {
            recordingPlayer.stop()
            _playingDirectVoiceMsgId.value = null
        } else {
            _playingRecordingId.value = null
            _playingVoicePostId.value = null
            val ok = recordingPlayer.play(msg.id, path) {
                _playingDirectVoiceMsgId.value = null
            }
            if (ok) {
                _playingDirectVoiceMsgId.value = msg.id
            } else {
                _snackbarMessage.value = "تعذر تشغيل الرسالة الصوتية"
            }
        }
    }

    fun deleteDirectMessage(msg: DirectMessageEntity) {
        viewModelScope.launch {
            if (_playingDirectVoiceMsgId.value == msg.id) {
                recordingPlayer.stop()
                _playingDirectVoiceMsgId.value = null
            }
            msg.voiceNotePath?.let { p ->
                withContext(Dispatchers.IO) { runCatching { File(p).delete() } }
            }
            repository.deleteDirectMessage(msg.id)
        }
    }

    fun startDirectCall(peer: UserEntity, isVideo: Boolean) {
        val me = currentUser.value ?: return
        viewModelScope.launch {
            val callLabel = if (isVideo) "مكالمة فيديو مع ${peer.fullName}" else "مكالمة صوتية مع ${peer.fullName}"
            val meeting = repository.createOrScheduleMeeting(
                title = callLabel,
                description = if (isVideo) "اتصال فيديو مباشر بين المستخدمين" else "اتصال صوتي مباشر بين المستخدمين",
                category = if (isVideo) "اتصال فيديو" else "اتصال صوتي",
                hostUserId = me.id,
                hostName = me.fullName,
                scheduledAtMillis = System.currentTimeMillis(),
                durationMinutes = 30,
                status = "مباشر",
                reminderEnabled = false
            )
            repository.saveCallLog(
                CallLogEntity(
                    callerId = me.id,
                    calleeId = peer.id,
                    callerName = me.fullName,
                    calleeName = peer.fullName,
                    roomCode = meeting.roomCode,
                    isVideo = isVideo,
                    status = "مباشرة"
                )
            )
            val callExpiresAt = repository.computeDisappearingExpiryMillis(me.id, peer.id)
            val callText = if (isVideo) "بدأ مكالمة فيديو مباشرة — اضغط للانضمام فوراً" else "بدأ مكالمة صوتية مباشرة — اضغط للانضمام فوراً"
            repository.sendDirectMessage(
                senderId = me.id,
                receiverId = peer.id,
                senderName = me.fullName,
                content = callText,
                messageType = "call",
                callRoomCode = meeting.roomCode,
                isVideoCall = isVideo,
                expiresAtMillis = callExpiresAt
            )
            if (cloudRepository.currentUserOrNull() != null) {
                val peerUid = peer.email.removePrefix("cloud_").substringBefore("@")
                if (peerUid.isNotBlank()) {
                    cloudRepository.sendDirectMessageToCloud(
                        receiverUid = peerUid,
                        senderName = me.fullName,
                        content = callText,
                        messageType = "call",
                        callRoomCode = meeting.roomCode,
                        videoCall = isVideo,
                        expiresAtMillis = callExpiresAt
                    )
                    cloudRepository.syncCallLogToCloud(
                        calleeUid = peerUid,
                        callerName = me.fullName,
                        calleeName = peer.fullName,
                        roomCode = meeting.roomCode,
                        videoCall = isVideo
                    )
                }
            }
            emitAlert(
                title = if (isVideo) "مكالمة فيديو مباشرة" else "مكالمة صوتية مباشرة",
                body = "${me.fullName} يتصل بـ ${peer.fullName} • الرمز: ${meeting.roomCode}",
                roomCode = meeting.roomCode
            )
            val config = PreJoinConfig(
                displayName = me.fullName,
                startAudioMuted = false,
                startVideoMuted = !isVideo,
                qualityPreset = if (isVideo) VideoQualityPreset.HD else VideoQualityPreset.AUDIO_ONLY
            )
            _activePreJoinConfig.value = config
            enterMeetingRoom(meeting, config)
        }
    }

    fun forwardDirectMessageToPeer(msg: DirectMessageEntity, targetPeer: UserEntity) {
        val me = currentUser.value ?: return
        val forwardedBody = "↪️ مُعاد توجيهها من ${msg.senderName}:\n${msg.content}"
        viewModelScope.launch {
            val expiresAt = repository.computeDisappearingExpiryMillis(me.id, targetPeer.id)
            repository.sendDirectMessage(
                senderId = me.id,
                receiverId = targetPeer.id,
                senderName = me.fullName,
                content = forwardedBody,
                messageType = if (msg.messageType == "file") "file" else "text",
                attachedFileId = msg.attachedFileId,
                attachedFileName = msg.attachedFileName,
                expiresAtMillis = expiresAt
            )
            if (cloudRepository.currentUserOrNull() != null) {
                val peerUid = targetPeer.email.removePrefix("cloud_").substringBefore("@")
                if (peerUid.isNotBlank()) {
                    cloudRepository.sendDirectMessageToCloud(
                        receiverUid = peerUid,
                        senderName = me.fullName,
                        content = forwardedBody,
                        messageType = if (msg.messageType == "file") "file" else "text",
                        attachedFileName = msg.attachedFileName,
                        expiresAtMillis = expiresAt
                    )
                }
            }
            _snackbarMessage.value = "تمت إعادة توجيه الرسالة إلى ${targetPeer.fullName}"
        }
    }

    fun forwardDirectMessageToSaved(msg: DirectMessageEntity) {
        val me = currentUser.value ?: return
        viewModelScope.launch {
            repository.savePersonalBookmark(
                userId = me.id,
                title = "رسالة محفوظة من ${msg.senderName}",
                content = msg.content.ifBlank { msg.attachedFileName ?: "مرفق" },
                sourceLabel = "محادثة خاصة • ${msg.senderName}",
                attachedFileId = msg.attachedFileId,
                linkedRoomCode = msg.callRoomCode
            )
            if (cloudRepository.currentUserOrNull() != null) {
                cloudRepository.saveBookmarkToCloud(
                    SavedMessageEntity(
                        userId = me.id,
                        title = "رسالة محفوظة من ${msg.senderName}",
                        content = msg.content.ifBlank { msg.attachedFileName ?: "مرفق" },
                        sourceLabel = "محادثة خاصة • ${msg.senderName}",
                        attachedFileId = msg.attachedFileId,
                        linkedRoomCode = msg.callRoomCode
                    )
                )
            }
            _snackbarMessage.value = "تم حفظ الرسالة في «الرسائل المحفوظة»"
        }
    }

    fun forwardChannelPostToPeer(post: ChannelPostEntity, channelName: String, targetPeer: UserEntity) {
        val me = currentUser.value ?: return
        val forwardedBody = "↪️ من قناة #$channelName (${post.authorName}):\n${post.content}"
        viewModelScope.launch {
            val expiresAt = repository.computeDisappearingExpiryMillis(me.id, targetPeer.id)
            repository.sendDirectMessage(
                senderId = me.id,
                receiverId = targetPeer.id,
                senderName = me.fullName,
                content = forwardedBody,
                messageType = if (post.attachedFileId != null) "file" else "text",
                attachedFileId = post.attachedFileId,
                attachedFileName = post.attachedFileName,
                expiresAtMillis = expiresAt
            )
            if (cloudRepository.currentUserOrNull() != null) {
                val peerUid = targetPeer.email.removePrefix("cloud_").substringBefore("@")
                if (peerUid.isNotBlank()) {
                    cloudRepository.sendDirectMessageToCloud(
                        receiverUid = peerUid,
                        senderName = me.fullName,
                        content = forwardedBody,
                        messageType = if (post.attachedFileId != null) "file" else "text",
                        attachedFileName = post.attachedFileName,
                        expiresAtMillis = expiresAt
                    )
                }
            }
            _snackbarMessage.value = "تم تحويل المنشور إلى ${targetPeer.fullName}"
        }
    }

    fun joinDirectCallRoom(roomCode: String, isVideo: Boolean) {
        val me = currentUser.value
        viewModelScope.launch {
            val meeting = repository.getOrCreateJoinedMeeting(
                rawInput = roomCode,
                hostUserId = me?.id ?: 0L,
                hostName = me?.fullName ?: "مشارك"
            )
            val config = PreJoinConfig(
                displayName = me?.fullName ?: "أنت",
                startAudioMuted = false,
                startVideoMuted = !isVideo,
                qualityPreset = if (isVideo) VideoQualityPreset.HD else VideoQualityPreset.AUDIO_ONLY
            )
            _activePreJoinConfig.value = config
            enterMeetingRoom(meeting, config)
        }
    }

    fun deleteCallLog(id: Long) {
        viewModelScope.launch {
            repository.deleteCallLog(id)
            _snackbarMessage.value = "تم حذف سجل المكالمة"
        }
    }

    // --- Profile Center, Security, Appearance, Sessions & Support ---

    fun openProfileCenter() {
        val u = currentUser.value
        if (u != null) {
            viewModelScope.launch {
                val modelName = listOfNotNull(Build.MANUFACTURER, Build.MODEL)
                    .joinToString(" ")
                    .ifBlank { "جهاز Android" }
                repository.ensureCurrentDeviceSession(u.id, modelName)
            }
            _showProfileCenter.value = true
        }
    }

    fun closeProfileCenter() {
        _showProfileCenter.value = false
    }

    fun updateExtendedProfile(
        fullName: String,
        username: String,
        department: String,
        phone: String,
        bio: String,
        statusEmoji: String,
        statusText: String,
        customLabel: String,
        avatarColorIndex: Int
    ) {
        val user = currentUser.value ?: return
        viewModelScope.launch {
            repository.updateExtendedUserProfile(
                user = user,
                fullName = fullName,
                username = username,
                department = department,
                phone = phone,
                bio = bio,
                statusEmoji = statusEmoji,
                statusText = statusText,
                customLabel = customLabel,
                avatarColorIndex = avatarColorIndex
            )
            if (cloudRepository.currentUserOrNull() != null) {
                cloudRepository.syncUserProfileToCloud(
                    user.copy(
                        fullName = fullName.trim().ifBlank { user.fullName },
                        username = username.trim().removePrefix("@").lowercase(),
                        department = department.trim().ifBlank { user.department },
                        phone = phone.trim(),
                        bio = bio.trim(),
                        statusEmoji = statusEmoji.ifBlank { "🟢" },
                        statusText = statusText.trim().ifBlank { "متاح للتواصل" },
                        customLabel = customLabel.trim(),
                        avatarColorIndex = avatarColorIndex.coerceIn(0, 5)
                    )
                )
            }
            _snackbarMessage.value = "تم حفظ تحديثات الملف الشخصي بنجاح"
        }
    }

    fun updateUserPrivacy(phone: String, lastSeen: String, calls: String, groups: String) {
        val user = currentUser.value ?: return
        viewModelScope.launch {
            repository.updateUserPrivacy(user, phone, lastSeen, calls, groups)
            _snackbarMessage.value = "تم تحديث إعدادات الخصوصية والوصول"
        }
    }

    fun updateMessagingAndStoriesPrivacy(messagesVisibility: String, storiesVisibility: String) {
        viewModelScope.launch {
            repository.updateMessagesAndStoriesPrivacy(messagesVisibility, storiesVisibility)
            _snackbarMessage.value = "تم تحديث خصوصية المراسلة والحالات اليومية"
        }
    }

    fun updateTwoStepVerification(enabled: Boolean, hint: String) {
        val user = currentUser.value ?: return
        viewModelScope.launch {
            repository.updateTwoStepVerification(user, enabled, hint)
            _snackbarMessage.value = if (enabled) "تم تفعيل التحقق بخطوتين (2FA)" else "تم إيقاف التحقق بخطوتين"
        }
    }

    fun regenerateEncryptionFingerprint() {
        val user = currentUser.value ?: return
        viewModelScope.launch {
            repository.regenerateEncryptionFingerprint(user)
            _snackbarMessage.value = "تم تحديث مفتاح التشفير وبصمة التحقق بنجاح"
        }
    }

    fun setAccentPalette(palette: AccentPalette) {
        viewModelScope.launch {
            repository.updateAppearance(palette = palette)
            _snackbarMessage.value = "تم تطبيق سمة: ${palette.arabicTitle}"
        }
    }

    fun setFontScale(scale: Float) {
        viewModelScope.launch {
            repository.updateAppearance(fontScale = scale)
        }
    }

    fun setHighContrast(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateAppearance(highContrast = enabled)
        }
    }

    fun setCompactChatDensity(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateAppearance(compactChatDensity = enabled)
        }
    }

    fun setAppLockPin(pin: String) {
        viewModelScope.launch {
            repository.setAppLockPin(pin)
            _snackbarMessage.value = "تم تفعيل قفل التطبيق برمز مرور مشفّر"
        }
    }

    fun disableAppLock() {
        viewModelScope.launch {
            repository.disableAppLock()
            _isAppLocked.value = false
            _snackbarMessage.value = "تم إيقاف قفل التطبيق"
        }
    }

    fun lockAppNow() {
        if (securitySettings.value.appLockEnabled) {
            _isAppLocked.value = true
        }
    }

    fun verifyAppLockPin(pin: String): Boolean {
        val sec = securitySettings.value
        if (!sec.appLockEnabled || sec.appLockPinHash.isBlank()) {
            _isAppLocked.value = false
            return true
        }
        val ok = PasswordHasher.verify(pin, sec.appLockPinSalt, sec.appLockPinHash)
        if (ok) {
            _isAppLocked.value = false
        }
        return ok
    }

    fun setEncryptPrivateChats(enabled: Boolean) {
        viewModelScope.launch {
            repository.setEncryptPrivateChats(enabled)
            _snackbarMessage.value = if (enabled) "تم تفعيل التشفير الطرفي للمحادثات الخاصة" else "تم إيقاف التشفير الإضافي"
        }
    }

    fun setScreenPrivacyEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setScreenPrivacyEnabled(enabled)
            _snackbarMessage.value = if (enabled) "تم تفعيل حماية الشاشة ومنع التصوير" else "تم السماح بلقطات الشاشة"
        }
    }

    fun terminateSession(sessionId: Long) {
        viewModelScope.launch {
            repository.terminateSession(sessionId)
            _snackbarMessage.value = "تم إنهاء الجلسة المحددة"
        }
    }

    fun terminateOtherSessions() {
        val uid = currentUser.value?.id ?: return
        viewModelScope.launch {
            repository.terminateOtherSessions(uid)
            _snackbarMessage.value = "تم إنهاء جميع الجلسات الأخرى بأمان"
        }
    }

    fun submitSupportTicket(subject: String, category: String, message: String) {
        val user = currentUser.value ?: return
        viewModelScope.launch {
            val id = repository.createSupportTicket(user, subject, category, message)
            if (cloudRepository.currentUserOrNull() != null) {
                cloudRepository.saveSupportTicketToCloud(
                    SupportTicketEntity(
                        id = id,
                        userId = user.id,
                        userName = user.fullName,
                        subject = subject.trim(),
                        category = category,
                        message = message.trim()
                    )
                )
            }
            emitAlert(
                title = "تذكرة دعم فني جديدة",
                body = "${subject.trim()} (${category}) — تم الاستلام والمزامنة السحابية",
                roomCode = null
            )
            _snackbarMessage.value = "تم إرسال تذكرة الدعم الفني ومزامنتها سحابياً"
        }
    }

    fun replySupportTicket(ticket: SupportTicketEntity, reply: String, newStatus: String) {
        viewModelScope.launch {
            repository.replySupportTicket(ticket, reply, newStatus)
            emitAlert(
                title = "تحديث تذكرة الدعم الفني",
                body = "${ticket.subject}: ${newStatus}",
                roomCode = null
            )
            _snackbarMessage.value = "تم حفظ الرد وتحديث حالة التذكرة"
        }
    }

    fun deleteSupportTicket(id: Long) {
        viewModelScope.launch {
            repository.deleteSupportTicket(id)
            _snackbarMessage.value = "تم حذف التذكرة"
        }
    }

    // --- Donations Hub (Sadaf-style) Navigation & Actions ---
    fun openDonationsHub() {
        _showDonationsHub.value = true
    }

    fun closeDonationsHub() {
        _showDonationsHub.value = false
    }

    fun updateDonationGoalSettings(settings: DonationGoalSettings) {
        val actor = currentUser.value?.fullName ?: "المشرف"
        viewModelScope.launch {
            repository.updateDonationGoalSettings(settings, actor)
            _snackbarMessage.value = "تم تحديث إعدادات حملة الدعم والتبرع"
        }
    }

    fun addDonationChannel(
        name: String,
        accountNumberOrHandle: String,
        recipientName: String,
        instructions: String,
        externalLink: String,
        iconTag: String
    ) {
        if (name.isBlank() || accountNumberOrHandle.isBlank()) {
            _snackbarMessage.value = "يرجى إدخال اسم الوسيلة ورقم الحساب أو المحفظة"
            return
        }
        val actor = currentUser.value?.fullName ?: "المشرف"
        viewModelScope.launch {
            val id = repository.addDonationChannel(
                name = name,
                accountNumberOrHandle = accountNumberOrHandle,
                recipientName = recipientName,
                instructions = instructions,
                externalLink = externalLink,
                iconTag = iconTag,
                actorName = actor
            )
            if (cloudRepository.currentUserOrNull() != null) {
                cloudRepository.syncDonationChannelToCloud(
                    DonationChannelEntity(
                        id = id,
                        name = name.trim(),
                        accountNumberOrHandle = accountNumberOrHandle.trim(),
                        recipientName = recipientName.trim().ifBlank { "فريق مَدَى سَدْف" },
                        instructions = instructions.trim(),
                        externalLink = externalLink.trim(),
                        iconTag = iconTag.ifBlank { "wallet" },
                        isActive = true
                    )
                )
            }
            _snackbarMessage.value = "تمت إضافة قناة الدعم «$name» ومزامنتها بنجاح"
        }
    }

    fun toggleDonationChannelActive(channel: DonationChannelEntity) {
        viewModelScope.launch {
            repository.toggleDonationChannelActive(channel)
            if (cloudRepository.currentUserOrNull() != null) {
                cloudRepository.syncDonationChannelToCloud(channel.copy(isActive = !channel.isActive))
            }
            _snackbarMessage.value = if (!channel.isActive) "تم تفعيل قناة الدعم" else "تم إخفاء قناة الدعم"
        }
    }

    fun deleteDonationChannel(channelId: Long) {
        val actor = currentUser.value?.fullName ?: "المشرف"
        viewModelScope.launch {
            repository.deleteDonationChannel(channelId, actor)
            _snackbarMessage.value = "تم حذف قناة الدعم"
        }
    }

    fun recordDonationPledge(
        supporterName: String,
        amountUsd: Double,
        channelName: String,
        note: String,
        isAnonymous: Boolean
    ) {
        if (amountUsd <= 0.0) {
            _snackbarMessage.value = "يرجى إدخال مبلغ مساهمة صالح"
            return
        }
        viewModelScope.launch {
            val id = repository.recordDonationPledge(supporterName, amountUsd, channelName, note, isAnonymous)
            if (cloudRepository.currentUserOrNull() != null) {
                cloudRepository.syncDonationPledgeToCloud(
                    DonationPledgeEntity(
                        id = id,
                        supporterName = if (isAnonymous) "داعم مجهول" else supporterName.trim().ifBlank { "صديق المنصة" },
                        amountUsd = amountUsd.coerceIn(1.0, 100000.0),
                        channelName = channelName.trim().ifBlank { "دعم مباشر" },
                        note = note.trim(),
                        isAnonymous = isAnonymous
                    )
                )
            }
            _snackbarMessage.value = "شكراً لدعمك الكريم! تم توثيق مساهمتك الطوعية في سجل الداعمين"
        }
    }

    // --- In-App & External Advertising Management Actions ---
    fun updateAdNetworkSettings(settings: AdNetworkSettings) {
        val actor = currentUser.value?.fullName ?: "المشرف"
        viewModelScope.launch {
            repository.updateAdNetworkSettings(settings, actor)
            _snackbarMessage.value = "تم حفظ إعدادات منظومة الإعلانات"
        }
    }

    fun createAdCampaign(
        title: String,
        subtitle: String,
        ctaText: String,
        targetUrl: String,
        sponsorName: String,
        networkSource: String,
        externalUnitId: String,
        placement: String,
        accentStyle: Int,
        priority: Int
    ) {
        if (title.isBlank()) {
            _snackbarMessage.value = "يرجى إدخال عنوان الإعلان"
            return
        }
        val actor = currentUser.value?.fullName ?: "المشرف"
        viewModelScope.launch {
            val id = repository.createAdCampaign(
                title = title,
                subtitle = subtitle,
                ctaText = ctaText,
                targetUrl = targetUrl,
                sponsorName = sponsorName,
                networkSource = networkSource,
                externalUnitId = externalUnitId,
                placement = placement,
                accentStyle = accentStyle,
                priority = priority,
                actorName = actor
            )
            if (cloudRepository.currentUserOrNull() != null) {
                cloudRepository.syncAdCampaignToCloud(
                    AdCampaignEntity(
                        id = id,
                        title = title.trim(),
                        subtitle = subtitle.trim(),
                        ctaText = ctaText.trim().ifBlank { "اعرف المزيد" },
                        targetUrl = targetUrl.trim(),
                        sponsorName = sponsorName.trim().ifBlank { "إعلان ممول" },
                        networkSource = networkSource.trim().ifBlank { "مخصص" },
                        externalUnitId = externalUnitId.trim(),
                        placement = placement.ifBlank { "HOME_BANNER" },
                        accentStyle = accentStyle.coerceIn(0, 3),
                        priority = priority.coerceIn(1, 10),
                        isActive = true
                    )
                )
            }
            _snackbarMessage.value = "تم إنشاء الحملة الإعلانية «$title» ومزامنتها"
        }
    }

    fun toggleAdCampaignActive(campaign: AdCampaignEntity) {
        val actor = currentUser.value?.fullName ?: "المشرف"
        viewModelScope.launch {
            repository.toggleAdCampaignActive(campaign, actor)
            if (cloudRepository.currentUserOrNull() != null) {
                cloudRepository.syncAdCampaignToCloud(campaign.copy(isActive = !campaign.isActive))
            }
            _snackbarMessage.value = if (!campaign.isActive) "تم تفعيل الحملة الإعلانية" else "تم إيقاف الحملة مؤقتاً"
        }
    }

    fun deleteAdCampaign(campaign: AdCampaignEntity) {
        val actor = currentUser.value?.fullName ?: "المشرف"
        viewModelScope.launch {
            repository.deleteAdCampaign(campaign, actor)
            if (cloudRepository.currentUserOrNull() != null) {
                cloudRepository.deleteAdCampaignFromCloud(campaign)
            }
            _snackbarMessage.value = "تم حذف الحملة الإعلانية"
        }
    }

    fun recordAdImpression(campaignId: Long) {
        viewModelScope.launch {
            repository.recordAdImpression(campaignId)
        }
    }

    fun recordAdClick(campaignId: Long) {
        viewModelScope.launch {
            repository.recordAdClick(campaignId)
        }
    }

    // --- Self-Service Password Recovery ---
    fun recoverLocalPassword(
        identifier: String,
        verificationValue: String,
        newPassword: String,
        onResult: (Boolean, String) -> Unit
    ) {
        viewModelScope.launch {
            val res = repository.recoverLocalPassword(identifier, verificationValue, newPassword)
            res.onSuccess { user ->
                val msg = "تم تحديث كلمة مرور الحساب (${user.email}) بنجاح. يمكنك تسجيل الدخول الآن."
                _snackbarMessage.value = msg
                onResult(true, msg)
            }.onFailure { err ->
                val msg = err.message ?: "تعذر استرجاع كلمة المرور"
                _snackbarMessage.value = msg
                onResult(false, msg)
            }
        }
    }

    // --- Permanent Account Deletion (Google Play Policy) ---
    fun deleteCurrentAccountPermanently(onComplete: () -> Unit) {
        val user = currentUser.value
        viewModelScope.launch {
            cloudSyncJob?.cancel()
            cloudSyncJob = null
            boundFirebaseUid = null

            if (cloudRepository.currentUserOrNull() != null) {
                cloudRepository.deleteCurrentUserCloudAccount()
                GoogleAuthManager.signOut(getApplication())
            } else {
                cloudRepository.resetSyncStatus()
            }

            if (user != null) {
                repository.deleteOwnAccountCompletely(user)
            } else {
                repository.signOutCurrentUser()
            }

            _showProfileCenter.value = false
            _showAdminConsole.value = false
            _showDonationsHub.value = false
            _isAppLocked.value = false
            _snackbarMessage.value = "تم حذف حسابك وبياناتك الشخصية نهائياً وفق سياسة الخصوصية"
            onComplete()
        }
    }

    // --- 24-Hour Social Stories & Channel Post Comments ---
    fun publishSocialStory(caption: String, emoji: String, backgroundStyle: Int) {
        if (caption.isBlank()) {
            _snackbarMessage.value = "يرجى كتابة نص الحالة قبل النشر"
            return
        }
        val user = currentUser.value
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val badge = user?.customLabel?.ifBlank { user.role } ?: "عضو"
            val storyId = repository.publishSocialStory(
                authorUserId = user?.id ?: 0L,
                authorName = user?.fullName ?: "عضو مَدَى سَدْف",
                authorAvatarColorIndex = user?.avatarColorIndex ?: 0,
                authorBadge = badge,
                caption = caption,
                emoji = emoji,
                backgroundStyle = backgroundStyle
            )
            if (cloudRepository.currentUserOrNull() != null) {
                cloudRepository.publishStoryToCloud(
                    SocialStoryEntity(
                        id = storyId,
                        authorUserId = user?.id ?: 0L,
                        authorName = user?.fullName ?: "عضو مَدَى سَدْف",
                        authorAvatarColorIndex = user?.avatarColorIndex ?: 0,
                        authorBadge = badge,
                        caption = caption.trim(),
                        emoji = emoji.ifBlank { "✨" },
                        backgroundStyle = backgroundStyle.coerceIn(0, 4),
                        viewsCount = 1,
                        likesCount = 0,
                        createdAtMillis = now,
                        expiresAtMillis = now + 24L * 60L * 60L * 1000L
                    )
                )
            }
            _snackbarMessage.value = "تم نشر حالتك اليومية (تبقى ظاهرة لمدة 24 ساعة)"
        }
    }

    fun markStoryViewed(storyId: Long) {
        viewModelScope.launch {
            repository.markStoryViewed(storyId)
        }
    }

    fun likeStory(storyId: Long) {
        viewModelScope.launch {
            repository.likeStory(storyId)
        }
    }

    fun deleteSocialStory(storyId: Long) {
        viewModelScope.launch {
            repository.deleteStory(storyId)
            _snackbarMessage.value = "تم حذف الحالة"
        }
    }

    fun addPostComment(post: ChannelPostEntity, content: String) {
        if (content.isBlank()) return
        val user = currentUser.value
        val channel = channels.value.firstOrNull { it.id == post.channelId }
        viewModelScope.launch {
            val role = user?.customLabel?.ifBlank { user.role } ?: "عضو"
            val commentId = repository.addPostComment(
                postId = post.id,
                channelId = post.channelId,
                authorUserId = user?.id ?: 0L,
                authorName = user?.fullName ?: "عضو مَدَى سَدْف",
                authorRole = role,
                content = content
            )
            if (cloudRepository.currentUserOrNull() != null && channel != null && channel.inviteCode.isNotBlank()) {
                cloudRepository.publishPostCommentToCloud(
                    channelInviteCode = channel.inviteCode,
                    post = post,
                    comment = PostCommentEntity(
                        id = commentId,
                        postId = post.id,
                        channelId = post.channelId,
                        authorUserId = user?.id ?: 0L,
                        authorName = user?.fullName ?: "عضو مَدَى سَدْف",
                        authorRole = role,
                        content = content.trim()
                    )
                )
            }
            _snackbarMessage.value = "تمت إضافة تعليقك"
        }
    }

    fun deletePostComment(commentId: Long) {
        viewModelScope.launch {
            repository.deletePostComment(commentId)
        }
    }

    fun openChannelFromExplore(channelId: Long) {
        _channelHubTargetTab.value = 0
        selectChannel(channelId)
        _openChannelRoomEvent.value = channelId
        selectTab(AppTab.CHANNELS)
    }

    fun openChannelsLibraryTab() {
        _openChannelRoomEvent.value = null
        _channelHubTargetTab.value = 1
        selectTab(AppTab.CHANNELS)
    }

    fun setChannelHubTab(tabIndex: Int) {
        _channelHubTargetTab.value = tabIndex
    }

    fun consumeOpenChannelRoomEvent() {
        _openChannelRoomEvent.value = null
    }

    fun setAppForegroundPresence(isOnline: Boolean) {
        val me = currentUser.value ?: return
        val hideOnline = me.lastSeenVisibility == "لا أحد"
        viewModelScope.launch {
            repository.updateLocalUserPresence(me.id, isOnline = isOnline, hideOnlineStatus = hideOnline)
            if (cloudRepository.currentUserOrNull() != null) {
                cloudRepository.updatePresenceHeartbeat(isOnline = isOnline, hideOnlineStatus = hideOnline)
            }
        }
    }

    init {
        networkMonitor.start()
        viewModelScope.launch {
            var wasOffline = false
            networkMonitor.isOnline.collect { online ->
                if (!online) {
                    wasOffline = true
                } else if (wasOffline) {
                    wasOffline = false
                    setAppForegroundPresence(isOnline = true)
                    cloudRepository.currentUserOrNull()?.let { user ->
                        onFirebaseUserAuthenticated(user)
                    }
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        networkMonitor.stop()
        cloudSyncJob?.cancel()
        timerJob?.cancel()
        recordingTimerJob?.cancel()
        voiceNoteTimerJob?.cancel()
        directVoiceTimerJob?.cancel()
        slowModeJob?.cancel()
        audioRecorder.release()
        voiceNoteRecorder.release()
        recordingPlayer.stop()
    }

    class Factory(
        private val application: Application,
        private val repository: LiqaaRepository,
        private val webAppServer: LocalWebAppServer,
        private val cloudRepository: FirestoreCloudRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return LiqaaViewModel(application, repository, webAppServer, cloudRepository) as T
        }
    }
}
