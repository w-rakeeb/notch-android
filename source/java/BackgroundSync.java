// SPDX-License-Identifier: GPL-3.0-only
package com.wrakeeb.notch;

import static com.wrakeeb.notch.Book.*;

import android.app.job.*;
import android.content.*;
import android.os.*;
import java.util.*;

public final class BackgroundSync extends JobService {
  static final int CHECK = 701, SEND = 702;

  static boolean needed() {
    if (!Alarm.prefs.getBoolean("background", true)) return false;
    for (Project p : Alarm.book.projects) if (!p.code.isEmpty()) return true;
    return false;
  }

  static void schedule(Context c, boolean send) {
    JobScheduler js = c.getSystemService(JobScheduler.class);
    try {
      if (!needed()) {
        if (js.getPendingJob(CHECK) != null) js.cancel(CHECK);
        if (js.getPendingJob(SEND) != null) js.cancel(SEND);
        return;
      }
      ComponentName name = new ComponentName(c, BackgroundSync.class);
      if (js.getPendingJob(CHECK) == null) {
        int result =
            js.schedule(
                new JobInfo.Builder(CHECK, name)
                    .setPeriodic(900000L)
                    .setPersisted(true)
                    .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                    .build());
        if (result != JobScheduler.RESULT_SUCCESS) throw new IllegalStateException();
      }
      if (send && js.getPendingJob(SEND) == null)
        js.schedule(
            new JobInfo.Builder(SEND, name)
                .setMinimumLatency(1000)
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                .build());
    } catch (RuntimeException e) {
      Alarm.prefs.edit().putBoolean("bgFailed", true).apply();
    }
  }

  private final Handler main = new Handler(Looper.getMainLooper());
  private final Map<Integer, Run> active = new HashMap<>();

  private static class Run {
    final JobParameters params;
    final Queue<Project> queue = new ArrayDeque<>();
    boolean failed, changed;

    Run(JobParameters params) {
      this.params = params;
    }
  }

  public boolean onStartJob(JobParameters params) {
    Alarm.load(this);
    if (!needed()) return false;
    Run run = new Run(params);
    active.put(params.getJobId(), run);
    for (Project p : Alarm.book.projects) if (!p.code.isEmpty()) run.queue.add(p);
    next(run);
    return true;
  }

  public boolean onStopJob(JobParameters params) {
    active.remove(params.getJobId());
    return false;
  }

  void next(Run run) {
    int id = run.params.getJobId();
    if (active.get(id) != run) return;
    Project p = run.queue.poll();
    if (p == null || !needed()) {
      active.remove(id);
      SharedPreferences.Editor info = Alarm.prefs.edit().putBoolean("bgFailed", run.failed);
      if (!run.failed) info.putLong("bgLast", System.currentTimeMillis());
      info.apply();
      if (run.changed)
        sendBroadcast(
            new Intent("com.wrakeeb.notch.CHANGE")
                .setPackage(getPackageName())
                .putExtra("synced", true));
      jobFinished(run.params, false);
      return;
    }
    if (p.code.isEmpty() || Alarm.book.find(p.id) != p) {
      next(run);
      return;
    }
    Project snapshot = p.copy();
    new Thread(
            () -> {
              try {
                Project remote = Sync.exchange(snapshot, snapshot.code, false);
                main.post(
                    () -> {
                      if (active.get(id) != run) return;
                      try {
                        if (needed()
                            && Alarm.book.find(snapshot.id) == p
                            && p.code.equals(snapshot.code)) {
                          Map<String, Task> old = new HashMap<>(p.entries);
                          if (p.merge(remote) > 0) {
                            Alarm.save();
                            run.changed = true;
                            for (Task t : p.entries.values())
                              if (old.get(t.id) != t) Alarm.clear(this, t);
                            Reminders.tasks(this);
                          }
                        }
                      } catch (Exception e) {
                        run.failed = true;
                      }
                      next(run);
                    });
              } catch (Exception e) {
                main.post(
                    () -> {
                      run.failed = true;
                      next(run);
                    });
              }
            },
            "Notch project sync")
        .start();
  }
}
