# Build Notch for Android

The Android app uses Java and Android SDK command-line tools. A local build creates its own signing identity. No production credentials, Google account, Gradle project or sync server are needed to compile or run the offline features.

## Windows

Use PowerShell 7, JDK 21, Git, curl and Android SDK command-line tools. Set `JAVA_HOME` to the JDK and `ANDROID_HOME` to your SDK. Install Android SDK Platform 36, Build Tools 36.0.0 and platform-tools.

```powershell
git clone https://github.com/w-rakeeb/notch-android.git
Set-Location notch-android
& "$env:ANDROID_HOME\cmdline-tools\latest\bin\sdkmanager.bat" "platforms;android-36" "build-tools;36.0.0" "platform-tools"
.\Build.ps1
```

The first build downloads the JSON library for JVM tests from Maven Central and verifies its pinned SHA-256. The app uses Android's built-in JSON implementation. The build compiles resources, runs tests with assertions, converts bytecode with D8, aligns the package and verifies its signature. Output is `release/Notch.apk`.

## Try a build

Use an emulator or separate test phone without an existing official install.

```powershell
& "$env:ANDROID_HOME\platform-tools\adb.exe" devices
& "$env:ANDROID_HOME\platform-tools\adb.exe" install -r .\release\Notch.apk
```

Keep your generated signing key and password in the ignored work directory private. Preserve them securely for future updates of your own builds. A different signature cannot update the official installation. Never clear an existing notebook to try a build.

## Source map

- `source/java/MainActivity.java` handles navigation, capture and editing. AppearanceUI and PageMotion handle presentation.
- Book stores local data. Recovery handles snapshots. Sync, Sharing and BackgroundSync handle optional hosted projects.
- Alarm, Reminders, ReminderPolicy and PlannerAlarm schedule alerts. DatesUI and FocusUI display them.
- `source/test/TaskTest.java` checks timing, colors, backup, sharing and version comparisons. Default tests use no live project.
- `source/res` contains icons, transitions and fonts. `source/assets` contains notices.

The public client points to the hosted sharing API and GitHub release feed. Maintainers of independently distributed builds should provide their own service and update URLs in Sync.java and clearly identify their build. The hosted backend and its credentials are separate from the Android source.
