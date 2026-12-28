package com.example.ui.components

import android.content.Context
import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.Poll
import androidx.compose.material.icons.filled.QuestionAnswer
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.MeetingNoteEntity
import com.example.data.local.MeetingQuestionEntity
import com.example.data.local.PollEntity
import com.example.ui.state.BreakoutRoomModel
import com.example.ui.state.FloatingReaction
import com.example.ui.state.MeetingRecap

fun sharePlainReport(context: Context, title: String, report: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, title)
        putExtra(Intent.EXTRA_TEXT, report)
    }
    context.startActivity(Intent.createChooser(intent, "تصدير ومشاركة محضر الاجتماع"))
}

@Composable
fun FloatingReactionsOverlay(
    reactions: List<FloatingReaction>,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        horizontalAlignment = Alignment.Start
    ) {
        reactions.takeLast(5).forEach { reaction ->
            Surface(
                color = Color(0xCC0D2420),
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, Color(0x6656DFC4))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(text = reaction.emoji, fontSize = 18.sp)
                    Text(
                        text = reaction.senderName,
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun ReactionsPickerBar(
    visible: Boolean,
    onSelectEmoji: (String) -> Unit
) {
    val emojis = listOf("👏", "👍", "❤️", "🎉", "💡", "😂")
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + slideInVertically(initialOffsetY = { it / 2 }),
        exit = fadeOut() + slideOutVertically(targetOffsetY = { it / 2 })
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = RoundedCornerShape(50),
            tonalElevation = 6.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                emojis.forEach { emoji ->
                    IconButton(onClick = { onSelectEmoji(emoji) }) {
                        Text(text = emoji, fontSize = 22.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun PollsAndQaSidebarTab(
    polls: List<PollEntity>,
    questions: List<MeetingQuestionEntity>,
    onCreatePoll: (String, List<String>) -> Unit,
    onVotePoll: (PollEntity, Int) -> Unit,
    onTogglePollClosed: (PollEntity) -> Unit,
    onAskQuestion: (String) -> Unit,
    onUpvoteQuestion: (MeetingQuestionEntity) -> Unit,
    onToggleQuestionAnswered: (MeetingQuestionEntity) -> Unit
) {
    var showCreatePoll by remember { mutableStateOf(false) }
    var questionInput by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Polls Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Default.Poll, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    Text("استطلاعات الرأي", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = { showCreatePoll = true },
                    modifier = Modifier.testTag("create_poll_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("استطلاع")
                }
            }
        }

        if (polls.isEmpty()) {
            item {
                Text(
                    text = "أنشئ استطلاع رأي مباشر لقياس تفاعل المتدربين.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(polls, key = { "poll_${it.id}" }) { poll ->
                val options = poll.optionsJoined.split("|")
                val votes = poll.votesJoined.split("|").map { it.toIntOrNull() ?: 0 }
                val totalVotes = votes.sum().coerceAtLeast(1)

                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = poll.question,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { onTogglePollClosed(poll) }) {
                                Text(if (poll.isClosed) "مغلق" else "إغلاق")
                            }
                        }
                        options.forEachIndexed { idx, opt ->
                            val count = votes.getOrElse(idx) { 0 }
                            val ratio = if (votes.sum() == 0) 0f else count.toFloat() / totalVotes
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(enabled = !poll.isClosed) { onVotePoll(poll, idx) }
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(opt, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                        Text(
                                            "$count (${(ratio * 100).toInt()}%)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    LinearProgressIndicator(
                                        progress = { ratio },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(50))
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item { HorizontalDivider() }

        // Q&A Section
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Default.QuestionAnswer, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(20.dp))
                Text("الأسئلة والأجوبة (Q&A)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = questionInput,
                    onValueChange = { questionInput = it },
                    placeholder = { Text("اطرح سؤالاً للمدرب...") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        if (questionInput.isNotBlank()) {
                            onAskQuestion(questionInput)
                            questionInput = ""
                        }
                    }
                ) { Text("طرح") }
            }
        }

        items(questions, key = { "qa_${it.id}" }) { q ->
            Surface(
                color = if (q.isAnswered) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLow
                },
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(q.questionText, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = q.authorName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = { onUpvoteQuestion(q) }) {
                                Icon(Icons.Default.ThumbUp, contentDescription = "تصويت للسؤال", modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(q.upvotes.toString())
                            }
                            TextButton(onClick = { onToggleQuestionAnswered(q) }) {
                                Icon(
                                    Icons.Default.CheckCircle,
                                    contentDescription = "تحديد كمجاب",
                                    tint = if (q.isAnswered) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (q.isAnswered) "تمت الإجابة" else "إجابة")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreatePoll) {
        CreatePollDialog(
            onDismiss = { showCreatePoll = false },
            onConfirm = { q, opts ->
                showCreatePoll = false
                onCreatePoll(q, opts)
            }
        )
    }
}

@Composable
private fun CreatePollDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, List<String>) -> Unit
) {
    var question by remember { mutableStateOf("") }
    var opt1 by remember { mutableStateOf("") }
    var opt2 by remember { mutableStateOf("") }
    var opt3 by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("إنشاء استطلاع رأي مباشر", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = question,
                    onValueChange = { question = it },
                    label = { Text("سؤال الاستطلاع") },
                    placeholder = { Text("هل المادة التدريبية واضحة؟") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = opt1,
                    onValueChange = { opt1 = it },
                    label = { Text("الخيار الأول") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = opt2,
                    onValueChange = { opt2 = it },
                    label = { Text("الخيار الثاني") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = opt3,
                    onValueChange = { opt3 = it },
                    label = { Text("الخيار الثالث (اختياري)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(question, listOf(opt1, opt2, opt3).filter { it.isNotBlank() }) },
                enabled = question.isNotBlank() && opt1.isNotBlank() && opt2.isNotBlank()
            ) { Text("نشر الاستطلاع") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}

@Composable
fun MeetingMinutesSidebarTab(
    notes: List<MeetingNoteEntity>,
    onAddNote: (content: String, isActionItem: Boolean, assignee: String) -> Unit,
    onToggleCompleted: (MeetingNoteEntity) -> Unit,
    onDeleteNote: (Long) -> Unit,
    onExportMinutes: () -> Unit
) {
    var noteInput by remember { mutableStateOf("") }
    var assigneeInput by remember { mutableStateOf("") }
    var isActionItem by remember { mutableStateOf(true) }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                OutlinedButton(
                    onClick = onExportMinutes,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("export_meeting_minutes_button")
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("تصدير ومشاركة محضر الاجتماع")
                }
            }

            if (notes.isEmpty()) {
                item {
                    Text(
                        text = "سجّل محضر الجلسة ومهام المتابعة هنا (تحفظ تلقائياً في قاعدة البيانات المحلية).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(notes, key = { "note_${it.id}" }) { note ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (note.isActionItem) {
                                Checkbox(
                                    checked = note.isCompleted,
                                    onCheckedChange = { onToggleCompleted(note) }
                                )
                            }
                            Column(modifier = Modifier.weight(1f).padding(horizontal = 4.dp)) {
                                Text(
                                    text = note.content,
                                    style = MaterialTheme.typography.bodyMedium,
                                    textDecoration = if (note.isActionItem && note.isCompleted) {
                                        TextDecoration.LineThrough
                                    } else null
                                )
                                val meta = buildString {
                                    append(if (note.isActionItem) "مهمة متابعة" else "ملاحظة")
                                    if (note.assigneeName.isNotBlank()) append(" • المسؤول: ${note.assigneeName}")
                                }
                                Text(
                                    text = meta,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { onDeleteNote(note.id) }) {
                                Icon(
                                    Icons.Default.DeleteOutline,
                                    contentDescription = "حذف الملاحظة",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }

        HorizontalDivider()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = isActionItem,
                    onClick = { isActionItem = true },
                    label = { Text("مهمة متابعة") }
                )
                FilterChip(
                    selected = !isActionItem,
                    onClick = { isActionItem = false },
                    label = { Text("ملاحظة محضر") }
                )
            }
            if (isActionItem) {
                OutlinedTextField(
                    value = assigneeInput,
                    onValueChange = { assigneeInput = it },
                    placeholder = { Text("اسم المسؤول عن المهمة (اختياري)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = noteInput,
                    onValueChange = { noteInput = it },
                    placeholder = { Text(if (isActionItem) "اكتب مهمة جديدة..." else "اكتب نقطة في المحضر...") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        if (noteInput.isNotBlank()) {
                            onAddNote(noteInput, isActionItem, assigneeInput)
                            noteInput = ""
                            assigneeInput = ""
                        }
                    }
                ) { Text("حفظ") }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProToolsBottomSheet(
    isTileView: Boolean,
    currentPasscode: String,
    breakoutRooms: List<BreakoutRoomModel>,
    activeBreakoutRoom: BreakoutRoomModel?,
    activityTimerRemainingSec: Int,
    onDismiss: () -> Unit,
    onToggleTileView: () -> Unit,
    onMuteEveryone: () -> Unit,
    onToggleSubtitles: () -> Unit,
    onEnterPipMode: () -> Unit,
    onUpdatePasscode: (String) -> Unit,
    onCreateBreakoutRoom: (String) -> Unit,
    onSwitchBreakoutRoom: (BreakoutRoomModel) -> Unit,
    onReturnToMainRoom: () -> Unit,
    onStartTimer: (Int) -> Unit,
    onStopTimer: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var newBreakoutName by remember { mutableStateOf("") }
    var passcodeInput by remember(currentPasscode) { mutableStateOf(currentPasscode) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "أدوات الاحتراف والتحكم المتقدم",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            // Quick Pro Controls
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(onClick = { onToggleTileView(); onDismiss() }) {
                    Icon(Icons.Default.GridView, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isTileView) "العرض العادي" else "عرض الشبكة (Gallery)")
                }
                OutlinedButton(onClick = { onToggleSubtitles(); onDismiss() }) {
                    Icon(Icons.Default.ClosedCaption, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("الترجمة الفورية CC")
                }
                OutlinedButton(onClick = { onMuteEveryone(); onDismiss() }) {
                    Icon(Icons.Default.VolumeOff, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("كتم الجميع (مضيف)")
                }
                OutlinedButton(onClick = { onDismiss(); onEnterPipMode() }) {
                    Icon(Icons.Default.PictureInPictureAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("صورة داخل صورة PiP")
                }
            }

            HorizontalDivider()

            // Training Countdown Timer
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Default.Timer, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                    Text("مؤقت النشاط التدريبي (Workshop Timer)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(5, 10, 15, 30).forEach { mins ->
                        FilterChip(
                            selected = false,
                            onClick = { onStartTimer(mins); onDismiss() },
                            label = { Text("$mins دقائق") }
                        )
                    }
                    if (activityTimerRemainingSec > 0) {
                        FilterChip(
                            selected = true,
                            onClick = { onStopTimer() },
                            label = { Text("إيقاف المؤقت") }
                        )
                    }
                }
            }

            HorizontalDivider()

            // Breakout Rooms
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.Groups, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("الغرف الفرعية للمجموعات (Breakout Rooms)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    if (activeBreakoutRoom != null) {
                        TextButton(onClick = { onReturnToMainRoom(); onDismiss() }) {
                            Text("الغرفة الرئيسية")
                        }
                    }
                }

                breakoutRooms.forEach { room ->
                    val isCurrent = activeBreakoutRoom?.id == room.id
                    Surface(
                        color = if (isCurrent) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(room.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                            Button(
                                onClick = {
                                    if (isCurrent) onReturnToMainRoom() else onSwitchBreakoutRoom(room)
                                    onDismiss()
                                }
                            ) {
                                Text(if (isCurrent) "عودة للرئيسية" else "انتقال")
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = newBreakoutName,
                        onValueChange = { newBreakoutName = it },
                        placeholder = { Text("اسم غرفة فرعية جديدة...") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            onCreateBreakoutRoom(newBreakoutName)
                            newBreakoutName = ""
                        }
                    ) { Text("إضافة") }
                }
            }

            HorizontalDivider()

            // Room Passcode Lock
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                    Text("قفل أمان الغرفة بكلمة مرور", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = passcodeInput,
                        onValueChange = { passcodeInput = it },
                        placeholder = { Text("أدخل كلمة مرور لقفل الغرفة") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(onClick = { onUpdatePasscode(passcodeInput); onDismiss() }) {
                        Text("تطبيق")
                    }
                }
            }
        }
    }
}

@Composable
fun PostMeetingRecapDialog(
    recap: MeetingRecap,
    onDismiss: () -> Unit,
    onShareReport: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val mins = recap.durationSeconds / 60
    val secs = recap.durationSeconds % 60
    val att = recap.attendanceReport
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        title = { Text("ملخص البث وتقرير الحضور التلقائي", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "${recap.title} (${recap.roomCode})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        RecapRow("مدة الجلسة", "$mins دقيقة و $secs ثانية")
                        RecapRow("إجمالي الحضور", "${att?.totalParticipants ?: recap.attendeeCount} مشارك")
                        if (att != null) {
                            RecapRow("الذروة / متوسط البقاء", "${att.peakParticipants} • ${att.averageStayMinutes} د")
                            RecapRow("حاضر / جزئي / غائب", "${att.presentCount} / ${att.partialCount} / ${att.absentCount}")
                        }
                        RecapRow("رسائل الدردشة المحفوظة", "${recap.messagesCount} رسالة")
                        RecapRow("نقاط المحضر والمهام", "${recap.notesCount} (منجز: ${recap.completedActionsCount})")
                    }
                }
                if (att != null) {
                    Text(
                        text = "تم حفظ تقرير الحضور تلقائياً في أرشيف «البث واللقاءات» ومكتبة القناة.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        androidx.compose.material3.OutlinedButton(
                            onClick = {
                                runCatching {
                                    val csvFile = com.example.meeting.AttendanceReportEngine.exportCsvFile(context, att)
                                    com.example.media.LocalLibraryFileHelper.shareLocalFile(
                                        context = context,
                                        localPath = csvFile.absolutePath,
                                        mimeType = "text/csv",
                                        title = "تصدير تقرير الحضور CSV"
                                    )
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("تصدير CSV", maxLines = 1, softWrap = false)
                        }
                        androidx.compose.material3.FilledTonalButton(
                            onClick = {
                                runCatching {
                                    val pdfFile = com.example.meeting.AttendanceReportEngine.exportPdfFile(context, att)
                                    com.example.media.LocalLibraryFileHelper.shareLocalFile(
                                        context = context,
                                        localPath = pdfFile.absolutePath,
                                        mimeType = "application/pdf",
                                        title = "تصدير تقرير الحضور PDF"
                                    )
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("تصدير PDF", maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onShareReport) {
                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("مشاركة المحضر")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إغلاق") }
        }
    )
}

@Composable
private fun RecapRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
    }
}
