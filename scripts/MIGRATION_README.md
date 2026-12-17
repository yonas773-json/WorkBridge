# WorkBridge Super Admin Server-Side Migration Guide

WorkBridge uses **zero-trust backend verification** for `SUPER_ADMIN`, `ADMIN`, and `MODERATOR` privileges.
Registering or signing in with the founder email alone **does not** grant administrative access until the authoritative `/admins/{uid}` record is assigned server-side.

## Prerequisites
1. The founder signs into the WorkBridge Android app once with Google (`yonasinternetexam2@gmail.com`) so Firebase Auth creates their verified account UID.
2. Download a Firebase Service Account key JSON from **Firebase Console -> Project Settings -> Service Accounts** (keep it outside source control; never commit it).
3. Install `firebase-admin` in a temporary directory or inside `scripts/`:
   ```bash
   npm install --no-save firebase-admin
   ```

## Assign the Initial `SUPER_ADMIN` Role
Run the idempotent migration script from the project root:

```bash
export ADMIN_EMAIL="yonasinternetexam2@gmail.com"
export GOOGLE_APPLICATION_CREDENTIALS="/path/to/service-account.json"
export FIRESTORE_DATABASE_ID="ai-studio-android-workbrid-9310ca17-f8f5-485c-bdb9-0f66c4a1f682"

node scripts/assign_super_admin.mjs
```

### What This Script Does (Non-Destructive)
- Looks up the verified Firebase Auth user by `ADMIN_EMAIL`.
- Creates/merges `/admins/{uid}` with `role: "SUPER_ADMIN"` and `status: "ACTIVE"`.
- Updates `role: "SUPER_ADMIN"`, `verified: true`, and `accountStatus: "ACTIVE"` on `/users/{uid}` without overwriting any existing jobs, companies, applications, CVs, or profile fields.
- Initializes `/system_config/platform` defaults only if the document does not already exist.
- Records an immutable `ASSIGN_SUPER_ADMIN` entry in `/audit_logs`.

## Granting Additional `ADMIN` or `MODERATOR` Roles
Once `SUPER_ADMIN` is active, the owner can sign in to WorkBridge, open **Super Admin Console -> Admins & RBAC**, and assign or revoke `ADMIN` or `MODERATOR` permissions for registered users.
