package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.cloud.CloudPublicProfile
import com.example.data.cloud.FirestoreCloudRepository
import com.example.data.cloud.NetworkConnectivityMonitor
import com.example.data.local.AppDatabase
import com.example.data.local.AttendanceSessionEntity
import com.example.data.local.PasswordHasher
import com.example.data.local.PreferencesManager
import com.example.data.local.UserEntity
import com.example.data.repository.LiqaaRepository
import com.example.data.local.WorkspacePolicies
import com.example.media.MeetingAudioSessionController
import com.example.media.VoiceNoteCodec
import com.example.meeting.AttendanceReportEngine
import com.example.meeting.JitsiHtmlBuilder
import com.example.meeting.PreJoinConfig
import com.example.meeting.RolePermissionPolicy
import com.example.meeting.VideoQualityPreset
import com.example.webapp.LocalWebAppServer
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MadaSadafCoreRobolectricTest {

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var prefs: PreferencesManager
    private lateinit var repository: LiqaaRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        prefs = PreferencesManager(context)
        repository = LiqaaRepository(db, prefs)
    }

    @After
    fun tearDown() {
        db.close()
    }

    private suspend fun insertTestUser(
        name: String,
        username: String,
        email: String,
        phone: String = "",
        rawPassword: String = "pass1234",
        role: String = "مشارك"
    ): UserEntity {
        val salt = PasswordHasher.generateSalt()
        val hash = PasswordHasher.hashPassword(rawPassword, salt)
        val id = db.userDao().insertUser(
            UserEntity(
                fullName = name,
                username = username,
                email = email,
                phone = phone,
                passwordHash = hash,
                passwordSalt = salt,
                role = role,
                department = "عام",
                isApproved = true,
                isActive = true
            )
        )
        return db.userDao().getUserById(id)!!
    }

    @Test
    fun `content report normalizes English and Arabic types and deletes violating post`() = runBlocking {
        val reporter = insertTestUser("أحمد علي", "ahmed", "ahmed@madasadaf.com")
        val channelId = repository.createChannel(
            name = "قناة الأخبار",
            description = "قناة تجريبية",
            category = "عام",
            folderTag = "عام",
            isPrivate = false,
            isBroadcastOnly = true,
            slowModeSeconds = 0,
            createdBy = reporter.fullName
        )
        repository.addChannelPost(
            channelId = channelId,
            authorName = "مخالف",
            authorRole = "مشارك",
            content = "منشور مخالف تجريبي"
        )
        val postId = repository.observePostsForChannel(channelId).first().first().id

        // Submit with legacy English type ("post") -> must normalize to Arabic ("منشور")
        repository.submitContentReport(
            reporterUserId = reporter.id,
            reporterName = reporter.fullName,
            targetType = "post",
            targetId = postId,
            targetOwnerName = "مخالف",
            contentSnippet = "منشور مخالف تجريبي",
            reason = "محتوى غير لائق"
        )
        val reports = repository.allContentReports.first()
        assertEquals(1, reports.size)
        assertEquals("منشور", reports.first().targetType)

        // Resolve report with deletion -> target post must be removed from DB
        repository.resolveContentReport(
            report = reports.first(),
            newStatus = "تم الحذف",
            adminNotes = "تمت الإزالة",
            deleteTargetContent = true
        )
        val remainingPosts = repository.observePostsForChannel(channelId).first()
        assertTrue("Expected violating post to be deleted", remainingPosts.isEmpty())
    }

    @Test
    fun `chat thread pin archive folders and disappearing messages work accurately`() = runBlocking {
        val me = insertTestUser("سارة", "sara", "sara@madasadaf.com")
        val peer = insertTestUser("خالد", "khaled", "khaled@madasadaf.com")

        // Pin & Archive mutual exclusion
        val pinned = repository.togglePinConversation(me.id, peer.id)
        assertTrue(pinned)
        assertEquals(true, repository.getChatThreadSetting(me.id, peer.id)?.isPinned)

        val archived = repository.toggleArchiveConversation(me.id, peer.id)
        assertTrue(archived)
        val settingAfterArchive = repository.getChatThreadSetting(me.id, peer.id)
        assertEquals(true, settingAfterArchive?.isArchived)
        assertEquals(false, settingAfterArchive?.isPinned)

        // Folder assignment
        repository.setConversationFolder(me.id, peer.id, "الأصدقاء")
        assertEquals("الأصدقاء", repository.getChatThreadSetting(me.id, peer.id)?.folderTag)

        // Disappearing timer & auto-purge of expired messages
        repository.setDisappearingTimer(me.id, peer.id, 60_000L)
        val expiry = repository.computeDisappearingExpiryMillis(me.id, peer.id)
        assertTrue("Expected expiry in the future", expiry > System.currentTimeMillis())

        // Insert already-expired message and active message, then purge
        repository.sendDirectMessage(
            senderId = me.id,
            receiverId = peer.id,
            senderName = me.fullName,
            content = "رسالة منتهية الصلاحية",
            expiresAtMillis = System.currentTimeMillis() - 10_000L
        )
        repository.sendDirectMessage(
            senderId = me.id,
            receiverId = peer.id,
            senderName = me.fullName,
            content = "رسالة نشطة",
            expiresAtMillis = System.currentTimeMillis() + 60_000L
        )
        repository.purgeExpiredDirectMessages()
        val msgs = repository.observeDirectConversation(me.id, peer.id).first()
        assertEquals(1, msgs.size)
        assertEquals("رسالة نشطة", msgs.first().content)
    }

    @Test
    fun `presence respects hidden privacy mode and cloud merge updates existing peers`() = runBlocking {
        val u = insertTestUser("نور", "noor", "noor@madasadaf.com")

        // Online mode
        repository.updateLocalUserPresence(u.id, isOnline = true, hideOnlineStatus = false)
        assertEquals("متصل الآن", db.userDao().getUserById(u.id)?.statusText)

        // Offline mode
        repository.updateLocalUserPresence(u.id, isOnline = false, hideOnlineStatus = false)
        assertEquals("آخر ظهور مؤخراً", db.userDao().getUserById(u.id)?.statusText)

        // Hidden mode ("لا أحد")
        repository.updateLocalUserPresence(u.id, isOnline = true, hideOnlineStatus = true)
        assertEquals("آخر ظهور مخفي", db.userDao().getUserById(u.id)?.statusText)

        // Cloud profile merge inserts new peer AND updates existing peer's live presence
        val uid = "cloudUserUid1234567890"
        repository.mergeCloudPublicProfiles(
            listOf(
                CloudPublicProfile(
                    uid = uid,
                    fullName = "زياد محمود",
                    username = "ziad_m",
                    department = "التقنية",
                    role = "مشارك",
                    statusEmoji = "🟢",
                    statusText = "متصل الآن",
                    active = true
                )
            )
        )
        val inserted = db.userDao().getUserByUsername("ziad_m")
        assertNotNull(inserted)
        assertEquals("متصل الآن", inserted?.statusText)

        // Now cloud reports peer went offline -> local record must refresh
        repository.mergeCloudPublicProfiles(
            listOf(
                CloudPublicProfile(
                    uid = uid,
                    fullName = "زياد محمود",
                    username = "ziad_m",
                    department = "التقنية",
                    role = "مشارك",
                    statusEmoji = "🕒",
                    statusText = "آخر ظهور مؤخراً",
                    active = true
                )
            )
        )
        val refreshed = db.userDao().getUserByUsername("ziad_m")
        assertEquals("آخر ظهور مؤخراً", refreshed?.statusText)
        assertEquals("🕒", refreshed?.statusEmoji)
    }

    @Test
    fun `password recovery validates phone digits and rotates hash safely`() = runBlocking {
        val original = insertTestUser(
            name = "مريم حسن",
            username = "mariam",
            email = "mariam@madasadaf.com",
            phone = "07701234567",
            rawPassword = "oldPassword"
        )

        // Wrong last 4 digits must fail
        val badAttempt = repository.recoverLocalPassword("mariam@madasadaf.com", "9999", "newPass2026")
        assertTrue(badAttempt.isFailure)

        // Correct last 4 digits must succeed and rotate hash
        val okAttempt = repository.recoverLocalPassword("mariam@madasadaf.com", "4567", "newPass2026")
        assertTrue(okAttempt.isSuccess)
        val updated = db.userDao().getUserById(original.id)!!
        assertNotEquals(original.passwordHash, updated.passwordHash)
        assertTrue(PasswordHasher.verify("newPass2026", updated.passwordSalt, updated.passwordHash))
        assertFalse(PasswordHasher.verify("oldPassword", updated.passwordSalt, updated.passwordHash))
    }

    @Test
    fun `saved messages and deterministic cross-device post IDs work consistently`() = runBlocking {
        val user = insertTestUser("عمر", "omar", "omar@madasadaf.com")
        repository.savePersonalBookmark(
            userId = user.id,
            title = "رسالة محوّلة",
            content = "ملخص الاجتماع المهم",
            sourceLabel = "محادثة خاصة"
        )
        val saved = repository.observeSavedMessages(user.id).first()
        assertEquals(1, saved.size)
        assertEquals("ملخص الاجتماع المهم", saved.first().content)

        // Deterministic post doc ID must match across devices and obey Firestore ID regex
        val idDeviceA = FirestoreCloudRepository.deterministicPostDocId("أحمد", "مرحباً بكم في مَدَى سَدْف", null)
        val idDeviceB = FirestoreCloudRepository.deterministicPostDocId("  أحمد ", "مرحباً بكم في مَدَى سَدْف ", "")
        val idOther = FirestoreCloudRepository.deterministicPostDocId("أحمد", "منشور مختلف", null)
        assertEquals(idDeviceA, idDeviceB)
        assertNotEquals(idDeviceA, idOther)
        assertTrue(idDeviceA.matches(Regex("^[a-zA-Z0-9_-]{1,128}$")))
    }

    @Test
    fun `network connectivity monitor starts checks and stops cleanly`() {
        val monitor = NetworkConnectivityMonitor(context)
        // Idempotent start/stop lifecycle must never throw on Android ConnectivityManager
        monitor.start()
        monitor.start()
        val initialStatus = monitor.checkCurrentConnectivity()
        assertEquals(initialStatus, monitor.isOnline.value)
        monitor.stop()
        monitor.stop()
    }

    @Test
    fun `direct message edit react delete and channel isolation work accurately`() = runBlocking {
        val sender = insertTestUser("ليلى", "layla", "layla@madasadaf.com")
        val receiver = insertTestUser("طارق", "tareq", "tareq@madasadaf.com")

        // Send, edit, react, then delete a direct message
        repository.sendDirectMessage(
            senderId = sender.id,
            receiverId = receiver.id,
            senderName = sender.fullName,
            content = "السلام عليكم"
        )
        val sent = repository.observeDirectConversation(sender.id, receiver.id).first().single()
        assertEquals("السلام عليكم", sent.content)

        repository.editDirectMessage(sent, "السلام عليكم ورحمة الله")
        val edited = repository.observeDirectConversation(sender.id, receiver.id).first().single()
        assertEquals("السلام عليكم ورحمة الله", edited.content)
        assertTrue(edited.isEdited)

        repository.reactToDirectMessage(edited, "❤️")
        val reacted = repository.observeDirectConversation(sender.id, receiver.id).first().single()
        assertTrue(reacted.reactionsSummary.contains("❤️"))

        repository.deleteDirectMessage(reacted.id)
        assertTrue(repository.observeDirectConversation(sender.id, receiver.id).first().isEmpty())

        // Verify strict channel content isolation between two distinct channels
        val channelA = repository.createChannel(
            name = "قناة التقنية",
            description = "مساحة معزولة للتقنية",
            category = "تقنية",
            folderTag = "تقنية",
            isPrivate = false,
            isBroadcastOnly = true,
            slowModeSeconds = 0,
            createdBy = sender.fullName
        )
        val channelB = repository.createChannel(
            name = "مجموعة التصميم",
            description = "مساحة معزولة للتصميم",
            category = "تصميم",
            folderTag = "تصميم",
            isPrivate = true,
            isBroadcastOnly = false,
            slowModeSeconds = 0,
            createdBy = receiver.fullName
        )
        repository.addChannelPost(channelA, sender.fullName, sender.role, "تحديث تقني حصري")
        repository.addChannelPost(channelB, receiver.fullName, receiver.role, "نموذج تصميمي جديد")

        val postsA = repository.observePostsForChannel(channelA).first()
        val postsB = repository.observePostsForChannel(channelB).first()
        assertEquals(1, postsA.size)
        assertEquals(1, postsB.size)
        assertEquals("تحديث تقني حصري", postsA.single().content)
        assertEquals("نموذج تصميمي جديد", postsB.single().content)
        assertTrue(repository.observeDirectConversation(sender.id, receiver.id).first().isEmpty())
    }

    @Test
    fun `bundled web app shell loads modern RTL architecture and manifest`() {
        val loader = LocalWebAppServer(context)
        val html = loader.readWebAppHtml()
        val manifest = loader.readManifestJson()

        assertTrue("Expected non-empty Web App HTML", html.isNotBlank())
        assertTrue("Expected RTL HTML document", html.contains("dir=\"rtl\""))
        assertTrue("Expected Mada Sadaf Web brand title", html.contains("مَدَى سَدْف ويب"))
        assertTrue("Expected live network status pill", html.contains("webNetStatusPill"))
        assertTrue("Expected responsive mobile bottom navigation", html.contains("mobile-bottom-nav"))
        assertTrue("Expected Readex Pro typography", html.contains("Readex Pro"))
        assertTrue("Expected IBM Plex Sans Arabic typography", html.contains("IBM Plex Sans Arabic"))

        assertTrue("Expected non-empty Web App manifest", manifest.isNotBlank())
        assertTrue("Expected Mada Sadaf name in manifest", manifest.contains("مَدَى سَدْف"))
        assertTrue("Expected open no-login default meeting server in Web App", html.contains("meet.ffmuc.net"))
        assertFalse("Web App must not hardcode static meet.jit.si script tag", html.contains("<script src=\"https://meet.jit.si/external_api.js\""))
        assertTrue("Expected unified Deep Emerald #0F5132 primary token", html.contains("#0F5132"))
        assertTrue("Expected unified clean light #F8FAFC surface token", html.contains("#F8FAFC"))
        assertTrue("Expected 4-tab main navigation bar", html.contains("mainFourTabs"))
        assertTrue("Expected MadaSadaf_ room prefix in Web App", html.contains("MadaSadaf_"))
        assertTrue("Expected 30s quick attendance check in Web App", html.contains("launchWebQuickAttendanceCheck"))
        assertTrue("Expected CSV export in Web App", html.contains("exportWebAttendanceCsv"))
        assertFalse("Web App must not include internal sister-app ad banner", html.contains("تطبيق سدف الإسلامي"))
    }

    @Test
    fun `open meeting server builder normalizes domains rotates fallbacks and builds audio-only HTML`() {
        assertEquals("meet.ffmuc.net", JitsiHtmlBuilder.DEFAULT_MEETING_SERVER_DOMAIN)
        assertEquals("meet.ffmuc.net", JitsiHtmlBuilder.normalizeMeetingDomain("https://MEET.FFMUC.NET/room123?x=1"))
        assertEquals("jitsi.riot.im", JitsiHtmlBuilder.normalizeMeetingDomain("  jitsi.riot.im/abc "))
        assertEquals(JitsiHtmlBuilder.DEFAULT_MEETING_SERVER_DOMAIN, JitsiHtmlBuilder.normalizeMeetingDomain("javascript:alert(1)"))
        assertEquals(JitsiHtmlBuilder.DEFAULT_MEETING_SERVER_DOMAIN, JitsiHtmlBuilder.normalizeMeetingDomain(""))

        val fallback1 = JitsiHtmlBuilder.nextFallbackDomain("meet.ffmuc.net")
        assertNotEquals("meet.ffmuc.net", fallback1)
        assertTrue(JitsiHtmlBuilder.OPEN_SERVER_PRESETS.any { it.domain == fallback1 })

        val html = JitsiHtmlBuilder.buildJitsiEmbedHtml(
            jitsiRoomName = "LiqaaMeeting_TEST123",
            displayName = "أحمد السدفي",
            email = "ahmed@madasadaf.com",
            isDarkMode = true,
            startAudioMuted = false,
            startVideoMuted = true,
            qualityPreset = VideoQualityPreset.AUDIO_ONLY,
            serverDomain = "https://meet.ffmuc.net/"
        )
        assertTrue(html.contains("https://meet.ffmuc.net/external_api.js"))
        assertTrue(html.contains("startAudioOnly: true"))
        assertTrue(html.contains("disableAP: false"))
        assertTrue(html.contains("onSwitchServerRequested"))

        // Verify Android WebView User-Agent sanitization removes "; wv" & "Version/4.0"
        val rawWvUa = "Mozilla/5.0 (Linux; Android 14; HUAWEI; wv) AppleWebKit/537.36 (KHTML, like Gecko) Version/4.0 Chrome/131.0.6778.135 Mobile Safari/537.36"
        val cleanUa = JitsiHtmlBuilder.sanitizeWebViewUserAgent(rawWvUa)
        assertFalse("Sanitized UA must not contain wv marker", cleanUa.contains("; wv"))
        assertFalse("Sanitized UA must not contain Version/4.0", cleanUa.contains("Version/4.0"))
        assertTrue("Sanitized UA must preserve Chrome token", cleanUa.contains("Chrome/131"))

        // Verify direct top-level HTTPS URL avoids nested iframe permission blocks
        val directUrl = JitsiHtmlBuilder.buildDirectRoomUrl(
            jitsiRoomName = "LiqaaMeeting_TEST123",
            displayName = "أحمد السدفي",
            email = "ahmed@madasadaf.com",
            startAudioMuted = false,
            startVideoMuted = false,
            qualityPreset = VideoQualityPreset.HD,
            serverDomain = "meet.ffmuc.net"
        )
        assertTrue(directUrl.startsWith("https://meet.ffmuc.net/LiqaaMeeting_TEST123#"))
        assertTrue(directUrl.contains("config.disableDeepLinking=true"))
        assertTrue(directUrl.contains("config.disableInitialGUM=false"))
        assertTrue(directUrl.contains("config.startWithAudioMuted=false"))
        assertTrue(directUrl.contains("config.startWithVideoMuted=false"))
        assertTrue(directUrl.contains("userInfo.displayName=%22"))

        // Verify direct control JS for mic & camera
        assertTrue(JitsiHtmlBuilder.buildDirectControlJs("toggleAudio").contains("toggleAudioMuted"))
        assertTrue(JitsiHtmlBuilder.buildDirectControlJs("toggleVideo").contains("toggleVideoMuted"))
    }

    @Test
    fun `voice note codec round-trips compact audio and rejects oversized payloads`() {
        val tempDir = File(context.cacheDir, "voice_codec_test_${System.currentTimeMillis()}").apply { mkdirs() }
        try {
            val sampleBytes = ByteArray(2048) { idx -> (idx % 251).toByte() }
            val sourceFile = File(tempDir, "sample.m4a").apply { writeBytes(sampleBytes) }

            val encoded = VoiceNoteCodec.encodeFileToBase64(sourceFile.absolutePath)
            assertNotNull("Expected compact voice note to encode", encoded)
            assertTrue(encoded!!.length <= VoiceNoteCodec.MAX_BASE64_LENGTH)

            val decodedPath = VoiceNoteCodec.decodeBase64ToFile(tempDir, "dm_test_1", encoded)
            assertNotNull("Expected Base64 voice note to decode", decodedPath)
            assertArrayEquals(sampleBytes, File(decodedPath!!).readBytes())

            // Oversized audio (> MAX_RAW_AUDIO_BYTES) must return null gracefully instead of blowing up Firestore
            val oversizedFile = File(tempDir, "too_big.m4a").apply {
                writeBytes(ByteArray(VoiceNoteCodec.MAX_RAW_AUDIO_BYTES + 1024) { 1 })
            }
            assertNull("Expected oversized voice note to be skipped for inline cloud sync", VoiceNoteCodec.encodeFileToBase64(oversizedFile.absolutePath))
            assertNull("Expected blank/oversized Base64 decode to return null", VoiceNoteCodec.decodeBase64ToFile(tempDir, "bad", ""))
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun `meeting audio session controller acquires switches speakerphone and releases safely`() {
        val controller = MeetingAudioSessionController(context)
        controller.acquire(defaultSpeakerOn = true)
        assertTrue(controller.isSpeakerphoneEnabled())
        controller.setSpeakerphone(false)
        assertFalse(controller.isSpeakerphoneEnabled())
        controller.setSpeakerphone(true)
        assertTrue(controller.isSpeakerphoneEnabled())
        // Idempotent release must restore audio mode cleanly without throwing
        controller.release()
        controller.release()
    }

    @Test
    fun `attendance engine merges fragmented reconnect sessions computes peak and exports CSV and PDF`() {
        val base = 1_700_000_000_000L
        val sessionEnd = base + 20 * 60_000L // 20-minute lecture

        val rawSegments = listOf(
            // Student A reconnects 3 times: 6 min + 4 min + 3 min = 13 min (65% -> حاضر)
            AttendanceSessionEntity(
                roomCode = "MSF-1001-ABC",
                userId = 101L,
                userName = "سلمى الطالب",
                userRole = "مشارك",
                joinedAtMillis = base,
                leftAtMillis = base + 6 * 60_000L,
                handRaisesCount = 1,
                questionsAskedCount = 1
            ),
            AttendanceSessionEntity(
                roomCode = "MSF-1001-ABC",
                userId = 101L,
                userName = "سلمى الطالب",
                userRole = "مشارك",
                joinedAtMillis = base + 8 * 60_000L,
                leftAtMillis = base + 12 * 60_000L,
                handRaisesCount = 1,
                verifiedQuickCheck = true
            ),
            AttendanceSessionEntity(
                roomCode = "MSF-1001-ABC",
                userId = 101L,
                userName = "سلمى الطالب",
                userRole = "مشارك",
                joinedAtMillis = base + 15 * 60_000L,
                leftAtMillis = base + 18 * 60_000L
            ),
            // Student B attends only 5 minutes (25% -> جزئي / متأخر)
            AttendanceSessionEntity(
                roomCode = "MSF-1001-ABC",
                userId = 102L,
                userName = "باسم المتأخر",
                userRole = "مشارك",
                joinedAtMillis = base + 1 * 60_000L,
                leftAtMillis = base + 6 * 60_000L
            ),
            // Student C attends only 1 minute (<10% -> غائب)
            AttendanceSessionEntity(
                roomCode = "MSF-1001-ABC",
                userId = 103L,
                userName = "كريم المغادر",
                userRole = "مشارك",
                joinedAtMillis = base + 2 * 60_000L,
                leftAtMillis = base + 3 * 60_000L
            )
        )

        val summary = AttendanceReportEngine.computeSummary(
            sessions = rawSegments,
            sessionStartedAtMillis = base,
            sessionEndedAtMillis = sessionEnd,
            presentThresholdRatio = 0.50
        )

        assertEquals(3, summary.totalParticipants)
        assertEquals(3, summary.peakParticipants)
        assertEquals(1, summary.presentCount)
        assertEquals(1, summary.partialCount)
        assertEquals(1, summary.absentCount)

        val rowA = summary.rows.first { it.userId == 101L }
        assertEquals(3, rowA.segmentsCount)
        assertEquals(13 * 60L, rowA.totalActiveSeconds)
        assertEquals("حاضر", rowA.statusLabel)
        assertTrue(rowA.verifiedQuickCheck)
        assertEquals(2, rowA.handRaisesCount)
        assertEquals(1, rowA.questionsAskedCount)

        val rowB = summary.rows.first { it.userId == 102L }
        assertEquals("جزئي / متأخر", rowB.statusLabel)

        val rowC = summary.rows.first { it.userId == 103L }
        assertEquals("غائب", rowC.statusLabel)

        // Verify JSON encode/decode round-trip
        val decoded = AttendanceReportEngine.decodeRows(summary.rowsJson)
        assertEquals(3, decoded.size)
        assertEquals("سلمى الطالب", decoded.first { it.userId == 101L }.userName)

        // Verify CSV export with UTF-8 BOM and Arabic headers
        val csv = AttendanceReportEngine.buildCsvContent(
            meetingTitle = "محاضرة الفيزياء المباشرة",
            channelName = "دورة الفيزياء",
            roomCode = "MSF-1001-ABC",
            hostName = "أ. طارق",
            startedAtMillis = base,
            endedAtMillis = sessionEnd,
            summary = summary
        )
        assertTrue("CSV must start with UTF-8 BOM for Arabic Excel", csv.startsWith("\uFEFF"))
        assertTrue(csv.contains("سلمى الطالب"))
        assertTrue(csv.contains("جزئي / متأخر"))

        // Verify real PDF export produces a valid %PDF- file
        val reportEntity = com.example.data.local.AttendanceReportEntity(
            roomCode = "MSF-1001-ABC",
            meetingTitle = "محاضرة الفيزياء المباشرة",
            channelName = "دورة الفيزياء",
            hostName = "أ. طارق",
            startedAtMillis = base,
            endedAtMillis = sessionEnd,
            totalDurationMinutes = 20,
            totalParticipants = summary.totalParticipants,
            peakParticipants = summary.peakParticipants,
            presentCount = summary.presentCount,
            partialCount = summary.partialCount,
            absentCount = summary.absentCount,
            averageStayMinutes = summary.averageStayMinutes,
            rowsJson = summary.rowsJson,
            csvContent = csv
        )
        val pdfFile = AttendanceReportEngine.exportPdfFile(context, reportEntity)
        try {
            assertTrue("PDF file must exist", pdfFile.exists())
            assertTrue("PDF file must be non-empty", pdfFile.length() > 100)
            val header = pdfFile.readBytes().take(5).toByteArray().decodeToString()
            assertEquals("%PDF-", header)
        } finally {
            pdfFile.delete()
        }
    }

    @Test
    fun `mada sadaf room branding generates MSF codes and parses both new and legacy room URLs`() = runBlocking {
        val code = repository.generateRoomCode()
        assertTrue("Room code must use MSF prefix", code.startsWith("MSF-"))

        val roomName = repository.buildJitsiRoomName(code)
        assertTrue("Room name must use MadaSadaf_ prefix", roomName.startsWith("MadaSadaf_"))

        val parsedNew = repository.parseRoomInput("https://meet.ffmuc.net/MadaSadaf_MSF4821ABC")
        assertEquals("MSF4821ABC", parsedNew.first)
        assertEquals("MadaSadaf_MSF4821ABC", parsedNew.second)

        val parsedLegacy = repository.parseRoomInput("https://meet.ffmuc.net/LiqaaMeeting_LIQ9901XYZ")
        assertEquals("LIQ9901XYZ", parsedLegacy.first)
        assertEquals("LiqaaMeeting_LIQ9901XYZ", parsedLegacy.second)

        // End-to-end DB attendance report generation & retrieval
        val start = System.currentTimeMillis() - 10 * 60_000L
        val meeting = repository.createOrScheduleMeeting(
            title = "درس تفاعلي",
            description = "جلسة تجريبية",
            category = "بث مباشر",
            hostUserId = 1L,
            hostName = "أ. عمر",
            scheduledAtMillis = start,
            durationMinutes = 30,
            status = "جارٍ الآن",
            reminderEnabled = false,
            isStageBroadcast = true
        )
        repository.recordAttendanceJoin(meeting.roomCode, 0L, 501L, "نادية", "مشارك")
        repository.markAttendanceQuickCheckVerified(meeting.roomCode, 501L)
        repository.recordAttendanceLeave(meeting.roomCode, 501L)

        val savedReport = repository.generateAndSaveAttendanceReport(
            meeting = meeting,
            channelName = "دورة التطوير",
            startedAtMillis = start,
            endedAtMillis = System.currentTimeMillis()
        )
        assertEquals(1, savedReport.totalParticipants)
        assertEquals(1, repository.allAttendanceReports.first().size)
    }

    @Test
    fun `four-role permission matrix personal attendance scope link filter and privacy settings work accurately`() = runBlocking {
        val admin = insertTestUser("المدير العام", "admin_m", "admin@madasadaf.com", role = "مدير")
        val moderator = insertTestUser("المشرف الأول", "mod_m", "mod@madasadaf.com", role = "مشرف")
        val instructor = insertTestUser("الأستاذ كريم", "inst_m", "inst@madasadaf.com", role = "مدرب")
        val member = insertTestUser("الطالب علي", "mem_m", "mem@madasadaf.com", role = "مشارك")

        // 4-role capability matrix checks
        assertTrue(RolePermissionPolicy.canPostInOfficialChannel(admin))
        assertTrue(RolePermissionPolicy.canPostInOfficialChannel(moderator))
        assertTrue(RolePermissionPolicy.canPostInOfficialChannel(instructor))
        assertFalse(RolePermissionPolicy.canPostInOfficialChannel(member))

        assertTrue(RolePermissionPolicy.canStartStageBroadcast(admin))
        assertTrue(RolePermissionPolicy.canStartStageBroadcast(moderator))
        assertTrue(RolePermissionPolicy.canStartStageBroadcast(instructor))
        assertFalse(RolePermissionPolicy.canStartStageBroadcast(member))

        assertTrue(RolePermissionPolicy.canDeleteMessagesOrTempMute(admin))
        assertTrue(RolePermissionPolicy.canDeleteMessagesOrTempMute(moderator))
        assertFalse(RolePermissionPolicy.canDeleteMessagesOrTempMute(instructor))
        assertFalse(RolePermissionPolicy.canDeleteMessagesOrTempMute(member))

        assertTrue(RolePermissionPolicy.canBanOrAssignRoles(admin))
        assertFalse(RolePermissionPolicy.canBanOrAssignRoles(moderator))
        assertFalse(RolePermissionPolicy.canBanOrAssignRoles(instructor))
        assertFalse(RolePermissionPolicy.canBanOrAssignRoles(member))

        // Link-spam protection blocks external URLs for مشارك only when enabled
        assertTrue(RolePermissionPolicy.isBlockedByLinkFilter("تفضلوا https://spam.example/promo", member, linkFilterEnabled = true))
        assertTrue(RolePermissionPolicy.isBlockedByLinkFilter("انضم عبر t.me/randomgroup", member, linkFilterEnabled = true))
        assertFalse(RolePermissionPolicy.isBlockedByLinkFilter("مرحباً بالجميع بدون روابط", member, linkFilterEnabled = true))
        assertFalse(RolePermissionPolicy.isBlockedByLinkFilter("رابط الدرس https://madasadaf.edu/lesson", instructor, linkFilterEnabled = true))
        assertFalse(RolePermissionPolicy.isBlockedByLinkFilter("رابط المشرف https://madasadaf.edu/doc", moderator, linkFilterEnabled = true))
        assertFalse(RolePermissionPolicy.isBlockedByLinkFilter("https://allowed-when-off.example", member, linkFilterEnabled = false))

        // Attendance report scoping per role + personal-only history for regular members
        val base = 1_700_000_000_000L
        val summary = AttendanceReportEngine.computeSummary(
            sessions = listOf(
                AttendanceSessionEntity(
                    roomCode = "MSF-2001-XYZ",
                    userId = member.id,
                    userName = member.fullName,
                    userRole = member.role,
                    joinedAtMillis = base,
                    leftAtMillis = base + 15 * 60_000L,
                    verifiedQuickCheck = true
                ),
                AttendanceSessionEntity(
                    roomCode = "MSF-2001-XYZ",
                    userId = 9999L,
                    userName = "عضو آخر خاص",
                    userRole = "مشارك",
                    joinedAtMillis = base,
                    leftAtMillis = base + 12 * 60_000L
                )
            ),
            sessionStartedAtMillis = base,
            sessionEndedAtMillis = base + 20 * 60_000L
        )
        val reportByInstructor = com.example.data.local.AttendanceReportEntity(
            id = 1L,
            roomCode = "MSF-2001-XYZ",
            meetingTitle = "محاضرة الرياضيات",
            hostName = instructor.fullName,
            startedAtMillis = base,
            endedAtMillis = base + 20 * 60_000L,
            totalDurationMinutes = 20,
            totalParticipants = summary.totalParticipants,
            peakParticipants = summary.peakParticipants,
            presentCount = summary.presentCount,
            partialCount = summary.partialCount,
            absentCount = summary.absentCount,
            averageStayMinutes = summary.averageStayMinutes,
            rowsJson = summary.rowsJson,
            csvContent = ""
        )
        val reportByOther = reportByInstructor.copy(
            id = 2L,
            roomCode = "MSF-2002-OTH",
            meetingTitle = "محاضرة التاريخ",
            hostName = "أستاذ آخر"
        )
        val allReports = listOf(reportByInstructor, reportByOther)

        assertEquals(2, RolePermissionPolicy.filterVisibleAttendanceReports(admin, allReports).size)
        assertEquals(2, RolePermissionPolicy.filterVisibleAttendanceReports(moderator, allReports).size)
        assertEquals(1, RolePermissionPolicy.filterVisibleAttendanceReports(instructor, allReports).size)
        assertEquals("محاضرة الرياضيات", RolePermissionPolicy.filterVisibleAttendanceReports(instructor, allReports).single().meetingTitle)
        assertTrue(RolePermissionPolicy.filterVisibleAttendanceReports(member, allReports).isEmpty())

        val personalHistory = RolePermissionPolicy.extractPersonalAttendanceHistory(member, listOf(reportByInstructor))
        assertEquals(1, personalHistory.size)
        assertEquals("حاضر", personalHistory.single().statusLabel)
        assertTrue(personalHistory.single().verifiedQuickCheck)

        // Invite code uses unified MSF prefix
        assertTrue(repository.generateInviteCode("INV").startsWith("MSF-INV-"))

        // Privacy settings (messaging & stories) and workspace link filter persist cleanly in DataStore
        prefs.setMessagesAndStoriesPrivacy("جهات الاتصال فقط", "لا أحد")
        val updatedSecurity = prefs.securitySettings.first()
        assertEquals("جهات الاتصال فقط", updatedSecurity.messagesVisibility)
        assertEquals("لا أحد", updatedSecurity.storiesVisibility)

        prefs.updateWorkspacePolicies(WorkspacePolicies(filterChannelSpamLinks = false))
        assertFalse(prefs.workspacePolicies.first().filterChannelSpamLinks)
        prefs.updateWorkspacePolicies(WorkspacePolicies(filterChannelSpamLinks = true))
        assertTrue(prefs.workspacePolicies.first().filterChannelSpamLinks)
    }
}


