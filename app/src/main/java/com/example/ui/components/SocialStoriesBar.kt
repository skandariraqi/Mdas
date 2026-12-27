package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.SocialStoryEntity
import com.example.data.local.UserEntity

private val StoryGradients = listOf(
    listOf(Color(0xFF0A4D41), Color(0xFF0F766E), Color(0xFFD6A84E)),
    listOf(Color(0xFF172554), Color(0xFF1D4ED8), Color(0xFF38BDF8)),
    listOf(Color(0xFF7C2D12), Color(0xFFD97706), Color(0xFFFBBF24)),
    listOf(Color(0xFF3B0764), Color(0xFF7E22CE), Color(0xFFC084FC)),
    listOf(Color(0xFF4C0519), Color(0xFFBE123C), Color(0xFFFB7185))
)

private val StoryEmojis = listOf("✨", "💬", "🌿", "🔥", "🎯", "📚", "🎉", "🤍")

@Composable
fun SocialStoriesBar(
    currentUser: UserEntity?,
    stories: List<SocialStoryEntity>,
    onPublishStory: (caption: String, emoji: String, backgroundStyle: Int) -> Unit,
    onMarkViewed: (Long) -> Unit,
    onLikeStory: (Long) -> Unit,
    onDeleteStory: (Long) -> Unit,
    onReportStory: (SocialStoryEntity, String) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    var showCreateStoryDialog by remember { mutableStateOf(false) }
    var viewingStoryIndex by remember { mutableStateOf<Int?>(null) }
    var reportingStory by remember { mutableStateOf<SocialStoryEntity?>(null) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "الحالات اليومية (24 ساعة)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "${stories.size} حالة نشطة",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(vertical = 2.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("social_stories_strip")
        ) {
            // Item 0: Add My Story
            item(key = "add_my_story") {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .width(70.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { showCreateStoryDialog = true }
                        .padding(vertical = 2.dp)
                        .testTag("add_story_button")
                ) {
                    Box(
                        modifier = Modifier.size(62.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(60.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f))
                                .border(
                                    width = 2.dp,
                                    brush = Brush.linearGradient(listOf(Color(0xFF0E7A65), Color(0xFFE5C169))),
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            UserAvatarBadge(
                                name = currentUser?.fullName ?: "م",
                                colorIndex = currentUser?.avatarColorIndex ?: 0,
                                size = 50.dp
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            border = BorderStroke(2.dp, MaterialTheme.colorScheme.surface),
                            modifier = Modifier
                                .size(22.dp)
                                .align(Alignment.BottomEnd)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "إضافة حالة",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = "حالتي +",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Active 24h Stories
            itemsIndexed(stories, key = { _, s -> s.id }) { index, story ->
                val ringColors = if (story.isViewedByMe) {
                    listOf(
                        MaterialTheme.colorScheme.outlineVariant,
                        MaterialTheme.colorScheme.outlineVariant
                    )
                } else {
                    StoryGradients[story.backgroundStyle % StoryGradients.size]
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .width(70.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            viewingStoryIndex = index
                            onMarkViewed(story.id)
                        }
                        .padding(vertical = 2.dp)
                        .testTag("story_item_${story.id}")
                ) {
                    Box(
                        modifier = Modifier.size(62.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(60.dp)
                                .clip(CircleShape)
                                .border(
                                    width = 2.5.dp,
                                    brush = Brush.linearGradient(ringColors),
                                    shape = CircleShape
                                )
                                .padding(3.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            UserAvatarBadge(
                                name = story.authorName,
                                colorIndex = story.authorAvatarColorIndex,
                                size = 50.dp
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface,
                            shadowElevation = 2.dp,
                            modifier = Modifier
                                .size(22.dp)
                                .align(Alignment.BottomEnd)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(text = story.emoji, fontSize = 11.sp)
                            }
                        }
                    }
                    Text(
                        text = story.authorName,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (story.isViewedByMe) FontWeight.Normal else FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }

    if (showCreateStoryDialog) {
        CreateStoryDialog(
            onDismiss = { showCreateStoryDialog = false },
            onPublish = { caption, emoji, style ->
                showCreateStoryDialog = false
                onPublishStory(caption, emoji, style)
            }
        )
    }

    val activeIdx = viewingStoryIndex
    if (activeIdx != null && stories.isNotEmpty()) {
        val safeIdx = activeIdx.coerceIn(0, stories.lastIndex)
        val activeStory = stories[safeIdx]
        val canDelete = currentUser?.role == "مدير" ||
            currentUser?.role == "مشرف" ||
            (currentUser != null && activeStory.authorUserId == currentUser.id)

        LaunchedEffect(activeStory.id) {
            onMarkViewed(activeStory.id)
        }

        val isOwnStory = currentUser != null && activeStory.authorUserId == currentUser.id

        StoryViewerDialog(
            stories = stories,
            currentIndex = safeIdx,
            canDelete = canDelete,
            canReport = !isOwnStory,
            onNavigate = { newIdx ->
                if (newIdx in stories.indices) {
                    viewingStoryIndex = newIdx
                } else {
                    viewingStoryIndex = null
                }
            },
            onLike = { onLikeStory(activeStory.id) },
            onDelete = {
                onDeleteStory(activeStory.id)
                viewingStoryIndex = null
            },
            onReport = { reportingStory = activeStory },
            onDismiss = { viewingStoryIndex = null }
        )
    }

    val targetReportStory = reportingStory
    if (targetReportStory != null) {
        ReportContentDialog(
            targetTitle = "الحالة اليومية",
            onDismiss = { reportingStory = null },
            onSubmit = { reason ->
                onReportStory(targetReportStory, reason)
                reportingStory = null
                viewingStoryIndex = null
            }
        )
    }
}

@Composable
private fun CreateStoryDialog(
    onDismiss: () -> Unit,
    onPublish: (caption: String, emoji: String, backgroundStyle: Int) -> Unit
) {
    var caption by remember { mutableStateOf("") }
    var selectedEmoji by remember { mutableStateOf("✨") }
    var selectedBg by remember { mutableIntStateOf(0) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("نشر حالة يومية (24 ساعة)", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Live Story Card Preview
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Brush.linearGradient(StoryGradients[selectedBg % StoryGradients.size]))
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(text = selectedEmoji, fontSize = 30.sp)
                        Text(
                            text = caption.ifBlank { "شارك لحظتك أو فكرتك مع أصدقائك ومجتمعك..." },
                            color = Color.White,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                OutlinedTextField(
                    value = caption,
                    onValueChange = { if (it.length <= 240) caption = it },
                    label = { Text("نص الحالة") },
                    placeholder = { Text("ماذا يحدث معك اليوم؟") },
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("story_caption_input")
                )

                Text(
                    text = "اختر لون الخلفية",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    StoryGradients.forEachIndexed { idx, colors ->
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable { selectedBg = idx },
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(Brush.linearGradient(colors))
                                    .border(
                                        width = if (selectedBg == idx) 3.dp else 0.dp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        shape = CircleShape
                                    )
                            )
                        }
                    }
                }

                Text(
                    text = "أيقونة الحالة",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    itemsIndexed(StoryEmojis) { _, em ->
                        Surface(
                            shape = CircleShape,
                            color = if (selectedEmoji == em) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable { selectedEmoji = em }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(text = em, fontSize = 20.sp)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onPublish(caption, selectedEmoji, selectedBg) },
                enabled = caption.isNotBlank(),
                modifier = Modifier.testTag("publish_story_confirm")
            ) {
                Text("نشر الحالة")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}

@Composable
private fun StoryViewerDialog(
    stories: List<SocialStoryEntity>,
    currentIndex: Int,
    canDelete: Boolean,
    canReport: Boolean,
    onNavigate: (Int) -> Unit,
    onLike: () -> Unit,
    onDelete: () -> Unit,
    onReport: () -> Unit,
    onDismiss: () -> Unit
) {
    val story = stories[currentIndex]
    val gradient = StoryGradients[story.backgroundStyle % StoryGradients.size]

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = Color.Transparent),
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .height(520.dp)
                .testTag("story_viewer_dialog")
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(gradient))
                    .padding(18.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // Top Progress Segments + Author Header
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            stories.indices.forEach { idx ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(3.5.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(
                                            if (idx <= currentIndex) Color.White
                                            else Color.White.copy(alpha = 0.35f)
                                        )
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                UserAvatarBadge(
                                    name = story.authorName,
                                    colorIndex = story.authorAvatarColorIndex,
                                    size = 40.dp
                                )
                                Column {
                                    Text(
                                        text = story.authorName,
                                        color = Color.White,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${story.authorBadge} • ${formatArabicDateTime(story.createdAtMillis)}",
                                        color = Color.White.copy(alpha = 0.85f),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (canReport) {
                                    IconButton(
                                        onClick = onReport,
                                        modifier = Modifier.testTag("story_report_button")
                                    ) {
                                        Icon(
                                            Icons.Default.Flag,
                                            contentDescription = "الإبلاغ عن الحالة",
                                            tint = Color.White
                                        )
                                    }
                                }
                                if (canDelete) {
                                    IconButton(onClick = onDelete) {
                                        Icon(
                                            Icons.Default.DeleteOutline,
                                            contentDescription = "حذف الحالة",
                                            tint = Color.White
                                        )
                                    }
                                }
                                IconButton(onClick = onDismiss) {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = "إغلاق",
                                        tint = Color.White
                                    )
                                }
                            }
                        }
                    }

                    // Center Story Content
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(text = story.emoji, fontSize = 56.sp)
                        Text(
                            text = story.caption,
                            color = Color.White,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            lineHeight = 32.sp
                        )
                    }

                    // Bottom Views + Like + Prev/Next Controls
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                color = Color.Black.copy(alpha = 0.28f),
                                shape = RoundedCornerShape(50)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Visibility,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "${story.viewsCount}",
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }
                            Surface(
                                color = Color.Black.copy(alpha = 0.28f),
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable(onClick = onLike)
                                    .testTag("story_like_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Favorite,
                                        contentDescription = "إعجاب",
                                        tint = Color(0xFFFF6B8B),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "${story.likesCount}",
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { onNavigate(currentIndex - 1) },
                                enabled = currentIndex > 0
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = "الحالة السابقة",
                                    tint = if (currentIndex > 0) Color.White else Color.White.copy(alpha = 0.35f)
                                )
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                            IconButton(
                                onClick = { onNavigate(currentIndex + 1) }
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                    contentDescription = "الحالة التالية",
                                    tint = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
