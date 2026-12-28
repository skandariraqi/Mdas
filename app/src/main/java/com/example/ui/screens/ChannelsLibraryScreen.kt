package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Podcasts
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.AttendanceReportEntity
import com.example.data.local.ChannelEntity
import com.example.data.local.ChannelPostEntity
import com.example.data.local.LibraryFileEntity
import com.example.data.local.MeetingEntity
import com.example.data.local.PostCommentEntity
import com.example.data.local.RecordingEntity
import com.example.data.local.SavedMessageEntity
import com.example.data.local.UserEntity
import com.example.ui.components.SlideAndBookStageViewer
import com.example.ui.theme.LiveRed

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
    attendanceReports: List<AttendanceReportEntity> = emptyList(),
    liveMeetings: List<MeetingEntity> = emptyList(),
    playingRecordingId: Long?,
    playingVoicePostId: Long?,
    isRecordingVoiceNote: Boolean,
    voiceNoteElapsedSec: Long,
    slowModeCooldownSec: Int,
    onSelectChannel: (Long) -> Unit,
    onCreateChannel: (name: String, desc: String, category: String, isPrivate: Boolean, isBroadcastOnly: Boolean, slowModeSeconds: Int, folderTag: String, handle: String, spaceType: String) -> Unit,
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
    onJoinMeeting: (MeetingEntity) -> Unit = {},
    onJoinRoomCode: (String) -> Unit,
    onImportFileUri: (uri: Uri, channelId: Long, shareInChannel: Boolean) -> Unit,
    onCreatePdfSlideDeck: (title: String, slides: List<Pair<String, String>>, channelId: Long) -> Unit,
    onPresentFileInMeeting: (LibraryFileEntity) -> Unit,
    onDeleteLibraryFile: (LibraryFileEntity) -> Unit,
    onTogglePlayRecording: (RecordingEntity) -> Unit,
    onDeleteRecording: (RecordingEntity) -> Unit,
    onDeleteAttendanceReport: (Long) -> Unit = {},
    onReportPost: (ChannelPostEntity, String) -> Unit = { _, _ -> },
    forwardRecipients: List<UserEntity> = emptyList(),
    onForwardPostToPeer: (ChannelPostEntity, String, UserEntity) -> Unit = { _, _, _ -> },
    requestedHubTab: Int = 0,
    openChannelRoomId: Long? = null,
    onHubTabChanged: (Int) -> Unit = {},
    onConsumeOpenChannelRoom: () -> Unit = {},
    onMessage: (String) -> Unit
) {
    // 0 = القنوات والمساحات, 1 = المكتبة, 3 = المحفوظات (accessed cleanly from top icons — zero stacked chip clutter!)
    var selectedHubTab by remember { mutableIntStateOf(requestedHubTab) }
    var searchQuery by remember { mutableStateOf("") }
    // Single Unified Filter Row: الكل | قنوات التدريس | مجموعات النقاش | العامة
    var selectedSpaceFilter by remember { mutableStateOf("الكل") }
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

    val spaceFilterOptions = listOf("الكل", "قنوات التدريس", "مجموعات النقاش", "العامة")

    val filteredChannels = remember(channels, selectedSpaceFilter, searchQuery) {
        channels.filter { ch ->
            val resolvedType = ch.spaceType.ifBlank {
                when {
                    ch.isBroadcastOnly || ch.category == "تدريب" || ch.category == "بث" -> "قناة تدريس"
                    ch.category == "فريق" || !ch.isBroadcastOnly -> "مجموعة نقاش"
                    else -> "عامة"
                }
            }
            val matchesFilter = when (selectedSpaceFilter) {
                "قنوات التدريس" -> resolvedType == "قناة تدريس" || ch.isBroadcastOnly || ch.category == "تدريب"
                "مجموعات النقاش" -> resolvedType == "مجموعة نقاش" || (!ch.isBroadcastOnly && !ch.isPrivate && ch.category != "عام")
                "العامة" -> resolvedType == "عامة" || (!ch.isPrivate && ch.category == "عام")
                else -> true
            }
            val matchesQuery = searchQuery.isBlank() ||
                ch.name.contains(searchQuery, ignoreCase = true) ||
                ch.description.contains(searchQuery, ignoreCase = true) ||
                ch.handle.contains(searchQuery.removePrefix("@"), ignoreCase = true)
            matchesFilter && matchesQuery
        }
    }

    val activeChannel = channels.firstOrNull { it.id == selectedChannelId }
        ?: filteredChannels.firstOrNull()
        ?: channels.firstOrNull()

    val activeLiveBroadcast = remember(liveMeetings) {
        liveMeetings.firstOrNull { it.status == "مباشر" }
    }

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
            ChannelRoomView(
                channel = activeChannel,
                currentUser = currentUser,
                posts = channelPosts,
                postComments = postComments,
                libraryFiles = libraryFiles,
                attendanceReports = attendanceReports.filter { it.channelId == activeChannel.id },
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
                onDeleteAttendanceReport = onDeleteAttendanceReport,
                forwardRecipients = forwardRecipients,
                onForwardPostToPeer = onForwardPostToPeer,
                onJoinRoomCode = onJoinRoomCode,
                onOpenAttachedFile = { file -> viewingFile = file },
                onMessage = onMessage
            )
        } else {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 1120.dp)
            ) {
                Column(
                    modifier = if (isSplitLayout && selectedHubTab == 0) {
                        Modifier
                            .width(360.dp)
                            .fillMaxHeight()
                    } else {
                        Modifier.fillMaxSize()
                    }
                ) {
                    // Clean Minimal Top Header with Utility Icons (Library, Saved, Create) — ZERO multi-row chip stacks!
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (selectedHubTab != 0) {
                                IconButton(
                                    onClick = {
                                        selectedHubTab = 0
                                        onHubTabChanged(0)
                                    }
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "العودة للقنوات")
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = when (selectedHubTab) {
                                        1 -> "مكتبة الملفات والشرائح"
                                        3 -> "الرسائل المحفوظة"
                                        else -> "القنوات والمساحات"
                                    },
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = when (selectedHubTab) {
                                        1 -> "الشرائح والكتب والمستندات (${libraryFiles.size})"
                                        3 -> "ملاحظاتك ومرجعياتك الشخصية (${savedMessages.size})"
                                        else -> "مساحات التدريس • قنوات البث • مجموعات النقاش"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            IconButton(
                                onClick = {
                                    val next = if (selectedHubTab == 1) 0 else 1
                                    selectedHubTab = next
                                    onHubTabChanged(next)
                                },
                                modifier = Modifier.testTag("spaces_library_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.FolderOpen,
                                    contentDescription = "مكتبة الملفات",
                                    tint = if (selectedHubTab == 1) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = {
                                    val next = if (selectedHubTab == 3) 0 else 3
                                    selectedHubTab = next
                                    onHubTabChanged(next)
                                },
                                modifier = Modifier.testTag("spaces_saved_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Bookmark,
                                    contentDescription = "المحفوظات",
                                    tint = if (selectedHubTab == 3) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            FilledTonalIconButton(
                                onClick = { showCreateChannelDialog = true },
                                modifier = Modifier.testTag("add_channel_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "إنشاء قناة أو مساحة جديدة"
                                )
                            }
                        }
                    }

                    when (selectedHubTab) {
                        0 -> {
                            LazyColumn(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                contentPadding = PaddingValues(bottom = 16.dp)
                            ) {
                                // 1. Live Active Broadcast Banner at Top (1-tap Join)
                                if (activeLiveBroadcast != null) {
                                    item(key = "live_broadcast_banner") {
                                        Surface(
                                            color = LiveRed.copy(alpha = 0.10f),
                                            shape = RoundedCornerShape(18.dp),
                                            border = BorderStroke(1.dp, LiveRed.copy(alpha = 0.45f)),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 6.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Icon(
                                                    Icons.Default.Podcasts,
                                                    contentDescription = null,
                                                    tint = LiveRed,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = "بث مباشر نشط الآن",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = LiveRed,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    Text(
                                                        text = activeLiveBroadcast.title,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                Button(
                                                    onClick = { onJoinMeeting(activeLiveBroadcast) },
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = LiveRed,
                                                        contentColor = Color.White
                                                    ),
                                                    shape = RoundedCornerShape(12.dp),
                                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                                ) {
                                                    Text("انضم", maxLines = 1, softWrap = false)
                                                }
                                            }
                                        }
                                    }
                                }

                                // 2. Unified Top Search Bar
                                item(key = "spaces_search") {
                                    OutlinedTextField(
                                        value = searchQuery,
                                        onValueChange = { searchQuery = it },
                                        placeholder = { Text("ابحث عن قناة أو مساحة أو @handle...") },
                                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                                        singleLine = true,
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 6.dp)
                                            .testTag("spaces_search_input")
                                    )
                                }

                                // 3. ONE Single Clean Filter Row (الكل | قنوات التدريس | مجموعات النقاش | العامة)
                                item(key = "spaces_single_filter_row") {
                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.testTag("spaces_filter_row")
                                    ) {
                                        items(spaceFilterOptions) { label ->
                                            FilterChip(
                                                selected = selectedSpaceFilter == label,
                                                onClick = { selectedSpaceFilter = label },
                                                label = {
                                                    Text(
                                                        text = label,
                                                        maxLines = 1,
                                                        softWrap = false,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                },
                                                modifier = Modifier.testTag("channel_type_filter_$label")
                                            )
                                        }
                                    }
                                }

                                item {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                                }

                                if (filteredChannels.isEmpty()) {
                                    item {
                                        CleanHubEmptyState(
                                            icon = Icons.Default.Forum,
                                            title = "لا توجد قنوات أو مساحات مطابقة",
                                            subtitle = "اضغط على (+) في الأعلى لإنشاء مساحة تدريس أو قناة عامة بمعرّف @handle."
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

                        else -> {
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
                            attendanceReports = attendanceReports.filter { it.channelId == activeChannel.id },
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
                            onDeleteAttendanceReport = onDeleteAttendanceReport,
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
            onConfirm = { name, desc, cat, isPriv, isBroadcast, slowSec, folder, handle, spaceType ->
                showCreateChannelDialog = false
                onCreateChannel(name, desc, cat, isPriv, isBroadcast, slowSec, folder, handle, spaceType)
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
    val isTeachingSpace = channel.spaceType == "قناة تدريس" || channel.isBroadcastOnly || channel.category == "تدريب"
    val avatarBg = when {
        isTeachingSpace -> MaterialTheme.colorScheme.primaryContainer
        channel.isPrivate -> MaterialTheme.colorScheme.tertiaryContainer
        else -> MaterialTheme.colorScheme.secondaryContainer
    }
    val avatarTint = when {
        isTeachingSpace -> MaterialTheme.colorScheme.onPrimaryContainer
        channel.isPrivate -> MaterialTheme.colorScheme.onTertiaryContainer
        else -> MaterialTheme.colorScheme.onSecondaryContainer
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
                            isTeachingSpace -> Icons.Default.School
                            channel.isPrivate -> Icons.Default.Lock
                            channel.isBroadcastOnly -> Icons.Default.Campaign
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
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = channel.spaceType.ifBlank { if (isTeachingSpace) "قناة تدريس" else "نقاش" },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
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
                        text = buildString {
                            if (channel.handle.isNotBlank()) {
                                append("@${channel.handle} • ")
                            }
                            append(channel.description.ifBlank { "مساحة منظمة للدروس والنقاش والمكتبة والبث المباشر" })
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = "فتح المساحة",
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
