# MyNotes — Maintenance Tracker & Notes App (Android)

A native Android (**Kotlin + Jetpack Compose + Material You**) maintenance tracker and Markdown notes app designed for Pixel 9 Pro and Android 12+ devices, with local-first Room storage and live multi-user Google Drive sync.

## Key Features
- **Maintenance Scheduling**: Track **Repetitive** tasks (e.g., *Oil Change* every 6 months), **As-Needed** events (e.g., *Replace Tires*), and **Inspections** (e.g., *Check Water Softener Salt Level*).
- **Default & 1-Time Custom Due Dates**: Next due date auto-calculates from the task's interval when logging completion, with a 1-time custom date override per log.
- **Inspection-to-Action Workflow**: 1-tap *Needs Action / Trigger Follow-Up* toggle when logging an inspection to schedule a linked task or create a new follow-up task with inherited tags.
- **Permanent Task Reference Notes**: Store structured key-value specs (wrench sizes, part numbers, capacities), Markdown instructions, and compressed camera/gallery photos directly on each task.
- **Grouped Tags & Multi-View Filtering**: Organize tags into groups (*Vehicles*, *Rooms*, *Systems*) and filter tasks, notes, and full chronological maintenance history by any tag or task type.
- **Standalone Markdown Notes**: Write pinned Markdown notes with formatting toolbar, live preview, tags, photo attachments, and global full-text search across notes, tasks, specs, and logs.
- **Pixel 9 Pro Material You UI & Glance Widget**: Dynamic Color matching your wallpaper, Light/Dark mode, and a Material You Home Screen Widget (no push notifications).
- **Multi-User Google Drive Sync**: Local Room (SQLite) database synced via `App_MyNotes/mynotes_db.json` (record-level timestamp + tombstone conflict merging) and `App_MyNotes/media/` for photos.

## Building & Installing
1. **GitHub Actions APK**: Every push to `main` runs unit tests and builds an installable `app-debug.apk` available under the **Actions → Build Android APK** workflow artifacts.
2. **Local Build**:
   ```bash
   ./gradlew testDebugUnitTest assembleDebug
   ```
   The APK is output to `app/build/outputs/apk/debug/app-debug.apk`.

## Google Drive Sync Setup
See [docs/GOOGLE_DRIVE_SETUP.md](docs/GOOGLE_DRIVE_SETUP.md) for the step-by-step Google Cloud OAuth and multi-user shared folder setup instructions. The app also supports **Local-Only Offline Mode** right out of the box.
