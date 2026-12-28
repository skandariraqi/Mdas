package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.view.View
import android.webkit.CookieManager
import android.webkit.PermissionRequest
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.FolderShared
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material.icons.filled.Poll
import androidx.compose.material.icons.filled.PresentToAll
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ScreenShare
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material.icons.filled.StopScreenShare
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.example.data.local.ChatMessageEntity
import com.example.data.local.LibraryFileEntity
import com.example.data.local.MeetingEntity
import com.example.data.local.MeetingNoteEntity
import com.example.data.local.MeetingQuestionEntity
import com.example.data.local.PollEntity
import com.example.data.local.UserEntity
import com.example.media.LocalLibraryFileHelper
import com.example.media.MeetingAudioSessionController
import com.example.meeting.JitsiHtmlBuilder
import com.example.meeting.PreJoinConfig
import com.example.ui.components.FloatingReactionsOverlay
import com.example.ui.components.MeetingMinutesSidebarTab
import com.example.ui.components.PollsAndQaSidebarTab
import com.example.ui.components.ProToolsBottomSheet
import com.example.ui.components.ReactionsPickerBar
import com.example.ui.components.SlideAndBookStageViewer
import com.example.ui.components.UserAvatarBadge
import com.example.ui.components.copyTextToClipboard
import com.example.ui.components.formatArabicTime
import com.example.ui.components.shareMeetingInvite
import com.example.ui.components.sharePlainReport
import com.example.ui.state.AttendeeUiModel
import com.example.ui.state.BreakoutRoomModel
import com.example.ui.state.FloatingReaction
import com.example.ui.theme.LiveRed
import kotlinx.coroutines.delay

@Composable
fun MeetingRoomScreen(
    meeting: MeetingEntity,
    preJoinConfig: PreJoinConfig,
    currentUser: UserEntity?,
    attendees: List<AttendeeUiModel>,
    messages: List<ChatMessageEntity>,
    polls: List<PollEntity>,
    questions: List<MeetingQuestionEntity>,
    notes: List<MeetingNoteEntity>,
    libraryFiles: List<LibraryFileEntity>,
    presentingFile: LibraryFileEntity?,
    breakoutRooms: List<BreakoutRoomModel>,
    activeBreakoutRoom: BreakoutRoomModel?,
    floatingReactions: List<FloatingReaction>,
    activityTimerRemainingSec: Int,
    isRecording: Boolean,
    recordingElapsedSec: Long,
    isAudioMuted: Boolean,
    isVideoMuted: Boolean,
    isScreenSharing: Boolean,
    isTileView: Boolean,
    isHandRaised: Boolean,
    isDarkMode: Boolean,
    officialWebAppUrl: String,
    meetingServerDomain: String = JitsiHtmlBuilder.DEFAULT_MEETING_SERVER_DOMAIN,
    onChangeMeetingServer: (String) -> Unit = {},
    onParticipantJoined: (String, String) -> Unit,
    onParticipantLeft: (String) -> Unit,
    onIncomingMessage: (String, String) -> Unit,
    onAudioMuteChanged: (Boolean) -> Unit,
    onVideoMuteChanged: (Boolean) -> Unit,
    onScreenShareChanged: (Boolean) -> Unit,
    onTileViewChanged: (Boolean) -> Unit,
    onToggleHandRaised: () -> Unit,
    onSendChatMessage: (String) -> Unit,
    onSendLiveReaction: (String) -> Unit,
    onCreatePoll: (String, List<String>) -> Unit,
    onVotePoll: (PollEntity, Int) -> Unit,
    onTogglePollClosed: (PollEntity) -> Unit,
    onAskQuestion: (String) -> Unit,
    onUpvoteQuestion: (MeetingQuestionEntity) -> Unit,
    onToggleQuestionAnswered: (MeetingQuestionEntity) -> Unit,
    onAddNote: (String, Boolean, String) -> Unit,
    onToggleNoteCompleted: (MeetingNoteEntity) -> Unit,
    onDeleteNote: (Long) -> Unit,
    onBuildMinutesReport: () -> String,
    onImportAndPresentFile: (Uri) -> Unit,
    onPresentLibraryFile: (LibraryFileEntity) -> Unit,
    onStopPresentingFile: () -> Unit,
    onStartRecording: () -> Boolean,
    onStopRecording: () -> Unit,
    onCreateBreakoutRoom: (String) -> Unit,
    onSwitchBreakoutRoom: (BreakoutRoomModel) -> Unit,
    onReturnToMainRoom: () -> Unit,
    onStartTimer: (Int) -> Unit,
    onStopTimer: () -> Unit,
    onUpdatePasscode: (String) -> Unit,
    onEnterPipMode: () -> Unit,
    onLeaveMeeting: () -> Unit,
    onMessage: (String) -> Unit,
    isStageBroadcastMode: Boolean = false,
    isLocalOnStage: Boolean = true,
    quickCheckSecondsRemaining: Int = 0,
    hasConfirmedQuickCheck: Boolean = false,
    onPromoteToStage: (String) -> Unit = {},
    onDemoteToAudience: (String) -> Unit = {},
    onMuteAllAudience: () -> Unit = {},
    onLaunchQuickAttendanceCheck: () -> Unit = {},
    onConfirmQuickAttendance: () -> Unit = {}
) {
    val context = LocalContext.current
    val hostView = LocalView.current
    var elapsedSeconds by remember { mutableLongStateOf(0L) }
    var isSidebarOpen by remember { mutableStateOf(false) }
    var selectedSidebarTab by remember { mutableIntStateOf(0) } // 0=Chat, 1=Attendees, 2=Polls/QA, 3=Notes, 4=Files/Slides
    var showReactionsPicker by remember { mutableStateOf(false) }
    var showProToolsSheet by remember { mutableStateOf(false) }
    var showScreenShareDialog by remember { mutableStateOf(false) }
    var showServerSwitcherDialog by remember { mutableStateOf(false) }
    var webReloadNonce by remember { mutableIntStateOf(0) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    val isAudioOnlyCall = preJoinConfig.qualityPreset.audioOnly ||
        (preJoinConfig.startVideoMuted && meeting.category == "اتصال صوتي")
    val activeServerDomain = remember(meetingServerDomain) {
        JitsiHtmlBuilder.normalizeMeetingDomain(meetingServerDomain)
    }
    val effectiveJitsiRoomName = activeBreakoutRoom?.jitsiSubRoomName ?: meeting.jitsiRoomName
    val activeRoomShareUrl = remember(activeServerDomain, effectiveJitsiRoomName) {
        "https://$activeServerDomain/$effectiveJitsiRoomName"
    }

    // Keep screen awake during active calls & meetings
    DisposableEffect(hostView) {
        hostView.keepScreenOn = true
        onDispose {
            hostView.keepScreenOn = false
        }
    }

    // Communication audio routing (echo cancellation + speakerphone/earpiece toggle)
    val audioSession = remember(context) { MeetingAudioSessionController(context) }
    var isSpeakerOn by remember(isAudioOnlyCall) { mutableStateOf(!isAudioOnlyCall) }
    DisposableEffect(meeting.roomCode) {
        audioSession.acquire(defaultSpeakerOn = !isAudioOnlyCall)
        isSpeakerOn = audioSession.isSpeakerphoneEnabled()
        onDispose {
            audioSession.release()
        }
    }

    var hasMediaPermissions by remember(isAudioOnlyCall) {
        val micGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        val camGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        mutableStateOf(if (isAudioOnlyCall) micGranted else (camGranted && micGranted))
    }
    var proceedWithoutPermissions by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val mic = grants[Manifest.permission.RECORD_AUDIO] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        val cam = grants[Manifest.permission.CAMERA] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        hasMediaPermissions = if (isAudioOnlyCall) mic else (cam && mic)
        if (!hasMediaPermissions) {
            proceedWithoutPermissions = true
            onMessage(
                if (isAudioOnlyCall) "تم الدخول للغرفة بدون إذن الميكروفون (وضع الاستماع)"
                else "تم الدخول للغرفة بدون كامل أذونات الكاميرا أو الميكروفون"
            )
        }
    }

    val audioRecordPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onStartRecording()
        } else {
            onMessage("يلزم إذن الميكروفون لبدء تسجيل الاجتماع محلياً")
        }
    }

    val openSlideFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onImportAndPresentFile(uri)
        }
    }

    LaunchedEffect(meeting.roomCode) {
        while (true) {
            delay(1000L)
            elapsedSeconds += 1L
        }
    }

    BackHandler {
        when {
            presentingFile != null -> onStopPresentingFile()
            isSidebarOpen -> isSidebarOpen = false
            else -> onLeaveMeeting()
        }
    }

    DisposableEffect(effectiveJitsiRoomName, activeServerDomain, webReloadNonce) {
        onDispose {
            webViewRef?.apply {
                stopLoading()
                loadUrl("about:blank")
                destroy()
            }
            webViewRef = null
        }
    }

    fun sendJitsiCommand(command: String, argument: String? = null) {
        val js = JitsiHtmlBuilder.buildDirectControlJs(command, argument)
        webViewRef?.evaluateJavascript(js, null)
        when (command) {
            "toggleAudio" -> onAudioMuteChanged(!isAudioMuted)
            "toggleVideo" -> onVideoMuteChanged(!isVideoMuted)
            "toggleTileView" -> onTileViewChanged(!isTileView)
        }
    }

    fun handleToggleRecording() {
        if (isRecording) {
            onStopRecording()
        } else {
            val hasAudio = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            if (hasAudio) {
                onStartRecording()
            } else {
                audioRecordPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    val timerText = remember(elapsedSeconds) {
        "%02d:%02d".format(elapsedSeconds / 60, elapsedSeconds % 60)
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Top Meeting Control Header
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(LiveRed)
                            )
                            Text(
                                text = activeBreakoutRoom?.name ?: meeting.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (meeting.passcode.isNotBlank()) {
                                Icon(
                                    Icons.Default.Lock,
                                    contentDescription = "الغرفة محمية بكلمة مرور",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = timerText,
                                style = MaterialTheme.typography.labelSmall,
                                color = LiveRed,
                                fontWeight = FontWeight.Bold
                            )
                            if (isRecording) {
                                Surface(
                                    color = LiveRed,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = "REC %02d:%02d".format(recordingElapsedSec / 60, recordingElapsedSec % 60),
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            if (activityTimerRemainingSec > 0) {
                                Surface(
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Timer,
                                            contentDescription = null,
                                            modifier = Modifier.size(12.dp),
                                            tint = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                        Text(
                                            text = "%02d:%02d".format(activityTimerRemainingSec / 60, activityTimerRemainingSec % 60),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                    }
                                }
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable {
                                        copyTextToClipboard(context, "رابط الغرفة", meeting.meetingUrl)
                                        onMessage("تم نسخ رابط الغرفة الفريد: ${meeting.roomCode}")
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = meeting.roomCode,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Icon(
                                        Icons.Default.ContentCopy,
                                        contentDescription = "نسخ الرمز",
                                        modifier = Modifier.size(11.dp),
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                val nextSpeaker = !isSpeakerOn
                                audioSession.setSpeakerphone(nextSpeaker)
                                isSpeakerOn = nextSpeaker
                                onMessage(if (nextSpeaker) "تم تحويل الصوت إلى مكبر الصوت الخارجي" else "تم تحويل الصوت إلى سماعة الأذن")
                            },
                            modifier = Modifier.testTag("toggle_speakerphone_button")
                        ) {
                            Icon(
                                imageVector = if (isSpeakerOn) Icons.AutoMirrored.Filled.VolumeUp else Icons.Default.PhoneInTalk,
                                contentDescription = if (isSpeakerOn) "التبديل إلى سماعة الأذن" else "التبديل إلى مكبر الصوت",
                                tint = if (isSpeakerOn) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        IconButton(
                            onClick = { showServerSwitcherDialog = true },
                            modifier = Modifier.testTag("switch_meeting_server_button")
                        ) {
                            Icon(
                                Icons.Default.Dns,
                                contentDescription = "تبديل خادم البث والاجتماع",
                                tint = MaterialTheme.colorScheme.secondary
                            )
                        }
                        IconButton(
                            onClick = {
                                selectedSidebarTab = 4
                                isSidebarOpen = true
                            },
                            modifier = Modifier.testTag("present_slides_header_button")
                        ) {
                            Icon(
                                Icons.Default.PresentToAll,
                                contentDescription = "عرض الشرائح والكتب والمرفقات",
                                tint = if (presentingFile != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        IconButton(
                            onClick = {
                                shareMeetingInvite(
                                    context,
                                    meeting.copy(meetingUrl = activeRoomShareUrl),
                                    officialWebAppUrl
                                )
                            }
                        ) {
                            Icon(Icons.Default.Share, contentDescription = "مشاركة دعوة الغرفة")
                        }
                        IconButton(
                            onClick = { isSidebarOpen = !isSidebarOpen },
                            modifier = Modifier.testTag("toggle_meeting_sidebar_button")
                        ) {
                            BadgedBox(
                                badge = { Badge { Text(attendees.size.toString()) } }
                            ) {
                                Icon(
                                    Icons.Default.Chat,
                                    contentDescription = "فتح الشريط الجانبي",
                                    tint = if (isSidebarOpen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            if (activeBreakoutRoom != null) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "غرفة فرعية نشطة: ${activeBreakoutRoom.name}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        TextButton(onClick = onReturnToMainRoom) {
                            Text("العودة للغرفة الرئيسية")
                        }
                    }
                }
            }

            val canModerateStage = remember(currentUser, meeting) {
                currentUser?.role in listOf("مدير", "مشرف", "مدرب") ||
                    (currentUser != null && currentUser.fullName == meeting.hostName)
            }
            val stageSpeakersCount = remember(attendees) { attendees.count { it.isOnStage } }
            val audienceCount = remember(attendees) { attendees.count { !it.isOnStage } }
            val raisedHandsCount = remember(attendees) { attendees.count { it.isHandRaised } }

            if (isStageBroadcastMode) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("stage_broadcast_status_strip")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                color = if (isLocalOnStage) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.secondaryContainer
                                },
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = if (isLocalOnStage) "المسرح" else "مستمع بصمت",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isLocalOnStage) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    },
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            Text(
                                text = "المسرح: $stageSpeakersCount • المستمعون: $audienceCount" +
                                    if (raisedHandsCount > 0) " • طلبات: $raisedHandsCount" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (canModerateStage) {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                TextButton(
                                    onClick = {
                                        onMuteAllAudience()
                                        sendJitsiCommand("muteEveryone")
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                    modifier = Modifier.testTag("stage_mute_all_button")
                                ) {
                                    Text(
                                        text = "كتم الجميع",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                                TextButton(
                                    onClick = onLaunchQuickAttendanceCheck,
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                    modifier = Modifier.testTag("launch_quick_attendance_button")
                                ) {
                                    Text(
                                        text = "حضور 30ث",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        } else {
                            TextButton(
                                onClick = onToggleHandRaised,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier.testTag("audience_request_speak_button")
                            ) {
                                Icon(
                                    Icons.Default.PanTool,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (isHandRaised) "إلغاء الطلب" else "طلب التحدث",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }

            if (quickCheckSecondsRemaining > 0) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_attendance_check_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "تأكيد حضور سريع — متبقي $quickCheckSecondsRemaining ثانية",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (hasConfirmedQuickCheck) {
                                    "تم توثيق حضورك وتفاعلك بنجاح في تقرير الجلسة."
                                } else {
                                    "اضغط لتأكيد وجودك الفعلي في البث الآن."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = onConfirmQuickAttendance,
                            enabled = !hasConfirmedQuickCheck,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("confirm_quick_attendance_button")
                        ) {
                            Text(
                                text = if (hasConfirmedQuickCheck) "تم التأكيد ✓" else "أنا حاضر ✓",
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            // Main Workspace: Live Slides/Book Presenter + Jitsi IFrame + Responsive 5-Tab Sidebar
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                val dockSidebar = maxWidth >= 740.dp

                Row(modifier = Modifier.fillMaxSize()) {
                    // Main Stage Area (Split dynamically when Presenting Slides/Books!)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        if (presentingFile != null) {
                            SlideAndBookStageViewer(
                                file = presentingFile,
                                isLivePresentation = true,
                                onClose = onStopPresentingFile,
                                onBroadcastPage = { pageNum, totalPages ->
                                    val msg = "الشريحة / الصفحة المعروضة الآن من (${presentingFile.title}): صفحة $pageNum من $totalPages"
                                    onSendChatMessage(msg)
                                    sendJitsiCommand("sendChatMessage", msg)
                                    onMessage("تم إرسال رقم الصفحة للدردشة")
                                },
                                modifier = Modifier
                                    .weight(1.35f)
                                    .fillMaxWidth()
                            )
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .background(Color(0xFF0A1412))
                        ) {
                            if (!hasMediaPermissions && !proceedWithoutPermissions) {
                                MediaPermissionPrompt(
                                    roomCode = meeting.roomCode,
                                    audioOnly = isAudioOnlyCall,
                                    onRequestPermissions = {
                                        permissionLauncher.launch(
                                            if (isAudioOnlyCall) {
                                                arrayOf(Manifest.permission.RECORD_AUDIO)
                                            } else {
                                                arrayOf(
                                                    Manifest.permission.CAMERA,
                                                    Manifest.permission.RECORD_AUDIO
                                                )
                                            }
                                        )
                                    },
                                    onContinueAnyway = { proceedWithoutPermissions = true }
                                )
                            } else {
                                key(effectiveJitsiRoomName, activeServerDomain, webReloadNonce) {
                                    JitsiWebViewContainer(
                                        jitsiRoomName = effectiveJitsiRoomName,
                                        serverDomain = activeServerDomain,
                                        displayName = preJoinConfig.displayName.ifBlank { currentUser?.fullName ?: "مستخدم مَدَى سَدْف" },
                                        email = currentUser?.email ?: "",
                                        preJoinConfig = preJoinConfig,
                                        onWebViewReady = { webViewRef = it },
                                        onSwitchServerRequested = {
                                            val next = JitsiHtmlBuilder.nextFallbackDomain(activeServerDomain)
                                            onChangeMeetingServer(next)
                                            onMessage("جاري التبديل إلى الخادم البديل: $next")
                                        },
                                        onRetryReload = {
                                            webReloadNonce += 1
                                        },
                                        onOpenInBrowser = { url ->
                                            runCatching {
                                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                            }.onFailure {
                                                onMessage("تعذر فتح المتصفح الخارجي")
                                            }
                                        },
                                        onMessage = onMessage
                                    )
                                }
                            }

                            FloatingReactionsOverlay(
                                reactions = floatingReactions,
                                modifier = Modifier.align(Alignment.BottomStart)
                            )

                            Box(modifier = Modifier.align(Alignment.BottomCenter)) {
                                ReactionsPickerBar(
                                    visible = showReactionsPicker,
                                    onSelectEmoji = { emoji ->
                                        showReactionsPicker = false
                                        onSendLiveReaction(emoji)
                                        sendJitsiCommand("sendChatMessage", emoji)
                                    }
                                )
                            }
                        }
                    }

                    if (dockSidebar) {
                        MeetingSidebarPanel(
                            selectedTab = selectedSidebarTab,
                            onSelectTab = { selectedSidebarTab = it },
                            attendees = attendees,
                            messages = messages,
                            polls = polls,
                            questions = questions,
                            notes = notes,
                            libraryFiles = libraryFiles,
                            showCloseButton = false,
                            onClose = {},
                            onSendMessage = { text ->
                                onSendChatMessage(text)
                                sendJitsiCommand("sendChatMessage", text)
                            },
                            onCopyInvite = {
                                copyTextToClipboard(context, "رابط الاجتماع", meeting.meetingUrl)
                                onMessage("تم نسخ رابط الدعوة")
                            },
                            onCreatePoll = { q, opts ->
                                onCreatePoll(q, opts)
                                sendJitsiCommand("sendChatMessage", "استطلاع رأي جديد: $q")
                            },
                            onVotePoll = onVotePoll,
                            onTogglePollClosed = onTogglePollClosed,
                            onAskQuestion = onAskQuestion,
                            onUpvoteQuestion = onUpvoteQuestion,
                            onToggleQuestionAnswered = onToggleQuestionAnswered,
                            onAddNote = onAddNote,
                            onToggleNoteCompleted = onToggleNoteCompleted,
                            onDeleteNote = onDeleteNote,
                            onExportMinutes = {
                                sharePlainReport(context, "محضر اجتماع: ${meeting.title}", onBuildMinutesReport())
                            },
                            onPickFileToPresent = {
                                openSlideFileLauncher.launch(arrayOf("application/pdf", "image/*", "*/*"))
                            },
                            onPresentExistingFile = { file ->
                                onPresentLibraryFile(file)
                                sendJitsiCommand("sendChatMessage", "تم بدء عرض الملف: ${file.title}")
                            },
                            isStageBroadcastMode = isStageBroadcastMode,
                            canModerateStage = canModerateStage,
                            onPromoteToStage = onPromoteToStage,
                            onDemoteToAudience = onDemoteToAudience,
                            onMuteAllAudience = {
                                onMuteAllAudience()
                                sendJitsiCommand("muteEveryone")
                            },
                            onLaunchQuickAttendanceCheck = onLaunchQuickAttendanceCheck,
                            modifier = Modifier
                                .width(355.dp)
                                .fillMaxHeight()
                        )
                    }
                }

                if (!dockSidebar) {
                    androidx.compose.animation.AnimatedVisibility(
                        visible = isSidebarOpen,
                        enter = slideInHorizontally(initialOffsetX = { -it }),
                        exit = slideOutHorizontally(targetOffsetX = { -it }),
                        modifier = Modifier.align(Alignment.CenterEnd)
                    ) {
                        MeetingSidebarPanel(
                            selectedTab = selectedSidebarTab,
                            onSelectTab = { selectedSidebarTab = it },
                            attendees = attendees,
                            messages = messages,
                            polls = polls,
                            questions = questions,
                            notes = notes,
                            libraryFiles = libraryFiles,
                            showCloseButton = true,
                            onClose = { isSidebarOpen = false },
                            onSendMessage = { text ->
                                onSendChatMessage(text)
                                sendJitsiCommand("sendChatMessage", text)
                            },
                            onCopyInvite = {
                                copyTextToClipboard(context, "رابط الاجتماع", meeting.meetingUrl)
                                onMessage("تم نسخ رابط الدعوة")
                            },
                            onCreatePoll = { q, opts ->
                                onCreatePoll(q, opts)
                                sendJitsiCommand("sendChatMessage", "استطلاع رأي جديد: $q")
                            },
                            onVotePoll = onVotePoll,
                            onTogglePollClosed = onTogglePollClosed,
                            onAskQuestion = onAskQuestion,
                            onUpvoteQuestion = onUpvoteQuestion,
                            onToggleQuestionAnswered = onToggleQuestionAnswered,
                            onAddNote = onAddNote,
                            onToggleNoteCompleted = onToggleNoteCompleted,
                            onDeleteNote = onDeleteNote,
                            onExportMinutes = {
                                sharePlainReport(context, "محضر اجتماع: ${meeting.title}", onBuildMinutesReport())
                            },
                            onPickFileToPresent = {
                                isSidebarOpen = false
                                openSlideFileLauncher.launch(arrayOf("application/pdf", "image/*", "*/*"))
                            },
                            onPresentExistingFile = { file ->
                                isSidebarOpen = false
                                onPresentLibraryFile(file)
                                sendJitsiCommand("sendChatMessage", "تم بدء عرض الملف: ${file.title}")
                            },
                            isStageBroadcastMode = isStageBroadcastMode,
                            canModerateStage = canModerateStage,
                            onPromoteToStage = onPromoteToStage,
                            onDemoteToAudience = onDemoteToAudience,
                            onMuteAllAudience = {
                                onMuteAllAudience()
                                sendJitsiCommand("muteEveryone")
                            },
                            onLaunchQuickAttendanceCheck = onLaunchQuickAttendanceCheck,
                            modifier = Modifier
                                .fillMaxWidth(0.92f)
                                .fillMaxHeight()
                        )
                    }
                }
            }

            // Bottom World-Class Controls Bar with Live Recording Toggle
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { sendJitsiCommand("toggleAudio") }) {
                        Icon(
                            imageVector = if (isAudioMuted) Icons.Default.MicOff else Icons.Default.Mic,
                            contentDescription = "كتم أو تشغيل الميكروفون",
                            tint = if (isAudioMuted) LiveRed else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(onClick = { sendJitsiCommand("toggleVideo") }) {
                        Icon(
                            imageVector = if (isVideoMuted) Icons.Default.VideocamOff else Icons.Default.Videocam,
                            contentDescription = "إيقاف أو تشغيل الكاميرا",
                            tint = if (isVideoMuted) LiveRed else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(
                        onClick = { handleToggleRecording() },
                        modifier = Modifier.testTag("toggle_recording_button")
                    ) {
                        Icon(
                            imageVector = if (isRecording) Icons.Default.StopCircle else Icons.Default.FiberManualRecord,
                            contentDescription = if (isRecording) "إيقاف تسجيل الاجتماع" else "بدء تسجيل الاجتماع",
                            tint = if (isRecording) LiveRed else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(
                        onClick = { showScreenShareDialog = true },
                        modifier = Modifier.testTag("meeting_screen_share_button")
                    ) {
                        Icon(
                            imageVector = if (isScreenSharing || presentingFile != null) Icons.Default.StopScreenShare else Icons.Default.ScreenShare,
                            contentDescription = "مشاركة الشاشة أو عرض الشرائح",
                            tint = if (isScreenSharing || presentingFile != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(
                        onClick = { showReactionsPicker = !showReactionsPicker },
                        modifier = Modifier.testTag("toggle_reactions_picker_button")
                    ) {
                        Icon(
                            Icons.Default.EmojiEmotions,
                            contentDescription = "التفاعلات المباشرة",
                            tint = if (showReactionsPicker) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(
                        onClick = { showProToolsSheet = true },
                        modifier = Modifier.testTag("open_pro_tools_button")
                    ) {
                        Icon(
                            Icons.Default.MoreVert,
                            contentDescription = "أدوات الاحتراف",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    Button(
                        onClick = onLeaveMeeting,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = LiveRed,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("leave_meeting_button")
                    ) {
                        Icon(Icons.Default.CallEnd, contentDescription = "مغادرة الغرفة", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }

    if (showProToolsSheet) {
        ProToolsBottomSheet(
            isTileView = isTileView,
            currentPasscode = meeting.passcode,
            breakoutRooms = breakoutRooms,
            activeBreakoutRoom = activeBreakoutRoom,
            activityTimerRemainingSec = activityTimerRemainingSec,
            onDismiss = { showProToolsSheet = false },
            onToggleTileView = { sendJitsiCommand("toggleTileView") },
            onMuteEveryone = {
                sendJitsiCommand("muteEveryone")
                onMessage("تم إرسال أمر كتم الصوت لجميع المشاركين")
            },
            onToggleSubtitles = {
                sendJitsiCommand("toggleSubtitles")
                onMessage("تم تبديل الترجمة النصية الفورية (CC)")
            },
            onEnterPipMode = onEnterPipMode,
            onUpdatePasscode = { pin ->
                onUpdatePasscode(pin)
                sendJitsiCommand("password", pin)
            },
            onCreateBreakoutRoom = onCreateBreakoutRoom,
            onSwitchBreakoutRoom = onSwitchBreakoutRoom,
            onReturnToMainRoom = onReturnToMainRoom,
            onStartTimer = onStartTimer,
            onStopTimer = onStopTimer
        )
    }

    if (showScreenShareDialog) {
        AlertDialog(
            onDismissRequest = { showScreenShareDialog = false },
            title = { Text("مشاركة الشاشة والعرض المباشر", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "اختر طريقة العرض المناسبة داخل غرفة الاجتماع:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = {
                            showScreenShareDialog = false
                            openSlideFileLauncher.launch(arrayOf("application/pdf", "image/*", "*/*"))
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("عرض شرائح PDF أو صور داخل الغرفة")
                    }
                    OutlinedButton(
                        onClick = {
                            showScreenShareDialog = false
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(activeRoomShareUrl)))
                            }.onFailure {
                                onMessage("تعذر فتح المتصفح الخارجي")
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.OpenInBrowser, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("فتح الغرفة في المتصفح لمشاركة الشاشة")
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showScreenShareDialog = false }) { Text("إغلاق") }
            }
        )
    }

    if (showServerSwitcherDialog) {
        AlertDialog(
            onDismissRequest = { showServerSwitcherDialog = false },
            title = { Text("خادم البث والاجتماع", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "الخادم النشط حالياً: $activeServerDomain\nاختر خادماً مفتوحاً آخر فوراً إذا واجهت بطئاً أو ازدحاماً:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    JitsiHtmlBuilder.OPEN_SERVER_PRESETS.forEach { preset ->
                        val selected = preset.domain.equals(activeServerDomain, ignoreCase = true)
                        Surface(
                            onClick = {
                                showServerSwitcherDialog = false
                                onChangeMeetingServer(preset.domain)
                                onMessage("تم التبديل إلى خادم البث: ${preset.domain}")
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(
                                1.dp,
                                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                                Text(
                                    text = "${preset.labelAr} (${preset.domain})",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = preset.descriptionAr,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Button(
                        onClick = {
                            showServerSwitcherDialog = false
                            webReloadNonce += 1
                            onMessage("جاري إعادة تهيئة الكاميرا والميكروفون والاتصال...")
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("إعادة تهيئة الكاميرا والميكروفون")
                    }
                    OutlinedButton(
                        onClick = {
                            showServerSwitcherDialog = false
                            val directUrl = JitsiHtmlBuilder.buildDirectRoomUrl(
                                jitsiRoomName = effectiveJitsiRoomName,
                                displayName = preJoinConfig.displayName.ifBlank { currentUser?.fullName ?: "مستخدم مَدَى سَدْف" },
                                email = currentUser?.email ?: "",
                                startAudioMuted = preJoinConfig.startAudioMuted,
                                startVideoMuted = preJoinConfig.startVideoMuted,
                                qualityPreset = preJoinConfig.qualityPreset,
                                serverDomain = activeServerDomain
                            )
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(directUrl)))
                            }.onFailure {
                                onMessage("تعذر فتح المتصفح الخارجي")
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.OpenInBrowser, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("فتح الغرفة مباشرة في متصفح Chrome")
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showServerSwitcherDialog = false }) { Text("إغلاق") }
            }
        )
    }
}

@Composable
private fun MediaPermissionPrompt(
    roomCode: String,
    audioOnly: Boolean = false,
    onRequestPermissions: () -> Unit,
    onContinueAnyway: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = if (audioOnly) Icons.Default.Mic else Icons.Default.Videocam,
            contentDescription = null,
            tint = Color(0xFF56DFC4),
            modifier = Modifier.size(56.dp)
        )
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = if (audioOnly) "تجهيز الميكروفون للمكالمة الصوتية ($roomCode)" else "تجهيز الكاميرا والميكروفون للغرفة $roomCode",
            style = MaterialTheme.typography.titleLarge,
            color = Color.White,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = if (audioOnly) {
                "اسمح للتطبيق باستخدام الميكروفون لإجراء المكالمة الصوتية المباشرة بنقاء عالٍ."
            } else {
                "اسمح للتطبيق باستخدام الكاميرا والميكروفون لتشغيل البث المرئي والصوتي والتسجيل داخل غرفة الاجتماع."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = Color(0xFFCDE2DC)
        )
        Spacer(modifier = Modifier.height(20.dp))
        Button(
            onClick = onRequestPermissions,
            modifier = Modifier.testTag("grant_camera_mic_button")
        ) {
            Text(if (audioOnly) "السماح بالميكروفون" else "السماح بالكاميرا والميكروفون")
        }
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedButton(onClick = onContinueAnyway) {
            Text("المتابعة كمشاهد فقط", color = Color.White)
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun JitsiWebViewContainer(
    jitsiRoomName: String,
    serverDomain: String,
    displayName: String,
    email: String,
    preJoinConfig: PreJoinConfig,
    onWebViewReady: (WebView) -> Unit,
    onSwitchServerRequested: () -> Unit,
    onRetryReload: () -> Unit,
    onOpenInBrowser: (String) -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    val normalizedDomain = remember(serverDomain) { JitsiHtmlBuilder.normalizeMeetingDomain(serverDomain) }
    val directRoomUrl = remember(jitsiRoomName, normalizedDomain, displayName, email, preJoinConfig) {
        JitsiHtmlBuilder.buildDirectRoomUrl(
            jitsiRoomName = jitsiRoomName,
            displayName = displayName,
            email = email,
            startAudioMuted = preJoinConfig.startAudioMuted,
            startVideoMuted = preJoinConfig.startVideoMuted,
            qualityPreset = preJoinConfig.qualityPreset,
            serverDomain = normalizedDomain
        )
    }

    var loadProgress by remember(directRoomUrl) { mutableIntStateOf(0) }
    var loadErrorMessage by remember(directRoomUrl) { mutableStateOf<String?>(null) }
    var pendingPermissionRequest by remember { mutableStateOf<PermissionRequest?>(null) }

    fun grantAllowedResources(req: PermissionRequest) {
        val hasMic = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        val hasCam = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        val allowed = req.resources.filter { res ->
            when (res) {
                PermissionRequest.RESOURCE_AUDIO_CAPTURE -> hasMic
                PermissionRequest.RESOURCE_VIDEO_CAPTURE -> hasCam
                PermissionRequest.RESOURCE_PROTECTED_MEDIA_ID -> true
                else -> false
            }
        }.toTypedArray()
        runCatching {
            if (allowed.isNotEmpty()) req.grant(allowed) else req.deny()
        }
    }

    val onDemandPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        val pending = pendingPermissionRequest
        pendingPermissionRequest = null
        if (pending != null) {
            grantAllowedResources(pending)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                WebView(ctx).apply {
                    keepScreenOn = true
                    setLayerType(View.LAYER_TYPE_HARDWARE, null)

                    CookieManager.getInstance().setAcceptCookie(true)
                    CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)

                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    @Suppress("DEPRECATION")
                    settings.databaseEnabled = true
                    settings.mediaPlaybackRequiresUserGesture = false
                    settings.cacheMode = WebSettings.LOAD_DEFAULT
                    settings.useWideViewPort = true
                    settings.loadWithOverviewMode = true
                    settings.javaScriptCanOpenWindowsAutomatically = false
                    settings.setSupportMultipleWindows(false)
                    settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                    settings.allowFileAccess = false
                    settings.allowContentAccess = true
                    // Critical: Strip "; wv" so Jitsi Meet recognizes full Chrome for Android WebRTC support
                    settings.userAgentString = JitsiHtmlBuilder.sanitizeWebViewUserAgent(settings.userAgentString)

                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): Boolean {
                            val uri = request?.url ?: return false
                            val scheme = uri.scheme?.lowercase().orEmpty()
                            // Block mobile deep-link hijacks (intent://, org.jitsi.meet://, market://)
                            if (scheme != "https" && scheme != "http") {
                                return true
                            }
                            return false
                        }

                        override fun onReceivedError(
                            view: WebView?,
                            request: WebResourceRequest?,
                            error: WebResourceError?
                        ) {
                            if (request?.isForMainFrame == true) {
                                mainHandler.post {
                                    loadErrorMessage = "تعذر الاتصال بخادم البث ($normalizedDomain). تحقق من الإنترنت أو بدّل الخادم."
                                }
                            }
                        }
                    }

                    webChromeClient = object : WebChromeClient() {
                        override fun onProgressChanged(view: WebView?, newProgress: Int) {
                            mainHandler.post {
                                loadProgress = newProgress
                            }
                        }

                        override fun onPermissionRequest(request: PermissionRequest?) {
                            val req = request ?: return
                            mainHandler.post {
                                val originScheme = req.origin?.scheme
                                val isTrustedHttps = originScheme.isNullOrBlank() || originScheme.equals("https", ignoreCase = true)
                                if (!isTrustedHttps) {
                                    runCatching { req.deny() }
                                    return@post
                                }
                                val wantsAudio = PermissionRequest.RESOURCE_AUDIO_CAPTURE in req.resources
                                val wantsVideo = PermissionRequest.RESOURCE_VIDEO_CAPTURE in req.resources
                                val hasMic = ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                val hasCam = ContextCompat.checkSelfPermission(ctx, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED

                                val missingPerms = buildList {
                                    if (wantsAudio && !hasMic) add(Manifest.permission.RECORD_AUDIO)
                                    if (wantsVideo && !hasCam) add(Manifest.permission.CAMERA)
                                }
                                if (missingPerms.isNotEmpty()) {
                                    pendingPermissionRequest?.let { old -> runCatching { old.deny() } }
                                    pendingPermissionRequest = req
                                    onDemandPermissionLauncher.launch(missingPerms.toTypedArray())
                                    onMessage("يرجى الموافقة على إذن الكاميرا أو الميكروفون لتفعيل البث")
                                } else {
                                    grantAllowedResources(req)
                                }
                            }
                        }

                        override fun onPermissionRequestCanceled(request: PermissionRequest?) {
                            mainHandler.post {
                                if (pendingPermissionRequest == request) {
                                    pendingPermissionRequest = null
                                }
                            }
                        }
                    }

                    loadUrl(directRoomUrl)
                    onWebViewReady(this)
                }
            }
        )

        if (loadProgress in 1..85 && loadErrorMessage == null) {
            Surface(
                color = Color(0xCC0A1412),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.2.dp,
                        color = Color(0xFF56DFC4)
                    )
                    Text(
                        text = "جاري تجهيز الكاميرا والميكروفون عبر $normalizedDomain ($loadProgress%)...",
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }

        val errMsg = loadErrorMessage
        if (errMsg != null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xF20A1412))
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Dns,
                    contentDescription = null,
                    tint = Color(0xFF56DFC4),
                    modifier = Modifier.size(48.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = errMsg,
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(onClick = onRetryReload) {
                        Text("إعادة المحاولة")
                    }
                    OutlinedButton(onClick = onSwitchServerRequested) {
                        Text("تبديل الخادم", color = Color.White)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                TextButton(onClick = { onOpenInBrowser(directRoomUrl) }) {
                    Text("فتح الغرفة في متصفح Chrome", color = Color(0xFF56DFC4))
                }
            }
        }
    }
}

@Composable
private fun MeetingSidebarPanel(
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    attendees: List<AttendeeUiModel>,
    messages: List<ChatMessageEntity>,
    polls: List<PollEntity>,
    questions: List<MeetingQuestionEntity>,
    notes: List<MeetingNoteEntity>,
    libraryFiles: List<LibraryFileEntity>,
    showCloseButton: Boolean,
    onClose: () -> Unit,
    onSendMessage: (String) -> Unit,
    onCopyInvite: () -> Unit,
    onCreatePoll: (String, List<String>) -> Unit,
    onVotePoll: (PollEntity, Int) -> Unit,
    onTogglePollClosed: (PollEntity) -> Unit,
    onAskQuestion: (String) -> Unit,
    onUpvoteQuestion: (MeetingQuestionEntity) -> Unit,
    onToggleQuestionAnswered: (MeetingQuestionEntity) -> Unit,
    onAddNote: (String, Boolean, String) -> Unit,
    onToggleNoteCompleted: (MeetingNoteEntity) -> Unit,
    onDeleteNote: (Long) -> Unit,
    onExportMinutes: () -> Unit,
    onPickFileToPresent: () -> Unit,
    onPresentExistingFile: (LibraryFileEntity) -> Unit,
    isStageBroadcastMode: Boolean = false,
    canModerateStage: Boolean = false,
    onPromoteToStage: (String) -> Unit = {},
    onDemoteToAudience: (String) -> Unit = {},
    onMuteAllAudience: () -> Unit = {},
    onLaunchQuickAttendanceCheck: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var messageInput by remember { mutableStateOf("") }
    val chatListState = rememberLazyListState()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty() && selectedTab == 0) {
            chatListState.animateScrollToItem(messages.lastIndex)
        }
    }

    Surface(
        modifier = modifier.imePadding(),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 6.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isStageBroadcastMode) "إدارة المسرح والتفاعل" else "مساحة التفاعل والمكتبة",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (showCloseButton) {
                    IconButton(onClick = onClose) {
                        Icon(Icons.Default.Close, contentDescription = "إغلاق الشريط الجانبي")
                    }
                }
            }

            PrimaryScrollableTabRow(
                selectedTabIndex = selectedTab,
                edgePadding = 8.dp
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { onSelectTab(0) },
                    text = { Text("الدردشة (${messages.size})", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
                    icon = { Icon(Icons.Default.Chat, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { onSelectTab(1) },
                    text = { Text("الحضور (${attendees.size})", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
                    icon = { Icon(Icons.Default.Group, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { onSelectTab(2) },
                    text = { Text("الأسئلة Q&A (${questions.size})", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
                    icon = { Icon(Icons.Default.Poll, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
                Tab(
                    selected = selectedTab == 3,
                    onClick = { onSelectTab(3) },
                    text = { Text("المحضر", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
                    icon = { Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
                Tab(
                    selected = selectedTab == 4,
                    onClick = { onSelectTab(4) },
                    text = { Text("الملفات (${libraryFiles.size})", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
                    icon = { Icon(Icons.Default.FolderShared, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
            }

            when (selectedTab) {
                0 -> {
                    LazyColumn(
                        state = chatListState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(messages, key = { it.id }) { msg ->
                            val bubbleColor = if (msg.isLocalUser) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            }
                            Surface(
                                color = bubbleColor,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = msg.senderName,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = formatArabicTime(msg.timestampMillis),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(text = msg.content, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }

                    HorizontalDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = messageInput,
                            onValueChange = { messageInput = it },
                            placeholder = { Text("اكتب رسالة للغرفة...") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("room_chat_input")
                        )
                        IconButton(
                            onClick = {
                                if (messageInput.isNotBlank()) {
                                    onSendMessage(messageInput)
                                    messageInput = ""
                                }
                            },
                            modifier = Modifier.testTag("send_room_chat_button")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.Send,
                                contentDescription = "إرسال رسالة",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                1 -> {
                    val handRaiseQueue = remember(attendees) {
                        attendees.filter { it.isHandRaised }.sortedBy { it.handRaisedAtMillis }
                    }
                    val stageSpeakers = remember(attendees) { attendees.filter { it.isOnStage } }
                    val audienceMembers = remember(attendees) { attendees.filter { !it.isOnStage } }

                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = onCopyInvite,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("نسخ رابط دعوة للحضور", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                if (canModerateStage) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = onMuteAllAudience,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("sidebar_mute_all_button")
                                        ) {
                                            Icon(Icons.Default.MicOff, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("كتم الجميع", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                                        }
                                        Button(
                                            onClick = onLaunchQuickAttendanceCheck,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("sidebar_quick_attendance_button")
                                        ) {
                                            Icon(Icons.Default.Timer, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("تحقق 30ث", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }
                        }

                        if (handRaiseQueue.isNotEmpty()) {
                            item {
                                Text(
                                    text = "قائمة طلبات التحدث المرتبة (${handRaiseQueue.size})",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                            items(handRaiseQueue, key = { "hand_${it.id}" }) { attendee ->
                                Surface(
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                Icons.Default.PanTool,
                                                contentDescription = "رفع اليد",
                                                tint = MaterialTheme.colorScheme.secondary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Column {
                                                Text(
                                                    text = attendee.displayName,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "يطلب الصعود للمسرح",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        if (canModerateStage && !attendee.isOnStage) {
                                            Button(
                                                onClick = { onPromoteToStage(attendee.id) },
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                            ) {
                                                Text("تصعيد", maxLines = 1, softWrap = false)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (stageSpeakers.isNotEmpty()) {
                            item {
                                Text(
                                    text = "على المسرح — المتحدثون (${stageSpeakers.size})",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            items(stageSpeakers, key = { "stage_${it.id}" }) { attendee ->
                                AttendeeStageRow(
                                    attendee = attendee,
                                    canModerateStage = canModerateStage,
                                    isStageBroadcastMode = isStageBroadcastMode,
                                    onPromoteToStage = onPromoteToStage,
                                    onDemoteToAudience = onDemoteToAudience
                                )
                            }
                        }

                        if (audienceMembers.isNotEmpty()) {
                            item {
                                Text(
                                    text = "المستمعون (${audienceMembers.size})",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            items(audienceMembers, key = { "aud_${it.id}" }) { attendee ->
                                AttendeeStageRow(
                                    attendee = attendee,
                                    canModerateStage = canModerateStage,
                                    isStageBroadcastMode = isStageBroadcastMode,
                                    onPromoteToStage = onPromoteToStage,
                                    onDemoteToAudience = onDemoteToAudience
                                )
                            }
                        }
                    }
                }

                2 -> {
                    Box(modifier = Modifier.weight(1f)) {
                        PollsAndQaSidebarTab(
                            polls = polls,
                            questions = questions,
                            onCreatePoll = onCreatePoll,
                            onVotePoll = onVotePoll,
                            onTogglePollClosed = onTogglePollClosed,
                            onAskQuestion = onAskQuestion,
                            onUpvoteQuestion = onUpvoteQuestion,
                            onToggleQuestionAnswered = onToggleQuestionAnswered
                        )
                    }
                }

                3 -> {
                    Box(modifier = Modifier.weight(1f)) {
                        MeetingMinutesSidebarTab(
                            notes = notes,
                            onAddNote = onAddNote,
                            onToggleCompleted = onToggleNoteCompleted,
                            onDeleteNote = onDeleteNote,
                            onExportMinutes = onExportMinutes
                        )
                    }
                }

                4 -> {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            Button(
                                onClick = onPickFileToPresent,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("pick_slide_or_book_in_meeting")
                            ) {
                                Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("رفع وعرض كتاب PDF / شرائح / مرفق")
                            }
                        }
                        if (libraryFiles.isEmpty()) {
                            item {
                                Text(
                                    text = "اختر أي ملف PDF أو شرائح أو صورة من جهازك لعرضها مباشرة على منصة الاجتماع أو أضفها من تبويب القنوات والمكتبة.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            items(libraryFiles, key = { "lib_${it.id}" }) { file ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = file.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${file.fileType} • ${LocalLibraryFileHelper.formatFileSize(file.fileSizeBytes)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            IconButton(
                                                onClick = {
                                                    LocalLibraryFileHelper.shareLocalFile(
                                                        context,
                                                        file.localPath,
                                                        file.mimeType,
                                                        file.title
                                                    )
                                                }
                                            ) {
                                                Icon(Icons.Default.Share, contentDescription = "مشاركة الملف")
                                            }
                                            Button(
                                                onClick = { onPresentExistingFile(file) },
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                            ) {
                                                Text("عرض")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AttendeeStageRow(
    attendee: AttendeeUiModel,
    canModerateStage: Boolean,
    isStageBroadcastMode: Boolean,
    onPromoteToStage: (String) -> Unit,
    onDemoteToAudience: (String) -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                UserAvatarBadge(
                    name = attendee.displayName,
                    colorIndex = attendee.id.hashCode().let { if (it < 0) -it else it },
                    size = 38.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = attendee.displayName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (isStageBroadcastMode) {
                            "${attendee.roleLabel} • ${if (attendee.isOnStage) "المسرح" else "مستمع"}"
                        } else {
                            attendee.roleLabel
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (canModerateStage && isStageBroadcastMode && attendee.id != "local") {
                    if (attendee.isOnStage) {
                        TextButton(
                            onClick = { onDemoteToAudience(attendee.id) },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text("إنزال", style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false)
                        }
                    } else {
                        TextButton(
                            onClick = { onPromoteToStage(attendee.id) },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text("تصعيد", style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false)
                        }
                    }
                }
                if (attendee.isHandRaised) {
                    Icon(
                        Icons.Default.PanTool,
                        contentDescription = "رفع اليد",
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Icon(
                    imageVector = if (attendee.isAudioMuted) Icons.Default.MicOff else Icons.Default.Mic,
                    contentDescription = null,
                    tint = if (attendee.isAudioMuted) LiveRed else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Icon(
                    imageVector = if (attendee.isVideoMuted) Icons.Default.VideocamOff else Icons.Default.Videocam,
                    contentDescription = null,
                    tint = if (attendee.isVideoMuted) LiveRed else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

