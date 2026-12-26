package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.local.DirectMessageEntity
import com.example.data.local.LibraryFileEntity
import com.example.data.local.UserEntity
import com.example.ui.components.SlideAndBookStageViewer
import com.example.ui.components.UserAvatarBadge
import com.example.ui.components.copyTextToClipboard
import com.example.ui.components.formatArabicDateTime
import com.example.ui.theme.LiveRed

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
    onSendText: (String) -> Unit,
    onSendFileUri: (Uri) -> Unit,
    onStartVoiceNote: () -> Boolean,
    onStopAndSendVoiceNote: () -> Unit,
    onTogglePlayVoice: (DirectMessageEntity) -> Unit,
    onDeleteMessage: (DirectMessageEntity) -> Unit,
    onMessage: (String) -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    var draft by remember { mutableStateOf("") }
    var viewingFile by remember { mutableStateOf<LibraryFileEntity?>(null) }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    val openDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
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
                            Text(
                                text = "${if (peer.username.isNotBlank()) "@${peer.username} • " else ""}${peer.role}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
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
            // Messages List
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (messages.isEmpty()) {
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
                                    text = "يمكنك إرسال رسائل نصية، رسائل صوتية، كتب وملفات PDF، أو بدء اتصال صوتي وفيديو فوري.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(messages, key = { it.id }) { msg ->
                        val isMine = msg.senderId == currentUser?.id
                        DirectMessageBubble(
                            msg = msg,
                            isMine = isMine,
                            isVoicePlaying = playingVoiceMsgId == msg.id,
                            onToggleVoicePlay = { onTogglePlayVoice(msg) },
                            onOpenFile = { fid -> libraryFiles.firstOrNull { it.id == fid }?.let { viewingFile = it } },
                            onJoinCall = { code, isVid -> onJoinCallRoom(code, isVid) },
                            onCopyCallCode = { code ->
                                copyTextToClipboard(context, "رمز الاتصال", code)
                                onMessage("تم نسخ رمز الاتصال: $code")
                            },
                            onDelete = { onDeleteMessage(msg) }
                        )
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

            // Bottom Composer Bar
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 3.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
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
                        placeholder = { Text("اكتب رسالة خاصة...") },
                        singleLine = true,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dm_input_field")
                    )
                    IconButton(
                        onClick = {
                            if (draft.isNotBlank()) {
                                onSendText(draft)
                                draft = ""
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

@Composable
private fun DirectMessageBubble(
    msg: DirectMessageEntity,
    isMine: Boolean,
    isVoicePlaying: Boolean,
    onToggleVoicePlay: () -> Unit,
    onOpenFile: (Long) -> Unit,
    onJoinCall: (String, Boolean) -> Unit,
    onCopyCallCode: (String) -> Unit,
    onDelete: () -> Unit
) {
    val alignment = if (isMine) Alignment.CenterStart else Alignment.CenterEnd
    val containerColor = if (isMine) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
    val contentColor = if (isMine) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface

    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = alignment
    ) {
        Surface(
            color = containerColor,
            contentColor = contentColor,
            shape = RoundedCornerShape(18.dp),
            border = if (isMine) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.widthIn(max = 320.dp)
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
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

                // File Attachment
                if (msg.messageType == "file" && msg.attachedFileId != null) {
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

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = formatArabicDateTime(msg.createdAtMillis),
                            style = MaterialTheme.typography.labelSmall,
                            color = contentColor.copy(alpha = 0.7f)
                        )
                        if (isMine) {
                            Icon(
                                imageVector = if (msg.isRead) Icons.Default.DoneAll else Icons.Default.Done,
                                contentDescription = if (msg.isRead) "مقروءة" else "مرسلة",
                                tint = if (msg.isRead) MaterialTheme.colorScheme.primary else contentColor.copy(alpha = 0.6f),
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                    if (isMine) {
                        IconButton(onClick = onDelete) {
                            Icon(
                                Icons.Default.DeleteOutline,
                                contentDescription = "حذف الرسالة",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
