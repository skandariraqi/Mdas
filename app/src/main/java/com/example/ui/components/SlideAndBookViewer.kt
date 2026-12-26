package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.NavigateBefore
import androidx.compose.material.icons.automirrored.filled.NavigateNext
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.LibraryFileEntity
import com.example.media.LocalLibraryFileHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun SlideAndBookStageViewer(
    file: LibraryFileEntity,
    isLivePresentation: Boolean,
    onClose: () -> Unit,
    onBroadcastPage: ((Int, Int) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isPdf = file.mimeType == "application/pdf" || file.fileName.lowercase().endsWith(".pdf")
    val isImage = file.mimeType.startsWith("image/") || file.fileType == "صورة"

    var currentPage by remember(file.id) { mutableIntStateOf(0) }
    var pageCount by remember(file.id) { mutableIntStateOf(0) }
    var renderedBitmap by remember(file.id) { mutableStateOf<Bitmap?>(null) }
    var isLoading by remember(file.id) { mutableStateOf(isPdf) }
    var errorText by remember(file.id) { mutableStateOf<String?>(null) }

    LaunchedEffect(file.localPath, currentPage, isPdf) {
        if (!isPdf) return@LaunchedEffect
        isLoading = true
        errorText = null
        val result = withContext(Dispatchers.IO) {
            runCatching {
                val f = File(file.localPath)
                if (!f.exists()) error("الملف غير موجود في التخزين المحلي")
                ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        val total = renderer.pageCount
                        val safeIdx = currentPage.coerceIn(0, (total - 1).coerceAtLeast(0))
                        val bmp = if (total > 0) {
                            renderer.openPage(safeIdx).use { page ->
                                val scale = 1.6f
                                val w = (page.width * scale).toInt().coerceIn(320, 1600)
                                val h = (page.height * scale).toInt().coerceIn(240, 2000)
                                val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                                bitmap.eraseColor(AndroidColor.WHITE)
                                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                bitmap
                            }
                        } else null
                        total to bmp
                    }
                }
            }
        }
        result.onSuccess { (total, bmp) ->
            pageCount = total
            renderedBitmap = bmp
        }.onFailure { err ->
            errorText = err.localizedMessage ?: "تعذر عرض ملف PDF"
        }
        isLoading = false
    }

    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Presenter Header Bar
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isLivePresentation) "عرض مباشر: ${file.title}" else file.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isPdf && pageCount > 0) {
                                "${file.fileType} • صفحة ${currentPage + 1} من $pageCount"
                            } else {
                                "${file.fileType} • ${LocalLibraryFileHelper.formatFileSize(file.fileSizeBytes)}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                LocalLibraryFileHelper.shareLocalFile(
                                    context,
                                    file.localPath,
                                    file.mimeType,
                                    file.title
                                )
                            }
                        ) {
                            Icon(Icons.Default.Share, contentDescription = "مشاركة الملف")
                        }
                        IconButton(onClick = onClose) {
                            Icon(Icons.Default.Close, contentDescription = "إغلاق العرض")
                        }
                    }
                }
            }

            // Stage Canvas
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(Color(0xFF141E1C)),
                contentAlignment = Alignment.Center
            ) {
                when {
                    isPdf && isLoading -> CircularProgressIndicator(color = Color(0xFF56DFC4))
                    isPdf && errorText != null -> {
                        Text(
                            text = errorText ?: "تعذر قراءة الملف",
                            color = Color.White,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                    isPdf && renderedBitmap != null -> {
                        Image(
                            bitmap = renderedBitmap!!.asImageBitmap(),
                            contentDescription = "صفحة ${currentPage + 1} من ${file.title}",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(8.dp)
                        )
                    }
                    isImage -> {
                        AsyncImage(
                            model = File(file.localPath),
                            contentDescription = file.title,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(8.dp)
                        )
                    }
                    else -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(20.dp)
                        ) {
                            Icon(
                                Icons.Default.Description,
                                contentDescription = null,
                                tint = Color(0xFF56DFC4),
                                modifier = Modifier.size(54.dp)
                            )
                            Text(
                                text = file.fileName,
                                color = Color.White,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "مرفق محفوظ محلياً (${LocalLibraryFileHelper.formatFileSize(file.fileSizeBytes)})",
                                color = Color(0xFFC5DDD7),
                                style = MaterialTheme.typography.bodySmall
                            )
                            Button(
                                onClick = {
                                    LocalLibraryFileHelper.shareLocalFile(
                                        context,
                                        file.localPath,
                                        file.mimeType,
                                        file.title
                                    )
                                }
                            ) {
                                Text("فتح أو مشاركة المرفق")
                            }
                        }
                    }
                }
            }

            // Bottom Slide / Page Navigation Bar for PDFs
            if (isPdf && pageCount > 0) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { if (currentPage > 0) currentPage -= 1 },
                            enabled = currentPage > 0
                        ) {
                            Icon(Icons.AutoMirrored.Filled.NavigateBefore, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text("السابقة")
                        }

                        if (onBroadcastPage != null) {
                            Button(
                                onClick = { onBroadcastPage(currentPage + 1, pageCount) },
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("مشاركة الصفحة ${currentPage + 1}")
                            }
                        } else {
                            Text(
                                text = "${currentPage + 1} / $pageCount",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        OutlinedButton(
                            onClick = { if (currentPage < pageCount - 1) currentPage += 1 },
                            enabled = currentPage < pageCount - 1
                        ) {
                            Text("التالية")
                            Icon(Icons.AutoMirrored.Filled.NavigateNext, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}
