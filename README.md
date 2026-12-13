# MyNotes — Maintenance Tracker & Notes App (Android)

A native Android (**Kotlin + Jetpack Compose + Material You**) maintenance tracker and Markdown notes app designed for Pixel 9 Pro and Android 12+ devices, with fast local-only Room storage and single-file `.zip` backup & restore.

## Key Features
- **Maintenance Scheduling**: Track **Repetitive** tasks (e.g., *Oil Change* every 6 months), **As-Needed** events (e.g., *Replace Tires*), and **Inspections** (e.g., *Check Water Softener Salt Level*).
- **Default & 1-Time Custom Due Dates**: Next due date auto-calculates from the task's interval when logging completion, with a 1-time custom date override per log.
- **Inspection-to-Action Workflow**: 1-tap *Needs Action / Trigger Follow-Up* toggle when logging an inspection to schedule a linked task or create a new follow-up task with inherited tags.
- **Permanent Task Reference Notes**: Store structured key-value specs (wrench sizes, part numbers, capacities), Markdown instructions, and compressed camera/gallery photos directly on each task.
- **Grouped Tags & Multi-View Filtering**: Organize tags into groups (*Vehicles*, *Rooms*, *Systems*) and filter tasks, notes, and full chronological maintenance history by any tag or task type.
- **Standalone Markdown Notes**: Write pinned Markdown notes with formatting toolbar, live preview, tags, photo attachments, and global full-text search across notes, tasks, specs, and logs.
- **Pixel 9 Pro Material You UI & Glance Widget**: Dynamic Color matching your wallpaper, Light/Dark mode, and a Material You Home Screen Widget (no push notifications).
- **1-Tap Full Backup & Restore (`.zip`)**: Export your entire database + all attached photos into a single `.zip` file via Android's built-in file picker (save directly to **Google Drive**, **Downloads**, or anywhere else—no sign-in or OAuth setup required). Restore with **Replace All** (ideal after reinstalling a new APK) or **Merge**.

## Building & Installing
1. **GitHub Actions APK**: Every push to `main` runs unit tests and builds an installable `app-debug.apk` available under the **Actions → Build Android APK** workflow artifacts.
2. **Local Build**:
   ```bash
   ./gradlew testDebugUnitTest assembleDebug
   ```
   The APK is output to `app/build/outputs/apk/debug/app-debug.apk`.
