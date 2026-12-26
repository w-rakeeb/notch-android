// SPDX-License-Identifier: GPL-3.0-only
package com.wrakeeb.notch;

import static com.wrakeeb.notch.Book.*;

import android.app.*;
import android.content.*;

final class Reminders {
  static final String TEST = "test", TASKS = "tasks", DATES = "date";
  static final String TEST_AT = "testAt", TEST_RESULT = "testResult";

  static int mode() {
    return ReminderPolicy.mode(Alarm.prefs.getInt("precision", ReminderPolicy.PRECISE));
  }

  // Keep only the next alarm of each kind in Android. Thousands of entries
  // still need at most two alarms, including when several are due together.
  static void plan(Context c, String kind, long when) {
    AlarmManager manager = c.getSystemService(AlarmManager.class);
    PendingIntent fire = PlannerAlarm.action(c, kind);
    String key = "route." + kind;
    if (when <= 0) {
      manager.cancel(fire);
      Alarm.prefs.edit().remove(key).apply();
      return;
    }
    long at = Math.max(when, System.currentTimeMillis() + 100);
    String route = "Flexible";
    if (Alarm.exact(c))
      try {
        if (ReminderPolicy.alarmClock(mode(), DATES.equals(kind))) {
          manager.setAlarmClock(
              new AlarmManager.AlarmClockInfo(at, PlannerAlarm.open(c, "diagnostics")), fire);
          route = "Alarm clock";
        } else {
          manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, fire);
          route = "Exact while idle";
        }
      } catch (SecurityException denied) {
        // Permission can change between the check and the call.
      }
    if ("Flexible".equals(route)) {
      manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, fire);
    }
    Alarm.prefs.edit().putString(key, route).apply();
  }

  static boolean pending(Task t) {
    return ReminderPolicy.pending(t, Alarm.prefs.getLong("fired" + t.id, 0));
  }

  static long nextTask() {
    long next = 0;
    for (Project p : Alarm.book.projects)
      for (Task t : p.entries.values()) if (pending(t)) next = ReminderPolicy.earlier(next, t.due);
    return next;
  }

  static long nextDate() {
    long next = 0;
    for (Milestone m : Alarm.book.dates.values()) next = ReminderPolicy.earlier(next, m.pending);
    return next;
  }

  static void tasks(Context c) {
    long next = nextTask();
    // A blocked overdue alert must not cause a rapid retry loop.
    if (next > 0 && next <= System.currentTimeMillis() && !Alarm.enabled(c)) next = 0;
    plan(c, TASKS, next);
  }

  static void fireTasks(Context c) {
    long now = System.currentTimeMillis();
    if (Alarm.enabled(c)) {
      for (Project p : Alarm.book.projects)
        for (Task t : p.entries.values()) if (pending(t) && t.due <= now) Alarm.notifyTask(c, p, t);
    }
    tasks(c);
  }

  static void restoreTest(Context c) {
    long at = Alarm.prefs.getLong(TEST_AT, 0);
    if (at == 0) return;
    if (System.currentTimeMillis() - at > 300000) {
      Alarm.prefs.edit().remove(TEST_AT).putString(TEST_RESULT, "Test expired. Try again.").apply();
      plan(c, TEST, 0);
    } else plan(c, TEST, at);
  }

  static void test(Context c, boolean start) {
    long at = start ? System.currentTimeMillis() + 30000 : 0;
    Alarm.prefs.edit().putLong(TEST_AT, at).remove(TEST_RESULT).apply();
    c.getSystemService(NotificationManager.class).cancel(45);
    plan(c, TEST, at);
  }

  static void finishTest(Context c) {
    long at = Alarm.prefs.getLong(TEST_AT, 0);
    if (at == 0) return;
    long late = System.currentTimeMillis() - at;
    if (late < 0) {
      plan(c, TEST, at);
      return;
    }
    boolean enabled = Alarm.enabled(c);
    String result =
        enabled
            ? (late < 1000
                ? "On time · under 1 second"
                : late / 1000 + " s after the requested time")
            : "Notifications blocked";
    Alarm.prefs.edit().remove(TEST_AT).putString(TEST_RESULT, result).apply();
    if (enabled)
      PlannerAlarm.notify(
          c,
          45,
          new Notification.Builder(c, Alarm.CHANNEL)
              .setSmallIcon(R.drawable.i_bell)
              .setContentTitle("Notch reminder test")
              .setContentText(result)
              .setCategory(Notification.CATEGORY_REMINDER)
              .setContentIntent(PlannerAlarm.open(c, "diagnostics"))
              .setAutoCancel(true));
  }

  static void rearm(Context c) {
    tasks(c);
    PlannerAlarm.dates(c, false);
    restoreTest(c);
  }
}
