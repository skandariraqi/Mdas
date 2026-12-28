package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "liqaa_prefs")

enum class ThemeMode {
    SYSTEM, LIGHT, DARK
}

enum class AccentPalette(val arabicTitle: String) {
    EMERALD("الزمردي الملكي"),
    OCEAN("أزرق المحيط"),
    VIOLET("البنفسجي العصري"),
    AMBER("العنبر الدافئ"),
    ROSE("الوردي الهادئ")
}

data class AppearanceSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val accentPalette: AccentPalette = AccentPalette.EMERALD,
    val fontScale: Float = 1.0f,
    val highContrast: Boolean = false,
    val compactChatDensity: Boolean = false
)

data class SecuritySettings(
    val appLockEnabled: Boolean = false,
    val appLockPinHash: String = "",
    val appLockPinSalt: String = "",
    val encryptPrivateChats: Boolean = true,
    val screenPrivacyEnabled: Boolean = false,
    val messagesVisibility: String = "الجميع",
    val storiesVisibility: String = "الجميع"
)

data class WorkspacePolicies(
    val allowSelfRegistration: Boolean = true,
    val requireAdminApproval: Boolean = false,
    val defaultRequirePasscode: Boolean = false,
    val allowGuestWebJoin: Boolean = true,
    val filterChannelSpamLinks: Boolean = true
)

data class AdNetworkSettings(
    val adsMasterEnabled: Boolean = true,
    val activeProvider: String = "مخصص + AdMob", // "مخصص فقط", "مخصص + AdMob", "Meta Audience", "AppLovin MAX", "Unity Ads"
    val externalAppId: String = "",
    val bannerUnitId: String = "",
    val interstitialUnitId: String = "",
    val nativeUnitId: String = "",
    val frequencyCapMinutes: Int = 10,
    val showHomeBanner: Boolean = true,
    val showChannelsBanner: Boolean = true,
    val showScheduleBanner: Boolean = false
)

data class DonationGoalSettings(
    val donationsEnabled: Boolean = true,
    val monthlyGoalUsd: Int = 500,
    val campaignHeadline: String = "ادعم استمرارية منصة مَدَى سَدْف التعليمية المجانية",
    val campaignDescription: String = "مساهمتك الطوعية تساعد في تغطية تكاليف الخوادم السحابية وجودة البث المرئي وإتاحة التعليم المجاني للجميع."
)

const val DEFAULT_OFFICIAL_WEB_URL = "https://web.madasadaf.com"
const val DEFAULT_MEETING_SERVER_DOMAIN = "meet.ffmuc.net"

class PreferencesManager(private val context: Context) {
    private val themeModeKey = stringPreferencesKey("theme_mode")
    private val accentPaletteKey = stringPreferencesKey("accent_palette")
    private val fontScaleKey = floatPreferencesKey("font_scale")
    private val highContrastKey = booleanPreferencesKey("high_contrast")
    private val compactChatKey = booleanPreferencesKey("compact_chat_density")

    private val appLockEnabledKey = booleanPreferencesKey("sec_app_lock_enabled")
    private val appLockPinHashKey = stringPreferencesKey("sec_app_lock_pin_hash")
    private val appLockPinSaltKey = stringPreferencesKey("sec_app_lock_pin_salt")
    private val encryptPrivateChatsKey = booleanPreferencesKey("sec_encrypt_dms")
    private val screenPrivacyEnabledKey = booleanPreferencesKey("sec_screen_privacy")
    private val messagesVisibilityKey = stringPreferencesKey("sec_messages_visibility")
    private val storiesVisibilityKey = stringPreferencesKey("sec_stories_visibility")

    private val currentUserIdKey = longPreferencesKey("current_user_id")
    private val isSignedOutKey = booleanPreferencesKey("is_signed_out")
    private val notificationsEnabledKey = booleanPreferencesKey("notifications_enabled")
    private val allowSelfRegistrationKey = booleanPreferencesKey("policy_allow_self_reg")
    private val requireAdminApprovalKey = booleanPreferencesKey("policy_require_approval")
    private val defaultRequirePasscodeKey = booleanPreferencesKey("policy_default_passcode")
    private val allowGuestWebJoinKey = booleanPreferencesKey("policy_allow_guest_web")
    private val filterChannelSpamLinksKey = booleanPreferencesKey("policy_filter_spam_links")

    // Ads & Monetization Config Keys
    private val adsMasterEnabledKey = booleanPreferencesKey("ads_master_enabled")
    private val adsProviderKey = stringPreferencesKey("ads_provider")
    private val adsExternalAppIdKey = stringPreferencesKey("ads_external_app_id")
    private val adsBannerUnitIdKey = stringPreferencesKey("ads_banner_unit_id")
    private val adsInterstitialUnitIdKey = stringPreferencesKey("ads_interstitial_unit_id")
    private val adsNativeUnitIdKey = stringPreferencesKey("ads_native_unit_id")
    private val adsFreqCapKey = longPreferencesKey("ads_freq_cap_min")
    private val adsShowHomeKey = booleanPreferencesKey("ads_show_home")
    private val adsShowChannelsKey = booleanPreferencesKey("ads_show_channels")
    private val adsShowScheduleKey = booleanPreferencesKey("ads_show_schedule")

    // Donations / Community Support Keys (Sadaf-style)
    private val donationsEnabledKey = booleanPreferencesKey("donations_enabled")
    private val donationsGoalUsdKey = longPreferencesKey("donations_goal_usd")
    private val donationsHeadlineKey = stringPreferencesKey("donations_headline")
    private val donationsDescKey = stringPreferencesKey("donations_description")

    // Official Cloud Web App URL & Meeting Streaming Server
    private val officialWebAppUrlKey = stringPreferencesKey("official_webapp_url")
    private val meetingServerDomainKey = stringPreferencesKey("meeting_server_domain")
    private val hasSeenOnboardingKey = booleanPreferencesKey("has_seen_onboarding")

    val themeMode: Flow<ThemeMode> = context.dataStore.data.map { prefs ->
        when (prefs[themeModeKey]) {
            ThemeMode.LIGHT.name -> ThemeMode.LIGHT
            ThemeMode.DARK.name -> ThemeMode.DARK
            else -> ThemeMode.SYSTEM
        }
    }

    val appearanceSettings: Flow<AppearanceSettings> = context.dataStore.data.map { prefs ->
        val mode = when (prefs[themeModeKey]) {
            ThemeMode.LIGHT.name -> ThemeMode.LIGHT
            ThemeMode.DARK.name -> ThemeMode.DARK
            else -> ThemeMode.SYSTEM
        }
        val palette = runCatching {
            AccentPalette.valueOf(prefs[accentPaletteKey] ?: AccentPalette.EMERALD.name)
        }.getOrDefault(AccentPalette.EMERALD)
        AppearanceSettings(
            themeMode = mode,
            accentPalette = palette,
            fontScale = (prefs[fontScaleKey] ?: 1.0f).coerceIn(0.85f, 1.3f),
            highContrast = prefs[highContrastKey] ?: false,
            compactChatDensity = prefs[compactChatKey] ?: false
        )
    }

    val securitySettings: Flow<SecuritySettings> = context.dataStore.data.map { prefs ->
        SecuritySettings(
            appLockEnabled = prefs[appLockEnabledKey] ?: false,
            appLockPinHash = prefs[appLockPinHashKey] ?: "",
            appLockPinSalt = prefs[appLockPinSaltKey] ?: "",
            encryptPrivateChats = prefs[encryptPrivateChatsKey] ?: true,
            screenPrivacyEnabled = prefs[screenPrivacyEnabledKey] ?: false,
            messagesVisibility = prefs[messagesVisibilityKey] ?: "الجميع",
            storiesVisibility = prefs[storiesVisibilityKey] ?: "الجميع"
        )
    }

    val currentUserId: Flow<Long> = context.dataStore.data.map { prefs ->
        prefs[currentUserIdKey] ?: -1L
    }

    val isSignedOut: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[isSignedOutKey] ?: false
    }

    val notificationsEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[notificationsEnabledKey] ?: true
    }

    val workspacePolicies: Flow<WorkspacePolicies> = context.dataStore.data.map { prefs ->
        WorkspacePolicies(
            allowSelfRegistration = prefs[allowSelfRegistrationKey] ?: true,
            requireAdminApproval = prefs[requireAdminApprovalKey] ?: false,
            defaultRequirePasscode = prefs[defaultRequirePasscodeKey] ?: false,
            allowGuestWebJoin = prefs[allowGuestWebJoinKey] ?: true,
            filterChannelSpamLinks = prefs[filterChannelSpamLinksKey] ?: true
        )
    }

    val adNetworkSettings: Flow<AdNetworkSettings> = context.dataStore.data.map { prefs ->
        AdNetworkSettings(
            adsMasterEnabled = prefs[adsMasterEnabledKey] ?: true,
            activeProvider = prefs[adsProviderKey] ?: "مخصص + AdMob",
            externalAppId = prefs[adsExternalAppIdKey] ?: "",
            bannerUnitId = prefs[adsBannerUnitIdKey] ?: "",
            interstitialUnitId = prefs[adsInterstitialUnitIdKey] ?: "",
            nativeUnitId = prefs[adsNativeUnitIdKey] ?: "",
            frequencyCapMinutes = (prefs[adsFreqCapKey] ?: 10L).toInt().coerceIn(1, 180),
            showHomeBanner = prefs[adsShowHomeKey] ?: true,
            showChannelsBanner = prefs[adsShowChannelsKey] ?: true,
            showScheduleBanner = prefs[adsShowScheduleKey] ?: false
        )
    }

    val donationGoalSettings: Flow<DonationGoalSettings> = context.dataStore.data.map { prefs ->
        DonationGoalSettings(
            donationsEnabled = prefs[donationsEnabledKey] ?: true,
            monthlyGoalUsd = (prefs[donationsGoalUsdKey] ?: 500L).toInt().coerceIn(50, 100000),
            campaignHeadline = prefs[donationsHeadlineKey] ?: "ادعم استمرارية منصة مَدَى سَدْف التعليمية المجانية",
            campaignDescription = prefs[donationsDescKey]
                ?: "مساهمتك الطوعية تساعد في تغطية تكاليف الخوادم السحابية وجودة البث المرئي وإتاحة التعليم المجاني للجميع."
        )
    }

    val officialWebAppUrl: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[officialWebAppUrlKey]?.takeIf { it.startsWith("https://") } ?: DEFAULT_OFFICIAL_WEB_URL
    }

    val meetingServerDomain: Flow<String> = context.dataStore.data.map { prefs ->
        com.example.meeting.JitsiHtmlBuilder.normalizeMeetingDomain(
            prefs[meetingServerDomainKey] ?: DEFAULT_MEETING_SERVER_DOMAIN
        )
    }

    val hasSeenOnboarding: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[hasSeenOnboardingKey] ?: false
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { prefs ->
            prefs[themeModeKey] = mode.name
        }
    }

    suspend fun updateAppearance(
        palette: AccentPalette? = null,
        fontScale: Float? = null,
        highContrast: Boolean? = null,
        compactChatDensity: Boolean? = null
    ) {
        context.dataStore.edit { prefs ->
            palette?.let { prefs[accentPaletteKey] = it.name }
            fontScale?.let { prefs[fontScaleKey] = it.coerceIn(0.85f, 1.3f) }
            highContrast?.let { prefs[highContrastKey] = it }
            compactChatDensity?.let { prefs[compactChatKey] = it }
        }
    }

    suspend fun setAppLockPin(pin: String) {
        val salt = PasswordHasher.generateSalt()
        val hash = PasswordHasher.hashPassword(pin, salt)
        context.dataStore.edit { prefs ->
            prefs[appLockEnabledKey] = true
            prefs[appLockPinSaltKey] = salt
            prefs[appLockPinHashKey] = hash
        }
    }

    suspend fun disableAppLock() {
        context.dataStore.edit { prefs ->
            prefs[appLockEnabledKey] = false
            prefs[appLockPinHashKey] = ""
            prefs[appLockPinSaltKey] = ""
        }
    }

    suspend fun setEncryptPrivateChats(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[encryptPrivateChatsKey] = enabled
        }
    }

    suspend fun setScreenPrivacyEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[screenPrivacyEnabledKey] = enabled
        }
    }

    suspend fun setMessagesAndStoriesPrivacy(messagesVisibility: String, storiesVisibility: String) {
        context.dataStore.edit { prefs ->
            prefs[messagesVisibilityKey] = messagesVisibility
            prefs[storiesVisibilityKey] = storiesVisibility
        }
    }

    suspend fun setCurrentUserId(userId: Long) {
        context.dataStore.edit { prefs ->
            prefs[currentUserIdKey] = userId
            prefs[isSignedOutKey] = false
        }
    }

    suspend fun signOut() {
        context.dataStore.edit { prefs ->
            prefs[isSignedOutKey] = true
        }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[notificationsEnabledKey] = enabled
        }
    }

    suspend fun updateWorkspacePolicies(policies: WorkspacePolicies) {
        context.dataStore.edit { prefs ->
            prefs[allowSelfRegistrationKey] = policies.allowSelfRegistration
            prefs[requireAdminApprovalKey] = policies.requireAdminApproval
            prefs[defaultRequirePasscodeKey] = policies.defaultRequirePasscode
            prefs[allowGuestWebJoinKey] = policies.allowGuestWebJoin
            prefs[filterChannelSpamLinksKey] = policies.filterChannelSpamLinks
        }
    }

    suspend fun updateAdNetworkSettings(settings: AdNetworkSettings) {
        context.dataStore.edit { prefs ->
            prefs[adsMasterEnabledKey] = settings.adsMasterEnabled
            prefs[adsProviderKey] = settings.activeProvider
            prefs[adsExternalAppIdKey] = settings.externalAppId.trim()
            prefs[adsBannerUnitIdKey] = settings.bannerUnitId.trim()
            prefs[adsInterstitialUnitIdKey] = settings.interstitialUnitId.trim()
            prefs[adsNativeUnitIdKey] = settings.nativeUnitId.trim()
            prefs[adsFreqCapKey] = settings.frequencyCapMinutes.coerceIn(1, 180).toLong()
            prefs[adsShowHomeKey] = settings.showHomeBanner
            prefs[adsShowChannelsKey] = settings.showChannelsBanner
            prefs[adsShowScheduleKey] = settings.showScheduleBanner
        }
    }

    suspend fun updateDonationGoalSettings(settings: DonationGoalSettings) {
        context.dataStore.edit { prefs ->
            prefs[donationsEnabledKey] = settings.donationsEnabled
            prefs[donationsGoalUsdKey] = settings.monthlyGoalUsd.coerceIn(50, 100000).toLong()
            prefs[donationsHeadlineKey] = settings.campaignHeadline.trim()
            prefs[donationsDescKey] = settings.campaignDescription.trim()
        }
    }

    suspend fun setOfficialWebAppUrl(httpsUrl: String) {
        context.dataStore.edit { prefs ->
            prefs[officialWebAppUrlKey] = httpsUrl.trim().trimEnd('/')
        }
    }

    suspend fun setMeetingServerDomain(rawDomain: String) {
        val clean = com.example.meeting.JitsiHtmlBuilder.normalizeMeetingDomain(rawDomain)
        context.dataStore.edit { prefs ->
            prefs[meetingServerDomainKey] = clean
        }
    }

    suspend fun markOnboardingCompleted(completed: Boolean = true) {
        context.dataStore.edit { prefs ->
            prefs[hasSeenOnboardingKey] = completed
        }
    }
}
