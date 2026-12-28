package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VideoCall
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.unit.dp
import com.example.data.local.MeetingEntity
import com.example.data.local.UserEntity
import com.example.meeting.PreJoinConfig
import com.example.meeting.VideoQualityPreset
import com.example.ui.components.UserAvatarBadge
import com.example.ui.components.copyTextToClipboard
import com.example.ui.components.shareMeetingInvite
import com.example.ui.theme.LiveRed

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PreJoinLobbyScreen(
    meeting: MeetingEntity,
    currentUser: UserEntity?,
    officialWebAppUrl: String,
    onCancel: () -> Unit,
    onJoinConfirmed: (PreJoinConfig) -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val isAudienceListener = remember(meeting, currentUser) {
        (meeting.isStageBroadcast || meeting.category == "بث مسرح" || meeting.channelId > 0L) &&
            currentUser != null &&
            currentUser.role == "مشارك" &&
            meeting.hostUserId != currentUser.id
    }
    var displayName by remember(currentUser) {
        mutableStateOf(currentUser?.fullName ?: "مشارك مَدَى سَدْف")
    }
    var micMuted by remember(isAudienceListener) { mutableStateOf(isAudienceListener) }
    var camMuted by remember(isAudienceListener) { mutableStateOf(isAudienceListener) }
    var qualityPreset by remember { mutableStateOf(VideoQualityPreset.HD) }
    var passcode by remember(meeting) { mutableStateOf(meeting.passcode) }

    BackHandler { onCancel() }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(onClick = onCancel) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "غرفة الاستعداد قبل الدخول",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${meeting.title} • ${meeting.roomCode}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (isAudienceListener) {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("stage_audience_silent_notice")
                        ) {
                            Text(
                                text = "نمط المسرح والمستمعين: ستنضم كمستمع بصمت افتراضي (الميكروفون والكاميرا مغلقان) للحفاظ على الهدوء وتقليل استهلاك الإنترنت، ويمكنك طلب التحدث برفع اليد.",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }

                // Studio Green-Room Preview Stage
                item {
                    Card(
                        shape = RoundedCornerShape(26.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(225.dp)
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color(0xFF0A3D34),
                                            Color(0xFF061B17)
                                        )
                                    )
                                )
                                .padding(20.dp)
                        ) {
                            Surface(
                                color = Color(0x33FFFFFF),
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.align(Alignment.TopStart)
                            ) {
                                Text(
                                    text = if (qualityPreset.audioOnly) "وضع الصوت فقط" else qualityPreset.labelAr,
                                    color = Color(0xFFC5F2E6),
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                )
                            }

                            Column(
                                modifier = Modifier.align(Alignment.Center),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                UserAvatarBadge(
                                    name = displayName.ifBlank { "مَدَى سَدْف" },
                                    colorIndex = currentUser?.avatarColorIndex ?: 0,
                                    size = 76.dp
                                )
                                Text(
                                    text = displayName.ifBlank { "مشارك مَدَى سَدْف" },
                                    color = Color.White,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = when {
                                        camMuted || qualityPreset.audioOnly -> "الكاميرا متوقفة قبل الدخول"
                                        else -> "الكاميرا جاهزة للبث عند الانضمام"
                                    },
                                    color = Color(0xFFA7D3C9),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }

                            // Quick Mic / Cam Pre-Join Toggles
                            Row(
                                modifier = Modifier.align(Alignment.BottomCenter),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Surface(
                                    onClick = { micMuted = !micMuted },
                                    shape = CircleShape,
                                    color = if (micMuted) LiveRed else Color(0x3DFFFFFF),
                                    modifier = Modifier
                                        .size(50.dp)
                                        .testTag("prejoin_toggle_mic")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (micMuted) Icons.Default.MicOff else Icons.Default.Mic,
                                            contentDescription = "تبديل الميكروفون قبل الدخول",
                                            tint = Color.White
                                        )
                                    }
                                }
                                Surface(
                                    onClick = { camMuted = !camMuted },
                                    shape = CircleShape,
                                    color = if (camMuted || qualityPreset.audioOnly) LiveRed else Color(0x3DFFFFFF),
                                    modifier = Modifier
                                        .size(50.dp)
                                        .testTag("prejoin_toggle_cam")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (camMuted || qualityPreset.audioOnly) Icons.Default.VideocamOff else Icons.Default.Videocam,
                                            contentDescription = "تبديل الكاميرا قبل الدخول",
                                            tint = Color.White
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Name, Quality & Room Passcode Settings
                item {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            OutlinedTextField(
                                value = displayName,
                                onValueChange = { displayName = it },
                                label = { Text("الاسم الظاهر في الاجتماع") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("prejoin_display_name_input")
                            )

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "جودة البث والشبكة",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    VideoQualityPreset.entries.forEach { preset ->
                                        FilterChip(
                                            selected = qualityPreset == preset,
                                            onClick = { qualityPreset = preset },
                                            label = { Text(preset.labelAr) }
                                        )
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = passcode,
                                onValueChange = { passcode = it },
                                label = { Text("رمز حماية الغرفة (اختياري)") },
                                placeholder = { Text("اتركه فارغاً للدخول المفتوح") },
                                leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                // Actions: Join Now + Copy / Share Invite
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                onJoinConfirmed(
                                    PreJoinConfig(
                                        displayName = displayName.trim().ifBlank { currentUser?.fullName ?: "مشارك" },
                                        startAudioMuted = micMuted,
                                        startVideoMuted = camMuted,
                                        qualityPreset = qualityPreset,
                                        passcode = passcode.trim()
                                    )
                                )
                            },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("prejoin_confirm_join_button")
                        ) {
                            Icon(Icons.Default.VideoCall, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "انضمام الآن للغرفة",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    copyTextToClipboard(context, "رابط الاجتماع", meeting.meetingUrl)
                                    onMessage("تم نسخ الرابط الفريد (${meeting.roomCode})")
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("نسخ الرابط")
                            }
                            OutlinedButton(
                                onClick = {
                                    shareMeetingInvite(
                                        context,
                                        meeting,
                                        officialWebAppUrl
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("مشاركة الدعوة")
                            }
                        }
                    }
                }
            }
        }
    }
}
