package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.AdCampaignEntity
import com.example.data.local.AdNetworkSettings

/**
 * Google Play-compliant non-intrusive Sponsored Ad Card.
 * Always displays a clear "إعلان" disclosure badge, allows safe dismissal,
 * tracks impressions & clicks, and opens only validated HTTPS URLs.
 * Automatically renders a signature emerald-and-gold invitation layout for
 * «تطبيق سدف الإسلامي» sister app promotions.
 */
@Composable
fun SponsoredAdSlot(
    placement: String,
    adSettings: AdNetworkSettings,
    campaigns: List<AdCampaignEntity>,
    onImpression: (Long) -> Unit,
    onClickAd: (Long) -> Unit,
    onMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (!adSettings.adsMasterEnabled) return

    val placementAllowed = when (placement) {
        "HOME_BANNER" -> adSettings.showHomeBanner
        "CHANNELS_FEED" -> adSettings.showChannelsBanner
        "SCHEDULE_TOP" -> adSettings.showScheduleBanner
        else -> true
    }
    if (!placementAllowed) return

    val activeCampaign = remember(campaigns, placement) {
        val sorted = campaigns.filter { it.isActive }.sortedByDescending { it.priority }
        sorted.firstOrNull { it.placement == placement }
            ?: sorted.firstOrNull { placement == "HOME_BANNER" }
    } ?: return

    var dismissed by remember(activeCampaign.id) { mutableStateOf(false) }
    if (dismissed) return

    val context = LocalContext.current

    LaunchedEffect(activeCampaign.id) {
        onImpression(activeCampaign.id)
    }

    val isSadafIslamicPromo = remember(activeCampaign.id, activeCampaign.sponsorName, activeCampaign.title) {
        activeCampaign.sponsorName.contains("سدف الإسلامي") ||
            activeCampaign.title.contains("سدف الإسلامي")
    }

    if (isSadafIslamicPromo) {
        SadafIslamicAppPromoCard(
            campaign = activeCampaign,
            placement = placement,
            onDismiss = { dismissed = true },
            onCtaClick = {
                onClickAd(activeCampaign.id)
                SafeUrlHelper.openExternalHttpsUrl(
                    context = context,
                    rawUrl = activeCampaign.targetUrl,
                    onError = onMessage
                )
            },
            modifier = modifier
        )
        return
    }

    val containerColor = when (activeCampaign.accentStyle) {
        1 -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
        2 -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)
        3 -> MaterialTheme.colorScheme.surfaceContainerHigh
        else -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.48f)
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .testTag("sponsored_ad_card_${placement.lowercase()}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondary,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "إعلان",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondary,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = "${activeCampaign.sponsorName} • ${activeCampaign.networkSource}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = { dismissed = true },
                    modifier = Modifier.testTag("dismiss_ad_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "إخفاء الإعلان",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Campaign,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = activeCampaign.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (activeCampaign.subtitle.isNotBlank()) {
                        Text(
                            text = activeCampaign.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (activeCampaign.targetUrl.isNotBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    FilledTonalButton(
                        onClick = {
                            onClickAd(activeCampaign.id)
                            SafeUrlHelper.openExternalHttpsUrl(
                                context = context,
                                rawUrl = activeCampaign.targetUrl,
                                onError = onMessage
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("ad_cta_button")
                    ) {
                        Text(
                            text = activeCampaign.ctaText.ifBlank { "اعرف المزيد" },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Signature emerald-and-gold sponsored invitation card inviting users to
 * «تطبيق سدف الإسلامي», clearly labeled with the Google Play "إعلان" disclosure badge.
 */
@Composable
private fun SadafIslamicAppPromoCard(
    campaign: AdCampaignEntity,
    placement: String,
    onDismiss: () -> Unit,
    onCtaClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val deepEmerald = Color(0xFF0A493E)
    val midEmerald = Color(0xFF126B5B)
    val warmGold = Color(0xFFE5C169)

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = deepEmerald),
        border = BorderStroke(1.2.dp, warmGold.copy(alpha = 0.55f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("sadaf_islamic_ad_card_${placement.lowercase()}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(deepEmerald, midEmerald, Color(0xFF083931))
                    )
                )
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Header row with clear "إعلان" badge + sister app label + dismiss button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            color = warmGold,
                            shape = RoundedCornerShape(7.dp)
                        ) {
                            Text(
                                text = "إعلان",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF082E27),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = warmGold,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "تطبيقنا الشقيق • تطبيق سدف الإسلامي",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFEAF7F3),
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("dismiss_sadaf_ad_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "إخفاء الإعلان",
                            tint = Color(0xFFCDE7DF),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Body row with emblem badge + invitation copy
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFF06322B),
                        border = BorderStroke(1.dp, warmGold.copy(alpha = 0.6f)),
                        modifier = Modifier.size(54.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.MenuBook,
                                contentDescription = "شعار تطبيق سدف الإسلامي",
                                tint = warmGold,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = campaign.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (campaign.subtitle.isNotBlank()) {
                            Text(
                                text = campaign.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFD6ECE6),
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Feature pills + CTA button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "القرآن الكريم • الأذكار • مواقيت الصلاة",
                        style = MaterialTheme.typography.labelSmall,
                        color = warmGold,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (campaign.targetUrl.isNotBlank()) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = onCtaClick,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = warmGold,
                                contentColor = Color(0xFF072E27)
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("sadaf_islamic_ad_cta")
                        ) {
                            Text(
                                text = campaign.ctaText.ifBlank { "اكتشف التطبيق" },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
