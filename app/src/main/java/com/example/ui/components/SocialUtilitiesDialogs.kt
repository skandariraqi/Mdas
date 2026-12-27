package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Forward
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VideoCall
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.data.local.ChannelEntity
import com.example.data.local.DirectMessageEntity
import com.example.data.local.LibraryFileEntity
import com.example.data.local.MeetingEntity
import com.example.data.local.UserEntity

/**
 * Reusable live presence indicator ("متصل الآن" / custom status / "آخر ظهور مخفي").
 */
@Composable
fun UserPresenceBadge(
    user: UserEntity,
    modifier: Modifier = Modifier
) {
    val isHidden = user.lastSeenVisibility == "لا أحد"
    val isOnline = !isHidden && (
        user.statusEmoji.contains("🟢") ||
            user.statusText.contains("متصل") ||
            user.statusText.contains("متاح")
        )
    val dotColor = when {
        isHidden -> MaterialTheme.colorScheme.outline
        isOnline -> Color(0xFF22C55E)
        else -> Color(0xFFF59E0B)
    }
    val label = when {
        isHidden -> "آخر ظهور مخفي"
        isOnline -> "متصل الآن"
        user.statusText.isNotBlank() -> user.statusText
        else -> "آخر ظهور مؤخراً"
    }
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (isOnline) Color(0xFF16A34A) else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = if (isOnline) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Reusable Forward Message Picker Dialog: forward to any member or to personal Saved Messages.
 */
@Composable
fun ForwardMessageDialog(
    previewText: String,
    recipients: List<UserEntity>,
    onForwardToUser: (UserEntity) -> Unit,
    onForwardToSaved: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    var search by remember { mutableStateOf("") }
    val filtered = remember(recipients, search) {
        recipients.filter { u ->
            search.isBlank() ||
                u.fullName.contains(search, ignoreCase = true) ||
                u.username.contains(search, ignoreCase = true) ||
                u.department.contains(search, ignoreCase = true)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                Icons.AutoMirrored.Filled.Forward,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = { Text("إعادة توجيه الرسالة", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = previewText.take(140),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(10.dp)
                    )
                }

                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("ابحث عن عضو لإعادة التوجيه...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("forward_search_input")
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 260.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (onForwardToSaved != null) {
                        item(key = "forward_to_saved") {
                            Card(
                                onClick = {
                                    onForwardToSaved()
                                    onDismiss()
                                },
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("forward_to_saved_btn")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Bookmark,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "الرسائل المحفوظة",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "حفظ نسخة في سحابتك الشخصية للرجوع إليها لاحقاً",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (filtered.isEmpty()) {
                        item {
                            Text(
                                text = "لا يوجد أعضاء مطابقون للبحث",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                    } else {
                        items(filtered, key = { it.id }) { person ->
                            Card(
                                onClick = {
                                    onForwardToUser(person)
                                    onDismiss()
                                },
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("forward_user_${person.id}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    UserAvatarBadge(
                                        name = person.fullName,
                                        colorIndex = person.avatarColorIndex,
                                        size = 38.dp
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = person.fullName,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        UserPresenceBadge(user = person)
                                    }
                                    Icon(
                                        Icons.AutoMirrored.Filled.Forward,
                                        contentDescription = "إعادة توجيه",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}

/**
 * Unified Global Search Dialog across Chats, Channels/Groups, People, Files, and Meetings.
 */
@Composable
fun GlobalSearchDialog(
    currentUserId: Long,
    users: List<UserEntity>,
    blockedUserIds: List<Long>,
    directMessages: List<DirectMessageEntity>,
    channels: List<ChannelEntity>,
    libraryFiles: List<LibraryFileEntity>,
    meetings: List<MeetingEntity>,
    onOpenDirectChat: (Long) -> Unit,
    onOpenChannel: (Long) -> Unit,
    onJoinMeeting: (MeetingEntity) -> Unit,
    onOpenChannelsLibraryTab: () -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var activeScope by remember { mutableStateOf("الكل") }
    val blockedSet = remember(blockedUserIds) { blockedUserIds.toSet() }
    val trimmed = query.trim()

    val matchedUsers = remember(users, currentUserId, blockedSet, trimmed) {
        if (trimmed.isBlank()) emptyList()
        else users.filter {
            it.id != currentUserId && it.id !in blockedSet && it.isActive && it.isApproved && (
                it.fullName.contains(trimmed, ignoreCase = true) ||
                    it.username.contains(trimmed, ignoreCase = true) ||
                    it.department.contains(trimmed, ignoreCase = true) ||
                    it.bio.contains(trimmed, ignoreCase = true)
                )
        }.take(8)
    }

    val matchedMessages = remember(directMessages, currentUserId, blockedSet, trimmed) {
        if (trimmed.isBlank()) emptyList()
        else {
            val now = System.currentTimeMillis()
            directMessages.filter { msg ->
                val peerId = if (msg.senderId == currentUserId) msg.receiverId else msg.senderId
                peerId !in blockedSet &&
                    (msg.expiresAtMillis == 0L || msg.expiresAtMillis > now) &&
                    msg.content.contains(trimmed, ignoreCase = true)
            }.take(8)
        }
    }

    val matchedChannels = remember(channels, trimmed) {
        if (trimmed.isBlank()) emptyList()
        else channels.filter {
            it.name.contains(trimmed, ignoreCase = true) ||
                it.description.contains(trimmed, ignoreCase = true) ||
                it.category.contains(trimmed, ignoreCase = true)
        }.take(8)
    }

    val matchedFiles = remember(libraryFiles, trimmed) {
        if (trimmed.isBlank()) emptyList()
        else libraryFiles.filter {
            it.title.contains(trimmed, ignoreCase = true) ||
                it.fileName.contains(trimmed, ignoreCase = true) ||
                it.fileType.contains(trimmed, ignoreCase = true)
        }.take(6)
    }

    val matchedMeetings = remember(meetings, trimmed) {
        if (trimmed.isBlank()) emptyList()
        else meetings.filter {
            it.title.contains(trimmed, ignoreCase = true) ||
                it.roomCode.contains(trimmed, ignoreCase = true) ||
                it.hostName.contains(trimmed, ignoreCase = true)
        }.take(6)
    }

    val userById = remember(users) { users.associateBy { it.id } }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("البحث الشامل في مَدَى سَدْف", fontWeight = FontWeight.Bold)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "إغلاق البحث")
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("ابحث في الرسائل، القنوات، الأعضاء، الملفات، الاجتماعات...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("global_search_input")
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    val scopes = listOf("الكل", "الأعضاء", "المحادثات", "القنوات", "الملفات", "الاجتماعات")
                    items(scopes) { sc ->
                        FilterChip(
                            selected = activeScope == sc,
                            onClick = { activeScope = sc },
                            label = { Text(sc) }
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 340.dp),
                    contentPadding = PaddingValues(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (trimmed.isBlank()) {
                        item {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "اكتب أي كلمة للبحث الفوري في جميع أجزاء منصة مَدَى سَدْف — المحادثات الخاصة، القنوات والمجموعات، الأعضاء، مكتبة الملفات، والاجتماعات.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }
                    } else {
                        val showUsers = activeScope == "الكل" || activeScope == "الأعضاء"
                        val showMsgs = activeScope == "الكل" || activeScope == "المحادثات"
                        val showChannels = activeScope == "الكل" || activeScope == "القنوات"
                        val showFiles = activeScope == "الكل" || activeScope == "الملفات"
                        val showMeetings = activeScope == "الكل" || activeScope == "الاجتماعات"

                        val totalCount =
                            (if (showUsers) matchedUsers.size else 0) +
                                (if (showMsgs) matchedMessages.size else 0) +
                                (if (showChannels) matchedChannels.size else 0) +
                                (if (showFiles) matchedFiles.size else 0) +
                                (if (showMeetings) matchedMeetings.size else 0)

                        if (totalCount == 0) {
                            item {
                                Text(
                                    text = "لا توجد نتائج مطابقة لـ «$trimmed»",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        } else {
                            if (showUsers && matchedUsers.isNotEmpty()) {
                                item { SearchSectionLabel("الأعضاء (${matchedUsers.size})") }
                                items(matchedUsers, key = { "u_${it.id}" }) { u ->
                                    SearchResultRow(
                                        icon = Icons.Default.Person,
                                        title = u.fullName,
                                        subtitle = "${if (u.username.isNotBlank()) "@${u.username} • " else ""}${u.role}",
                                        onClick = {
                                            onDismiss()
                                            onOpenDirectChat(u.id)
                                        }
                                    )
                                }
                            }
                            if (showMsgs && matchedMessages.isNotEmpty()) {
                                item { SearchSectionLabel("الرسائل الخاصة (${matchedMessages.size})") }
                                items(matchedMessages, key = { "m_${it.id}" }) { m ->
                                    val peerId = if (m.senderId == currentUserId) m.receiverId else m.senderId
                                    val peerName = userById[peerId]?.fullName ?: m.senderName
                                    SearchResultRow(
                                        icon = Icons.AutoMirrored.Filled.Chat,
                                        title = peerName,
                                        subtitle = m.content,
                                        onClick = {
                                            onDismiss()
                                            onOpenDirectChat(peerId)
                                        }
                                    )
                                }
                            }
                            if (showChannels && matchedChannels.isNotEmpty()) {
                                item { SearchSectionLabel("القنوات والمجموعات (${matchedChannels.size})") }
                                items(matchedChannels, key = { "c_${it.id}" }) { ch ->
                                    SearchResultRow(
                                        icon = Icons.Default.Forum,
                                        title = ch.name,
                                        subtitle = ch.description.ifBlank { ch.category },
                                        onClick = {
                                            onDismiss()
                                            onOpenChannel(ch.id)
                                        }
                                    )
                                }
                            }
                            if (showFiles && matchedFiles.isNotEmpty()) {
                                item { SearchSectionLabel("الملفات والكتب (${matchedFiles.size})") }
                                items(matchedFiles, key = { "f_${it.id}" }) { f ->
                                    SearchResultRow(
                                        icon = Icons.Default.Description,
                                        title = f.title,
                                        subtitle = "${f.fileType} • رفع بواسطة ${f.uploadedBy}",
                                        onClick = {
                                            onDismiss()
                                            onOpenChannelsLibraryTab()
                                        }
                                    )
                                }
                            }
                            if (showMeetings && matchedMeetings.isNotEmpty()) {
                                item { SearchSectionLabel("الاجتماعات (${matchedMeetings.size})") }
                                items(matchedMeetings, key = { "mt_${it.id}" }) { mt ->
                                    SearchResultRow(
                                        icon = Icons.Default.VideoCall,
                                        title = mt.title,
                                        subtitle = "رمز الغرفة: ${mt.roomCode} • ${mt.hostName}",
                                        onClick = {
                                            onDismiss()
                                            onJoinMeeting(mt)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("إغلاق") }
        }
    )
}

@Composable
private fun SearchSectionLabel(title: String) {
    Column(modifier = Modifier.fillMaxWidth()) {
        HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun SearchResultRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(2.dp))
        }
    }
}
