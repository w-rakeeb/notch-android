<p align="center">
  <picture><source media="(prefers-color-scheme: dark)" srcset="showcase/notch-lockup-dark.svg"><img src="showcase/notch-lockup.svg" width="224" alt="Notch"></picture>
</p>

<p align="center">An offline Android notebook for tasks, reminders and focus timers.</p>

<p align="center">
  <a href="https://github.com/w-rakeeb/notch-android/releases/latest/download/Notch.apk"><picture><source media="(prefers-color-scheme: dark)" srcset="showcase/download-dark.svg"><img src="showcase/download.svg" width="157" alt="Download the signed APK"></picture></a>&nbsp;&nbsp;<a href="https://notch-android.vercel.app/"><picture><source media="(prefers-color-scheme: dark)" srcset="showcase/tour-dark.svg"><img src="showcase/tour.svg" width="111" alt="App tour"></picture></a>
</p>

<p align="center">
<picture>
  <source media="(max-width: 680px)" srcset="showcase/inbox-small.png">
  <img src="showcase/inbox.png" width="100%" alt="Notch in Graphite. The Solid home screen groups a photo idea in Inbox and two tasks in Studio.">
</picture>
</p>

<p align="center">
  <a href="https://github.com/w-rakeeb/notch-android/releases/latest"><img alt="Latest stable release" src="https://img.shields.io/github/v/release/w-rakeeb/notch-android?label=Release&amp;style=flat&amp;labelColor=242830&amp;color=43546A"></a>
  <a href="https://github.com/w-rakeeb/notch-android/releases"><img alt="Total downloads" src="https://img.shields.io/github/downloads/w-rakeeb/notch-android/total?label=Downloads&amp;style=flat&amp;labelColor=242830&amp;color=43546A"></a>
  <a href="docs/Getting-Started.md"><img alt="Android 8 or later" src="https://img.shields.io/badge/Android-8%2B-43546A?style=flat&amp;labelColor=242830&amp;color=43546A"></a>
  <a href="https://github.com/w-rakeeb/notch-android/releases/tag/v1.4.3"><img alt="APK size 855 KiB" src="https://img.shields.io/badge/APK-855%20KiB-43546A?style=flat&amp;labelColor=242830&amp;color=43546A"></a>
  <a href="LICENSE"><img alt="GPL v3 only" src="https://img.shields.io/badge/License-GPL--3.0--only-43546A?style=flat&amp;labelColor=242830&amp;color=43546A"></a>
</p>

## From inbox to project

Capture a thought in **Inbox** or add it directly to a project. Tap the grid icon to choose **Cards**, **Compact** or **By project**. Tap a project heading to collapse it or hold it to open the folder.

[Full-size screenshots](docs/Screenshots.md) · [Quick start](docs/Getting-Started.md) · [Feature guide](docs/Features.md) · [Preview colors](https://notch-android.vercel.app/#appearance)

<p align="center">
<picture>
  <source media="(max-width: 680px)" srcset="showcase/tools-small.png">
  <img src="showcase/tools.png" width="100%" alt="A 25-minute Pomo session for sketching a cover, alongside countdowns to birthdays, anniversaries and events.">
</picture>
</p>

## Timers and important dates

- **Focus** — Hold a task and choose **Focus on this**. Set work and break lengths or record laps with the stopwatch. History shows daily and weekly totals.
- **Dates** — Save birthdays with or without a year. Set several alerts for the same date, up to 30 days ahead.
- **Upcoming** — See the next seven days of tasks and events together.

For a timing check, open **Settings → Reminder diagnostics** and tap **Test in 30 seconds**. Precise is the default and can show your next reminder in Android’s clock. [Compare reminder modes](docs/Reminders.md)

<p align="center">
<picture>
  <source media="(max-width: 680px)" srcset="showcase/together-small.png">
  <img src="showcase/together.png" width="100%" alt="Notch in Solid light mode. Share selected entries, specific projects or everything with a partner.">
</picture>
</p>

## Share a project by code

Open **Projects → Share**. Send selected entries as a separate copy, or choose a whole project to keep editing together. Your partner taps the link icon in Projects and enters your code. Anyone with the code can edit the shared project, so send it privately.

Notch syncs on open and after edits. Optional background checks run roughly every 15 minutes and Android can delay them. Use **Sync now** for time-sensitive changes. [Sharing guide](docs/Sharing.md)

## Installation and backups

<details>
<summary><strong>Install or update on Android 8+</strong></summary>

Open the [signed APK](https://github.com/w-rakeeb/notch-android/releases/latest/download/Notch.apk) on your phone. If prompted, allow installation for the browser or file manager that opened it. You can turn that permission off again after installing. Enable notifications and Alarms & reminders for timed alerts.

Use **Settings → Check for updates** and install over the current official app to keep your data.

</details>

<details>
<summary><strong>Protect your data when switching phones</strong></summary>

Export a file in **Settings → Backup & restore** before changing phones. Keep it private. It contains readable entries, dates and reminders. Save project codes separately to reconnect. Focus history stays on the original phone.

Local use requires no account. Shared projects are encrypted on your phone before transfer through Vercel to private GitHub storage. Each has a 192 KiB limit. Disconnecting leaves previous codes and encrypted history intact. [Privacy details](PRIVACY.md)

</details>

<details>
<summary><strong>Verify Notch 1.4.3</strong></summary>

Compare the SHA-256 of [Notch.apk](https://github.com/w-rakeeb/notch-android/releases/download/v1.4.3/Notch.apk) with the value below.

```text
5edca756b9adbb665052a17d5b0216e57ff26999282b9633c41f464d32c576d0
```

</details>

## Open source

Notch for Android is licensed under [GNU GPL v3 only](LICENSE) and distributed without warranty. The hosted sync service runs separately. See [third-party notices](THIRD_PARTY_LICENSES.md) for the fonts and icons.

| Explore | Resources |
| --- | --- |
| **Use Notch** | [Guides](docs/README.md) · [Support](SUPPORT.md) · [Troubleshooting](docs/Troubleshooting.md) |
| **Build** | [Build locally](docs/Building.md) · [Contribute](CONTRIBUTING.md) · [Changelog](CHANGELOG.md) · [Roadmap](ROADMAP.md) |
| **Community** | [Discussions](https://github.com/w-rakeeb/notch-android/discussions) · [Report a bug](https://github.com/w-rakeeb/notch-android/issues/new?template=bug-report.yml) · [Request a feature](https://github.com/w-rakeeb/notch-android/issues/new?template=feature-request.yml) |
| **Privacy** | [Data handling](PRIVACY.md) · [Report a security issue](SECURITY.md) |

<p align="center">© 2026 <a href="https://github.com/w-rakeeb">w-rakeeb</a> &nbsp;·&nbsp; <a href="https://notch-android.vercel.app/">notch-android.vercel.app</a></p>
