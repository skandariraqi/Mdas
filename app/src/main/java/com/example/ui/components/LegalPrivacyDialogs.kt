package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.GppGood
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp

/**
 * Full Arabic Privacy Policy, Terms of Use & Google Play Data Safety Disclosure Dialog.
 * Accessible from Entry/Login Screen, Profile Security Tab, and Web App.
 */
@Composable
fun PrivacyPolicyDialog(
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                Icons.Default.Policy,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = "سياسة الخصوصية وشروط الاستخدام",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PolicySection(
                    title = "1) البيانات التي نجمعها والغرض منها",
                    body = "• بيانات الحساب الأساسية (الاسم، البريد الإلكتروني، اسم المستخدم، والصورة/اللون الرمزي) لتمكين التواصل والاجتماعات.\n• الكاميرا والميكروفون يُستخدمان فقط داخل غرف الاجتماعات والمكالمات الصوتية/المرئية بطلب صريح منك.\n• الملفات والكتب التي ترفعها للمكتبة تُختار عبر منتقي النظام الآمن دون طلب صلاحيات تخزين شاملة."
                )
                PolicySection(
                    title = "2) الأمان والتشفير والمزامنة السحابية",
                    body = "• يتم تشفير كلمات المرور محلياً بخوارزمية PBKDF2-SHA256، والمحادثات الخاصة بخوارزمية AES-256-GCM.\n• المزامنة السحابية عبر Firebase Firestore اختيارية وتتم حصراً عند ربط حساب Google وتخضع لقواعد وصول صارمة تمنع الاطلاع غير المصرح به.\n• جميع الاتصالات الخارجية مشفرة عبر HTTPS."
                )
                PolicySection(
                    title = "3) الإعلانات والدعم الطوعي",
                    body = "• أي إعلان يظهر داخل التطبيق يُميَّز بوضوح بشارة «إعلان» ويمكن لإدارة المنصة التحكم به أو تعطيله.\n• ميزة «دعم وتطوير المنصة» طوعية بالكامل ولا تقفل أي ميزة رقمية داخل التطبيق."
                )
                PolicySection(
                    title = "4) حقوقك وحذف الحساب نهائياً",
                    body = "• يحق لك تعديل بياناتك، أو إنهاء جميع الجلسات النشطة، أو حذف حسابك وكافة بياناتك السحابية والمحلية نهائياً في أي وقت من: الملف الشخصي ← الأمان والتشفير ← حذف الحساب نهائياً.\n• للتواصل مع فريق الخصوصية والدعم: support@liqaa.app"
                )
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Default.GppGood,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "متوافق مع متطلبات أمان البيانات وحذف الحساب في Google Play.",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                modifier = Modifier.testTag("privacy_policy_accept_btn")
            ) {
                Text("فهمت وموافق")
            }
        }
    )
}

@Composable
private fun PolicySection(title: String, body: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        HorizontalDivider(modifier = Modifier.padding(top = 4.dp))
    }
}

/**
 * Self-Service Password Recovery Dialog for Local Accounts.
 */
@Composable
fun PasswordRecoveryDialog(
    initialIdentifier: String = "",
    onDismiss: () -> Unit,
    onSubmitRecovery: (
        identifier: String,
        verificationValue: String,
        newPassword: String,
        onResult: (Boolean, String) -> Unit
    ) -> Unit
) {
    var identifier by remember { mutableStateOf(initialIdentifier) }
    var verificationValue by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var feedback by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }

    val validPass = newPassword.length >= 4 && newPassword == confirmPassword

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                Icons.Default.LockReset,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = { Text("استرجاع كلمة المرور", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "أدخل بريدك الإلكتروني أو اسم المستخدم، ثم أكد ملكية الحساب (آخر 4 أرقام من الهاتف المسجل، أو تلميح التحقق بخطوتين، أو إعادة كتابة البريد).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = identifier,
                    onValueChange = { identifier = it },
                    label = { Text("البريد الإلكتروني أو @username") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("recovery_identifier_input")
                )
                OutlinedTextField(
                    value = verificationValue,
                    onValueChange = { verificationValue = it },
                    label = { Text("تأكيد الملكية (آخر 4 أرقام للهاتف أو البريد أو تلميح 2FA)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("recovery_verify_input")
                )
                OutlinedTextField(
                    value = newPassword,
                    onValueChange = { newPassword = it },
                    label = { Text("كلمة المرور الجديدة (4 أحرف فأكثر)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("recovery_new_pass_input")
                )
                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = { confirmPassword = it },
                    label = { Text("تأكيد كلمة المرور الجديدة") },
                    visualTransformation = PasswordVisualTransformation(),
                    isError = confirmPassword.isNotEmpty() && !validPass,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (!feedback.isNullOrBlank()) {
                    Surface(
                        color = if (isError) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = feedback.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isError) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSubmitRecovery(identifier, verificationValue, newPassword) { success, msg ->
                        isError = !success
                        feedback = msg
                        if (success) {
                            onDismiss()
                        }
                    }
                },
                enabled = identifier.isNotBlank() && verificationValue.isNotBlank() && validPass,
                modifier = Modifier.testTag("recovery_submit_btn")
            ) {
                Text("إعادة تعيين كلمة المرور")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}

/**
 * Permanent Account Deletion Confirmation Dialog (Required by Google Play Policy).
 */
@Composable
fun DeleteAccountConfirmDialog(
    userEmail: String,
    onDismiss: () -> Unit,
    onConfirmPermanentDelete: () -> Unit
) {
    var confirmWord by remember { mutableStateOf("") }
    val isConfirmed = confirmWord.trim() == "حذف" || confirmWord.trim().equals("DELETE", ignoreCase = true)

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                Icons.Default.DeleteForever,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error
            )
        },
        title = {
            Text(
                text = "حذف الحساب نهائياً",
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.error
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "سيتم حذف الحساب ($userEmail) وملفك الشخصي وجلساتك النشطة ومزامنتك السحابية في Firestore بشكل نهائي ولا يمكن التراجع عن هذا الإجراء.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(2.dp))
                OutlinedTextField(
                    value = confirmWord,
                    onValueChange = { confirmWord = it },
                    label = { Text("اكتب كلمة «حذف» للتأكيد") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("delete_account_confirm_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmPermanentDelete,
                enabled = isConfirmed,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                ),
                modifier = Modifier.testTag("delete_account_confirm_btn")
            ) {
                Icon(Icons.Default.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("حذف نهائي")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("تراجع") }
        }
    )
}
