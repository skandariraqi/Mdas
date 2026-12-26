package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.EnhancedEncryption
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhonelinkLock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Reply
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.ButtonDefaults
import com.example.data.local.AccentPalette
import com.example.data.local.ActiveSessionEntity
import com.example.data.local.AppearanceSettings
import com.example.data.local.ChatCryptoHelper
import com.example.data.local.SecuritySettings
import com.example.data.local.SupportTicketEntity
import com.example.data.local.ThemeMode
import com.example.data.local.UserEntity
import com.example.ui.components.DeleteAccountConfirmDialog
import com.example.ui.components.PrivacyPolicyDialog
import com.example.ui.components.copyTextToClipboard
import com.example.ui.components.formatArabicDateTime
import com.example.ui.theme.AmberPalettePrimaryLight
import com.example.ui.theme.EmeraldPrimaryLight
import com.example.ui.theme.OceanPrimaryLight
import com.example.ui.theme.RosePrimaryLight
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.VioletPrimaryLight

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SecurityPrivacyTabContent(
    user: UserEntity,
    securitySettings: SecuritySettings,
    activeSessions: List<ActiveSessionEntity>,
    onSetAppLockPin: (String) -> Unit,
    onDisableAppLock: () -> Unit,
    onLockAppNow: () -> Unit,
    onToggleEncryptPrivateChats: (Boolean) -> Unit,
    onToggleScreenPrivacy: (Boolean) -> Unit,
    onRegenerateFingerprint: () -> Unit,
    onUpdateTwoStep: (Boolean, String) -> Unit,
    onUpdatePrivacy: (phone: String, lastSeen: String, calls: String, groups: String) -> Unit,
    onTerminateSession: (Long) -> Unit,
    onTerminateOtherSessions: () -> Unit,
    onDeleteAccountPermanently: () -> Unit = {},
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var showPinDialog by remember { mutableStateOf(false) }
    var showTwoStepDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showDeleteAccountDialog by remember { mutableStateOf(false) }

    val seed = "${user.id}:${user.email}:${user.e2eKeyFingerprint.ifBlank { user.passwordSalt }}"
    val fingerprint = remember(seed, user.e2eKeyFingerprint) {
        user.e2eKeyFingerprint.ifBlank { ChatCryptoHelper.buildKeyFingerprintHex(seed) }
    }
    val emojiVerification = remember(seed) { ChatCryptoHelper.buildVerificationEmojis(seed) }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // E2E Encryption Card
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
                    Icon(Icons.Default.EnhancedEncryption, contentDescription = null, tint = SuccessGreen)
                    Text(
                        "التشفير الطرفي وحماية الرسائل (AES-256-GCM)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("تشفير المحادثات الخاصة محلياً", fontWeight = FontWeight.SemiBold)
                        Text(
                            "حماية الرسائل الخاصة ومفاتيح التحقق ببصمة مشفّرة مثل محادثات تيليجرام السرية.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = securitySettings.encryptPrivateChats,
                        onCheckedChange = onToggleEncryptPrivateChats,
                        modifier = Modifier.testTag("toggle_e2e_encryption_switch")
                    )
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            "رموز التحقق المرئية للمفتاح الشخصي:",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = emojiVerification,
                            style = MaterialTheme.typography.headlineSmall
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = fingerprint,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Row {
                                IconButton(
                                    onClick = {
                                        copyTextToClipboard(context, "بصمة التشفير", "$emojiVerification | $fingerprint")
                                        onMessage("تم نسخ بصمة التشفير الطرفي")
                                    }
                                ) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = "نسخ بصمة التشفير")
                                }
                                IconButton(onClick = onRegenerateFingerprint) {
                                    Icon(Icons.Default.Refresh, contentDescription = "تدوير مفتاح التشفير")
                                }
                            }
                        }
                    }
                }
            }
        }

        // App Lock, 2FA & Screen Privacy Card
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(
                        "قفل التطبيق والتحقق بخطوتين",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("قفل التطبيق برمز مرور (PIN)", fontWeight = FontWeight.SemiBold)
                        Text(
                            if (securitySettings.appLockEnabled) "مفعّل ومشفّر بـ PBKDF2 لحماية بياناتك" else "غير مفعّل — أضف رمزاً من 4 إلى 6 أرقام",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = { showPinDialog = true },
                        modifier = Modifier.testTag("configure_app_lock_button")
                    ) {
                        Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (securitySettings.appLockEnabled) "تعديل" else "تفعيل")
                    }
                }

                if (securitySettings.appLockEnabled) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onLockAppNow, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.PhonelinkLock, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("قفل الآن")
                        }
                        OutlinedButton(onClick = onDisableAppLock, modifier = Modifier.weight(1f)) {
                            Text("إيقاف القفل")
                        }
                    }
                }

                HorizontalDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("التحقق بخطوتين (2FA)", fontWeight = FontWeight.SemiBold)
                        Text(
                            if (user.twoStepEnabled) "مفعّل • التلميح: ${user.twoStepHint.ifBlank { "بدون تلميح" }}" else "طبقة أمان إضافية لحماية الحساب",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(
                        onClick = { showTwoStepDialog = true },
                        modifier = Modifier.testTag("configure_2fa_button")
                    ) {
                        Icon(Icons.Default.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (user.twoStepEnabled) "إدارة" else "إعداد")
                    }
                }

                HorizontalDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("منع لقطات الشاشة (خصوصية العرض)", fontWeight = FontWeight.SemiBold)
                        Text(
                            "يمنع تصوير الشاشة أو تسجيلها داخل التطبيق لحماية المحادثات والاجتماعات.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = securitySettings.screenPrivacyEnabled,
                        onCheckedChange = onToggleScreenPrivacy,
                        modifier = Modifier.testTag("toggle_screen_privacy_switch")
                    )
                }
            }
        }

        // Granular Privacy Controls (Telegram-style)
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                    Text(
                        "ضوابط الخصوصية والوصول",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                PrivacyRuleSelector(
                    title = "من يمكنه رؤية رقم الهاتف",
                    selected = user.phoneVisibility,
                    onSelect = { onUpdatePrivacy(it, user.lastSeenVisibility, user.callsVisibility, user.groupInviteVisibility) }
                )
                PrivacyRuleSelector(
                    title = "من يمكنه رؤية آخر ظهور وحالتك",
                    selected = user.lastSeenVisibility,
                    onSelect = { onUpdatePrivacy(user.phoneVisibility, it, user.callsVisibility, user.groupInviteVisibility) }
                )
                PrivacyRuleSelector(
                    title = "من يمكنه الاتصال بك صوتاً وفيديو",
                    selected = user.callsVisibility,
                    onSelect = { onUpdatePrivacy(user.phoneVisibility, user.lastSeenVisibility, it, user.groupInviteVisibility) }
                )
                PrivacyRuleSelector(
                    title = "من يمكنه إضافتك للقنوات والغرف",
                    selected = user.groupInviteVisibility,
                    onSelect = { onUpdatePrivacy(user.phoneVisibility, user.lastSeenVisibility, user.callsVisibility, it) }
                )
            }
        }

        // Active Sessions & Connected Devices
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
                        Icon(Icons.Default.Devices, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                        Text(
                            "الأجهزة والجلسات النشطة (${activeSessions.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (activeSessions.any { !it.isCurrentDevice }) {
                        TextButton(onClick = onTerminateOtherSessions) {
                            Text("إنهاء الأخرى", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }

                activeSessions.forEach { session ->
                    Surface(
                        color = if (session.isCurrentDevice) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = session.deviceName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${session.platform} • ${session.appVersion}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = if (session.isCurrentDevice) "نشط الآن (هذا الجهاز)" else "آخر نشاط: ${formatArabicDateTime(session.lastActiveMillis)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (session.isCurrentDevice) SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (!session.isCurrentDevice) {
                                IconButton(onClick = { onTerminateSession(session.id) }) {
                                    Icon(
                                        Icons.Default.DeleteOutline,
                                        contentDescription = "إنهاء الجلسة",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Google Play Compliance: Privacy Policy & Permanent Account Deletion Card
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
                    Icon(Icons.Default.Policy, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(
                        text = "سياسة الخصوصية وحذف الحساب",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = "تلتزم منصة مَدَى سَدْف بشفافية البيانات الكاملة وحقك القانوني في الاطلاع على سياسة الخصوصية أو حذف حسابك وكافة بياناتك السحابية والمحلية نهائياً في أي وقت.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(
                    onClick = { showPrivacyDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_privacy_policy_btn")
                ) {
                    Icon(Icons.Default.Policy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("قراءة سياسة الخصوصية وشروط الاستخدام")
                }
                Button(
                    onClick = { showDeleteAccountDialog = true },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_delete_account_btn")
                ) {
                    Icon(Icons.Default.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("حذف الحساب والبيانات نهائياً", fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (showPrivacyDialog) {
        PrivacyPolicyDialog(onDismiss = { showPrivacyDialog = false })
    }

    if (showDeleteAccountDialog) {
        DeleteAccountConfirmDialog(
            userEmail = user.email,
            onDismiss = { showDeleteAccountDialog = false },
            onConfirmPermanentDelete = {
                showDeleteAccountDialog = false
                onDeleteAccountPermanently()
            }
        )
    }

    if (showPinDialog) {
        var pin by remember { mutableStateOf("") }
        var confirmPin by remember { mutableStateOf("") }
        var error by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            title = { Text("تعيين رمز قفل التطبيق (PIN)", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "أدخل رمزاً مكوناً من 4 إلى 6 أرقام لحماية التطبيق عند الفتح.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = pin,
                        onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) pin = it },
                        label = { Text("رمز المرور الجديد") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = confirmPin,
                        onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) confirmPin = it },
                        label = { Text("تأكيد رمز المرور") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier.fillMaxWidth()
                    )
                    error?.let {
                        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        when {
                            pin.length < 4 -> error = "يجب أن يتكون الرمز من 4 أرقام على الأقل"
                            pin != confirmPin -> error = "الرمزان غير متطابقين"
                            else -> {
                                onSetAppLockPin(pin)
                                showPinDialog = false
                            }
                        }
                    }
                ) { Text("حفظ وتفعيل") }
            },
            dismissButton = {
                TextButton(onClick = { showPinDialog = false }) { Text("إلغاء") }
            }
        )
    }

    if (showTwoStepDialog) {
        var enabled by remember { mutableStateOf(user.twoStepEnabled) }
        var hint by remember { mutableStateOf(user.twoStepHint) }
        AlertDialog(
            onDismissRequest = { showTwoStepDialog = false },
            title = { Text("التحقق بخطوتين (2FA)", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("تفعيل التحقق بخطوتين")
                        Switch(checked = enabled, onCheckedChange = { enabled = it })
                    }
                    OutlinedTextField(
                        value = hint,
                        onValueChange = { hint = it },
                        label = { Text("تلميح الأمان (اختياري)") },
                        placeholder = { Text("مثال: اسم أول مدرسة") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateTwoStep(enabled, hint)
                        showTwoStepDialog = false
                    }
                ) { Text("حفظ") }
            },
            dismissButton = {
                TextButton(onClick = { showTwoStepDialog = false }) { Text("إلغاء") }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PrivacyRuleSelector(
    title: String,
    selected: String,
    onSelect: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("الكل", "من أتابعهم", "لا أحد").forEach { option ->
                FilterChip(
                    selected = selected == option,
                    onClick = { onSelect(option) },
                    label = { Text(option) }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppearanceAccessibilityTabContent(
    appearance: AppearanceSettings,
    notificationsEnabled: Boolean,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetPalette: (AccentPalette) -> Unit,
    onSetFontScale: (Float) -> Unit,
    onSetHighContrast: (Boolean) -> Unit,
    onSetCompactDensity: (Boolean) -> Unit,
    onSetNotificationsEnabled: (Boolean) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Theme & Accent Palettes Card
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(
                        "المظهر والسمات اللونية",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                Text("وضع الإضاءة", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        ThemeMode.SYSTEM to "تلقائي (النظام)",
                        ThemeMode.LIGHT to "الوضع الفاتح",
                        ThemeMode.DARK to "الوضع المظلم"
                    ).forEach { (mode, label) ->
                        FilterChip(
                            selected = appearance.themeMode == mode,
                            onClick = { onSetThemeMode(mode) },
                            label = { Text(label) }
                        )
                    }
                }

                HorizontalDivider()

                Text("لون السمة الأساسي (مثل سمات تيليجرام)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AccentPalette.entries.forEach { palette ->
                        val swatchColor = when (palette) {
                            AccentPalette.EMERALD -> EmeraldPrimaryLight
                            AccentPalette.OCEAN -> OceanPrimaryLight
                            AccentPalette.VIOLET -> VioletPrimaryLight
                            AccentPalette.AMBER -> AmberPalettePrimaryLight
                            AccentPalette.ROSE -> RosePrimaryLight
                        }
                        val isSelected = appearance.accentPalette == palette
                        Surface(
                            onClick = { onSetPalette(palette) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            border = BorderStroke(if (isSelected) 2.dp else 1.dp, if (isSelected) swatchColor else MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.testTag("palette_${palette.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(swatchColor)
                                        .border(1.dp, Color.White, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isSelected) {
                                        Icon(
                                            Icons.Default.Check,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = palette.arabicTitle,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
        }

        // Accessibility & Typography Card
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.TextFields, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                    Text(
                        "سهولة الوصول وحجم الخط",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        0.9f to "صغير",
                        1.0f to "قياسي",
                        1.12f to "كبير",
                        1.25f to "كبير جداً"
                    ).forEach { (scale, label) ->
                        FilterChip(
                            selected = kotlin.math.abs(appearance.fontScale - scale) < 0.03f,
                            onClick = { onSetFontScale(scale) },
                            label = { Text(label) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("وضع التباين العالي", fontWeight = FontWeight.SemiBold)
                        Text(
                            "يزيد وضوح النصوص والحدود لقراءة أسهل في الإضاءة القوية.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = appearance.highContrast,
                        onCheckedChange = onSetHighContrast
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("كثافة محادثات مدمجة", fontWeight = FontWeight.SemiBold)
                        Text(
                            "عرض عدد أكبر من الرسائل في الشاشة الواحدة.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = appearance.compactChatDensity,
                        onCheckedChange = onSetCompactDensity
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("تنبيهات الإشعارات الفورية", fontWeight = FontWeight.SemiBold)
                        Text(
                            "إشعارات الرسائل الخاصة والمكالمات وتذكير الاجتماعات.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = notificationsEnabled,
                        onCheckedChange = onSetNotificationsEnabled
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SupportHelpTabContent(
    currentUser: UserEntity,
    tickets: List<SupportTicketEntity>,
    onSubmitTicket: (subject: String, category: String, message: String) -> Unit,
    onReplyTicket: (SupportTicketEntity, String, String) -> Unit,
    onDeleteTicket: (Long) -> Unit,
    onOpenWebInstallPortal: () -> Unit,
    onOpenDonationsHub: () -> Unit = {}
) {
    val isAdmin = currentUser.role == "مدير" || currentUser.role == "مشرف"
    var subject by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("الدعم العام") }
    var message by remember { mutableStateOf("") }
    var replyingTicket by remember { mutableStateOf<SupportTicketEntity?>(null) }
    var expandedFaqIndex by remember { mutableStateOf<Int?>(0) }

    val categories = listOf("الدعم العام", "الأمان والتشفير", "الاجتماعات والصوت", "تثبيت الويب", "الحساب والصلاحيات")
    val faqs = listOf(
        "كيف أثبّت مَدَى سَدْف على الحاسوب أو الآيفون أو الآيباد؟" to "افتح بوابة «مَدَى سَدْف ويب» لنسخ الرابط الرسمي للموقع عبر HTTPS أو ربط جهازك برمز الإقران، ثم افتح الموقع في Safari على iPhone/iPad واختر (مشاركة ⬆️ ← إضافة إلى الشاشة الرئيسية)، أو في Chrome/Edge على الحاسوب واضغط زر «تثبيت التطبيق».",
        "كيف أتحقق من التشفير الطرفي للمحادثات الخاصة؟" to "من تبويب «الأمان والتشفير» ستجد 4 رموز تحقق مرئية وبصمة مفتاح SHA-256، يمكنك مقارنتها مع الطرف الآخر أو تدوير المفتاح في أي وقت.",
        "كيف أفعل قفل التطبيق ومنع لقطات الشاشة؟" to "من تبويب «الأمان والتشفير» اختر «تفعيل» بجانب قفل التطبيق لتعيين رمز PIN مشفّر، ويمكنك تفعيل خيار «منع لقطات الشاشة» لحماية الخصوصية.",
        "كيف أطلب صلاحيات البث أو إنشاء القنوات؟" to "أرسل تذكرة دعم في النموذج أدناه تحت فئة «الحساب والصلاحيات»، وسيقوم المدير بتحديث صلاحياتك مباشرة من لوحة الإدارة."
    )

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Submit New Support Ticket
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
                    Icon(Icons.Default.SupportAgent, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(
                        "مركز الدعم الفني والمساعدة",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    categories.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat) }
                        )
                    }
                }

                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it },
                    label = { Text("عنوان الطلب أو المشكلة") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it },
                    label = { Text("اشرح التفاصيل لمساعدتك بسرعة") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        if (subject.isNotBlank() && message.isNotBlank()) {
                            onSubmitTicket(subject, category, message)
                            subject = ""
                            message = ""
                        }
                    },
                    enabled = subject.isNotBlank() && message.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("submit_support_ticket_button")
                ) {
                    Text("إرسال تذكرة الدعم الفني")
                }
            }
        }

        // Support Tickets List
        if (tickets.isNotEmpty()) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        if (isAdmin) "تذاكر الدعم الفني الواردة (${tickets.size})" else "تذاكر الدعم الخاصة بك (${tickets.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    tickets.forEach { ticket ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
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
                                        color = if (ticket.status == "تم الحل") SuccessGreen.copy(alpha = 0.16f) else MaterialTheme.colorScheme.secondaryContainer,
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = ticket.status,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (ticket.status == "تم الحل") SuccessGreen else MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "${ticket.category} • ${ticket.userName} • ${formatArabicDateTime(ticket.createdAtMillis)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(ticket.message, style = MaterialTheme.typography.bodySmall)
                                if (ticket.adminReply.isNotBlank()) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "رد الدعم: ${ticket.adminReply}",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Medium,
                                            modifier = Modifier.padding(10.dp)
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    if (isAdmin) {
                                        TextButton(onClick = { replyingTicket = ticket }) {
                                            Icon(Icons.Default.Reply, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("رد / تحديث")
                                        }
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
        }

        // FAQ Accordion Card
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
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
                    Icon(Icons.Default.HelpOutline, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                    Text("الأسئلة الشائعة والإرشادات", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                faqs.forEachIndexed { idx, (q, a) ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expandedFaqIndex = if (expandedFaqIndex == idx) null else idx }
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(q, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            if (expandedFaqIndex == idx) {
                                Text(a, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = onOpenDonationsHub,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_open_donations_btn")
                ) {
                    Icon(Icons.Default.VolunteerActivism, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("دعم وتطوير المنصة (تبرع طوعي)")
                }
                OutlinedButton(
                    onClick = onOpenWebInstallPortal,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("فتح مركز التثبيت على الحاسوب والآيفون والتابلت")
                }
            }
        }
    }

    replyingTicket?.let { target ->
        var replyText by remember { mutableStateOf(target.adminReply) }
        var status by remember { mutableStateOf(target.status) }
        AlertDialog(
            onDismissRequest = { replyingTicket = null },
            title = { Text("الرد على التذكرة", fontWeight = FontWeight.Bold) },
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
                        label = { Text("نص الرد") },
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
