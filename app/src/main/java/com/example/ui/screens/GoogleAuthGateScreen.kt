package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MeetingRoom
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.VideoCall
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.cloud.GoogleAuthManager
import com.example.data.cloud.GoogleAuthResult
import com.example.data.local.WorkspacePolicies
import com.example.ui.components.PasswordRecoveryDialog
import com.example.ui.components.PrivacyPolicyDialog
import com.example.ui.theme.AvatarColors
import com.example.ui.theme.BrandBadgeEmerald
import com.example.ui.theme.BrandBadgeGold
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.launch

private val EntryAvatarPalette = AvatarColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GoogleAuthGateScreen(
    policies: WorkspacePolicies = WorkspacePolicies(),
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    onSignedInWithGoogle: (FirebaseUser) -> Unit,
    onLoginWithCredentials: (identifier: String, password: String, onSuccess: () -> Unit) -> Unit = { _, _, _ -> },
    onRegisterAccount: (
        fullName: String,
        username: String,
        email: String,
        phone: String,
        password: String,
        role: String,
        department: String,
        inviteCode: String,
        avatarColorIndex: Int,
        onSuccess: () -> Unit
    ) -> Unit = { _, _, _, _, _, _, _, _, _, _ -> },
    onQuickJoinAsGuest: (guestName: String, roomCode: String) -> Unit = { _, _ -> },
    onRecoverPassword: (
        identifier: String,
        verificationValue: String,
        newPassword: String,
        onResult: (Boolean, String) -> Unit
    ) -> Unit = { _, _, _, _ -> }
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    var isGoogleLoading by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var statusSha1 by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }

    // 0 = الدخول بالبريد/اسم المستخدم, 1 = إنشاء حساب جديد
    var authTab by remember { mutableIntStateOf(0) }
    var showGuestJoinDialog by remember { mutableStateOf(false) }
    var showRecoveryDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }

    // Login form state
    var loginIdentifier by remember { mutableStateOf("") }
    var loginPassword by remember { mutableStateOf("") }

    // Register form state (Social-first & fast)
    var fullName by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var interestsBio by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var accountType by remember { mutableStateOf("personal") } // personal, creator, educator
    var showInviteField by remember { mutableStateOf(!policies.allowSelfRegistration) }
    var inviteCode by remember { mutableStateOf("") }
    var avatarColorIndex by remember { mutableIntStateOf(0) }

    val passwordsMatch = password.length >= 4 && password == confirmPassword

    // Silent sign-in for returning Google users
    LaunchedEffect(Unit) {
        val silent = GoogleAuthManager.attemptAutoSignIn(context)
        if (silent is GoogleAuthResult.Success) {
            onSignedInWithGoogle(silent.user)
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                            MaterialTheme.colorScheme.surface,
                            MaterialTheme.colorScheme.surface
                        )
                    )
                )
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 540.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Clean Brand Header
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = BrandBadgeEmerald,
                        border = BorderStroke(1.5.dp, BrandBadgeGold.copy(alpha = 0.7f)),
                        shadowElevation = 6.dp,
                        modifier = Modifier.size(80.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.mada_sadaf_icon_1798297429296),
                            contentDescription = "شعار منصة مَدَى سَدْف",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Text(
                        text = "مرحباً بك في مَدَى سَدْف",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "منصتك العربية الشاملة للتواصل والدردشة والقنوات والمجتمعات والاجتماعات",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }

                // Option 1: Fast Google Sign-In (Cloud Sync)
                Button(
                    onClick = {
                        if (isGoogleLoading) return@Button
                        isGoogleLoading = true
                        statusMessage = null
                        statusSha1 = null
                        isError = false
                        scope.launch {
                            when (val result = GoogleAuthManager.signInWithGoogle(context)) {
                                is GoogleAuthResult.Success -> {
                                    isGoogleLoading = false
                                    onSignedInWithGoogle(result.user)
                                }
                                GoogleAuthResult.Cancelled -> {
                                    isGoogleLoading = false
                                    isError = false
                                    statusMessage = "تم إلغاء الدخول بحساب Google. يمكنك المحاولة عبر المتصفح الآمن أدناه أو استخدام البريد الإلكتروني."
                                }
                                GoogleAuthResult.NoSavedAccount -> {
                                    isGoogleLoading = false
                                    isError = false
                                    statusMessage = "اختر حساب Google عبر المتصفح الآمن أدناه أو سجّل الدخول بالبريد الإلكتروني."
                                }
                                is GoogleAuthResult.Error -> {
                                    isGoogleLoading = false
                                    isError = true
                                    statusMessage = result.message
                                    statusSha1 = result.sha1Fingerprint
                                }
                            }
                        }
                    },
                    enabled = !isGoogleLoading,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("google_sign_in_button")
                ) {
                    if (isGoogleLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.5.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("جاري الاتصال بحساب Google...", fontWeight = FontWeight.SemiBold)
                    } else {
                        Icon(
                            imageVector = Icons.Filled.CloudDone,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "المتابعة بحساب Google (مزامنة سحابية)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Direct Browser Google OAuth button (works across all APKs, Release builds, and OEM devices)
                TextButton(
                    onClick = {
                        if (isGoogleLoading) return@TextButton
                        isGoogleLoading = true
                        statusMessage = null
                        statusSha1 = null
                        isError = false
                        scope.launch {
                            when (val result = GoogleAuthManager.signInWithGoogleBrowser(context)) {
                                is GoogleAuthResult.Success -> {
                                    isGoogleLoading = false
                                    onSignedInWithGoogle(result.user)
                                }
                                GoogleAuthResult.Cancelled -> {
                                    isGoogleLoading = false
                                    isError = false
                                    statusMessage = "تم إلغاء نافذة المتصفح. يمكنك إعادة المحاولة في أي وقت."
                                }
                                GoogleAuthResult.NoSavedAccount -> {
                                    isGoogleLoading = false
                                    isError = false
                                    statusMessage = "يرجى اختيار حساب Google داخل المتصفح لإتمام المزامنة."
                                }
                                is GoogleAuthResult.Error -> {
                                    isGoogleLoading = false
                                    isError = true
                                    statusMessage = result.message
                                    statusSha1 = result.sha1Fingerprint
                                }
                            }
                        }
                    },
                    enabled = !isGoogleLoading,
                    modifier = Modifier.testTag("google_browser_sign_in_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.OpenInBrowser,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "الدخول بحساب Google عبر المتصفح الآمن (بديل المزامنة)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                // Status Banner if needed
                AnimatedVisibility(visible = statusMessage != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isError) {
                            MaterialTheme.colorScheme.errorContainer
                        } else {
                            MaterialTheme.colorScheme.secondaryContainer
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Security,
                                    contentDescription = null,
                                    tint = if (isError) {
                                        MaterialTheme.colorScheme.onErrorContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    },
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = statusMessage.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isError) {
                                        MaterialTheme.colorScheme.onErrorContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    }
                                )
                            }
                            if (!statusSha1.isNullOrBlank()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "بصمة SHA-1: ${statusSha1.orEmpty()}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(
                                        onClick = {
                                            clipboardManager.setText(AnnotatedString(statusSha1.orEmpty()))
                                            scope.launch {
                                                snackbarHostState.showSnackbar("تم نسخ بصمة SHA-1 بنجاح")
                                            }
                                        },
                                        modifier = Modifier.testTag("copy_sha1_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.ContentCopy,
                                            contentDescription = "نسخ بصمة SHA-1",
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("نسخ")
                                    }
                                }
                            }
                        }
                    }
                }

                // Clean Divider: "أو عبر الحساب الشخصي"
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HorizontalDivider(modifier = Modifier.weight(1f))
                    Text(
                        text = "أو عبر البريد الإلكتروني والحساب الشخصي",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    HorizontalDivider(modifier = Modifier.weight(1f))
                }

                // Option 2 & 3: Email / Username Login & Create New Account Card
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = "يعمل الحساب بالبريد الإلكتروني محلياً على جهازك، ويمكنك ربطه بحساب Google في أي وقت لتفعيل المزامنة السحابية بين الأجهزة.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                        // Clean Pill Mode Switcher
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            val tabItems = listOf(
                                0 to "تسجيل الدخول",
                                1 to "إنشاء حساب جديد"
                            )
                            tabItems.forEach { (idx, title) ->
                                val selected = authTab == idx
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.surface
                                    } else {
                                        Color.Transparent
                                    },
                                    tonalElevation = if (selected) 2.dp else 0.dp,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { authTab = idx }
                                        .testTag(if (idx == 0) "entry_tab_login" else "entry_tab_register")
                                ) {
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(vertical = 12.dp)
                                    )
                                }
                            }
                        }

                        if (authTab == 0) {
                            // Email / Username + Password Login
                            OutlinedTextField(
                                value = loginIdentifier,
                                onValueChange = { loginIdentifier = it },
                                label = { Text("البريد الإلكتروني أو اسم المستخدم (@)") },
                                placeholder = { Text("example@domain.com أو @username") },
                                leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("auth_login_identifier")
                            )
                            OutlinedTextField(
                                value = loginPassword,
                                onValueChange = { loginPassword = it },
                                label = { Text("كلمة المرور") },
                                leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                                visualTransformation = PasswordVisualTransformation(),
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("auth_login_password")
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(
                                    onClick = { showRecoveryDialog = true },
                                    modifier = Modifier.testTag("forgot_password_button")
                                ) {
                                    Text(
                                        text = "نسيت كلمة المرور؟ استرجاع الحساب",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                            FilledTonalButton(
                                onClick = {
                                    onLoginWithCredentials(loginIdentifier, loginPassword) {}
                                },
                                enabled = loginIdentifier.isNotBlank() && loginPassword.isNotBlank(),
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(vertical = 14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("auth_login_submit")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("دخول بالبريد أو اسم المستخدم", fontWeight = FontWeight.Bold)
                            }
                        } else {
                            // Fast Social Account Registration
                            if (!policies.allowSelfRegistration) {
                                Surface(
                                    color = MaterialTheme.colorScheme.errorContainer,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "التسجيل الذاتي مغلق حالياً. يمكنك التسجيل باستخدام رمز دعوة رسمي.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = fullName,
                                onValueChange = { fullName = it },
                                label = { Text("الاسم الكامل") },
                                leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("auth_reg_name")
                            )
                            OutlinedTextField(
                                value = username,
                                onValueChange = { username = it },
                                label = { Text("اسم المستخدم (@username)") },
                                placeholder = { Text("ahmed_ali") },
                                leadingIcon = { Icon(Icons.Default.AlternateEmail, contentDescription = null) },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("auth_reg_username")
                            )
                            OutlinedTextField(
                                value = email,
                                onValueChange = { email = it },
                                label = { Text("البريد الإلكتروني") },
                                leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("auth_reg_email")
                            )
                            OutlinedTextField(
                                value = phone,
                                onValueChange = { phone = it },
                                label = { Text("رقم الهاتف (اختياري)") },
                                leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = password,
                                onValueChange = { password = it },
                                label = { Text("كلمة المرور (4 أحرف فأكثر)") },
                                leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                                visualTransformation = PasswordVisualTransformation(),
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("auth_reg_password")
                            )
                            OutlinedTextField(
                                value = confirmPassword,
                                onValueChange = { confirmPassword = it },
                                label = { Text("تأكيد كلمة المرور") },
                                leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                                visualTransformation = PasswordVisualTransformation(),
                                isError = confirmPassword.isNotEmpty() && !passwordsMatch,
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = interestsBio,
                                onValueChange = { interestsBio = it },
                                label = { Text("نبذة أو اهتماماتك (اختياري)") },
                                placeholder = { Text("مثال: تواصل، تقنية، قراءة، تصميم...") },
                                leadingIcon = { Icon(Icons.Default.AutoAwesome, contentDescription = null) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            if (inviteCode.isBlank()) {
                                Text(
                                    text = "نوع الحساب (اختياري)",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    FilterChip(
                                        selected = accountType == "personal",
                                        onClick = { accountType = "personal" },
                                        label = { Text("حساب شخصي") },
                                        leadingIcon = {
                                            Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(16.dp))
                                        }
                                    )
                                    FilterChip(
                                        selected = accountType == "creator",
                                        onClick = { accountType = "creator" },
                                        label = { Text("صانع محتوى / مجتمع") },
                                        leadingIcon = {
                                            Icon(Icons.Default.Campaign, contentDescription = null, modifier = Modifier.size(16.dp))
                                        }
                                    )
                                    FilterChip(
                                        selected = accountType == "educator",
                                        onClick = { accountType = "educator" },
                                        label = { Text("مدرب / تعليم") },
                                        leadingIcon = {
                                            Icon(Icons.Default.School, contentDescription = null, modifier = Modifier.size(16.dp))
                                        }
                                    )
                                }
                            }

                            // Collapsible invite code toggle so social registration stays clean & uncluttered
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Start
                            ) {
                                TextButton(
                                    onClick = { showInviteField = !showInviteField },
                                    modifier = Modifier.testTag("toggle_invite_code_field")
                                ) {
                                    Icon(Icons.Default.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (showInviteField) "إخفاء رمز الدعوة" else "لدي رمز دعوة خاص؟")
                                }
                            }
                            AnimatedVisibility(visible = showInviteField || !policies.allowSelfRegistration) {
                                OutlinedTextField(
                                    value = inviteCode,
                                    onValueChange = { inviteCode = it.uppercase() },
                                    label = { Text("رمز الدعوة (اختياري)") },
                                    placeholder = { Text("LIQ-INV-XXXXXX") },
                                    leadingIcon = { Icon(Icons.Default.Key, contentDescription = null) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            Text(
                                text = "لون الحساب",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                EntryAvatarPalette.forEachIndexed { idx, color ->
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .clickable { avatarColorIndex = idx },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(CircleShape)
                                                .background(color)
                                                .border(
                                                    width = if (avatarColorIndex == idx) 3.dp else 0.dp,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    shape = CircleShape
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (avatarColorIndex == idx) {
                                                Icon(
                                                    Icons.Default.Check,
                                                    contentDescription = "مختار",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            FilledTonalButton(
                                onClick = {
                                    val resolvedRole = when (accountType) {
                                        "educator" -> "مدرب"
                                        else -> "مشارك"
                                    }
                                    val resolvedInterests = when {
                                        interestsBio.isNotBlank() -> interestsBio.trim()
                                        accountType == "creator" -> "صانع محتوى ومجتمعات"
                                        accountType == "educator" -> "التعليم والتدريب"
                                        else -> "التواصل والمجتمع"
                                    }
                                    onRegisterAccount(
                                        fullName,
                                        username,
                                        email,
                                        phone,
                                        password,
                                        resolvedRole,
                                        resolvedInterests,
                                        inviteCode,
                                        avatarColorIndex
                                    ) {}
                                },
                                enabled = fullName.isNotBlank() && email.contains("@") && passwordsMatch,
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(vertical = 14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("auth_reg_submit")
                            ) {
                                Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("إنشاء الحساب والدخول", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Option 4: Quick Join Meeting by Room Code (Guest Mode)
                OutlinedButton(
                    onClick = { showGuestJoinDialog = true },
                    shape = RoundedCornerShape(16.dp),
                    contentPadding = PaddingValues(vertical = 14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("guest_join_meeting_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.MeetingRoom,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "الانضمام لاجتماع مباشرة برمز الغرفة (كضيف)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                // Google Play Required Privacy Policy & Terms Footer
                TextButton(
                    onClick = { showPrivacyDialog = true },
                    modifier = Modifier.testTag("entry_privacy_policy_button")
                ) {
                    Text(
                        text = "باستخدامك للتطبيق فإنك توافق على سياسة الخصوصية وشروط الاستخدام وحقوق حذف الحساب",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    if (showPrivacyDialog) {
        PrivacyPolicyDialog(onDismiss = { showPrivacyDialog = false })
    }

    if (showRecoveryDialog) {
        PasswordRecoveryDialog(
            initialIdentifier = loginIdentifier,
            onDismiss = { showRecoveryDialog = false },
            onSubmitRecovery = onRecoverPassword
        )
    }

    if (showGuestJoinDialog) {
        var guestName by remember { mutableStateOf("") }
        var roomCode by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showGuestJoinDialog = false },
            title = { Text("الانضمام المباشر لاجتماع", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "أدخل اسمك ورمز الغرفة للانضمام فوراً إلى الجلسة المرئية دون الحاجة لإنشاء حساب.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = guestName,
                        onValueChange = { guestName = it },
                        label = { Text("اسمك الظاهر في الاجتماع") },
                        placeholder = { Text("مثال: محمد علي") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = roomCode,
                        onValueChange = { roomCode = it },
                        label = { Text("رمز الغرفة أو الرابط") },
                        placeholder = { Text("LIQ-4821-ABC") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showGuestJoinDialog = false
                        onQuickJoinAsGuest(guestName.ifBlank { "ضيف مَدَى سَدْف" }, roomCode.trim())
                    },
                    enabled = roomCode.isNotBlank()
                ) { Text("انضمام الآن") }
            },
            dismissButton = {
                TextButton(onClick = { showGuestJoinDialog = false }) { Text("إلغاء") }
            }
        )
    }
}
