package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FolderShared
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.VideoCall
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Reply
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.VolunteerActivism
import com.example.data.local.AdCampaignEntity
import com.example.data.local.AdNetworkSettings
import com.example.data.local.AuditLogEntity
import com.example.data.local.ChannelEntity
import com.example.data.local.ContentReportEntity
import com.example.data.local.DonationChannelEntity
import com.example.data.local.DonationGoalSettings
import com.example.data.local.DonationPledgeEntity
import com.example.data.local.InviteLinkEntity
import com.example.data.local.LibraryFileEntity
import com.example.data.local.MeetingEntity
import com.example.data.local.RecordingEntity
import com.example.data.local.SupportTicketEntity
import com.example.data.local.UserEntity
import com.example.data.local.WorkspacePolicies
import com.example.media.LocalLibraryFileHelper
import com.example.meeting.JitsiHtmlBuilder
import com.example.ui.components.UserAvatarBadge
import com.example.ui.components.copyTextToClipboard
import com.example.ui.components.formatArabicDateTime
import com.example.ui.components.sharePlainReport
import com.example.ui.theme.SuccessGreen

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AdminConsoleScreen(
    currentUser: UserEntity?,
    users: List<UserEntity>,
    meetings: List<MeetingEntity>,
    channels: List<ChannelEntity>,
    libraryFiles: List<LibraryFileEntity>,
    recordings: List<RecordingEntity>,
    inviteLinks: List<InviteLinkEntity>,
    auditLogs: List<AuditLogEntity>,
    policies: WorkspacePolicies,
    snackbarHostState: SnackbarHostState,
    onClose: () -> Unit,
    onAdminCreateUser: (
        fullName: String,
        username: String,
        email: String,
        phone: String,
        password: String,
        role: String,
        department: String,
        onDone: () -> Unit
    ) -> Unit,
    onApproveUser: (UserEntity) -> Unit,
    onToggleUserActive: (UserEntity) -> Unit,
    onUpdateUserRole: (UserEntity, String) -> Unit,
    onUpdateUserPermissions: (UserEntity, Boolean, Boolean, Boolean, Boolean) -> Unit,
    onResetUserPassword: (UserEntity, String) -> Unit,
    onDeleteUser: (UserEntity) -> Unit,
    onUpdatePolicies: (WorkspacePolicies) -> Unit,
    onSendGlobalBroadcast: (title: String, message: String, pinInChannels: Boolean) -> Unit,
    onCreateInviteLink: (label: String, role: String, maxUses: Int, autoApprove: Boolean) -> Unit,
    onToggleInviteRevoked: (InviteLinkEntity) -> Unit,
    onDeleteInviteLink: (InviteLinkEntity) -> Unit,
    onUpdateChannelSettings: (ChannelEntity, Boolean, Int, Boolean, String) -> Unit,
    onDeleteChannel: (ChannelEntity) -> Unit,
    onDeleteMeeting: (Long) -> Unit,
    onClearAuditLogs: () -> Unit,
    adNetworkSettings: AdNetworkSettings = AdNetworkSettings(),
    adCampaigns: List<AdCampaignEntity> = emptyList(),
    onUpdateAdNetworkSettings: (AdNetworkSettings) -> Unit = {},
    onCreateAdCampaign: (String, String, String, String, String, String, String, String, Int, Int) -> Unit = { _, _, _, _, _, _, _, _, _, _ -> },
    onToggleAdCampaignActive: (AdCampaignEntity) -> Unit = {},
    onDeleteAdCampaign: (AdCampaignEntity) -> Unit = {},
    donationGoalSettings: DonationGoalSettings = DonationGoalSettings(),
    donationChannels: List<DonationChannelEntity> = emptyList(),
    donationPledges: List<DonationPledgeEntity> = emptyList(),
    onUpdateDonationGoalSettings: (DonationGoalSettings) -> Unit = {},
    onAddDonationChannel: (String, String, String, String, String, String) -> Unit = { _, _, _, _, _, _ -> },
    onToggleDonationChannelActive: (DonationChannelEntity) -> Unit = {},
    onDeleteDonationChannel: (Long) -> Unit = {},
    contentReports: List<ContentReportEntity> = emptyList(),
    onResolveContentReport: (ContentReportEntity, String, String, Boolean) -> Unit = { _, _, _, _ -> },
    onDeleteContentReport: (Long) -> Unit = {},
    supportTickets: List<SupportTicketEntity> = emptyList(),
    onReplySupportTicket: (SupportTicketEntity, String, String) -> Unit = { _, _, _ -> },
    onDeleteSupportTicket: (Long) -> Unit = {},
    meetingServerDomain: String = JitsiHtmlBuilder.DEFAULT_MEETING_SERVER_DOMAIN,
    onUpdateMeetingServerDomain: (String) -> Unit = {},
    onMessage: (String) -> Unit
) {
    BackHandler(onBack = onClose)

    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var userSearch by remember { mutableStateOf("") }
    var roleFilter by remember { mutableStateOf("الكل") }
    var showCreateUserDialog by remember { mutableStateOf(false) }
    var showCreateInviteDialog by remember { mutableStateOf(false) }
    var permissionsTargetUser by remember { mutableStateOf<UserEntity?>(null) }
    var resetPassTargetUser by remember { mutableStateOf<UserEntity?>(null) }

    // Global broadcast fields
    var broadcastTitle by remember { mutableStateOf("") }
    var broadcastBody by remember { mutableStateOf("") }
    var broadcastPin by remember { mutableStateOf(true) }

    val pendingUsers = remember(users) { users.filter { !it.isApproved } }
    val pendingReportsCount = remember(contentReports) { contentReports.count { it.status == "قيد المراجعة" } }
    val openTicketsCount = remember(supportTickets) { supportTickets.count { it.status != "تم الحل" } }
    val activeUsersCount = remember(users) { users.count { it.isActive && it.isApproved } }
    val totalStorageBytes = remember(libraryFiles, recordings) {
        libraryFiles.sumOf { it.fileSizeBytes } + recordings.sumOf { it.fileSizeBytes }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Default.AdminPanelSettings,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column {
                            Text(
                                text = "لوحة إدارة منصة مَدَى سَدْف",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "مساحة إدارية مستقلة • منفصلة عن الإعدادات الشخصية",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("admin_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                }
            )
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 980.dp)
            ) {
                PrimaryScrollableTabRow(
                    selectedTabIndex = selectedTab,
                    edgePadding = 12.dp
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text("نظرة عامة", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
                        icon = { Icon(Icons.Default.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = {
                            Text(
                                text = if (pendingUsers.isNotEmpty()) "الحسابات (${users.size} • ${pendingUsers.size})"
                                else "الحسابات (${users.size})",
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        icon = { Icon(Icons.Default.People, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    )
                    Tab(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        text = { Text("الدعوات والسياسات", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
                        icon = { Icon(Icons.Default.Policy, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    )
                    Tab(
                        selected = selectedTab == 3,
                        onClick = { selectedTab = 3 },
                        text = { Text("القنوات والسجل", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
                        icon = { Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    )
                    Tab(
                        selected = selectedTab == 4,
                        onClick = { selectedTab = 4 },
                        text = { Text("الإعلانات (${adCampaigns.size})", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
                        icon = { Icon(Icons.Default.Campaign, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    )
                    Tab(
                        selected = selectedTab == 5,
                        onClick = { selectedTab = 5 },
                        text = { Text("الدعم والتبرع", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
                        icon = { Icon(Icons.Default.VolunteerActivism, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    )
                    Tab(
                        selected = selectedTab == 6,
                        onClick = { selectedTab = 6 },
                        text = {
                            Text(
                                text = if (pendingReportsCount > 0) "البلاغات ($pendingReportsCount)" else "البلاغات",
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        icon = { Icon(Icons.Default.Flag, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    )
                    Tab(
                        selected = selectedTab == 7,
                        onClick = { selectedTab = 7 },
                        text = {
                            Text(
                                text = if (openTicketsCount > 0) "تذاكر الدعم ($openTicketsCount)" else "تذاكر الدعم",
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        icon = { Icon(Icons.Default.SupportAgent, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        modifier = Modifier.testTag("admin_support_tickets_tab")
                    )
                }

                when (selectedTab) {
                    // TAB 0: Executive Analytics + Global Broadcast + Meetings Oversight
                    0 -> {
                        LazyColumn(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    AdminStatCard(
                                        title = "المستخدمون النشطون",
                                        value = "$activeUsersCount / ${users.size}",
                                        subtitle = if (pendingUsers.isNotEmpty()) "${pendingUsers.size} بانتظار التفعيل" else "جميع الحسابات مفعلة",
                                        icon = Icons.Default.People,
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.weight(1f)
                                    )
                                    AdminStatCard(
                                        title = "الجلسات والاجتماعات",
                                        value = "${meetings.size} جلسة",
                                        subtitle = "${meetings.count { it.status == "جارٍ الآن" }} بث مباشر نشط",
                                        icon = Icons.Default.VideoCall,
                                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    AdminStatCard(
                                        title = "القنوات النشطة",
                                        value = "${channels.size} قناة",
                                        subtitle = "${channels.count { it.spaceType == "قناة تدريس" }} مساحة تدريس",
                                        icon = Icons.Default.Forum,
                                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.weight(1f)
                                    )
                                    AdminStatCard(
                                        title = "المكتبة والتسجيلات",
                                        value = "${libraryFiles.size + recordings.size} ملفاً",
                                        subtitle = "الحجم: ${LocalLibraryFileHelper.formatFileSize(totalStorageBytes)}",
                                        icon = Icons.Default.FolderShared,
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            if (pendingUsers.isNotEmpty()) {
                                item {
                                    Surface(
                                        color = MaterialTheme.colorScheme.errorContainer,
                                        shape = RoundedCornerShape(18.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(14.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "طلبات تسجيل بانتظار الموافقة (${pendingUsers.size})",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onErrorContainer
                                                )
                                                Text(
                                                    text = "راجع الطلبات الجديدة لتفعيل دخول الأعضاء للمنصة.",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onErrorContainer
                                                )
                                            }
                                            Button(onClick = { selectedTab = 1 }) {
                                                Text("مراجعة")
                                            }
                                        }
                                    }
                                }
                            }

                            // Global Broadcast Announcement Card
                            item {
                                Card(
                                    shape = RoundedCornerShape(20.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(Icons.Default.Campaign, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                            Text(
                                                text = "بث تعميم رسمي لجميع القنوات والمستخدمين",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        OutlinedTextField(
                                            value = broadcastTitle,
                                            onValueChange = { broadcastTitle = it },
                                            label = { Text("عنوان التعميم") },
                                            placeholder = { Text("مثال: موعد الدورة التدريبية الأسبوعية") },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        OutlinedTextField(
                                            value = broadcastBody,
                                            onValueChange = { broadcastBody = it },
                                            label = { Text("نص الإعلان العام") },
                                            minLines = 2,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("admin_broadcast_body")
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text("تثبيت الإعلان أعلى قناة البث الرسمية", style = MaterialTheme.typography.bodyMedium)
                                            Switch(checked = broadcastPin, onCheckedChange = { broadcastPin = it })
                                        }
                                        Button(
                                            onClick = {
                                                onSendGlobalBroadcast(broadcastTitle, broadcastBody, broadcastPin)
                                                broadcastTitle = ""
                                                broadcastBody = ""
                                            },
                                            enabled = broadcastBody.isNotBlank(),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("admin_broadcast_send")
                                        ) {
                                            Icon(Icons.Default.Campaign, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("إرسال البث العام الآن")
                                        }
                                    }
                                }
                            }

                            // Quick Meetings Moderation List
                            item {
                                Text(
                                    text = "إدارة الجلسات والغرف (${meetings.size})",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (meetings.isEmpty()) {
                                item {
                                    Text(
                                        text = "لا توجد غرف اجتماعات مسجلة حالياً.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            } else {
                                items(meetings.take(8), key = { it.id }) { m ->
                                    Card(
                                        shape = RoundedCornerShape(16.dp),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(12.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(m.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                                Text(
                                                    "${m.roomCode} • ${m.status} • المضيف: ${m.hostName}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            IconButton(onClick = { onDeleteMeeting(m.id) }) {
                                                Icon(
                                                    Icons.Default.DeleteOutline,
                                                    contentDescription = "حذف الاجتماع",
                                                    tint = MaterialTheme.colorScheme.error
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // TAB 1: User Accounts, Pending Approvals, Roles & Granular Permissions
                    1 -> {
                        val filteredUsers = remember(users, userSearch, roleFilter) {
                            users.filter { u ->
                                val matchesSearch = userSearch.isBlank() ||
                                    u.fullName.contains(userSearch, ignoreCase = true) ||
                                    u.email.contains(userSearch, ignoreCase = true) ||
                                    u.username.contains(userSearch, ignoreCase = true)
                                val matchesRole = when (roleFilter) {
                                    "الكل" -> true
                                    "بانتظار الموافقة" -> !u.isApproved
                                    "موقوف" -> !u.isActive
                                    else -> u.role == roleFilter
                                }
                                matchesSearch && matchesRole
                            }
                        }

                        LazyColumn(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = userSearch,
                                        onValueChange = { userSearch = it },
                                        placeholder = { Text("بحث بالاسم أو البريد أو @username...") },
                                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Button(
                                        onClick = { showCreateUserDialog = true },
                                        modifier = Modifier.testTag("admin_add_user_button")
                                    ) {
                                        Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("حساب جديد")
                                    }
                                }
                            }

                            item {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("الكل", "بانتظار الموافقة", "مدير", "مشرف", "مدرب", "مشارك", "موقوف").forEach { f ->
                                        FilterChip(
                                            selected = roleFilter == f,
                                            onClick = { roleFilter = f },
                                            label = { Text(f) }
                                        )
                                    }
                                }
                            }

                            items(filteredUsers, key = { it.id }) { user ->
                                val isSelf = user.id == currentUser?.id
                                AdminUserCard(
                                    user = user,
                                    isSelf = isSelf,
                                    canDelete = users.size > 1 && !isSelf,
                                    onApprove = { onApproveUser(user) },
                                    onToggleActive = { onToggleUserActive(user) },
                                    onChangeRole = { newRole -> onUpdateUserRole(user, newRole) },
                                    onOpenPermissions = { permissionsTargetUser = user },
                                    onOpenResetPassword = { resetPassTargetUser = user },
                                    onDelete = { onDeleteUser(user) }
                                )
                            }
                        }
                    }

                    // TAB 2: Revocable Invite Links + App Governance Policies + Meeting Server
                    2 -> {
                        var customServerDraft by remember(meetingServerDomain) {
                            mutableStateOf(meetingServerDomain)
                        }
                        LazyColumn(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            item {
                                Card(
                                    shape = RoundedCornerShape(20.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.Dns,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                            Column {
                                                Text(
                                                    text = "خادم الاجتماعات والبث المرئي",
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = "الخادم النشط: $meetingServerDomain — يوصى بالخوادم المفتوحة بدون تسجيل مشرف",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            JitsiHtmlBuilder.OPEN_SERVER_PRESETS.forEach { preset ->
                                                val isSelected = meetingServerDomain.equals(preset.domain, ignoreCase = true)
                                                FilterChip(
                                                    selected = isSelected,
                                                    onClick = {
                                                        customServerDraft = preset.domain
                                                        onUpdateMeetingServerDomain(preset.domain)
                                                    },
                                                    label = {
                                                        Text("${preset.labelAr} (${preset.domain})")
                                                    }
                                                )
                                            }
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            OutlinedTextField(
                                                value = customServerDraft,
                                                onValueChange = { customServerDraft = it },
                                                label = { Text("نطاق خادم مخصص") },
                                                placeholder = { Text("meet.ffmuc.net") },
                                                singleLine = true,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("admin_meeting_server_input")
                                            )
                                            Button(
                                                onClick = { onUpdateMeetingServerDomain(customServerDraft) },
                                                modifier = Modifier.testTag("admin_save_meeting_server_button")
                                            ) {
                                                Text("حفظ")
                                            }
                                        }
                                    }
                                }
                            }

                            item {
                                Card(
                                    shape = RoundedCornerShape(20.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Text(
                                            text = "سياسات التسجيل والأمان العامة",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        PolicyToggleRow(
                                            title = "السماح بإنشاء حسابات جديدة ذاتياً",
                                            subtitle = "عند إيقافه لا يمكن التسجيل إلا عبر رمز دعوة من الإدارة",
                                            checked = policies.allowSelfRegistration,
                                            onCheckedChange = {
                                                onUpdatePolicies(policies.copy(allowSelfRegistration = it))
                                            }
                                        )
                                        PolicyToggleRow(
                                            title = "طلب موافقة المدير للحسابات الجديدة",
                                            subtitle = "تُوضع الحسابات الجديدة في قائمة المراجعة قبل تفعيل دخولها",
                                            checked = policies.requireAdminApproval,
                                            onCheckedChange = {
                                                onUpdatePolicies(policies.copy(requireAdminApproval = it))
                                            }
                                        )
                                        PolicyToggleRow(
                                            title = "فرض رمز مرور تلقائي لغرف الاجتماعات",
                                            subtitle = "توليد كلمة مرور حماية تلقائية لكل اجتماع جديد",
                                            checked = policies.defaultRequirePasscode,
                                            onCheckedChange = {
                                                onUpdatePolicies(policies.copy(defaultRequirePasscode = it))
                                            }
                                        )
                                        PolicyToggleRow(
                                            title = "السماح بالانضمام عبر بوابة الويب",
                                            subtitle = "تفعيل وصول المشاركين عبر المتصفح دون تثبيت التطبيق",
                                            checked = policies.allowGuestWebJoin,
                                            onCheckedChange = {
                                                onUpdatePolicies(policies.copy(allowGuestWebJoin = it))
                                            }
                                        )
                                        PolicyToggleRow(
                                            title = "تصفية الروابط المزعجة في القنوات والمجموعات",
                                            subtitle = "حماية المجموعات الكبيرة بمنع نشر الروابط الخارجية من غير المشرفين",
                                            checked = policies.filterChannelSpamLinks,
                                            onCheckedChange = {
                                                onUpdatePolicies(policies.copy(filterChannelSpamLinks = it))
                                            }
                                        )
                                    }
                                }
                            }

                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "روابط ورموز الدعوة المؤقتة",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "أنشئ رموز دعوة محدودة العدد بدور تلقائي وقابلة للإلغاء فوراً",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Button(
                                        onClick = { showCreateInviteDialog = true },
                                        modifier = Modifier.testTag("admin_create_invite_button")
                                    ) {
                                        Icon(Icons.Default.Link, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("رمز دعوة")
                                    }
                                }
                            }

                            if (inviteLinks.isEmpty()) {
                                item {
                                    Surface(
                                        color = MaterialTheme.colorScheme.surface,
                                        shape = RoundedCornerShape(16.dp),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "لم يتم إنشاء روابط دعوة بعد. اضغط على «رمز دعوة» لتوليد رمز مخصص للمتدربين أو المدربين.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(16.dp)
                                        )
                                    }
                                }
                            } else {
                                items(inviteLinks, key = { it.id }) { link ->
                                    Card(
                                        shape = RoundedCornerShape(18.dp),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                        border = BorderStroke(
                                            1.dp,
                                            if (link.isRevoked) MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
                                            else MaterialTheme.colorScheme.outlineVariant
                                        )
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(link.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                                    Text(
                                                        text = "${link.code} • الدور: ${link.assignedRole} • الاستخدام: ${link.usedCount}/${link.maxUses}",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = if (link.isRevoked) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                                    )
                                                }
                                                Row {
                                                    IconButton(onClick = {
                                                        copyTextToClipboard(context, "رمز دعوة مَدَى سَدْف", link.code)
                                                        onMessage("تم نسخ رمز الدعوة: ${link.code}")
                                                    }) {
                                                        Icon(Icons.Default.ContentCopy, contentDescription = "نسخ الرمز")
                                                    }
                                                    IconButton(onClick = {
                                                        sharePlainReport(
                                                            context,
                                                            "دعوة للانضمام لمنصة مَدَى سَدْف",
                                                            "دعوة رسمية للانضمام إلى منصة مَدَى سَدْف (${link.label})\nرمز الدعوة: ${link.code}\nالدور المخصص: ${link.assignedRole}"
                                                        )
                                                    }) {
                                                        Icon(Icons.Default.Share, contentDescription = "مشاركة الدعوة")
                                                    }
                                                }
                                            }
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                OutlinedButton(onClick = { onToggleInviteRevoked(link) }) {
                                                    Text(if (link.isRevoked) "إعادة التفعيل" else "إلغاء الصلاحية")
                                                }
                                                IconButton(onClick = { onDeleteInviteLink(link) }) {
                                                    Icon(
                                                        Icons.Default.DeleteOutline,
                                                        contentDescription = "حذف الرابط",
                                                        tint = MaterialTheme.colorScheme.error
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // TAB 3: Channels Moderation (Broadcast & Slow Mode) + Audit Logs
                    3 -> {
                        LazyColumn(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            item {
                                Text(
                                    text = "إدارة القنوات وضوابط النشر (${channels.size})",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            items(channels, key = { it.id }) { ch ->
                                Card(
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "#${ch.name} (${ch.folderTag})",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = ch.description.ifBlank { ch.category },
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            if (channels.size > 1) {
                                                IconButton(onClick = { onDeleteChannel(ch) }) {
                                                    Icon(
                                                        Icons.Default.DeleteOutline,
                                                        contentDescription = "حذف القناة",
                                                        tint = MaterialTheme.colorScheme.error
                                                    )
                                                }
                                            }
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text("وضع البث فقط (المشرفون ينشرون فقط)", style = MaterialTheme.typography.bodySmall)
                                            Switch(
                                                checked = ch.isBroadcastOnly,
                                                onCheckedChange = { broadcast ->
                                                    onUpdateChannelSettings(ch, broadcast, ch.slowModeSeconds, ch.isPrivate, ch.folderTag)
                                                }
                                            )
                                        }

                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(Icons.Default.Speed, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                                            Text("الوضع البطيء:", style = MaterialTheme.typography.labelMedium)
                                        }
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            listOf(0 to "إيقاف", 10 to "10 ثوانٍ", 30 to "30 ثانية", 60 to "دقيقة").forEach { (sec, lbl) ->
                                                FilterChip(
                                                    selected = ch.slowModeSeconds == sec,
                                                    onClick = {
                                                        onUpdateChannelSettings(ch, ch.isBroadcastOnly, sec, ch.isPrivate, ch.folderTag)
                                                    },
                                                    label = { Text(lbl) }
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            item {
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "سجل نشاط الإدارة (${auditLogs.size})",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (auditLogs.isNotEmpty()) {
                                        TextButton(onClick = onClearAuditLogs) {
                                            Text("مسح السجل")
                                        }
                                    }
                                }
                            }

                            if (auditLogs.isEmpty()) {
                                item {
                                    Text(
                                        text = "لا توجد أحداث مسجلة في سجل الإدارة حتى الآن.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            } else {
                                items(auditLogs, key = { it.id }) { log ->
                                    Surface(
                                        color = MaterialTheme.colorScheme.surface,
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = "${log.actionTitle} • ${log.category}",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                                Text(
                                                    text = formatArabicDateTime(log.createdAtMillis),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Text(
                                                text = "${log.actorName}: ${log.details}",
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // TAB 4: Ads Management (Custom + External Networks)
                    4 -> AdminAdsManagementTab(
                        adSettings = adNetworkSettings,
                        campaigns = adCampaigns,
                        onUpdateSettings = onUpdateAdNetworkSettings,
                        onCreateCampaign = onCreateAdCampaign,
                        onToggleCampaignActive = onToggleAdCampaignActive,
                        onDeleteCampaign = onDeleteAdCampaign,
                        modifier = Modifier.weight(1f)
                    )

                    // TAB 5: Donations & Community Support (Sadaf-style)
                    5 -> AdminDonationsManagementTab(
                        goalSettings = donationGoalSettings,
                        channels = donationChannels,
                        pledges = donationPledges,
                        onUpdateGoalSettings = onUpdateDonationGoalSettings,
                        onAddChannel = onAddDonationChannel,
                        onToggleChannelActive = onToggleDonationChannelActive,
                        onDeleteChannel = onDeleteDonationChannel,
                        modifier = Modifier.weight(1f)
                    )

                    // TAB 6: UGC Content Reports & Community Safety Moderation
                    6 -> AdminContentReportsTab(
                        reports = contentReports,
                        onResolveReport = onResolveContentReport,
                        onDeleteReport = onDeleteContentReport,
                        modifier = Modifier.weight(1f)
                    )

                    // TAB 7: Incoming Support Tickets Management (isolated from Personal Account Settings)
                    else -> AdminSupportTicketsTab(
                        tickets = supportTickets,
                        onReplyTicket = onReplySupportTicket,
                        onDeleteTicket = onDeleteSupportTicket,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }

    if (showCreateUserDialog) {
        AdminCreateUserDialog(
            onDismiss = { showCreateUserDialog = false },
            onConfirm = { name, handle, email, phone, pass, role, dept ->
                onAdminCreateUser(name, handle, email, phone, pass, role, dept) {
                    showCreateUserDialog = false
                }
            }
        )
    }

    if (showCreateInviteDialog) {
        CreateInviteLinkDialog(
            onDismiss = { showCreateInviteDialog = false },
            onConfirm = { label, role, maxUses, autoApprove ->
                showCreateInviteDialog = false
                onCreateInviteLink(label, role, maxUses, autoApprove)
            }
        )
    }

    permissionsTargetUser?.let { target ->
        UserPermissionsDialog(
            user = target,
            onDismiss = { permissionsTargetUser = null },
            onSave = { m, b, f, mod ->
                permissionsTargetUser = null
                onUpdateUserPermissions(target, m, b, f, mod)
            }
        )
    }

    resetPassTargetUser?.let { target ->
        ResetPasswordDialog(
            user = target,
            onDismiss = { resetPassTargetUser = null },
            onConfirm = { newPass ->
                resetPassTargetUser = null
                onResetUserPassword(target, newPass)
            }
        )
    }
}

@Composable
private fun AdminContentReportsTab(
    reports: List<ContentReportEntity>,
    onResolveReport: (ContentReportEntity, String, String, Boolean) -> Unit,
    onDeleteReport: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        Icons.Default.Flag,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "مركز مراجعة بلاغات المحتوى والأمان المجتمعي",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "تظهر هنا البلاغات الواردة من الأعضاء حول المنشورات أو الحالات أو الرسائل أو الحسابات لاتخاذ إجراء فوري.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        if (reports.isEmpty()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(40.dp)
                        )
                        Text(
                            text = "لا توجد بلاغات محتوى حالياً",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "المجتمع آمن ولا توجد عناصر بانتظار المراجعة.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(reports, key = { it.id }) { report ->
                val isPending = report.status == "قيد المراجعة"
                val typeLabel = when (report.targetType) {
                    "post", "منشور" -> "منشور قناة"
                    "story", "حالة" -> "حالة يومية"
                    "message", "رسالة" -> "رسالة خاصة"
                    "user", "مستخدم" -> "حساب مستخدم"
                    else -> report.targetType
                }
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(
                        width = if (isPending) 1.5.dp else 1.dp,
                        color = if (isPending) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_report_card_${report.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    color = if (isPending) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = "$typeLabel • ${report.status}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isPending) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                                Text(
                                    text = formatArabicDateTime(report.createdAtMillis),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { onDeleteReport(report.id) }) {
                                Icon(
                                    Icons.Default.DeleteOutline,
                                    contentDescription = "إزالة البلاغ من السجل",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Text(
                            text = "السبب: ${report.reason}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "المُبلِّغ: ${report.reporterName} • صاحب المحتوى: ${report.targetOwnerName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (report.contentSnippet.isNotBlank()) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = report.contentSnippet,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                        if (report.adminNotes.isNotBlank()) {
                            Text(
                                text = "ملاحظة الإدارة: ${report.adminNotes}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        if (isPending) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val canTakeAction = report.targetType in listOf("post", "story", "message", "user", "منشور", "حالة", "رسالة", "مستخدم")
                                if (canTakeAction) {
                                    val isUserReport = report.targetType in listOf("user", "مستخدم")
                                    Button(
                                        onClick = {
                                            onResolveReport(
                                                report,
                                                "تم الحذف",
                                                if (isUserReport) "تم تجميد الحساب المخالف بواسطة الإدارة" else "تم حذف المحتوى المخالف بواسطة الإدارة",
                                                true
                                            )
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(if (isUserReport) "تجميد الحساب" else "حذف المحتوى")
                                    }
                                }
                                OutlinedButton(
                                    onClick = {
                                        onResolveReport(report, "تم التجاهل", "تمت المراجعة ولم يثبت وجود مخالفة", false)
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("إغلاق وتجاهل")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminSupportTicketsTab(
    tickets: List<SupportTicketEntity>,
    onReplyTicket: (SupportTicketEntity, String, String) -> Unit,
    onDeleteTicket: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var replyingTicket by remember { mutableStateOf<SupportTicketEntity?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        Icons.Default.SupportAgent,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "إدارة تذاكر الدعم الفني الواردة (${tickets.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "تابع استفسارات وطلبات الصلاحيات الواردة من الأعضاء والرد عليها من مساحة الإدارة المستقلة.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        if (tickets.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "لا توجد تذاكر دعم فني واردة حالياً.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            }
        } else {
            items(tickets, key = { it.id }) { ticket ->
                val isResolved = ticket.status == "تم الحل"
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(
                        1.dp,
                        if (isResolved) MaterialTheme.colorScheme.outlineVariant else MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_ticket_card_${ticket.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = ticket.subject,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                color = if (isResolved) SuccessGreen.copy(alpha = 0.16f) else MaterialTheme.colorScheme.secondaryContainer,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = ticket.status,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isResolved) SuccessGreen else MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Text(
                            text = "${ticket.category} • ${ticket.userName} • ${formatArabicDateTime(ticket.createdAtMillis)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = ticket.message,
                            style = MaterialTheme.typography.bodySmall
                        )
                        if (ticket.adminReply.isNotBlank()) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "رد الإدارة: ${ticket.adminReply}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(onClick = { replyingTicket = ticket }) {
                                Icon(Icons.Default.Reply, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("رد وتحديث الحالة")
                            }
                            IconButton(onClick = { onDeleteTicket(ticket.id) }) {
                                Icon(
                                    Icons.Default.DeleteOutline,
                                    contentDescription = "حذف التذكرة",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    replyingTicket?.let { target ->
        var replyText by remember { mutableStateOf(target.adminReply) }
        var status by remember { mutableStateOf(target.status) }
        AlertDialog(
            onDismissRequest = { replyingTicket = null },
            title = { Text("الرد الإداري على التذكرة", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(target.subject, fontWeight = FontWeight.SemiBold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("مفتوحة", "قيد المعالجة", "تم الحل").forEach { st ->
                            FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st) })
                        }
                    }
                    OutlinedTextField(
                        value = replyText,
                        onValueChange = { replyText = it },
                        label = { Text("نص الرد للعضو") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onReplyTicket(target, replyText, status)
                        replyingTicket = null
                    }
                ) { Text("حفظ الرد") }
            },
            dismissButton = {
                TextButton(onClick = { replyingTicket = null }) { Text("إلغاء") }
            }
        )
    }
}

@Composable
private fun AdminStatCard(
    title: String,
    value: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    subtitle: String? = null
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor, contentColor = contentColor),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = contentColor.copy(alpha = 0.88f),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = contentColor.copy(alpha = 0.78f),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminUserCard(
    user: UserEntity,
    isSelf: Boolean,
    canDelete: Boolean,
    onApprove: () -> Unit,
    onToggleActive: () -> Unit,
    onChangeRole: (String) -> Unit,
    onOpenPermissions: () -> Unit,
    onOpenResetPassword: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (!user.isApproved) 1.5.dp else 1.dp,
            color = when {
                !user.isApproved -> MaterialTheme.colorScheme.error
                !user.isActive -> MaterialTheme.colorScheme.outline
                else -> MaterialTheme.colorScheme.outlineVariant
            }
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    UserAvatarBadge(name = user.fullName, colorIndex = user.avatarColorIndex, size = 42.dp)
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(user.fullName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            if (user.username.isNotBlank()) {
                                Text(
                                    "@${user.username}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Text(
                            "${user.email} • ${user.department}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        val statusLabel = when {
                            !user.isApproved -> "بانتظار موافقة الإدارة"
                            !user.isActive -> "حساب موقوف / مجمّد"
                            else -> "نشط • ${user.role}"
                        }
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = when {
                                !user.isApproved || !user.isActive -> MaterialTheme.colorScheme.error
                                else -> MaterialTheme.colorScheme.primary
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Row {
                    IconButton(onClick = onOpenPermissions) {
                        Icon(Icons.Default.Security, contentDescription = "صلاحيات تفصيلية", tint = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = onOpenResetPassword) {
                        Icon(Icons.Default.LockReset, contentDescription = "إعادة تعيين كلمة المرور")
                    }
                    if (canDelete) {
                        IconButton(onClick = onDelete) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "حذف الحساب", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }

            if (!user.isApproved) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = onApprove) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("موافقة وتفعيل")
                    }
                    if (canDelete) {
                        OutlinedButton(onClick = onDelete) { Text("رفض وحذف") }
                    }
                }
            } else {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("مدير", "مشرف", "مدرب", "مشارك").forEach { role ->
                        FilterChip(
                            selected = user.role == role,
                            onClick = { if (user.role != role) onChangeRole(role) },
                            label = { Text(role) }
                        )
                    }
                }
                if (!isSelf) {
                    OutlinedButton(onClick = onToggleActive) {
                        Icon(
                            if (user.isActive) Icons.Default.Block else Icons.Default.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (user.isActive) "تجميد الحساب مؤقتاً" else "إعادة تفعيل الحساب")
                    }
                }
            }
        }
    }
}

@Composable
private fun PolicyToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminCreateUserDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String, String, String, String, String, String) -> Unit
) {
    var fullName by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var department by remember { mutableStateOf("") }
    var role by remember { mutableStateOf("مدرب") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("إنشاء حساب مستخدم جديد (بواسطة الإدارة)", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("الاسم الكامل") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = username, onValueChange = { username = it }, label = { Text("اسم المستخدم (@username)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("البريد الإلكتروني") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("رقم الهاتف (اختياري)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("كلمة المرور الأولية (4 أحرف فأكثر)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(value = department, onValueChange = { department = it }, label = { Text("القسم / التخصص") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("مشارك", "مدرب", "مشرف", "مدير").forEach { r ->
                        FilterChip(selected = role == r, onClick = { role = r }, label = { Text(r) })
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(fullName, username, email, phone, password, role, department) },
                enabled = fullName.isNotBlank() && email.contains("@") && password.length >= 4
            ) { Text("إنشاء الحساب") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreateInviteLinkDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String, Int, Boolean) -> Unit
) {
    var label by remember { mutableStateOf("دفعة المتدربين الجديدة") }
    var role by remember { mutableStateOf("مشارك") }
    var maxUsesText by remember { mutableStateOf("30") }
    var autoApprove by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("إنشاء رمز دعوة مؤقت", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("وصف الدعوة") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = maxUsesText, onValueChange = { maxUsesText = it.filter(Char::isDigit) }, label = { Text("الحد الأقصى لعدد المستخدمين") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("مشارك", "مدرب", "مشرف").forEach { r ->
                        FilterChip(selected = role == r, onClick = { role = r }, label = { Text(r) })
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("موافقة فورية تلقائية عند التسجيل", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = autoApprove, onCheckedChange = { autoApprove = it })
                }
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(label, role, maxUsesText.toIntOrNull() ?: 25, autoApprove) }) {
                Icon(Icons.Default.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("توليد الرمز")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}

@Composable
private fun UserPermissionsDialog(
    user: UserEntity,
    onDismiss: () -> Unit,
    onSave: (Boolean, Boolean, Boolean, Boolean) -> Unit
) {
    var canCreateMeetings by remember { mutableStateOf(user.canCreateMeetings) }
    var canBroadcastChannels by remember { mutableStateOf(user.canBroadcastChannels) }
    var canManageFiles by remember { mutableStateOf(user.canManageFiles) }
    var canModerateChat by remember { mutableStateOf(user.canModerateChat) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("صلاحيات: ${user.fullName}", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                PolicyToggleRow("إنشاء وجدولة الاجتماعات", "السماح بإنشاء غرف فيديو جديدة", canCreateMeetings) { canCreateMeetings = it }
                PolicyToggleRow("النشر في قنوات البث", "السماح بالبث في القنوات الرسمية", canBroadcastChannels) { canBroadcastChannels = it }
                PolicyToggleRow("إدارة المكتبة والشرائح", "رفع وإنشاء وحذف كتب وملفات المكتبة", canManageFiles) { canManageFiles = it }
                PolicyToggleRow("إشراف الدردشة وتثبيت الرسائل", "تثبيت وحذف المنشورات وإدارة الجلسات", canModerateChat) { canModerateChat = it }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(canCreateMeetings, canBroadcastChannels, canManageFiles, canModerateChat) }) {
                Text("حفظ الصلاحيات")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}

@Composable
private fun ResetPasswordDialog(
    user: UserEntity,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var newPass by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("إعادة تعيين كلمة المرور", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("تعيين كلمة مرور جديدة لحساب ${user.fullName} (${user.email})", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(
                    value = newPass,
                    onValueChange = { newPass = it },
                    label = { Text("كلمة المرور الجديدة (4 أحرف فأكثر)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(newPass) }, enabled = newPass.length >= 4) { Text("تحديث") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}
