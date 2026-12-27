package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Forward
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddReaction
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.data.local.ChatThreadSettingEntity
import com.example.data.local.DirectMessageEntity
import com.example.data.local.LibraryFileEntity
import com.example.data.local.UserEntity
import com.example.ui.components.ForwardMessageDialog
import com.example.ui.components.ReportContentDialog
import com.example.ui.components.SlideAndBookStageViewer
import com.example.ui.components.UserAvatarBadge
import com.example.ui.components.UserPresenceBadge
import com.example.ui.components.copyTextToClipboard
import com.example.ui.components.formatArabicDateTime
import com.example.ui.theme.LiveRed
import java.io.File

private val DirectQuickReactions = listOf("❤️", "👍", "😂", "🔥", "👏")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DirectChatScreen(
    currentUser: UserEntity?,
    peer: UserEntity,
    isFollowingPeer: Boolean,
    messages: List<DirectMessageEntity>,
    libraryFiles: List<LibraryFileEntity>,
    playingVoiceMsgId: Long?,
    isRecordingVoice: Boolean,
    voiceElapsedSec: Long,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onToggleFollow: () -> Unit,
    onStartVoiceCall: () -> Unit,
    onStartVideoCall: () -> Unit,
    onJoinCallRoom: (roomCode: String, isVideo: Boolean) -> Unit,
    onSendText: (text: String, replyTo: DirectMessageEntity?) -> Unit,
    onSendFileUri: (Uri) -> Unit,
    onStartVoiceNote: () -> Boolean,
    onStopAndSendVoiceNote: () -> Unit,
    onTogglePlayVoice: (DirectMessageEntity) -> Unit,
    onDeleteMessage: (DirectMessageEntity) -> Unit,
    onReactMessage: (DirectMessageEntity, String) -> Unit = { _, _ -> },
    onEditMessage: (DirectMessageEntity, String) -> Unit = { _, _ -> },
    onBlockPeer: (String) -> Unit = {},
    onReportPeer: (String) -> Unit = {},
    onReportMessage: (DirectMessageEntity, String) -> Unit = { _, _ -> },
    threadSetting: ChatThreadSettingEntity? = null,
    onTogglePin: () -> Unit = {},
    onToggleArchive: () -> Unit = {},
    onSetFolder: (String) -> Unit = {},
    onSetDisappearingTimer: (Long) -> Unit = {},
    forwardRecipients: List<UserEntity> = emptyList(),
    onForwardMessageToPeer: (DirectMessageEntity, UserEntity) -> Unit = { _, _ -> },
    onForwardMessageToSaved: (DirectMessageEntity) -> Unit = {},
    isPeerTyping: Boolean = false,
    onMessage: (String) -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    var draft by remember { mutableStateOf("") }
    var showStickersTray by remember { mutableStateOf(false) }
    var viewingFile by remember { mutableStateOf<LibraryFileEntity?>(null) }
    var replyingTo by remember { mutableStateOf<DirectMessageEntity?>(null) }
    var editingMessage by remember { mutableStateOf<DirectMessageEntity?>(null) }
    var editDraft by remember { mutableStateOf("") }
    var showPeerMenu by remember { mutableStateOf(false) }
    var showBlockConfirm by remember { mutableStateOf(false) }
    var showReportPeerDialog by remember { mutableStateOf(false) }
    var showDisappearingDialog by remember { mutableStateOf(false) }
    var showFolderDialog by remember { mutableStateOf(false) }
    var reportingMessage by remember { mutableStateOf<DirectMessageEntity?>(null) }
    var forwardingMessage by remember { mutableStateOf<DirectMessageEntity?>(null) }
    val listState = rememberLazyListState()

    val nowMillis = System.currentTimeMillis()
    val visibleMessages = remember(messages, nowMillis) {
        messages.filter { it.expiresAtMillis == 0L || it.expiresAtMillis > nowMillis }
    }
    val disappearingDuration = threadSetting?.disappearingDurationMillis ?: 0L
    val disappearingLabel = when (disappearingDuration) {
        60_000L -> "دقيقة واحدة"
        3_600_000L -> "ساعة واحدة"
        86_400_000L -> "24 ساعة"
        604_800_000L -> "7 أيام"
        else -> null
    }

    val quickStickers = remember {
        listOf(
            "👋 السلام عليكم",
            "🌹 شكراً جزيلاً",
            "🔥 ممتاز جداً!",
            "👏 أحسنت",
            "🤍 جزاك الله خيراً",
            "🎯 تمام، متفقين",
            "😊 يسعد أوقاتك",
            "👍 تم بنجاح"
        )
    }

    LaunchedEffect(visibleMessages.size) {
        if (visibleMessages.isNotEmpty()) {
            listState.animateScrollToItem(visibleMessages.lastIndex)
        }
    }

    val openDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onSendFileUri(uri)
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onSendFileUri(uri)
    }

    val micPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onStartVoiceNote()
        else onMessage("يتطلب تسجيل الرسالة الصوتية إذن الميكروفون")
    }

    val openFile = viewingFile
    if (openFile != null) {
        BackHandler { viewingFile = null }
        SlideAndBookStageViewer(
            file = openFile,
            isLivePresentation = false,
            onClose = { viewingFile = null },
            modifier = Modifier.fillMaxSize()
        )
        return
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("dm_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                },
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        UserAvatarBadge(name = peer.fullName, colorIndex = peer.avatarColorIndex, size = 38.dp)
                        Column {
                            Text(
                                text = peer.fullName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            UserPresenceBadge(user = peer)
                        }
                    }
                },
                actions = {
                    IconButton(
                        onClick = onToggleFollow,
                        modifier = Modifier.testTag("dm_follow_toggle")
                    ) {
                        Icon(
                            imageVector = if (isFollowingPeer) Icons.Default.Check else Icons.Default.PersonAdd,
                            contentDescription = if (isFollowingPeer) "متابَع" else "متابعة",
                            tint = if (isFollowingPeer) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onStartVoiceCall,
                        modifier = Modifier.testTag("dm_voice_call_button")
                    ) {
                        Icon(
                            Icons.Default.Call,
                            contentDescription = "اتصال صوتي مباشر",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = onStartVideoCall,
                        modifier = Modifier.testTag("dm_video_call_button")
                    ) {
                        Icon(
                            Icons.Default.Videocam,
                            contentDescription = "اتصال فيديو مباشر",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                    Box {
                        IconButton(
                            onClick = { showPeerMenu = true },
                            modifier = Modifier.testTag("dm_more_options")
                        ) {
                            Icon(Icons.Default.MoreVert, contentDescription = "خيارات المحادثة")
                        }
                        DropdownMenu(
                            expanded = showPeerMenu,
                            onDismissRequest = { showPeerMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        if (disappearingLabel != null) "رسائل ذاتية الاختفاء ($disappearingLabel)"
                                        else "رسائل ذاتية الاختفاء"
                                    )
                                },
                                leadingIcon = { Icon(Icons.Default.Timer, contentDescription = null) },
                                onClick = {
                                    showPeerMenu = false
                                    showDisappearingDialog = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(if (threadSetting?.isPinned == true) "إلغاء تثبيت المحادثة" else "تثبيت المحادثة في الأعلى") },
                                leadingIcon = { Icon(Icons.Default.PushPin, contentDescription = null) },
                                onClick = {
                                    showPeerMenu = false
                                    onTogglePin()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("مجلد المحادثة (${threadSetting?.folderTag ?: "عام"})") },
                                leadingIcon = { Icon(Icons.Default.Folder, contentDescription = null) },
                                onClick = {
                                    showPeerMenu = false
                                    showFolderDialog = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(if (threadSetting?.isArchived == true) "استعادة من الأرشيف" else "أرشفة المحادثة") },
                                leadingIcon = {
                                    Icon(
                                        if (threadSetting?.isArchived == true) Icons.Default.Unarchive else Icons.Default.Archive,
                                        contentDescription = null
                                    )
                                },
                                onClick = {
                                    showPeerMenu = false
                                    onToggleArchive()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("الإبلاغ عن المستخدم") },
                                leadingIcon = { Icon(Icons.Default.Flag, contentDescription = null) },
                                onClick = {
                                    showPeerMenu = false
                                    showReportPeerDialog = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("حظر المستخدم", color = MaterialTheme.colorScheme.error) },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.Block,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                },
                                onClick = {
                                    showPeerMenu = false
                                    showBlockConfirm = true
                                }
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
        ) {
            if (disappearingLabel != null) {
                Surface(
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.75f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dm_disappearing_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                Icons.Default.Timer,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "الرسائل ذاتية الاختفاء مفعّلة • تختفي بعد $disappearingLabel",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        TextButton(onClick = { showDisappearingDialog = true }) {
                            Text("تغيير")
                        }
                    }
                }
            }
            // Messages List
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (visibleMessages.isEmpty()) {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "ابدأ محادثة خاصة مع ${peer.fullName}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "يمكنك إرسال رسائل نصية، صور فورية، رسائل صوتية، ملفات PDF، الرد والتفاعل على الرسائل، أو بدء اتصال صوتي وفيديو.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(visibleMessages, key = { it.id }) { msg ->
                        val isMine = msg.senderId == currentUser?.id
                        val attachedFile = msg.attachedFileId?.let { fid ->
                            libraryFiles.firstOrNull { it.id == fid }
                        }
                        DirectMessageBubble(
                            msg = msg,
                            isMine = isMine,
                            attachedFile = attachedFile,
                            isVoicePlaying = playingVoiceMsgId == msg.id,
                            onToggleVoicePlay = { onTogglePlayVoice(msg) },
                            onOpenFile = { fid -> libraryFiles.firstOrNull { it.id == fid }?.let { viewingFile = it } },
                            onJoinCall = { code, isVid -> onJoinCallRoom(code, isVid) },
                            onCopyCallCode = { code ->
                                copyTextToClipboard(context, "رمز الاتصال", code)
                                onMessage("تم نسخ رمز الاتصال: $code")
                            },
                            onReply = { replyingTo = msg },
                            onForward = { forwardingMessage = msg },
                            onReact = { emoji -> onReactMessage(msg, emoji) },
                            onEdit = {
                                editingMessage = msg
                                editDraft = msg.content
                            },
                            onCopyText = { textToCopy ->
                                copyTextToClipboard(context, "رسالة", textToCopy)
                                onMessage("تم نسخ الرسالة")
                            },
                            onReport = { reportingMessage = msg },
                            onDelete = { onDeleteMessage(msg) }
                        )
                    }
                }
            }

            // Sleek Animated Typing Indicator Pill
            AnimatedVisibility(visible = isPeerTyping) {
                val pulse = rememberInfiniteTransition(label = "typingPulse")
                val dotAlpha by pulse.animateFloat(
                    initialValue = 0.35f,
                    targetValue = 1f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 650),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "typingDotAlpha"
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                        modifier = Modifier.testTag("dm_typing_indicator")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = dotAlpha))
                            )
                            Text(
                                text = "${peer.fullName} يكتب الآن...",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // Active Voice Note Recording Banner
            if (isRecordingVoice) {
                Surface(
                    color = LiveRed.copy(alpha = 0.14f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.GraphicEq, contentDescription = null, tint = LiveRed)
                            Text(
                                text = "تسجيل رسالة صوتية... %02d:%02d".format(voiceElapsedSec / 60, voiceElapsedSec % 60),
                                color = LiveRed,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                        Button(onClick = onStopAndSendVoiceNote) {
                            Text("إرسال الصوت")
                        }
                    }
                }
            }

            // Bottom Composer Bar + Reply Preview + Stickers & Photo Picker
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 3.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Slim Reply Preview Strip
                    val activeReply = replyingTo
                    AnimatedVisibility(visible = activeReply != null) {
                        if (activeReply != null) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("dm_reply_preview")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(3.dp)
                                            .height(32.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(MaterialTheme.colorScheme.primary)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "رد على ${activeReply.senderName}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = activeReply.content.ifBlank { activeReply.attachedFileName ?: "مرفق" },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(onClick = { replyingTo = null }) {
                                        Icon(Icons.Default.Close, contentDescription = "إلغاء الرد")
                                    }
                                }
                            }
                        }
                    }

                    AnimatedVisibility(visible = showStickersTray) {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("dm_stickers_tray")
                        ) {
                            items(quickStickers) { sticker ->
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                                    modifier = Modifier
                                        .clickable {
                                            onSendText(sticker, replyingTo)
                                            replyingTo = null
                                            showStickersTray = false
                                        }
                                ) {
                                    Text(
                                        text = sticker,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        IconButton(
                            onClick = { showStickersTray = !showStickersTray },
                            modifier = Modifier.testTag("dm_stickers_toggle")
                        ) {
                            Icon(
                                Icons.Default.EmojiEmotions,
                                contentDescription = "ملصقات وردود سريعة",
                                tint = if (showStickersTray) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier.testTag("dm_photo_picker")
                        ) {
                            Icon(Icons.Default.Image, contentDescription = "إرسال صورة")
                        }
                        IconButton(
                            onClick = { openDocLauncher.launch(arrayOf("application/pdf", "image/*", "*/*")) }
                        ) {
                            Icon(Icons.Default.AttachFile, contentDescription = "إرسال ملف")
                        }
                        IconButton(
                            onClick = {
                                if (isRecordingVoice) {
                                    onStopAndSendVoiceNote()
                                } else {
                                    val hasMic = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.RECORD_AUDIO
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (hasMic) onStartVoiceNote()
                                    else micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            }
                        ) {
                            Icon(
                                imageVector = if (isRecordingVoice) Icons.Default.Stop else Icons.Default.Mic,
                                contentDescription = "رسالة صوتية",
                                tint = if (isRecordingVoice) LiveRed else MaterialTheme.colorScheme.primary
                            )
                        }
                        OutlinedTextField(
                            value = draft,
                            onValueChange = { draft = it },
                            placeholder = { Text("اكتب رسالة...") },
                            singleLine = true,
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("dm_input_field")
                        )
                        IconButton(
                            onClick = {
                                if (draft.isNotBlank()) {
                                    onSendText(draft, replyingTo)
                                    draft = ""
                                    replyingTo = null
                                }
                            },
                            enabled = draft.isNotBlank(),
                            modifier = Modifier.testTag("dm_send_button")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.Send,
                                contentDescription = "إرسال",
                                tint = if (draft.isNotBlank()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                            )
                        }
                    }
                }
            }
        }
    }

    // Edit own message dialog
    val editTarget = editingMessage
    if (editTarget != null) {
        AlertDialog(
            onDismissRequest = { editingMessage = null },
            title = { Text("تعديل الرسالة", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = editDraft,
                    onValueChange = { editDraft = it },
                    label = { Text("نص الرسالة الجديد") },
                    minLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dm_edit_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (editDraft.isNotBlank()) {
                            onEditMessage(editTarget, editDraft)
                            editingMessage = null
                        }
                    },
                    enabled = editDraft.isNotBlank()
                ) {
                    Text("حفظ التعديل")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingMessage = null }) { Text("إلغاء") }
            }
        )
    }

    // Block peer confirmation
    if (showBlockConfirm) {
        AlertDialog(
            onDismissRequest = { showBlockConfirm = false },
            icon = { Icon(Icons.Default.Block, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            title = { Text("حظر ${peer.fullName}؟", fontWeight = FontWeight.Bold) },
            text = {
                Text("لن يظهر هذا المستخدم أو محادثاته في قائمتك بعد الحظر. يمكنك إلغاء الحظر في أي وقت من «حسابي ← المحظورون».")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showBlockConfirm = false
                        onBlockPeer("حظر من المحادثة الخاصة")
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("تأكيد الحظر")
                }
            },
            dismissButton = {
                TextButton(onClick = { showBlockConfirm = false }) { Text("إلغاء") }
            }
        )
    }

    // Report peer dialog
    if (showReportPeerDialog) {
        ReportContentDialog(
            targetTitle = "حساب ${peer.fullName}",
            onDismiss = { showReportPeerDialog = false },
            onSubmit = { reason ->
                showReportPeerDialog = false
                onReportPeer(reason)
            }
        )
    }

    // Report individual message dialog
    val repMsg = reportingMessage
    if (repMsg != null) {
        ReportContentDialog(
            targetTitle = "رسالة من ${repMsg.senderName}",
            onDismiss = { reportingMessage = null },
            onSubmit = { reason ->
                reportingMessage = null
                onReportMessage(repMsg, reason)
            }
        )
    }

    // Disappearing Messages Timer Picker Dialog
    if (showDisappearingDialog) {
        val options = listOf(
            0L to "إيقاف (تبقى الرسائل محفوظة)",
            60_000L to "دقيقة واحدة",
            3_600_000L to "ساعة واحدة",
            86_400_000L to "24 ساعة",
            604_800_000L to "7 أيام"
        )
        AlertDialog(
            onDismissRequest = { showDisappearingDialog = false },
            icon = { Icon(Icons.Default.Timer, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text("الرسائل ذاتية الاختفاء", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "اختر مدة بقاء الرسائل الجديدة قبل حذفها تلقائياً للحفاظ على خصوصية المحادثة:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    options.forEach { (millis, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    onSetDisappearingTimer(millis)
                                    showDisappearingDialog = false
                                }
                                .padding(horizontal = 6.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            RadioButton(
                                selected = disappearingDuration == millis,
                                onClick = {
                                    onSetDisappearingTimer(millis)
                                    showDisappearingDialog = false
                                }
                            )
                            Text(text = label, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showDisappearingDialog = false }) { Text("إغلاق") }
            }
        )
    }

    // Chat Folder Picker Dialog
    if (showFolderDialog) {
        val currentFolder = threadSetting?.folderTag ?: "عام"
        val folders = listOf("عام", "الأصدقاء", "العمل")
        AlertDialog(
            onDismissRequest = { showFolderDialog = false },
            icon = { Icon(Icons.Default.Folder, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text("اختيار مجلد المحادثة", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    folders.forEach { folder ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    onSetFolder(folder)
                                    showFolderDialog = false
                                }
                                .padding(horizontal = 6.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            RadioButton(
                                selected = currentFolder == folder,
                                onClick = {
                                    onSetFolder(folder)
                                    showFolderDialog = false
                                }
                            )
                            Text(text = folder, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showFolderDialog = false }) { Text("إغلاق") }
            }
        )
    }

    val fwdMsg = forwardingMessage
    if (fwdMsg != null) {
        ForwardMessageDialog(
            previewText = fwdMsg.content.ifBlank { fwdMsg.attachedFileName ?: "مرفق" },
            recipients = forwardRecipients.filter { it.id != peer.id },
            onForwardToUser = { recipient -> onForwardMessageToPeer(fwdMsg, recipient) },
            onForwardToSaved = { onForwardMessageToSaved(fwdMsg) },
            onDismiss = { forwardingMessage = null }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
private fun DirectMessageBubble(
    msg: DirectMessageEntity,
    isMine: Boolean,
    attachedFile: LibraryFileEntity?,
    isVoicePlaying: Boolean,
    onToggleVoicePlay: () -> Unit,
    onOpenFile: (Long) -> Unit,
    onJoinCall: (String, Boolean) -> Unit,
    onCopyCallCode: (String) -> Unit,
    onReply: () -> Unit,
    onForward: () -> Unit,
    onReact: (String) -> Unit,
    onEdit: () -> Unit,
    onCopyText: (String) -> Unit,
    onReport: () -> Unit,
    onDelete: () -> Unit
) {
    var showContextMenu by remember { mutableStateOf(false) }
    val alignment = if (isMine) Alignment.CenterStart else Alignment.CenterEnd
    val containerColor = if (isMine) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
    val contentColor = if (isMine) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
    val bubbleShape = RoundedCornerShape(
        topStart = 20.dp,
        topEnd = 20.dp,
        bottomStart = if (isMine) 6.dp else 20.dp,
        bottomEnd = if (isMine) 20.dp else 6.dp
    )

    val parsedReactions = remember(msg.reactionsSummary) {
        val map = LinkedHashMap<String, Int>()
        if (msg.reactionsSummary.isNotBlank()) {
            msg.reactionsSummary.split("|").forEach { item ->
                val parts = item.split(":")
                if (parts.size == 2) {
                    val count = parts[1].toIntOrNull() ?: 0
                    if (count > 0) map[parts[0]] = count
                }
            }
        }
        map
    }

    val isImageAttachment = attachedFile != null && (
        attachedFile.mimeType.startsWith("image/", ignoreCase = true) ||
            attachedFile.fileType == "صورة"
        )

    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = alignment
    ) {
        Box {
            Surface(
                color = containerColor,
                contentColor = contentColor,
                shape = bubbleShape,
                tonalElevation = if (isMine) 0.dp else 1.dp,
                border = if (isMine) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                modifier = Modifier
                    .widthIn(min = 120.dp, max = 320.dp)
                    .clip(bubbleShape)
                    .combinedClickable(
                        onClick = { showContextMenu = true },
                        onLongClick = { showContextMenu = true }
                    )
                    .testTag("dm_bubble_${msg.id}")
            ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Quoted Reply Banner inside bubble
                if (!msg.replyToSnippet.isNullOrBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .height(26.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(MaterialTheme.colorScheme.primary)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = msg.replyToSenderName ?: "رسالة سابقة",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = msg.replyToSnippet,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = contentColor.copy(alpha = 0.8f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // Inline Photo Preview
                if (msg.messageType == "file" && isImageAttachment && attachedFile != null) {
                    AsyncImage(
                        model = File(attachedFile.localPath),
                        contentDescription = attachedFile.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 120.dp, max = 220.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onOpenFile(attachedFile.id) }
                    )
                }

                if (msg.content.isNotBlank()) {
                    Text(text = msg.content, style = MaterialTheme.typography.bodyMedium)
                }

                // Voice Note Attachment
                if (msg.messageType == "voice" && !msg.voiceNotePath.isNullOrBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IconButton(onClick = onToggleVoicePlay) {
                                Icon(
                                    imageVector = if (isVoicePlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                                    contentDescription = if (isVoicePlaying) "إيقاف" else "تشغيل",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            Icon(Icons.Default.GraphicEq, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(
                                text = "%02d:%02d".format(msg.voiceDurationSec / 60, msg.voiceDurationSec % 60),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Non-image File Attachment
                if (msg.messageType == "file" && msg.attachedFileId != null && !isImageAttachment) {
                    OutlinedButton(onClick = { onOpenFile(msg.attachedFileId) }) {
                        Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(msg.attachedFileName ?: "فتح الملف", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                // Direct Audio / Video Call Card
                if (msg.messageType == "call" && !msg.callRoomCode.isNullOrBlank()) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(onClick = { onJoinCall(msg.callRoomCode, msg.isVideoCall) }) {
                            Icon(
                                imageVector = if (msg.isVideoCall) Icons.Default.Videocam else Icons.Default.Call,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (msg.isVideoCall) "انضمام للفيديو" else "انضمام للصوت")
                        }
                        IconButton(onClick = { onCopyCallCode(msg.callRoomCode) }) {
                            Icon(Icons.Default.ContentCopy, contentDescription = "نسخ رمز الاتصال")
                        }
                    }
                }

                // Reactions pills row
                if (parsedReactions.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        parsedReactions.forEach { (emoji, count) ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onReact(emoji) }
                            ) {
                                Text(
                                    text = "$emoji $count",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }

                // Clean, uncluttered footer: Timestamp + Edited/Disappearing + Read Status
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = formatArabicDateTime(msg.createdAtMillis) +
                            (if (msg.isEdited) " • معدّلة" else "") +
                            (if (msg.expiresAtMillis > 0L) " • ⏳" else ""),
                        style = MaterialTheme.typography.labelSmall,
                        color = contentColor.copy(alpha = 0.68f)
                    )
                    if (isMine) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = if (msg.isRead) Icons.Default.DoneAll else Icons.Default.Done,
                            contentDescription = if (msg.isRead) "مقروءة" else "مرسلة",
                            tint = if (msg.isRead) MaterialTheme.colorScheme.primary else contentColor.copy(alpha = 0.6f),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
            }

            // Modern Context Menu on Tap / Long-Press (Quick Reactions + Actions)
            DropdownMenu(
                expanded = showContextMenu,
                onDismissRequest = { showContextMenu = false }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    DirectQuickReactions.forEach { emoji ->
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .clickable {
                                    showContextMenu = false
                                    onReact(emoji)
                                }
                        ) {
                            Text(
                                text = emoji,
                                fontSize = 18.sp,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                    }
                }
                DropdownMenuItem(
                    text = { Text("رد على الرسالة") },
                    leadingIcon = { Icon(Icons.AutoMirrored.Filled.Reply, contentDescription = null) },
                    onClick = {
                        showContextMenu = false
                        onReply()
                    }
                )
                DropdownMenuItem(
                    text = { Text("إعادة توجيه") },
                    leadingIcon = { Icon(Icons.AutoMirrored.Filled.Forward, contentDescription = null) },
                    onClick = {
                        showContextMenu = false
                        onForward()
                    },
                    modifier = Modifier.testTag("dm_forward_btn_${msg.id}")
                )
                if (msg.content.isNotBlank()) {
                    DropdownMenuItem(
                        text = { Text("نسخ النص") },
                        leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null) },
                        onClick = {
                            showContextMenu = false
                            onCopyText(msg.content)
                        }
                    )
                }
                if (isMine && msg.messageType == "text") {
                    DropdownMenuItem(
                        text = { Text("تعديل الرسالة") },
                        leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                        onClick = {
                            showContextMenu = false
                            onEdit()
                        }
                    )
                }
                if (isMine) {
                    DropdownMenuItem(
                        text = { Text("حذف الرسالة", color = MaterialTheme.colorScheme.error) },
                        leadingIcon = {
                            Icon(
                                Icons.Default.DeleteOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error
                            )
                        },
                        onClick = {
                            showContextMenu = false
                            onDelete()
                        }
                    )
                } else {
                    DropdownMenuItem(
                        text = { Text("الإبلاغ عن الرسالة") },
                        leadingIcon = { Icon(Icons.Default.Flag, contentDescription = null) },
                        onClick = {
                            showContextMenu = false
                            onReport()
                        }
                    )
                }
            }
        }
    }
}
