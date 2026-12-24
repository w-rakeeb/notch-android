# Notch for Android

[Download the latest APK](https://github.com/w-rakeeb/notch-android/releases/latest/download/Notch.apk) · [Release history](https://github.com/w-rakeeb/notch-android/releases)

## 1.0.0

- Capture a task, note or idea from the home screen, launcher shortcut or Android share menu.
- Organize by project, pin important entries and search your notes.
- Browse upcoming reminders. Complete or snooze them directly from notifications.
- Invite a partner to a single encrypted project using a private code.
- Choose a theme, font and accent. Export and restore local JSON backups.

Requires Android 8 or later. Install updates over your existing app to preserve local data.

### Sharing and privacy

Open **Projects**, create a project, then choose **⋯ → Share with a partner**. The other person uses **Projects → Join a shared project**. Everyone with a code can read and edit the entire shared project. Keep the code private.

Project sync runs on open and after edits, with optional two-minute checks while the app is in use. Open Notch to fetch new shared reminders. The latest edit to an entry wins. A shared project has a 192 KiB encrypted size limit.

The shared service is a small personal deployment with limited capacity. The Vercel service stores encrypted projects in a private GitHub repository. Older encrypted revisions remain in Git history. Disconnecting retains a local copy. It does not revoke an invitation or remove remote data.

Local backups include readable notes and exclude invitation codes. Store them privately. Enable notifications and precise alarms for timely reminders.

Created by [w-rakeeb](https://github.com/w-rakeeb).
