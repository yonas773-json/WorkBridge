import { initializeApp, cert, applicationDefault } from "firebase-admin/app";
import { getAuth } from "firebase-admin/auth";
import { getFirestore, FieldValue } from "firebase-admin/firestore";
import fs from "node:fs";

const ADMIN_EMAIL = (process.env.ADMIN_EMAIL || "yonasinternetexam2@gmail.com").trim().toLowerCase();
const FIRESTORE_DATABASE_ID =
  process.env.FIRESTORE_DATABASE_ID ||
  "ai-studio-android-workbrid-9310ca17-f8f5-485c-bdb9-0f66c4a1f682";

const DEFAULT_CATEGORIES = [
  "Information Technology",
  "Software Development",
  "Data Science",
  "Artificial Intelligence",
  "Marketing",
  "Customer Service",
  "Engineering",
  "Healthcare",
  "Education",
  "Finance",
  "Design",
  "Administration",
  "Remote Freelancing",
  "Digital Marketing",
  "Data Annotation",
];

const DEFAULT_PROJECT_ID =
  process.env.FIREBASE_PROJECT_ID || "gen-lang-client-0115972490";

function initAdmin() {
  const keyPath = process.env.GOOGLE_APPLICATION_CREDENTIALS;
  if (keyPath && fs.existsSync(keyPath)) {
    const serviceAccount = JSON.parse(fs.readFileSync(keyPath, "utf8"));
    return initializeApp({
      credential: cert(serviceAccount),
      projectId: serviceAccount.project_id || DEFAULT_PROJECT_ID,
    });
  }
  return initializeApp({
    credential: applicationDefault(),
    projectId: DEFAULT_PROJECT_ID,
  });
}

async function run() {
  if (!ADMIN_EMAIL || !ADMIN_EMAIL.includes("@")) {
    throw new Error("Set a valid ADMIN_EMAIL environment variable.");
  }

  const app = initAdmin();
  const auth = getAuth(app);
  const db = getFirestore(app, FIRESTORE_DATABASE_ID);

  console.log(`Looking up Firebase Auth user for ADMIN_EMAIL=${ADMIN_EMAIL}...`);
  const userRecord = await auth.getUserByEmail(ADMIN_EMAIL);

  if (!userRecord.emailVerified && !process.argv.includes("--allow-unverified")) {
    throw new Error(
      `Account ${ADMIN_EMAIL} (uid=${userRecord.uid}) does not have a verified email. Sign in with Google first or pass --allow-unverified.`
    );
  }

  const uid = userRecord.uid;
  const displayName = (userRecord.displayName || "WorkBridge Founder").slice(0, 120);

  // 1. Assign authoritative SUPER_ADMIN record in /admins/{uid} (non-destructive merge)
  const adminRef = db.collection("admins").doc(uid);
  const existingAdmin = await adminRef.get();
  const adminPayload = {
    userId: uid,
    email: userRecord.email || ADMIN_EMAIL,
    displayName,
    role: "SUPER_ADMIN",
    status: "ACTIVE",
    assignedBy: "SERVER_MIGRATION",
    updatedAt: FieldValue.serverTimestamp(),
  };
  if (!existingAdmin.exists) {
    adminPayload.createdAt = FieldValue.serverTimestamp();
  }
  await adminRef.set(adminPayload, { merge: true });

  // 2. Sync /users/{uid} role without overwriting any existing user profile fields
  const userRef = db.collection("users").doc(uid);
  const existingUser = await userRef.get();
  if (existingUser.exists) {
    await userRef.update({
      role: "SUPER_ADMIN",
      verified: true,
      accountStatus: "ACTIVE",
      updatedAt: FieldValue.serverTimestamp(),
    });
  } else {
    await userRef.set({
      userId: uid,
      displayName,
      email: userRecord.email || ADMIN_EMAIL,
      role: "SUPER_ADMIN",
      accountStatus: "ACTIVE",
      headline: "Founder & Super Administrator",
      country: "Global / Remote",
      currency: "USD",
      timezone: "UTC",
      language: "en",
      verified: true,
      completionPercent: 80,
      createdAt: FieldValue.serverTimestamp(),
      updatedAt: FieldValue.serverTimestamp(),
    });
  }

  // 3. Initialize /system_config/platform ONLY if it does not yet exist
  const configRef = db.collection("system_config").doc("platform");
  const configSnap = await configRef.get();
  if (!configSnap.exists) {
    await configRef.set({
      categories: DEFAULT_CATEGORIES,
      aiSearchEnabled: true,
      aiCareerMentorEnabled: true,
      aiCvCoachEnabled: true,
      aiScamCheckEnabled: true,
      requireJobApproval: false,
      maintenanceMode: false,
      updatedBy: uid,
      updatedAt: FieldValue.serverTimestamp(),
    });
  }

  // 4. Write immutable migration audit record
  await db.collection("audit_logs").doc().set({
    actorId: uid,
    actorEmail: userRecord.email || ADMIN_EMAIL,
    actorRole: "SUPER_ADMIN",
    action: "ASSIGN_SUPER_ADMIN",
    targetType: "ADMIN",
    targetId: uid,
    targetLabel: `${displayName} (${ADMIN_EMAIL})`,
    details: "Server-side SUPER_ADMIN database role assignment completed.",
    createdAt: FieldValue.serverTimestamp(),
  });

  console.log(`SUCCESS: Assigned SUPER_ADMIN to ${ADMIN_EMAIL} (uid=${uid}) on database ${FIRESTORE_DATABASE_ID}.`);
}

run().catch((err) => {
  console.error("Migration failed:", err.message || err);
  process.exit(1);
});
