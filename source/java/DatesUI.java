// SPDX-License-Identifier: GPL-3.0-only
package com.wrakeeb.notch;

import android.app.*;
import android.view.*;
import android.widget.*;
import java.time.*;
import java.time.format.*;
import java.util.*;

final class DatesUI {
  final MainActivity a;
  int filter;
  String group = "", query = "";
  boolean search;
  LinearLayout results;
  LocalDate shown;

  DatesUI(MainActivity a) {
    this.a = a;
  }

  int color(Milestone m) {
    if (m.kind == Milestone.SUBSCRIPTION) return a.inks.done;
    return m.kind == 0 ? a.inks.birthday : m.kind == 1 ? a.inks.anniversary : a.inks.event;
  }

  int icon(Milestone m) {
    if (m.kind == Milestone.SUBSCRIPTION) return R.drawable.i_renewal;
    return m.kind == 0
        ? R.drawable.cake
        : m.kind == 1 ? R.drawable.heart : R.drawable.i_calendar_days;
  }

  String countdown(Milestone m, LocalDate day) {
    long days = m.days(day);
    if (days == 0) return "Today";
    if (days == 1) return "Tomorrow";
    if (days == -1) return "Yesterday";
    return Math.abs(days) + (days < 0 ? " days ago" : " days");
  }

  String milestone(Milestone m, LocalDate day) {
    if (m.kind == Milestone.SUBSCRIPTION)
      return m.schedule() + (m.price.isEmpty() ? "" : " · " + m.price);
    if (m.kind == 2 && m.recurring()) return m.schedule();
    int age = m.years(m.next(day));
    if (age <= 0 || m.kind == 2) return Milestone.TYPES[m.kind];
    return m.kind == 0 ? "Turns " + age : age + (age == 1 ? " year" : " years");
  }

  List<Milestone> sorted(LocalDate day) {
    List<Milestone> all = new ArrayList<>(a.book.dates.values());
    all.sort(
        Comparator.comparing((Milestone m) -> m.days(day) < 0)
            .thenComparingLong(m -> Math.abs(m.days(day)))
            .thenComparing(m -> m.name, String.CASE_INSENSITIVE_ORDER));
    return all;
  }

  void render() {
    shown = LocalDate.now();
    LinearLayout page = a.page;
    HorizontalScrollView scroll = new HorizontalScrollView(a);
    scroll.setHorizontalScrollBarEnabled(false);
    LinearLayout tags = a.box(true);
    scroll.addView(tags);
    page.addView(scroll);
    String[] names = {"All", "Birthdays", "Anniversaries", "Events", "Subscriptions", "Past"};
    int[] order = {0, 4, 1, 2, 3, 5};
    for (int i = 0; i < names.length; i++) {
      int k = order[i];
      TextView chip =
          a.pill(
              names[k],
              0,
              filter == k,
              () -> {
                if (filter == k) return;
                filter = k;
                a.render(false);
                a.reveal(results);
              });
      a.pad(chip, 8, 9);
      tags.addView(chip);
      if (i < names.length - 1) a.gap(tags, 5);
      if (filter == k)
        chip.post(() -> scroll.scrollTo(Math.max(0, chip.getRight() - scroll.getWidth()), 0));
    }
    if (search) {
      a.gap(page, 9);
      EditText input = a.field("Search names, groups and notes", query, 120, false);
      page.addView(input);
      a.watch(
          input,
          s -> {
            query = s;
            draw();
          });
      a.focus(input);
    }
    if (!group.isEmpty()) {
      a.gap(page, 9);
      page.addView(
          a.pill(
              group + "  ×",
              0,
              true,
              () -> {
                group = "";
                a.render(false);
              }));
    }
    results = a.box(false);
    page.addView(results);
    draw();
  }

  void groups() {
    TreeSet<String> names = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
    for (Milestone m : a.book.dates.values()) if (!m.group.isEmpty()) names.add(m.group);
    if (names.isEmpty()) {
      a.say("Add a group when editing a date");
      return;
    }
    ArrayList<String> list = new ArrayList<>(names);
    list.add(0, "All groups");
    a.choose(
        "Filter by group",
        list.toArray(new String[0]),
        Math.max(0, list.indexOf(group)),
        i -> {
          group = i == 0 ? "" : list.get(i);
          a.render(false);
        });
  }

  void draw() {
    results.removeAllViews();
    String heading = "";
    for (Milestone m : sorted(shown)) {
      long delta = m.days(shown);
      if ((filter == 5) != (delta < 0) || filter > 0 && filter < 5 && filter != m.kind + 1)
        continue;
      if (!group.isEmpty() && !group.equalsIgnoreCase(m.group)) continue;
      if (!(m.name
              + " "
              + m.group
              + " "
              + m.notes
              + " "
              + Milestone.TYPES[m.kind]
              + " "
              + m.price
              + " "
              + m.schedule())
          .toLowerCase(Locale.ROOT)
          .contains(query.trim().toLowerCase(Locale.ROOT))) continue;
      String key =
          delta < 0
              ? "Past events"
              : delta < 7
                  ? "Next 7 days"
                  : m.next(shown).format(DateTimeFormatter.ofPattern("MMMM yyyy"));
      if (!heading.equals(key)) {
        heading = key;
        a.heading(results, key);
      }
      card(results, m, shown);
    }
    if (results.getChildCount() == 0) {
      a.gap(results, 20);
      if (filter == 4 && query.isEmpty() && group.isEmpty()) {
        results.addView(a.title("Track a renewal", 22));
        a.note(results, "Set the next billing date, the cost and how early to remind you.");
        results.addView(a.button("Add subscription", R.drawable.i_plus, true, () -> edit(null, 3)));
      } else if (a.book.dates.isEmpty()) {
        results.addView(a.title("Remember a date", 22));
        a.note(results, "Track special days, events and renewals.");
        LinearLayout c = a.card(results);
        for (int i = 0; i < Milestone.TYPES.length; i++) {
          Milestone m = new Milestone();
          m.kind = i;
          a.tintedRow(
              c,
              icon(m),
              color(m),
              Milestone.TYPES[i],
              new String[] {
                    "With or without a birth year",
                    "Track years together",
                    "Once or on a schedule",
                    "Get a reminder before renewal"
                  }
                  [i],
              () -> edit(null, m.kind));
        }
      } else {
        results.addView(a.title("No matching dates", 20));
        a.gap(results, 9);
        results.addView(
            a.button(
                "Show upcoming dates",
                0,
                false,
                () -> {
                  reset();
                  a.render(false);
                }));
      }
    }
  }

  void reset() {
    query = group = "";
    search = false;
    filter = 0;
  }

  void card(LinearLayout parent, Milestone m, LocalDate day) {
    LinearLayout row = a.box(true);
    a.pad(row, 12, 13);
    a.touch(row, a.surface, 16, () -> detail(m));
    parent.addView(row);
    a.gap(parent, 7);
    ImageView logo = new ImageView(a);
    logo.setImageDrawable(a.icon(icon(m), color(m), 24));
    row.addView(logo, a.lp(a.d(24), a.d(24)));
    a.gap(row, 11);
    LinearLayout left = a.box(false);
    row.addView(left, a.wt());
    TextView name = a.txt(m.name, 16, a.ink, true);
    a.limit(name, 2);
    left.addView(name);
    a.gap(left, 4);
    TextView info =
        a.txt(
            m.next(day).format(DateTimeFormatter.ofPattern("MMM d")) + "  ·  " + milestone(m, day),
            12,
            a.sub,
            false);
    if (m.alerts() && m.nextAlarm(System.currentTimeMillis(), ZoneId.systemDefault()) > 0)
      a.glyph(info, R.drawable.i_bell, a.inks.reminder, 12);
    left.addView(info);
    Period current = m.ageOn(day);
    if (current != null) {
      a.gap(left, 4);
      TextView age =
          a.txt(
              "Age  "
                  + current.getYears()
                  + "y  "
                  + current.getMonths()
                  + "m  "
                  + current.getDays()
                  + "d",
              13,
              a.ink,
              true);
      age.setContentDescription("Current age, " + ageLabel(current));
      left.addView(age);
    }
    TextView right =
        a.txt(
            m.paused ? "Paused" : countdown(m, day),
            14,
            m.paused || m.days(day) < 0 ? a.sub : color(m),
            true);
    if (a.roomyText()) {
      a.gap(left, 4);
      left.addView(right);
    } else {
      a.gap(row, 6);
      right.setGravity(Gravity.END);
      row.addView(right);
    }
  }

  int upcoming(LinearLayout parent, int offset) {
    LocalDate now = LocalDate.now();
    int count = 0;
    for (Milestone m : sorted(now)) {
      long delta = m.days(now);
      if (m.paused || delta < 0 || (offset < 0 ? delta > 6 : offset != delta)) continue;
      if (count++ == 0) a.heading(parent, "Dates");
      card(parent, m, now);
    }
    return count;
  }

  String time(Milestone m) {
    return android.text.format.DateFormat.getTimeFormat(a)
        .format(
            Date.from(
                LocalDate.now()
                    .atTime(m.minute / 60, m.minute % 60)
                    .atZone(ZoneId.systemDefault())
                    .toInstant()));
  }

  String leadLabel(int d) {
    if (d == 0) return "On the day";
    if (d == 1) return "1 day before";
    if (d % 7 == 0) return d / 7 + (d == 7 ? " week before" : " weeks before");
    return d + " days before";
  }

  String intervals(Milestone m) {
    if (!m.alerts()) return "Off";
    if (m.leads.size() == 1) return leadLabel(m.leads.first());
    ArrayList<String> days = new ArrayList<>();
    for (int d : m.leads) if (d > 0) days.add(String.valueOf(d));
    return (m.leads.contains(0) ? "On the day · " : "")
        + String.join(", ", days)
        + (m.leads.last() == 1 ? " day" : " days")
        + " before";
  }

  String alert(Milestone m) {
    return m.alerts() ? intervals(m) + "\n" + time(m) : "Off";
  }

  void chooseAlerts(Milestone m, Runnable redraw) {
    TreeSet<Integer> selected = new TreeSet<>(m.leads);
    TreeSet<Integer> options = new TreeSet<>(Arrays.asList(0, 1, 2, 3, 5, 7, 14, 21, 28, 30));
    if (m.period > 0 && m.period <= 3)
      options.removeIf(d -> d >= (m.period == 3 ? 28 : m.period * 7));
    options.addAll(selected);
    Dialog dialog =
        new Dialog(
            a,
            a.dark
                ? android.R.style.Theme_Material_Dialog_NoActionBar
                : android.R.style.Theme_Material_Light_Dialog_NoActionBar);
    LinearLayout body = a.box(false);
    a.pad(body, 18, 12);
    body.setBackground(a.shape(a.surface, 24));
    LinearLayout head = a.box(true);
    head.addView(a.title("Remind me", 21), a.wt());
    head.addView(a.tool(R.drawable.i_x, "Cancel", a.sub, dialog::dismiss));
    body.addView(head);
    ScrollView scroll = new ScrollView(a);
    LinearLayout rows = a.box(false);
    scroll.addView(rows);
    body.addView(scroll, new LinearLayout.LayoutParams(-1, -2, 1));
    for (int days : options)
      a.selectable(
          rows,
          leadLabel(days),
          null,
          a.accent,
          selected.contains(days),
          check -> {
            if (check) selected.add(days);
            else selected.remove(days);
          });
    a.gap(body, 8);
    LinearLayout buttons = a.box(true);
    body.addView(buttons);
    buttons.addView(
        a.button(
            "Turn off",
            0,
            false,
            () -> {
              m.leads.clear();
              dialog.dismiss();
              redraw.run();
            }),
        a.wt());
    a.gap(buttons, 9);
    buttons.addView(
        a.button(
            "Apply",
            0,
            true,
            () -> {
              m.leads.clear();
              m.leads.addAll(selected);
              dialog.dismiss();
              redraw.run();
            }),
        a.wt());
    dialog.setContentView(body);
    Window w = dialog.getWindow();
    w.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0));
    w.setDimAmount(.56f);
    w.setWindowAnimations(R.style.NotchPicker);
    dialog.show();
    w.setLayout(Math.min(a.d(432), a.getResources().getDisplayMetrics().widthPixels - a.d(32)), -2);
  }

  String origin(Milestone m) {
    return m.unknown ? m.date.format(DateTimeFormatter.ofPattern("MMMM d")) : TimeText.date(m.date);
  }

  private String ageLabel(Period p) {
    return p.getYears()
        + (p.getYears() == 1 ? " year, " : " years, ")
        + p.getMonths()
        + (p.getMonths() == 1 ? " month, " : " months, ")
        + p.getDays()
        + (p.getDays() == 1 ? " day" : " days");
  }

  private void ageDetails(LinearLayout sheet, Period age, LocalDate today) {
    LinearLayout head = a.box(true);
    sheet.addView(head);
    head.addView(a.txt("Current age", 14, a.ink, true), a.wt());
    head.addView(a.txt(TimeText.date(today), 13, a.sub, false));
    a.gap(sheet, 8);
    LinearLayout units = a.box(true);
    units.setBackground(a.shape(a.lift, 15));
    a.pad(units, 3, 12);
    sheet.addView(units);
    units.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
    units.setContentDescription(ageLabel(age));
    int[] values = {age.getYears(), age.getMonths(), age.getDays()};
    String[] labels = {"year", "month", "day"};
    for (int i = 0; i < 3; i++) {
      if (i > 0) {
        View divider = new View(a);
        divider.setBackgroundColor(a.edge);
        units.addView(divider, a.lp(1, a.d(32)));
      }
      LinearLayout col = a.box(false);
      col.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
      col.setGravity(Gravity.CENTER_HORIZONTAL);
      TextView number = a.title(String.valueOf(values[i]), 23);
      number.setGravity(Gravity.CENTER);
      a.fit(number, 14, 24);
      col.addView(number, a.lp(-1, a.d(a.roomyText() ? 35 : 29)));
      a.gap(col, 3);
      TextView unit = a.txt(labels[i] + (values[i] == 1 ? "" : "s"), 13, a.sub, true);
      unit.setGravity(Gravity.CENTER);
      a.fit(unit, 10, 13);
      col.addView(unit, a.lp(-1, a.d(a.roomyText() ? 24 : 18)));
      units.addView(col, a.wt());
    }
    a.gap(sheet, 10);
  }

  void detail(Milestone m) {
    LinearLayout l = a.panel(Milestone.TYPES[m.kind]);
    LocalDate now = LocalDate.now();
    TextView name = a.title(m.name, 23);
    a.glyph(name, icon(m), color(m), 23);
    l.addView(name);
    a.gap(l, 9);
    l.addView(a.txt(m.paused ? "Paused" : countdown(m, now), 32, color(m), true));
    a.note(
        l,
        TimeText.date(m.next(now))
            + "  ·  "
            + milestone(m, now)
            + (m.annual && m.kind < 2 ? "  ·  Yearly" : ""));
    Period age = m.ageOn(now);
    if (age != null) ageDetails(l, age, now);
    if (!m.group.isEmpty()) a.note(l, m.group);
    if (!m.notes.isEmpty()) {
      TextView text = a.txt(m.notes, 15, a.ink, false);
      text.setTextIsSelectable(true);
      l.addView(text);
    }
    if (m.recurring())
      a.row(
          l,
          R.drawable.i_calendar_days,
          m.kind >= 2 ? "First date" : "Original date",
          origin(m),
          null);
    if (m.kind == Milestone.SUBSCRIPTION) {
      a.row(
          l,
          R.drawable.i_refresh_cw,
          m.paused ? "Resume tracking" : "Pause tracking",
          m.paused ? "Bring renewals back to Upcoming" : "Hide from Upcoming and stop alerts",
          () -> {
            PlannerAlarm.cancel(a, m);
            m.paused = !m.paused;
            m.pending = 0;
            Alarm.save();
            PlannerAlarm.dates(a, false);
            a.close();
            a.render(false);
            if (m.alerts() && !Alarm.enabled(a)) a.allow();
          });
    }
    long next = m.nextAlarm(System.currentTimeMillis(), ZoneId.systemDefault());
    a.row(
        l,
        R.drawable.i_bell,
        "Reminders",
        alert(m) + (next == 0 ? "" : "\nNext alert · " + a.date(next)),
        null);
    a.row(
        l,
        R.drawable.i_share_2,
        "Share countdown",
        null,
        () -> a.shareText(m.name + " · " + TimeText.date(m.next(now)) + " · " + countdown(m, now)));
    a.row(
        l,
        R.drawable.i_trash_2,
        "Delete date",
        null,
        () ->
            a.confirm(
                "Delete date?",
                m.name + " and its reminder will be removed.",
                "Delete",
                () -> {
                  PlannerAlarm.cancel(a, m);
                  a.book.dates.remove(m.id);
                  Alarm.save();
                  PlannerAlarm.dates(a, false);
                  group = "";
                  a.render(false);
                }));
    a.gap(l, 8);
    l.addView(a.button("Edit date", R.drawable.i_pencil, true, () -> edit(m, m.kind)));
    a.show();
  }

  void edit(Milestone original, int kind) {
    Milestone m = original == null ? new Milestone() : original.copy();
    if (original == null) {
      m.type(kind);
      if (kind == Milestone.SUBSCRIPTION) m.leads.add(3);
    }
    LinearLayout l = a.panel(original == null ? "New date" : "Edit date");
    EditText name = a.field("Person or event", m.name, 120, false);
    EditText groupName = a.field("Group · optional", m.group, 40, false);
    EditText notes = a.field("Notes", m.notes, 4000, true);
    EditText cost = a.field("Amount and currency · optional", m.price, 32, false);
    LinearLayout choices = a.box(false);
    l.addView(choices);
    a.gap(l, 12);
    l.addView(name);
    LinearLayout options = a.box(false);
    l.addView(options);
    Runnable draw =
        new Runnable() {
          public void run() {
            choices.removeAllViews();
            options.removeAllViews();
            name.setHint(m.kind == 3 ? "Subscription name" : m.kind == 2 ? "Event name" : "Name");
            LinearLayout line = null;
            int columns = a.getResources().getConfiguration().fontScale > 1.5f ? 1 : 2;
            for (int i = 0; i < Milestone.TYPES.length; i++) {
              int k = i;
              if (k % columns == 0) {
                line = a.box(true);
                if (k > 0) a.gap(choices, 5);
                choices.addView(line, a.lp(-1, -2));
              } else a.gap(line, 5);
              TextView chip =
                  a.pill(
                      Milestone.TYPES[k],
                      0,
                      k == m.kind,
                      () -> {
                        if (k == m.kind) return;
                        if (m.unknown) m.date = LocalDate.now();
                        if (original == null
                            && k == 3
                            && m.leads.size() == 1
                            && m.leads.contains(0)) m.leads.add(3);
                        m.type(k);
                        run();
                        a.reveal(options);
                      });
              chip.setSelected(k == m.kind);
              a.pad(chip, 4, 5);
              a.fit(chip, 11, 14);
              chip.setMinHeight(a.d(44));
              line.addView(chip, new LinearLayout.LayoutParams(0, a.d(44), 1));
            }
            if (m.kind == 3) {
              a.gap(options, 9);
              options.addView(cost);
              if (m.paused)
                a.note(options, "Tracking is paused. Resume it from the subscription details.");
            }
            a.tintedRow(
                options,
                icon(m),
                color(m),
                m.kind == 3 ? "Renewal date" : "Date",
                origin(m),
                () -> {
                  DatePickerDialog picker =
                      new DatePickerDialog(
                          a,
                          a.dialogTheme(),
                          (view, y, month, day) -> {
                            m.date = LocalDate.of(y, month + 1, day);
                            run();
                          },
                          m.unknown ? 2000 : m.date.getYear(),
                          m.date.getMonthValue() - 1,
                          m.date.getDayOfMonth());
                  if (m.unknown) {
                    picker.setTitle("Month and day · year ignored");
                    DatePicker p = picker.getDatePicker();
                    p.setMinDate(
                        LocalDate.of(2000, 1, 1)
                            .atStartOfDay(ZoneId.systemDefault())
                            .toInstant()
                            .toEpochMilli());
                    p.setMaxDate(
                        LocalDate.of(2000, 12, 31)
                            .atStartOfDay(ZoneId.systemDefault())
                            .toInstant()
                            .toEpochMilli());
                  }
                  picker.show();
                });
            if (m.kind >= 2) {
              a.row(
                  options,
                  R.drawable.i_refresh_cw,
                  "Repeat",
                  m.schedule(),
                  () -> {
                    int start = m.kind == 3 ? 1 : 0;
                    String[] list =
                        Arrays.copyOfRange(Milestone.SCHEDULES, start, Milestone.SCHEDULES.length);
                    int[] ids = new int[list.length];
                    for (int i = 0; i < ids.length; i++)
                      ids[i] =
                          i + start == m.frequency()
                              ? R.drawable.i_circle_check
                              : R.drawable.i_circle;
                    a.picker(
                        "Repeat",
                        list,
                        ids,
                        i -> {
                          m.frequency(i + start);
                          run();
                        });
                  });
            } else
              a.selectable(
                  options,
                  "Year unknown",
                  "Only remember the month and day",
                  a.accent,
                  m.unknown,
                  b -> {
                    m.unknown = b;
                    run();
                  });
            if (m.paused) return;
            a.line(options);
            a.row(
                options, R.drawable.i_bell, "Reminders", intervals(m), () -> chooseAlerts(m, this));
            if (m.alerts()) {
              a.row(
                  options,
                  R.drawable.i_clock_3,
                  "Time",
                  time(m),
                  () ->
                      new TimePickerDialog(
                              a,
                              a.dialogTheme(),
                              (v, h, min) -> {
                                m.minute = h * 60 + min;
                                run();
                              },
                              m.minute / 60,
                              m.minute % 60,
                              android.text.format.DateFormat.is24HourFormat(a))
                          .show());
              long next = m.nextAlarm(System.currentTimeMillis(), ZoneId.systemDefault());
              a.note(
                  options,
                  next == 0 ? "This reminder time has passed." : "Next alert · " + a.date(next));
            }
          }
        };
    draw.run();
    a.gap(l, 8);
    l.addView(groupName);
    a.gap(l, 9);
    l.addView(notes);
    a.gap(l, 14);
    l.addView(
        a.button(
            "Save date",
            R.drawable.i_check,
            true,
            () -> {
              m.name = a.val(name);
              m.price = m.kind == 3 ? a.val(cost) : "";
              m.group = a.val(groupName);
              m.notes = a.val(notes);
              if (m.name.isEmpty()) {
                name.setError("Enter a name");
                a.focus(name);
                return;
              }
              if (m.unknown) m.date = m.date.withYear(2000);
              if (original != null) PlannerAlarm.cancel(a, original);
              m.fired = 0;
              m.pending = m.nextAlarm(System.currentTimeMillis(), ZoneId.systemDefault());
              a.book.dates.put(m.id, m);
              Alarm.save();
              PlannerAlarm.dates(a, false);
              reset();
              if (m.days(LocalDate.now()) < 0) filter = 5;
              else if (m.kind == 3) filter = 4;
              a.close();
              a.go(6);
              if (m.alerts() && !Alarm.enabled(a)) a.allow();
            }));
    a.show();
  }
}
