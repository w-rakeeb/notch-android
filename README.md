<p align="center"><img src="showcase/notch.svg" width="76" alt="Notch logo"></p>
<h1 align="center">Notch</h1>
<p align="center"><strong>Tasks, notes, focus sessions and birthdays in one Android notebook.</strong></p>
<p align="center">
  <a href="https://github.com/w-rakeeb/notch-android/releases/latest"><img alt="Latest release" src="https://img.shields.io/github/v/release/w-rakeeb/notch-android?label=release&amp;color=ffac80"></a>
  <a href="https://github.com/w-rakeeb/notch-android/releases"><img alt="APK downloads" src="https://img.shields.io/github/downloads/w-rakeeb/notch-android/total?color=94dfc4"></a>
  <img alt="Android 8 or later" src="https://img.shields.io/badge/Android-8%2B-96cfff">
  <a href="LICENSE"><img alt="GPL v3 only" src="https://img.shields.io/badge/license-GPL--3.0--only-c3a7ff"></a>
  <a href="https://github.com/w-rakeeb/notch-android/releases/latest/download/Notch.apk"><img alt="APK size" src="https://img.shields.io/badge/APK-855%20KiB-ffb3c5"></a>
</p>

<p align="center">
  <a href="https://github.com/w-rakeeb/notch-android/releases/latest/download/Notch.apk"><strong>Download Notch 1.4.3</strong></a> &nbsp; · &nbsp;
  <a href="https://notch-android.vercel.app/">Try the interactive tour</a> &nbsp; · &nbsp;
  <a href="https://github.com/w-rakeeb/notch-android/releases">Release notes</a>
</p>

<p align="center"><a href="docs/README.md">User guide</a> · <a href="docs/Building.md">Build the app</a> · <a href="https://github.com/w-rakeeb/notch-android/discussions">Discussions</a> · <a href="ROADMAP.md">Roadmap</a></p>

[![Notch for Android. Notes with a next step. Two phones show the Classic notebook and Solid task list.](showcase/cover.png)](https://notch-android.vercel.app/)

## Reminders you can check

Choose **Precise** for alarm-clock timing, **Automatic** for time-critical tasks or **Standard** for fewer wakeups. Open **Settings → Reminder diagnostics** to see your next alerts and run a 30-second test. [How timing works](docs/Reminders.md)

## From idea to task

Capture a thought in the Inbox. Open a project to write directly into it. Switch between **Cards**, **Compact** and **By project** with the grid button. In the grouped view, tap a heading to fold it away or hold it to open the folder.

![A 25-minute Pomo timer and the Dates view with personal countdowns.](showcase/timers.png)

- **Focus** · Hold a task and choose **Focus on this**. Set your work and break lengths, or use the stopwatch to record laps. Review your sessions and weekly totals in History.
- **Dates** · Track birthdays, anniversaries and one-time events. Pick several reminder days and a local time. You can leave a birth year blank.
- **Upcoming** · See the next seven days of task reminders and important dates together.

![Notch Settings and a light task list show two layouts, independent icon color, seven accents and four typefaces.](showcase/looks.png)

Open **Settings** to switch between Solid and Classic, follow your system theme or set light or dark mode. Preview the [seven accent colors](https://notch-android.vercel.app/#appearance) on the website.

![Upcoming and the project sharing sheet on Android.](showcase/together.png)

## Share a list

In **Projects**, tap Share. Send selected entries as separate copies, share whole projects or include everything. Choose whether to include details and reminders. Your partner taps the link icon in Projects and enters the code. Anyone with a code can read and edit its shared project, so send it privately.

Sync runs on open and after edits. Optional checks run about every two minutes while open and roughly every 15 minutes in the background. Android may delay checks. Use **Sync now** in the project menu for time-sensitive changes.

## Install and look after your data

<details>
<summary><strong>Install or update</strong></summary>

Open the [signed APK](https://github.com/w-rakeeb/notch-android/releases/latest/download/Notch.apk) on Android 8 or newer. If prompted, allow installation for the app that opened the file. You can turn that permission off again afterwards. Enable notifications and Alarms & reminders for timely alerts.

Use **Settings → Check for updates**. Install over the existing app to keep your data.

</details>

<details>
<summary><strong>Privacy and backups</strong></summary>

Local use needs no account. Dates and focus history stay out of shared projects. Shared projects are encrypted on the phone and sent through Vercel to a private GitHub repository. Each has a 192 KiB limit. Disconnecting keeps a local copy and leaves existing codes and encrypted history intact.

Before changing phones, export a file in **Settings → Backup & restore**. Protect this readable file. It includes entries, dates and reminders. Save invitation codes separately. Focus history stays on the original phone.

</details>

<details>
<summary><strong>Verify the 1.4.3 download</strong></summary>

[Notch.apk](https://github.com/w-rakeeb/notch-android/releases/download/v1.4.3/Notch.apk) · SHA-256

```text
5edca756b9adbb665052a17d5b0216e57ff26999282b9633c41f464d32c576d0
```

</details>

## Open development

The Android client is open source under [GNU GPL v3 only](LICENSE). Copyright © 2026 [w-rakeeb](https://github.com/w-rakeeb). Distributed without warranty. [Third-party notices](THIRD_PARTY_LICENSES.md) cover bundled icons and fonts. The hosted sync service is operated separately.

[Build locally](docs/Building.md) · [Contribute](CONTRIBUTING.md) · [Changes](CHANGELOG.md) · [Privacy](PRIVACY.md) · [Security](SECURITY.md)

[Report a bug](https://github.com/w-rakeeb/notch-android/issues/new?template=bug-report.yml) · [Request a feature](https://github.com/w-rakeeb/notch-android/issues/new?template=feature-request.yml) · [Get support](SUPPORT.md)
