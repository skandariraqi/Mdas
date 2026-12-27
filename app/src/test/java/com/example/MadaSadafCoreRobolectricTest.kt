package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.cloud.CloudPublicProfile
import com.example.data.cloud.FirestoreCloudRepository
import com.example.data.local.AppDatabase
import com.example.data.local.PasswordHasher
import com.example.data.local.PreferencesManager
import com.example.data.local.UserEntity
import com.example.data.repository.LiqaaRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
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
}
