package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Forward
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddReaction
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Slideshow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.VideoCall
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.local.AttendanceReportEntity
import com.example.data.local.ChannelEntity
import com.example.data.local.ChannelPostEntity
import com.example.data.local.LibraryFileEntity
import com.example.data.local.PostCommentEntity
import com.example.data.local.UserEntity
import com.example.ui.components.AttendanceReportCard
import com.example.ui.components.copyTextToClipboard
import com.example.ui.components.formatArabicDateTime
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import com.example.ui.components.ForwardMessageDialog
import com.example.ui.components.ReportContentDialog
import java.io.File
import com.example.ui.theme.LiveRed

private val QuickReactionEmojis = listOf("👍", "❤️", "🔥", "👏", "🎯")

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ChannelRoomView(
    channel: ChannelEntity,
    currentUser: UserEntity?,
    posts: List<ChannelPostEntity>,
    postComments: List<PostCommentEntity> = emptyList(),
    libraryFiles: List<LibraryFileEntity>,
    attendanceReports: List<AttendanceReportEntity> = emptyList(),
    playingVoicePostId: Long?,
    isRecordingVoiceNote: Boolean,
    voiceNoteElapsedSec: Long,
    slowModeCooldownSec: Int,
    showBackButton: Boolean,
    onBack: () -> Unit,
    onStartMeetingInChannel: (ChannelEntity) -> Unit,
    onAddChannelPost: (content: String, isSilent: Boolean, isPinned: Boolean) -> Unit,
    onAddPostComment: (ChannelPostEntity, String) -> Unit = { _, _ -> },
    onDeletePostComment: (Long) -> Unit = {},
    onRequestPickFile: () -> Unit,
    onRequestPickPhoto: () -> Unit = {},
    onOpenCreateSlides: () -> Unit,
    onRequestMicPermission: () -> Unit,
    onStartVoiceNote: () -> Boolean,
    onStopAndPublishVoiceNote: (isSilent: Boolean) -> Unit,
    onTogglePlayVoicePost: (ChannelPostEntity) -> Unit,
    onTogglePinPost: (ChannelPostEntity) -> Unit,
    onReactPost: (ChannelPostEntity, String) -> Unit,
    onDeletePost: (ChannelPostEntity) -> Unit,
    onBookmarkPost: (ChannelPostEntity, String) -> Unit,
    onReportPost: (ChannelPostEntity, String) -> Unit = { _, _ -> },
    onDeleteAttendanceReport: (Long) -> Unit = {},
    forwardRecipients: List<UserEntity> = emptyList(),
    onForwardPostToPeer: (ChannelPostEntity, String, UserEntity) -> Unit = { _, _, _ -> },
    onJoinRoomCode: (String) -> Unit,
    onOpenAttachedFile: (LibraryFileEntity) -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var spaceSubTab by remember(channel.id) { mutableIntStateOf(0) } // 0=الدروس والنقاش, 1=ملفات المساحة, 2=تقارير الحضور
    var showSearchBar by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showChannelInfoDialog by remember { mutableStateOf(false) }
    var showComposerOptions by remember { mutableStateOf(false) }
    var postDraft by remember { mutableStateOf("") }
    var silentPostMode by remember { mutableStateOf(false) }
    var pinOnPublish by remember { mutableStateOf(false) }
    var pinnedBannerIndex by remember(channel.id) { mutableIntStateOf(0) }
    var activeCommentsPost by remember { mutableStateOf<ChannelPostEntity?>(null) }
    var reportingPost by remember { mutableStateOf<ChannelPostEntity?>(null) }
    var forwardingPost by remember { mutableStateOf<ChannelPostEntity?>(null) }

    val commentsByPostId = remember(postComments) {
        postComments.groupBy { it.postId }
    }

    if (showBackButton) {
        BackHandler(onBack = onBack)
    }

    val canModerate = currentUser?.role == "مدير" ||
        currentUser?.role == "مشرف" ||
        currentUser?.canModerateChat == true

    val canPost = !channel.isBroadcastOnly ||
        currentUser?.role == "مدير" ||
        currentUser?.canBroadcastChannels == true

    val pinnedPosts = remember(posts) { posts.filter { it.isPinned } }
    val filteredPosts = remember(posts, searchQuery) {
        if (searchQuery.isBlank()) posts
        else posts.filter {
            it.content.contains(searchQuery, ignoreCase = true) ||
                it.authorName.contains(searchQuery, ignoreCase = true) ||
                (it.attachedFileName?.contains(searchQuery, ignoreCase = true) == true)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // 1. Single, Clean Top Header Bar (Zero stacked rows!)
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (showBackButton) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("channel_room_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "العودة لقائمة القنوات"
                            )
                        }
                    }

                    // Channel Avatar + Title
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showChannelInfoDialog = true }
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = when {
                                    channel.isBroadcastOnly -> Icons.Default.Campaign
                                    channel.isPrivate -> Icons.Default.Lock
                                    else -> Icons.Default.Tag
                                },
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = channel.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val subtitle = buildString {
                                if (channel.handle.isNotBlank()) {
                                    append("@${channel.handle} • ")
                                }
                                append(channel.spaceType.ifBlank { if (channel.isBroadcastOnly) "قناة تدريس" else "مجموعة نقاش" })
                                if (channel.slowModeSeconds > 0) {
                                    append(" • بطيء ${channel.slowModeSeconds}ث")
                                }
                            }
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Action 1: Video Meeting in Channel
                    IconButton(
                        onClick = { onStartMeetingInChannel(channel) },
                        modifier = Modifier.testTag("channel_meet_now_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.VideoCall,
                            contentDescription = "بدء اجتماع مباشر في القناة",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }

                    // Action 2: Toggle Search
                    IconButton(
                        onClick = {
                            showSearchBar = !showSearchBar
                            if (!showSearchBar) searchQuery = ""
                        },
                        modifier = Modifier.testTag("channel_search_toggle_button")
                    ) {
                        Icon(
                            imageVector = if (showSearchBar) Icons.Default.Close else Icons.Default.Search,
                            contentDescription = "بحث في القناة"
                        )
                    }

                    // Action 3: Clean Overflow Menu (Invite, Info)
                    Box {
                        IconButton(onClick = { showOverflowMenu = true }) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "خيارات القناة"
                            )
                        }
                        DropdownMenu(
                            expanded = showOverflowMenu,
                            onDismissRequest = { showOverflowMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("معلومات القناة") },
                                leadingIcon = { Icon(Icons.Default.Info, contentDescription = null) },
                                onClick = {
                                    showOverflowMenu = false
                                    showChannelInfoDialog = true
                                }
                            )
                            if (channel.inviteCode.isNotBlank()) {
                                DropdownMenuItem(
                                    text = { Text("نسخ رمز الدعوة (${channel.inviteCode})") },
                                    leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null) },
                                    onClick = {
                                        showOverflowMenu = false
                                        copyTextToClipboard(context, "دعوة قناة ${channel.name}", channel.inviteCode)
                                        onMessage("تم نسخ رمز الدعوة: ${channel.inviteCode}")
                                    }
                                )
                            }
                        }
                    }
                }

                // Expandable Search Bar (hidden by default!)
                AnimatedVisibility(visible = showSearchBar) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, bottom = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Box(modifier = Modifier.weight(1f)) {
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        text = "ابحث في رسائل القناة...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                BasicTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                                        color = MaterialTheme.colorScheme.onSurface
                                    ),
                                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            if (searchQuery.isNotEmpty()) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "مسح البحث",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(18.dp)
                                        .clickable { searchQuery = "" }
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                // Clean 3-Subtab Teaching Space Organizer (Lessons/Chat | Space Files | Attendance Reports)
                val channelFiles = remember(libraryFiles, channel.id) {
                    libraryFiles.filter { it.channelId == channel.id }
                }
                PrimaryTabRow(selectedTabIndex = spaceSubTab) {
                    Tab(
                        selected = spaceSubTab == 0,
                        onClick = { spaceSubTab = 0 },
                        text = {
                            Text(
                                if (channel.isBroadcastOnly) "الدروس (${posts.size})" else "النقاش (${posts.size})",
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    )
                    Tab(
                        selected = spaceSubTab == 1,
                        onClick = { spaceSubTab = 1 },
                        text = {
                            Text(
                                "المكتبة (${channelFiles.size})",
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    )
                    Tab(
                        selected = spaceSubTab == 2,
                        onClick = { spaceSubTab = 2 },
                        text = {
                            Text(
                                "الحضور (${attendanceReports.size})",
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    )
                }
            }
        }

        if (spaceSubTab == 1) {
            val channelFiles = remember(libraryFiles, channel.id) {
                libraryFiles.filter { it.channelId == channel.id }
            }
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (channelFiles.isEmpty()) {
                    item {
                        Text(
                            text = "لا توجد ملفات أو شرائح محفوظة في هذه المساحة بعد. ارفع ملفاً من شريط الإرسال أو أنشئ شرائح PDF.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                } else {
                    items(channelFiles, key = { it.id }) { file ->
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(16.dp),
                            tonalElevation = 1.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenAttachedFile(file) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(Icons.Default.Description, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(file.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${file.fileType} • ${file.uploadedBy}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
            return
        }

        if (spaceSubTab == 2) {
            val canViewReports = currentUser != null &&
                (currentUser.role == "مدير" ||
                    currentUser.role == "مشرف" ||
                    currentUser.role == "مدرب" ||
                    currentUser.canBroadcastChannels)
            val visibleReports = remember(currentUser, attendanceReports) {
                com.example.meeting.RolePermissionPolicy.filterVisibleAttendanceReports(currentUser, attendanceReports)
            }
            val personalHistory = remember(currentUser, attendanceReports) {
                com.example.meeting.RolePermissionPolicy.extractPersonalAttendanceHistory(currentUser, attendanceReports)
            }
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!canViewReports) {
                    item {
                        Text(
                            text = if (personalHistory.isEmpty()) {
                                "تقارير الحضور التفصيلية محفوظة للأساتذة والمشرفين. سيظهر هنا سجل حضورك الشخصي فور مشاركتك في أي بث."
                            } else {
                                "سجل حضورك الشخصي في هذه المساحة (${personalHistory.size}):"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                        )
                    }
                    items(personalHistory, key = { "ch_personal_${it.reportId}" }) { entry ->
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(entry.meetingTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${entry.activeMinutes} دقيقة (${entry.presencePercent}%)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(entry.statusLabel, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                } else if (visibleReports.isEmpty()) {
                    item {
                        Text(
                            text = "لا توجد تقارير حضور محفوظة لهذه المساحة بعد. سيُحفظ تقرير كل بث مباشر تلقائياً هنا فور انتهائه.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                } else {
                    items(visibleReports, key = { it.id }) { report ->
                        AttendanceReportCard(
                            report = report,
                            canDelete = canModerate,
                            onDelete = { onDeleteAttendanceReport(report.id) },
                            onMessage = onMessage
                        )
                    }
                }
            }
            return
        }

        // 2. Slim, Compact Pinned Message Strip (only if pinned posts exist)
        if (pinnedPosts.isNotEmpty()) {
            val safeIdx = pinnedBannerIndex % pinnedPosts.size
            val pinned = pinnedPosts[safeIdx]
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { pinnedBannerIndex = (safeIdx + 1) % pinnedPosts.size }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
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
                            text = if (pinnedPosts.size > 1) "مثبتة (${safeIdx + 1}/${pinnedPosts.size})" else "رسالة مثبتة",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = pinned.content.ifBlank { "مرفق مثبت" },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.PushPin,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
        }

        // 3. Clean, Airy Message Feed (takes ~80% of screen space!)
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (filteredPosts.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp, horizontal = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(60.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Forum,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Text(
                            text = if (searchQuery.isNotBlank()) "لا توجد نتائج مطابقة" else "ابدأ المحادثة في ${channel.name}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (searchQuery.isNotBlank()) {
                                "جرّب البحث بكلمة أخرى داخل القناة."
                            } else {
                                "شارك رسالة، ملفاً تعليمياً، تسجيلاً صوتياً، أو ابدأ اجتماعاً مباشراً مع الأعضاء."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(filteredPosts, key = { it.id }) { post ->
                    val postCommentCount = commentsByPostId[post.id]?.size ?: 0
                    val attachedFile = post.attachedFileId?.let { fid ->
                        libraryFiles.firstOrNull { it.id == fid }
                    }
                    CleanChannelMessageCard(
                        post = post,
                        attachedFile = attachedFile,
                        commentsCount = postCommentCount,
                        isVoicePlaying = playingVoicePostId == post.id,
                        canModerate = canModerate,
                        onToggleVoicePlay = { onTogglePlayVoicePost(post) },
                        onReact = { emoji -> onReactPost(post, emoji) },
                        onOpenComments = { activeCommentsPost = post },
                        onTogglePin = { onTogglePinPost(post) },
                        onBookmark = { onBookmarkPost(post, channel.name) },
                        onForward = { forwardingPost = post },
                        onReport = { reportingPost = post },
                        onDelete = { onDeletePost(post) },
                        onJoinRoom = onJoinRoomCode,
                        onOpenAttachedFile = { fileId ->
                            libraryFiles.firstOrNull { it.id == fileId }?.let(onOpenAttachedFile)
                        }
                    )
                }
            }
        }

        // 4. Sleek Fixed Bottom Composer Bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                if (!canPost) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Campaign,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "قناة بث رسمية — النشر للمشرفين والمدربين فقط",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    // Optional subtle composer flags (hidden unless toggled!)
                    AnimatedVisibility(visible = showComposerOptions || silentPostMode || pinOnPublish) {
                        FlowRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = silentPostMode,
                                onClick = { silentPostMode = !silentPostMode },
                                label = { Text("إرسال صامت") },
                                leadingIcon = {
                                    Icon(Icons.Default.NotificationsOff, contentDescription = null, modifier = Modifier.size(15.dp))
                                }
                            )
                            if (canModerate) {
                                FilterChip(
                                    selected = pinOnPublish,
                                    onClick = { pinOnPublish = !pinOnPublish },
                                    label = { Text("تثبيت تلقائي") },
                                    leadingIcon = {
                                        Icon(Icons.Default.PushPin, contentDescription = null, modifier = Modifier.size(15.dp))
                                    }
                                )
                            }
                            FilterChip(
                                selected = false,
                                onClick = {
                                    showComposerOptions = false
                                    onOpenCreateSlides()
                                },
                                label = { Text("إنشاء شرائح PDF") },
                                leadingIcon = {
                                    Icon(Icons.Default.Slideshow, contentDescription = null, modifier = Modifier.size(15.dp))
                                }
                            )
                        }
                    }

                    // Active Voice Recording Strip
                    if (isRecordingVoiceNote) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(LiveRed.copy(alpha = 0.12f))
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.GraphicEq, contentDescription = null, tint = LiveRed)
                                Text(
                                    text = "جاري التسجيل الصوتي %02d:%02d".format(
                                        voiceNoteElapsedSec / 60,
                                        voiceNoteElapsedSec % 60
                                    ),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = LiveRed,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Button(
                                onClick = { onStopAndPublishVoiceNote(silentPostMode) },
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                            ) {
                                Text("إرسال")
                            }
                        }
                    }

                    // Compact Rounded Bottom Input Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        IconButton(
                            onClick = onRequestPickPhoto,
                            modifier = Modifier.testTag("channel_photo_picker")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Image,
                                contentDescription = "إرفاق صورة",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(onClick = onRequestPickFile) {
                            Icon(
                                imageVector = Icons.Default.AttachFile,
                                contentDescription = "إرفاق ملف أو كتاب",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(vertical = 8.dp)
                                ) {
                                    if (postDraft.isEmpty()) {
                                        Text(
                                            text = if (slowModeCooldownSec > 0 && currentUser?.role != "مدير") {
                                                "الوضع البطيء: انتظر ${slowModeCooldownSec}ث..."
                                            } else {
                                                "اكتب رسالة في ${channel.name}..."
                                            },
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    BasicTextField(
                                        value = postDraft,
                                        onValueChange = { postDraft = it },
                                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                                            color = MaterialTheme.colorScheme.onSurface
                                        ),
                                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                        maxLines = 4,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("channel_post_input")
                                    )
                                }

                                IconButton(onClick = { showComposerOptions = !showComposerOptions }) {
                                    Icon(
                                        imageVector = Icons.Default.Tune,
                                        contentDescription = "خيارات النشر والشرائح",
                                        tint = if (showComposerOptions || silentPostMode || pinOnPublish) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }

                        // Smart Dual Action Button: Send when text present, Mic when empty!
                        val canSend = postDraft.isNotBlank() &&
                            (slowModeCooldownSec == 0 || currentUser?.role == "مدير")
                        if (postDraft.isNotBlank()) {
                            FilledIconButton(
                                onClick = {
                                    if (canSend) {
                                        onAddChannelPost(postDraft, silentPostMode, pinOnPublish)
                                        postDraft = ""
                                        pinOnPublish = false
                                    }
                                },
                                enabled = canSend,
                                modifier = Modifier.testTag("publish_channel_post_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                    contentDescription = "إرسال الرسالة",
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        } else {
                            FilledIconButton(
                                onClick = {
                                    if (isRecordingVoiceNote) {
                                        onStopAndPublishVoiceNote(silentPostMode)
                                    } else {
                                        val hasMic = ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.RECORD_AUDIO
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (hasMic) onStartVoiceNote()
                                        else onRequestMicPermission()
                                    }
                                },
                                colors = IconButtonDefaults.filledIconButtonColors(
                                    containerColor = if (isRecordingVoiceNote) LiveRed else MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = if (isRecordingVoiceNote) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer
                                ),
                                modifier = Modifier.testTag("channel_voice_note_button")
                            ) {
                                Icon(
                                    imageVector = if (isRecordingVoiceNote) Icons.Default.Stop else Icons.Default.Mic,
                                    contentDescription = "تسجيل رسالة صوتية",
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showChannelInfoDialog) {
        AlertDialog(
            onDismissRequest = { showChannelInfoDialog = false },
            title = { Text(channel.name, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = channel.description.ifBlank { "مساحة للتواصل ومشاركة المحتوى التعليمي والاجتماعات." },
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "المجلد: ${channel.folderTag.ifBlank { channel.category }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "النوع: ${if (channel.isBroadcastOnly) "قناة بث رسمية" else "قناة نقاش تفاعلية"}${if (channel.isPrivate) " • خاصة" else " • عامة"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (channel.inviteCode.isNotBlank()) {
                        Text(
                            text = "رمز الدعوة: ${channel.inviteCode}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            },
            confirmButton = {
                if (channel.inviteCode.isNotBlank()) {
                    TextButton(
                        onClick = {
                            copyTextToClipboard(context, "دعوة قناة ${channel.name}", channel.inviteCode)
                            onMessage("تم نسخ رمز الدعوة: ${channel.inviteCode}")
                            showChannelInfoDialog = false
                        }
                    ) { Text("نسخ الدعوة") }
                }
            },
            dismissButton = {
                TextButton(onClick = { showChannelInfoDialog = false }) { Text("إغلاق") }
            }
        )
    }

    val commentsTarget = activeCommentsPost
    if (commentsTarget != null) {
        PostCommentsDialog(
            post = commentsTarget,
            comments = commentsByPostId[commentsTarget.id].orEmpty(),
            currentUserId = currentUser?.id ?: -1L,
            canModerate = canModerate,
            onAddComment = { text -> onAddPostComment(commentsTarget, text) },
            onDeleteComment = onDeletePostComment,
            onDismiss = { activeCommentsPost = null }
        )
    }

    val reportTarget = reportingPost
    if (reportTarget != null) {
        ReportContentDialog(
            targetTitle = "منشور في ${channel.name}",
            onDismiss = { reportingPost = null },
            onSubmit = { reason ->
                reportingPost = null
                onReportPost(reportTarget, reason)
            }
        )
    }

    val fwdTarget = forwardingPost
    if (fwdTarget != null) {
        ForwardMessageDialog(
            previewText = fwdTarget.content.ifBlank { fwdTarget.attachedFileName ?: "منشور من ${channel.name}" },
            recipients = forwardRecipients,
            onForwardToUser = { recipient -> onForwardPostToPeer(fwdTarget, channel.name, recipient) },
            onForwardToSaved = { onBookmarkPost(fwdTarget, channel.name) },
            onDismiss = { forwardingPost = null }
        )
    }
}

@Composable
private fun PostCommentsDialog(
    post: ChannelPostEntity,
    comments: List<PostCommentEntity>,
    currentUserId: Long,
    canModerate: Boolean,
    onAddComment: (String) -> Unit,
    onDeleteComment: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    var draft by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("التعليقات والردود (${comments.size})", fontWeight = FontWeight.Bold)
                Text(
                    text = post.content.ifBlank { post.authorName },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (comments.isEmpty()) {
                    Text(
                        text = "لا توجد تعليقات بعد. كن أول من يشارك رأيه!",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                    ) {
                        items(comments, key = { it.id }) { comment ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = comment.authorName,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = formatArabicDateTime(comment.createdAtMillis),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = comment.content,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                    if (canModerate || comment.authorUserId == currentUserId) {
                                        IconButton(onClick = { onDeleteComment(comment.id) }) {
                                            Icon(
                                                Icons.Default.DeleteOutline,
                                                contentDescription = "حذف التعليق",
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

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        placeholder = { Text("اكتب تعليقاً أو رداً...") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("post_comment_input")
                    )
                    FilledIconButton(
                        onClick = {
                            if (draft.isNotBlank()) {
                                onAddComment(draft)
                                draft = ""
                            }
                        },
                        enabled = draft.isNotBlank(),
                        modifier = Modifier.testTag("post_comment_send")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "إرسال التعليق")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("إغلاق") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CleanChannelMessageCard(
    post: ChannelPostEntity,
    attachedFile: LibraryFileEntity?,
    commentsCount: Int,
    isVoicePlaying: Boolean,
    canModerate: Boolean,
    onToggleVoicePlay: () -> Unit,
    onReact: (String) -> Unit,
    onOpenComments: () -> Unit,
    onTogglePin: () -> Unit,
    onBookmark: () -> Unit,
    onForward: () -> Unit,
    onReport: () -> Unit,
    onDelete: () -> Unit,
    onJoinRoom: (String) -> Unit,
    onOpenAttachedFile: (Long) -> Unit
) {
    var showReactionPicker by remember { mutableStateOf(false) }
    var showPostMenu by remember { mutableStateOf(false) }

    val parsedReactions = remember(post.reactionsSummary) {
        val map = LinkedHashMap<String, Int>()
        if (post.reactionsSummary.isNotBlank()) {
            post.reactionsSummary.split("|").forEach { item ->
                val p = item.split(":")
                if (p.size == 2) {
                    val count = p[1].toIntOrNull() ?: 0
                    if (count > 0) map[p[0]] = count
                }
            }
        }
        map
    }

    // Soft, borderless tonal card — zero harsh borders or stacked boxes!
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (post.isPinned) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 10.dp, top = 12.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Compact Header: Author + Role + Overflow Menu
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (post.isPinned) {
                        Icon(
                            imageVector = Icons.Default.PushPin,
                            contentDescription = "مثبتة",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Text(
                        text = post.authorName,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (post.authorRole.isNotBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerHighest,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = post.authorRole,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    if (post.isSilent) {
                        Icon(
                            imageVector = Icons.Default.NotificationsOff,
                            contentDescription = "صامت",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }

                Box {
                    IconButton(onClick = { showPostMenu = true }) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "خيارات الرسالة",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = showPostMenu,
                        onDismissRequest = { showPostMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("حفظ في المحفوظات") },
                            leadingIcon = { Icon(Icons.Default.BookmarkAdd, contentDescription = null) },
                            onClick = {
                                showPostMenu = false
                                onBookmark()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("إعادة توجيه المنشور") },
                            leadingIcon = { Icon(Icons.AutoMirrored.Filled.Forward, contentDescription = null) },
                            onClick = {
                                showPostMenu = false
                                onForward()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("الإبلاغ عن المنشور") },
                            leadingIcon = { Icon(Icons.Default.Flag, contentDescription = null) },
                            onClick = {
                                showPostMenu = false
                                onReport()
                            }
                        )
                        if (canModerate) {
                            DropdownMenuItem(
                                text = { Text(if (post.isPinned) "إلغاء التثبيت" else "تثبيت الرسالة") },
                                leadingIcon = { Icon(Icons.Default.PushPin, contentDescription = null) },
                                onClick = {
                                    showPostMenu = false
                                    onTogglePin()
                                }
                            )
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
                                    showPostMenu = false
                                    onDelete()
                                }
                            )
                        }
                    }
                }
            }

            // Message Body (generous comfortable Arabic typography)
            if (post.content.isNotBlank()) {
                Text(
                    text = post.content,
                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 23.sp),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(end = 6.dp)
                )
            }

            // Inline Voice Note Player
            if (!post.voiceNotePath.isNullOrBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 6.dp)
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
                        Icon(
                            imageVector = Icons.Default.GraphicEq,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = if (isVoicePlaying) "جاري التشغيل..." else "رسالة صوتية • %02d:%02d".format(
                                post.voiceDurationSec / 60,
                                post.voiceDurationSec % 60
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // Inline Image or File Attachment
            val isImageFile = attachedFile != null && (
                attachedFile.mimeType.startsWith("image/", ignoreCase = true) ||
                    attachedFile.fileType == "صورة"
                )
            if (isImageFile && attachedFile != null) {
                AsyncImage(
                    model = File(attachedFile.localPath),
                    contentDescription = attachedFile.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 6.dp)
                        .heightIn(min = 140.dp, max = 260.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onOpenAttachedFile(attachedFile.id) }
                )
            } else if (post.attachedFileId != null && !post.attachedFileName.isNullOrBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .padding(end = 6.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onOpenAttachedFile(post.attachedFileId) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Description,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = post.attachedFileName,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Inline Live Meeting CTA
            if (!post.linkedRoomCode.isNullOrBlank()) {
                Button(
                    onClick = { onJoinRoom(post.linkedRoomCode) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.padding(end = 6.dp)
                ) {
                    Icon(Icons.Default.VideoCall, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("انضمام للاجتماع (${post.linkedRoomCode})")
                }
            }

            // Compact Reaction Bar (ONLY active reactions + sleek "+☺" picker) + Time & Views
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 6.dp, top = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    parsedReactions.forEach { (emoji, count) ->
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(20.dp))
                                .clickable { onReact(emoji) }
                        ) {
                            Text(
                                text = "$emoji $count",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Box {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(20.dp))
                                .clickable { showReactionPicker = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AddReaction,
                                    contentDescription = "إضافة تفاعل",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = showReactionPicker,
                            onDismissRequest = { showReactionPicker = false }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                QuickReactionEmojis.forEach { emoji ->
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(CircleShape)
                                            .clickable {
                                                showReactionPicker = false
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
                        }
                    }

                    // Comments / Replies pill
                    Surface(
                        color = if (commentsCount > 0) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(20.dp))
                            .clickable(onClick = onOpenComments)
                            .testTag("post_comments_btn_${post.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ChatBubbleOutline,
                                contentDescription = "التعليقات",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (commentsCount > 0) "$commentsCount تعليق" else "تعليق",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    // Forward post pill
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(20.dp))
                            .clickable(onClick = onForward)
                            .testTag("post_forward_btn_${post.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Forward,
                                contentDescription = "إعادة توجيه",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "تحويل",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Visibility,
                        contentDescription = "المشاهدات",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "${post.viewsCount}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                    )
                    Text(
                        text = "• ${formatArabicDateTime(post.createdAtMillis)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                    )
                }
            }
        }
    }
}
