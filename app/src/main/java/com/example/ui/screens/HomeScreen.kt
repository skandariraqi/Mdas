package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VideoCall
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import androidx.compose.material.icons.filled.Preview
import androidx.compose.material.icons.filled.VolunteerActivism
import com.example.R
import com.example.data.cloud.CloudSyncStatus
import com.example.data.local.AdCampaignEntity
import com.example.data.local.AdNetworkSettings
import com.example.data.local.DonationGoalSettings
import com.example.data.local.MeetingEntity
import com.example.data.local.UserEntity
import com.example.ui.components.SponsoredAdSlot
import com.example.ui.components.StatusPill
import com.example.ui.components.UserAvatarBadge
import com.example.ui.components.copyTextToClipboard
import com.example.ui.components.formatArabicDateTime
import com.example.ui.components.shareMeetingInvite

@Composable
fun HomeScreen(
    currentUser: UserEntity?,
    meetings: List<MeetingEntity>,
    unreadNotificationCount: Int,
    isDarkTheme: Boolean,
    officialWebAppUrl: String,
    cloudSyncStatus: CloudSyncStatus = CloudSyncStatus(),
    onToggleTheme: () -> Unit,
    onOpenNotifications: () -> Unit,
    onCreateMeetingClick: () -> Unit,
    onJoinMeetingClick: () -> Unit,
    onScheduleMeetingClick: () -> Unit,
    onJoinScheduledMeeting: (MeetingEntity) -> Unit,
    onOpenWebPortalTab: () -> Unit,
    onOpenScheduleTab: () -> Unit,
    onOpenAdminConsole: () -> Unit = {},
    onOpenProfileCenter: () -> Unit = {},
    onLinkGoogleCloud: () -> Unit = {},
    adNetworkSettings: AdNetworkSettings = AdNetworkSettings(),
    adCampaigns: List<AdCampaignEntity> = emptyList(),
    onAdImpression: (Long) -> Unit = {},
    onAdClick: (Long) -> Unit = {},
    donationGoalSettings: DonationGoalSettings = DonationGoalSettings(),
    onOpenDonationsHub: () -> Unit = {},
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val upcomingMeetings = meetings.filter { it.status != "مكتمل" }.take(5)

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val isWide = maxWidth >= 600.dp
        val isFoldableDualPane = maxWidth >= 820.dp

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 960.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Top App Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(onClick = onOpenProfileCenter)
                            .padding(vertical = 4.dp, horizontal = 4.dp)
                            .testTag("home_open_profile_center")
                    ) {
                        UserAvatarBadge(
                            name = currentUser?.fullName ?: "مَدَى سَدْف",
                            colorIndex = currentUser?.avatarColorIndex ?: 0,
                            size = 44.dp
                        )
                        Column {
                            Text(
                                text = "أهلاً، ${currentUser?.fullName ?: "المشرف الرئيسي"}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${currentUser?.statusEmoji ?: "🟢"} ${currentUser?.customLabel?.ifBlank { currentUser.role } ?: "مدير"} • الملف والأمان",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (currentUser?.role == "مدير" || currentUser?.role == "مشرف") {
                            IconButton(
                                onClick = onOpenAdminConsole,
                                modifier = Modifier.testTag("home_admin_console_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AdminPanelSettings,
                                    contentDescription = "لوحة إدارة التطبيق",
                                    tint = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                        IconButton(
                            onClick = onToggleTheme,
                            modifier = Modifier.testTag("toggle_dark_mode_button")
                        ) {
                            Icon(
                                imageVector = if (isDarkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                                contentDescription = if (isDarkTheme) "التبديل إلى الوضع الفاتح" else "التبديل إلى الوضع المظلم",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(
                            onClick = onOpenNotifications,
                            modifier = Modifier.testTag("notifications_bell_button")
                        ) {
                            BadgedBox(
                                badge = {
                                    if (unreadNotificationCount > 0) {
                                        Badge { Text(unreadNotificationCount.coerceAtMost(99).toString()) }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Notifications,
                                    contentDescription = "الإشعارات الفورية",
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            // Live Firebase Firestore Cloud Sync Status Pill
            if (cloudSyncStatus.connected || cloudSyncStatus.syncing || cloudSyncStatus.accountEmail.isNotBlank()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (cloudSyncStatus.lastError != null) {
                            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f)
                        } else {
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_cloud_sync_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = if (cloudSyncStatus.syncing) Icons.Default.CloudSync else Icons.Default.CloudDone,
                                contentDescription = "حالة المزامنة السحابية",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (cloudSyncStatus.syncing) {
                                        "جاري المزامنة مع السحابة (Firestore)..."
                                    } else {
                                        "قاعدة البيانات السحابية متصلة • ${cloudSyncStatus.accountEmail.ifBlank { "حساب Google" }}"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = cloudSyncStatus.lastError
                                        ?: "مزامنة فورية: ${cloudSyncStatus.cloudMeetingsCount} اجتماعات • ${cloudSyncStatus.cloudChannelsCount} قنوات • ${cloudSyncStatus.cloudProfilesCount} أعضاء",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            } else {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_link_cloud_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CloudSync,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "الحساب المحلي نشط",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "اربط بحساب Google في أي وقت لتفعيل المزامنة السحابية",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            OutlinedButton(
                                onClick = onLinkGoogleCloud,
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text("ربط السحابة", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }

            // Editorial Hero Banner with Generated Visual Art
            item {
                HeroBannerCard(
                    upcomingCount = upcomingMeetings.size,
                    totalCount = meetings.size,
                    onOpenWebPortal = onOpenWebPortalTab
                )
            }

            // Section Title for 3 Core Actions
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "ابدأ اجتماعك أو جلستك التدريبية",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "غرف فورية بدمج Jitsi Meet API مع دردشة حية وقائمة حضور ومشاركة شاشة",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // The 3 Main Action Buttons requested by user
            item {
                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        PrimaryActionTile(
                            title = "إنشاء اجتماع جديد",
                            subtitle = "توليد رابط فريد وبدء البث المرئي فوراً",
                            icon = Icons.Default.VideoCall,
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            accentBadge = "بث فوري",
                            testTag = "btn_create_meeting",
                            onClick = onCreateMeetingClick,
                            modifier = Modifier.weight(1f)
                        )
                        PrimaryActionTile(
                            title = "الانضمام عبر رمز الغرفة",
                            subtitle = "دخول سريع عبر رمز الغرفة أو رابط Jitsi",
                            icon = Icons.Default.Key,
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            accentBadge = "دخول مباشر",
                            testTag = "btn_join_meeting",
                            onClick = onJoinMeetingClick,
                            modifier = Modifier.weight(1f)
                        )
                        PrimaryActionTile(
                            title = "جدولة اجتماع",
                            subtitle = "حفظ الموعد محلياً مع تذكير وإشعار فوري",
                            icon = Icons.Default.CalendarMonth,
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                            accentBadge = "تذكير ذكي",
                            testTag = "btn_schedule_meeting",
                            onClick = onScheduleMeetingClick,
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        PrimaryActionTile(
                            title = "إنشاء اجتماع جديد",
                            subtitle = "توليد رمز ورابط فريد وبدء الفيديو والصوت ومشاركة الشاشة فوراً",
                            icon = Icons.Default.VideoCall,
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            accentBadge = "بث فوري",
                            testTag = "btn_create_meeting",
                            onClick = onCreateMeetingClick,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            PrimaryActionTile(
                                title = "الانضمام عبر رمز الغرفة",
                                subtitle = "أدخل الرمز أو الرابط",
                                icon = Icons.Default.Key,
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                accentBadge = "انضمام",
                                testTag = "btn_join_meeting",
                                onClick = onJoinMeetingClick,
                                modifier = Modifier.weight(1f)
                            )
                            PrimaryActionTile(
                                title = "جدولة اجتماع",
                                subtitle = "حفظ محلي وتذكير",
                                icon = Icons.Default.CalendarMonth,
                                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                accentBadge = "مجدول",
                                testTag = "btn_schedule_meeting",
                                onClick = onScheduleMeetingClick,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Quick Access Strip: Live Web App Preview + Sadaf-style Support & Donations Hub
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Card(
                        onClick = onOpenWebPortalTab,
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_quick_webapp_card")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Default.Preview,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "مَدَى سَدْف ويب",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "الموقع الرسمي للآيفون والكمبيوتر",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    if (donationGoalSettings.donationsEnabled) {
                        Card(
                            onClick = onOpenDonationsHub,
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_quick_donations_card")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Default.VolunteerActivism,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(22.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "دعم وتطوير المنصة",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "مساهمة طوعية (سدف)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Google Play-Compliant Sponsored Ad Slot (Clearly marked "إعلان")
            item {
                SponsoredAdSlot(
                    placement = "HOME_BANNER",
                    adSettings = adNetworkSettings,
                    campaigns = adCampaigns,
                    onImpression = onAdImpression,
                    onClickAd = onAdClick,
                    onMessage = onMessage
                )
            }

            // Upcoming Scheduled Meetings Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isFoldableDualPane) "الاجتماعات القادمة والمباشرة (عرض الشاشة الواسعة)" else "الاجتماعات القادمة والمباشرة",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedButton(onClick = onOpenScheduleTab) {
                        Text("عرض الجدول الكامل")
                    }
                }
            }

            if (upcomingMeetings.isEmpty()) {
                item {
                    EmptyMeetingsCard(onScheduleClick = onScheduleMeetingClick)
                }
            } else {
                items(upcomingMeetings, key = { it.id }) { meeting ->
                    HomeMeetingRowCard(
                        meeting = meeting,
                        onJoin = { onJoinScheduledMeeting(meeting) },
                        onCopy = {
                            copyTextToClipboard(context, "رابط الغرفة", meeting.meetingUrl)
                            onMessage("تم نسخ رابط الغرفة: ${meeting.roomCode}")
                        },
                        onShare = {
                            shareMeetingInvite(
                                context,
                                meeting,
                                officialWebAppUrl
                            )
                        }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun HeroBannerCard(
    upcomingCount: Int,
    totalCount: Int,
    onOpenWebPortal: () -> Unit
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_hero_studio_1798284906493)
    } else null

    Card(
        shape = RoundedCornerShape(26.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
        ) {
            AsyncImage(
                model = R.drawable.img_hero_studio_1798284906493,
                contentDescription = "خلفية منصة مَدَى سَدْف للاجتماعات المرئية",
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xD9052B24),
                                Color(0xB8083B32),
                                Color(0x70062620)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                verticalArrangement = Arrangement.SpaceBetween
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
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFF0C5649),
                            border = BorderStroke(1.dp, Color(0xFFE5C169)),
                            modifier = Modifier.size(32.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.mada_sadaf_icon_1798297429296),
                                contentDescription = "شعار مَدَى سَدْف",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Surface(
                            color = Color(0x38F6BE67),
                            border = BorderStroke(1.dp, Color(0x88F6BE67)),
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = "منصة مَدَى سَدْف • Jitsi Meet",
                                color = Color(0xFFFFE9C2),
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                    }
                    Surface(
                        color = Color(0x3856DFC4),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onOpenWebPortal)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                Icons.Default.Public,
                                contentDescription = null,
                                tint = Color(0xFFC5F2E6),
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "مَدَى سَدْف ويب",
                                color = Color.White,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "اجتماعاتك المرئية والتدريب في مكان واحد",
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "محفوظة في قاعدة بياناتك المحلية • متاحة أيضاً عبر المتصفح دون تحميل",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFD7EAE5)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    HeroStatChip(label = "قادمة الآن", value = upcomingCount.toString())
                    HeroStatChip(label = "إجمالي الجلسات", value = totalCount.toString())
                }
            }
        }
    }
}

@Composable
private fun HeroStatChip(label: String, value: String) {
    Surface(
        color = Color(0x33FFFFFF),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = value,
                color = Color(0xFFF6BE67),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                color = Color.White,
                style = MaterialTheme.typography.labelSmall
            )
        }
    }
}

@Composable
private fun PrimaryActionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    accentBadge: String,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = containerColor,
            contentColor = contentColor
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier.testTag(testTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(contentColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = contentColor,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Surface(
                    color = contentColor.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = accentBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = contentColor,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = contentColor
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = contentColor.copy(alpha = 0.85f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun HomeMeetingRowCard(
    meeting: MeetingEntity,
    onJoin: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    StatusPill(meeting.status)
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = meeting.category,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Text(
                    text = meeting.roomCode,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }

            Text(
                text = meeting.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "${formatArabicDateTime(meeting.scheduledAtMillis)} • ${meeting.durationMinutes} دقيقة • ${meeting.hostName}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row {
                    IconButton(onClick = onCopy) {
                        Icon(Icons.Default.ContentCopy, contentDescription = "نسخ رابط الغرفة")
                    }
                    IconButton(onClick = onShare) {
                        Icon(Icons.Default.Share, contentDescription = "مشاركة الدعوة")
                    }
                }
                Button(
                    onClick = onJoin,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.VideoCall, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("انضمام الآن")
                }
            }
        }
    }
}

@Composable
private fun EmptyMeetingsCard(onScheduleClick: () -> Unit) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_empty_schedule_1798284884907)
    } else null

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AsyncImage(
                model = R.drawable.img_empty_schedule_1798284884907,
                contentDescription = "لا توجد اجتماعات مجدولة",
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .width(200.dp)
                    .aspectRatio(4f / 3f)
                    .clip(RoundedCornerShape(18.dp))
            )
            Text(
                text = "جدولك فارغ حالياً",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "ابدأ بجدولة أول جلسة تدريبية أو اجتماع عمل ليتم حفظها محلياً مع تذكير تلقائي.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedButton(onClick = onScheduleClick) {
                Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("جدولة اجتماع جديد")
            }
        }
    }
}
