package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.VolunteerActivism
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.AdCampaignEntity
import com.example.data.local.AdNetworkSettings
import com.example.data.local.DonationChannelEntity
import com.example.data.local.DonationGoalSettings
import com.example.data.local.DonationPledgeEntity

/**
 * Admin Tab 4: External Ad Networks Configuration + Custom Sponsor Ad Campaigns Manager.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminAdsManagementTab(
    adSettings: AdNetworkSettings,
    campaigns: List<AdCampaignEntity>,
    onUpdateSettings: (AdNetworkSettings) -> Unit,
    onCreateCampaign: (
        title: String,
        subtitle: String,
        ctaText: String,
        targetUrl: String,
        sponsorName: String,
        networkSource: String,
        externalUnitId: String,
        placement: String,
        accentStyle: Int,
        priority: Int
    ) -> Unit,
    onToggleCampaignActive: (AdCampaignEntity) -> Unit,
    onDeleteCampaign: (AdCampaignEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var masterEnabled by remember(adSettings) { mutableStateOf(adSettings.adsMasterEnabled) }
    var activeProvider by remember(adSettings) { mutableStateOf(adSettings.activeProvider) }
    var externalAppId by remember(adSettings) { mutableStateOf(adSettings.externalAppId) }
    var bannerUnitId by remember(adSettings) { mutableStateOf(adSettings.bannerUnitId) }
    var interstitialUnitId by remember(adSettings) { mutableStateOf(adSettings.interstitialUnitId) }
    var nativeUnitId by remember(adSettings) { mutableStateOf(adSettings.nativeUnitId) }
    var freqCapText by remember(adSettings) { mutableStateOf(adSettings.frequencyCapMinutes.toString()) }
    var showHome by remember(adSettings) { mutableStateOf(adSettings.showHomeBanner) }
    var showChannels by remember(adSettings) { mutableStateOf(adSettings.showChannelsBanner) }
    var showSchedule by remember(adSettings) { mutableStateOf(adSettings.showScheduleBanner) }

    var showCreateAdDialog by remember { mutableStateOf(false) }

    val totalImpressions = remember(campaigns) { campaigns.sumOf { it.impressionsCount } }
    val totalClicks = remember(campaigns) { campaigns.sumOf { it.clicksCount } }
    val ctrPercent = if (totalImpressions > 0) (totalClicks * 100.0 / totalImpressions) else 0.0

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Quick Analytics Summary
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    AdKpiMini("الحملات النشطة", "${campaigns.count { it.isActive }} / ${campaigns.size}")
                    AdKpiMini("مرات الظهور", "$totalImpressions")
                    AdKpiMini("النقرات", "$totalClicks")
                    AdKpiMini("معدل النقر", "${"%.1f".format(ctrPercent)}%")
                }
            }
        }

        // External Ad Networks & Display Rules Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "إعدادات منظومة الإعلانات (خارجية ومخصصة)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "تحكم شامل بإظهار الإعلانات ومواضعها ومعرفات شبكات Google AdMob / Meta / AppLovin",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = masterEnabled,
                            onCheckedChange = { masterEnabled = it },
                            modifier = Modifier.testTag("admin_ads_master_switch")
                        )
                    }

                    Text(
                        text = "مزوّد الإعلانات الأساسي",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("مخصص فقط", "مخصص + AdMob", "Meta Audience", "AppLovin MAX", "Unity Ads").forEach { provider ->
                            FilterChip(
                                selected = activeProvider == provider,
                                onClick = { activeProvider = provider },
                                label = { Text(provider) }
                            )
                        }
                    }

                    if (activeProvider != "مخصص فقط") {
                        OutlinedTextField(
                            value = externalAppId,
                            onValueChange = { externalAppId = it },
                            label = { Text("معرّف التطبيق الإعلاني (App ID)") },
                            placeholder = { Text("ca-app-pub-xxxxxxxxxxxxxxxx~yyyyyyyyyy") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = bannerUnitId,
                            onValueChange = { bannerUnitId = it },
                            label = { Text("معرّف وحدة البنر (Banner Ad Unit ID)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = nativeUnitId,
                            onValueChange = { nativeUnitId = it },
                            label = { Text("معرّف الوحدة المدمجة (Native Ad Unit ID)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = interstitialUnitId,
                            onValueChange = { interstitialUnitId = it },
                            label = { Text("معرّف الإعلان البيني (Interstitial Unit ID)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    OutlinedTextField(
                        value = freqCapText,
                        onValueChange = { freqCapText = it.filter(Char::isDigit) },
                        label = { Text("الحد الزمني بين الإعلانات (بالدقائق — لراحة المستخدم)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    HorizontalDivider()
                    Text(
                        text = "مواضع عرض الإعلانات داخل التطبيق",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    AdminToggleRow("شاشة الرئيسية (بطاقة ممولة غير مزعجة)", showHome) { showHome = it }
                    AdminToggleRow("شاشة القنوات والمكتبة", showChannels) { showChannels = it }
                    AdminToggleRow("شاشة جدول الاجتماعات", showSchedule) { showSchedule = it }

                    Button(
                        onClick = {
                            onUpdateSettings(
                                AdNetworkSettings(
                                    adsMasterEnabled = masterEnabled,
                                    activeProvider = activeProvider,
                                    externalAppId = externalAppId,
                                    bannerUnitId = bannerUnitId,
                                    interstitialUnitId = interstitialUnitId,
                                    nativeUnitId = nativeUnitId,
                                    frequencyCapMinutes = (freqCapText.toIntOrNull() ?: 10).coerceIn(1, 180),
                                    showHomeBanner = showHome,
                                    showChannelsBanner = showChannels,
                                    showScheduleBanner = showSchedule
                                )
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_save_ad_settings_btn")
                    ) {
                        Text("حفظ إعدادات الإعلانات")
                    }
                }
            }
        }

        // Custom / Sponsor Campaigns Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "الحملات الإعلانية المخصصة (${campaigns.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Button(
                    onClick = { showCreateAdDialog = true },
                    modifier = Modifier.testTag("admin_create_ad_campaign_btn")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("إضافة إعلان")
                }
            }
        }

        items(campaigns, key = { it.id }) { ad ->
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Campaign, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Column {
                                Text(ad.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "${ad.sponsorName} • ${ad.networkSource} • ${ad.placement}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = ad.isActive,
                            onCheckedChange = { onToggleCampaignActive(ad) }
                        )
                    }
                    if (ad.subtitle.isNotBlank()) {
                        Text(ad.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "الظهور: ${ad.impressionsCount} • النقرات: ${ad.clicksCount} • الأولوية: ${ad.priority}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        IconButton(onClick = { onDeleteCampaign(ad) }) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "حذف الإعلان", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }

    if (showCreateAdDialog) {
        CreateAdCampaignDialog(
            onDismiss = { showCreateAdDialog = false },
            onConfirm = { title, sub, cta, url, sponsor, source, unitId, placement, accent, priority ->
                onCreateCampaign(title, sub, cta, url, sponsor, source, unitId, placement, accent, priority)
                showCreateAdDialog = false
            }
        )
    }
}

/**
 * Admin Tab 5: Sadaf-style Community Support & Donations Manager.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminDonationsManagementTab(
    goalSettings: DonationGoalSettings,
    channels: List<DonationChannelEntity>,
    pledges: List<DonationPledgeEntity>,
    onUpdateGoalSettings: (DonationGoalSettings) -> Unit,
    onAddChannel: (name: String, account: String, recipient: String, instructions: String, link: String, iconTag: String) -> Unit,
    onToggleChannelActive: (DonationChannelEntity) -> Unit,
    onDeleteChannel: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var enabled by remember(goalSettings) { mutableStateOf(goalSettings.donationsEnabled) }
    var goalText by remember(goalSettings) { mutableStateOf(goalSettings.monthlyGoalUsd.toString()) }
    var headline by remember(goalSettings) { mutableStateOf(goalSettings.campaignHeadline) }
    var desc by remember(goalSettings) { mutableStateOf(goalSettings.campaignDescription) }

    var showAddChannelDialog by remember { mutableStateOf(false) }
    val totalRaised = remember(pledges) { pledges.sumOf { it.amountUsd } }

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.VolunteerActivism, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Column {
                                Text("إعدادات مركز الدعم والتبرع (نمط سدف)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "إجمالي المساهمات المسجلة: $${"%.0f".format(totalRaised)} (${pledges.size} داعم)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Switch(checked = enabled, onCheckedChange = { enabled = it })
                    }

                    OutlinedTextField(
                        value = goalText,
                        onValueChange = { goalText = it.filter(Char::isDigit) },
                        label = { Text("الهدف الشهري لتغطية الخوادم ($)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = headline,
                        onValueChange = { headline = it },
                        label = { Text("عنوان حملة الدعم") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = desc,
                        onValueChange = { desc = it },
                        label = { Text("وصف رسالة الدعم والشفافية") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            onUpdateGoalSettings(
                                DonationGoalSettings(
                                    donationsEnabled = enabled,
                                    monthlyGoalUsd = (goalText.toIntOrNull() ?: 500).coerceIn(50, 100000),
                                    campaignHeadline = headline,
                                    campaignDescription = desc
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("حفظ إعدادات الدعم والتبرع")
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "قنوات ومحافظ الاستلام (${channels.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Button(onClick = { showAddChannelDialog = true }) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("إضافة قناة")
                }
            }
        }

        items(channels, key = { it.id }) { ch ->
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(ch.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(ch.accountNumberOrHandle, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        if (ch.recipientName.isNotBlank()) {
                            Text(ch.recipientName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Switch(checked = ch.isActive, onCheckedChange = { onToggleChannelActive(ch) })
                    IconButton(onClick = { onDeleteChannel(ch.id) }) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "حذف قناة الدعم", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }

    if (showAddChannelDialog) {
        AddDonationChannelDialog(
            onDismiss = { showAddChannelDialog = false },
            onConfirm = { name, acc, rec, inst, link, icon ->
                onAddChannel(name, acc, rec, inst, link, icon)
                showAddChannelDialog = false
            }
        )
    }
}

@Composable
private fun AdKpiMini(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun AdminToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreateAdCampaignDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String, String, String, String, String, String, String, Int, Int) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var subtitle by remember { mutableStateOf("") }
    var ctaText by remember { mutableStateOf("اعرف المزيد") }
    var targetUrl by remember { mutableStateOf("https://") }
    var sponsorName by remember { mutableStateOf("راعي رسمي") }
    var networkSource by remember { mutableStateOf("مخصص") }
    var unitId by remember { mutableStateOf("") }
    var placement by remember { mutableStateOf("HOME_BANNER") }
    var accentStyle by remember { mutableIntStateOf(0) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("إنشاء حملة إعلانية جديدة", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("عنوان الإعلان") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = subtitle, onValueChange = { subtitle = it }, label = { Text("وصف قصير للإعلان") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = sponsorName, onValueChange = { sponsorName = it }, label = { Text("اسم المعلن / الجهة") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = ctaText, onValueChange = { ctaText = it }, label = { Text("نص زر الإجراء (CTA)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = targetUrl, onValueChange = { targetUrl = it }, label = { Text("رابط الوجهة الآمن (https://...)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text("المصدر الإعلاني:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("مخصص", "Google AdMob", "Meta Audience", "AppLovin MAX").forEach { src ->
                        FilterChip(selected = networkSource == src, onClick = { networkSource = src }, label = { Text(src) })
                    }
                }
                if (networkSource != "مخصص") {
                    OutlinedTextField(value = unitId, onValueChange = { unitId = it }, label = { Text("معرّف الوحدة الخارجية (اختياري)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                Text("موضع العرض:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("HOME_BANNER" to "الرئيسية", "CHANNELS_FEED" to "القنوات", "SCHEDULE_TOP" to "الجدول", "WEBAPP_FOOTER" to "تطبيق الويب").forEach { (key, label) ->
                        FilterChip(selected = placement == key, onClick = { placement = key }, label = { Text(label) })
                    }
                }
                Text("النمط اللوني:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(0 to "زمردي", 1 to "عنبر", 2 to "أزرق", 3 to "هادئ").forEach { (idx, label) ->
                        FilterChip(selected = accentStyle == idx, onClick = { accentStyle = idx }, label = { Text(label) })
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(title, subtitle, ctaText, targetUrl, sponsorName, networkSource, unitId, placement, accentStyle, 5) },
                enabled = title.isNotBlank()
            ) { Text("نشر الإعلان") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddDonationChannelDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String, String, String, String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var account by remember { mutableStateOf("") }
    var recipient by remember { mutableStateOf("فريق تطوير مَدَى سَدْف") }
    var instructions by remember { mutableStateOf("") }
    var link by remember { mutableStateOf("") }
    var iconTag by remember { mutableStateOf("wallet") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("إضافة وسيلة دعم وتبرع", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("اسم الوسيلة (مثل: زين كاش / ماستر كارد)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = account, onValueChange = { account = it }, label = { Text("رقم المحفظة / البطاقة / الحساب") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = recipient, onValueChange = { recipient = it }, label = { Text("اسم المستلم") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = instructions, onValueChange = { instructions = it }, label = { Text("تعليمات التحويل (اختياري)") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = link, onValueChange = { link = it }, label = { Text("رابط دعم خارجي آمن https:// (اختياري)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("wallet" to "محفظة", "card" to "بطاقة", "bank" to "بنك", "globe" to "دولي").forEach { (tag, label) ->
                        FilterChip(selected = iconTag == tag, onClick = { iconTag = tag }, label = { Text(label) })
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name, account, recipient, instructions, link, iconTag) },
                enabled = name.isNotBlank() && account.isNotBlank()
            ) { Text("إضافة") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}
