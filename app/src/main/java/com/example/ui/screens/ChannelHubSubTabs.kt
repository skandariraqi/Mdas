package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PresentToAll
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Slideshow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.LibraryFileEntity
import com.example.data.local.RecordingEntity
import com.example.data.local.SavedMessageEntity
import com.example.media.LocalLibraryFileHelper
import com.example.ui.components.formatArabicDateTime
import com.example.ui.theme.LiveRed

@Composable
internal fun LearningLibraryTab(
    libraryFiles: List<LibraryFileEntity>,
    onUploadFileClick: () -> Unit,
    onCreateSlidesClick: () -> Unit,
    onOpenViewer: (LibraryFileEntity) -> Unit,
    onPresentLive: (LibraryFileEntity) -> Unit,
    onDeleteLibraryFile: (LibraryFileEntity) -> Unit
) {
    val context = LocalContext.current
    var selectedFileFilter by remember { mutableStateOf("الكل") }
    val fileFilters = listOf("الكل", "شرائح", "كتاب PDF", "صورة", "مرفق")
    val filteredFiles = remember(libraryFiles, selectedFileFilter) {
        if (selectedFileFilter == "الكل") libraryFiles
        else libraryFiles.filter { it.fileType == selectedFileFilter }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onUploadFileClick,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("upload_library_file_button")
                ) {
                    Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("رفع كتاب / ملف")
                }
                FilledTonalButton(
                    onClick = onCreateSlidesClick,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("create_pdf_slides_button")
                ) {
                    Icon(Icons.Default.Slideshow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("إنشاء شرائح")
                }
            }
        }

        if (libraryFiles.isNotEmpty()) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(fileFilters) { f ->
                        FilterChip(
                            selected = selectedFileFilter == f,
                            onClick = { selectedFileFilter = f },
                            label = { Text(f) }
                        )
                    }
                }
            }
        }

        if (filteredFiles.isEmpty()) {
            item {
                CleanHubEmptyState(
                    icon = Icons.Default.Book,
                    title = "المكتبة التعليمية جاهزة",
                    subtitle = "ارفع الكتب الرقمية (PDF) أو أنشئ عروض شرائح مباشرة لعرضها أثناء الاجتماعات والدروس."
                )
            }
        } else {
            items(filteredFiles, key = { it.id }) { file ->
                CleanLibraryFileCard(
                    file = file,
                    onOpenViewer = { onOpenViewer(file) },
                    onPresentLive = { onPresentLive(file) },
                    onShare = {
                        LocalLibraryFileHelper.shareLocalFile(context, file.localPath, file.mimeType, file.title)
                    },
                    onDelete = { onDeleteLibraryFile(file) }
                )
            }
        }
    }
}

@Composable
internal fun MeetingRecordingsTab(
    recordings: List<RecordingEntity>,
    playingRecordingId: Long?,
    onTogglePlayRecording: (RecordingEntity) -> Unit,
    onDeleteRecording: (RecordingEntity) -> Unit
) {
    val context = LocalContext.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (recordings.isEmpty()) {
            item {
                CleanHubEmptyState(
                    icon = Icons.Default.FiberManualRecord,
                    title = "لا توجد تسجيلات بعد",
                    subtitle = "عند الضغط على زر التسجيل داخل أي اجتماع أو محاضرة، سيتم حفظ التسجيل هنا للعودة إليه لاحقاً."
                )
            }
        } else {
            items(recordings, key = { it.id }) { rec ->
                val isPlaying = playingRecordingId == rec.id
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = rec.meetingTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "المدة: %02d:%02d • ${LocalLibraryFileHelper.formatFileSize(rec.fileSizeBytes)}"
                                    .format(rec.durationSeconds / 60, rec.durationSeconds % 60),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = formatArabicDateTime(rec.createdAtMillis),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { onTogglePlayRecording(rec) }) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                                    contentDescription = if (isPlaying) "إيقاف التشغيل" else "تشغيل التسجيل",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(
                                onClick = {
                                    LocalLibraryFileHelper.shareLocalFile(context, rec.filePath, "audio/mp4", rec.meetingTitle)
                                }
                            ) {
                                Icon(Icons.Default.Share, contentDescription = "مشاركة التسجيل")
                            }
                            IconButton(onClick = { onDeleteRecording(rec) }) {
                                Icon(
                                    Icons.Default.DeleteOutline,
                                    contentDescription = "حذف التسجيل",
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

@Composable
internal fun SavedBookmarksTab(
    savedMessages: List<SavedMessageEntity>,
    libraryFiles: List<LibraryFileEntity>,
    onAddSavedNote: (title: String, content: String) -> Unit,
    onDeleteSavedMessage: (Long) -> Unit,
    onJoinRoomCode: (String) -> Unit,
    onOpenFile: (LibraryFileEntity) -> Unit
) {
    var showAddNoteDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            FilledTonalButton(
                onClick = { showAddNoteDialog = true },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("إضافة ملاحظة شخصية محفوظة")
            }
        }

        if (savedMessages.isEmpty()) {
            item {
                CleanHubEmptyState(
                    icon = Icons.Default.Bookmark,
                    title = "مساحتك الخاصة للمحفوظات",
                    subtitle = "احفظ الرسائل المهمة من أي قناة أو دوّن ملاحظاتك وروابط دروسك للوصول السريع إليها."
                )
            }
        } else {
            items(savedMessages, key = { it.id }) { item ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${item.sourceLabel} • ${formatArabicDateTime(item.createdAtMillis)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(onClick = { onDeleteSavedMessage(item.id) }) {
                                Icon(
                                    Icons.Default.DeleteOutline,
                                    contentDescription = "حذف المحفوظة",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                        Text(item.content, style = MaterialTheme.typography.bodyMedium)
                        if (!item.linkedRoomCode.isNullOrBlank()) {
                            OutlinedButton(onClick = { onJoinRoomCode(item.linkedRoomCode) }) {
                                Text("انضمام للغرفة ${item.linkedRoomCode}")
                            }
                        }
                        if (item.attachedFileId != null) {
                            OutlinedButton(onClick = {
                                libraryFiles.firstOrNull { it.id == item.attachedFileId }?.let(onOpenFile)
                            }) {
                                Text("فتح الملف المرفق")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddNoteDialog) {
        var noteTitle by remember { mutableStateOf("") }
        var noteBody by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddNoteDialog = false },
            title = { Text("ملاحظة محفوظة جديدة", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = noteTitle,
                        onValueChange = { noteTitle = it },
                        label = { Text("العنوان") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = noteBody,
                        onValueChange = { noteBody = it },
                        label = { Text("المحتوى أو الرابط") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (noteBody.isNotBlank()) {
                            onAddSavedNote(noteTitle, noteBody)
                            showAddNoteDialog = false
                        }
                    },
                    enabled = noteBody.isNotBlank()
                ) { Text("حفظ") }
            },
            dismissButton = {
                TextButton(onClick = { showAddNoteDialog = false }) { Text("إلغاء") }
            }
        )
    }
}

@Composable
internal fun CleanHubEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 40.dp, horizontal = 24.dp),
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
                imageVector = icon,
                contentDescription = null,
                tint = if (icon == Icons.Default.FiberManualRecord) LiveRed else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp)
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun CleanLibraryFileCard(
    file: LibraryFileEntity,
    onOpenViewer: () -> Unit,
    onPresentLive: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    val icon = when (file.fileType) {
        "شرائح" -> Icons.Default.Slideshow
        "كتاب PDF" -> Icons.Default.Book
        "صورة" -> Icons.Default.Image
        else -> Icons.Default.Description
    }
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = file.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${file.fileType} • ${LocalLibraryFileHelper.formatFileSize(file.fileSizeBytes)} • ${file.uploadedBy}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row {
                    IconButton(onClick = onShare) {
                        Icon(Icons.Default.Share, contentDescription = "مشاركة الملف")
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "حذف الملف", tint = MaterialTheme.colorScheme.error)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(onClick = onOpenViewer, shape = RoundedCornerShape(12.dp)) {
                        Text("قراءة")
                    }
                    Button(onClick = onPresentLive, shape = RoundedCornerShape(12.dp)) {
                        Icon(Icons.Default.PresentToAll, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("عرض")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CreateChannelDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String, String, Boolean, Boolean, Int, String, String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var handle by remember { mutableStateOf("") }
    var spaceType by remember { mutableStateOf("قناة تدريس") }
    var isPrivate by remember { mutableStateOf(false) }
    var isBroadcastOnly by remember { mutableStateOf(true) }
    var slowModeSeconds by remember { mutableIntStateOf(0) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("إنشاء قناة أو مساحة تدريس", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("اسم القناة أو المساحة") },
                    placeholder = { Text("مثال: دفعة التدريب الأولى") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = handle,
                    onValueChange = { handle = it.replace(" ", "").lowercase() },
                    label = { Text("المعرّف العام (@handle) — اختياري") },
                    placeholder = { Text("madasadaf_course1") },
                    prefix = { Text("@") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text("وصف مختصر") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("نوع المساحة", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("قناة تدريس", "مجموعة نقاش", "عامة").forEach { type ->
                        FilterChip(
                            selected = spaceType == type,
                            onClick = {
                                spaceType = type
                                isBroadcastOnly = (type == "قناة تدريس")
                            },
                            label = { Text(type) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("قناة بث رسمية (النشر للأستاذ والمشرفين)", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = isBroadcastOnly, onCheckedChange = { isBroadcastOnly = it })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("مساحة خاصة بدعوة مشفّرة", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = isPrivate, onCheckedChange = { isPrivate = it })
                }
                Text("الوضع البطيء (Slowmode)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0 to "إيقاف", 10 to "10ث", 30 to "30ث", 60 to "60ث").forEach { (sec, lbl) ->
                        FilterChip(selected = slowModeSeconds == sec, onClick = { slowModeSeconds = sec }, label = { Text(lbl) })
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cat = when (spaceType) {
                        "قناة تدريس" -> "تدريب"
                        "مجموعة نقاش" -> "فريق"
                        else -> "عام"
                    }
                    onConfirm(name, desc, cat, isPrivate, isBroadcastOnly, slowModeSeconds, spaceType, handle, spaceType)
                },
                enabled = name.isNotBlank()
            ) { Text("إنشاء") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}

@Composable
internal fun CreatePdfSlidesDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, List<Pair<String, String>>) -> Unit
) {
    var deckTitle by remember { mutableStateOf("") }
    var slide1Title by remember { mutableStateOf("أهداف الجلسة التدريبية") }
    var slide1Body by remember { mutableStateOf("مراجعة خطة العمل\nتوزيع المهام على الفرق\nتطبيق عملي مباشر") }
    var slide2Title by remember { mutableStateOf("المحاور الرئيسية والملخص") }
    var slide2Body by remember { mutableStateOf("أهم المخرجات والتوصيات\nالجدول الزمني للتسليم\nالأسئلة والنقاش المفتوح") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("إنشاء عرض شرائح PDF", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = deckTitle,
                    onValueChange = { deckTitle = it },
                    label = { Text("عنوان العرض التقديمي") },
                    placeholder = { Text("مثال: ملخص المحاضرة الأولى") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(value = slide1Title, onValueChange = { slide1Title = it }, label = { Text("عنوان الشريحة الأولى") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = slide1Body, onValueChange = { slide1Body = it }, label = { Text("نقاط الشريحة الأولى") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = slide2Title, onValueChange = { slide2Title = it }, label = { Text("عنوان الشريحة الثانية") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = slide2Body, onValueChange = { slide2Body = it }, label = { Text("نقاط الشريحة الثانية") }, minLines = 3, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(
                        deckTitle.ifBlank { "عرض شرائح مَدَى سَدْف" },
                        listOf(slide1Title to slide1Body, slide2Title to slide2Body)
                    )
                }
            ) { Text("إنشاء PDF") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}
