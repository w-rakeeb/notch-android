// SPDX-License-Identifier: GPL-3.0-only
package com.wrakeeb.notch;

import android.app.*;
import android.content.*;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.widget.*;
import java.io.InputStream;
import java.util.Date;

final class ReminderUI {
  private final MainActivity a;
  private Dialog active;
  private LinearLayout body;
  private final String[] descriptions = {
    "Use Android’s alarm clock for tasks and dates, even during sleep.",
    "Use the alarm clock for tasks and regular exact alarms for dates.",
    "Use regular exact alarms. Android may group them to save power."
  };

  ReminderUI(MainActivity a) {
    this.a = a;
  }

  void settings(LinearLayout group) {
    String status = ReminderPolicy.LABELS[Reminders.mode()];
    if (!Alarm.exact(a)) status += " · Allow exact alarms";
    a.row(group, R.drawable.i_clock_3, "Reminder precision", status, this::choose);
    a.row(
        group,
        R.drawable.i_timer,
        "Reminder diagnostics",
        "Next alerts, battery and test",
        this::diagnostics);
  }

  void choose() {
    LinearLayout l = a.panel("Reminder precision");
    for (int i = 0; i < descriptions.length; i++) {
      int value = i;
      boolean current = Reminders.mode() == value;
      a.tintedRow(
          l,
          current ? R.drawable.i_circle_check : R.drawable.i_circle,
          current ? a.accent : a.sub,
          ReminderPolicy.LABELS[i],
          descriptions[i],
          () -> {
            a.pref.edit().putInt("precision", value).apply();
            Reminders.rearm(a);
            a.close();
            a.render(false);
            if (!Alarm.exact(a)) diagnostics();
          });
    }
    a.note(
        l,
        "Alarm clock reminders may appear as your next system alarm and use more battery. Focus"
            + " timers keep their own schedule.");
    if (!Alarm.exact(a))
      a.row(
          l,
          R.drawable.i_bell,
          "Allow exact alarms",
          "Until then, Android chooses the delivery window.",
          () -> {
            diagnostics();
            permission();
          });
    a.show();
  }

  private void open(Intent intent) {
    try {
      a.startActivity(intent);
    } catch (ActivityNotFoundException | SecurityException unavailable) {
      a.say("Open Notch in Android app settings");
    }
  }

  private Uri uri() {
    return Uri.parse("package:" + a.getPackageName());
  }

  private void permission() {
    if (Build.VERSION.SDK_INT >= 31)
      open(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, uri()));
  }

  void channel() {
    NotificationManager nm = a.getSystemService(NotificationManager.class);
    if (!nm.areNotificationsEnabled()) {
      a.allow();
      return;
    }
    open(
        new Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, a.getPackageName())
            .putExtra(Settings.EXTRA_CHANNEL_ID, Alarm.CHANNEL));
  }

  void diagnostics() {
    LinearLayout l = a.panel("Reminder diagnostics");
    active = a.sheet;
    body = a.box(false);
    l.addView(body);
    Dialog owner = active;
    owner.setOnDismissListener(
        d -> {
          if (active == owner) {
            active = null;
            body = null;
          }
        });
    draw();
    a.show();
  }

  void refresh() {
    if (active != null && active == a.sheet && active.isShowing()) draw();
  }

  private String next(long at, String type) {
    if (at == 0) return "None scheduled";
    return a.date(at) + " · " + a.pref.getString("route." + type, "Pending");
  }

  private void draw() {
    LinearLayout l = body;
    l.removeAllViews();
    boolean enabled = Alarm.enabled(a), exact = Alarm.exact(a);
    boolean restricted =
        Build.VERSION.SDK_INT >= 28
            && a.getSystemService(ActivityManager.class).isBackgroundRestricted();
    boolean exempt =
        a.getSystemService(PowerManager.class).isIgnoringBatteryOptimizations(a.getPackageName());
    boolean saver = a.getSystemService(PowerManager.class).isPowerSaveMode();
    LinearLayout status = a.box(false);
    a.pad(status, 14, 12);
    status.setBackground(a.shape(a.lift, 18));
    status.addView(a.txt(ReminderPolicy.LABELS[Reminders.mode()], 20, a.ink, true));
    a.gap(status, 4);
    status.addView(
        a.txt(
            !enabled
                ? "Notifications are off"
                : !exact
                    ? "Flexible timing · exact alarms blocked"
                    : Reminders.mode() == 0
                        ? "Alarm clock for tasks and dates"
                        : Reminders.mode() == 1 ? "Alarm clock for tasks" : "Regular exact alarms",
            14,
            enabled && exact ? a.tones.done : a.tones.warning,
            true));
    l.addView(status);
    a.row(
        l,
        R.drawable.i_bell,
        "Notifications",
        enabled ? "Enabled · sound follows Android settings" : "Tap to enable",
        this::channel);
    if (Build.VERSION.SDK_INT >= 31)
      a.row(
          l,
          R.drawable.i_clock_3,
          "Alarms & reminders",
          exact ? "Allowed" : "Tap to allow",
          this::permission);
    a.row(
        l,
        R.drawable.i_settings,
        "Battery",
        (restricted ? "Background restricted" : exempt ? "Unrestricted" : "System managed")
            + (saver ? " · Battery Saver on" : ""),
        () -> open(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, uri())));
    a.row(
        l,
        R.drawable.i_list_checks,
        "Next task",
        next(Reminders.nextTask(), Reminders.TASKS),
        null);
    a.row(
        l,
        R.drawable.i_calendar_days,
        "Next date",
        next(Reminders.nextDate(), Reminders.DATES),
        null);
    long at = a.pref.getLong(Reminders.TEST_AT, 0);
    String result = a.pref.getString(Reminders.TEST_RESULT, "");
    if (at > 0 || !result.isEmpty())
      a.row(
          l,
          R.drawable.i_timer,
          at > 0 ? "Test scheduled" : "Last test",
          at > 0
              ? java.text.DateFormat.getTimeInstance(java.text.DateFormat.MEDIUM)
                      .format(new Date(at))
                  + " · "
                  + a.pref.getString("route.test", "Pending")
              : result,
          null);
    a.gap(l, 12);
    l.addView(
        a.button(
            at > 0 ? "Cancel test" : enabled ? "Test in 30 seconds" : "Enable notifications",
            R.drawable.i_bell,
            true,
            () -> {
              if (at == 0 && !Alarm.enabled(a)) {
                channel();
                return;
              }
              Reminders.test(a, at == 0);
              refresh();
            }));
    a.note(
        l,
        "The test measures when Android runs the reminder. If alerts arrive late, open Battery"
            + " above and allow background activity. Shared reminders must sync first.");
  }

  void licenses() {
    LinearLayout l = a.panel("Licenses");
    a.note(
        l,
        "Notch for Android © 2026 w-rakeeb. You can redistribute and modify the app under GNU GPL"
            + " version 3 only. It comes without warranty.");
    String[] files = {
      "GPL-3.0", "Lucide-LICENSE", "Geist-OFL", "Inter-OFL", "CalSans-OFL", "InstrumentSerif-OFL"
    };
    String[] titles = {
      "GNU GPL v3", "Lucide icons", "Geist", "Inter", "Cal Sans", "Instrument Serif"
    };
    for (int i = 0; i < files.length; i++) {
      final int k = i;
      a.row(
          l,
          R.drawable.i_file_text,
          titles[i],
          null,
          () -> {
            try (InputStream in = a.getAssets().open(files[k] + ".txt")) {
              String text = Sync.read(in, 100000);
              LinearLayout view = a.panel(titles[k]);
              TextView content = a.txt(text, 14, a.ink, false);
              content.setTextIsSelectable(true);
              view.addView(content);
              a.show();
            } catch (Exception e) {
              a.say("Could not open this license");
            }
          });
    }
    a.show();
  }
}
