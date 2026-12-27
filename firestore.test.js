const { describe, it, before, after, beforeEach } = require('node:test');
const fs = require('node:fs');
const {
  initializeTestEnvironment,
  assertSucceeds,
  assertFails,
} = require('@firebase/rules-unit-testing');

const PROJECT_ID = 'demo-no-project';
const RULES = fs.readFileSync('firestore.rules', 'utf8');

let testEnv;

const ALICE_UID = 'alice_uid_001';
const BOB_UID = 'bob_uid_002';
const CHARLIE_UID = 'charlie_uid_003';
const ADMIN_UID = 'admin_uid_999';

function serverTs() {
  return new Date(Date.now() - 1000);
}

function validPrivateUser(db, uid, overrides = {}) {
  return {
    uid,
    fullName: 'أحمد العراقي',
    username: 'ahmed_iq',
    email: `${uid}@example.com`,
    phone: '+9647700000001',
    bio: 'مدرب ومتخصص تقني',
    department: 'التدريب',
    role: 'مشارك',
    avatarColorIndex: 1,
    statusEmoji: '🟢',
    statusText: 'متاح للتواصل',
    customLabel: 'عضو',
    phoneVisibility: 'من أتابعهم',
    lastSeenVisibility: 'الكل',
    callsVisibility: 'الكل',
    groupInviteVisibility: 'الكل',
    twoStepEnabled: false,
    twoStepHint: '',
    e2eKeyFingerprint: 'AA:BB:CC:DD',
    createdAt: serverTs(db),
    updatedAt: serverTs(db),
    ...overrides,
  };
}

function validPublicProfile(db, uid, overrides = {}) {
  return {
    uid,
    fullName: 'أحمد العراقي',
    username: 'ahmed_iq',
    department: 'التدريب',
    bio: 'مدرب ومتخصص تقني',
    role: 'مشارك',
    avatarColorIndex: 1,
    statusEmoji: '🟢',
    statusText: 'متاح للتواصل',
    customLabel: 'عضو',
    active: true,
    createdAt: serverTs(db),
    updatedAt: serverTs(db),
    ...overrides,
  };
}

function validMeeting(db, ownerUid, overrides = {}) {
  return {
    ownerUid,
    title: 'اجتماع التخطيط الأسبوعي',
    description: 'مناقشة أهداف الأسبوع القادم',
    roomCode: 'LIQ-4821-ABC',
    jitsiRoomName: 'LiqaaMeeting_LIQ4821ABC',
    meetingUrl: 'https://meet.jit.si/LiqaaMeeting_LIQ4821ABC',
    category: 'اجتماع',
    hostName: 'أحمد العراقي',
    scheduledAtMillis: Date.now() + 3600_000,
    durationMinutes: 60,
    status: 'قادم',
    reminderEnabled: true,
    passcode: '',
    createdAt: serverTs(db),
    updatedAt: serverTs(db),
    ...overrides,
  };
}

function validChannel(db, ownerUid, overrides = {}) {
  return {
    ownerUid,
    name: 'قناة التدريب العام',
    description: 'قناة لمشاركة الدروس والملفات',
    category: 'تدريب',
    folderTag: 'التدريب',
    privateChannel: false,
    broadcastOnly: false,
    slowModeSeconds: 0,
    inviteCode: 'LIQ-CHN-ABCDEF',
    createdBy: 'أحمد العراقي',
    memberUids: [ownerUid],
    createdAt: serverTs(db),
    updatedAt: serverTs(db),
    ...overrides,
  };
}

function validChannelPost(db, channelId, authorUid, overrides = {}) {
  return {
    channelId,
    authorUid,
    authorName: 'أحمد العراقي',
    authorRole: 'مشارك',
    content: 'مرحباً بالجميع في قناة التدريب!',
    pinned: false,
    silent: false,
    viewsCount: 1,
    reactionsSummary: '',
    likesCount: 0,
    createdAt: serverTs(db),
    updatedAt: serverTs(db),
    ...overrides,
  };
}

function validDirectMessage(db, senderUid, receiverUid, overrides = {}) {
  const sorted = [senderUid, receiverUid].sort();
  return {
    conversationKey: `${sorted[0]}_${sorted[1]}`,
    participantUids: [senderUid, receiverUid],
    senderUid,
    receiverUid,
    senderName: 'أحمد العراقي',
    content: 'السلام عليكم، كيف حالك؟',
    messageType: 'text',
    videoCall: false,
    read: false,
    createdAt: serverTs(db),
    ...overrides,
  };
}

before(async () => {
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      host: '127.0.0.1',
      port: 8085,
      rules: RULES,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  await testEnv.clearFirestore();
});

describe('Liqaa Zero-Trust Firestore Security Rules', () => {
  it('denies all unauthenticated reads and writes across collections', async () => {
    const anonDb = testEnv.unauthenticatedContext().firestore();
    await assertFails(anonDb.collection('users').doc(ALICE_UID).get());
    await assertFails(anonDb.collection('public_profiles').doc(ALICE_UID).get());
    await assertFails(anonDb.collection('public_profiles').where('active', '==', true).get());
    await assertFails(anonDb.collection('users').doc(ALICE_UID).set(validPrivateUser(anonDb, ALICE_UID)));
    await assertFails(anonDb.collection('channels').doc('ch1').set(validChannel(anonDb, ALICE_UID)));
    await assertFails(anonDb.collection('direct_messages').get());
  });

  it('enforces PII isolation between /users and /public_profiles and blocks role self-escalation', async () => {
    const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
    const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
    const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
      email: 'skandar.Iraqi@gmail.com',
      email_verified: true,
    }).firestore();

    // Alice creates her own private user doc and public profile
    await assertSucceeds(aliceDb.collection('users').doc(ALICE_UID).set(validPrivateUser(aliceDb, ALICE_UID)));
    await assertSucceeds(aliceDb.collection('public_profiles').doc(ALICE_UID).set(validPublicProfile(aliceDb, ALICE_UID)));

    // Bob cannot self-escalate role to مدير on create; Alice cannot on update
    await assertFails(
      bobDb.collection('users').doc(BOB_UID).set(validPrivateUser(bobDb, BOB_UID, { role: 'مدير' }))
    );
    await assertFails(
      aliceDb.collection('users').doc(ALICE_UID).update({ role: 'مدير', updatedAt: serverTs(aliceDb) })
    );

    // Bob CANNOT read Alice's private /users doc (PII isolated)
    await assertFails(bobDb.collection('users').doc(ALICE_UID).get());
    await assertFails(bobDb.collection('users').get());

    // Bob CAN read Alice's non-PII public profile & list active profiles
    await assertSucceeds(bobDb.collection('public_profiles').doc(ALICE_UID).get());
    await assertSucceeds(bobDb.collection('public_profiles').where('active', '==', true).get());

    // Admin CAN read private user docs and promote role
    await assertSucceeds(adminDb.collection('users').doc(ALICE_UID).get());
    await assertSucceeds(
      adminDb.collection('users').doc(ALICE_UID).update({ role: 'مدرب', updatedAt: serverTs(adminDb) })
    );

    // Shadow update / extra field injection is rejected
    await assertFails(
      aliceDb.collection('users').doc(ALICE_UID).update({ isSuperAdmin: true, updatedAt: serverTs(aliceDb) })
    );

    // Immutable createdAt cannot be modified on update
    await assertFails(
      aliceDb.collection('users').doc(ALICE_UID).update({
        createdAt: new Date(1000),
        updatedAt: serverTs(aliceDb),
      })
    );

    // Future timestamps are rejected
    await assertFails(
      bobDb.collection('users').doc(BOB_UID).set(
        validPrivateUser(bobDb, BOB_UID, { createdAt: new Date(Date.now() + 86_400_000) })
      )
    );
  });

  it('scopes /users/{uid}/meetings, saved_messages, support_tickets, active_sessions to owner', async () => {
    const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
    const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
    const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
      email: 'skandar.Iraqi@gmail.com',
      email_verified: true,
    }).firestore();

    // Meetings
    await assertSucceeds(
      aliceDb.collection('users').doc(ALICE_UID).collection('meetings').doc('mtg_1').set(validMeeting(aliceDb, ALICE_UID))
    );
    await assertSucceeds(aliceDb.collection('users').doc(ALICE_UID).collection('meetings').get());
    await assertSucceeds(
      aliceDb.collection('users').doc(ALICE_UID).collection('meetings').doc('mtg_1').update({
        status: 'مباشر',
        updatedAt: serverTs(aliceDb),
      })
    );
    await assertFails(bobDb.collection('users').doc(ALICE_UID).collection('meetings').doc('mtg_1').get());
    await assertFails(bobDb.collection('users').doc(ALICE_UID).collection('meetings').get());
    await assertFails(bobDb.collection('users').doc(ALICE_UID).collection('meetings').doc('mtg_1').delete());

    // Saved messages
    await assertSucceeds(
      aliceDb.collection('users').doc(ALICE_UID).collection('saved_messages').doc('sav_1').set({
        ownerUid: ALICE_UID,
        title: 'ملخص الدورة',
        content: 'ملاحظات مهمة للجلسة التدريبية',
        sourceLabel: 'ملاحظة شخصية',
        createdAt: serverTs(aliceDb),
      })
    );
    await assertSucceeds(aliceDb.collection('users').doc(ALICE_UID).collection('saved_messages').get());
    await assertFails(bobDb.collection('users').doc(ALICE_UID).collection('saved_messages').get());

    // Support tickets (owner cannot forge adminReply, admin can reply)
    await assertSucceeds(
      aliceDb.collection('users').doc(ALICE_UID).collection('support_tickets').doc('tkt_1').set({
        ownerUid: ALICE_UID,
        userName: 'أحمد العراقي',
        subject: 'مشكلة في الصوت',
        category: 'الصوت والفيديو',
        message: 'لا أسمع الصوت في الغرفة',
        status: 'مفتوحة',
        adminReply: '',
        createdAt: serverTs(aliceDb),
        updatedAt: serverTs(aliceDb),
      })
    );
    await assertFails(
      aliceDb.collection('users').doc(ALICE_UID).collection('support_tickets').doc('tkt_1').update({
        adminReply: 'مزيف',
        updatedAt: serverTs(aliceDb),
      })
    );
    await assertSucceeds(
      adminDb.collection('users').doc(ALICE_UID).collection('support_tickets').doc('tkt_1').update({
        adminReply: 'تمت مراجعة المشكلة وإصلاح الإعدادات.',
        status: 'تم الحل',
        updatedAt: serverTs(adminDb),
      })
    );
    await assertFails(bobDb.collection('users').doc(ALICE_UID).collection('support_tickets').get());

    // Active sessions
    await assertSucceeds(
      aliceDb.collection('users').doc(ALICE_UID).collection('active_sessions').doc('sess_1').set({
        ownerUid: ALICE_UID,
        deviceName: 'Pixel 9',
        platform: 'Android',
        appVersion: 'لقاء 2.0',
        currentDevice: true,
        lastActiveMillis: Date.now(),
        createdAt: serverTs(aliceDb),
      })
    );
    await assertFails(bobDb.collection('users').doc(ALICE_UID).collection('active_sessions').get());
  });

  it('enforces public/private channel access and post reactions vs author edits', async () => {
    const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
    const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
    const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();

    // Public channel created by Alice
    await assertSucceeds(aliceDb.collection('channels').doc('ch_public').set(validChannel(aliceDb, ALICE_UID)));
    await assertSucceeds(bobDb.collection('channels').where('privateChannel', '==', false).get());

    // Private channel created by Alice with Bob as member (Charlie excluded)
    await assertSucceeds(
      aliceDb.collection('channels').doc('ch_private').set(
        validChannel(aliceDb, ALICE_UID, {
          name: 'فريق الإدارة',
          privateChannel: true,
          memberUids: [ALICE_UID, BOB_UID],
        })
      )
    );
    await assertSucceeds(bobDb.collection('channels').doc('ch_private').get());
    await assertFails(charlieDb.collection('channels').doc('ch_private').get());

    // Posts inside public channel
    await assertSucceeds(
      aliceDb.collection('channels').doc('ch_public').collection('posts').doc('p1').set(
        validChannelPost(aliceDb, 'ch_public', ALICE_UID)
      )
    );
    await assertSucceeds(bobDb.collection('channels').doc('ch_public').collection('posts').get());

    // Bob can react to Alice's post (only allowed reaction/counter keys)
    await assertSucceeds(
      bobDb.collection('channels').doc('ch_public').collection('posts').doc('p1').update({
        reactionsSummary: '👍:1',
        likesCount: 1,
        updatedAt: serverTs(bobDb),
      })
    );
    // Bob CANNOT overwrite Alice's post content or delete it
    await assertFails(
      bobDb.collection('channels').doc('ch_public').collection('posts').doc('p1').update({
        content: 'محتوى مخترق',
        updatedAt: serverTs(bobDb),
      })
    );
    await assertFails(bobDb.collection('channels').doc('ch_public').collection('posts').doc('p1').delete());

    // Charlie cannot read or post in private channel
    await assertFails(charlieDb.collection('channels').doc('ch_private').collection('posts').get());
    await assertFails(
      charlieDb.collection('channels').doc('ch_private').collection('posts').doc('p2').set(
        validChannelPost(charlieDb, 'ch_private', CHARLIE_UID)
      )
    );
  });

  it('strictly scopes direct_messages, follows, and call_logs to participants', async () => {
    const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
    const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
    const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();

    // Direct Messages: Alice -> Bob
    await assertSucceeds(
      aliceDb.collection('direct_messages').doc('dm_1').set(validDirectMessage(aliceDb, ALICE_UID, BOB_UID))
    );
    // Alice & Bob can list their own participantUids messages
    await assertSucceeds(
      aliceDb.collection('direct_messages').where('participantUids', 'array-contains', ALICE_UID).get()
    );
    await assertSucceeds(
      bobDb.collection('direct_messages').where('participantUids', 'array-contains', BOB_UID).get()
    );
    // Bob can mark message as read, but cannot alter content
    await assertSucceeds(bobDb.collection('direct_messages').doc('dm_1').update({ read: true }));
    await assertFails(bobDb.collection('direct_messages').doc('dm_1').update({ content: 'تزوير' }));

    // Charlie CANNOT read Alice-Bob DM or run unfiltered list
    await assertFails(charlieDb.collection('direct_messages').doc('dm_1').get());
    await assertFails(charlieDb.collection('direct_messages').get());
    // Alice cannot spoof Bob as sender
    await assertFails(
      aliceDb.collection('direct_messages').doc('dm_spoof').set(validDirectMessage(aliceDb, BOB_UID, CHARLIE_UID))
    );

    // Follows: Alice follows Bob
    await assertSucceeds(
      aliceDb.collection('follows').doc(`${ALICE_UID}_${BOB_UID}`).set({
        followerUid: ALICE_UID,
        followingUid: BOB_UID,
        createdAt: serverTs(aliceDb),
      })
    );
    // Self-follow rejected
    await assertFails(
      aliceDb.collection('follows').doc(`${ALICE_UID}_${ALICE_UID}`).set({
        followerUid: ALICE_UID,
        followingUid: ALICE_UID,
        createdAt: serverTs(aliceDb),
      })
    );
    await assertSucceeds(aliceDb.collection('follows').where('followerUid', '==', ALICE_UID).get());
    await assertFails(charlieDb.collection('follows').doc(`${ALICE_UID}_${BOB_UID}`).get());
    await assertFails(bobDb.collection('follows').doc(`${ALICE_UID}_${BOB_UID}`).delete());
    await assertSucceeds(aliceDb.collection('follows').doc(`${ALICE_UID}_${BOB_UID}`).delete());

    // Call logs: Alice calls Bob
    await assertSucceeds(
      aliceDb.collection('call_logs').doc('call_1').set({
        participantUids: [ALICE_UID, BOB_UID],
        callerUid: ALICE_UID,
        calleeUid: BOB_UID,
        callerName: 'أحمد العراقي',
        calleeName: 'باسم محمد',
        roomCode: 'LIQ-CALL-991',
        videoCall: true,
        status: 'صادرة',
        createdAt: serverTs(aliceDb),
      })
    );
    await assertSucceeds(
      bobDb.collection('call_logs').where('participantUids', 'array-contains', BOB_UID).get()
    );
    await assertSucceeds(bobDb.collection('call_logs').doc('call_1').update({ status: 'مكتملة' }));
    await assertFails(charlieDb.collection('call_logs').doc('call_1').get());
  });

  it('enforces zero-trust rules for stories, post comments, blocked_users, and UGC content_reports', async () => {
    const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
    const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
    const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
      email: 'skandar.Iraqi@gmail.com',
      email_verified: true,
    }).firestore();

    // 24h Stories
    await assertSucceeds(
      aliceDb.collection('stories').doc('st_1').set({
        authorUid: ALICE_UID,
        authorName: 'أحمد العراقي',
        authorAvatarColorIndex: 1,
        authorBadge: 'عضو',
        caption: 'مساء الخير للجميع!',
        emoji: '✨',
        backgroundStyle: 0,
        viewsCount: 1,
        likesCount: 0,
        expiresAtMillis: Date.now() + 86_400_000,
        createdAt: serverTs(aliceDb),
      })
    );
    await assertSucceeds(bobDb.collection('stories').get());
    await assertSucceeds(bobDb.collection('stories').doc('st_1').update({ viewsCount: 2, likesCount: 1 }));
    await assertFails(bobDb.collection('stories').doc('st_1').update({ caption: 'معدل بشكل غير مصرح' }));
    await assertFails(bobDb.collection('stories').doc('st_1').delete());

    // Channel Post Comments
    await assertSucceeds(aliceDb.collection('channels').doc('ch_c1').set(validChannel(aliceDb, ALICE_UID)));
    await assertSucceeds(
      aliceDb.collection('channels').doc('ch_c1').collection('posts').doc('p_c1').set(
        validChannelPost(aliceDb, 'ch_c1', ALICE_UID)
      )
    );
    await assertSucceeds(
      bobDb.collection('channels').doc('ch_c1').collection('posts').doc('p_c1').collection('comments').doc('cm_1').set({
        channelId: 'ch_c1',
        postId: 'p_c1',
        authorUid: BOB_UID,
        authorName: 'باسم محمد',
        authorRole: 'مشارك',
        content: 'مشاركة رائعة جداً!',
        createdAt: serverTs(bobDb),
      })
    );
    await assertSucceeds(
      aliceDb.collection('channels').doc('ch_c1').collection('posts').doc('p_c1').collection('comments').get()
    );
    await assertFails(
      aliceDb.collection('channels').doc('ch_c1').collection('posts').doc('p_c1').collection('comments').doc('cm_1').delete()
    );
    await assertSucceeds(
      adminDb.collection('channels').doc('ch_c1').collection('posts').doc('p_c1').collection('comments').doc('cm_1').delete()
    );

    // Blocked Users (strictly owner-scoped)
    await assertSucceeds(
      aliceDb.collection('users').doc(ALICE_UID).collection('blocked_users').doc('blk_bob').set({
        ownerUid: ALICE_UID,
        blockedUid: BOB_UID,
        blockedUserName: 'باسم محمد',
        reason: 'إزعاج',
        createdAt: serverTs(aliceDb),
      })
    );
    await assertFails(bobDb.collection('users').doc(ALICE_UID).collection('blocked_users').get());

    // UGC Content Reports (any user creates, only admin lists/moderates)
    await assertSucceeds(
      aliceDb.collection('content_reports').doc('rep_1').set({
        reporterUid: ALICE_UID,
        reporterName: 'أحمد العراقي',
        targetType: 'منشور',
        targetId: 'p_c1',
        targetOwnerName: 'باسم محمد',
        contentSnippet: 'محتوى مخالف',
        reason: 'محتوى مسيء أو غير لائق',
        status: 'قيد المراجعة',
        adminNotes: '',
        createdAt: serverTs(aliceDb),
        updatedAt: serverTs(aliceDb),
      })
    );
    await assertFails(bobDb.collection('content_reports').get());
    await assertFails(bobDb.collection('content_reports').doc('rep_1').get());
    await assertSucceeds(adminDb.collection('content_reports').get());
    await assertSucceeds(
      adminDb.collection('content_reports').doc('rep_1').update({
        status: 'تم الحذف',
        adminNotes: 'تمت إزالة المحتوى المخالف',
        updatedAt: serverTs(adminDb),
      })
    );
  });
});
