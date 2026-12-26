package com.example.ui.components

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.VideoCall
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R

private data class OnboardingSlide(
    val badge: String,
    val title: String,
    val description: String,
    val highlights: List<String>
)

private val MadaSadafSlides = listOf(
    OnboardingSlide(
        badge = "مرحباً بك في مَدَى سَدْف",
        title = "تواصل آمن وقنوات تفاعلية بلمسة عصرية",
        description = "مساحة عربية متكاملة تجمع الدردشة الخاصة المشفّرة، قنوات البث والتدريب، والمكالمات الصوتية والفيديو المباشرة.",
        highlights = listOf(
            "دردشات خاصة مشفّرة مع رسائل صوتية ومرفقات",
            "قنوات بث وتدريب ومكتبة كتب وشرائح PDF",
            "ملف شخصي متكامل مع خصوصية وأمان على نمط تيليجرام"
        )
    ),
    OnboardingSlide(
        badge = "الاجتماعات والتعلّم المباشر",
        title = "غرف مرئية فورية بدعم Jitsi Meet",
        description = "أنشئ اجتماعاً أو حصة تدريبية بنقرة واحدة مع عرض الشرائح والكتب، استطلاعات الرأي، الغرف الفرعية، ومحضر الجلسة.",
        highlights = listOf(
            "غرفة استعداد قبل الدخول لاختبار الصوت والكاميرا",
            "تسجيل صوتي للاجتماعات وحفظها في الأرشيف",
            "دعم الشاشات القابلة للطي والوضع اللوحي وصورة داخل صورة"
        )
    ),
    OnboardingSlide(
        badge = "مَدَى سَدْف ويب للآيفون والكمبيوتر",
        title = "افتح حسابك من أي جهاز عبر الموقع الرسمي",
        description = "أسوةً بتيليجرام ويب وواتساب ويب: يمكنك فتح «مَدَى سَدْف ويب» عبر HTTPS وتثبيته على الآيفون والآيباد والحاسوب بسهولة.",
        highlights = listOf(
            "مزامنة سحابية آمنة ومشفّرة بالكامل عبر HTTPS",
            "ربط سريع للأجهزة عبر رمز الربط المباشر",
            "دعم التثبيت كتطبيق مستقل (PWA) على iOS وMac وWindows"
        )
    )
)

@Composable
fun WelcomeOnboardingOverlay(
    onComplete: () -> Unit
) {
    var currentStep by remember { mutableIntStateOf(0) }
    val slide = MadaSadafSlides[currentStep]
    val isLast = currentStep == MadaSadafSlides.lastIndex

    Dialog(
        onDismissRequest = onComplete,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
            modifier = Modifier
                .padding(20.dp)
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .testTag("welcome_onboarding_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Visual Header Emblem
                when (currentStep) {
                    0 -> {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = Color(0xFF0C5649),
                            border = BorderStroke(1.5.dp, Color(0xFFE5C169)),
                            shadowElevation = 6.dp,
                            modifier = Modifier.size(88.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.mada_sadaf_icon_1798297429296),
                                contentDescription = "شعار تطبيق مَدَى سَدْف",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                    1 -> {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(82.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.VideoCall,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(44.dp)
                                )
                            }
                        }
                    }
                    else -> {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.size(82.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Devices,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(44.dp)
                                )
                            }
                        }
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = slide.badge,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }

                Text(
                    text = slide.title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = slide.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        slide.highlights.forEach { item ->
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "✦",
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = item,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                // Step Indicator Dots
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MadaSadafSlides.indices.forEach { idx ->
                        val active = idx == currentStep
                        Box(
                            modifier = Modifier
                                .height(8.dp)
                                .width(if (active) 24.dp else 8.dp)
                                .clip(CircleShape)
                                .background(
                                    if (active) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outlineVariant
                                )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onComplete,
                        modifier = Modifier.testTag("onboarding_skip_button")
                    ) {
                        Text("تخطي")
                    }
                    Button(
                        onClick = {
                            if (isLast) onComplete() else currentStep += 1
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("onboarding_next_button")
                    ) {
                        Text(
                            text = if (isLast) "ابدأ استخدام مَدَى سَدْف" else "التالي",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
