// SPDX-License-Identifier: GPL-3.0-only
package com.wrakeeb.notch;

import static com.wrakeeb.notch.Book.*;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.time.*;
import java.util.*;

final class FocusUI {
  final MainActivity a;
  final Focus f;
  Ring ring;
  TextView clock;
  LinearLayout taskCard;

  FocusUI(MainActivity a) {
    this.a = a;
    f = PlannerAlarm.focus(a);
  }

  final Runnable pulse =
      new Runnable() {
        public void run() {
          if (!a.visible || a.tab != 5 || clock == null) return;
          long t = PlannerAlarm.tick();
          if (f.expired(t)) {
            PlannerAlarm.update(a);
            a.main.post(
                () -> {
                  if (a.visible && a.tab == 5) a.render(false);
                });
            return;
          }
          long ms = f.elapsed(t);
          String text = f.watch() ? TimeText.split(ms) : TimeText.clock(f.target() - ms, true);
          if (!text.contentEquals(clock.getText())) clock.setText(text);
          ring.progress =
              f.watch() ? (ms % 60000) / 60000f : Math.max(0, 1 - ms / (float) f.target());
          ring.invalidate();
          if (f.running()) a.main.postDelayed(this, f.watch() ? 32 : 125);
        }
      };

  void stop() {
    a.main.removeCallbacks(pulse);
    clock = null;
    ring = null;
    taskCard = null;
  }

  // Reuse only a stationary dial. Running and paused sessions always bind from the timer.
  final class IdlePage {
    final Ring savedRing = ring;
    final TextView savedClock = clock;
    final LinearLayout savedTask = taskCard;
    final String revision = a.pref.getString("focus", "");
    final int stage = f.stage;
    final String task = f.task;

    boolean current() {
      return !f.active() && stage == f.stage && task.equals(f.task)
          && revision.equals(a.pref.getString("focus", ""));
    }

    void restore() {
      clock = savedClock;
      ring = savedRing;
      taskCard = savedTask;
    }
  }

  int color() {
    return f.rest() ? a.inks.done : f.watch() && a.inks.original ? a.tones.note : a.inks.focus;
  }

  final class Ring extends View {
    final Paint pen = new Paint(Paint.ANTI_ALIAS_FLAG);
    float progress;

    Ring() {
      super(a);
    }

    protected void onDraw(Canvas c) {
      float x = getWidth() / 2f, y = getHeight() / 2f, r = Math.min(x, y) - a.d(9);
      pen.setStyle(Paint.Style.STROKE);
      pen.setStrokeCap(Paint.Cap.ROUND);
      pen.setStrokeWidth(a.d(7));
      pen.setColor(a.lift);
      c.drawCircle(x, y, r, pen);
      pen.setColor(color());
      c.drawArc(x - r, y - r, x + r, y + r, -90, 360 * progress, false, pen);
      c.save();
      for (int i = 0; i < 60; i++) {
        pen.setStrokeWidth(a.d(i % 5 == 0 ? 2 : 1));
        pen.setColor(i % 5 == 0 ? a.sub : a.edge);
        c.drawLine(x, y - r + a.d(14), x, y - r + a.d(i % 5 == 0 ? 20 : 16), pen);
        c.rotate(6, x, y);
      }
      c.restore();
    }
  }

  void center(LinearLayout parent, TextView v) {
    a.pad(v, 21, 0);
    v.setGravity(Gravity.CENTER);
    a.fit(v, 10, 14);
    parent.addView(v, a.lp(-1, a.d(a.roomyText() ? 23 : 19)));
  }

  void render() {
    if (!f.active() && !f.task.isEmpty()) {
      Task linked = null;
      for (Project p : a.book.projects)
        if (p.entries.containsKey(f.task)) linked = p.entries.get(f.task);
      if (linked == null || linked.gone || linked.done) {
        f.task = "";
        f.label = "";
      } else f.label = linked.title;
    }
    LinearLayout page = a.page;
    LinearLayout tabs = a.motion.timer(a.accent, a.solid ? 12 : 20, a.on, a.sub);
    tabs.setBackground(a.shape(a.surface, 16));
    a.pad(tabs, 4, 4);
    page.addView(tabs);
    for (int i = 0; i < 2; i++) {
      boolean watch = i == 1;
      TextView tab =
          a.pill(
              watch ? "Stopwatch" : "Pomo",
              0,
              watch == f.watch(),
              () -> {
                if (watch == f.watch()) return;
                if (f.active()) {
                  a.say(
                      f.watch()
                          ? "Pause and save or reset the stopwatch first"
                          : "Finish or reset this session first");
                  return;
                }
                if (f.rest()) {
                  a.say("Start or skip your break first");
                  return;
                }
                f.stage = watch ? Focus.WATCH : Focus.WORK;
                save();
                a.motion.pick(ring);
              });
      tab.setBackground(null);
      a.fit(tab, 11, 13);
      a.pad(tab, 5, 4);
      tabs.addView(tab, new LinearLayout.LayoutParams(0, a.d(a.roomyText() ? 48 : 40), 1));
    }
    a.gap(page, 14);
    FrameLayout dial = new FrameLayout(a);
    ring = new Ring();
    dial.addView(ring, new FrameLayout.LayoutParams(-1, -1));
    LinearLayout value = a.box(false);
    value.setGravity(Gravity.CENTER);
    String phase =
        f.watch()
            ? "STOPWATCH"
            : f.rest()
                ? Focus.LABELS[f.stage].toUpperCase(Locale.ROOT)
                : "FOCUS  " + (f.round + 1) + " / " + f.cycle;
    TextView label = a.txt(phase, 12, color(), true);
    label.setLetterSpacing(.08f);
    center(value, label);
    clock = a.txt("", f.watch() ? 39 : 56, a.ink, true);
    clock.setFontFeatureSettings("tnum");
    clock.setGravity(Gravity.CENTER);
    a.fit(clock, 16, f.watch() ? 41 : 57);
    value.addView(clock, a.lp(-1, a.d(74)));
    center(
        value,
        a.txt(
            f.running()
                ? "Running"
                : f.active() ? "Paused" : f.watch() ? "Ready" : "Tap to set time",
            13,
            a.sub,
            true));
    int size =
        Math.max(
            195,
            Math.min(
                278,
                Math.min(
                    a.getResources().getConfiguration().screenWidthDp - 36,
                    (int) (a.getResources().getConfiguration().screenHeightDp * .37))));
    a.pad(value, Math.round(size * .145f), 0);
    dial.addView(value, new FrameLayout.LayoutParams(-1, -1));
    LinearLayout.LayoutParams dim = a.lp(a.d(size), a.d(size));
    dim.gravity = Gravity.CENTER_HORIZONTAL;
    page.addView(dial, dim);
    if (!f.active() && !f.watch()) dial.setOnClickListener(v -> settings());
    a.gap(page, 15);
    LinearLayout actions = a.box(true);
    page.addView(actions);
    String start =
        f.running() ? "Pause" : f.active() ? "Resume" : f.rest() ? "Start break" : "Start";
    control(actions, start, true, () -> command(f.running() ? "pause" : "resume"));
    if (f.watch() && f.running()) {
      control(
          actions,
          "Lap",
          false,
          () -> {
            if (f.laps.size() >= 100) a.say("100 laps recorded");
            else command("lap");
          });
    } else if (f.active()) {
      if (f.watch()) control(actions, "Save", false, this::saveStopwatch);
      control(actions, "Reset", false, this::confirmReset);
    } else if (f.rest()) {
      control(actions, "Skip break", false, () -> command("skip"));
    }
    a.gap(page, 14);
    long total = 0;
    int count = 0;
    for (Focus.Log l : f.history)
      if (Instant.ofEpochMilli(l.end)
          .atZone(ZoneId.systemDefault())
          .toLocalDate()
          .equals(LocalDate.now())) {
        total += l.duration;
        count++;
      }
    LinearLayout summary = a.card(page);
    taskCard = summary;
    taskRow(summary);
    a.row(
        summary,
        R.drawable.i_calendar_check_2,
        "Today · " + (count == 0 ? "0 min" : TimeText.duration(total)),
        count + " session" + (count == 1 ? "" : "s") + "  ·  View history",
        this::history);
    if (!PlannerAlarm.alertsEnabled(a))
      a.row(
          summary, R.drawable.i_bell, "Enable notifications", "Timer actions and alerts", a::allow);
    if (!f.watch() && !Alarm.exact(a))
      a.note(page, "Android may delay the alert. Enable precise reminders in Settings.");
    if (!f.laps.isEmpty()) {
      a.heading(page, "Laps");
      laps(page, f.laps);
    }
    pulse.run();
  }

  void control(LinearLayout actions, String title, boolean primary, Runnable run) {
    if (actions.getChildCount() != 0) a.gap(actions, 8);
    TextView button = a.button(title, 0, primary, run);
    a.pad(button, 5, 6);
    a.fit(button, 11, 16);
    actions.addView(button, new LinearLayout.LayoutParams(0, a.d(a.roomyText() ? 54 : 50), 1));
  }

  void taskRow(LinearLayout parent) {
    boolean hasTask = !f.label.isEmpty();
    LinearLayout row = a.box(true);
    row.setMinimumHeight(a.d(56));
    a.pad(row, 2, 11);
    parent.addView(row);
    ImageView icon = new ImageView(a);
    icon.setImageDrawable(a.icon(R.drawable.i_list_checks, hasTask ? a.inks.action : a.sub, 22));
    row.addView(icon, a.lp(a.d(22), a.d(22)));
    a.gap(row, 13);
    LinearLayout text = a.box(false);
    row.addView(text, a.wt());
    if (hasTask) {
      TextView origin = a.txt("Focus task", 12, a.sub, true);
      for (Project owner : a.book.projects) {
        Task t = owner.entries.get(f.task);
        if (t != null && !t.gone) {
          origin.setText(owner.name + (t.category.isEmpty() ? "" : "  /  " + t.category));
          break;
        }
      }
      a.limit(origin, 1);
      text.addView(origin);
      a.gap(text, 3);
    }
    TextView title =
        a.txt(
            hasTask ? f.label : f.active() ? "No linked task" : "Choose a task",
            16,
            hasTask || !f.active() ? a.ink : a.sub,
            true);
    a.limit(title, 2);
    text.addView(title);
    a.gap(row, 8);
    ImageView end = new ImageView(a);
    end.setImageDrawable(
        a.icon(f.active() ? R.drawable.i_lock_keyhole : R.drawable.i_chevron_right, a.sub, 17));
    row.addView(end, a.lp(a.d(18), a.d(18)));
    if (!f.active()) a.touch(row, 0, 12, this::tasks);
    else end.setContentDescription("Task locked during this session");
  }

  void confirmReset() {
    a.confirm(
        f.watch() ? "Reset stopwatch?" : "Reset timer?",
        f.watch()
            ? "Discard the elapsed time and all laps without saving?"
            : "Discard this session and return to the full duration?",
        "Reset",
        () -> command("reset"));
  }

  void saveStopwatch() {
    if (!f.watch() || !f.active() || f.running()) return;
    command("save");
    if (f.history.isEmpty()) return;
    Focus.Log log = f.history.get(0);
    LinearLayout l = a.panel("Session saved");
    TextView stamp = a.title(TimeText.split(log.duration), 32);
    a.glyph(stamp, R.drawable.i_circle_check, a.inks.done, 24);
    l.addView(stamp);
    if (!log.title.isEmpty()) {
      TextView title = a.txt(log.title, 16, a.ink, true);
      a.limit(title, 2);
      a.gap(l, 6);
      l.addView(title);
    }
    a.note(
        l,
        "Focus history"
            + (log.splits.isEmpty()
                ? ""
                : "  ·  " + log.splits.size() + (log.splits.size() == 1 ? " lap" : " laps")));
    LinearLayout actions = a.box(true);
    l.addView(actions);
    control(actions, "Done", true, a::close);
    control(actions, "View history", false, this::history);
    if (!log.splits.isEmpty()) {
      a.heading(l, "Lap time  /  elapsed");
      laps(l, log.splits);
    }
    a.show();
  }

  void command(String cmd) {
    PlannerAlarm.change(a, cmd);
    a.render(false);
    if (cmd.equals("resume") && !PlannerAlarm.alertsEnabled(a)) a.allow();
  }

  void save() {
    PlannerAlarm.update(a);
    a.render(false);
  }

  void tasks() {
    if (f.active()) {
      a.say("Finish or reset before switching tasks");
      return;
    }
    LinearLayout l = a.panel("Focus on");
    a.row(l, R.drawable.i_timer, "No task", "Run a standalone session", () -> link(null));
    EditText e = a.field("Find open tasks", "", 120, false);
    l.addView(e);
    LinearLayout choices = a.box(false);
    l.addView(choices);
    Runnable draw =
        () -> {
          choices.removeAllViews();
          String q = a.val(e).toLowerCase(Locale.ROOT);
          for (Project p : a.book.projects)
            for (Task t : p.entries.values())
              if (!t.gone
                  && !t.done
                  && (t.title + " " + p.name).toLowerCase(Locale.ROOT).contains(q))
                a.tintedRow(
                    choices,
                    t.id.equals(f.task) ? R.drawable.i_circle_check : a.folderIcon(p),
                    a.folderColor(p),
                    t.title,
                    p.name,
                    () -> link(t));
          if (choices.getChildCount() == 0) a.note(choices, "No matching open entries");
        };
    a.watch(e, v -> draw.run());
    draw.run();
    a.show();
  }

  void link(Task t) {
    if (f.active()) {
      a.say("A timer is already running");
      return;
    }
    a.close();
    f.task = t == null ? "" : t.id;
    f.label = t == null ? "" : t.title;
    PlannerAlarm.update(a);
    if (a.tab != 5) a.go(5);
    else {
      a.render(false);
      a.motion.pick(taskCard);
    }
  }

  void settings() {
    if (f.active()) {
      a.say("Finish or reset before changing durations");
      return;
    }
    LinearLayout l = a.panel("Pomo settings");
    int[] values = {f.minutes[0], f.minutes[1], f.minutes[2], f.cycle};
    String[] names = {"Focus", "Short break", "Long break", "Rounds before a long break"};
    for (int i = 0; i < 4; i++) {
      int k = i;
      LinearLayout parent = a.box(true);
      a.pad(parent, 3, 16);
      l.addView(parent);
      parent.addView(a.txt(names[i], 15, a.ink, true), a.wt());
      TextView text =
          a.txt(
              values[i] + (i == 3 ? " rounds" : " min"),
              15,
              a.inks.original ? a.tones.selected : a.inks.focus,
              true);
      parent.addView(text);
      a.line(l);

      a.touch(
          parent,
          0,
          12,
          () -> {
            NumberPicker picker =
                new NumberPicker(new android.view.ContextThemeWrapper(a, a.dialogTheme()));
            picker.setMinValue(k == 3 ? 2 : 1);
            picker.setMaxValue(k == 3 ? 12 : k == 0 ? 180 : 60);
            picker.setWrapSelectorWheel(false);
            picker.setValue(values[k]);
            new AlertDialog.Builder(a, a.dialogTheme())
                .setTitle(names[k] + (k == 3 ? "" : " · minutes"))
                .setView(picker)
                .setNegativeButton("Cancel", null)
                .setPositiveButton(
                    "Set",
                    (d, w) -> {
                      picker.clearFocus();
                      values[k] = picker.getValue();
                      text.setText(values[k] + (k == 3 ? " rounds" : " min"));
                    })
                .show();
          });
    }
    a.note(
        l, "Breaks start when you’re ready. Choose the next phase from the alert or return here.");
    l.addView(
        a.button(
            "Save",
            R.drawable.i_check,
            true,
            () -> {
              if (f.active()) {
                a.close();
                return;
              }
              System.arraycopy(values, 0, f.minutes, 0, 3);
              if (f.cycle != values[3]) {
                f.round = 0;
                f.cycle = values[3];
              }
              a.close();
              save();
            }));
    a.show();
  }

  void laps(LinearLayout parent, List<Long> laps) {
    for (int i = laps.size() - 1; i >= 0; i--) {
      LinearLayout r = a.box(true);
      a.pad(r, 10, 9);
      parent.addView(r);
      r.addView(a.txt("Lap " + (i + 1), 14, a.sub, true), a.wt());
      r.addView(
          a.txt(TimeText.split(laps.get(i) - (i == 0 ? 0 : laps.get(i - 1))), 14, a.ink, true));
      a.gap(r, 14);
      r.addView(a.txt(TimeText.split(laps.get(i)), 13, a.sub, false));
    }
  }

  void history() {
    LinearLayout l = a.panel("Focus history");
    if (f.history.isEmpty()) a.note(l, "Finish a Pomo or save a stopwatch session to see it here.");
    else a.note(l, "Latest 500 sessions on this phone. Breaks are excluded.");
    long week = 0;
    LocalDate start = LocalDate.now().minusDays(6);
    for (Focus.Log log : f.history)
      if (!Instant.ofEpochMilli(log.end)
          .atZone(ZoneId.systemDefault())
          .toLocalDate()
          .isBefore(start)) week += log.duration;
    if (!f.history.isEmpty()) a.heading(l, "Last 7 days · " + TimeText.duration(week));
    ArrayList<Focus.Log> records = new ArrayList<>(f.history);
    Runnable chunk =
        new Runnable() {
          int index;

          public void run() {
            int stop = Math.min(records.size(), index + 30);
            while (index < stop) {
              Focus.Log log = records.get(index++);
              String name = log.title.isEmpty() ? (log.watch ? "Stopwatch" : "Focus") : log.title;
              a.row(
                  l,
                  log.watch ? R.drawable.i_timer : R.drawable.i_clock_3,
                  name,
                  a.date(log.end)
                      + "  ·  "
                      + (log.watch
                          ? TimeText.split(log.duration)
                          : TimeText.duration(log.duration)),
                  () -> {
                    LinearLayout detail = a.panel(log.watch ? "Stopwatch" : "Pomo");
                    a.note(detail, name + "\n" + a.date(log.end));
                    detail.addView(a.title(TimeText.split(log.duration), 28));
                    if (!log.splits.isEmpty()) {
                      a.heading(detail, "Lap time  /  elapsed");
                      laps(detail, log.splits);
                    }
                    a.row(
                        detail,
                        R.drawable.i_trash_2,
                        "Delete record",
                        null,
                        () ->
                            a.confirm(
                                "Delete record?",
                                name,
                                "Delete",
                                () -> {
                                  f.history.remove(log);
                                  save();
                                  history();
                                }));
                    detail.addView(a.button("All sessions", 0, false, FocusUI.this::history));
                    a.show();
                  });
            }
            if (index < records.size()) {
              TextView more = a.button("Older sessions", 0, false, () -> {});
              more.setOnClickListener(
                  v -> {
                    l.removeView(v);
                    run();
                  });
              l.addView(more);
            }
          }
        };
    chunk.run();
    a.show();
  }
}
