// SPDX-License-Identifier: GPL-3.0-only
package com.wrakeeb.notch;

import static com.wrakeeb.notch.Book.*;

import java.time.*;

public class TaskTest {
  public static void main(String[] args) throws Exception {
    for (boolean dark : new boolean[] {false, true}) {
      IconPalette tones = new IconPalette(dark);
      assert tones.folders.length == 6;
      for (int i = 0; i < 6; i++) {
        assert tones.project(true, i) == tones.inbox;
        int folder = tones.project(false, i);
        assert folder != tones.inbox && tones.entry("Task", false, folder) == folder;
        assert tones.entry("Idea", false, folder) == tones.idea;
        assert tones.entry("Note", false, folder) == tones.note;
        assert tones.entry("Task", true, folder) == tones.done;
      }
    }
    for (boolean solid : new boolean[] {true, false})
      for (boolean dark : new boolean[] {true, false})
        for (int accent = 0; accent < 7; accent++) {
          IconPalette c = new IconPalette(dark, solid, accent == 6);
          int color = c.accents[accent];
          for (int bg : new int[] {c.bg, c.surface, c.lift}) {
            for (int text :
                new int[] {
                  c.ink,
                  c.sub,
                  color,
                  c.note,
                  c.selected,
                  c.done,
                  c.idea,
                  c.warning,
                  c.reminder,
                  c.inbox
                }) check(text, bg, 4.5);
            for (int folder : c.folders) check(folder, bg, 4.5);
          }
          check(c.on, color, 4.5);
          for (int tab : new int[] {0, 1, 5, 2, 6}) {
            int role = c.destination(tab);
            check(role, blend(c.surface, role, dark ? .14f : .075f), 4.5);
          }
        }
    System.out.println(
        "PASS all 28 theme, interface and accent combinations for text and active navigation"
            + " contrast");
    assert ReminderPolicy.mode(9) == ReminderPolicy.PRECISE;
    for (int i = 0; i < 3; i++) {
      assert ReminderPolicy.alarmClock(i, false) == (i != 2);
      assert ReminderPolicy.alarmClock(i, true) == (i == 0);
    }
    Task pending = new Task();
    pending.due = 300;
    assert ReminderPolicy.pending(pending, 0) && !ReminderPolicy.pending(pending, 300);
    pending.done = true;
    assert !ReminderPolicy.pending(pending, 0);
    pending.done = false;
    pending.gone = true;
    assert !ReminderPolicy.pending(pending, 0);
    long next = 0;
    for (long at : new long[] {900, 300, 300, 0, 600}) next = ReminderPolicy.earlier(next, at);
    assert next == 300;
    System.out.println("PASS reminder modes, duplicate suppression and next alarm selection");
    planner();
    Book b = new Book();
    Project p = new Project("Coding", 2);
    b.projects.add(p);
    p.code = Sync.code();
    Task t = new Task();
    t.title = "Idea";
    t.body = "Test 🗂";
    t.touch();
    p.entries.put(t.id, t);
    assert !b.encode(false).contains(p.code);
    assert new Book(b.encode(true), true).find(p.id).code.equals(p.code);
    Project in1 = new Project("Inbox", 1), in2 = new Project("Inbox", 2);
    String oldId = in1.id;
    Sharing.distinguish(b, java.util.Arrays.asList(in1, in2));
    assert in1.name.equals("Inbox (shared)")
        && in2.name.equals("Inbox (shared 2)")
        && oldId.equals(in1.id);
    assert b.inbox().name.equals("Inbox");
    String other = Sync.code();
    java.util.List<String> codes = java.util.Arrays.asList(p.code, other);
    assert Sharing.parse(Sharing.pack(codes)).equals(codes);
    assert Sharing.parse(p.code).size() == 1;
    for (String invalid : new String[] {"", "notch:bad", p.code + ".", p.code + "." + p.code}) {
      try {
        Sharing.parse(invalid);
        throw new AssertionError();
      } catch (IllegalArgumentException expected) {
      }
    }
    t.due = System.currentTimeMillis() + 60000;
    t.pin = true;
    Project subset =
        Sharing.collection(
            "Copy",
            java.util.Collections.singletonList(t),
            false,
            false,
            System.currentTimeMillis());
    Task x = subset.entries.firstEntry().getValue();
    assert !x.id.equals(t.id) && x.body.isEmpty() && !x.pin && x.due == 0;
    assert !subset.json().toString().contains(p.code) && !subset.json().toString().contains(t.id);
    assert !t.body.isEmpty() && t.pin && t.due > 0;
    Project included =
        Sharing.collection(
            "Copy", java.util.Collections.singletonList(t), true, true, System.currentTimeMillis());
    assert included.entries.firstEntry().getValue().due == t.due;
    assert included.entries.firstEntry().getValue().body.equals(t.body);
    System.out.println(
        "PASS invitation bundles, bad codes, entry isolation, details and reminder controls");
    String text = b.encode(false);
    assert Sync.open(p.code, Sync.seal(p.code, text)).equals(text);
    Project second = p.copy();
    t.erase();
    assert second.merge(p) == 1;
    assert second.count() == 0;
    assert p.merge(second) == 0;
    String tags = Sync.repo + "/releases/tag/";
    assert Sync.releaseLocation(tags + "v1.4.3").equals("v1.4.3");
    for (String invalid :
        new String[] {
          null,
          "https://example.org/releases/tag/v9.9.9",
          tags + "v2.0.0-rc1",
          tags + "v1.4.4?to=elsewhere",
          tags + "v98765432101.2.3"
        }) {
      try {
        Sync.releaseLocation(invalid);
        throw new AssertionError("unexpected release");
      } catch (java.io.IOException expected) {
      }
    }
    System.out.println(
        "PASS release link, malformed tags, foreign redirect and prerelease rejection");
    assert IconPalette.index(-1, 7) == 0;
    assert IconPalette.index(6, 7) == 6;
    assert IconPalette.index(7, 7) == 0;
    IconPalette colors = new IconPalette(false);
    assert colors.project(false, Integer.MAX_VALUE) == colors.folders[0];
    assert Sync.newer("v1.4.5")
        && !Sync.newer("v1.4.4")
        && !Sync.newer("v1.4.3")
        && !Sync.newer("v1.4.2")
        && !Sync.newer("v1.4.1")
        && !Sync.newer("v1.4.0")
        && !Sync.newer("v1.3.1")
        && !Sync.newer("v1.3.0")
        && !Sync.newer("v1.2.1")
        && !Sync.newer("v1.2.0")
        && !Sync.newer("v1.1.1")
        && !Sync.newer("v1.1.0")
        && !Sync.newer("v1.0.0");
    Book restored = new Book(text, false);
    assert restored.find(p.id).code.isEmpty();
    Book target = new Book();
    target.importCopies(restored, 0);
    assert target.projects.size() == 2 && target.projects.get(1).count() == 1;
    assert target.find(p.id) == null && !target.projects.get(1).entries.containsKey(t.id);
    assert target.projects.get(1).entries.firstEntry().getValue().body.equals("Test 🗂");
    try {
      new Book("{}", false);
      throw new AssertionError();
    } catch (org.json.JSONException expected) {
    }
    assert !b.encode(false).contains(t.id);
    System.out.println(
        "PASS project backup, code exclusion, encrypted round trip, deletion, merge and updates");
    if (args.length > 0) {
      Task a = new Task();
      a.title = "Temporary QA";
      a.touch();
      p.entries.put(a.id, a);
      Sync.exchange(p, p.code, true);
      Project remote = Sync.exchange(null, p.code, false);
      assert remote.count() == 1;
      remote.entries.get(a.id).done = true;
      remote.entries.get(a.id).touch();
      Sync.exchange(remote, p.code, false);
      assert Sync.exchange(p, p.code, false).count() == 0;
      remote.entries.get(a.id).erase();
      remote.name = "QA";
      Sync.exchange(remote, p.code, false);
      System.out.println("PASS live two-client sync");
    }
  }

  static double linear(int component) {
    double x = (component & 255) / 255.0;
    return x <= .04045 ? x / 12.92 : Math.pow((x + .055) / 1.055, 2.4);
  }

  static double luminance(int c) {
    return .2126 * linear(c >> 16) + .7152 * linear(c >> 8) + .0722 * linear(c);
  }

  static int blend(int bg, int tint, float x) {
    int result = 0;
    for (int shift = 0; shift < 24; shift += 8)
      result |= (int) ((bg >> shift & 255) * (1 - x) + (tint >> shift & 255) * x) << shift;
    return result;
  }

  static void check(int fg, int bg, double threshold) {
    double a = luminance(fg),
        b = luminance(bg),
        ratio = (Math.max(a, b) + .05) / (Math.min(a, b) + .05);
    if (ratio < threshold)
      throw new AssertionError(
          Integer.toHexString(fg) + " on " + Integer.toHexString(bg) + " = " + ratio);
  }

  static void planner() throws Exception {
    Focus f = new Focus();
    f.minutes[0] = 1;
    f.cycle = 2;
    f.start(2, 50000, 3000);
    f.pause(5000);
    assert f.elapsed(100000) == 2000;
    f.start(2, 60000, 7000);
    f = new Focus(f.encode());
    assert f.elapsed(9000) == 4000;
    f.recover(3, 64000, 1000);
    assert f.elapsed(1000) == 6000;
    assert !f.expired(54999) && f.expired(55000);
    f.finish(118000, 55000);
    assert f.history.size() == 1 && f.stage == Focus.SHORT && f.round == 1;
    f.skip();
    f.start(3, 120000, 57000);
    f.finish(180000, 117000);
    assert f.stage == Focus.LONG;
    f.start(3, 181000, 118000);
    f.finish(1081000, 1018000);
    assert f.stage == 0 && f.history.size() == 2 && f.round == 0;
    f.stage = Focus.WATCH;
    f.start(3, 1090000, 1050000);
    f.lap(1052000);
    f.pause(1053000);
    f.start(3, 1100000, 1060000);
    f.finish(1102000, 1062000);
    f = new Focus(f.encode());
    assert f.history.get(0).duration == 5000 && f.history.get(0).splits.get(0) == 2000;
    assert TimeText.split(3601230).equals("1:00:01.23");
    Milestone m = new Milestone();
    m.name = "Test";
    m.date = LocalDate.of(2000, 2, 29);
    assert m.days(LocalDate.of(2027, 2, 28)) == 0 && m.years(LocalDate.of(2027, 2, 28)) == 27;
    assert m.next(LocalDate.of(2027, 3, 1)).equals(LocalDate.of(2028, 2, 29));
    m.unknown = true;
    assert m.years(LocalDate.now()) < 0;
    m.date = LocalDate.of(2000, 1, 1);
    m.only(7);
    ZoneId z = ZoneId.of("UTC");
    long at = m.nextAlarm(Instant.parse("2026-12-22T00:00:00Z").toEpochMilli(), z);
    assert at == Instant.parse("2026-12-25T09:00:00Z").toEpochMilli();
    assert m.nextAlarm(at, z) == Instant.parse("2027-12-25T09:00:00Z").toEpochMilli();
    m.annual = m.unknown = false;
    m.kind = 2;
    assert m.nextAlarm(at, z) == 0;
    m.date = LocalDate.of(2027, 3, 14);
    m.only(0);
    m.minute = 150;
    assert m.nextAlarm(at, ZoneId.of("America/New_York"))
        == Instant.parse("2027-03-14T07:30:00Z").toEpochMilli();
    Milestone birthdays = new Milestone();
    birthdays.date = LocalDate.of(2000, 1, 13);
    birthdays.name = "Birthday";
    birthdays.minute = 480;
    birthdays.leads.addAll(java.util.Arrays.asList(1, 7, 28));
    birthdays = new Milestone(birthdays.json());
    long from = Instant.parse("2026-12-01T09:00:00Z").toEpochMilli();
    for (String day :
        new String[] {"2026-12-16", "2027-01-06", "2027-01-12", "2027-01-13", "2027-12-16"}) {
      long next = birthdays.nextAlarm(from, z);
      assert next == Instant.parse(day + "T08:00:00Z").toEpochMilli();
      assert birthdays
          .alarmDate(next, z)
          .equals(LocalDate.of(day.equals("2027-12-16") ? 2028 : 2027, 1, 13));
      birthdays.fired = next;
    }
    birthdays.only(-1);
    assert new Milestone(birthdays.json()).nextAlarm(from, z) == 0;
    org.json.JSONObject legacy = birthdays.json();
    legacy.remove("leads");
    legacy.put("lead", 1);
    assert new Milestone(legacy).leads.first() == 1;
    legacy.put("leads", new org.json.JSONArray().put(-1));
    try {
      new Milestone(legacy);
      throw new AssertionError();
    } catch (org.json.JSONException expected) {
    }
    System.out.println(
        "PASS multi-reminder sequences, previous year, legacy data and disabled alerts");
    Book src = new Book();
    src.dates.put(m.id, m);
    Book copy = new Book(src.encode(false), false);
    Book dst = new Book();
    dst.importCopies(copy, at);
    dst.importCopies(copy, at);
    assert dst.dates.size() == 1 && dst.dates.get(m.id).date.equals(m.date);
    System.out.println(
        "Timers, laps, reboot, cycles, leap days, DST, yearly rollover and date restore passed");
  }
}
