# Google Drive Multi-User Sync Setup Guide

MyNotes works immediately in **Local-Only Offline Mode** without any cloud setup. When you're ready to enable live multi-user sync via your shared `App_MyNotes` Google Drive folder, follow these one-time steps.

---

## 1. Create a Google Cloud Project & Enable Drive API

1. Open [Google Cloud Console](https://console.cloud.google.com/) and create a new project (e.g., `MyNotes Sync`).
2. Go to **APIs & Services → Library**, search for **Google Drive API**, and click **Enable**.
3. Go to **APIs & Services → OAuth consent screen**:
   - Choose **External** (unless using a Google Workspace org).
   - Fill in App Name (`MyNotes`) and your email.
   - Under **Scopes**, add `https://www.googleapis.com/auth/drive`.
   - Under **Test users**, add the Gmail addresses of everyone who will use the app (you + any household members).

---

## 2. Create an Android OAuth 2.0 Client ID

Google Identity on Android authenticates using your app's **package name** and **signing certificate SHA-1**—no client secret is embedded in the APK.

1. Find your debug/release keystore SHA-1:
   ```bash
   ./gradlew signingReport
   ```
   Copy the `SHA1` fingerprint under `Variant: debug` (or your release keystore if signing releases).
2. In Google Cloud Console, go to **APIs & Services → Credentials → Create Credentials → OAuth client ID**.
3. Select **Android** as the Application type:
   - **Package name**: `com.brbeamah.mynotes`
   - **SHA-1 certificate fingerprint**: paste your SHA-1 from step 1.
4. Click **Create**. (Wait ~5 minutes for Google to propagate the new Android OAuth client.)

---

## 3. Share the `App_MyNotes` Folder for Multi-User Access

1. In Google Drive, open your **`App_MyNotes`** folder.
2. Click **Share** and grant **Editor** access to each family/household member's Google account.
3. Inside the folder, MyNotes will automatically maintain:
   - `mynotes_db.json` — canonical JSON database with record-level timestamps and soft-delete tombstones for conflict-free merging.
   - `media/` — compressed JPEG photo attachments synced lazily across devices.

---

## 4. Connect the App on Each Android Phone

1. Open **MyNotes → Settings (gear icon)**.
2. Tap **Connect Drive** and approve Google Drive access.
3. Leave the Folder Name as `App_MyNotes` (the app auto-discovers it in both *My Drive* and *Shared with me*), or paste the exact Drive Folder ID from the folder URL (`https://drive.google.com/drive/folders/<FOLDER_ID>`).
4. Toggle off **Local-Only Offline Mode** if not already turned off automatically, then tap **Sync Now**.

Every edit now syncs automatically in the background after ~3 seconds (or queues via WorkManager while offline) and merges cleanly with edits from other phones!
