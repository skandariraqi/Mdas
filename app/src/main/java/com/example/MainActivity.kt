package com.example

import android.Manifest
import android.app.PictureInPictureParams
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Rational
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.cloud.FirestoreCloudRepository
import com.example.data.cloud.GoogleAuthManager
import com.example.data.cloud.GoogleAuthResult
import kotlinx.coroutines.launch
import com.example.data.local.AppDatabase
import com.example.data.local.PreferencesManager
import com.example.data.local.ThemeMode
import com.example.data.repository.LiqaaRepository
import com.example.notifications.NotificationHelper
import com.example.ui.components.CreateMeetingDialog
import com.example.ui.components.GlobalSearchDialog
import com.example.ui.components.JoinMeetingDialog
import com.example.ui.components.NotificationsSheet
import com.example.ui.components.PostMeetingRecapDialog
import com.example.ui.components.ScheduleMeetingDialog
import com.example.ui.components.WelcomeOnboardingOverlay
import com.example.ui.components.sharePlainReport
import com.example.ui.screens.AdminConsoleScreen
import com.example.ui.screens.AppLockOverlay
import com.example.ui.screens.ChannelsLibraryScreen
import com.example.ui.screens.ConnectScreen
import com.example.ui.screens.DirectChatScreen
import com.example.ui.screens.GoogleAuthGateScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MeetingRoomScreen
import com.example.ui.screens.PreJoinLobbyScreen
import com.example.ui.screens.ProfileCenterScreen
import com.example.ui.screens.ScheduleScreen
import com.example.ui.screens.SupportDonationsScreen
import com.example.ui.screens.UsersScreen
import com.example.ui.screens.WebAppPortalScreen
import com.example.ui.state.AppTab
import com.example.ui.state.LiqaaViewModel
import com.example.ui.theme.LiqaaTheme
import com.example.webapp.LocalWebAppServer
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {

    private lateinit var viewModel: LiqaaViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val db = AppDatabase.getInstance(applicationContext)
        val prefs = PreferencesManager(applicationContext)
        val repo = LiqaaRepository(db, prefs)
        val webServer = LocalWebAppServer(applicationContext)
        val cloudRepo = FirestoreCloudRepository(applicationContext)

        viewModel = ViewModelProvider(
            this,
            LiqaaViewModel.Factory(application, repo, webServer, cloudRepo)
        )[LiqaaViewModel::class.java]

        handleIncomingIntent(intent)

        setContent {
            LiqaaAppRoot(
                viewModel = viewModel,
                onRequestPipMode = { enterPipIfSupported() },
                onSetScreenPrivacy = { enabled ->
                    if (enabled) {
                        window.setFlags(
                            WindowManager.LayoutParams.FLAG_SECURE,
                            WindowManager.LayoutParams.FLAG_SECURE
                        )
                    } else {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    }
                }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingIntent(intent)
    }

    override fun onStart() {
        super.onStart()
        if (::viewModel.isInitialized) {
            viewModel.setAppForegroundPresence(isOnline = true)
        }
    }

    override fun onStop() {
        super.onStop()
        if (::viewModel.isInitialized) {
            viewModel.setAppForegroundPresence(isOnline = false)
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (viewModel.activeMeeting.value != null) {
            enterPipIfSupported()
        }
    }

    private fun enterPipIfSupported() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)
        ) {
            runCatching {
                val params = PictureInPictureParams.Builder()
                    .setAspectRatio(Rational(16, 9))
                    .build()
                enterPictureInPictureMode(params)
            }
        } else {
            viewModel.showMessage("ميزة صورة داخل صورة (PiP) غير مدعومة على هذا الإصدار")
        }
    }

    private fun handleIncomingIntent(intent: Intent?) {
        val openPeerId = intent?.getLongExtra(NotificationHelper.EXTRA_OPEN_PEER_ID, -1L) ?: -1L
        if (openPeerId > 0L) {
            viewModel.selectTab(AppTab.CONNECT)
            viewModel.openDirectChat(openPeerId)
            return
        }
        val roomCode = intent?.getStringExtra(NotificationHelper.EXTRA_ROOM_CODE)
        if (!roomCode.isNullOrBlank()) {
            if (intent.hasExtra(NotificationHelper.EXTRA_CALL_IS_VIDEO)) {
                val isVideo = intent.getBooleanExtra(NotificationHelper.EXTRA_CALL_IS_VIDEO, true)
                viewModel.joinDirectCallRoom(roomCode, isVideo)
            } else {
                viewModel.joinMeetingByCode(roomCode)
            }
            return
        }
        val uri = intent?.data ?: return
        val deepLinkRoom = uri.getQueryParameter("room")?.trim()
        if (!deepLinkRoom.isNullOrBlank()) {
            viewModel.joinMeetingByCode(deepLinkRoom)
            return
        }
        val deepLinkPair = uri.getQueryParameter("pair")?.trim()
        if (!deepLinkPair.isNullOrBlank()) {
            viewModel.selectTab(AppTab.WEBAPP)
            viewModel.showMessage("تم فتح بوابة مَدَى سَدْف ويب لربط الجهاز بالرمز: $deepLinkPair")
        }
    }
}

@Composable
private fun LiqaaAppRoot(
    viewModel: LiqaaViewModel,
    onRequestPipMode: () -> Unit,
    onSetScreenPrivacy: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val firebaseAuth = remember { runCatching { Firebase.auth }.getOrNull() }
    var firebaseUser by remember { mutableStateOf(firebaseAuth?.currentUser) }
    var localSessionActive by remember { mutableStateOf(false) }

    DisposableEffect(firebaseAuth) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            firebaseUser = auth.currentUser
        }
        firebaseAuth?.addAuthStateListener(listener)
        onDispose {
            firebaseAuth?.removeAuthStateListener(listener)
        }
    }

    LaunchedEffect(firebaseUser?.uid) {
        val current = firebaseUser
        if (current != null) {
            viewModel.onFirebaseUserAuthenticated(current)
        } else {
            viewModel.onFirebaseUserSignedOut()
        }
    }

    val cloudSyncStatus by viewModel.cloudSyncStatus.collectAsStateWithLifecycle()
    val isNetworkOnline by viewModel.isNetworkOnline.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val appearanceSettings by viewModel.appearanceSettings.collectAsStateWithLifecycle()
    val securitySettings by viewModel.securitySettings.collectAsStateWithLifecycle()
    val isAppLocked by viewModel.isAppLocked.collectAsStateWithLifecycle()
    val showProfileCenter by viewModel.showProfileCenter.collectAsStateWithLifecycle()
    val activeSessions by viewModel.activeSessions.collectAsStateWithLifecycle()
    val supportTickets by viewModel.supportTickets.collectAsStateWithLifecycle()
    val notificationsEnabled by viewModel.notificationsEnabled.collectAsStateWithLifecycle()
    val isSignedOut by viewModel.isSignedOut.collectAsStateWithLifecycle()
    val workspacePolicies by viewModel.workspacePolicies.collectAsStateWithLifecycle()
    val adNetworkSettings by viewModel.adNetworkSettings.collectAsStateWithLifecycle()
    val adCampaigns by viewModel.adCampaigns.collectAsStateWithLifecycle()
    val donationGoalSettings by viewModel.donationGoalSettings.collectAsStateWithLifecycle()
    val donationChannels by viewModel.donationChannels.collectAsStateWithLifecycle()
    val donationPledges by viewModel.donationPledges.collectAsStateWithLifecycle()
    val showDonationsHub by viewModel.showDonationsHub.collectAsStateWithLifecycle()
    val showAdminConsole by viewModel.showAdminConsole.collectAsStateWithLifecycle()
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val users by viewModel.users.collectAsStateWithLifecycle()
    val meetings by viewModel.meetings.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val unreadCount by viewModel.unreadNotificationCount.collectAsStateWithLifecycle()
    val channels by viewModel.channels.collectAsStateWithLifecycle()
    val selectedChannelId by viewModel.selectedChannelId.collectAsStateWithLifecycle()
    val selectedChannelPosts by viewModel.selectedChannelPosts.collectAsStateWithLifecycle()
    val channelHubTargetTab by viewModel.channelHubTargetTab.collectAsStateWithLifecycle()
    val openChannelRoomEvent by viewModel.openChannelRoomEvent.collectAsStateWithLifecycle()
    val libraryFiles by viewModel.libraryFiles.collectAsStateWithLifecycle()
    val recordings by viewModel.recordings.collectAsStateWithLifecycle()
    val savedMessages by viewModel.savedMessages.collectAsStateWithLifecycle()
    val inviteLinks by viewModel.inviteLinks.collectAsStateWithLifecycle()
    val auditLogs by viewModel.auditLogs.collectAsStateWithLifecycle()
    val playingRecordingId by viewModel.playingRecordingId.collectAsStateWithLifecycle()
    val playingVoicePostId by viewModel.playingVoicePostId.collectAsStateWithLifecycle()
    val isRecordingVoiceNote by viewModel.isRecordingVoiceNote.collectAsStateWithLifecycle()
    val voiceNoteElapsedSec by viewModel.voiceNoteElapsedSec.collectAsStateWithLifecycle()
    val slowModeCooldownSec by viewModel.slowModeCooldownSec.collectAsStateWithLifecycle()
    val presentingFile by viewModel.presentingFile.collectAsStateWithLifecycle()
    val isRecording by viewModel.isRecording.collectAsStateWithLifecycle()
    val recordingElapsedSec by viewModel.recordingElapsedSec.collectAsStateWithLifecycle()
    val officialWebAppUrl by viewModel.officialWebAppUrl.collectAsStateWithLifecycle()
    val meetingServerDomain by viewModel.meetingServerDomain.collectAsStateWithLifecycle()
    val hasSeenOnboarding by viewModel.hasSeenOnboarding.collectAsStateWithLifecycle()
    val webPairingCode by viewModel.webPairingCode.collectAsStateWithLifecycle()
    val bundledWebAppHtml = remember { viewModel.readBundledWebAppHtml() }
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val pendingPreJoinMeeting by viewModel.pendingPreJoinMeeting.collectAsStateWithLifecycle()
    val activeMeeting by viewModel.activeMeeting.collectAsStateWithLifecycle()
    val activePreJoinConfig by viewModel.activePreJoinConfig.collectAsStateWithLifecycle()
    val liveAttendees by viewModel.liveAttendees.collectAsStateWithLifecycle()
    val roomMessages by viewModel.activeRoomMessages.collectAsStateWithLifecycle()
    val roomPolls by viewModel.activeRoomPolls.collectAsStateWithLifecycle()
    val roomQuestions by viewModel.activeRoomQuestions.collectAsStateWithLifecycle()
    val roomNotes by viewModel.activeRoomNotes.collectAsStateWithLifecycle()
    val breakoutRooms by viewModel.breakoutRooms.collectAsStateWithLifecycle()
    val activeBreakoutRoom by viewModel.activeBreakoutRoom.collectAsStateWithLifecycle()
    val floatingReactions by viewModel.floatingReactions.collectAsStateWithLifecycle()
    val activityTimerRemainingSec by viewModel.activityTimerRemainingSec.collectAsStateWithLifecycle()
    val isAudioMuted by viewModel.isAudioMuted.collectAsStateWithLifecycle()
    val isVideoMuted by viewModel.isVideoMuted.collectAsStateWithLifecycle()
    val isScreenSharing by viewModel.isScreenSharing.collectAsStateWithLifecycle()
    val isTileView by viewModel.isTileViewEnabled.collectAsStateWithLifecycle()
    val isHandRaised by viewModel.isHandRaised.collectAsStateWithLifecycle()
    val lastMeetingRecap by viewModel.lastMeetingRecap.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val allFollows by viewModel.allFollows.collectAsStateWithLifecycle()
    val followingIds by viewModel.followingIds.collectAsStateWithLifecycle()
    val followerIds by viewModel.followerIds.collectAsStateWithLifecycle()
    val allUserDirectMessages by viewModel.allUserDirectMessages.collectAsStateWithLifecycle()
    val unreadDirectMessagesCount by viewModel.unreadDirectMessagesCount.collectAsStateWithLifecycle()
    val chatThreadSettings by viewModel.chatThreadSettings.collectAsStateWithLifecycle()
    val callLogs by viewModel.callLogs.collectAsStateWithLifecycle()
    val activeDirectChatPeerId by viewModel.activeDirectChatPeerId.collectAsStateWithLifecycle()
    val activeDirectMessages by viewModel.activeDirectMessages.collectAsStateWithLifecycle()
    val playingDirectVoiceMsgId by viewModel.playingDirectVoiceMsgId.collectAsStateWithLifecycle()
    val isRecordingDirectVoice by viewModel.isRecordingDirectVoice.collectAsStateWithLifecycle()
    val directVoiceElapsedSec by viewModel.directVoiceElapsedSec.collectAsStateWithLifecycle()
    val socialStories by viewModel.socialStories.collectAsStateWithLifecycle()
    val allPostComments by viewModel.allPostComments.collectAsStateWithLifecycle()
    val blockedUsers by viewModel.blockedUsers.collectAsStateWithLifecycle()
    val blockedUserIds by viewModel.blockedUserIds.collectAsStateWithLifecycle()
    val contentReports by viewModel.contentReports.collectAsStateWithLifecycle()

    LaunchedEffect(securitySettings.screenPrivacyEnabled) {
        onSetScreenPrivacy(securitySettings.screenPrivacyEnabled)
    }

    val isDarkTheme = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { /* graceful fallback */ }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearSnackbar()
        }
    }

    var showCreateDialog by remember { mutableStateOf(false) }
    var showJoinDialog by remember { mutableStateOf(false) }
    var showScheduleDialog by remember { mutableStateOf(false) }
    var showNotificationsSheet by remember { mutableStateOf(false) }
    var showGlobalSearch by remember { mutableStateOf(false) }
    val forwardRecipients = remember(users, currentUser, blockedUserIds) {
        val myId = currentUser?.id ?: -1L
        users.filter { it.id != myId && it.isActive && it.isApproved && it.id !in blockedUserIds }
    }

    LiqaaTheme(
        darkTheme = isDarkTheme,
        accentPalette = appearanceSettings.accentPalette,
        fontScale = appearanceSettings.fontScale,
        highContrast = appearanceSettings.highContrast
    ) {
        val signedInFirebaseUser = firebaseUser
        val isEntryGateActive = signedInFirebaseUser == null && !localSessionActive
        if (isEntryGateActive) {
            GoogleAuthGateScreen(
                policies = workspacePolicies,
                snackbarHostState = snackbarHostState,
                onSignedInWithGoogle = { user ->
                    firebaseUser = user
                    localSessionActive = true
                },
                onLoginWithCredentials = { identifier, pass, _ ->
                    viewModel.loginUser(identifier, pass) {
                        localSessionActive = true
                    }
                },
                onRegisterAccount = { fullName, username, email, phone, password, role, dept, invite, colorIdx, _ ->
                    viewModel.registerUser(
                        fullName = fullName,
                        username = username,
                        email = email,
                        phone = phone,
                        password = password,
                        role = role,
                        department = dept,
                        inviteCode = invite,
                        avatarColorIndex = colorIdx,
                        createdByAdmin = false,
                        switchImmediately = true,
                        onSuccess = {
                            localSessionActive = true
                        }
                    )
                },
                onQuickJoinAsGuest = { guestName, roomCode ->
                    localSessionActive = true
                    viewModel.joinAsGuestByCode(guestName, roomCode)
                },
                onRecoverPassword = viewModel::recoverLocalPassword
            )
            return@LiqaaTheme
        }

        val sessionKey = signedInFirebaseUser?.uid ?: "local_${currentUser?.id ?: 0L}"
        key(sessionKey) {
        val meeting = activeMeeting
        val preJoin = pendingPreJoinMeeting
        val activePeer = activeDirectChatPeerId?.let { peerId ->
            users.firstOrNull { it.id == peerId }
        }
        val activeUser = currentUser

        when {
            isAppLocked -> {
                AppLockOverlay(
                    userName = activeUser?.fullName ?: "مستخدم مَدَى سَدْف",
                    onVerifyPin = viewModel::verifyAppLockPin
                )
            }

            showProfileCenter && activeUser != null -> {
                ProfileCenterScreen(
                    user = activeUser,
                    followingCount = followingIds.size,
                    followersCount = followerIds.size,
                    meetingsCount = meetings.size,
                    appearanceSettings = appearanceSettings,
                    securitySettings = securitySettings,
                    notificationsEnabled = notificationsEnabled,
                    activeSessions = activeSessions,
                    supportTickets = supportTickets,
                    snackbarHostState = snackbarHostState,
                    onClose = viewModel::closeProfileCenter,
                    onUpdateExtendedProfile = viewModel::updateExtendedProfile,
                    onUpdatePrivacy = viewModel::updateUserPrivacy,
                    onUpdateTwoStep = viewModel::updateTwoStepVerification,
                    onRegenerateFingerprint = viewModel::regenerateEncryptionFingerprint,
                    onSetAppLockPin = viewModel::setAppLockPin,
                    onDisableAppLock = viewModel::disableAppLock,
                    onLockAppNow = viewModel::lockAppNow,
                    onToggleEncryptPrivateChats = viewModel::setEncryptPrivateChats,
                    onToggleScreenPrivacy = viewModel::setScreenPrivacyEnabled,
                    onTerminateSession = viewModel::terminateSession,
                    onTerminateOtherSessions = viewModel::terminateOtherSessions,
                    onSetThemeMode = viewModel::setThemeMode,
                    onSetPalette = viewModel::setAccentPalette,
                    onSetFontScale = viewModel::setFontScale,
                    onSetHighContrast = viewModel::setHighContrast,
                    onSetCompactDensity = viewModel::setCompactChatDensity,
                    onSetNotificationsEnabled = viewModel::setNotificationsEnabled,
                    onSubmitTicket = viewModel::submitSupportTicket,
                    onDeleteTicket = viewModel::deleteSupportTicket,
                    onOpenWebInstallPortal = {
                        viewModel.closeProfileCenter()
                        viewModel.selectTab(AppTab.WEBAPP)
                    },
                    onOpenDonationsHub = {
                        viewModel.closeProfileCenter()
                        viewModel.openDonationsHub()
                    },
                    onDeleteAccountPermanently = {
                        viewModel.deleteCurrentAccountPermanently {
                            firebaseUser = null
                            localSessionActive = false
                        }
                    },
                    blockedUsers = blockedUsers,
                    onUnblockUser = viewModel::unblockUser,
                    onSignOut = {
                        viewModel.closeProfileCenter()
                        localSessionActive = false
                        viewModel.signOut()
                    },
                    onMessage = viewModel::showMessage
                )
            }

            showDonationsHub -> {
                SupportDonationsScreen(
                    currentUser = activeUser,
                    goalSettings = donationGoalSettings,
                    channels = donationChannels,
                    pledges = donationPledges,
                    snackbarHostState = snackbarHostState,
                    onClose = viewModel::closeDonationsHub,
                    onRecordPledge = viewModel::recordDonationPledge,
                    onMessage = viewModel::showMessage
                )
            }

            showAdminConsole -> {
                AdminConsoleScreen(
                    currentUser = currentUser,
                    users = users,
                    meetings = meetings,
                    channels = channels,
                    libraryFiles = libraryFiles,
                    recordings = recordings,
                    inviteLinks = inviteLinks,
                    auditLogs = auditLogs,
                    policies = workspacePolicies,
                    snackbarHostState = snackbarHostState,
                    onClose = viewModel::closeAdminConsole,
                    onAdminCreateUser = { name, handle, email, phone, pass, role, dept, done ->
                        viewModel.registerUser(
                            fullName = name,
                            username = handle,
                            email = email,
                            phone = phone,
                            password = pass,
                            role = role,
                            department = dept,
                            createdByAdmin = true,
                            switchImmediately = false,
                            onSuccess = done
                        )
                    },
                    onApproveUser = viewModel::approveUser,
                    onToggleUserActive = viewModel::toggleUserActive,
                    onUpdateUserRole = viewModel::updateUserRole,
                    onUpdateUserPermissions = viewModel::updateUserPermissions,
                    onResetUserPassword = viewModel::adminResetPassword,
                    onDeleteUser = viewModel::deleteUser,
                    onUpdatePolicies = viewModel::updateWorkspacePolicies,
                    onSendGlobalBroadcast = viewModel::sendGlobalBroadcast,
                    onCreateInviteLink = viewModel::createInviteLink,
                    onToggleInviteRevoked = viewModel::toggleInviteLinkRevoked,
                    onDeleteInviteLink = viewModel::deleteInviteLink,
                    onUpdateChannelSettings = viewModel::updateChannelSettings,
                    onDeleteChannel = viewModel::deleteChannel,
                    onDeleteMeeting = viewModel::deleteMeeting,
                    onClearAuditLogs = viewModel::clearAuditLogs,
                    adNetworkSettings = adNetworkSettings,
                    adCampaigns = adCampaigns,
                    onUpdateAdNetworkSettings = viewModel::updateAdNetworkSettings,
                    onCreateAdCampaign = viewModel::createAdCampaign,
                    onToggleAdCampaignActive = viewModel::toggleAdCampaignActive,
                    onDeleteAdCampaign = viewModel::deleteAdCampaign,
                    donationGoalSettings = donationGoalSettings,
                    donationChannels = donationChannels,
                    donationPledges = donationPledges,
                    onUpdateDonationGoalSettings = viewModel::updateDonationGoalSettings,
                    onAddDonationChannel = viewModel::addDonationChannel,
                    onToggleDonationChannelActive = viewModel::toggleDonationChannelActive,
                    onDeleteDonationChannel = viewModel::deleteDonationChannel,
                    contentReports = contentReports,
                    onResolveContentReport = viewModel::resolveContentReport,
                    onDeleteContentReport = viewModel::deleteContentReport,
                    supportTickets = supportTickets,
                    onReplySupportTicket = viewModel::replySupportTicket,
                    onDeleteSupportTicket = viewModel::deleteSupportTicket,
                    meetingServerDomain = meetingServerDomain,
                    onUpdateMeetingServerDomain = viewModel::updateMeetingServerDomain,
                    onMessage = viewModel::showMessage
                )
            }

            meeting != null -> {
                MeetingRoomScreen(
                    meeting = meeting,
                    preJoinConfig = activePreJoinConfig,
                    currentUser = currentUser,
                    attendees = liveAttendees,
                    messages = roomMessages,
                    polls = roomPolls,
                    questions = roomQuestions,
                    notes = roomNotes,
                    libraryFiles = libraryFiles,
                    presentingFile = presentingFile,
                    breakoutRooms = breakoutRooms,
                    activeBreakoutRoom = activeBreakoutRoom,
                    floatingReactions = floatingReactions,
                    activityTimerRemainingSec = activityTimerRemainingSec,
                    isRecording = isRecording,
                    recordingElapsedSec = recordingElapsedSec,
                    isAudioMuted = isAudioMuted,
                    isVideoMuted = isVideoMuted,
                    isScreenSharing = isScreenSharing,
                    isTileView = isTileView,
                    isHandRaised = isHandRaised,
                    isDarkMode = isDarkTheme,
                    officialWebAppUrl = officialWebAppUrl,
                    meetingServerDomain = meetingServerDomain,
                    onChangeMeetingServer = viewModel::updateMeetingServerDomain,
                    onParticipantJoined = viewModel::onJitsiParticipantJoined,
                    onParticipantLeft = viewModel::onJitsiParticipantLeft,
                    onIncomingMessage = viewModel::onIncomingJitsiMessage,
                    onAudioMuteChanged = viewModel::onJitsiAudioMuteChanged,
                    onVideoMuteChanged = viewModel::onJitsiVideoMuteChanged,
                    onScreenShareChanged = viewModel::onJitsiScreenShareChanged,
                    onTileViewChanged = viewModel::onJitsiTileViewChanged,
                    onToggleHandRaised = viewModel::toggleLocalHandRaised,
                    onSendChatMessage = viewModel::sendRoomChatMessage,
                    onSendLiveReaction = viewModel::sendLiveReaction,
                    onCreatePoll = viewModel::createPoll,
                    onVotePoll = viewModel::votePoll,
                    onTogglePollClosed = viewModel::togglePollClosed,
                    onAskQuestion = viewModel::addQuestion,
                    onUpvoteQuestion = viewModel::upvoteQuestion,
                    onToggleQuestionAnswered = viewModel::toggleQuestionAnswered,
                    onAddNote = viewModel::addMeetingNote,
                    onToggleNoteCompleted = viewModel::toggleNoteCompleted,
                    onDeleteNote = viewModel::deleteNote,
                    onBuildMinutesReport = viewModel::buildCurrentMinutesReport,
                    onImportAndPresentFile = { uri ->
                        viewModel.importFileToLibrary(
                            uri = uri,
                            alsoShareInChannel = false,
                            alsoPresentInMeeting = true
                        )
                    },
                    onPresentLibraryFile = viewModel::presentFileInMeeting,
                    onStopPresentingFile = viewModel::stopPresentingFile,
                    onStartRecording = viewModel::startLocalRecording,
                    onStopRecording = viewModel::stopLocalRecording,
                    onCreateBreakoutRoom = viewModel::createBreakoutRoom,
                    onSwitchBreakoutRoom = viewModel::switchToBreakoutRoom,
                    onReturnToMainRoom = viewModel::returnToMainRoom,
                    onStartTimer = viewModel::startActivityTimer,
                    onStopTimer = viewModel::stopActivityTimer,
                    onUpdatePasscode = viewModel::updateActiveRoomPasscode,
                    onEnterPipMode = onRequestPipMode,
                    onLeaveMeeting = viewModel::leaveActiveMeeting,
                    onMessage = viewModel::showMessage
                )
            }

            preJoin != null -> {
                PreJoinLobbyScreen(
                    meeting = preJoin,
                    currentUser = currentUser,
                    officialWebAppUrl = officialWebAppUrl,
                    onCancel = viewModel::cancelPreJoinLobby,
                    onJoinConfirmed = viewModel::confirmJoinFromLobby,
                    onMessage = viewModel::showMessage
                )
            }

            activePeer != null -> {
                DirectChatScreen(
                    currentUser = currentUser,
                    peer = activePeer,
                    isFollowingPeer = activePeer.id in followingIds,
                    messages = activeDirectMessages,
                    libraryFiles = libraryFiles,
                    playingVoiceMsgId = playingDirectVoiceMsgId,
                    isRecordingVoice = isRecordingDirectVoice,
                    voiceElapsedSec = directVoiceElapsedSec,
                    snackbarHostState = snackbarHostState,
                    onBack = viewModel::closeDirectChat,
                    onToggleFollow = { viewModel.toggleFollowUser(activePeer) },
                    onStartVoiceCall = { viewModel.startDirectCall(activePeer, isVideo = false) },
                    onStartVideoCall = { viewModel.startDirectCall(activePeer, isVideo = true) },
                    onJoinCallRoom = { roomCode, isVideo ->
                        viewModel.joinDirectCallRoom(roomCode, isVideo)
                    },
                    onSendText = { text, replyTo -> viewModel.sendDirectTextMessage(activePeer, text, replyTo) },
                    onSendFileUri = { uri -> viewModel.sendDirectFileAttachment(activePeer, uri) },
                    onStartVoiceNote = { viewModel.startDirectVoiceNote(activePeer) },
                    onStopAndSendVoiceNote = { viewModel.stopAndSendDirectVoiceNote(activePeer) },
                    onTogglePlayVoice = viewModel::togglePlayDirectVoiceMessage,
                    onDeleteMessage = viewModel::deleteDirectMessage,
                    onReactMessage = viewModel::reactToDirectMessage,
                    onEditMessage = viewModel::editDirectMessage,
                    onBlockPeer = { reason -> viewModel.blockUser(activePeer, reason) },
                    onReportPeer = { reason ->
                        viewModel.submitContentReport(
                            targetType = "مستخدم",
                            targetId = activePeer.id,
                            targetOwnerName = activePeer.fullName,
                            contentSnippet = if (activePeer.username.isNotBlank()) "@${activePeer.username}" else activePeer.email,
                            reason = reason
                        )
                    },
                    onReportMessage = { msg, reason ->
                        viewModel.submitContentReport(
                            targetType = "رسالة",
                            targetId = msg.id,
                            targetOwnerName = msg.senderName,
                            contentSnippet = msg.content.ifBlank { msg.attachedFileName ?: "مرفق" },
                            reason = reason
                        )
                    },
                    threadSetting = chatThreadSettings.firstOrNull { it.peerId == activePeer.id },
                    onTogglePin = { viewModel.togglePinConversation(activePeer.id) },
                    onToggleArchive = { viewModel.toggleArchiveConversation(activePeer.id) },
                    onSetFolder = { folder -> viewModel.setConversationFolder(activePeer.id, folder) },
                    onSetDisappearingTimer = { dur -> viewModel.setDisappearingTimer(activePeer.id, dur) },
                    forwardRecipients = forwardRecipients,
                    onForwardMessageToPeer = viewModel::forwardDirectMessageToPeer,
                    onForwardMessageToSaved = viewModel::forwardDirectMessageToSaved,
                    onMessage = viewModel::showMessage
                )
            }

            else -> {
                val compactNavItems = listOf(
                    Triple(AppTab.HOME, "الرئيسية", Icons.Filled.Home to Icons.Outlined.Home),
                    Triple(
                        AppTab.CONNECT,
                        "الدردشة",
                        Icons.AutoMirrored.Filled.Chat to Icons.AutoMirrored.Outlined.Chat
                    ),
                    Triple(AppTab.CHANNELS, "القنوات", Icons.Filled.Forum to Icons.Outlined.Forum),
                    Triple(AppTab.SCHEDULE, "الاجتماعات", Icons.Filled.CalendarMonth to Icons.Outlined.CalendarMonth),
                    Triple(AppTab.USERS, "حسابي", Icons.Filled.Person to Icons.Outlined.Person)
                )
                val railNavItems = listOf(
                    Triple(AppTab.HOME, "الرئيسية", Icons.Filled.Home to Icons.Outlined.Home),
                    Triple(
                        AppTab.CONNECT,
                        "الدردشة",
                        Icons.AutoMirrored.Filled.Chat to Icons.AutoMirrored.Outlined.Chat
                    ),
                    Triple(AppTab.CHANNELS, "القنوات", Icons.Filled.Forum to Icons.Outlined.Forum),
                    Triple(AppTab.SCHEDULE, "الاجتماعات", Icons.Filled.CalendarMonth to Icons.Outlined.CalendarMonth),
                    Triple(AppTab.WEBAPP, "الويب", Icons.Filled.Public to Icons.Outlined.Public),
                    Triple(AppTab.USERS, "حسابي", Icons.Filled.Person to Icons.Outlined.Person)
                )

                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    // Material 3 WindowSizeClass Medium breakpoint (600dp) for foldables & tablets
                    val useNavRail = maxWidth >= 600.dp

                    Scaffold(
                        contentWindowInsets = WindowInsets.safeDrawing,
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        bottomBar = {
                            if (!useNavRail) {
                                NavigationBar(
                                    windowInsets = WindowInsets.navigationBars
                                ) {
                                    compactNavItems.forEach { (tab, label, icons) ->
                                        val selected = selectedTab == tab
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { viewModel.selectTab(tab) },
                                            icon = {
                                                if (tab == AppTab.CONNECT && unreadDirectMessagesCount > 0) {
                                                    BadgedBox(
                                                        badge = {
                                                            Badge {
                                                                Text(
                                                                    unreadDirectMessagesCount
                                                                        .coerceAtMost(99)
                                                                        .toString()
                                                                )
                                                            }
                                                        }
                                                    ) {
                                                        Icon(
                                                            imageVector = if (selected) icons.first else icons.second,
                                                            contentDescription = label
                                                        )
                                                    }
                                                } else {
                                                    Icon(
                                                        imageVector = if (selected) icons.first else icons.second,
                                                        contentDescription = label
                                                    )
                                                }
                                            },
                                            label = { Text(label) },
                                            modifier = Modifier.testTag("nav_${tab.route}")
                                        )
                                    }
                                }
                            }
                        }
                    ) { innerPadding ->
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                            val isCurrentUserAdmin = currentUser?.role == "مدير" || currentUser?.role == "مشرف"
                            val pendingAdminAlertsCount = remember(users, contentReports, supportTickets) {
                                users.count { !it.isApproved } +
                                    contentReports.count { it.status == "قيد المراجعة" } +
                                    supportTickets.count { it.status != "تم الحل" }
                            }

                            if (useNavRail) {
                                NavigationRail(modifier = Modifier.fillMaxHeight()) {
                                    railNavItems.forEach { (tab, label, icons) ->
                                        val selected = selectedTab == tab
                                        NavigationRailItem(
                                            selected = selected,
                                            onClick = { viewModel.selectTab(tab) },
                                            icon = {
                                                if (tab == AppTab.CONNECT && unreadDirectMessagesCount > 0) {
                                                    BadgedBox(
                                                        badge = {
                                                            Badge {
                                                                Text(
                                                                    unreadDirectMessagesCount
                                                                        .coerceAtMost(99)
                                                                        .toString()
                                                                )
                                                            }
                                                        }
                                                    ) {
                                                        Icon(
                                                            imageVector = if (selected) icons.first else icons.second,
                                                            contentDescription = label
                                                        )
                                                    }
                                                } else {
                                                    Icon(
                                                        imageVector = if (selected) icons.first else icons.second,
                                                        contentDescription = label
                                                    )
                                                }
                                            },
                                            label = { Text(label) },
                                            modifier = Modifier.testTag("rail_${tab.route}")
                                        )
                                    }
                                    if (isCurrentUserAdmin) {
                                        NavigationRailItem(
                                            selected = showAdminConsole,
                                            onClick = viewModel::openAdminConsole,
                                            icon = {
                                                BadgedBox(
                                                    badge = {
                                                        if (pendingAdminAlertsCount > 0) {
                                                            Badge { Text(pendingAdminAlertsCount.coerceAtMost(99).toString()) }
                                                        }
                                                    }
                                                ) {
                                                    Icon(
                                                        imageVector = if (showAdminConsole) Icons.Filled.AdminPanelSettings else Icons.Outlined.AdminPanelSettings,
                                                        contentDescription = "لوحة الإدارة"
                                                    )
                                                }
                                            },
                                            label = { Text("الإدارة") },
                                            modifier = Modifier.testTag("rail_admin_console")
                                        )
                                    }
                                }
                            }

                            Box(modifier = Modifier.weight(1f)) {
                                when (selectedTab) {
                                    AppTab.HOME -> HomeScreen(
                                        currentUser = currentUser,
                                        meetings = meetings,
                                        unreadNotificationCount = unreadCount,
                                        isDarkTheme = isDarkTheme,
                                        officialWebAppUrl = officialWebAppUrl,
                                        cloudSyncStatus = cloudSyncStatus,
                                        isNetworkOnline = isNetworkOnline,
                                        onToggleTheme = { viewModel.cycleDarkMode(isDarkTheme) },
                                        onOpenNotifications = { showNotificationsSheet = true },
                                        onCreateMeetingClick = { showCreateDialog = true },
                                        onJoinMeetingClick = { showJoinDialog = true },
                                        onScheduleMeetingClick = { showScheduleDialog = true },
                                        onJoinScheduledMeeting = viewModel::joinScheduledMeeting,
                                        onOpenWebPortalTab = { viewModel.selectTab(AppTab.WEBAPP) },
                                        onOpenScheduleTab = { viewModel.selectTab(AppTab.SCHEDULE) },
                                        onOpenAdminConsole = viewModel::openAdminConsole,
                                        pendingAdminAlertsCount = pendingAdminAlertsCount,
                                        onOpenProfileCenter = viewModel::openProfileCenter,
                                        onLinkGoogleCloud = {
                                            scope.launch {
                                                when (val res = GoogleAuthManager.signInWithGoogle(context)) {
                                                    is GoogleAuthResult.Success -> {
                                                        firebaseUser = res.user
                                                        viewModel.showMessage("تم ربط حساب Google وتفعيل المزامنة السحابية بنجاح")
                                                    }
                                                    is GoogleAuthResult.Error -> {
                                                        viewModel.showMessage(res.message)
                                                    }
                                                    GoogleAuthResult.Cancelled -> {
                                                        viewModel.showMessage("تم إلغاء الربط بحساب Google")
                                                    }
                                                    GoogleAuthResult.NoSavedAccount -> {
                                                        viewModel.showMessage("لم يتم العثور على حساب Google على الجهاز")
                                                    }
                                                }
                                            }
                                        },
                                        adNetworkSettings = adNetworkSettings,
                                        adCampaigns = adCampaigns,
                                        onAdImpression = viewModel::recordAdImpression,
                                        onAdClick = viewModel::recordAdClick,
                                        donationGoalSettings = donationGoalSettings,
                                        onOpenDonationsHub = viewModel::openDonationsHub,
                                        stories = socialStories,
                                        unreadChatsCount = unreadDirectMessagesCount,
                                        channelsCount = channels.size,
                                        onOpenConnectTab = { viewModel.selectTab(AppTab.CONNECT) },
                                        onOpenChannelsTab = { viewModel.selectTab(AppTab.CHANNELS) },
                                        onPublishStory = viewModel::publishSocialStory,
                                        onMarkStoryViewed = viewModel::markStoryViewed,
                                        onLikeStory = viewModel::likeStory,
                                        onDeleteStory = viewModel::deleteSocialStory,
                                        onReportStory = { story, reason ->
                                            viewModel.submitContentReport(
                                                targetType = "حالة",
                                                targetId = story.id,
                                                targetOwnerName = story.authorName,
                                                contentSnippet = story.caption,
                                                reason = reason
                                            )
                                        },
                                        users = users,
                                        directMessages = allUserDirectMessages,
                                        blockedUserIds = blockedUserIds,
                                        onOpenDirectChat = viewModel::openDirectChat,
                                        onOpenGlobalSearch = { showGlobalSearch = true },
                                        onMessage = viewModel::showMessage
                                    )

                                    AppTab.CONNECT -> ConnectScreen(
                                        currentUser = currentUser,
                                        users = users,
                                        allFollows = allFollows,
                                        followingIds = followingIds,
                                        followerIds = followerIds,
                                        directMessages = allUserDirectMessages,
                                        callLogs = callLogs,
                                        onOpenDirectChat = viewModel::openDirectChat,
                                        onToggleFollow = viewModel::toggleFollowUser,
                                        onStartVoiceCall = { peer ->
                                            viewModel.startDirectCall(peer, isVideo = false)
                                        },
                                        onStartVideoCall = { peer ->
                                            viewModel.startDirectCall(peer, isVideo = true)
                                        },
                                        onJoinCallRoom = { roomCode, isVideo ->
                                            viewModel.joinDirectCallRoom(roomCode, isVideo)
                                        },
                                        onDeleteCallLog = viewModel::deleteCallLog,
                                        onGoToCreateAccount = { viewModel.selectTab(AppTab.USERS) },
                                        stories = socialStories,
                                        publicChannels = channels,
                                        blockedUserIds = blockedUserIds,
                                        onPublishStory = viewModel::publishSocialStory,
                                        onMarkStoryViewed = viewModel::markStoryViewed,
                                        onLikeStory = viewModel::likeStory,
                                        onDeleteStory = viewModel::deleteSocialStory,
                                        onReportStory = { story, reason ->
                                            viewModel.submitContentReport(
                                                targetType = "حالة",
                                                targetId = story.id,
                                                targetOwnerName = story.authorName,
                                                contentSnippet = story.caption,
                                                reason = reason
                                            )
                                        },
                                        onOpenChannelFromExplore = viewModel::openChannelFromExplore,
                                        chatThreadSettings = chatThreadSettings,
                                        onTogglePinThread = viewModel::togglePinConversation,
                                        onToggleArchiveThread = viewModel::toggleArchiveConversation,
                                        onSetThreadFolder = viewModel::setConversationFolder,
                                        onMessage = viewModel::showMessage
                                    )

                                    AppTab.CHANNELS -> ChannelsLibraryScreen(
                                        currentUser = currentUser,
                                        channels = channels,
                                        selectedChannelId = selectedChannelId,
                                        channelPosts = selectedChannelPosts,
                                        postComments = allPostComments,
                                        libraryFiles = libraryFiles,
                                        recordings = recordings,
                                        savedMessages = savedMessages,
                                        playingRecordingId = playingRecordingId,
                                        playingVoicePostId = playingVoicePostId,
                                        isRecordingVoiceNote = isRecordingVoiceNote,
                                        voiceNoteElapsedSec = voiceNoteElapsedSec,
                                        slowModeCooldownSec = slowModeCooldownSec,
                                        onSelectChannel = viewModel::selectChannel,
                                        onCreateChannel = { name, desc, cat, priv, broadcast, slow, folder ->
                                            viewModel.createChannel(name, desc, cat, priv, broadcast, slow, folder)
                                        },
                                        onAddChannelPost = { text, silent, pinned ->
                                            viewModel.addChannelPost(text, isSilent = silent, isPinned = pinned)
                                        },
                                        onAddPostComment = viewModel::addPostComment,
                                        onDeletePostComment = viewModel::deletePostComment,
                                        onStartVoiceNote = viewModel::startChannelVoiceNote,
                                        onStopAndPublishVoiceNote = viewModel::stopAndPublishChannelVoiceNote,
                                        onTogglePlayVoicePost = viewModel::togglePlayVoicePost,
                                        onTogglePinPost = viewModel::togglePinChannelPost,
                                        onReactPost = viewModel::reactToChannelPost,
                                        onDeletePost = viewModel::deleteChannelPost,
                                        onBookmarkPost = viewModel::bookmarkPostToSavedMessages,
                                        onAddSavedNote = viewModel::addPersonalSavedNote,
                                        onDeleteSavedMessage = viewModel::deleteSavedMessage,
                                        onStartMeetingInChannel = viewModel::startMeetingInChannel,
                                        onJoinRoomCode = viewModel::joinMeetingByCode,
                                        onImportFileUri = { uri, cid, share ->
                                            viewModel.importFileToLibrary(
                                                uri = uri,
                                                channelId = cid,
                                                alsoShareInChannel = share
                                            )
                                        },
                                        onCreatePdfSlideDeck = { title, slides, cid ->
                                            viewModel.createPdfSlideDeck(title, slides, cid)
                                        },
                                        onPresentFileInMeeting = viewModel::presentFileInMeeting,
                                        onDeleteLibraryFile = viewModel::deleteLibraryFile,
                                        onTogglePlayRecording = viewModel::togglePlayRecording,
                                        onDeleteRecording = viewModel::deleteRecording,
                                        onReportPost = { post, reason ->
                                            viewModel.submitContentReport(
                                                targetType = "منشور",
                                                targetId = post.id,
                                                targetOwnerName = post.authorName,
                                                contentSnippet = post.content.ifBlank { post.attachedFileName ?: "منشور" },
                                                reason = reason
                                            )
                                        },
                                        forwardRecipients = forwardRecipients,
                                        onForwardPostToPeer = viewModel::forwardChannelPostToPeer,
                                        requestedHubTab = channelHubTargetTab,
                                        openChannelRoomId = openChannelRoomEvent,
                                        onHubTabChanged = viewModel::setChannelHubTab,
                                        onConsumeOpenChannelRoom = viewModel::consumeOpenChannelRoomEvent,
                                        onMessage = viewModel::showMessage
                                    )

                                    AppTab.SCHEDULE -> ScheduleScreen(
                                        meetings = meetings,
                                        officialWebAppUrl = officialWebAppUrl,
                                        onScheduleClick = { showScheduleDialog = true },
                                        onJoinMeeting = viewModel::joinScheduledMeeting,
                                        onSendReminder = viewModel::sendInstantMeetingReminder,
                                        onDeleteMeeting = viewModel::deleteMeeting,
                                        onMessage = viewModel::showMessage
                                    )

                                    AppTab.WEBAPP -> {
                                        BackHandler { viewModel.selectTab(AppTab.HOME) }
                                        WebAppPortalScreen(
                                            officialWebUrl = officialWebAppUrl,
                                            webPairingCode = webPairingCode,
                                            bundledWebAppHtml = bundledWebAppHtml,
                                            isAdmin = currentUser?.role == "مدير" || currentUser?.role == "مشرف",
                                            onRegeneratePairingCode = viewModel::regenerateWebPairingCode,
                                            onUpdateOfficialWebUrl = viewModel::updateOfficialWebAppUrl,
                                            onMessage = viewModel::showMessage
                                        )
                                    }

                                    AppTab.USERS -> if (activeUser != null) {
                                        ProfileCenterScreen(
                                            user = activeUser,
                                            followingCount = followingIds.size,
                                            followersCount = followerIds.size,
                                            meetingsCount = meetings.size,
                                            appearanceSettings = appearanceSettings,
                                            securitySettings = securitySettings,
                                            notificationsEnabled = notificationsEnabled,
                                            activeSessions = activeSessions,
                                            supportTickets = supportTickets,
                                            snackbarHostState = snackbarHostState,
                                            onClose = { viewModel.selectTab(AppTab.HOME) },
                                            onUpdateExtendedProfile = viewModel::updateExtendedProfile,
                                            onUpdatePrivacy = viewModel::updateUserPrivacy,
                                            onUpdateTwoStep = viewModel::updateTwoStepVerification,
                                            onRegenerateFingerprint = viewModel::regenerateEncryptionFingerprint,
                                            onSetAppLockPin = viewModel::setAppLockPin,
                                            onDisableAppLock = viewModel::disableAppLock,
                                            onLockAppNow = viewModel::lockAppNow,
                                            onToggleEncryptPrivateChats = viewModel::setEncryptPrivateChats,
                                            onToggleScreenPrivacy = viewModel::setScreenPrivacyEnabled,
                                            onTerminateSession = viewModel::terminateSession,
                                            onTerminateOtherSessions = viewModel::terminateOtherSessions,
                                            onSetThemeMode = viewModel::setThemeMode,
                                            onSetPalette = viewModel::setAccentPalette,
                                            onSetFontScale = viewModel::setFontScale,
                                            onSetHighContrast = viewModel::setHighContrast,
                                            onSetCompactDensity = viewModel::setCompactChatDensity,
                                            onSetNotificationsEnabled = viewModel::setNotificationsEnabled,
                                            onSubmitTicket = viewModel::submitSupportTicket,
                                            onDeleteTicket = viewModel::deleteSupportTicket,
                                            onOpenWebInstallPortal = { viewModel.selectTab(AppTab.WEBAPP) },
                                            onOpenDonationsHub = viewModel::openDonationsHub,
                                            onDeleteAccountPermanently = {
                                                viewModel.deleteCurrentAccountPermanently {
                                                    firebaseUser = null
                                                    localSessionActive = false
                                                }
                                            },
                                            isEmbeddedTab = true,
                                            blockedUsers = blockedUsers,
                                            onUnblockUser = viewModel::unblockUser,
                                            onSignOut = {
                                                localSessionActive = false
                                                viewModel.signOut()
                                            },
                                            onMessage = viewModel::showMessage
                                        )
                                    } else {
                                        UsersScreen(
                                            currentUser = currentUser,
                                            users = users,
                                            themeMode = themeMode,
                                            notificationsEnabled = notificationsEnabled,
                                            onOpenProfileCenter = viewModel::openProfileCenter,
                                            onOpenWebInstallPortal = { viewModel.selectTab(AppTab.WEBAPP) },
                                            onSetThemeMode = viewModel::setThemeMode,
                                            onSetNotificationsEnabled = viewModel::setNotificationsEnabled,
                                            onRegisterUser = { name, handle, email, phone, pass, role, dept, invite, done ->
                                                viewModel.registerUser(
                                                    fullName = name,
                                                    username = handle,
                                                    email = email,
                                                    phone = phone,
                                                    password = pass,
                                                    role = role,
                                                    department = dept,
                                                    inviteCode = invite,
                                                    createdByAdmin = currentUser?.role == "مدير" || currentUser?.role == "مشرف",
                                                    switchImmediately = true,
                                                    onSuccess = done
                                                )
                                            },
                                            onLoginUser = viewModel::loginUser,
                                            onSignOut = {
                                                localSessionActive = false
                                                viewModel.signOut()
                                            },
                                            onUpdateProfile = viewModel::updateUserProfile,
                                            onSwitchUser = viewModel::switchActiveUser,
                                            onUpdateRole = viewModel::updateUserRole,
                                            onDeleteUser = viewModel::deleteUser
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showCreateDialog) {
            CreateMeetingDialog(
                onDismiss = { showCreateDialog = false },
                onConfirm = { title, category ->
                    showCreateDialog = false
                    viewModel.createInstantMeeting(title, category)
                }
            )
        }

        if (showJoinDialog) {
            JoinMeetingDialog(
                onDismiss = { showJoinDialog = false },
                onConfirm = { code ->
                    showJoinDialog = false
                    viewModel.joinMeetingByCode(code)
                }
            )
        }

        if (showScheduleDialog) {
            ScheduleMeetingDialog(
                onDismiss = { showScheduleDialog = false },
                onConfirm = { title, desc, cat, timeMillis, dur, reminder ->
                    showScheduleDialog = false
                    viewModel.scheduleMeeting(title, desc, cat, timeMillis, dur, reminder)
                }
            )
        }

        if (showNotificationsSheet) {
            NotificationsSheet(
                notifications = notifications,
                onDismiss = { showNotificationsSheet = false },
                onMarkAllRead = viewModel::markAllNotificationsRead,
                onClearAll = viewModel::clearNotifications,
                onJoinRoomCode = viewModel::joinMeetingByCode
            )
        }

        if (showGlobalSearch) {
            GlobalSearchDialog(
                currentUserId = currentUser?.id ?: -1L,
                users = users,
                blockedUserIds = blockedUserIds,
                directMessages = allUserDirectMessages,
                channels = channels,
                libraryFiles = libraryFiles,
                meetings = meetings,
                onOpenDirectChat = viewModel::openDirectChat,
                onOpenChannel = viewModel::openChannelFromExplore,
                onJoinMeeting = viewModel::joinScheduledMeeting,
                onOpenChannelsLibraryTab = viewModel::openChannelsLibraryTab,
                onDismiss = { showGlobalSearch = false }
            )
        }

        if (!hasSeenOnboarding && activeMeeting == null && pendingPreJoinMeeting == null && !isAppLocked) {
            WelcomeOnboardingOverlay(
                onComplete = viewModel::markOnboardingCompleted
            )
        }

        lastMeetingRecap?.let { recap ->
            PostMeetingRecapDialog(
                recap = recap,
                onDismiss = viewModel::dismissRecap,
                onShareReport = {
                    sharePlainReport(context, "محضر اجتماع: ${recap.title}", recap.formattedReport)
                }
            )
        }
        }
    }
}
