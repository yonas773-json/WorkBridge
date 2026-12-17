const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_123";
const BOB_UID = "bob_uid_456";
const OWNER_EMAIL = "yonasinternetexam2@gmail.com";
const SUPER_ADMIN_UID = "super_admin_uid_001";
const ADMIN_UID = "admin_uid_002";
const MODERATOR_UID = "mod_uid_003";
const IMPOSTOR_OWNER_UID = "impostor_email_uid_999";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

async function seedStaffRoles() {
  const now = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await db.collection("admins").doc(SUPER_ADMIN_UID).set({
      userId: SUPER_ADMIN_UID,
      email: OWNER_EMAIL,
      displayName: "Yonas (Founder)",
      role: "SUPER_ADMIN",
      status: "ACTIVE",
      assignedBy: "SYSTEM_MIGRATION",
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("admins").doc(ADMIN_UID).set({
      userId: ADMIN_UID,
      email: "ops.admin@workbridge.global",
      displayName: "Ops Admin",
      role: "ADMIN",
      status: "ACTIVE",
      assignedBy: SUPER_ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("admins").doc(MODERATOR_UID).set({
      userId: MODERATOR_UID,
      email: "trust.mod@workbridge.global",
      displayName: "Trust Moderator",
      role: "MODERATOR",
      status: "ACTIVE",
      assignedBy: SUPER_ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    });
  });
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("jobs").where("status", "==", "ACTIVE").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("system_config").doc("platform").get());
  await assertFails(unauthDb.collection("audit_logs").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      role: "JOB_SEEKER",
      country: "Kenya",
      currency: "USD",
      language: "en",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Email-only owner match WITHOUT /admins/{uid} DB record is strictly DENIED admin access", async () => {
  const now = new Date(Date.now() - 2000);
  const emailOnlyDb = testEnv.authenticatedContext(IMPOSTOR_OWNER_UID, {
    email: OWNER_EMAIL,
    email_verified: true,
  }).firestore();

  // Cannot self-create profile with SUPER_ADMIN/ADMIN/MODERATOR role even with ADMIN_EMAIL
  for (const privilegedRole of ["SUPER_ADMIN", "ADMIN", "MODERATOR"]) {
    await assertFails(
      emailOnlyDb.collection("users").doc(IMPOSTOR_OWNER_UID).set({
        userId: IMPOSTOR_OWNER_UID,
        displayName: "Impostor",
        role: privilegedRole,
        country: "Ethiopia",
        currency: "USD",
        language: "en",
        createdAt: now,
        updatedAt: now,
      })
    );
  }

  // Cannot write /admins or /system_config or read /audit_logs or /reports without /admins/{uid}
  await assertFails(
    emailOnlyDb.collection("admins").doc(IMPOSTOR_OWNER_UID).set({
      userId: IMPOSTOR_OWNER_UID,
      email: OWNER_EMAIL,
      displayName: "Self",
      role: "SUPER_ADMIN",
      status: "ACTIVE",
      assignedBy: IMPOSTOR_OWNER_UID,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(emailOnlyDb.collection("audit_logs").get());
  await assertFails(emailOnlyDb.collection("reports").get());
  await assertFails(
    emailOnlyDb.collection("system_config").doc("platform").set({
      categories: ["Software Development"],
      aiSearchEnabled: true,
      aiCareerMentorEnabled: true,
      aiCvCoachEnabled: true,
      aiScamCheckEnabled: true,
      requireJobApproval: false,
      maintenanceMode: false,
      updatedBy: IMPOSTOR_OWNER_UID,
      updatedAt: now,
    })
  );
});

test("User profile isolation and strict anti-self-role-change protection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const now = new Date(Date.now() - 2000);

  // Reject self-assigned ADMIN / SUPER_ADMIN / MODERATOR on create
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      role: "ADMIN",
      country: "Ethiopia",
      currency: "ETB",
      language: "en",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid JOB_SEEKER create
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Tesfaye",
      email: "alice@example.com",
      role: "JOB_SEEKER",
      accountStatus: "ACTIVE",
      country: "Ethiopia",
      city: "Addis Ababa",
      currency: "ETB",
      timezone: "Africa/Addis_Ababa",
      language: "en",
      skills: ["Kotlin", "Compose"],
      verified: false,
      completionPercent: 65,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cross-user PII read/write rejected
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ displayName: "Hacked", updatedAt: new Date(Date.now() - 500) }));

  // Owner partial update succeeds (without touching role, verified, accountStatus)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      headline: "Android Engineer",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Owner CANNOT change own role from frontend!
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "EMPLOYER",
      updatedAt: new Date(Date.now() - 400),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "SUPER_ADMIN",
      updatedAt: new Date(Date.now() - 400),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      accountStatus: "SUSPENDED",
      updatedAt: new Date(Date.now() - 400),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      verified: true,
      updatedAt: new Date(Date.now() - 400),
    })
  );
});

test("RBAC Matrix: SUPER_ADMIN vs ADMIN vs MODERATOR vs Ordinary Users", async () => {
  await seedStaffRoles();
  const now = new Date(Date.now() - 3000);

  const superAdminDb = testEnv.authenticatedContext(SUPER_ADMIN_UID, { email: OWNER_EMAIL, email_verified: true }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: "ops.admin@workbridge.global", email_verified: true }).firestore();
  const modDb = testEnv.authenticatedContext(MODERATOR_UID, { email: "trust.mod@workbridge.global", email_verified: true }).firestore();
  const employerDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const seekerDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();

  // Seed user, company, job, report
  await assertSucceeds(
    seekerDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob Seeker",
      email: "bob@example.com",
      role: "JOB_SEEKER",
      accountStatus: "ACTIVE",
      country: "Kenya",
      currency: "USD",
      language: "en",
      verified: false,
      completionPercent: 40,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    employerDb.collection("companies").doc("comp_1").set({
      ownerId: ALICE_UID,
      name: "WorkBridge Labs",
      industry: "Software Development",
      country: "United Kingdom",
      verificationStatus: "PENDING",
      status: "ACTIVE",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    employerDb.collection("jobs").doc("job_1").set({
      ownerId: ALICE_UID,
      companyId: "comp_1",
      companyName: "WorkBridge Labs",
      companyVerified: false,
      title: "Remote Kotlin Engineer",
      category: "Software Development",
      country: "United Kingdom",
      workplaceType: "REMOTE",
      employmentType: "Full-time",
      currency: "GBP",
      description: "Build cross-border mobile products with Jetpack Compose.",
      status: "PENDING_APPROVAL",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    seekerDb.collection("reports").doc("rep_1").set({
      reporterId: BOB_UID,
      targetType: "JOB",
      targetId: "job_1",
      targetTitle: "Remote Kotlin Engineer",
      reason: "Check salary accuracy",
      status: "OPEN",
      createdAt: now,
      updatedAt: now,
    })
  );

  // 1. Staff can read their own /admins/{uid} assignment; cannot read other admins unless SUPER_ADMIN
  await assertSucceeds(modDb.collection("admins").doc(MODERATOR_UID).get());
  await assertFails(modDb.collection("admins").doc(SUPER_ADMIN_UID).get());
  await assertFails(adminDb.collection("admins").get());
  await assertSucceeds(superAdminDb.collection("admins").get());

  // 2. ADMIN & MODERATOR CANNOT create/update/delete /admins/*
  await assertFails(
    adminDb.collection("admins").doc("new_mod").set({
      userId: "new_mod",
      email: "new@workbridge.global",
      displayName: "New Mod",
      role: "MODERATOR",
      status: "ACTIVE",
      assignedBy: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(adminDb.collection("admins").doc(SUPER_ADMIN_UID).update({ status: "SUSPENDED", updatedAt: new Date(Date.now() - 500) }));

  // SUPER_ADMIN CAN assign a new MODERATOR and suspend/revoke ADMIN
  await assertSucceeds(
    superAdminDb.collection("admins").doc("new_mod").set({
      userId: "new_mod",
      email: "new@workbridge.global",
      displayName: "New Mod",
      role: "MODERATOR",
      status: "ACTIVE",
      assignedBy: SUPER_ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // 3. system_config/platform: ONLY SUPER_ADMIN can write; signed-in users can read
  await assertFails(
    adminDb.collection("system_config").doc("platform").set({
      categories: ["Software Development"],
      aiSearchEnabled: true,
      aiCareerMentorEnabled: true,
      aiCvCoachEnabled: true,
      aiScamCheckEnabled: true,
      requireJobApproval: false,
      maintenanceMode: false,
      updatedBy: ADMIN_UID,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    superAdminDb.collection("system_config").doc("platform").set({
      categories: ["Software Development", "AI & Data Science"],
      aiSearchEnabled: true,
      aiCareerMentorEnabled: true,
      aiCvCoachEnabled: true,
      aiScamCheckEnabled: true,
      requireJobApproval: true,
      maintenanceMode: false,
      updatedBy: SUPER_ADMIN_UID,
      updatedAt: now,
    })
  );
  await assertSucceeds(seekerDb.collection("system_config").doc("platform").get());

  // 4. MODERATOR scoped permissions: CAN flag job & resolve reports, CANNOT verify company, suspend user, or delete job
  await assertFails(
    modDb.collection("companies").doc("comp_1").update({
      verificationStatus: "VERIFIED",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    modDb.collection("users").doc(BOB_UID).update({
      accountStatus: "SUSPENDED",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(modDb.collection("jobs").doc("job_1").delete());
  await assertSucceeds(
    modDb.collection("jobs").doc("job_1").update({
      status: "FLAGGED",
      scamRiskFlag: true,
      scamRiskNote: "Flagged for moderation review",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(
    modDb.collection("reports").doc("rep_1").update({
      status: "ACTION_TAKEN",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // 5. ADMIN scoped permissions: CAN verify company, approve job, suspend ordinary user, CANNOT change user role or read audit_logs
  await assertSucceeds(
    adminDb.collection("companies").doc("comp_1").update({
      verificationStatus: "VERIFIED",
      updatedAt: new Date(Date.now() - 400),
    })
  );
  await assertSucceeds(
    adminDb.collection("jobs").doc("job_1").update({
      status: "ACTIVE",
      companyVerified: true,
      updatedAt: new Date(Date.now() - 400),
    })
  );
  await assertSucceeds(
    adminDb.collection("users").doc(BOB_UID).update({
      accountStatus: "SUSPENDED",
      updatedAt: new Date(Date.now() - 400),
    })
  );
  // Suspended Bob cannot post a report-bypassing application or project
  await assertFails(
    seekerDb.collection("freelance_projects").doc("proj_suspended").set({
      ownerId: BOB_UID,
      ownerName: "Bob",
      title: "Suspended user project",
      category: "Programming",
      description: "Should fail because user account is suspended.",
      currency: "USD",
      status: "ACTIVE",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    adminDb.collection("users").doc(BOB_UID).update({
      role: "ADMIN",
      updatedAt: new Date(Date.now() - 300),
    })
  );
  await assertFails(adminDb.collection("audit_logs").get());

  // 6. Audit logs: Staff can create matching actorRole; ONLY SUPER_ADMIN can read; nobody can update/delete
  await assertSucceeds(
    adminDb.collection("audit_logs").doc("log_1").set({
      actorId: ADMIN_UID,
      actorEmail: "ops.admin@workbridge.global",
      actorRole: "ADMIN",
      action: "VERIFY_COMPANY",
      targetType: "COMPANY",
      targetId: "comp_1",
      targetLabel: "WorkBridge Labs",
      details: "Verified company registration",
      createdAt: now,
    })
  );
  await assertSucceeds(superAdminDb.collection("audit_logs").get());
  await assertFails(superAdminDb.collection("audit_logs").doc("log_1").delete());

  // 7. SUPER_ADMIN CAN assign roles & delete job
  await assertSucceeds(
    superAdminDb.collection("users").doc(BOB_UID).update({
      accountStatus: "ACTIVE",
      role: "MODERATOR",
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertSucceeds(superAdminDb.collection("jobs").doc("job_1").delete());
});

test("Private subcollections (saved_jobs, resumes, notifications) enforce strict ownership", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("saved_jobs").doc("job_1").set({
      userId: ALICE_UID,
      jobId: "job_1",
      jobTitle: "Compose Engineer",
      companyName: "WorkBridge Labs",
      createdAt: now,
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("saved_jobs").doc("job_1").get()
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("resumes").doc("cv_1").set({
      userId: ALICE_UID,
      title: "Global Tech CV",
      templateStyle: "EXECUTIVE",
      fullName: "Alice Tesfaye",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("resumes").doc("cv_1").get()
  );

  // Notification: sender creates unread notification for Alice; only Alice can read/mark read
  await assertSucceeds(
    bobDb.collection("users").doc(ALICE_UID).collection("notifications").doc("notif_1").set({
      userId: ALICE_UID,
      senderId: BOB_UID,
      title: "Message",
      body: "Hello Alice!",
      category: "MESSAGE",
      read: false,
      createdAt: now,
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("notifications").doc("notif_1").get()
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notifications").doc("notif_1").update({ read: true })
  );
});

test("Applications, freelance projects, and conversations isolate participants cleanly", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("companies").doc("comp_1").set({
      ownerId: ALICE_UID,
      name: "WorkBridge Labs",
      industry: "Software Development",
      country: "Ethiopia",
      verificationStatus: "PENDING",
      status: "ACTIVE",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("jobs").doc("job_1").set({
      ownerId: ALICE_UID,
      companyId: "comp_1",
      companyName: "WorkBridge Labs",
      companyVerified: false,
      title: "Remote Developer",
      category: "Software Development",
      country: "Ethiopia",
      workplaceType: "REMOTE",
      employmentType: "Full-time",
      currency: "USD",
      description: "Build cross-platform products with Jetpack Compose.",
      status: "ACTIVE",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("applications").doc("app_1").set({
      jobId: "job_1",
      jobTitle: "Remote Developer",
      companyName: "WorkBridge Labs",
      applicantId: BOB_UID,
      applicantName: "Bob",
      employerId: ALICE_UID,
      status: "SUBMITTED",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("applications").doc("app_1").update({
      status: "INTERVIEW",
      interviewNote: "Thursday 14:00 UTC",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Conversation & message restricted to participants
  const convId = `${ALICE_UID}_${BOB_UID}`;
  await assertSucceeds(
    bobDb.collection("conversations").doc(convId).set({
      participantIds: [ALICE_UID, BOB_UID],
      participantNames: ["Alice", "Bob"],
      contextTitle: "Remote Developer",
      lastMessage: "Excited to interview!",
      lastSenderId: BOB_UID,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("conversations").doc(convId).collection("messages").doc("msg_1").set({
      conversationId: convId,
      senderId: BOB_UID,
      senderName: "Bob",
      participantIds: [ALICE_UID, BOB_UID],
      body: "Excited to interview!",
      readBy: [BOB_UID],
      createdAt: now,
    })
  );
  const carolDb = testEnv.authenticatedContext("carol_uid_789", { email: "carol@example.com", email_verified: true }).firestore();
  await assertFails(carolDb.collection("conversations").doc(convId).get());
  await assertFails(carolDb.collection("conversations").doc(convId).collection("messages").doc("msg_1").get());
});

