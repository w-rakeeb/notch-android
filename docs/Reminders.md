# Getting reminders on time

Open **Settings → Reminder precision**. Your selection also applies to reminders that are already scheduled.

| Mode | Tasks and snoozes | Dates |
| --- | --- | --- |
| **Precise** (default) | Android alarm clock | Android alarm clock |
| **Automatic** | Android alarm clock | Exact while idle |
| **Standard** | Exact while idle | Exact while idle |

Alarm-clock scheduling can show the next alert in Android’s clock or status bar and can use more power. It still posts a normal Notch notification. It does not force sound through silent mode or Do Not Disturb. Android may batch regular exact alarms. If exact access is unavailable, Notch falls back to flexible scheduling. Focus countdowns use a separate clock.

## Test your phone

1. Open **Settings → Reminder diagnostics**. Allow notifications and, where shown, **Alarms & reminders**. Check the next task and date.
2. Tap **Test in 30 seconds**. You can cancel before it fires. Lock your phone to try a screen-off test.
3. Open the notification to see the result. It measures when the app ran relative to the target. Sound and banners depend on your system settings. The test follows task timing. In Automatic mode, dates use a different method.

## If an alert is late

- Open **Battery** in diagnostics and check whether Android restricts background activity for Notch. Allow background activity if necessary.
- Check the Reminders channel, sound and Do Not Disturb. Reopen Notch after force-stopping it or changing alarm permissions.
- Check that the device has received the shared task. **Sync now** retrieves changes from the project menu. A phone cannot schedule a reminder that has not arrived.
- Keep your phone powered on. Actual timing depends on Android, the device and the state of the app.

[Android alarm scheduling](https://developer.android.com/develop/background-work/services/alarms) · [Report a problem](../SUPPORT.md)

## Recurring events and renewals

[Choose a repeat interval in Dates](Features.md#subscriptions). A subscription can keep its renewal date and cost while tracking is paused. Check the next alert after changing a repeat interval or resuming tracking. Dates are local to this phone. Export a backup before changing phones.
