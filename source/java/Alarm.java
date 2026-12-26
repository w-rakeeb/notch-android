// SPDX-License-Identifier: GPL-3.0-only
package com.wrakeeb.notch;

import static com.wrakeeb.notch.Book.*;

import android.app.*;
import android.content.*;
import android.net.Uri;
import android.os.*;

public class Alarm extends BroadcastReceiver {
  static final String CHANNEL = "reminders";
  static Book book;
  static Context app;
  static SharedPreferences prefs;

  static Book load(Context c) {
    if (book != null) return book;
    app = c.getApplicationContext();
    prefs = c.getSharedPreferences("notch", 0);
    String raw = prefs.getString("book", "");
    try {
      book = raw.isEmpty() ? new Book() : new Book(raw, true);
    } catch (Exception e) {
      for (java.io.File f : Recovery.list(app))
        try {
          book = Recovery.read(f);
          break;
        } catch (Exception ignored) {
        }
      if (book == null) book = new Book();
      prefs
          .edit()
          .putString("damagedBook", raw)
          .putBoolean("recovered", true)
          .putString("book", book.encode(true))
          .apply();
    }
    if (!raw.isEmpty()
        && prefs.getBoolean("snapshots", true)
        && !prefs.contains("backupFailed")
        && !prefs.getBoolean("recovered", false)) Recovery.record(app, "", raw);
    return book;
  }

  static void save() {
    String before = prefs.getString("book", ""), after = book.encode(true);
    if (before.equals(after)) return;
    prefs.edit().putString("book", after).apply();
    Recovery.record(app, before, after);
    BackgroundSync.schedule(app, false);
  }

  static boolean exact(Context c) {
    return Build.VERSION.SDK_INT < 31
        || c.getSystemService(AlarmManager.class).canScheduleExactAlarms();
  }

  static boolean enabled(Context c) {
    NotificationManager nm = c.getSystemService(NotificationManager.class);
    nm.createNotificationChannel(
        new NotificationChannel(CHANNEL, "Reminders", NotificationManager.IMPORTANCE_HIGH));
    return nm.areNotificationsEnabled() && nm.getNotificationChannel(CHANNEL).getImportance() != 0;
  }

  static Intent intent(Context c, Project p, Task t, String a) {
    return new Intent(c, Alarm.class)
        .setAction(a)
        .setData(Uri.parse("notch://item/" + p.id + "/" + t.id))
        .putExtra("p", p.id)
        .putExtra("t", t.id);
  }

  static PendingIntent pending(Context c, Project p, Task t, String a) {
    return PendingIntent.getBroadcast(
        c, 0, intent(c, p, t, a), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
  }

  static void clear(Context c, Task t) {
    c.getSystemService(NotificationManager.class).cancel(t.id, 1);
  }

  static void set(Context c, Project p, Task t) {
    clear(c, t);
    Reminders.tasks(c);
  }

  static void notifyTask(Context c, Project p, Task t) {
    Intent view =
        new Intent(c, HomeActivity.class)
            .setAction("open")
            .setData(intent(c, p, t, "open").getData())
            .putExtra("project", p.id)
            .putExtra("item", t.id);
    Notification.Builder n =
        new Notification.Builder(c, CHANNEL)
            .setSmallIcon(R.drawable.i_bell)
            .setContentTitle(t.title)
            .setContentText(p.name + (t.body.isEmpty() ? "" : " · " + t.body))
            .setCategory(Notification.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setVisibility(Notification.VISIBILITY_PRIVATE)
            .setContentIntent(
                PendingIntent.getActivity(
                    c, 0, view, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT))
            .addAction(
                new Notification.Action.Builder(null, "Done", pending(c, p, t, "done")).build())
            .addAction(
                new Notification.Action.Builder(null, "+10 min", pending(c, p, t, "later"))
                    .build());
    c.getSystemService(NotificationManager.class).notify(t.id, 1, n.build());
    prefs.edit().putLong("fired" + t.id, t.due).apply();
  }

  static void restore(Context c) {
    load(c);
    BackgroundSync.schedule(c, false);
    if (!prefs.getBoolean("queueMigrated", false)) {
      AlarmManager manager = c.getSystemService(AlarmManager.class);
      for (Project p : book.projects)
        for (Task t : p.entries.values())
          if (t.due > 0 && !t.done && !t.gone) manager.cancel(pending(c, p, t, "fire"));
      prefs.edit().putBoolean("queueMigrated", true).apply();
    }
    Reminders.tasks(c);
    Reminders.restoreTest(c);
  }

  public void onReceive(Context c, Intent in) {
    load(c);
    if (in.getAction() != null && in.getAction().startsWith("planner.")) {
      PlannerAlarm.receive(c, in);
      return;
    }
    if (!in.hasExtra("p")) {
      restore(c);
      PlannerAlarm.restore(c, true);
      return;
    }
    Project p = book.find(in.getStringExtra("p"));
    if (p == null) return;
    Task t = p.entries.get(in.getStringExtra("t"));
    if (t == null || t.done || t.gone) return;
    if ("fire".equals(in.getAction())) {
      Reminders.fireTasks(c);
    } else {
      if ("done".equals(in.getAction())) t.done = true;
      else t.due = System.currentTimeMillis() + 600000;
      t.touch();
      save();
      set(c, p, t);
      if (!p.code.isEmpty()) BackgroundSync.schedule(c, true);
      c.sendBroadcast(new Intent("com.wrakeeb.notch.CHANGE").setPackage(c.getPackageName()));
    }
  }
}
