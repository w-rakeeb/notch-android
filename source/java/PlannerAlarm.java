// SPDX-License-Identifier: GPL-3.0-only
package com.wrakeeb.notch;

import android.app.*;
import android.content.*;
import android.os.*;
import android.provider.Settings;
import java.time.*;
import java.util.*;

final class PlannerAlarm {
  static final int FLAGS = PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT;
  static final String STATUS = "focus_status", END = "focus_alerts";
  static Focus timer;

  static long tick() {
    return SystemClock.elapsedRealtime();
  }

  static int boot(Context c) {
    return Settings.Global.getInt(c.getContentResolver(), "boot_count", 0);
  }

  static Focus focus(Context c) {
    Alarm.load(c);
    if (timer == null) {
      String s = Alarm.prefs.getString("focus", "");
      try {
        timer = s.isEmpty() ? new Focus() : new Focus(s);
      } catch (Exception e) {
        timer = new Focus();
      }
      timer.recover(boot(c), System.currentTimeMillis(), tick());
    }
    return timer;
  }

  static PendingIntent action(Context c, String key) {
    return PendingIntent.getBroadcast(
        c, 0, new Intent(c, Alarm.class).setAction("planner." + key), FLAGS);
  }

  static PendingIntent open(Context c, String view) {
    return PendingIntent.getActivity(
        c,
        0,
        new Intent(c, HomeActivity.class).setAction(view).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP),
        FLAGS);
  }

  static void plan(Context c, int type, long at, PendingIntent p) {
    AlarmManager am = c.getSystemService(AlarmManager.class);
    if (Alarm.exact(c))
      try {
        am.setExactAndAllowWhileIdle(type, at, p);
        return;
      } catch (SecurityException ignored) {
      }
    am.setAndAllowWhileIdle(type, at, p);
  }

  static void notify(Context c, int id, Notification.Builder builder) {
    try {
      c.getSystemService(NotificationManager.class).notify(id, builder.build());
    } catch (SecurityException ignored) {
    }
  }

  static boolean alertsEnabled(Context c) {
    NotificationManager nm = c.getSystemService(NotificationManager.class);
    NotificationChannel end = nm.getNotificationChannel(END);
    return nm.areNotificationsEnabled() && (end == null || end.getImportance() != 0);
  }

  static void update(Context c) {
    Focus f = focus(c);
    long now = System.currentTimeMillis(), t = tick();
    boolean ended = f.expired(t);
    String old = Focus.LABELS[f.stage];
    if (ended) f.finish(now, t);
    if (f.running() && Math.abs((now - f.wall) - (t - f.anchor)) > 2000) {
      f.base = f.elapsed(t);
      f.wall = now;
      f.anchor = t;
    }
    Alarm.prefs.edit().putString("focus", f.encode()).apply();
    AlarmManager am = c.getSystemService(AlarmManager.class);
    PendingIntent ring = action(c, "finish");
    am.cancel(ring);
    if (f.running() && !f.watch()) {
      long remaining = f.target() - f.elapsed(t);
      boolean planned = false;
      if (Alarm.exact(c))
        try {
          am.setAlarmClock(
              new AlarmManager.AlarmClockInfo(now + remaining, open(c, "focus")), ring);
          planned = true;
        } catch (SecurityException ignored) {
        }
      if (!planned) plan(c, AlarmManager.ELAPSED_REALTIME_WAKEUP, t + remaining, ring);
    }
    NotificationManager nm = c.getSystemService(NotificationManager.class);
    nm.createNotificationChannel(
        new NotificationChannel(STATUS, "Running timer", NotificationManager.IMPORTANCE_LOW));
    nm.createNotificationChannel(
        new NotificationChannel(
            END, "Focus and break alerts", NotificationManager.IMPORTANCE_HIGH));
    if (!f.active()) nm.cancel(41);
    if (f.active() || (!ended && f.stage == Focus.WORK)) nm.cancel(42);
    if (!nm.areNotificationsEnabled()) return;
    if (f.active()) {
      long value = f.watch() ? f.elapsed(t) : Math.max(0, f.target() - f.elapsed(t));
      String title = Focus.LABELS[f.stage] + (f.label.isEmpty() || f.rest() ? "" : " · " + f.label);
      Notification.Builder n =
          new Notification.Builder(c, STATUS)
              .setSmallIcon(R.drawable.i_timer)
              .setContentTitle(title)
              .setOnlyAlertOnce(true)
              .setOngoing(f.running())
              .setVisibility(Notification.VISIBILITY_PRIVATE)
              .setContentIntent(open(c, "focus"))
              .setCategory(Notification.CATEGORY_PROGRESS)
              .addAction(
                  new Notification.Action.Builder(
                          null,
                          f.running() ? "Pause" : "Resume",
                          action(c, f.running() ? "pause" : "resume"))
                      .build());
      if (f.watch())
        n.addAction(
            new Notification.Action.Builder(
                    null, f.running() ? "Lap" : "Save", action(c, f.running() ? "lap" : "save"))
                .build());
      if (f.running())
        n.setWhen(f.watch() ? now - value : now + value)
            .setShowWhen(true)
            .setUsesChronometer(true)
            .setChronometerCountDown(!f.watch());
      else n.setContentText("Paused · " + TimeText.clock(value, !f.watch())).setShowWhen(false);
      notify(c, 41, n);
    } else if (ended) {
      String next = Focus.LABELS[f.stage].toLowerCase(Locale.ROOT);
      notify(
          c,
          42,
          new Notification.Builder(c, END)
              .setSmallIcon(R.drawable.i_timer)
              .setContentTitle(old + " complete")
              .setContentText("Next · " + next + " · " + f.minutes[f.stage] + " min")
              .setAutoCancel(true)
              .setContentIntent(open(c, "focus"))
              .setCategory(Notification.CATEGORY_ALARM)
              .addAction(
                  new Notification.Action.Builder(null, "Start " + next, action(c, "resume"))
                      .build()));
    }
  }

  static void change(Context c, String command) {
    Focus f = focus(c);
    long t = tick();
    if (!f.expired(t)) {
      switch (command) {
        case "resume":
          f.start(boot(c), System.currentTimeMillis(), t);
          break;
        case "pause":
          f.pause(t);
          break;
        case "save":
          if (f.watch() && f.active()) f.finish(System.currentTimeMillis(), t);
          break;
        case "reset":
          f.reset();
          break;
        case "skip":
          f.skip();
          break;
        case "lap":
          f.lap(t);
          break;
      }
    }
    update(c);
  }

  static void cancel(Context c, Milestone m) {
    c.getSystemService(NotificationManager.class).cancel(m.id, 44);
  }

  // Keep one system alarm even for a large calendar. Persist due times so delayed
  // deliveries, simultaneous reminders and a restart can be handled together.
  static void dates(Context c, boolean recalculate) {
    long now = System.currentTimeMillis(), first = Long.MAX_VALUE;
    ZoneId zone = ZoneId.systemDefault();
    boolean changed = false;
    for (Milestone m : Alarm.book.dates.values()) {
      long at = m.pending;
      if (at > 0 && at <= now && at > m.fired && m.alerts()) {
        m.fired = at;
        changed = true;
        LocalDate date = m.alarmDate(at, zone);
        if (!date.isBefore(LocalDate.now(zone)) && Alarm.enabled(c)) {
          Notification n =
              new Notification.Builder(c, Alarm.CHANNEL)
                  .setSmallIcon(R.drawable.i_calendar_days)
                  .setContentTitle(m.name)
                  .setContentText(
                      (m.kind == Milestone.SUBSCRIPTION ? "Renews" : Milestone.TYPES[m.kind])
                          + " · "
                          + (date.equals(LocalDate.now(zone))
                              ? "Today"
                              : date.equals(LocalDate.now(zone).plusDays(1))
                                  ? "Tomorrow"
                                  : TimeText.date(date)))
                  .setContentIntent(open(c, "date:" + m.id))
                  .setAutoCancel(true)
                  .setVisibility(Notification.VISIBILITY_PRIVATE)
                  .build();
          try {
            c.getSystemService(NotificationManager.class).notify(m.id, 44, n);
          } catch (SecurityException ignored) {
          }
        }
      }
      if (recalculate || at <= now || !m.alerts() || at <= m.fired) {
        m.pending = m.nextAlarm(now, zone);
        if (m.pending != at) changed = true;
      }
      if (m.pending > 0) first = Math.min(first, m.pending);
    }
    if (changed) Alarm.save();
    Reminders.plan(c, Reminders.DATES, first == Long.MAX_VALUE ? 0 : first);
  }

  static void restore(Context c, boolean system) {
    focus(c);
    if (system || timer.expired(tick()) || timer.active()) update(c);
    if (system || !Alarm.book.dates.isEmpty()) dates(c, system);
  }

  static void receive(Context c, Intent in) {
    String cmd = in.getAction().substring(8);
    switch (cmd) {
      case Reminders.DATES:
        dates(c, false);
        break;
      case Reminders.TASKS:
        Reminders.fireTasks(c);
        break;
      case Reminders.TEST:
        Reminders.finishTest(c);
        break;
      default:
        change(c, cmd);
    }
    c.sendBroadcast(
        new Intent("com.wrakeeb.notch.CHANGE")
            .setPackage(c.getPackageName())
            .putExtra("synced", true));
  }
}
