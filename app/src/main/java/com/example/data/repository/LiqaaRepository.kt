package com.example.data.repository

import com.example.data.local.AccentPalette
import com.example.data.local.ActiveSessionEntity
import com.example.data.local.AdCampaignEntity
import com.example.data.local.AdNetworkSettings
import com.example.data.local.AppDatabase
import com.example.data.local.AppearanceSettings
import com.example.data.local.AttendanceReportEntity
import com.example.data.local.AttendanceSessionEntity
import com.example.data.local.AuditLogEntity
import com.example.data.local.BlockedUserEntity
import com.example.data.local.CallLogEntity
import com.example.data.local.ChannelEntity
import com.example.data.local.ChannelPostEntity
import com.example.data.local.ChatCryptoHelper
import com.example.data.local.ChatMessageEntity
import com.example.data.local.ChatThreadSettingEntity
import com.example.data.local.ContentReportEntity
import com.example.data.local.DirectMessageEntity
import com.example.data.local.DonationChannelEntity
import com.example.data.local.DonationGoalSettings
import com.example.data.local.DonationPledgeEntity
import com.example.data.local.InviteLinkEntity
import com.example.data.local.LibraryFileEntity
import com.example.data.local.MeetingEntity
import com.example.data.local.MeetingNoteEntity
import com.example.data.local.MeetingQuestionEntity
import com.example.data.local.NotificationEntity
import com.example.data.local.PasswordHasher
import com.example.data.local.PollEntity
import com.example.data.local.PostCommentEntity
import com.example.data.local.PreferencesManager
import com.example.data.local.RecordingEntity
import com.example.data.local.SavedMessageEntity
import com.example.data.local.SecuritySettings
import com.example.data.local.SocialStoryEntity
import com.example.data.local.SupportTicketEntity
import com.example.data.local.ThemeMode
import com.example.data.local.UserEntity
import com.example.data.local.UserFollowEntity
import com.example.data.local.WorkspacePolicies
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.security.SecureRandom

class LiqaaRepository(
    private val database: AppDatabase,
    private val preferencesManager: PreferencesManager
) {
    private val userDao = database.userDao()
    private val meetingDao = database.meetingDao()
    private val chatDao = database.chatMessageDao()
    private val notificationDao = database.notificationDao()
    private val pollDao = database.pollDao()
    private val questionDao = database.meetingQuestionDao()
    private val noteDao = database.meetingNoteDao()
    private val channelDao = database.channelDao()
    private val channelPostDao = database.channelPostDao()
    private val libraryFileDao = database.libraryFileDao()
    private val recordingDao = database.recordingDao()
    private val savedMessageDao = database.savedMessageDao()
    private val inviteLinkDao = database.inviteLinkDao()
    private val auditLogDao = database.auditLogDao()
    private val userFollowDao = database.userFollowDao()
    private val directMessageDao = database.directMessageDao()
    private val callLogDao = database.callLogDao()
    private val supportTicketDao = database.supportTicketDao()
    private val activeSessionDao = database.activeSessionDao()
    private val adCampaignDao = database.adCampaignDao()
    private val donationDao = database.donationDao()
    private val socialStoryDao = database.socialStoryDao()
    private val postCommentDao = database.postCommentDao()
    private val blockedUserDao = database.blockedUserDao()
    private val contentReportDao = database.contentReportDao()
    private val chatThreadSettingDao = database.chatThreadSettingDao()
    private val attendanceDao = database.attendanceDao()

    val allUsers: Flow<List<UserEntity>> = userDao.observeAllUsers()
    val allMeetings: Flow<List<MeetingEntity>> = meetingDao.observeAllMeetings()
    val allNotifications: Flow<List<NotificationEntity>> = notificationDao.observeAllNotifications()
    val unreadNotificationCount: Flow<Int> = notificationDao.observeUnreadCount()
    val allChannels: Flow<List<ChannelEntity>> = channelDao.observeAllChannels()
    val allLibraryFiles: Flow<List<LibraryFileEntity>> = libraryFileDao.observeAllFiles()
    val allRecordings: Flow<List<RecordingEntity>> = recordingDao.observeAllRecordings()
    val allInviteLinks: Flow<List<InviteLinkEntity>> = inviteLinkDao.observeAllInviteLinks()
    val allAuditLogs: Flow<List<AuditLogEntity>> = auditLogDao.observeAuditLogs()
    val allFollows: Flow<List<UserFollowEntity>> = userFollowDao.observeAllFollows()
    val allSupportTickets: Flow<List<SupportTicketEntity>> = supportTicketDao.observeAllTickets()
    val allAdCampaigns: Flow<List<AdCampaignEntity>> = adCampaignDao.observeAllCampaigns()
    val allDonationChannels: Flow<List<DonationChannelEntity>> = donationDao.observeAllChannels()
    val allDonationPledges: Flow<List<DonationPledgeEntity>> = donationDao.observeAllPledges()
    val allSocialStories: Flow<List<SocialStoryEntity>> = socialStoryDao.observeAllStories()
    val allPostComments: Flow<List<PostCommentEntity>> = postCommentDao.observeAllComments()
    val allContentReports: Flow<List<ContentReportEntity>> = contentReportDao.observeAllReports()
    val allAttendanceReports: Flow<List<AttendanceReportEntity>> = attendanceDao.observeAllReports()
    val themeMode: Flow<ThemeMode> = preferencesManager.themeMode
    val appearanceSettings: Flow<AppearanceSettings> = preferencesManager.appearanceSettings
    val securitySettings: Flow<SecuritySettings> = preferencesManager.securitySettings
    val currentUserId: Flow<Long> = preferencesManager.currentUserId
    val isSignedOut: Flow<Boolean> = preferencesManager.isSignedOut
    val notificationsEnabled: Flow<Boolean> = preferencesManager.notificationsEnabled
    val workspacePolicies: Flow<WorkspacePolicies> = preferencesManager.workspacePolicies
    val adNetworkSettings: Flow<AdNetworkSettings> = preferencesManager.adNetworkSettings
    val donationGoalSettings: Flow<DonationGoalSettings> = preferencesManager.donationGoalSettings
    val officialWebAppUrl: Flow<String> = preferencesManager.officialWebAppUrl
    val meetingServerDomain: Flow<String> = preferencesManager.meetingServerDomain
    val hasSeenOnboarding: Flow<Boolean> = preferencesManager.hasSeenOnboarding

    fun observeUserById(id: Long): Flow<UserEntity?> = userDao.observeUserById(id)

    fun observeSavedMessages(userId: Long): Flow<List<SavedMessageEntity>> =
        savedMessageDao.observeSavedMessages(userId)

    fun observeChatMessages(roomCode: String): Flow<List<ChatMessageEntity>> =
        chatDao.observeMessagesForRoom(roomCode)

    fun observePolls(roomCode: String) = pollDao.observePollsForRoom(roomCode)

    fun observeQuestions(roomCode: String) = questionDao.observeQuestionsForRoom(roomCode)

    fun observeNotes(roomCode: String) = noteDao.observeNotesForRoom(roomCode)

    fun observePostsForChannel(channelId: Long) = channelPostDao.observePostsForChannel(channelId)

    fun observeFilesForChannel(channelId: Long) = libraryFileDao.observeFilesForChannel(channelId)

    suspend fun ensureDefaultWorkspaceReady() {
        val count = userDao.countUsers()
        if (count == 0) {
            val salt = PasswordHasher.generateSalt()
            val hash = PasswordHasher.hashPassword(PasswordHasher.generateSalt(), salt)
            val adminId = userDao.insertUser(
                UserEntity(
                    fullName = "المدير العام المطور",
                    username = "skandar_dev",
                    email = "skandar.iraqi@gmail.com",
                    bio = "المدير العام والمطور لمنصة مَدَى سَدْف للتواصل والتعلم والاجتماعات",
                    passwordHash = hash,
                    passwordSalt = salt,
                    role = "مدير",
                    department = "الإدارة العليا والتطوير",
                    avatarColorIndex = 0,
                    isActive = true,
                    isApproved = true,
                    canCreateMeetings = true,
                    canBroadcastChannels = true,
                    canManageFiles = true,
                    canModerateChat = true,
                    statusEmoji = "🛡️",
                    statusText = "المدير العام والمطور",
                    customLabel = "المدير العام والمطور"
                )
            )
            preferencesManager.setCurrentUserId(adminId)
            recordAudit(
                actorName = "النظام",
                actionTitle = "تهيئة حساب المدير العام المطور",
                details = "تم اعتماد حساب المطور العام (skandar.iraqi@gmail.com) بكامل الصلاحيات",
                category = "حسابات"
            )
        } else {
            val signedOut = preferencesManager.isSignedOut.first()
            val savedId = preferencesManager.currentUserId.first()
            if (!signedOut && (savedId <= 0L || userDao.getUserById(savedId) == null)) {
                val firstUser = userDao.observeAllUsers().first().firstOrNull { it.isActive && it.isApproved }
                    ?: userDao.observeAllUsers().first().firstOrNull()
                if (firstUser != null) {
                    preferencesManager.setCurrentUserId(firstUser.id)
                }
            }
        }

        // Seed default community channels if none exist
        if (channelDao.countChannels() == 0) {
            val announcementsId = channelDao.insertChannel(
                ChannelEntity(
                    name = "الإعلانات الرسمية",
                    description = "إعلانات الإدارة وجداول الدورات واللقاءات",
                    category = "بث",
                    folderTag = "البث",
                    isBroadcastOnly = true,
                    inviteCode = generateInviteCode("CHN")
                )
            )
            val generalId = channelDao.insertChannel(
                ChannelEntity(
                    name = "عام",
                    description = "مناقشات الفريق والتواصل اليومي بين الأعضاء",
                    category = "عام",
                    folderTag = "الفرق",
                    isBroadcastOnly = false,
                    slowModeSeconds = 0,
                    inviteCode = generateInviteCode("CHN")
                )
            )
            channelDao.insertChannel(
                ChannelEntity(
                    name = "التدريب وورش العمل",
                    description = "مناقشات الدورات ومشاركة الشرائح والمهام التدريبية",
                    category = "تدريب",
                    folderTag = "التدريب",
                    isBroadcastOnly = false,
                    slowModeSeconds = 10,
                    inviteCode = generateInviteCode("CHN")
                )
            )
            channelDao.insertChannel(
                ChannelEntity(
                    name = "مكتبة الكتب والمراجع",
                    description = "مكتبة مركزية للكتب الرقمية والعروض التقديمية",
                    category = "مكتبة",
                    folderTag = "المكتبة",
                    isBroadcastOnly = false,
                    inviteCode = generateInviteCode("CHN")
                )
            )

            channelPostDao.insertPost(
                ChannelPostEntity(
                    channelId = announcementsId,
                    authorName = "المشرف الرئيسي",
                    authorRole = "مدير",
                    content = "مرحباً بكم في قناة الإعلانات الرسمية! تجدون هنا مواعيد الدورات، التحديثات المهمة، وروابط الاجتماعات المباشرة.",
                    isPinned = true,
                    viewsCount = 12,
                    reactionsSummary = "👏:3|🔥:2"
                )
            )
            channelPostDao.insertPost(
                ChannelPostEntity(
                    channelId = generalId,
                    authorName = "فريق مَدَى سَدْف",
                    authorRole = "الإدارة",
                    content = "أهلاً بكم في المساحة العامة للتواصل والتعلّم. يمكنكم تبادل الرسائل النصية والصوتية، ومشاركة الملفات والكتب، وبدء الاجتماعات المباشرة بسهولة.",
                    isPinned = true,
                    viewsCount = 8,
                    reactionsSummary = "👍:4|❤️:2"
                )
            )
        }

        // Seed featured Sadaf Islamic App invitation ad card (for both fresh & upgraded installs)
        val existingCampaigns = adCampaignDao.observeAllCampaigns().first()
        val hasSadafIslamicAd = existingCampaigns.any {
            it.sponsorName.contains("سدف الإسلامي") || it.title.contains("سدف الإسلامي")
        }
        if (!hasSadafIslamicAd) {
            adCampaignDao.insertCampaign(
                AdCampaignEntity(
                    title = "جرّب تطبيق سدف الإسلامي — رفيقك اليومي للقرآن والأذكار",
                    subtitle = "تلاوات خاشعة، مواقيت الصلاة بدقة، أذكار الصباح والمساء، وتفسير ميسر في تجربة روحانية هادئة ومجانية.",
                    ctaText = "اكتشف تطبيق سدف الإسلامي",
                    targetUrl = "https://play.google.com/store/search?q=%D8%B3%D8%AF%D9%81+%D8%A7%D9%84%D8%A7%D8%B3%D9%84%D8%A7%D9%85%D9%8A&c=apps",
                    sponsorName = "تطبيق سدف الإسلامي",
                    networkSource = "دعوة شقيقة • سدف",
                    placement = "HOME_BANNER",
                    accentStyle = 0,
                    priority = 10,
                    isActive = true
                )
            )
        }
        if (existingCampaigns.isEmpty()) {
            adCampaignDao.insertCampaign(
                AdCampaignEntity(
                    title = "أطلق مساحتك التدريبية أو أعلن عن دورتك هنا",
                    subtitle = "يمكن لإدارة التطبيق تخصيص هذا الإعلان أو ربط شبكات Google AdMob وMeta وAppLovin من لوحة الإدارة.",
                    ctaText = "استكشاف التفاصيل",
                    targetUrl = "https://web.madasadaf.com",
                    sponsorName = "إعلان مخصص • مَدَى سَدْف",
                    networkSource = "مخصص",
                    placement = "CHANNELS_FEED",
                    accentStyle = 1,
                    priority = 3,
                    isActive = true
                )
            )
        }

        // Seed default Sadaf-style voluntary community donation channels if empty
        if (donationDao.countChannels() == 0) {
            donationDao.insertChannel(
                DonationChannelEntity(
                    name = "زين كاش (ZainCash)",
                    accountNumberOrHandle = "0780-000-0000",
                    recipientName = "صندوق دعم وتطوير منصة مَدَى سَدْف",
                    instructions = "قم بتحويل المبلغ الطوعي عبر تطبيق زين كاش (عدّل الرقم من لوحة الإدارة قبل النشر).",
                    iconTag = "wallet",
                    isActive = true
                )
            )
            donationDao.insertChannel(
                DonationChannelEntity(
                    name = "ماستر كارد / كي كارد (QiCard)",
                    accountNumberOrHandle = "7100-0000-0000-0000",
                    recipientName = "دعم خوادم البث والتعليم",
                    instructions = "تحويل مباشر لبطاقة الماستر كارد أو سوبر كي (قابل للتخصيص من لوحة الإدارة).",
                    iconTag = "card",
                    isActive = true
                )
            )
            donationDao.insertChannel(
                DonationChannelEntity(
                    name = "دعم دولي عبر PayPal / Ko-fi",
                    accountNumberOrHandle = "support@liqaa.app",
                    recipientName = "Liqaa Open Learning",
                    instructions = "للداعمين من خارج العراق عبر الروابط العالمية الآمنة (HTTPS).",
                    externalLink = "https://ko-fi.com",
                    iconTag = "globe",
                    isActive = true
                )
            )
        }

        // Seed welcoming 24h Social Stories so the Stories strip feels alive right away
        if (socialStoryDao.countStories() == 0) {
            val now = System.currentTimeMillis()
            val oneDay = 24L * 60L * 60L * 1000L
            socialStoryDao.insertStory(
                SocialStoryEntity(
                    authorUserId = 1L,
                    authorName = "مَدَى سَدْف",
                    authorAvatarColorIndex = 0,
                    authorBadge = "رسمي",
                    caption = "أهلاً بكم في منصة مَدَى سَدْف الشاملة! تواصلوا مع أصدقائكم، شاركوا حالاتكم اليومية، انضموا للقنوات والمجتمعات، أو ابدؤوا اجتماعاً فورياً.",
                    emoji = "✨",
                    backgroundStyle = 0,
                    viewsCount = 24,
                    likesCount = 12,
                    createdAtMillis = now - 25 * 60_000L,
                    expiresAtMillis = now + oneDay
                )
            )
            socialStoryDao.insertStory(
                SocialStoryEntity(
                    authorUserId = 1L,
                    authorName = "المجتمعات",
                    authorAvatarColorIndex = 1,
                    authorBadge = "استكشاف",
                    caption = "جديد: يمكنك الآن إضافة تعليقات وردود متسلسلة على منشورات القنوات وإرسال الملصقات والصور في الدردشات المباشرة!",
                    emoji = "💬",
                    backgroundStyle = 1,
                    viewsCount = 18,
                    likesCount = 9,
                    createdAtMillis = now - 60 * 60_000L,
                    expiresAtMillis = now + oneDay
                )
            )
        }
    }

    suspend fun registerUser(
        fullName: String,
        username: String = "",
        email: String,
        phone: String = "",
        bio: String = "",
        password: String,
        role: String,
        department: String,
        avatarColorIndex: Int? = null,
        inviteCode: String = "",
        createdByAdmin: Boolean = false,
        switchImmediately: Boolean = true
    ): Result<UserEntity> {
        val cleanEmail = email.trim().lowercase()
        val cleanUsername = username.trim().removePrefix("@").lowercase()
            .replace(Regex("[^a-z0-9_.]"), "")
            .ifBlank { cleanEmail.substringBefore("@").replace(Regex("[^a-z0-9_]"), "") }

        if (fullName.isBlank() || cleanEmail.isBlank() || !cleanEmail.contains("@") || password.length < 4) {
            return Result.failure(IllegalArgumentException("يرجى إدخال اسم صحيح وبريد إلكتروني وكلمة مرور من 4 أحرف على الأقل"))
        }

        val policies = preferencesManager.workspacePolicies.first()
        val isOwnerDeveloper = cleanEmail.equals("skandar.iraqi@gmail.com", ignoreCase = true)
        var effectiveRole = if (isOwnerDeveloper) "مدير" else role
        var autoApprove = isOwnerDeveloper || createdByAdmin || !policies.requireAdminApproval
        var matchedInvite: InviteLinkEntity? = null

        if (!isOwnerDeveloper && !createdByAdmin && inviteCode.isNotBlank()) {
            val link = inviteLinkDao.getByCode(inviteCode.trim())
                ?: return Result.failure(IllegalArgumentException("رمز الدعوة غير صالح أو غير موجود"))
            if (link.isRevoked) {
                return Result.failure(IllegalStateException("تم إلغاء صلاحية رمز الدعوة هذا من قبل الإدارة"))
            }
            if (link.maxUses > 0 && link.usedCount >= link.maxUses) {
                return Result.failure(IllegalStateException("وصل رمز الدعوة إلى الحد الأقصى للاستخدام"))
            }
            effectiveRole = link.assignedRole
            autoApprove = link.autoApprove
            matchedInvite = link
        } else if (!isOwnerDeveloper && !createdByAdmin && !policies.allowSelfRegistration) {
            return Result.failure(IllegalStateException("التسجيل الذاتي موقوف حالياً من قبل الإدارة. يرجى استخدام رمز دعوة رسمي."))
        }

        val existing = userDao.getUserByEmail(cleanEmail)
        if (existing != null) {
            return Result.failure(IllegalStateException("البريد الإلكتروني مسجل مسبقاً في قاعدة البيانات المحلية"))
        }
        if (cleanUsername.isNotBlank() && userDao.getUserByUsername(cleanUsername) != null) {
            return Result.failure(IllegalStateException("اسم المستخدم @$cleanUsername مستخدم بالفعل، يرجى اختيار اسم آخر"))
        }

        val salt = PasswordHasher.generateSalt()
        val hash = PasswordHasher.hashPassword(password, salt)
        val isPrivileged = isOwnerDeveloper || effectiveRole == "مدير" || effectiveRole == "مشرف"
        val isTrainer = effectiveRole == "مدرب"

        val user = UserEntity(
            fullName = fullName.trim(),
            username = cleanUsername,
            email = cleanEmail,
            phone = phone.trim(),
            bio = bio.trim(),
            passwordHash = hash,
            passwordSalt = salt,
            role = effectiveRole,
            department = department.trim().ifBlank { if (isOwnerDeveloper) "الإدارة العليا والتطوير" else "قسم التدريب" },
            avatarColorIndex = avatarColorIndex
                ?: ((fullName.hashCode().let { if (it < 0) -it else it }) % 6),
            isActive = true,
            isApproved = autoApprove,
            canCreateMeetings = isPrivileged || isTrainer || effectiveRole == "مشارك",
            canBroadcastChannels = isPrivileged || isTrainer,
            canManageFiles = isPrivileged || isTrainer,
            canModerateChat = isPrivileged,
            statusEmoji = if (isOwnerDeveloper) "🛡️" else "🟢",
            statusText = if (isOwnerDeveloper) "المدير العام والمطور" else "متاح للتواصل",
            customLabel = if (isOwnerDeveloper) "المدير العام والمطور" else ""
        )

        val id = userDao.insertUser(user)
        val created = user.copy(id = id)

        if (matchedInvite != null) {
            inviteLinkDao.updateInviteLink(matchedInvite.copy(usedCount = matchedInvite.usedCount + 1))
        }

        if (switchImmediately && autoApprove) {
            preferencesManager.setCurrentUserId(id)
        }
        return Result.success(created)
    }

    suspend fun loginUser(identifier: String, password: String): Result<UserEntity> {
        val clean = identifier.trim().lowercase().removePrefix("@")
        val user = if (clean.contains("@")) {
            userDao.getUserByEmail(clean)
        } else {
            userDao.getUserByUsername(clean) ?: userDao.getUserByEmail(clean)
        } ?: return Result.failure(IllegalArgumentException("لم يتم العثور على حساب بهذا البريد أو اسم المستخدم"))

        if (!PasswordHasher.verify(password, user.passwordSalt, user.passwordHash)) {
            return Result.failure(IllegalArgumentException("كلمة المرور غير صحيحة"))
        }
        if (!user.isApproved) {
            return Result.failure(IllegalStateException("حسابك بانتظار موافقة مدير التطبيق قبل تفعيل الدخول"))
        }
        if (!user.isActive) {
            return Result.failure(IllegalStateException("تم تجميد هذا الحساب من قبل إدارة التطبيق"))
        }
        preferencesManager.setCurrentUserId(user.id)
        return Result.success(user)
    }

    suspend fun signOutCurrentUser() {
        preferencesManager.signOut()
    }

    suspend fun switchActiveUser(userId: Long): Result<UserEntity> {
        val target = userDao.getUserById(userId)
            ?: return Result.failure(IllegalArgumentException("الحساب غير موجود"))
        if (!target.isApproved) {
            return Result.failure(IllegalStateException("الحساب بانتظار موافقة الإدارة"))
        }
        if (!target.isActive) {
            return Result.failure(IllegalStateException("الحساب موقوف حالياً"))
        }
        preferencesManager.setCurrentUserId(userId)
        return Result.success(target)
    }

    suspend fun updateUser(user: UserEntity) {
        userDao.updateUser(user)
    }

    suspend fun resetUserPassword(user: UserEntity, newPassword: String): Result<Unit> {
        if (newPassword.length < 4) {
            return Result.failure(IllegalArgumentException("كلمة المرور يجب أن تكون 4 أحرف على الأقل"))
        }
        val salt = PasswordHasher.generateSalt()
        val hash = PasswordHasher.hashPassword(newPassword, salt)
        userDao.updateUser(user.copy(passwordSalt = salt, passwordHash = hash))
        return Result.success(Unit)
    }

    suspend fun deleteUser(userId: Long): Boolean {
        val all = userDao.observeAllUsers().first()
        if (all.size <= 1) return false
        userDao.deleteUserById(userId)
        val currentId = preferencesManager.currentUserId.first()
        if (currentId == userId) {
            val replacement = all.firstOrNull { it.id != userId && it.isActive && it.isApproved }
                ?: all.firstOrNull { it.id != userId }
            if (replacement != null) {
                preferencesManager.setCurrentUserId(replacement.id)
            }
        }
        return true
    }

    suspend fun updateWorkspacePolicies(policies: WorkspacePolicies) {
        preferencesManager.updateWorkspacePolicies(policies)
    }

    suspend fun updateMessagesAndStoriesPrivacy(messagesVisibility: String, storiesVisibility: String) {
        preferencesManager.setMessagesAndStoriesPrivacy(messagesVisibility, storiesVisibility)
    }

    // --- Revocable Invite Links ---

    fun generateInviteCode(prefix: String = "INV"): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val random = SecureRandom()
        val token = (1..6).map { alphabet[random.nextInt(alphabet.length)] }.joinToString("")
        return "MSF-$prefix-$token"
    }

    suspend fun createInviteLink(
        label: String,
        assignedRole: String,
        maxUses: Int,
        autoApprove: Boolean,
        createdBy: String
    ): InviteLinkEntity {
        val entity = InviteLinkEntity(
            code = generateInviteCode("INV"),
            label = label.trim().ifBlank { "دعوة انضمام ($assignedRole)" },
            assignedRole = assignedRole,
            maxUses = maxUses.coerceAtLeast(1),
            autoApprove = autoApprove,
            createdBy = createdBy
        )
        val id = inviteLinkDao.insertInviteLink(entity)
        return entity.copy(id = id)
    }

    suspend fun toggleInviteLinkRevoked(link: InviteLinkEntity) {
        inviteLinkDao.updateInviteLink(link.copy(isRevoked = !link.isRevoked))
    }

    suspend fun deleteInviteLink(id: Long) = inviteLinkDao.deleteById(id)

    // --- Admin Audit Logs ---

    suspend fun recordAudit(
        actorName: String,
        actionTitle: String,
        details: String,
        category: String = "إدارة"
    ) {
        auditLogDao.insertLog(
            AuditLogEntity(
                actorName = actorName,
                actionTitle = actionTitle,
                details = details,
                category = category
            )
        )
    }

    suspend fun clearAuditLogs() = auditLogDao.clearLogs()

    // --- Rooms & Meetings ---

    fun generateRoomCode(): String {
        val letters = "ABCDEFGHJKLMNPQRSTUVWXYZ"
        val digits = "23456789"
        val random = SecureRandom()
        val part1 = (1..4).map { digits[random.nextInt(digits.length)] }.joinToString("")
        val part2 = (1..3).map { letters[random.nextInt(letters.length)] }.joinToString("")
        return "MSF-$part1-$part2"
    }

    fun buildJitsiRoomName(roomCode: String): String {
        val sanitized = roomCode.replace(Regex("[^A-Za-z0-9]"), "")
        return "MadaSadaf_$sanitized"
    }

    fun buildJitsiUrl(
        jitsiRoomName: String,
        serverDomain: String = com.example.meeting.JitsiHtmlBuilder.DEFAULT_MEETING_SERVER_DOMAIN
    ): String {
        val cleanDomain = com.example.meeting.JitsiHtmlBuilder.normalizeMeetingDomain(serverDomain)
        return "https://$cleanDomain/$jitsiRoomName"
    }

    suspend fun setMeetingServerDomain(rawDomain: String) {
        preferencesManager.setMeetingServerDomain(rawDomain)
    }

    fun parseRoomInput(rawInput: String): Pair<String, String> {
        val trimmed = rawInput.trim()
        val knownHosts = listOf("meet.ffmuc.net/", "jitsi.riot.im/", "meet.guifi.net/", "meet.jit.si/")
        val matchedHost = knownHosts.firstOrNull { trimmed.contains(it, ignoreCase = true) }
        val fromUrl = when {
            matchedHost != null -> {
                val idx = trimmed.lowercase().indexOf(matchedHost)
                trimmed.substring(idx + matchedHost.length).substringBefore("?").substringBefore("#").trim('/')
            }
            trimmed.contains("room=", ignoreCase = true) -> {
                trimmed.substringAfter("room=").substringBefore("&").trim()
            }
            trimmed.startsWith("https://", ignoreCase = true) &&
                (trimmed.contains("/MadaSadaf_", ignoreCase = true) || trimmed.contains("/LiqaaMeeting_", ignoreCase = true)) -> {
                trimmed.substringAfterLast("/").substringBefore("?").substringBefore("#").trim('/')
            }
            else -> trimmed
        }
        val cleanCode = fromUrl
            .removePrefix("MadaSadaf_")
            .removePrefix("LiqaaMeeting_")
            .ifBlank { generateRoomCode() }
            .uppercase()
        val jitsiName = if (
            fromUrl.startsWith("MadaSadaf_", ignoreCase = true) ||
            fromUrl.startsWith("LiqaaMeeting_", ignoreCase = true) ||
            matchedHost != null
        ) {
            fromUrl.replace(Regex("[^A-Za-z0-9_-]"), "").ifBlank { buildJitsiRoomName(cleanCode) }
        } else {
            buildJitsiRoomName(cleanCode)
        }
        return cleanCode to jitsiName
    }

    suspend fun createOrScheduleMeeting(
        title: String,
        description: String,
        category: String,
        hostUserId: Long,
        hostName: String,
        scheduledAtMillis: Long,
        durationMinutes: Int,
        status: String,
        reminderEnabled: Boolean,
        customRoomCode: String? = null,
        channelId: Long = 0L,
        isStageBroadcast: Boolean = false
    ): MeetingEntity {
        val roomCode = customRoomCode?.trim()?.uppercase()?.ifBlank { generateRoomCode() }
            ?: generateRoomCode()
        val jitsiRoomName = buildJitsiRoomName(roomCode)
        val activeDomain = preferencesManager.meetingServerDomain.first()
        val meetingUrl = buildJitsiUrl(jitsiRoomName, activeDomain)
        val policies = preferencesManager.workspacePolicies.first()
        val defaultPass = if (policies.defaultRequirePasscode) {
            (1000..9999).random().toString()
        } else ""
        val entity = MeetingEntity(
            title = title.trim().ifBlank { "بث مَدَى سَدْف المباشر" },
            description = description.trim(),
            roomCode = roomCode,
            jitsiRoomName = jitsiRoomName,
            meetingUrl = meetingUrl,
            category = category,
            hostUserId = hostUserId,
            hostName = hostName,
            scheduledAtMillis = scheduledAtMillis,
            durationMinutes = durationMinutes,
            status = status,
            reminderEnabled = reminderEnabled,
            passcode = defaultPass,
            channelId = channelId,
            isStageBroadcast = isStageBroadcast
        )
        val id = meetingDao.insertMeeting(entity)
        return entity.copy(id = id)
    }

    suspend fun getOrCreateJoinedMeeting(
        rawInput: String,
        hostUserId: Long,
        hostName: String
    ): MeetingEntity {
        val (roomCode, jitsiName) = parseRoomInput(rawInput)
        val existing = meetingDao.getMeetingByRoomCode(roomCode)
        if (existing != null) {
            meetingDao.updateMeetingStatus(existing.roomCode, "مباشر")
            return existing.copy(status = "مباشر")
        }
        val activeDomain = preferencesManager.meetingServerDomain.first()
        val url = buildJitsiUrl(jitsiName, activeDomain)
        val entity = MeetingEntity(
            title = "غرفة اجتماع ($roomCode)",
            description = "انضمام مباشر عبر رمز الغرفة",
            roomCode = roomCode,
            jitsiRoomName = jitsiName,
            meetingUrl = url,
            category = "اجتماع",
            hostUserId = hostUserId,
            hostName = hostName,
            scheduledAtMillis = System.currentTimeMillis(),
            durationMinutes = 60,
            status = "مباشر",
            reminderEnabled = false
        )
        val id = meetingDao.insertMeeting(entity)
        return entity.copy(id = id)
    }

    suspend fun updateMeetingStatus(roomCode: String, status: String) {
        meetingDao.updateMeetingStatus(roomCode, status)
    }

    suspend fun updateMeetingPasscode(roomCode: String, passcode: String) {
        meetingDao.updateMeetingPasscode(roomCode, passcode)
    }

    suspend fun deleteMeeting(id: Long) {
        meetingDao.deleteMeetingById(id)
    }

    // --- Polls, Q&A, Notes, Chat ---

    suspend fun createPoll(
        roomCode: String,
        question: String,
        options: List<String>,
        createdBy: String
    ) {
        val cleanOpts = options.map { it.trim().replace("|", "-") }.filter { it.isNotBlank() }
        if (question.isBlank() || cleanOpts.size < 2) return
        pollDao.insertPoll(
            PollEntity(
                roomCode = roomCode,
                question = question.trim(),
                optionsJoined = cleanOpts.joinToString("|"),
                votesJoined = List(cleanOpts.size) { 0 }.joinToString("|"),
                createdBy = createdBy
            )
        )
    }

    suspend fun votePoll(poll: PollEntity, optionIndex: Int) {
        if (poll.isClosed) return
        val counts = poll.votesJoined.split("|").map { it.toIntOrNull() ?: 0 }.toMutableList()
        if (optionIndex in counts.indices) {
            counts[optionIndex] = counts[optionIndex] + 1
            pollDao.updatePoll(poll.copy(votesJoined = counts.joinToString("|")))
        }
    }

    suspend fun togglePollClosed(poll: PollEntity) {
        pollDao.updatePoll(poll.copy(isClosed = !poll.isClosed))
    }

    suspend fun addQuestion(roomCode: String, authorName: String, text: String) {
        if (text.isBlank()) return
        questionDao.insertQuestion(
            MeetingQuestionEntity(
                roomCode = roomCode,
                authorName = authorName,
                questionText = text.trim()
            )
        )
    }

    suspend fun upvoteQuestion(q: MeetingQuestionEntity) {
        questionDao.updateQuestion(q.copy(upvotes = q.upvotes + 1))
    }

    suspend fun toggleQuestionAnswered(q: MeetingQuestionEntity) {
        questionDao.updateQuestion(q.copy(isAnswered = !q.isAnswered))
    }

    suspend fun addNote(
        roomCode: String,
        content: String,
        isActionItem: Boolean,
        assigneeName: String,
        authorName: String
    ) {
        if (content.isBlank()) return
        noteDao.insertNote(
            MeetingNoteEntity(
                roomCode = roomCode,
                content = content.trim(),
                isActionItem = isActionItem,
                assigneeName = assigneeName.trim(),
                authorName = authorName
            )
        )
    }

    suspend fun toggleNoteCompleted(note: MeetingNoteEntity) {
        noteDao.updateNote(note.copy(isCompleted = !note.isCompleted))
    }

    suspend fun deleteNote(id: Long) {
        noteDao.deleteNoteById(id)
    }

    suspend fun saveChatMessage(
        roomCode: String,
        senderName: String,
        senderRole: String,
        content: String,
        isLocalUser: Boolean
    ) {
        if (content.isBlank()) return
        chatDao.insertMessage(
            ChatMessageEntity(
                roomCode = roomCode,
                senderName = senderName,
                senderRole = senderRole,
                content = content.trim(),
                isLocalUser = isLocalUser
            )
        )
    }

    suspend fun addNotificationRecord(title: String, body: String, roomCode: String? = null) {
        notificationDao.insertNotification(
            NotificationEntity(
                title = title,
                body = body,
                roomCode = roomCode
            )
        )
    }

    suspend fun markAllNotificationsRead() = notificationDao.markAllRead()

    suspend fun clearAllNotifications() = notificationDao.clearAll()

    suspend fun setThemeMode(mode: ThemeMode) = preferencesManager.setThemeMode(mode)

    suspend fun setNotificationsEnabled(enabled: Boolean) =
        preferencesManager.setNotificationsEnabled(enabled)

    // --- Channels & Groups ---

    suspend fun createChannel(
        name: String,
        description: String,
        category: String,
        folderTag: String = category,
        isPrivate: Boolean,
        isBroadcastOnly: Boolean = false,
        slowModeSeconds: Int = 0,
        createdBy: String,
        handle: String = "",
        spaceType: String = ""
    ): Long {
        val resolvedSpaceType = spaceType.ifBlank {
            when {
                isBroadcastOnly || category == "تدريب" || category == "بث" -> "قناة تدريس"
                category == "فريق" || category == "مجموعات" -> "مجموعة نقاش"
                else -> "عامة"
            }
        }
        val cleanHandle = handle.trim()
            .removePrefix("@")
            .lowercase()
            .replace(Regex("[^a-z0-9_]"), "")
            .ifBlank {
                if (!isPrivate) "msf_${(1000..9999).random()}" else ""
            }
        return channelDao.insertChannel(
            ChannelEntity(
                name = name.trim(),
                description = description.trim(),
                category = category,
                folderTag = folderTag.ifBlank { resolvedSpaceType },
                isPrivate = isPrivate,
                isBroadcastOnly = isBroadcastOnly,
                slowModeSeconds = slowModeSeconds,
                inviteCode = generateInviteCode("MSF"),
                handle = cleanHandle,
                spaceType = resolvedSpaceType,
                createdBy = createdBy
            )
        )
    }

    suspend fun updateChannel(channel: ChannelEntity) = channelDao.updateChannel(channel)

    suspend fun deleteChannel(id: Long) = channelDao.deleteChannelById(id)

    suspend fun incrementChannelViews(channelId: Long) = channelPostDao.incrementChannelViews(channelId)

    suspend fun addChannelPost(
        channelId: Long,
        authorName: String,
        authorRole: String,
        content: String,
        attachedFileId: Long? = null,
        attachedFileName: String? = null,
        linkedRoomCode: String? = null,
        voiceNotePath: String? = null,
        voiceDurationSec: Long = 0L,
        isPinned: Boolean = false,
        isSilent: Boolean = false
    ) {
        if (content.isBlank() && attachedFileName == null && linkedRoomCode == null && voiceNotePath == null) return
        channelPostDao.insertPost(
            ChannelPostEntity(
                channelId = channelId,
                authorName = authorName,
                authorRole = authorRole,
                content = content.trim(),
                attachedFileId = attachedFileId,
                attachedFileName = attachedFileName,
                linkedRoomCode = linkedRoomCode,
                voiceNotePath = voiceNotePath,
                voiceDurationSec = voiceDurationSec,
                isPinned = isPinned,
                isSilent = isSilent,
                viewsCount = 1
            )
        )
    }

    suspend fun togglePinChannelPost(post: ChannelPostEntity) {
        channelPostDao.updatePost(post.copy(isPinned = !post.isPinned))
    }

    suspend fun reactToChannelPost(post: ChannelPostEntity, emoji: String) {
        val map = LinkedHashMap<String, Int>()
        if (post.reactionsSummary.isNotBlank()) {
            post.reactionsSummary.split("|").forEach { entry ->
                val parts = entry.split(":")
                if (parts.size == 2) {
                    map[parts[0]] = parts[1].toIntOrNull() ?: 0
                }
            }
        }
        map[emoji] = (map[emoji] ?: 0) + 1
        val serialized = map.entries.joinToString("|") { "${it.key}:${it.value}" }
        channelPostDao.updatePost(post.copy(reactionsSummary = serialized, likesCount = post.likesCount + 1))
    }

    suspend fun likeChannelPost(postId: Long) = channelPostDao.incrementLikes(postId)

    suspend fun deleteChannelPost(postId: Long) = channelPostDao.deletePostById(postId)

    // --- Personal Saved Messages ---

    suspend fun savePersonalBookmark(
        userId: Long,
        title: String,
        content: String,
        sourceLabel: String = "ملاحظة شخصية",
        attachedFileId: Long? = null,
        linkedRoomCode: String? = null
    ) {
        if (content.isBlank() && title.isBlank()) return
        savedMessageDao.insertSavedMessage(
            SavedMessageEntity(
                userId = userId,
                title = title.trim().ifBlank { "رسالة محفوظة" },
                content = content.trim(),
                sourceLabel = sourceLabel,
                attachedFileId = attachedFileId,
                linkedRoomCode = linkedRoomCode
            )
        )
    }

    suspend fun deleteSavedMessage(id: Long) = savedMessageDao.deleteSavedMessageById(id)

    // --- Library & Recordings ---

    suspend fun addLibraryFile(file: LibraryFileEntity): Long =
        libraryFileDao.insertFile(file)

    suspend fun getLibraryFileById(id: Long) = libraryFileDao.getFileById(id)

    suspend fun deleteLibraryFile(id: Long) = libraryFileDao.deleteFileById(id)

    suspend fun saveRecording(recording: RecordingEntity): Long =
        recordingDao.insertRecording(recording)

    suspend fun deleteRecording(id: Long) = recordingDao.deleteRecordingById(id)

    // --- Social Following, 1-on-1 Direct Messaging & Direct Audio/Video Calls ---

    fun buildConversationKey(userA: Long, userB: Long): String {
        val minId = minOf(userA, userB)
        val maxId = maxOf(userA, userB)
        return "${minId}_${maxId}"
    }

    fun observeFollowingIds(userId: Long): Flow<List<Long>> =
        userFollowDao.observeFollowingIds(userId)

    fun observeFollowerIds(userId: Long): Flow<List<Long>> =
        userFollowDao.observeFollowerIds(userId)

    suspend fun toggleFollow(followerId: Long, followingId: Long): Boolean {
        if (followerId == followingId) return false
        return if (userFollowDao.isFollowing(followerId, followingId)) {
            userFollowDao.deleteFollow(followerId, followingId)
            false
        } else {
            userFollowDao.insertFollow(UserFollowEntity(followerId = followerId, followingId = followingId))
            true
        }
    }

    fun observeDirectConversation(userA: Long, userB: Long): Flow<List<DirectMessageEntity>> =
        directMessageDao.observeConversation(buildConversationKey(userA, userB))

    fun observeAllDirectMessagesForUser(userId: Long): Flow<List<DirectMessageEntity>> =
        directMessageDao.observeAllForUser(userId)

    fun observeUnreadDirectMessagesCount(userId: Long): Flow<Int> =
        directMessageDao.observeUnreadCountForUser(userId)

    fun observeChatThreadSettings(userId: Long): Flow<List<ChatThreadSettingEntity>> =
        chatThreadSettingDao.observeSettingsForUser(userId)

    suspend fun getChatThreadSetting(userId: Long, peerId: Long): ChatThreadSettingEntity? =
        chatThreadSettingDao.getSetting(userId, peerId)

    suspend fun computeDisappearingExpiryMillis(userId: Long, peerId: Long): Long {
        val setting = chatThreadSettingDao.getSetting(userId, peerId) ?: return 0L
        return if (setting.disappearingDurationMillis > 0L) {
            System.currentTimeMillis() + setting.disappearingDurationMillis
        } else {
            0L
        }
    }

    suspend fun togglePinConversation(userId: Long, peerId: Long): Boolean {
        val current = chatThreadSettingDao.getSetting(userId, peerId)
        val nextPinned = !(current?.isPinned ?: false)
        chatThreadSettingDao.upsertSetting(
            (current ?: ChatThreadSettingEntity(userId = userId, peerId = peerId)).copy(
                isPinned = nextPinned,
                isArchived = if (nextPinned) false else (current?.isArchived ?: false),
                updatedAtMillis = System.currentTimeMillis()
            )
        )
        return nextPinned
    }

    suspend fun toggleArchiveConversation(userId: Long, peerId: Long): Boolean {
        val current = chatThreadSettingDao.getSetting(userId, peerId)
        val nextArchived = !(current?.isArchived ?: false)
        chatThreadSettingDao.upsertSetting(
            (current ?: ChatThreadSettingEntity(userId = userId, peerId = peerId)).copy(
                isArchived = nextArchived,
                isPinned = if (nextArchived) false else (current?.isPinned ?: false),
                updatedAtMillis = System.currentTimeMillis()
            )
        )
        return nextArchived
    }

    suspend fun setConversationFolder(userId: Long, peerId: Long, folderTag: String) {
        val normalized = if (folderTag in listOf("عام", "الأصدقاء", "العمل")) folderTag else "عام"
        val current = chatThreadSettingDao.getSetting(userId, peerId)
        chatThreadSettingDao.upsertSetting(
            (current ?: ChatThreadSettingEntity(userId = userId, peerId = peerId)).copy(
                folderTag = normalized,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun setDisappearingTimer(userId: Long, peerId: Long, durationMillis: Long) {
        val safeDuration = durationMillis.coerceAtLeast(0L)
        val current = chatThreadSettingDao.getSetting(userId, peerId)
        chatThreadSettingDao.upsertSetting(
            (current ?: ChatThreadSettingEntity(userId = userId, peerId = peerId)).copy(
                disappearingDurationMillis = safeDuration,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun purgeExpiredDirectMessages() {
        directMessageDao.deleteExpiredMessages(System.currentTimeMillis())
    }

    suspend fun sendDirectMessage(
        senderId: Long,
        receiverId: Long,
        senderName: String,
        content: String,
        messageType: String = "text",
        voiceNotePath: String? = null,
        voiceDurationSec: Long = 0L,
        attachedFileId: Long? = null,
        attachedFileName: String? = null,
        callRoomCode: String? = null,
        isVideoCall: Boolean = false,
        replyToMessageId: Long? = null,
        replyToSenderName: String? = null,
        replyToSnippet: String? = null,
        expiresAtMillis: Long? = null
    ): Long {
        val key = buildConversationKey(senderId, receiverId)
        val resolvedExpiry = expiresAtMillis ?: computeDisappearingExpiryMillis(senderId, receiverId)
        return directMessageDao.insertMessage(
            DirectMessageEntity(
                conversationKey = key,
                senderId = senderId,
                receiverId = receiverId,
                senderName = senderName,
                content = content.trim(),
                messageType = messageType,
                voiceNotePath = voiceNotePath,
                voiceDurationSec = voiceDurationSec,
                attachedFileId = attachedFileId,
                attachedFileName = attachedFileName,
                callRoomCode = callRoomCode,
                isVideoCall = isVideoCall,
                isRead = senderId == receiverId,
                replyToMessageId = replyToMessageId,
                replyToSenderName = replyToSenderName,
                replyToSnippet = replyToSnippet?.take(140),
                expiresAtMillis = resolvedExpiry
            )
        )
    }

    suspend fun reactToDirectMessage(msg: DirectMessageEntity, emoji: String) {
        val map = LinkedHashMap<String, Int>()
        if (msg.reactionsSummary.isNotBlank()) {
            msg.reactionsSummary.split("|").forEach { entry ->
                val parts = entry.split(":")
                if (parts.size == 2) {
                    map[parts[0]] = parts[1].toIntOrNull() ?: 0
                }
            }
        }
        map[emoji] = (map[emoji] ?: 0) + 1
        val serialized = map.entries.joinToString("|") { "${it.key}:${it.value}" }
        directMessageDao.updateMessage(msg.copy(reactionsSummary = serialized))
    }

    suspend fun editDirectMessage(msg: DirectMessageEntity, newContent: String) {
        val trimmed = newContent.trim()
        if (trimmed.isBlank()) return
        directMessageDao.updateMessage(msg.copy(content = trimmed, isEdited = true))
    }

    suspend fun markConversationRead(userId: Long, peerId: Long) {
        directMessageDao.markConversationRead(buildConversationKey(userId, peerId), userId)
    }

    suspend fun deleteDirectMessage(id: Long) = directMessageDao.deleteMessageById(id)

    suspend fun mergeCloudDirectMessages(
        cloudMessages: List<com.example.data.cloud.CloudDirectMessage>,
        myUid: String,
        myLocalUserId: Long,
        voiceCacheDir: java.io.File? = null
    ): List<DirectMessageEntity> {
        if (myLocalUserId <= 0L || cloudMessages.isEmpty()) return emptyList()
        val now = System.currentTimeMillis()
        directMessageDao.deleteExpiredMessages(now)

        val localUsers = userDao.observeAllUsers().first().toMutableList()
        val existingMessages = directMessageDao.observeAllForUser(myLocalUserId).first()
        val existingFingerprints = existingMessages.map {
            "${it.senderId}|${it.receiverId}|${it.messageType}|${it.content.trim()}|${it.callRoomCode.orEmpty()}"
        }.toMutableSet()

        suspend fun resolveLocalUserId(uid: String, fallbackName: String): Long {
            if (uid == myUid) return myLocalUserId
            val syntheticEmail = "cloud_${uid.take(24).lowercase()}@liqaa.cloud"
            val matched = localUsers.firstOrNull { u ->
                u.email.equals(syntheticEmail, ignoreCase = true) ||
                    u.email.removePrefix("cloud_").substringBefore("@").equals(uid, ignoreCase = true)
            }
            if (matched != null) return matched.id
            val salt = PasswordHasher.generateSalt()
            val createdId = userDao.insertUser(
                UserEntity(
                    fullName = fallbackName.ifBlank { "عضو مَدَى سَدْف" },
                    username = "u_${uid.take(10).lowercase()}",
                    email = syntheticEmail,
                    phone = "",
                    passwordHash = PasswordHasher.hashPassword(uid.take(16).ifBlank { "cloud_dm" }, salt),
                    passwordSalt = salt,
                    role = "مشارك",
                    department = "أعضاء مَدَى سَدْف",
                    avatarColorIndex = (uid.hashCode() and 0x7FFFFFFF) % 6,
                    statusEmoji = "🟢",
                    statusText = "متصل عبر السحابة"
                )
            )
            userDao.getUserById(createdId)?.let { localUsers.add(it) }
            return createdId
        }

        val newlyInsertedIncoming = mutableListOf<DirectMessageEntity>()
        cloudMessages.forEach { cm ->
            if (cm.expiresAtMillis > 0L && cm.expiresAtMillis <= now) return@forEach
            if (cm.senderUid.isBlank() || cm.receiverUid.isBlank()) return@forEach
            val senderLocalId = resolveLocalUserId(cm.senderUid, cm.senderName)
            val receiverLocalId = resolveLocalUserId(cm.receiverUid, "عضو مَدَى سَدْف")
            val fingerprint = "$senderLocalId|$receiverLocalId|${cm.messageType}|${cm.content.trim()}|${cm.callRoomCode.orEmpty()}"
            if (fingerprint in existingFingerprints) return@forEach
            existingFingerprints.add(fingerprint)

            val decodedVoicePath = if (!cm.voiceAudioBase64.isNullOrBlank() && voiceCacheDir != null) {
                com.example.media.VoiceNoteCodec.decodeBase64ToFile(
                    cacheDir = voiceCacheDir,
                    key = cm.id.ifBlank { "${cm.senderUid}_${cm.createdAt?.seconds ?: now}" },
                    base64Payload = cm.voiceAudioBase64
                )
            } else {
                null
            }

            val entity = DirectMessageEntity(
                conversationKey = buildConversationKey(senderLocalId, receiverLocalId),
                senderId = senderLocalId,
                receiverId = receiverLocalId,
                senderName = cm.senderName.ifBlank { "عضو مَدَى سَدْف" },
                content = cm.content.trim(),
                messageType = cm.messageType.ifBlank { "text" },
                attachedFileName = cm.attachedFileName,
                voiceNotePath = decodedVoicePath,
                voiceDurationSec = cm.voiceDurationSec,
                callRoomCode = cm.callRoomCode,
                isVideoCall = cm.videoCall,
                isRead = cm.read || senderLocalId == myLocalUserId,
                replyToSnippet = cm.replyToSnippet?.take(140),
                reactionsSummary = cm.reactionsSummary.orEmpty(),
                isEdited = cm.edited,
                expiresAtMillis = cm.expiresAtMillis,
                createdAtMillis = cm.createdAt?.toDate()?.time ?: now
            )
            val insertedId = directMessageDao.insertMessage(entity)
            if (senderLocalId != myLocalUserId && receiverLocalId == myLocalUserId) {
                newlyInsertedIncoming.add(entity.copy(id = insertedId))
            }
        }
        return newlyInsertedIncoming
    }

    fun observeCallLogsForUser(userId: Long): Flow<List<CallLogEntity>> =
        callLogDao.observeCallsForUser(userId)

    suspend fun saveCallLog(call: CallLogEntity): Long = callLogDao.insertCall(call)

    suspend fun deleteCallLog(id: Long) = callLogDao.deleteCallById(id)

    // --- Profile, Privacy, Security, Appearance, Sessions & Support ---

    suspend fun updateExtendedUserProfile(
        user: UserEntity,
        fullName: String,
        username: String,
        department: String,
        phone: String,
        bio: String,
        statusEmoji: String,
        statusText: String,
        customLabel: String,
        avatarColorIndex: Int
    ) {
        val cleanHandle = username.trim().removePrefix("@").replace(" ", "").lowercase()
        val fingerprint = user.e2eKeyFingerprint.ifBlank {
            ChatCryptoHelper.buildKeyFingerprintHex("${user.id}:${user.email}:${user.passwordSalt}")
        }
        userDao.updateUser(
            user.copy(
                fullName = fullName.trim().ifBlank { user.fullName },
                username = cleanHandle,
                department = department.trim().ifBlank { user.department },
                phone = phone.trim(),
                bio = bio.trim(),
                statusEmoji = statusEmoji.ifBlank { "🟢" },
                statusText = statusText.trim().ifBlank { "متاح للتواصل" },
                customLabel = customLabel.trim(),
                avatarColorIndex = avatarColorIndex.coerceIn(0, 5),
                e2eKeyFingerprint = fingerprint
            )
        )
    }

    suspend fun updateUserPrivacy(
        user: UserEntity,
        phoneVisibility: String,
        lastSeenVisibility: String,
        callsVisibility: String,
        groupInviteVisibility: String
    ) {
        userDao.updateUser(
            user.copy(
                phoneVisibility = phoneVisibility,
                lastSeenVisibility = lastSeenVisibility,
                callsVisibility = callsVisibility,
                groupInviteVisibility = groupInviteVisibility
            )
        )
    }

    suspend fun updateTwoStepVerification(
        user: UserEntity,
        enabled: Boolean,
        hint: String
    ) {
        val fingerprint = user.e2eKeyFingerprint.ifBlank {
            ChatCryptoHelper.buildKeyFingerprintHex("${user.id}:${user.email}:${user.passwordSalt}")
        }
        userDao.updateUser(
            user.copy(
                twoStepEnabled = enabled,
                twoStepHint = hint.trim(),
                e2eKeyFingerprint = fingerprint
            )
        )
        recordAudit(
            actorName = user.fullName,
            actionTitle = if (enabled) "تفعيل التحقق بخطوتين (2FA)" else "إيقاف التحقق بخطوتين",
            details = if (enabled) "تم تفعيل حماية الحساب بخطوتين مع تلميح أمان" else "تم تعطيل التحقق بخطوتين",
            category = "أمان"
        )
    }

    suspend fun regenerateEncryptionFingerprint(user: UserEntity): String {
        val freshSeed = "${user.id}:${user.email}:${PasswordHasher.generateSalt()}"
        val fingerprint = ChatCryptoHelper.buildKeyFingerprintHex(freshSeed)
        userDao.updateUser(user.copy(e2eKeyFingerprint = fingerprint))
        recordAudit(
            actorName = user.fullName,
            actionTitle = "تحديث مفتاح التشفير الشخصي",
            details = "تم تدوير بصمة التشفير الطرفي للحساب بنجاح",
            category = "أمان"
        )
        return fingerprint
    }

    suspend fun updateAppearance(
        palette: AccentPalette? = null,
        fontScale: Float? = null,
        highContrast: Boolean? = null,
        compactChatDensity: Boolean? = null
    ) = preferencesManager.updateAppearance(palette, fontScale, highContrast, compactChatDensity)

    suspend fun setAppLockPin(pin: String) = preferencesManager.setAppLockPin(pin)

    suspend fun disableAppLock() = preferencesManager.disableAppLock()

    suspend fun setEncryptPrivateChats(enabled: Boolean) = preferencesManager.setEncryptPrivateChats(enabled)

    suspend fun setScreenPrivacyEnabled(enabled: Boolean) = preferencesManager.setScreenPrivacyEnabled(enabled)

    fun observeActiveSessions(userId: Long): Flow<List<ActiveSessionEntity>> =
        activeSessionDao.observeSessionsForUser(userId)

    suspend fun ensureCurrentDeviceSession(userId: Long, deviceName: String) {
        if (userId <= 0L) return
        if (activeSessionDao.countSessionsForUser(userId) == 0) {
            activeSessionDao.insertSession(
                ActiveSessionEntity(
                    userId = userId,
                    deviceName = deviceName,
                    platform = "Android (الجهاز الحالي)",
                    isCurrentDevice = true
                )
            )
        }
    }

    suspend fun registerConnectedSession(userId: Long, deviceName: String, platform: String) {
        activeSessionDao.insertSession(
            ActiveSessionEntity(
                userId = userId,
                deviceName = deviceName,
                platform = platform,
                isCurrentDevice = false
            )
        )
    }

    suspend fun terminateSession(sessionId: Long) = activeSessionDao.terminateSessionById(sessionId)

    suspend fun terminateOtherSessions(userId: Long) = activeSessionDao.terminateOtherSessions(userId)

    fun observeSupportTicketsForUser(userId: Long): Flow<List<SupportTicketEntity>> =
        supportTicketDao.observeTicketsForUser(userId)

    suspend fun createSupportTicket(
        user: UserEntity,
        subject: String,
        category: String,
        message: String
    ): Long {
        return supportTicketDao.insertTicket(
            SupportTicketEntity(
                userId = user.id,
                userName = user.fullName,
                subject = subject.trim(),
                category = category,
                message = message.trim(),
                status = "مفتوحة"
            )
        )
    }

    suspend fun replySupportTicket(ticket: SupportTicketEntity, reply: String, newStatus: String) {
        supportTicketDao.updateTicket(
            ticket.copy(
                adminReply = reply.trim(),
                status = newStatus
            )
        )
    }

    suspend fun deleteSupportTicket(id: Long) = supportTicketDao.deleteTicketById(id)

    // --- Cloud Firestore Hydration Helpers ---

    suspend fun upsertCloudSignedInUser(
        uid: String,
        fullName: String,
        username: String,
        email: String,
        department: String,
        role: String,
        avatarColorIndex: Int,
        bio: String,
        statusEmoji: String,
        statusText: String,
        customLabel: String
    ): UserEntity {
        val cleanEmail = email.trim().lowercase().ifBlank { "$uid@madasadaf.cloud" }
        val isOwnerDeveloper = cleanEmail.equals("skandar.iraqi@gmail.com", ignoreCase = true)
        val effectiveRole = if (isOwnerDeveloper) "مدير" else role.ifBlank { "مشارك" }
        val existing = userDao.getUserByEmail(cleanEmail)
        val isPriv = isOwnerDeveloper || effectiveRole == "مدير" || effectiveRole == "مشرف"
        val isTrainer = effectiveRole == "مدرب"
        return if (existing != null) {
            val updated = existing.copy(
                fullName = fullName.ifBlank { existing.fullName },
                username = username.ifBlank { existing.username },
                department = department.ifBlank { if (isOwnerDeveloper) "الإدارة العليا والتطوير" else existing.department },
                role = effectiveRole,
                bio = bio.ifBlank { existing.bio },
                statusEmoji = statusEmoji.ifBlank { if (isOwnerDeveloper) "🛡️" else existing.statusEmoji },
                statusText = statusText.ifBlank { if (isOwnerDeveloper) "المدير العام والمطور" else existing.statusText },
                customLabel = customLabel.ifBlank { if (isOwnerDeveloper) "المدير العام والمطور" else existing.customLabel },
                isActive = true,
                isApproved = true,
                canCreateMeetings = true,
                canBroadcastChannels = isPriv || isTrainer || existing.canBroadcastChannels,
                canManageFiles = isPriv || isTrainer || existing.canManageFiles,
                canModerateChat = isPriv || existing.canModerateChat
            )
            userDao.updateUser(updated)
            preferencesManager.setCurrentUserId(updated.id)
            updated
        } else {
            val salt = PasswordHasher.generateSalt()
            val hash = PasswordHasher.hashPassword(uid.take(16).ifBlank { "google_auth" }, salt)
            val created = UserEntity(
                fullName = fullName.ifBlank { if (isOwnerDeveloper) "المدير العام المطور" else "مستخدم مَدَى سَدْف" },
                username = username.ifBlank { cleanEmail.substringBefore("@") },
                email = cleanEmail,
                bio = bio,
                passwordHash = hash,
                passwordSalt = salt,
                role = effectiveRole,
                department = department.ifBlank { if (isOwnerDeveloper) "الإدارة العليا والتطوير" else "أعضاء مَدَى سَدْف" },
                avatarColorIndex = avatarColorIndex.coerceIn(0, 5),
                isActive = true,
                isApproved = true,
                canCreateMeetings = true,
                canBroadcastChannels = isPriv || isTrainer,
                canManageFiles = isPriv || isTrainer,
                canModerateChat = isPriv,
                statusEmoji = statusEmoji.ifBlank { if (isOwnerDeveloper) "🛡️" else "🟢" },
                statusText = statusText.ifBlank { if (isOwnerDeveloper) "المدير العام والمطور" else "متصل عبر السحابة" },
                customLabel = customLabel.ifBlank { if (isOwnerDeveloper) "المدير العام والمطور" else "" }
            )
            val id = userDao.insertUser(created)
            preferencesManager.setCurrentUserId(id)
            created.copy(id = id)
        }
    }

    suspend fun mergeCloudMeetings(cloudMeetings: List<com.example.data.cloud.CloudMeeting>, hostUserId: Long) {
        cloudMeetings.forEach { cm ->
            if (cm.roomCode.isBlank()) return@forEach
            val existing = meetingDao.getMeetingByRoomCode(cm.roomCode)
            if (existing == null) {
                meetingDao.insertMeeting(
                    MeetingEntity(
                        title = cm.title.ifBlank { "اجتماع سحابي" },
                        description = cm.description,
                        roomCode = cm.roomCode,
                        jitsiRoomName = cm.jitsiRoomName.ifBlank { buildJitsiRoomName(cm.roomCode) },
                        meetingUrl = cm.meetingUrl.ifBlank { buildJitsiUrl(buildJitsiRoomName(cm.roomCode)) },
                        category = cm.category.ifBlank { "اجتماع" },
                        hostUserId = hostUserId,
                        hostName = cm.hostName.ifBlank { "مضيف مَدَى سَدْف" },
                        scheduledAtMillis = cm.scheduledAtMillis.coerceAtLeast(System.currentTimeMillis()),
                        durationMinutes = cm.durationMinutes.coerceIn(5, 1440),
                        status = cm.status.ifBlank { "قادم" },
                        reminderEnabled = cm.reminderEnabled,
                        passcode = cm.passcode
                    )
                )
            } else if (existing.status != cm.status || existing.passcode != cm.passcode) {
                meetingDao.updateMeetingStatus(existing.roomCode, cm.status.ifBlank { existing.status })
                if (cm.passcode.isNotBlank()) {
                    meetingDao.updateMeetingPasscode(existing.roomCode, cm.passcode)
                }
            }
        }
    }

    suspend fun mergeCloudChannels(cloudChannels: List<com.example.data.cloud.CloudChannel>) {
        val localChannels = channelDao.observeAllChannels().first()
        val existingInvites = localChannels.map { it.inviteCode }.toSet()
        val existingNames = localChannels.map { it.name.trim() }.toSet()
        cloudChannels.forEach { cc ->
            if (cc.name.isBlank()) return@forEach
            if (cc.inviteCode !in existingInvites && cc.name.trim() !in existingNames) {
                channelDao.insertChannel(
                    ChannelEntity(
                        name = cc.name,
                        description = cc.description,
                        category = cc.category.ifBlank { "عام" },
                        folderTag = cc.folderTag.ifBlank { "عام" },
                        isPrivate = cc.privateChannel,
                        isBroadcastOnly = cc.broadcastOnly,
                        slowModeSeconds = cc.slowModeSeconds,
                        inviteCode = cc.inviteCode.ifBlank { generateInviteCode("CHN") },
                        createdBy = cc.createdBy.ifBlank { "مستخدم سحابي" }
                    )
                )
            }
        }
    }

    suspend fun mergeCloudPublicProfiles(profiles: List<com.example.data.cloud.CloudPublicProfile>) {
        val localUsers = userDao.observeAllUsers().first()
        val byEmail = localUsers.associateBy { it.email.lowercase() }.toMutableMap()
        val byUsername = localUsers.filter { it.username.isNotBlank() }.associateBy { it.username.lowercase() }.toMutableMap()
        profiles.forEach { p ->
            if (p.uid.isBlank() || p.fullName.isBlank()) return@forEach
            val syntheticEmail = "cloud_${p.uid.take(24).lowercase()}@liqaa.cloud"
            val handle = p.username.lowercase()
            val existing = byEmail[syntheticEmail] ?: if (handle.isNotBlank()) byUsername[handle] else null
            if (existing == null) {
                val salt = PasswordHasher.generateSalt()
                val hash = PasswordHasher.hashPassword(p.uid.take(16), salt)
                val inserted = UserEntity(
                    fullName = p.fullName,
                    username = handle.ifBlank { "u_${p.uid.take(6)}" },
                    email = syntheticEmail,
                    bio = p.bio,
                    passwordHash = hash,
                    passwordSalt = salt,
                    role = p.role.ifBlank { "مشارك" },
                    department = p.department.ifBlank { "أعضاء مَدَى سَدْف" },
                    avatarColorIndex = p.avatarColorIndex.coerceIn(0, 5),
                    isActive = p.active,
                    isApproved = true,
                    statusEmoji = p.statusEmoji.ifBlank { "🟢" },
                    statusText = p.statusText.ifBlank { "متصل الآن" },
                    customLabel = p.customLabel
                )
                userDao.insertUser(inserted)
                byEmail[syntheticEmail] = inserted
                if (inserted.username.isNotBlank()) byUsername[inserted.username.lowercase()] = inserted
            } else {
                val nextEmoji = p.statusEmoji.ifBlank { existing.statusEmoji }
                val nextText = p.statusText.ifBlank { existing.statusText }
                val nextName = p.fullName.ifBlank { existing.fullName }
                val nextBio = p.bio.ifBlank { existing.bio }
                val nextDept = p.department.ifBlank { existing.department }
                val nextLabel = p.customLabel.ifBlank { existing.customLabel }
                val nextRole = p.role.ifBlank { existing.role }
                val nextAvatar = p.avatarColorIndex.coerceIn(0, 5)
                if (
                    existing.statusEmoji != nextEmoji ||
                    existing.statusText != nextText ||
                    existing.fullName != nextName ||
                    existing.bio != nextBio ||
                    existing.department != nextDept ||
                    existing.customLabel != nextLabel ||
                    existing.role != nextRole ||
                    existing.avatarColorIndex != nextAvatar ||
                    existing.isActive != p.active
                ) {
                    val updated = existing.copy(
                        fullName = nextName,
                        bio = nextBio,
                        department = nextDept,
                        role = nextRole,
                        avatarColorIndex = nextAvatar,
                        isActive = p.active,
                        statusEmoji = nextEmoji,
                        statusText = nextText,
                        customLabel = nextLabel
                    )
                    userDao.updateUser(updated)
                    byEmail[existing.email.lowercase()] = updated
                    if (updated.username.isNotBlank()) byUsername[updated.username.lowercase()] = updated
                }
            }
        }
    }

    // --- Password Recovery (Self-Service for Local Accounts) ---
    suspend fun recoverLocalPassword(
        identifier: String,
        verificationValue: String,
        newPassword: String
    ): Result<UserEntity> {
        val cleanId = identifier.trim().lowercase()
        val cleanVerify = verificationValue.trim()
        if (cleanId.isBlank() || newPassword.length < 4) {
            return Result.failure(IllegalArgumentException("يرجى إدخال البريد/اسم المستخدم وكلمة مرور جديدة (4 أحرف فأكثر)"))
        }
        val user = if (cleanId.contains("@") && !cleanId.startsWith("@")) {
            userDao.getUserByEmail(cleanId)
        } else {
            userDao.getUserByUsername(cleanId.removePrefix("@")) ?: userDao.getUserByEmail(cleanId)
        } ?: return Result.failure(IllegalArgumentException("لم يتم العثور على حساب مطابق لهذا البريد أو المعرّف"))

        // Verify phone match (if registered) or 2FA hint match (if enabled) or matching email confirmation
        val phoneMatches = user.phone.isNotBlank() &&
            cleanVerify.isNotBlank() &&
            (user.phone.filter(Char::isDigit).endsWith(cleanVerify.filter(Char::isDigit)) && cleanVerify.filter(Char::isDigit).length >= 4)
        val hintMatches = user.twoStepEnabled &&
            user.twoStepHint.isNotBlank() &&
            cleanVerify.equals(user.twoStepHint.trim(), ignoreCase = true)
        val emailConfirmMatches = user.phone.isBlank() &&
            (!user.twoStepEnabled || user.twoStepHint.isBlank()) &&
            cleanVerify.equals(user.email, ignoreCase = true)

        if (!phoneMatches && !hintMatches && !emailConfirmMatches) {
            val expectedMsg = when {
                user.phone.isNotBlank() -> "يرجى إدخال آخر 4 أرقام من رقم الهاتف المسجل في الحساب للتحقق"
                user.twoStepEnabled && user.twoStepHint.isNotBlank() -> "يرجى إدخال تلميح التحقق بخطوتين المسجل في الحساب"
                else -> "يرجى إعادة كتابة بريدك الإلكتروني بالكامل للتأكيد"
            }
            return Result.failure(IllegalStateException(expectedMsg))
        }

        val salt = PasswordHasher.generateSalt()
        val hash = PasswordHasher.hashPassword(newPassword, salt)
        val updated = user.copy(passwordHash = hash, passwordSalt = salt)
        userDao.updateUser(updated)
        recordAudit(
            actorName = user.fullName,
            actionTitle = "استرجاع كلمة المرور",
            details = "تمت إعادة تعيين كلمة مرور الحساب ${user.email} بنجاح",
            category = "أمان"
        )
        return Result.success(updated)
    }

    // --- Permanent Account Deletion (Google Play Account Deletion Compliance) ---
    suspend fun deleteOwnAccountCompletely(user: UserEntity): Result<Unit> {
        activeSessionDao.deleteAllForUser(user.id)
        userDao.deleteUserById(user.id)
        preferencesManager.signOut()
        recordAudit(
            actorName = user.fullName,
            actionTitle = "حذف حساب نهائي",
            details = "قام المستخدم بحذف حسابه (${user.email}) وكافة جلساته نهائياً",
            category = "أمان"
        )
        return Result.success(Unit)
    }

    // --- In-App & External Advertising Management ---
    suspend fun updateAdNetworkSettings(settings: AdNetworkSettings, actorName: String) {
        preferencesManager.updateAdNetworkSettings(settings)
        recordAudit(
            actorName = actorName,
            actionTitle = "تحديث إعدادات الإعلانات",
            details = "الحالة: ${if (settings.adsMasterEnabled) "مفعّلة" else "موقوفة"} • الشبكة: ${settings.activeProvider}",
            category = "إدارة"
        )
    }

    suspend fun createAdCampaign(
        title: String,
        subtitle: String,
        ctaText: String,
        targetUrl: String,
        sponsorName: String,
        networkSource: String,
        externalUnitId: String,
        placement: String,
        accentStyle: Int,
        priority: Int,
        actorName: String
    ): Long {
        val id = adCampaignDao.insertCampaign(
            AdCampaignEntity(
                title = title.trim(),
                subtitle = subtitle.trim(),
                ctaText = ctaText.trim().ifBlank { "اعرف المزيد" },
                targetUrl = targetUrl.trim(),
                sponsorName = sponsorName.trim().ifBlank { "إعلان ممول" },
                networkSource = networkSource.trim().ifBlank { "مخصص" },
                externalUnitId = externalUnitId.trim(),
                placement = placement.ifBlank { "HOME_BANNER" },
                accentStyle = accentStyle.coerceIn(0, 3),
                priority = priority.coerceIn(1, 10),
                isActive = true
            )
        )
        recordAudit(
            actorName = actorName,
            actionTitle = "إضافة حملة إعلانية",
            details = "$title ($networkSource • $placement)",
            category = "إدارة"
        )
        return id
    }

    suspend fun toggleAdCampaignActive(campaign: AdCampaignEntity, actorName: String) {
        adCampaignDao.updateCampaign(campaign.copy(isActive = !campaign.isActive))
        recordAudit(
            actorName = actorName,
            actionTitle = if (!campaign.isActive) "تفعيل إعلان" else "إيقاف إعلان",
            details = campaign.title,
            category = "إدارة"
        )
    }

    suspend fun deleteAdCampaign(campaign: AdCampaignEntity, actorName: String) {
        adCampaignDao.deleteById(campaign.id)
        recordAudit(
            actorName = actorName,
            actionTitle = "حذف حملة إعلانية",
            details = campaign.title,
            category = "إدارة"
        )
    }

    suspend fun recordAdImpression(campaignId: Long) {
        adCampaignDao.incrementImpressions(campaignId)
    }

    suspend fun recordAdClick(campaignId: Long) {
        adCampaignDao.incrementClicks(campaignId)
    }

    // --- Official Cloud Web App URL ---
    suspend fun updateOfficialWebAppUrl(httpsUrl: String, actorName: String) {
        preferencesManager.setOfficialWebAppUrl(httpsUrl)
        recordAudit(
            actorName = actorName,
            actionTitle = "تحديث النطاق الرسمي لتطبيق الويب",
            details = httpsUrl,
            category = "إدارة"
        )
    }

    // --- Voluntary Community Support & Donations (Sadaf-style) ---
    suspend fun updateDonationGoalSettings(settings: DonationGoalSettings, actorName: String) {
        preferencesManager.updateDonationGoalSettings(settings)
        recordAudit(
            actorName = actorName,
            actionTitle = "تحديث حملة الدعم والتبرع",
            details = "الهدف الشهري: $${settings.monthlyGoalUsd} • الحالة: ${if (settings.donationsEnabled) "مفعّلة" else "مخفية"}",
            category = "إدارة"
        )
    }

    suspend fun addDonationChannel(
        name: String,
        accountNumberOrHandle: String,
        recipientName: String,
        instructions: String,
        externalLink: String,
        iconTag: String,
        actorName: String
    ): Long {
        val id = donationDao.insertChannel(
            DonationChannelEntity(
                name = name.trim(),
                accountNumberOrHandle = accountNumberOrHandle.trim(),
                recipientName = recipientName.trim().ifBlank { "فريق مَدَى سَدْف" },
                instructions = instructions.trim(),
                externalLink = externalLink.trim(),
                iconTag = iconTag.ifBlank { "wallet" },
                isActive = true
            )
        )
        recordAudit(
            actorName = actorName,
            actionTitle = "إضافة قناة دعم وتبرع",
            details = "$name ($accountNumberOrHandle)",
            category = "إدارة"
        )
        return id
    }

    suspend fun toggleDonationChannelActive(channel: DonationChannelEntity) {
        donationDao.updateChannel(channel.copy(isActive = !channel.isActive))
    }

    suspend fun deleteDonationChannel(channelId: Long, actorName: String) {
        donationDao.deleteChannelById(channelId)
        recordAudit(
            actorName = actorName,
            actionTitle = "حذف قناة دعم",
            details = "تم حذف قناة دعم #$channelId",
            category = "إدارة"
        )
    }

    suspend fun recordDonationPledge(
        supporterName: String,
        amountUsd: Double,
        channelName: String,
        note: String,
        isAnonymous: Boolean
    ): Long {
        return donationDao.insertPledge(
            DonationPledgeEntity(
                supporterName = if (isAnonymous) "داعم مجهول" else supporterName.trim().ifBlank { "صديق المنصة" },
                amountUsd = amountUsd.coerceIn(1.0, 100000.0),
                channelName = channelName.trim().ifBlank { "دعم مباشر" },
                note = note.trim(),
                isAnonymous = isAnonymous
            )
        )
    }

    suspend fun markOnboardingCompleted(completed: Boolean = true) {
        preferencesManager.markOnboardingCompleted(completed)
    }

    suspend fun applyCloudOfficialWebUrl(httpsUrl: String) {
        if (httpsUrl.startsWith("https://")) {
            preferencesManager.setOfficialWebAppUrl(httpsUrl)
        }
    }

    suspend fun mergeCloudAdCampaigns(cloudAds: List<com.example.data.cloud.CloudAdCampaign>) {
        val localAds = adCampaignDao.observeAllCampaigns().first()
        val existingTitles = localAds.map { it.title.trim() }.toSet()
        cloudAds.forEach { ad ->
            if (ad.title.isBlank()) return@forEach
            if (ad.title.trim() !in existingTitles) {
                adCampaignDao.insertCampaign(
                    AdCampaignEntity(
                        title = ad.title,
                        subtitle = ad.subtitle,
                        ctaText = ad.ctaText.ifBlank { "اعرف المزيد" },
                        targetUrl = ad.targetUrl,
                        sponsorName = ad.sponsorName.ifBlank { "إعلان ممول" },
                        networkSource = ad.networkSource.ifBlank { "سحابي" },
                        externalUnitId = ad.externalUnitId,
                        placement = ad.placement.ifBlank { "HOME_BANNER" },
                        accentStyle = ad.accentStyle.coerceIn(0, 3),
                        priority = ad.priority.coerceIn(1, 10),
                        isActive = ad.active,
                        impressionsCount = ad.impressionsCount,
                        clicksCount = ad.clicksCount
                    )
                )
            }
        }
    }

    suspend fun mergeCloudDonationChannels(cloudChannels: List<com.example.data.cloud.CloudDonationChannel>) {
        val localChannels = donationDao.observeAllChannels().first()
        val existingKeys = localChannels.map { "${it.name.trim()}|${it.accountNumberOrHandle.trim()}" }.toSet()
        cloudChannels.forEach { ch ->
            val key = "${ch.name.trim()}|${ch.accountNumberOrHandle.trim()}"
            if (ch.name.isBlank() || key in existingKeys) return@forEach
            donationDao.insertChannel(
                DonationChannelEntity(
                    name = ch.name,
                    accountNumberOrHandle = ch.accountNumberOrHandle,
                    recipientName = ch.recipientName.ifBlank { "فريق مَدَى سَدْف" },
                    instructions = ch.instructions,
                    externalLink = ch.externalLink,
                    iconTag = ch.iconTag.ifBlank { "wallet" },
                    isActive = ch.active
                )
            )
        }
    }

    suspend fun mergeCloudDonationPledges(cloudPledges: List<com.example.data.cloud.CloudDonationPledge>) {
        val localPledges = donationDao.observeAllPledges().first()
        val existingKeys = localPledges.map { "${it.supporterName}|${it.amountUsd}|${it.channelName}|${it.note}" }.toSet()
        cloudPledges.forEach { p ->
            val key = "${p.supporterName}|${p.amountUsd}|${p.channelName}|${p.note}"
            if (key in existingKeys) return@forEach
            donationDao.insertPledge(
                DonationPledgeEntity(
                    supporterName = if (p.anonymous) "داعم مجهول" else p.supporterName.ifBlank { "صديق المنصة" },
                    amountUsd = p.amountUsd.coerceIn(1.0, 100000.0),
                    channelName = p.channelName.ifBlank { "دعم مباشر" },
                    note = p.note,
                    isAnonymous = p.anonymous
                )
            )
        }
    }

    // -------------------------------------------------------------------------
    // 24-Hour Social Stories & Channel Post Comments
    // -------------------------------------------------------------------------
    suspend fun publishSocialStory(
        authorUserId: Long,
        authorName: String,
        authorAvatarColorIndex: Int,
        authorBadge: String,
        caption: String,
        emoji: String,
        backgroundStyle: Int
    ): Long {
        val now = System.currentTimeMillis()
        return socialStoryDao.insertStory(
            SocialStoryEntity(
                authorUserId = authorUserId,
                authorName = authorName.ifBlank { "عضو مَدَى سَدْف" },
                authorAvatarColorIndex = authorAvatarColorIndex.coerceIn(0, 5),
                authorBadge = authorBadge.ifBlank { "عضو" },
                caption = caption.trim(),
                emoji = emoji.ifBlank { "✨" },
                backgroundStyle = backgroundStyle.coerceIn(0, 4),
                viewsCount = 1,
                likesCount = 0,
                isViewedByMe = true,
                createdAtMillis = now,
                expiresAtMillis = now + 24L * 60L * 60L * 1000L
            )
        )
    }

    suspend fun markStoryViewed(storyId: Long) {
        socialStoryDao.markViewed(storyId)
    }

    suspend fun likeStory(storyId: Long) {
        socialStoryDao.incrementLike(storyId)
    }

    suspend fun deleteStory(storyId: Long) {
        socialStoryDao.deleteStoryById(storyId)
    }

    suspend fun addPostComment(
        postId: Long,
        channelId: Long,
        authorUserId: Long,
        authorName: String,
        authorRole: String,
        content: String
    ): Long {
        return postCommentDao.insertComment(
            PostCommentEntity(
                postId = postId,
                channelId = channelId,
                authorUserId = authorUserId,
                authorName = authorName.ifBlank { "عضو مَدَى سَدْف" },
                authorRole = authorRole.ifBlank { "عضو" },
                content = content.trim()
            )
        )
    }

    suspend fun deletePostComment(commentId: Long) {
        postCommentDao.deleteCommentById(commentId)
    }

    // -------------------------------------------------------------------------
    // Play UGC Safety: Blocked Users & Content Reports + Cloud Hydration
    // -------------------------------------------------------------------------

    fun observeBlockedUsers(userId: Long): Flow<List<BlockedUserEntity>> =
        blockedUserDao.observeBlockedForUser(userId)

    fun observeBlockedUserIds(userId: Long): Flow<List<Long>> =
        blockedUserDao.observeBlockedIdsForUser(userId)

    suspend fun blockUser(
        blockerUserId: Long,
        target: UserEntity,
        reason: String
    ) {
        if (blockerUserId == target.id) return
        blockedUserDao.insertBlock(
            BlockedUserEntity(
                blockerUserId = blockerUserId,
                blockedUserId = target.id,
                blockedUserName = target.fullName,
                blockedUserHandle = target.username,
                reason = reason.trim()
            )
        )
        // Also unfollow automatically if following
        if (userFollowDao.isFollowing(blockerUserId, target.id)) {
            userFollowDao.deleteFollow(blockerUserId, target.id)
        }
    }

    suspend fun unblockUser(blockerUserId: Long, blockedUserId: Long) {
        blockedUserDao.deleteBlock(blockerUserId, blockedUserId)
    }

    suspend fun submitContentReport(
        reporterUserId: Long,
        reporterName: String,
        targetType: String,
        targetId: Long,
        targetOwnerName: String,
        contentSnippet: String,
        reason: String
    ): ContentReportEntity {
        val normalizedType = when (targetType.trim().lowercase()) {
            "post", "منشور" -> "منشور"
            "story", "حالة" -> "حالة"
            "message", "رسالة" -> "رسالة"
            "user", "مستخدم" -> "مستخدم"
            else -> "منشور"
        }
        val entity = ContentReportEntity(
            reporterUserId = reporterUserId,
            reporterName = reporterName.ifBlank { "عضو مَدَى سَدْف" },
            targetType = normalizedType,
            targetId = targetId,
            targetOwnerName = targetOwnerName.ifBlank { "مستخدم" },
            contentSnippet = contentSnippet.trim().take(400),
            reason = reason.trim().ifBlank { "محتوى مخالف" },
            status = "قيد المراجعة"
        )
        val id = contentReportDao.insertReport(entity)
        return entity.copy(id = id)
    }

    suspend fun resolveContentReport(
        report: ContentReportEntity,
        newStatus: String,
        adminNotes: String,
        deleteTargetContent: Boolean
    ) {
        if (deleteTargetContent && report.targetId > 0L) {
            when (report.targetType.trim().lowercase()) {
                "منشور", "post" -> channelPostDao.deletePostById(report.targetId)
                "حالة", "story" -> socialStoryDao.deleteStoryById(report.targetId)
                "رسالة", "message" -> directMessageDao.deleteMessageById(report.targetId)
                "مستخدم", "user" -> {
                    userDao.getUserById(report.targetId)?.let { offendingUser ->
                        if (!offendingUser.email.equals("skandar.iraqi@gmail.com", ignoreCase = true)) {
                            userDao.updateUser(offendingUser.copy(isActive = false))
                        }
                    }
                }
            }
        }
        contentReportDao.updateReport(
            report.copy(
                status = newStatus,
                adminNotes = adminNotes.trim()
            )
        )
    }

    suspend fun deleteContentReport(reportId: Long) {
        contentReportDao.deleteReportById(reportId)
    }

    suspend fun mergeCloudStories(cloudStories: List<com.example.data.cloud.CloudSocialStory>) {
        val localStories = socialStoryDao.observeAllStories().first()
        val existingKeys = localStories.map { "${it.authorName.trim()}|${it.caption.trim()}" }.toSet()
        val now = System.currentTimeMillis()
        cloudStories.forEach { cs ->
            if (cs.caption.isBlank() || cs.expiresAtMillis <= now) return@forEach
            val key = "${cs.authorName.trim()}|${cs.caption.trim()}"
            if (key !in existingKeys) {
                socialStoryDao.insertStory(
                    SocialStoryEntity(
                        authorUserId = 0L,
                        authorName = cs.authorName.ifBlank { "عضو مَدَى سَدْف" },
                        authorAvatarColorIndex = cs.authorAvatarColorIndex.coerceIn(0, 5),
                        authorBadge = cs.authorBadge.ifBlank { "عضو" },
                        caption = cs.caption,
                        emoji = cs.emoji.ifBlank { "✨" },
                        backgroundStyle = cs.backgroundStyle.coerceIn(0, 4),
                        viewsCount = cs.viewsCount.coerceAtLeast(1),
                        likesCount = cs.likesCount.coerceAtLeast(0),
                        isViewedByMe = false,
                        createdAtMillis = cs.createdAt?.toDate()?.time ?: now,
                        expiresAtMillis = cs.expiresAtMillis
                    )
                )
            }
        }
    }

    suspend fun mergeCloudContentReports(cloudReports: List<com.example.data.cloud.CloudContentReport>) {
        val localReports = contentReportDao.observeAllReports().first()
        val existingKeys = localReports.map { "${it.reporterName.trim()}|${it.targetType}|${it.contentSnippet.trim()}|${it.reason.trim()}" }.toSet()
        cloudReports.forEach { cr ->
            val key = "${cr.reporterName.trim()}|${cr.targetType}|${cr.contentSnippet.trim()}|${cr.reason.trim()}"
            if (key in existingKeys) return@forEach
            contentReportDao.insertReport(
                ContentReportEntity(
                    reporterUserId = 0L,
                    reporterName = cr.reporterName.ifBlank { "عضو مَدَى سَدْف" },
                    targetType = cr.targetType.ifBlank { "منشور" },
                    targetId = cr.targetId.toLongOrNull() ?: 0L,
                    targetOwnerName = cr.targetOwnerName.ifBlank { "مستخدم" },
                    contentSnippet = cr.contentSnippet,
                    reason = cr.reason.ifBlank { "محتوى مخالف" },
                    status = cr.status.ifBlank { "قيد المراجعة" },
                    adminNotes = cr.adminNotes,
                    createdAtMillis = cr.createdAt?.toDate()?.time ?: System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun mergeCloudChannelPosts(
        channelId: Long,
        cloudPosts: List<com.example.data.cloud.CloudChannelPost>
    ) {
        if (channelId <= 0L || cloudPosts.isEmpty()) return
        val localPosts = channelPostDao.observePostsForChannel(channelId).first()
        val existingKeys = localPosts.map {
            "${it.authorName.trim()}|${it.content.trim()}|${it.linkedRoomCode.orEmpty()}"
        }.toMutableSet()
        val now = System.currentTimeMillis()
        cloudPosts.forEach { cp ->
            if (cp.content.isBlank()) return@forEach
            val key = "${cp.authorName.trim()}|${cp.content.trim()}|${cp.linkedRoomCode.orEmpty()}"
            if (key in existingKeys) return@forEach
            existingKeys.add(key)
            channelPostDao.insertPost(
                ChannelPostEntity(
                    channelId = channelId,
                    authorName = cp.authorName.ifBlank { "عضو مَدَى سَدْف" },
                    authorRole = cp.authorRole.ifBlank { "عضو" },
                    content = cp.content.trim(),
                    attachedFileName = cp.attachedFileName,
                    linkedRoomCode = cp.linkedRoomCode,
                    isPinned = cp.pinned,
                    isSilent = cp.silent,
                    viewsCount = cp.viewsCount.coerceAtLeast(1),
                    reactionsSummary = cp.reactionsSummary,
                    likesCount = cp.likesCount.coerceAtLeast(0),
                    createdAtMillis = cp.createdAt?.toDate()?.time ?: now
                )
            )
        }
    }

    suspend fun mergeCloudPostComments(
        channelId: Long,
        postId: Long,
        cloudComments: List<com.example.data.cloud.CloudPostComment>
    ) {
        if (channelId <= 0L || postId <= 0L || cloudComments.isEmpty()) return
        val localComments = postCommentDao.observeAllComments().first().filter { it.postId == postId }
        val existingKeys = localComments.map { "${it.authorName.trim()}|${it.content.trim()}" }.toMutableSet()
        val now = System.currentTimeMillis()
        cloudComments.forEach { cc ->
            if (cc.content.isBlank()) return@forEach
            val key = "${cc.authorName.trim()}|${cc.content.trim()}"
            if (key in existingKeys) return@forEach
            existingKeys.add(key)
            postCommentDao.insertComment(
                PostCommentEntity(
                    postId = postId,
                    channelId = channelId,
                    authorUserId = 0L,
                    authorName = cc.authorName.ifBlank { "عضو مَدَى سَدْف" },
                    authorRole = cc.authorRole.ifBlank { "عضو" },
                    content = cc.content.trim(),
                    createdAtMillis = cc.createdAt?.toDate()?.time ?: now
                )
            )
        }
    }

    suspend fun mergeCloudSavedMessages(
        cloudSaved: List<com.example.data.cloud.CloudSavedMessage>,
        userId: Long
    ) {
        if (userId <= 0L || cloudSaved.isEmpty()) return
        val localSaved = savedMessageDao.observeSavedMessages(userId).first()
        val existingKeys = localSaved.map { "${it.title.trim()}|${it.content.trim()}" }.toMutableSet()
        val now = System.currentTimeMillis()
        cloudSaved.forEach { cs ->
            if (cs.content.isBlank()) return@forEach
            val key = "${cs.title.trim()}|${cs.content.trim()}"
            if (key in existingKeys) return@forEach
            existingKeys.add(key)
            savedMessageDao.insertSavedMessage(
                SavedMessageEntity(
                    userId = userId,
                    title = cs.title.ifBlank { "ملاحظة محفوظة" },
                    content = cs.content.trim(),
                    sourceLabel = cs.sourceLabel.ifBlank { "سحابة مَدَى سَدْف" },
                    linkedRoomCode = cs.linkedRoomCode,
                    createdAtMillis = cs.createdAt?.toDate()?.time ?: now
                )
            )
        }
    }

    suspend fun mergeCloudSupportTickets(
        cloudTickets: List<com.example.data.cloud.CloudSupportTicket>,
        userId: Long
    ) {
        if (userId <= 0L || cloudTickets.isEmpty()) return
        val localTickets = supportTicketDao.observeAllTickets().first()
        val existingKeys = localTickets.map { "${it.subject.trim()}|${it.message.trim()}" }.toMutableSet()
        val now = System.currentTimeMillis()
        cloudTickets.forEach { ct ->
            if (ct.subject.isBlank() && ct.message.isBlank()) return@forEach
            val key = "${ct.subject.trim()}|${ct.message.trim()}"
            if (key in existingKeys) return@forEach
            existingKeys.add(key)
            supportTicketDao.insertTicket(
                SupportTicketEntity(
                    userId = userId,
                    userName = ct.userName.ifBlank { "عضو مَدَى سَدْف" },
                    subject = ct.subject.ifBlank { "طلب دعم" },
                    category = ct.category.ifBlank { "استفسار عام" },
                    message = ct.message.trim(),
                    status = ct.status.ifBlank { "مفتوحة" },
                    adminReply = ct.adminReply,
                    createdAtMillis = ct.createdAt?.toDate()?.time ?: now
                )
            )
        }
    }

    suspend fun mergeCloudCallLogs(
        cloudCalls: List<com.example.data.cloud.CloudCallLog>,
        myUid: String,
        myLocalUserId: Long
    ) {
        if (myLocalUserId <= 0L || cloudCalls.isEmpty()) return
        val localCalls = callLogDao.observeCallsForUser(myLocalUserId).first()
        val existingCodes = localCalls.map { it.roomCode.trim() }.toMutableSet()
        val now = System.currentTimeMillis()
        cloudCalls.forEach { cc ->
            if (cc.roomCode.isBlank() || cc.roomCode.trim() in existingCodes) return@forEach
            existingCodes.add(cc.roomCode.trim())
            val isCaller = cc.callerUid == myUid
            callLogDao.insertCall(
                CallLogEntity(
                    callerId = if (isCaller) myLocalUserId else 0L,
                    calleeId = if (isCaller) 0L else myLocalUserId,
                    callerName = cc.callerName.ifBlank { "متصل" },
                    calleeName = cc.calleeName.ifBlank { "مستقبل" },
                    roomCode = cc.roomCode.trim(),
                    isVideo = cc.videoCall,
                    status = cc.status.ifBlank { "صادرة" },
                    createdAtMillis = cc.createdAt?.toDate()?.time ?: now
                )
            )
        }
    }

    suspend fun updateLocalUserPresence(userId: Long, isOnline: Boolean, hideOnlineStatus: Boolean) {
        val u = userDao.getUserById(userId) ?: return
        val nextEmoji = when {
            hideOnlineStatus -> "⚪"
            isOnline -> "🟢"
            else -> "🕒"
        }
        val nextText = when {
            hideOnlineStatus -> "آخر ظهور مخفي"
            isOnline -> "متصل الآن"
            else -> "آخر ظهور مؤخراً"
        }
        if (u.statusEmoji != nextEmoji || u.statusText != nextText) {
            userDao.updateUser(u.copy(statusEmoji = nextEmoji, statusText = nextText))
        }
    }

    // --- Automatic Broadcast Attendance & Post-Session Reports ---

    fun observeAttendanceReportsForChannel(channelId: Long): Flow<List<AttendanceReportEntity>> =
        attendanceDao.observeReportsForChannel(channelId)

    fun observeAttendanceSessions(roomCode: String): Flow<List<AttendanceSessionEntity>> =
        attendanceDao.observeSessionsForRoom(roomCode)

    suspend fun recordAttendanceJoin(
        roomCode: String,
        channelId: Long,
        userId: Long,
        userName: String,
        userRole: String
    ): Long {
        return attendanceDao.insertSession(
            AttendanceSessionEntity(
                roomCode = roomCode,
                channelId = channelId,
                userId = userId,
                userName = userName,
                userRole = userRole,
                joinedAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun recordAttendanceLeave(roomCode: String, userId: Long) {
        val open = attendanceDao.getOpenSessionForUser(roomCode, userId) ?: return
        val now = System.currentTimeMillis()
        val elapsedSec = ((now - open.joinedAtMillis) / 1000L).coerceAtLeast(1L)
        attendanceDao.updateSession(
            open.copy(
                leftAtMillis = now,
                activeDurationSeconds = elapsedSec
            )
        )
    }

    suspend fun markAttendanceQuickCheckVerified(roomCode: String, userId: Long) {
        val open = attendanceDao.getOpenSessionForUser(roomCode, userId) ?: return
        attendanceDao.updateSession(open.copy(verifiedQuickCheck = true))
    }

    suspend fun incrementAttendanceHandRaise(roomCode: String, userId: Long) {
        val open = attendanceDao.getOpenSessionForUser(roomCode, userId) ?: return
        attendanceDao.updateSession(open.copy(handRaisesCount = open.handRaisesCount + 1))
    }

    suspend fun incrementAttendanceQuestion(roomCode: String, userId: Long) {
        val open = attendanceDao.getOpenSessionForUser(roomCode, userId) ?: return
        attendanceDao.updateSession(open.copy(questionsAskedCount = open.questionsAskedCount + 1))
    }

    suspend fun generateAndSaveAttendanceReport(
        meeting: MeetingEntity,
        channelName: String,
        startedAtMillis: Long,
        endedAtMillis: Long
    ): AttendanceReportEntity {
        val sessions = attendanceDao.getSessionsForRoom(meeting.roomCode)
        val summary = com.example.meeting.AttendanceReportEngine.computeSummary(
            sessions = sessions,
            sessionStartedAtMillis = startedAtMillis,
            sessionEndedAtMillis = endedAtMillis
        )
        val csv = com.example.meeting.AttendanceReportEngine.buildCsvContent(
            meetingTitle = meeting.title,
            channelName = channelName,
            roomCode = meeting.roomCode,
            hostName = meeting.hostName,
            startedAtMillis = startedAtMillis,
            endedAtMillis = endedAtMillis,
            summary = summary
        )
        val entity = AttendanceReportEntity(
            roomCode = meeting.roomCode,
            channelId = meeting.channelId,
            channelName = channelName,
            meetingTitle = meeting.title,
            hostName = meeting.hostName,
            startedAtMillis = startedAtMillis,
            endedAtMillis = endedAtMillis,
            totalDurationMinutes = summary.totalDurationMinutes,
            totalParticipants = summary.totalParticipants,
            peakParticipants = summary.peakParticipants,
            presentCount = summary.presentCount,
            partialCount = summary.partialCount,
            absentCount = summary.absentCount,
            averageStayMinutes = summary.averageStayMinutes,
            rowsJson = summary.rowsJson,
            csvContent = csv
        )
        val id = attendanceDao.insertReport(entity)
        return entity.copy(id = id)
    }

    suspend fun deleteAttendanceReport(id: Long) = attendanceDao.deleteReportById(id)
}




