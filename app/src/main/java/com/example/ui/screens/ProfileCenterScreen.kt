package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.InstallDesktop
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Verified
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.AccentPalette
import com.example.data.local.ActiveSessionEntity
import com.example.data.local.AppearanceSettings
import com.example.data.local.BlockedUserEntity
import com.example.data.local.SecuritySettings
import com.example.data.local.SupportTicketEntity
import com.example.data.local.ThemeMode
import com.example.data.local.UserEntity
import com.example.ui.components.UserAvatarBadge
import com.example.ui.components.copyTextToClipboard
import com.example.ui.theme.AvatarColors
import com.example.ui.theme.SuccessGreen

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProfileCenterScreen(
    user: UserEntity,
    followingCount: Int,
    followersCount: Int,
    meetingsCount: Int,
    appearanceSettings: AppearanceSettings,
    securitySettings: SecuritySettings,
    notificationsEnabled: Boolean,
    activeSessions: List<ActiveSessionEntity>,
    supportTickets: List<SupportTicketEntity>,
    snackbarHostState: SnackbarHostState,
    onClose: () -> Unit,
    onUpdateExtendedProfile: (
        fullName: String,
        username: String,
        department: String,
        phone: String,
        bio: String,
        statusEmoji: String,
        statusText: String,
        customLabel: String,
        avatarColorIndex: Int
    ) -> Unit,
    onUpdatePrivacy: (phone: String, lastSeen: String, calls: String, groups: String) -> Unit,
    onUpdateMessagingAndStoriesPrivacy: (messages: String, stories: String) -> Unit = { _, _ -> },
    onUpdateTwoStep: (Boolean, String) -> Unit,
    onRegenerateFingerprint: () -> Unit,
    onSetAppLockPin: (String) -> Unit,
    onDisableAppLock: () -> Unit,
    onLockAppNow: () -> Unit,
    onToggleEncryptPrivateChats: (Boolean) -> Unit,
    onToggleScreenPrivacy: (Boolean) -> Unit,
    onTerminateSession: (Long) -> Unit,
    onTerminateOtherSessions: () -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetPalette: (AccentPalette) -> Unit,
    onSetFontScale: (Float) -> Unit,
    onSetHighContrast: (Boolean) -> Unit,
    onSetCompactDensity: (Boolean) -> Unit,
    onSetNotificationsEnabled: (Boolean) -> Unit,
    onSubmitTicket: (subject: String, category: String, message: String) -> Unit,
    onDeleteTicket: (Long) -> Unit,
    onOpenWebInstallPortal: () -> Unit,
    onOpenDonationsHub: () -> Unit = {},
    onDeleteAccountPermanently: () -> Unit = {},
    isEmbeddedTab: Boolean = false,
    blockedUsers: List<BlockedUserEntity> = emptyList(),
    onUnblockUser: (Long) -> Unit = {},
    onSignOut: () -> Unit = {},
    onOpenAdminConsole: (() -> Unit)? = null,
    onMessage: (String) -> Unit
) {
    if (!isEmbeddedTab) {
        BackHandler(onBack = onClose)
    }

    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var showEditDialog by remember { mutableStateOf(false) }

    val tabs = listOf(
        "الملف الشخصي",
        "الأمان والخصوصية",
        "المظهر والتنبيهات",
        "الدعم والمساعدة"
    )

    Scaffold(
        contentWindowInsets = if (isEmbeddedTab) WindowInsets(0, 0, 0, 0) else WindowInsets.safeDrawing,
        snackbarHost = { if (!isEmbeddedTab) SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = if (isEmbeddedTab) "حسابي والإعدادات" else "الملف الشخصي والإعدادات",
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (user.username.isNotBlank()) "@${user.username}" else user.email,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                navigationIcon = {
                    if (!isEmbeddedTab) {
                        IconButton(
                            onClick = onClose,
                            modifier = Modifier.testTag("profile_center_back_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "العودة")
                        }
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showEditDialog = true },
                        modifier = Modifier.testTag("profile_center_edit_button")
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = "تعديل الملف الشخصي")
                    }
                    if (isEmbeddedTab) {
                        IconButton(
                            onClick = onSignOut,
                            modifier = Modifier.testTag("profile_sign_out_icon")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.Logout,
                                contentDescription = "تسجيل الخروج",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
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
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 920.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Rich Profile Hero Banner
                item {
                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        Brush.linearGradient(
                                            listOf(
                                                MaterialTheme.colorScheme.primary,
                                                MaterialTheme.colorScheme.tertiary
                                            )
                                        )
                                    )
                                    .padding(18.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    UserAvatarBadge(
                                        name = user.fullName,
                                        colorIndex = user.avatarColorIndex,
                                        size = 64.dp
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = user.fullName,
                                                style = MaterialTheme.typography.titleLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White
                                            )
                                            if (user.role == "مدير" || user.role == "مشرف" || user.twoStepEnabled) {
                                                Icon(
                                                    Icons.Default.Verified,
                                                    contentDescription = "حساب موثق",
                                                    tint = Color(0xFFFFE5B5),
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = "${user.statusEmoji} ${user.statusText}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color.White.copy(alpha = 0.92f)
                                        )
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            ProfilePillBadge(user.role)
                                            if (user.customLabel.isNotBlank()) {
                                                ProfilePillBadge("🏷️ ${user.customLabel}")
                                            }
                                            if (securitySettings.encryptPrivateChats) {
                                                ProfilePillBadge("🔐 مشفّر")
                                            }
                                        }
                                    }
                                }
                            }

                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (user.bio.isNotBlank()) {
                                    Text(
                                        text = user.bio,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    ProfileMetricBox("أتابعهم", followingCount.toString(), Modifier.weight(1f))
                                    ProfileMetricBox("المتابعون", followersCount.toString(), Modifier.weight(1f))
                                    ProfileMetricBox("الاجتماعات", meetingsCount.toString(), Modifier.weight(1f))
                                }

                                if (user.username.isNotBlank()) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 6.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column {
                                                Text(
                                                    "معرّف الحساب العام",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Text(
                                                    "@${user.username}",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    copyTextToClipboard(context, "معرّف مَدَى سَدْف", "@${user.username}")
                                                    onMessage("تم نسخ المعرّف @${user.username}")
                                                }
                                            ) {
                                                Icon(Icons.Default.ContentCopy, contentDescription = "نسخ المعرّف")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Profile Category Tabs
                item {
                    PrimaryScrollableTabRow(
                        selectedTabIndex = selectedTab,
                        edgePadding = 0.dp
                    ) {
                        tabs.forEachIndexed { index, title ->
                            Tab(
                                selected = selectedTab == index,
                                onClick = { selectedTab = index },
                                text = {
                                    Text(
                                        text = title,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.testTag("profile_tab_$index")
                            )
                        }
                    }
                }

                // Active Tab Body
                item {
                    when (selectedTab) {
                        0 -> ProfilePersonalTabContent(
                            user = user,
                            blockedUsers = blockedUsers,
                            onUnblockUser = onUnblockUser,
                            onSignOut = onSignOut,
                            onEditProfile = { showEditDialog = true },
                            onOpenWebInstallPortal = onOpenWebInstallPortal,
                            onOpenAdminConsole = if (user.role == "مدير") onOpenAdminConsole else null
                        )

                        1 -> SecurityPrivacyTabContent(
                            user = user,
                            securitySettings = securitySettings,
                            activeSessions = activeSessions,
                            onSetAppLockPin = onSetAppLockPin,
                            onDisableAppLock = onDisableAppLock,
                            onLockAppNow = onLockAppNow,
                            onToggleEncryptPrivateChats = onToggleEncryptPrivateChats,
                            onToggleScreenPrivacy = onToggleScreenPrivacy,
                            onRegenerateFingerprint = onRegenerateFingerprint,
                            onUpdateTwoStep = onUpdateTwoStep,
                            onUpdatePrivacy = onUpdatePrivacy,
                            onUpdateMessagingAndStoriesPrivacy = onUpdateMessagingAndStoriesPrivacy,
                            onTerminateSession = onTerminateSession,
                            onTerminateOtherSessions = onTerminateOtherSessions,
                            onDeleteAccountPermanently = onDeleteAccountPermanently,
                            onMessage = onMessage
                        )

                        2 -> AppearanceAccessibilityTabContent(
                            appearance = appearanceSettings,
                            notificationsEnabled = notificationsEnabled,
                            onSetThemeMode = onSetThemeMode,
                            onSetPalette = onSetPalette,
                            onSetFontScale = onSetFontScale,
                            onSetHighContrast = onSetHighContrast,
                            onSetCompactDensity = onSetCompactDensity,
                            onSetNotificationsEnabled = onSetNotificationsEnabled
                        )

                        else -> SupportHelpTabContent(
                            currentUser = user,
                            tickets = supportTickets,
                            onSubmitTicket = onSubmitTicket,
                            onDeleteTicket = onDeleteTicket,
                            onOpenWebInstallPortal = onOpenWebInstallPortal,
                            onOpenDonationsHub = onOpenDonationsHub
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(24.dp)) }
            }
        }
    }

    if (showEditDialog) {
        EditRichProfileDialog(
            user = user,
            onDismiss = { showEditDialog = false },
            onSave = { name, handle, dept, phone, bio, emoji, status, label, colorIdx ->
                onUpdateExtendedProfile(name, handle, dept, phone, bio, emoji, status, label, colorIdx)
                showEditDialog = false
            }
        )
    }
}

@Composable
private fun ProfilePillBadge(text: String) {
    Surface(
        color = Color.White.copy(alpha = 0.2f),
        shape = RoundedCornerShape(999.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun ProfileMetricBox(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ProfilePersonalTabContent(
    user: UserEntity,
    blockedUsers: List<BlockedUserEntity>,
    onUnblockUser: (Long) -> Unit,
    onSignOut: () -> Unit,
    onEditProfile: () -> Unit,
    onOpenWebInstallPortal: () -> Unit,
    onOpenAdminConsole: (() -> Unit)? = null
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Account Details & Custom Label Card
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
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Badge, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("البيانات الشخصية والتسمية", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    TextButton(onClick = onEditProfile) { Text("تعديل") }
                }

                ProfileDetailRow("البريد الإلكتروني", user.email)
                ProfileDetailRow("رقم الهاتف", user.phone.ifBlank { "غير محدد" })
                ProfileDetailRow("القسم / التخصص", user.department)
                ProfileDetailRow("التسمية / الشارة", user.customLabel.ifBlank { "بدون تسمية مخصصة" })
            }
        }

        // Personal Account Capabilities Summary (Read-only, separate from Admin Console)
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
                    Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                    Text("مزايا حسابك الشخصي", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }

                PermissionStatusRow("إنشاء واستضافة الاجتماعات المرئية", user.canCreateMeetings)
                PermissionStatusRow("البث في القنوات الرسمية", user.canBroadcastChannels || user.role == "مدير" || user.role == "مشرف")
                PermissionStatusRow("رفع وعرض الشرائح والكتب والمكتبة", user.canManageFiles || user.role == "مدير" || user.role == "مشرف")
                PermissionStatusRow("تثبيت الرسائل في القنوات", user.canModerateChat || user.role == "مدير" || user.role == "مشرف")
            }
        }

        // Install PWA Cross-Device Card
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.InstallDesktop, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                    Text(
                        "مَدَى سَدْف ويب — التثبيت على الآيفون والحاسوب",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    "افتح الموقع الرسمي (مَدَى سَدْف ويب) عبر HTTPS أو اربط جهازك برمز الإقران وثبّته كتطبيق مستقل على Windows وMac وiPhone وiPad.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(
                    onClick = onOpenWebInstallPortal,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("فتح دليل التثبيت والرابط المباشر")
                }
            }
        }

        // Isolated General Admin Console Entry (Visible ONLY for General Admin inside Profile/Settings)
        if (onOpenAdminConsole != null && user.role == "مدير") {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                modifier = Modifier.testTag("isolated_admin_console_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Default.AdminPanelSettings,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "لوحة الإدارة المستقلة (المدير العام فقط)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "إدارة الحسابات، تعيين الأدوار والصلاحيات، سياسات المنصة، القنوات، التعميمات الرسمية، وسجل التدقيق في مساحة معزولة تماماً.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = onOpenAdminConsole,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("open_isolated_admin_console_button")
                    ) {
                        Icon(Icons.Default.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("فتح لوحة إدارة المنصة", maxLines = 1, softWrap = false)
                    }
                }
            }
        }

        // Blocked Users Management Card (Google Play UGC Safety)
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
                    Icon(Icons.Default.Block, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                    Text(
                        text = "الحسابات المحظورة (${blockedUsers.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (blockedUsers.isEmpty()) {
                    Text(
                        text = "لا توجد حسابات محظورة حالياً. يمكنك حظر أي مستخدم مسيء من داخل المحادثة المباشرة.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    blockedUsers.forEach { blocked ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(12.dp),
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
                                    Text(
                                        text = blocked.blockedUserName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (blocked.reason.isNotBlank()) {
                                        Text(
                                            text = blocked.reason,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                TextButton(
                                    onClick = { onUnblockUser(blocked.blockedUserId) },
                                    modifier = Modifier.testTag("unblock_user_${blocked.blockedUserId}")
                                ) {
                                    Text("إلغاء الحظر")
                                }
                            }
                        }
                    }
                }
            }
        }

        // Sign Out Button
        OutlinedButton(
            onClick = onSignOut,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("profile_sign_out_button")
        ) {
            Icon(
                Icons.AutoMirrored.Filled.Logout,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "تسجيل الخروج من الحساب",
                color = MaterialTheme.colorScheme.error,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun ProfileDetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun PermissionStatusRow(label: String, granted: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                Icons.Default.CheckCircle,
                contentDescription = null,
                tint = if (granted) SuccessGreen else MaterialTheme.colorScheme.outline,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = if (granted) "مسموح" else "مقيّد",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = if (granted) SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditRichProfileDialog(
    user: UserEntity,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, String, String, String, Int) -> Unit
) {
    var fullName by remember { mutableStateOf(user.fullName) }
    var username by remember { mutableStateOf(user.username) }
    var department by remember { mutableStateOf(user.department) }
    var phone by remember { mutableStateOf(user.phone) }
    var bio by remember { mutableStateOf(user.bio) }
    var statusEmoji by remember { mutableStateOf(user.statusEmoji) }
    var statusText by remember { mutableStateOf(user.statusText) }
    var customLabel by remember { mutableStateOf(user.customLabel) }
    var avatarColorIndex by remember { mutableIntStateOf(user.avatarColorIndex) }

    val statusPresets = listOf(
        "🟢" to "متاح للتواصل",
        "💼" to "في اجتماع الآن",
        "🎓" to "في جلسة تدريبية",
        "🔇" to "وضع التركيز",
        "✈️" to "مسافر"
    )
    val labelPresets = listOf("", "مدرب معتمد", "إدارة المنصة", "VIP", "دعم فني", "محاضر")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("تعديل الملف الشخصي والتسمية", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text("الاسم الكامل") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it },
                    label = { Text("معرّف الحساب (@username)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = bio,
                    onValueChange = { bio = it },
                    label = { Text("النبذة التعريفية (Bio)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("رقم الهاتف") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = department,
                    onValueChange = { department = it },
                    label = { Text("القسم / المؤسسة") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = customLabel,
                    onValueChange = { customLabel = it },
                    label = { Text("التسمية أو الشارة المخصصة") },
                    placeholder = { Text("مثال: مدرب معتمد") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    labelPresets.forEach { preset ->
                        FilterChip(
                            selected = customLabel == preset,
                            onClick = { customLabel = preset },
                            label = { Text(preset.ifBlank { "بدون شارة" }) }
                        )
                    }
                }
                Text("الحالة الحالية", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    statusPresets.forEach { (emoji, label) ->
                        FilterChip(
                            selected = statusEmoji == emoji && statusText == label,
                            onClick = {
                                statusEmoji = emoji
                                statusText = label
                            },
                            label = { Text("$emoji $label") }
                        )
                    }
                }
                Text("لون الصورة الرمزية", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    AvatarColors.forEachIndexed { idx, color ->
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable { avatarColorIndex = idx },
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(color)
                                    .border(
                                        width = if (avatarColorIndex == idx) 3.dp else 1.dp,
                                        color = if (avatarColorIndex == idx) MaterialTheme.colorScheme.onSurface else Color.White,
                                        shape = CircleShape
                                    )
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(fullName, username, department, phone, bio, statusEmoji, statusText, customLabel, avatarColorIndex)
                }
            ) { Text("حفظ التعديلات") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}
