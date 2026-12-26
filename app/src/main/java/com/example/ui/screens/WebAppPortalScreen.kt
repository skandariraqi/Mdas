package com.example.ui.screens

import android.annotation.SuppressLint
import android.content.Intent
import android.webkit.PermissionRequest
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.InstallDesktop
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.PhoneIphone
import androidx.compose.material.icons.filled.Preview
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.ui.components.SafeUrlHelper
import com.example.ui.components.copyTextToClipboard

/**
 * Official Cloud Web App Portal («مَدَى سَدْف ويب») — modeled after Telegram Web & WhatsApp Web.
 * Zero local LAN server or HTTP cleartext ports: everything uses the official HTTPS domain,
 * quick device pairing codes, cross-platform PWA installation (iPhone, iPad, Mac, Windows, Android),
 * and an instant interactive HTTPS preview of «مَدَى سَدْف ويب».
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebAppPortalScreen(
    officialWebUrl: String,
    webPairingCode: String,
    bundledWebAppHtml: String,
    isAdmin: Boolean,
    onRegeneratePairingCode: () -> Unit,
    onUpdateOfficialWebUrl: (String) -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var showEmbeddedPreview by remember { mutableStateOf(false) }
    var showDomainDialog by remember { mutableStateOf(false) }
    var domainInput by remember(officialWebUrl) { mutableStateOf(officialWebUrl) }

    val quickPairUrl = "${officialWebUrl.trimEnd('/')}/?pair=$webPairingCode"

    if (showEmbeddedPreview) {
        Column(modifier = Modifier.fillMaxSize()) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "مَدَى سَدْف ويب — معاينة تفاعلية كاملة (PWA)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = officialWebUrl,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = { showEmbeddedPreview = false }) {
                        Icon(Icons.Default.Close, contentDescription = "إغلاق المعاينة")
                    }
                }
            }

            SafeEmbeddedWebAppView(
                officialWebUrl = officialWebUrl,
                htmlContent = bundledWebAppHtml,
                onMessage = onMessage,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            )
        }
        return
    }

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val isSplitFoldable = maxWidth >= 780.dp
        Row(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 900.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0xFF0C5649),
                            border = BorderStroke(1.dp, Color(0xFFE5C169)),
                            modifier = Modifier.size(54.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.mada_sadaf_icon_1798297429296),
                                contentDescription = "شعار مَدَى سَدْف ويب",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "مَدَى سَدْف ويب (الموقع الرسمي)",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "موقع وتطبيق ويب سحابي رسمي يعمل عبر HTTPS من أي مكان — أسوةً بتيليجرام ويب وواتساب ويب — قابل للتثبيت على الآيفون والآيباد والكمبيوتر.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Official HTTPS Website & Live Preview Card
                item {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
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
                                    Icon(
                                        Icons.Default.Public,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(28.dp)
                                    )
                                    Column {
                                        Text(
                                            text = "بوابة مَدَى سَدْف ويب الرسمية (HTTPS)",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "اتصال سحابي مشفر بالكامل • لا يعتمد على شبكة محلية",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                if (isAdmin) {
                                    IconButton(
                                        onClick = {
                                            domainInput = officialWebUrl
                                            showDomainDialog = true
                                        },
                                        modifier = Modifier.testTag("edit_official_domain_button")
                                    ) {
                                        Icon(
                                            Icons.Default.Edit,
                                            contentDescription = "تخصيص النطاق الرسمي"
                                        )
                                    }
                                }
                            }

                            UrlRowBox(
                                label = "رابط الموقع الرسمي لتطبيق مَدَى سَدْف ويب",
                                url = officialWebUrl,
                                onCopy = {
                                    copyTextToClipboard(context, "رابط مَدَى سَدْف ويب", officialWebUrl)
                                    onMessage("تم نسخ رابط الموقع الرسمي: $officialWebUrl")
                                }
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = { showEmbeddedPreview = true },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("preview_webapp_embedded")
                                ) {
                                    Icon(Icons.Default.Preview, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("معاينة مَدَى سَدْف ويب")
                                }
                                OutlinedButton(
                                    onClick = {
                                        SafeUrlHelper.openExternalHttpsUrl(context, officialWebUrl, onMessage)
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("open_webapp_external_browser")
                                ) {
                                    Icon(Icons.Default.OpenInBrowser, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("فتح في المتصفح")
                                }
                            }

                            OutlinedButton(
                                onClick = {
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(
                                            Intent.EXTRA_TEXT,
                                            "انضم إلينا على منصة «مَدَى سَدْف» للتواصل والتعلم والاجتماعات المرئية عبر الويب أو ثبّت التطبيق على الآيفون والحاسوب:\n$officialWebUrl"
                                        )
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "مشاركة رابط مَدَى سَدْف ويب"))
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("share_official_webapp_button")
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("مشاركة الرابط الرسمي مع الفريق والطلاب")
                            }
                        }
                    }
                }

                // Device Linking Card (Telegram Web / WhatsApp Web Style)
                item {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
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
                                    Icon(Icons.Default.Link, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                    Text(
                                        text = "ربط جهاز جديد (مثل واتساب ويب وتيليجرام ويب)",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                IconButton(
                                    onClick = onRegeneratePairingCode,
                                    modifier = Modifier.testTag("refresh_web_pair_code_button")
                                ) {
                                    Icon(Icons.Default.Refresh, contentDescription = "توليد رمز ربط جديد")
                                }
                            }
                            Text(
                                text = "افتح مَدَى سَدْف ويب على حاسوبك أو جهاز الآيفون واضغط «ربط بالهاتف»، ثم أدخل رمز الربط التالي أو افتح الرابط السريع:",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = "رمز ربط الجلسة النشط",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = webPairingCode,
                                            style = MaterialTheme.typography.headlineSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            copyTextToClipboard(context, "رمز ربط مَدَى سَدْف ويب", webPairingCode)
                                            onMessage("تم نسخ رمز الربط: $webPairingCode")
                                        }
                                    ) {
                                        Icon(Icons.Default.ContentCopy, contentDescription = "نسخ رمز الربط")
                                    }
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    copyTextToClipboard(context, "رابط الدخول السريع", quickPairUrl)
                                    onMessage("تم نسخ رابط الربط السريع")
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("نسخ رابط الربط السريع المباشر")
                            }
                        }
                    }
                }

                // Cross-Platform Official PWA Installation Guide (iPhone, iPad, PC, Mac, Android)
                item {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.Devices, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text(
                                    text = "تثبيت مَدَى سَدْف كتطبيق مستقل (PWA) على جميع الأجهزة",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = "لأن «مَدَى سَدْف ويب» موقع رسمي مؤمّن بـ HTTPS ويحتوي على ملف manifest.webmanifest وService Worker وأيقونات Apple Touch، يمكنك تثبيته كتطبيق كامل بدون الحاجة لمتجر App Store:",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            InstallDeviceGuideCard(
                                icon = Icons.Default.PhoneIphone,
                                title = "الآيفون والآيباد (iPhone / iPad — Safari)",
                                steps = "1) افتح الموقع الرسمي ($officialWebUrl) في متصفح Safari.\n2) اضغط زر المشاركة ⬆️ أسفل الشاشة.\n3) اختر «إضافة إلى الشاشة الرئيسية» (Add to Home Screen) ثم «إضافة»."
                            )
                            InstallDeviceGuideCard(
                                icon = Icons.Default.InstallDesktop,
                                title = "الحاسوب (Windows و Mac — Chrome أو Edge)",
                                steps = "1) افتح ($officialWebUrl) في متصفح Chrome أو Edge.\n2) اضغط زر «📲 تثبيت التطبيق» أو أيقونة التثبيت في شريط العنوان ليظهر كبرنامج مستقل على سطح المكتب."
                            )
                            InstallDeviceGuideCard(
                                icon = Icons.Default.Devices,
                                title = "الأجهزة اللوحية وهواتف Android",
                                steps = "افتح الرابط الرسمي في Chrome واضغط «⬇️ تثبيت مَدَى سَدْف الآن» أو من قائمة ⋮ اختر «تثبيت التطبيق»."
                            )
                        }
                    }
                }

                // Cloud Hosting Readiness Card (for the App Owner)
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.CloudDone, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text(
                                    text = "مزايا تطبيق مَدَى سَدْف ويب وجاهزية الاستضافة الرسمية",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            WebFeatureRow("حزمة الويب الرسمية (index.html + manifest.webmanifest + sw.js + apple-touch-icon.png + icon-512.png) جاهزة للرفع مباشرة على Firebase Hosting أو Cloudflare Pages أو Vercel بنطاقك الرسمي.")
                            WebFeatureRow("واجهة عربية متجاوبة RTL كاملة قابلة للتثبيت على iPhone و iPad و Windows و Mac.")
                            WebFeatureRow("الرسائل الخاصة، المتابعة، الاتصال الصوتي والفيديو المباشر، والقنوات والمكتبة.")
                            WebFeatureRow("دمج كامل لـ Jitsi Meet API مع روابط الغرف المباشرة (?room=LIQ-XXXX).")
                            WebFeatureRow("أمان نقل مشفر بالكامل عبر HTTPS فقط بدون أي منافذ محلية مفتوحة.")
                            if (isAdmin) {
                                OutlinedButton(
                                    onClick = {
                                        domainInput = officialWebUrl
                                        showDomainDialog = true
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("تخصيص نطاق الموقع الرسمي (Domain)")
                                }
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }

            if (isSplitFoldable) {
                Surface(
                    tonalElevation = 1.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .weight(1.1f)
                        .fillMaxSize()
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "معاينة حية لتطبيق مَدَى سَدْف ويب (الشاشة القابلة للطي / اللوحية)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            )
                        }
                        SafeEmbeddedWebAppView(
                            officialWebUrl = officialWebUrl,
                            htmlContent = bundledWebAppHtml,
                            onMessage = onMessage,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        )
                    }
                }
            }
        }
    }

    if (showDomainDialog) {
        AlertDialog(
            onDismissRequest = { showDomainDialog = false },
            icon = { Icon(Icons.Default.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text("تخصيص رابط الموقع الرسمي (HTTPS)", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "أدخل رابط استضافة «مَدَى سَدْف ويب» الرسمي (مثل نطاق Firebase Hosting أو نطاقك الخاص) ليتم استخدامه في جميع روابط الدعوات والتثبيت:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = domainInput,
                        onValueChange = { domainInput = it },
                        label = { Text("رابط الموقع الرسمي") },
                        placeholder = { Text("https://web.madasadaf.com") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateOfficialWebUrl(domainInput)
                        showDomainDialog = false
                    }
                ) {
                    Text("حفظ النطاق")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDomainDialog = false }) {
                    Text("إلغاء")
                }
            }
        )
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun SafeEmbeddedWebAppView(
    officialWebUrl: String,
    htmlContent: String,
    onMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            WebView(ctx).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.allowFileAccess = false
                settings.allowContentAccess = false
                settings.mediaPlaybackRequiresUserGesture = false
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(
                        view: WebView?,
                        request: WebResourceRequest?
                    ): Boolean {
                        val target = request?.url?.toString().orEmpty()
                        if (SafeUrlHelper.isSafeWebViewUrl(target, officialWebUrl)) {
                            return false
                        }
                        SafeUrlHelper.openExternalHttpsUrl(context, target, onMessage)
                        return true
                    }
                }
                webChromeClient = object : WebChromeClient() {
                    override fun onPermissionRequest(request: PermissionRequest?) {
                        request?.grant(request.resources)
                    }
                }
                if (htmlContent.isNotBlank()) {
                    loadDataWithBaseURL(
                        officialWebUrl,
                        htmlContent,
                        "text/html",
                        "UTF-8",
                        null
                    )
                } else {
                    loadUrl(officialWebUrl)
                }
            }
        }
    )
}

@Composable
private fun UrlRowBox(label: String, url: String, onCopy: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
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
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = url,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }
            IconButton(onClick = onCopy) {
                Icon(Icons.Default.ContentCopy, contentDescription = "نسخ الرابط")
            }
        }
    }
}

@Composable
private fun InstallDeviceGuideCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    steps: String
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            Text(
                text = steps,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun WebFeatureRow(text: String) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("•", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
