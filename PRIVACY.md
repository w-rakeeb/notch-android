# Privacy in Notch

## On your phone

No account is needed. Subscription costs are optional text. Notch does not connect to banks or merchants. Notch stores notebooks, dates, preferences, timer history and local recovery copies in app storage. Android system backup is disabled for the app. Notification previews can show task text or names according to your phone settings. Alarm-clock scheduling can show the next alert time in Android.

**Backup & restore** exports readable JSON through the Android file picker. The file contains entries, subcategories, dates, optional renewal costs and reminders. Invitation codes and focus history stay out of the export. Protect it wherever you save it.

## When you choose to share

Text sent to another app is subject to that app’s policies. For live projects, Notch creates a random invitation code on your device. It encrypts the project with AES-GCM before sending it through the Vercel service to a private GitHub repository. The service receives a derived room identifier, encrypted contents and revision information. Hosting providers may process network metadata such as your IP address and request times. The Android client is public. Production service credentials and shared storage are private.

Anyone who has the invitation can read and edit the project. Keep codes out of screenshots and public reports. Disconnecting keeps a local copy. Previous codes still work and encrypted versions may remain in storage history. Dates, diagnostic tests and focus history stay outside live projects.

## Other connections

Update checks contact GitHub. Visiting external links opens your browser. The Android app includes no advertising or analytics SDK. For privacy and security concerns, [contact the maintainer privately](SECURITY.md).
