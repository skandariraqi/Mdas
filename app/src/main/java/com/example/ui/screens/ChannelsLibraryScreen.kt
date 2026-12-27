package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ChannelEntity
import com.example.data.local.ChannelPostEntity
import com.example.data.local.LibraryFileEntity
import com.example.data.local.PostCommentEntity
import com.example.data.local.RecordingEntity
import com.example.data.local.SavedMessageEntity
import com.example.data.local.UserEntity
import com.example.ui.components.SlideAndBookStageViewer

@Composable
fun ChannelsLibraryScreen(
    currentUser: UserEntity?,
    channels: List<ChannelEntity>,
    selectedChannelId: Long,
    channelPosts: List<ChannelPostEntity>,
    postComments: List<PostCommentEntity> = emptyList(),
    libraryFiles: List<LibraryFileEntity>,
    recordings: List<RecordingEntity>,
    savedMessages: List<SavedMessageEntity>,
    playingRecordingId: Long?,
    playingVoicePostId: Long?,
    isRecordingVoiceNote: Boolean,
    voiceNoteElapsedSec: Long,
    slowModeCooldownSec: Int,
    onSelectChannel: (Long) -> Unit,
    onCreateChannel: (name: String, desc: String, category: String, isPrivate: Boolean, isBroadcastOnly: Boolean, slowModeSeconds: Int, folderTag: String) -> Unit,
    onAddChannelPost: (content: String, isSilent: Boolean, isPinned: Boolean) -> Unit,
    onAddPostComment: (ChannelPostEntity, String) -> Unit = { _, _ -> },
    onDeletePostComment: (Long) -> Unit = {},
    onStartVoiceNote: () -> Boolean,
    onStopAndPublishVoiceNote: (isSilent: Boolean) -> Unit,
    onTogglePlayVoicePost: (ChannelPostEntity) -> Unit,
    onTogglePinPost: (ChannelPostEntity) -> Unit,
    onReactPost: (ChannelPostEntity, String) -> Unit,
    onDeletePost: (ChannelPostEntity) -> Unit,
    onBookmarkPost: (ChannelPostEntity, String) -> Unit,
    onAddSavedNote: (title: String, content: String) -> Unit,
    onDeleteSavedMessage: (Long) -> Unit,
    onStartMeetingInChannel: (ChannelEntity) -> Unit,
    onJoinRoomCode: (String) -> Unit,
    onImportFileUri: (uri: Uri, channelId: Long, shareInChannel: Boolean) -> Unit,
    onCreatePdfSlideDeck: (title: String, slides: List<Pair<String, String>>, channelId: Long) -> Unit,
    onPresentFileInMeeting: (LibraryFileEntity) -> Unit,
    onDeleteLibraryFile: (LibraryFileEntity) -> Unit,
    onTogglePlayRecording: (RecordingEntity) -> Unit,
    onDeleteRecording: (RecordingEntity) -> Unit,
    onReportPost: (ChannelPostEntity, String) -> Unit = { _, _ -> },
    forwardRecipients: List<UserEntity> = emptyList(),
    onForwardPostToPeer: (ChannelPostEntity, String, UserEntity) -> Unit = { _, _, _ -> },
    requestedHubTab: Int = 0,
    openChannelRoomId: Long? = null,
    onHubTabChanged: (Int) -> Unit = {},
    onConsumeOpenChannelRoom: () -> Unit = {},
    onMessage: (String) -> Unit
) {
    // 0 = القنوات والمجموعات, 1 = المكتبة, 2 = التسجيلات, 3 = المحفوظات
    var selectedHubTab by remember { mutableIntStateOf(requestedHubTab) }
    var selectedFolder by remember { mutableStateOf("الكل") }
    var channelTypeFilter by remember { mutableStateOf("الكل") } // الكل | القنوات | المجموعات
    var isViewingChannelRoom by remember { mutableStateOf(false) }
    var showCreateChannelDialog by remember { mutableStateOf(false) }
    var showCreateSlidesDialog by remember { mutableStateOf(false) }
    var viewingFile by remember { mutableStateOf<LibraryFileEntity?>(null) }

    LaunchedEffect(requestedHubTab) {
        if (selectedHubTab != requestedHubTab) {
            selectedHubTab = requestedHubTab
            if (requestedHubTab != 0) isViewingChannelRoom = false
        }
    }

    LaunchedEffect(openChannelRoomId) {
        if (openChannelRoomId != null) {
            selectedHubTab = 0
            isViewingChannelRoom = true
            onConsumeOpenChannelRoom()
        }
    }

    val folders = remember(channels) {
        val dynamic = channels.map { it.folderTag.ifBlank { it.category } }.distinct()
        listOf("الكل") + dynamic
    }
    val filteredChannels = remember(channels, selectedFolder, channelTypeFilter) {
        channels.filter { ch ->
            val matchesFolder = selectedFolder == "الكل" || ch.folderTag == selectedFolder || ch.category == selectedFolder
            val matchesType = when (channelTypeFilter) {
                "القنوات" -> ch.isBroadcastOnly
                "المجموعات" -> !ch.isBroadcastOnly
                else -> true
            }
            matchesFolder && matchesType
        }
    }
    val activeChannel = channels.firstOrNull { it.id == selectedChannelId }
        ?: filteredChannels.firstOrNull()
        ?: channels.firstOrNull()

    val openDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onImportFileUri(uri, activeChannel?.id ?: 0L, isViewingChannelRoom)
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onImportFileUri(uri, activeChannel?.id ?: 0L, isViewingChannelRoom)
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onStartVoiceNote()
        } else {
            onMessage("يتطلب تسجيل الرسائل الصوتية إذن الميكروفون")
        }
    }

    val readerFile = viewingFile
    if (readerFile != null) {
        BackHandler { viewingFile = null }
        SlideAndBookStageViewer(
            file = readerFile,
            isLivePresentation = false,
            onClose = { viewingFile = null },
            modifier = Modifier.fillMaxSize()
        )
        return
    }

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val isSplitLayout = maxWidth >= 840.dp

        if (!isSplitLayout && isViewingChannelRoom && activeChannel != null) {
            // Level 2 (Phone): Full, Focused, Clutter-Free Channel Chat Room
            ChannelRoomView(
                channel = activeChannel,
                currentUser = currentUser,
                posts = channelPosts,
                postComments = postComments,
                libraryFiles = libraryFiles,
                playingVoicePostId = playingVoicePostId,
                isRecordingVoiceNote = isRecordingVoiceNote,
                voiceNoteElapsedSec = voiceNoteElapsedSec,
                slowModeCooldownSec = slowModeCooldownSec,
                showBackButton = true,
                onBack = { isViewingChannelRoom = false },
                onStartMeetingInChannel = onStartMeetingInChannel,
                onAddChannelPost = onAddChannelPost,
                onAddPostComment = onAddPostComment,
                onDeletePostComment = onDeletePostComment,
                onRequestPickFile = {
                    openDocumentLauncher.launch(arrayOf("application/pdf", "image/*", "*/*"))
                },
                onRequestPickPhoto = {
                    photoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onOpenCreateSlides = { showCreateSlidesDialog = true },
                onRequestMicPermission = {
                    micPermissionLauncher.launch(android.Manifest.permission.RECORD_AUDIO)
                },
                onStartVoiceNote = onStartVoiceNote,
                onStopAndPublishVoiceNote = onStopAndPublishVoiceNote,
                onTogglePlayVoicePost = onTogglePlayVoicePost,
                onTogglePinPost = onTogglePinPost,
                onReactPost = onReactPost,
                onDeletePost = onDeletePost,
                onBookmarkPost = onBookmarkPost,
                onReportPost = onReportPost,
                forwardRecipients = forwardRecipients,
                onForwardPostToPeer = onForwardPostToPeer,
                onJoinRoomCode = onJoinRoomCode,
                onOpenAttachedFile = { file -> viewingFile = file },
                onMessage = onMessage
            )
        } else {
            // Level 1 (Phone) or Split List-Detail (Tablet)
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 1120.dp)
            ) {
                Column(
                    modifier = if (isSplitLayout && selectedHubTab == 0) {
                        Modifier
                            .width(340.dp)
                            .fillMaxHeight()
                    } else {
                        Modifier.fillMaxSize()
                    }
                ) {
                    // Clean Minimal Top Header (Title + Single "+" Action)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 18.dp, end = 12.dp, top = 12.dp, bottom = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "القنوات والمجموعات",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "قنوات البث، مجموعات النقاش، والمكتبة",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        FilledTonalIconButton(
                            onClick = { showCreateChannelDialog = true },
                            modifier = Modifier.testTag("add_channel_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "إنشاء قناة جديدة"
                            )
                        }
                    }

                    // Clean Borderless Pill Segmented Switcher (Single Row, Calm & Minimal)
                    val hubTabs = listOf(
                        0 to "القنوات",
                        1 to "المكتبة (${libraryFiles.size})",
                        2 to "التسجيلات (${recordings.size})",
                        3 to "المحفوظات (${savedMessages.size})"
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(hubTabs, key = { it.first }) { (index, label) ->
                            val selected = selectedHubTab == index
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                },
                                modifier = Modifier
                                    .clip(RoundedCornerShape(20.dp))
                                    .clickable {
                                        selectedHubTab = index
                                        onHubTabChanged(index)
                                    }
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

                    when (selectedHubTab) {
                        0 -> {
                            LazyColumn(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                contentPadding = PaddingValues(vertical = 8.dp)
                            ) {
                                // Broadcast Channels vs Interactive Groups Filter
                                item {
                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        items(listOf("الكل", "القنوات", "المجموعات")) { typeLabel ->
                                            val isSelected = channelTypeFilter == typeLabel
                                            Surface(
                                                shape = RoundedCornerShape(14.dp),
                                                color = if (isSelected) {
                                                    MaterialTheme.colorScheme.primaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.surfaceContainerLow
                                                },
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .clickable { channelTypeFilter = typeLabel }
                                                    .testTag("channel_type_filter_$typeLabel")
                                            ) {
                                                Text(
                                                    text = typeLabel,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (isSelected) {
                                                        MaterialTheme.colorScheme.onPrimaryContainer
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurfaceVariant
                                                    },
                                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                // Subtle Folder Filter Strip (only if multiple folders exist)
                                if (folders.size > 2) {
                                    item {
                                        LazyRow(
                                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            items(folders) { folder ->
                                                val isChosen = selectedFolder == folder
                                                Surface(
                                                    shape = RoundedCornerShape(12.dp),
                                                    color = if (isChosen) {
                                                        MaterialTheme.colorScheme.secondaryContainer
                                                    } else {
                                                        MaterialTheme.colorScheme.surface
                                                    },
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .clickable { selectedFolder = folder }
                                                ) {
                                                    Text(
                                                        text = folder,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = if (isChosen) FontWeight.Bold else FontWeight.Normal,
                                                        color = if (isChosen) {
                                                            MaterialTheme.colorScheme.onSecondaryContainer
                                                        } else {
                                                            MaterialTheme.colorScheme.onSurfaceVariant
                                                        },
                                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                if (filteredChannels.isEmpty()) {
                                    item {
                                        CleanHubEmptyState(
                                            icon = Icons.Default.Forum,
                                            title = "لا توجد قنوات في هذا التصنيف",
                                            subtitle = "اضغط على زر (+) في الأعلى لإنشاء قناة جديدة للتدريب أو الفريق."
                                        )
                                    }
                                } else {
                                    items(filteredChannels, key = { it.id }) { channel ->
                                        val isSelectedInSplit = isSplitLayout && channel.id == activeChannel?.id
                                        ChannelDirectoryRow(
                                            channel = channel,
                                            isSelected = isSelectedInSplit,
                                            onClick = {
                                                onSelectChannel(channel.id)
                                                isViewingChannelRoom = true
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        1 -> {
                            Box(modifier = Modifier.weight(1f)) {
                                LearningLibraryTab(
                                    libraryFiles = libraryFiles,
                                    onUploadFileClick = {
                                        openDocumentLauncher.launch(arrayOf("application/pdf", "image/*", "*/*"))
                                    },
                                    onCreateSlidesClick = { showCreateSlidesDialog = true },
                                    onOpenViewer = { file -> viewingFile = file },
                                    onPresentLive = onPresentFileInMeeting,
                                    onDeleteLibraryFile = onDeleteLibraryFile
                                )
                            }
                        }

                        2 -> {
                            Box(modifier = Modifier.weight(1f)) {
                                MeetingRecordingsTab(
                                    recordings = recordings,
                                    playingRecordingId = playingRecordingId,
                                    onTogglePlayRecording = onTogglePlayRecording,
                                    onDeleteRecording = onDeleteRecording
                                )
                            }
                        }

                        3 -> {
                            Box(modifier = Modifier.weight(1f)) {
                                SavedBookmarksTab(
                                    savedMessages = savedMessages,
                                    libraryFiles = libraryFiles,
                                    onAddSavedNote = onAddSavedNote,
                                    onDeleteSavedMessage = onDeleteSavedMessage,
                                    onJoinRoomCode = onJoinRoomCode,
                                    onOpenFile = { file -> viewingFile = file }
                                )
                            }
                        }
                    }
                }

                // Tablet Split Pane: Active Channel Room side-by-side
                if (isSplitLayout && selectedHubTab == 0 && activeChannel != null) {
                    VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    Box(modifier = Modifier.weight(1f)) {
                        ChannelRoomView(
                            channel = activeChannel,
                            currentUser = currentUser,
                            posts = channelPosts,
                            postComments = postComments,
                            libraryFiles = libraryFiles,
                            playingVoicePostId = playingVoicePostId,
                            isRecordingVoiceNote = isRecordingVoiceNote,
                            voiceNoteElapsedSec = voiceNoteElapsedSec,
                            slowModeCooldownSec = slowModeCooldownSec,
                            showBackButton = false,
                            onBack = {},
                            onStartMeetingInChannel = onStartMeetingInChannel,
                            onAddChannelPost = onAddChannelPost,
                            onAddPostComment = onAddPostComment,
                            onDeletePostComment = onDeletePostComment,
                            onRequestPickFile = {
                                openDocumentLauncher.launch(arrayOf("application/pdf", "image/*", "*/*"))
                            },
                            onRequestPickPhoto = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onOpenCreateSlides = { showCreateSlidesDialog = true },
                            onRequestMicPermission = {
                                micPermissionLauncher.launch(android.Manifest.permission.RECORD_AUDIO)
                            },
                            onStartVoiceNote = onStartVoiceNote,
                            onStopAndPublishVoiceNote = onStopAndPublishVoiceNote,
                            onTogglePlayVoicePost = onTogglePlayVoicePost,
                            onTogglePinPost = onTogglePinPost,
                            onReactPost = onReactPost,
                            onDeletePost = onDeletePost,
                            onBookmarkPost = onBookmarkPost,
                            onReportPost = onReportPost,
                            forwardRecipients = forwardRecipients,
                            onForwardPostToPeer = onForwardPostToPeer,
                            onJoinRoomCode = onJoinRoomCode,
                            onOpenAttachedFile = { file -> viewingFile = file },
                            onMessage = onMessage
                        )
                    }
                }
            }
        }
    }

    if (showCreateChannelDialog) {
        CreateChannelDialog(
            onDismiss = { showCreateChannelDialog = false },
            onConfirm = { name, desc, cat, isPriv, isBroadcast, slowSec, folder ->
                showCreateChannelDialog = false
                onCreateChannel(name, desc, cat, isPriv, isBroadcast, slowSec, folder)
            }
        )
    }

    if (showCreateSlidesDialog) {
        CreatePdfSlidesDialog(
            onDismiss = { showCreateSlidesDialog = false },
            onConfirm = { title, slides ->
                showCreateSlidesDialog = false
                onCreatePdfSlideDeck(title, slides, activeChannel?.id ?: 0L)
            }
        )
    }
}

@Composable
private fun ChannelDirectoryRow(
    channel: ChannelEntity,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val avatarBg = when {
        channel.isBroadcastOnly -> MaterialTheme.colorScheme.secondaryContainer
        channel.isPrivate -> MaterialTheme.colorScheme.tertiaryContainer
        else -> MaterialTheme.colorScheme.primaryContainer
    }
    val avatarTint = when {
        channel.isBroadcastOnly -> MaterialTheme.colorScheme.onSecondaryContainer
        channel.isPrivate -> MaterialTheme.colorScheme.onTertiaryContainer
        else -> MaterialTheme.colorScheme.onPrimaryContainer
    }

    Surface(
        color = if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("channel_row_${channel.id}")
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(avatarBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = when {
                            channel.isBroadcastOnly -> Icons.Default.Campaign
                            channel.isPrivate -> Icons.Default.Lock
                            else -> Icons.Default.Tag
                        },
                        contentDescription = null,
                        tint = avatarTint,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = channel.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (channel.isBroadcastOnly) {
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "بث",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        if (channel.slowModeSeconds > 0) {
                            Icon(
                                imageVector = Icons.Default.Speed,
                                contentDescription = "الوضع البطيء",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }

                    Text(
                        text = channel.description.ifBlank { "اضغط لفتح القناة والمشاركة مع الأعضاء" },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = "فتح القناة",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.size(20.dp)
                )
            }
            HorizontalDivider(
                modifier = Modifier.padding(start = 78.dp, end = 16.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
            )
        }
    }
}
