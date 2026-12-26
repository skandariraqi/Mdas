package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.data.local.CallLogEntity
import com.example.data.local.DirectMessageEntity
import com.example.data.local.UserEntity
import com.example.data.local.UserFollowEntity
import com.example.ui.components.UserAvatarBadge
import com.example.ui.components.copyTextToClipboard
import com.example.ui.components.formatArabicDateTime

private data class ConversationSummary(
    val peer: UserEntity,
    val lastMessage: DirectMessageEntity,
    val unreadCount: Int
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ConnectScreen(
    currentUser: UserEntity?,
    users: List<UserEntity>,
    allFollows: List<UserFollowEntity>,
    followingIds: List<Long>,
    followerIds: List<Long>,
    directMessages: List<DirectMessageEntity>,
    callLogs: List<CallLogEntity>,
    onOpenDirectChat: (Long) -> Unit,
    onToggleFollow: (UserEntity) -> Unit,
    onStartVoiceCall: (UserEntity) -> Unit,
    onStartVideoCall: (UserEntity) -> Unit,
    onJoinCallRoom: (roomCode: String, isVideo: Boolean) -> Unit,
    onDeleteCallLog: (Long) -> Unit,
    onGoToCreateAccount: () -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) } // 0=المحادثات, 1=الأشخاص والمتابعة, 2=المكالمات
    var searchQuery by remember { mutableStateOf("") }
    var peopleFilter by remember { mutableStateOf("الكل") }

    val myId = currentUser?.id ?: -1L
    val otherUsers = remember(users, myId) {
        users.filter { it.id != myId && it.isApproved && it.isActive }
    }
    val userById = remember(users) { users.associateBy { it.id } }

    val conversations = remember(directMessages, users, myId, searchQuery) {
        if (myId <= 0L) emptyList()
        else {
            val grouped = directMessages.groupBy { msg ->
                if (msg.senderId == myId) msg.receiverId else msg.senderId
            }
            grouped.mapNotNull { (peerId, msgs) ->
                val peer = userById[peerId] ?: return@mapNotNull null
                val latest = msgs.maxByOrNull { it.createdAtMillis } ?: return@mapNotNull null
                val unread = msgs.count { it.receiverId == myId && !it.isRead }
                ConversationSummary(peer, latest, unread)
            }.filter {
                searchQuery.isBlank() ||
                    it.peer.fullName.contains(searchQuery, ignoreCase = true) ||
                    it.peer.username.contains(searchQuery, ignoreCase = true) ||
                    it.lastMessage.content.contains(searchQuery, ignoreCase = true)
            }.sortedByDescending { it.lastMessage.createdAtMillis }
        }
    }

    val filteredPeople = remember(otherUsers, followingIds, followerIds, peopleFilter, searchQuery) {
        otherUsers.filter { u ->
            val matchesSearch = searchQuery.isBlank() ||
                u.fullName.contains(searchQuery, ignoreCase = true) ||
                u.username.contains(searchQuery, ignoreCase = true) ||
                u.department.contains(searchQuery, ignoreCase = true) ||
                u.role.contains(searchQuery, ignoreCase = true)
            val matchesFilter = when (peopleFilter) {
                "أتابعهم" -> followingIds.contains(u.id)
                "يتابعونني" -> followerIds.contains(u.id)
                "متبادل" -> followingIds.contains(u.id) && followerIds.contains(u.id)
                else -> true
            }
            matchesSearch && matchesFilter
        }
    }

    var selectedPreviewPeerId by remember { mutableStateOf<Long?>(null) }

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val isSplitFoldable = maxWidth >= 780.dp
        val previewPeer = remember(selectedPreviewPeerId, conversations, otherUsers) {
            otherUsers.firstOrNull { it.id == selectedPreviewPeerId }
                ?: conversations.firstOrNull()?.peer
                ?: otherUsers.firstOrNull()
        }

        Row(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 1280.dp)
        ) {
        Column(
            modifier = Modifier
                .weight(1.25f)
                .fillMaxSize()
        ) {
            // Header + Social Follow Counters
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "الرسائل الخاصة والمتابعة والاتصال",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "تواصل مباشر مع الأعضاء عبر المحادثات والرسائل الصوتية والمكالمات الصوتية والفيديو",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Follow & Network Stats Strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SocialStatPill(
                        label = "أتابعهم",
                        count = followingIds.size,
                        modifier = Modifier.weight(1f)
                    )
                    SocialStatPill(
                        label = "المتابعون",
                        count = followerIds.size,
                        modifier = Modifier.weight(1f)
                    )
                    SocialStatPill(
                        label = "الأعضاء",
                        count = otherUsers.size,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("ابحث بالاسم أو @username أو الرسائل...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            PrimaryTabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("المحادثات (${conversations.size})") },
                    icon = { Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(18.dp)) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("الأشخاص (${otherUsers.size})") },
                    icon = { Icon(Icons.Default.People, contentDescription = null, modifier = Modifier.size(18.dp)) }
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text("المكالمات (${callLogs.size})") },
                    icon = { Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(18.dp)) }
                )
            }

            when (selectedTab) {
                // TAB 0: Private Conversations Inbox
                0 -> {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (conversations.isEmpty()) {
                            item {
                                Surface(
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(18.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(22.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Filled.Chat,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(44.dp)
                                        )
                                        Text(
                                            text = "لا توجد محادثات خاصة بعد",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = if (otherUsers.isEmpty()) {
                                                "أنشئ حسابات لمستخدمين آخرين لتبدأ المراسلة الخاصة والمتابعة والاتصال الصوتي والفيديو بينهم."
                                            } else {
                                                "اختر أي مستخدم من تبويب «الأشخاص» لبدء محادثة خاصة أو اتصال صوتي أو فيديو مباشر."
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Button(
                                            onClick = {
                                                if (otherUsers.isEmpty()) onGoToCreateAccount() else selectedTab = 1
                                            }
                                        ) {
                                            Icon(
                                                if (otherUsers.isEmpty()) Icons.Default.PersonAdd else Icons.Default.People,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(if (otherUsers.isEmpty()) "إنشاء حساب مستخدم" else "استعراض الأشخاص")
                                        }
                                    }
                                }
                            }
                        } else {
                            items(conversations, key = { it.peer.id }) { item ->
                                Card(
                                    onClick = { onOpenDirectChat(item.peer.id) },
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(
                                        width = if (item.unreadCount > 0) 1.5.dp else 1.dp,
                                        color = if (item.unreadCount > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("dm_thread_${item.peer.id}")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        UserAvatarBadge(
                                            name = item.peer.fullName,
                                            colorIndex = item.peer.avatarColorIndex,
                                            size = 46.dp
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = item.peer.fullName,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = formatArabicDateTime(item.lastMessage.createdAtMillis),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = item.lastMessage.content,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                if (item.unreadCount > 0) {
                                                    Badge { Text(item.unreadCount.toString()) }
                                                }
                                            }
                                        }
                                        Row {
                                            IconButton(onClick = { onStartVoiceCall(item.peer) }) {
                                                Icon(
                                                    Icons.Default.Call,
                                                    contentDescription = "اتصال صوتي",
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                            IconButton(onClick = { onStartVideoCall(item.peer) }) {
                                                Icon(
                                                    Icons.Default.Videocam,
                                                    contentDescription = "اتصال فيديو",
                                                    tint = MaterialTheme.colorScheme.secondary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // TAB 1: People Directory & Follow / Unfollow / Chat / Direct Call
                1 -> {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("الكل", "أتابعهم", "يتابعونني", "متبادل").forEach { f ->
                                    FilterChip(
                                        selected = peopleFilter == f,
                                        onClick = { peopleFilter = f },
                                        label = { Text(f) }
                                    )
                                }
                            }
                        }

                        if (filteredPeople.isEmpty()) {
                            item {
                                Surface(
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(18.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(22.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.People,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(44.dp)
                                        )
                                        Text(
                                            text = if (otherUsers.isEmpty()) "لا يوجد مستخدمون آخرون بعد" else "لا توجد نتائج مطابقة",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "أضف حسابات للمدربين والمشاركين لتتمكن من متابعتهم ومراسلتهم والاتصال بهم صوتاً وفيديو.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Button(onClick = onGoToCreateAccount) {
                                            Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("إنشاء حساب مستخدم جديد")
                                        }
                                    }
                                }
                            }
                        } else {
                            items(filteredPeople, key = { it.id }) { person ->
                                val isFollowing = followingIds.contains(person.id)
                                val followsMe = followerIds.contains(person.id)
                                val followersCount = allFollows.count { it.followingId == person.id }
                                val followingCount = allFollows.count { it.followerId == person.id }

                                Card(
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            UserAvatarBadge(
                                                name = person.fullName,
                                                colorIndex = person.avatarColorIndex,
                                                size = 48.dp
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Text(
                                                        text = person.fullName,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    if (person.username.isNotBlank()) {
                                                        Text(
                                                            text = "@${person.username}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.primary
                                                        )
                                                    }
                                                }
                                                Text(
                                                    text = "${person.role} • ${person.department}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Text(
                                                    text = "متابعون: $followersCount • يتابع: $followingCount" +
                                                        if (isFollowing && followsMe) " • متابعة متبادلة"
                                                        else if (followsMe) " • يتابعك" else "",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }

                                        if (person.bio.isNotBlank()) {
                                            Text(
                                                text = person.bio,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (isFollowing) {
                                                OutlinedButton(
                                                    onClick = { onToggleFollow(person) },
                                                    modifier = Modifier.testTag("unfollow_btn_${person.id}")
                                                ) {
                                                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("متابَع")
                                                }
                                            } else {
                                                Button(
                                                    onClick = { onToggleFollow(person) },
                                                    modifier = Modifier.testTag("follow_btn_${person.id}")
                                                ) {
                                                    Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("متابعة")
                                                }
                                            }

                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                OutlinedButton(
                                                    onClick = { onOpenDirectChat(person.id) },
                                                    modifier = Modifier.testTag("chat_btn_${person.id}")
                                                ) {
                                                    Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("مراسلة")
                                                }
                                                IconButton(
                                                    onClick = { onStartVoiceCall(person) },
                                                    modifier = Modifier.testTag("voice_call_btn_${person.id}")
                                                ) {
                                                    Icon(
                                                        Icons.Default.Call,
                                                        contentDescription = "اتصال صوتي",
                                                        tint = MaterialTheme.colorScheme.primary
                                                    )
                                                }
                                                IconButton(
                                                    onClick = { onStartVideoCall(person) },
                                                    modifier = Modifier.testTag("video_call_btn_${person.id}")
                                                ) {
                                                    Icon(
                                                        Icons.Default.Videocam,
                                                        contentDescription = "اتصال فيديو",
                                                        tint = MaterialTheme.colorScheme.secondary
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // TAB 2: Direct Voice & Video Call History
                2 -> {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (callLogs.isEmpty()) {
                            item {
                                Surface(
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(18.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(22.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Default.Call, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(42.dp))
                                        Text("سجل المكالمات فارغ حالياً", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text(
                                            "ابدأ مكالمة صوتية أو مكالمة فيديو مباشرة مع أي مستخدم لتظهر هنا مع إمكانية إعادة الاتصال فوراً.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        } else {
                            items(callLogs, key = { it.id }) { call ->
                                val isOutgoing = call.callerId == myId
                                val peerName = if (isOutgoing) call.calleeName else call.callerName
                                Card(
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                imageVector = if (call.isVideo) Icons.Default.Videocam else Icons.Default.Call,
                                                contentDescription = null,
                                                tint = if (call.isVideo) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                                            )
                                            Column {
                                                Text(peerName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                                Text(
                                                    text = "${if (call.isVideo) "مكالمة فيديو" else "مكالمة صوتية"} • ${if (isOutgoing) "صادرة" else "واردة"} • ${call.roomCode}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Text(
                                                    text = formatArabicDateTime(call.createdAtMillis),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                        Row {
                                            IconButton(
                                                onClick = {
                                                    copyTextToClipboard(context, "رمز المكالمة", call.roomCode)
                                                    onMessage("تم نسخ رمز المكالمة: ${call.roomCode}")
                                                }
                                            ) {
                                                Icon(Icons.Default.ContentCopy, contentDescription = "نسخ رمز المكالمة")
                                            }
                                            IconButton(onClick = { onJoinCallRoom(call.roomCode, call.isVideo) }) {
                                                Icon(
                                                    imageVector = if (call.isVideo) Icons.Default.Videocam else Icons.Default.Call,
                                                    contentDescription = "الانضمام للمكالمة",
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                            IconButton(onClick = { onDeleteCallLog(call.id) }) {
                                                Icon(Icons.Default.DeleteOutline, contentDescription = "حذف السجل", tint = MaterialTheme.colorScheme.error)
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

        if (isSplitFoldable) {
            Surface(
                tonalElevation = 1.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .weight(0.9f)
                    .fillMaxSize()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "معاينة سريعة للتواصل (عرض الشاشة القابلة للطي)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (previewPeer != null) {
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    UserAvatarBadge(
                                        name = previewPeer.fullName,
                                        colorIndex = previewPeer.avatarColorIndex,
                                        size = 54.dp
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = previewPeer.fullName,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${previewPeer.statusEmoji} ${previewPeer.role} • ${previewPeer.department}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                if (previewPeer.bio.isNotBlank()) {
                                    Text(
                                        text = previewPeer.bio,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = { onOpenDirectChat(previewPeer.id) },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("فتح المحادثة")
                                    }
                                    OutlinedButton(onClick = { onStartVoiceCall(previewPeer) }) {
                                        Icon(Icons.Default.Call, contentDescription = "اتصال صوتي", modifier = Modifier.size(18.dp))
                                    }
                                    OutlinedButton(onClick = { onStartVideoCall(previewPeer) }) {
                                        Icon(Icons.Default.Videocam, contentDescription = "اتصال فيديو", modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    } else {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(Icons.Default.People, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(38.dp))
                                Text("مساحة التواصل السريع", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "اختر عضواً من القائمة لبدء دردشة خاصة مشفّرة أو مكالمة صوتية وفيديو مباشرة.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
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
private fun SocialStatPill(
    label: String,
    count: Int,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
