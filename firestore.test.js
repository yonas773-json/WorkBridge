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
const ADMIN_EMAIL = "yonasinternetexam2@gmail.com";
const ADMIN_UID = "admin_uid_999";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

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

test("User profile isolation, no self-admin escalation, and valid partial update", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const now = new Date(Date.now() - 2000);

  // Reject self-assigned ADMIN role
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

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      role: "JOB_SEEKER",
      country: "Ethiopia",
      currency: "ETB",
      language: "en",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: now,
    })
  );

  // Valid create
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Tesfaye",
      email: "alice@example.com",
      role: "JOB_SEEKER",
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

  // Owner partial update succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      headline: "Android Engineer",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Ghost field rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      verified: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("User subcollections: saved_jobs, resumes, notifications", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("saved_jobs").doc("job_1").set({
      userId: ALICE_UID,
      jobId: "job_1",
      jobTitle: "Android Developer",
      companyName: "BridgeTech",
      location: "Remote",
      salarySummary: "USD 60,000 - 80,000",
      createdAt: now,
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("saved_jobs").get());

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("resumes").doc("cv_1").set({
      userId: ALICE_UID,
      title: "Senior Mobile CV",
      templateStyle: "EXECUTIVE",
      fullName: "Alice Tesfaye",
      skills: ["Kotlin", "Firebase"],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob can send notification to Alice with senderId == BOB_UID, cannot read Alice's notifications
  await assertSucceeds(
    bobDb.collection("users").doc(ALICE_UID).collection("notifications").doc("notif_1").set({
      userId: ALICE_UID,
      senderId: BOB_UID,
      title: "Interview Invitation",
      body: "You are invited for an interview.",
      category: "INTERVIEW",
      read: false,
      createdAt: now,
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("notifications").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("notifications").doc("notif_1").update({ read: true }));
});

test("Companies, jobs, applications, and query alignment", async () => {
  const employerDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const seekerDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 3000);

  await assertSucceeds(
    employerDb.collection("companies").doc("comp_1").set({
      ownerId: ALICE_UID,
      name: "WorkBridge Labs",
      industry: "Software Development",
      country: "United Kingdom",
      city: "London",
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
      salaryMin: 55000,
      salaryMax: 75000,
      description: "Build cross-border mobile products with Jetpack Compose.",
      status: "ACTIVE",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Unfiltered jobs query must fail; filtered ACTIVE query succeeds
  await assertFails(seekerDb.collection("jobs").get());
  await assertSucceeds(seekerDb.collection("jobs").where("status", "==", "ACTIVE").get());

  // Seeker submits application
  await assertSucceeds(
    seekerDb.collection("applications").doc("app_1").set({
      jobId: "job_1",
      jobTitle: "Remote Kotlin Engineer",
      companyName: "WorkBridge Labs",
      applicantId: BOB_UID,
      applicantName: "Bob Mensah",
      employerId: ALICE_UID,
      coverLetter: "Excited to contribute globally.",
      status: "SUBMITTED",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Employer updates status to SHORTLISTED, then ACCEPTED (terminal)
  await assertSucceeds(
    employerDb.collection("applications").doc("app_1").update({
      status: "SHORTLISTED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    employerDb.collection("applications").doc("app_1").update({
      status: "ACCEPTED",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Terminal state lock prevents further employer/applicant mutation
  await assertFails(
    employerDb.collection("applications").doc("app_1").update({
      status: "REJECTED",
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Freelance projects, proposals, conversations, messages, reports, and verified Admin access", async () => {
  const clientDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const freelancerDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const spoofedAdminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: false }).firestore();
  const realAdminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const now = new Date(Date.now() - 3000);

  await assertSucceeds(
    clientDb.collection("freelance_projects").doc("proj_1").set({
      ownerId: ALICE_UID,
      ownerName: "Alice",
      title: "Translate onboarding guide",
      category: "Translation",
      description: "Translate 20 pages into French and Spanish.",
      budgetMin: 300,
      budgetMax: 500,
      currency: "USD",
      status: "ACTIVE",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    freelancerDb.collection("proposals").doc("prop_1").set({
      projectId: "proj_1",
      projectTitle: "Translate onboarding guide",
      clientId: ALICE_UID,
      freelancerId: BOB_UID,
      freelancerName: "Bob",
      coverLetter: "Certified multilingual translator with 5 years experience.",
      bidAmount: 420,
      currency: "USD",
      deliveryDays: 5,
      status: "SUBMITTED",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Conversation & message with denormalized participantIds
  await assertSucceeds(
    clientDb.collection("conversations").doc("conv_1").set({
      participantIds: [ALICE_UID, BOB_UID],
      participantNames: ["Alice", "Bob"],
      lastMessage: "Hello Bob!",
      lastSenderId: ALICE_UID,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    freelancerDb.collection("conversations").doc("conv_1").collection("messages").doc("msg_1").set({
      conversationId: "conv_1",
      senderId: BOB_UID,
      senderName: "Bob",
      participantIds: [ALICE_UID, BOB_UID],
      body: "Hi Alice, happy to start!",
      readBy: [BOB_UID],
      createdAt: now,
    })
  );
  await assertSucceeds(
    freelancerDb.collection("conversations").doc("conv_1").collection("messages").where("participantIds", "array-contains", BOB_UID).get()
  );

  // Report creation & Admin-only moderation (spoofed unverified email must fail!)
  await assertSucceeds(
    freelancerDb.collection("reports").doc("rep_1").set({
      reporterId: BOB_UID,
      targetType: "JOB",
      targetId: "job_99",
      targetTitle: "Suspicious fee job",
      reason: "Requests upfront fee",
      status: "OPEN",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(spoofedAdminDb.collection("reports").get());
  await assertSucceeds(realAdminDb.collection("reports").get());
  await assertSucceeds(
    realAdminDb.collection("reports").doc("rep_1").update({
      status: "ACTION_TAKEN",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});
