// SPDX-License-Identifier: GPL-3.0-only
package com.wrakeeb.notch;

import static com.wrakeeb.notch.Book.*;

import java.time.*;

public class TaskTest {
  public static void main(String[] args) throws Exception {
    packs();
    organization();
    projectStyleAndAge();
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
    assert Sync.newer("v1.5.3")
        && !Sync.newer("v1.5.2")
        && !Sync.newer("v1.5.1")
        && !Sync.newer("v1.5.0")
        && !Sync.newer("v1.4.5")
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

  static void projectStyleAndAge() throws Exception {
    Book b = new Book();
    Project p = new Project("Personal", 4);
    b.projects.add(p);
    Project legacy = new Project(p.json());
    assert !legacy.customColor && legacy.color == 4 && legacy.symbol.isEmpty();
    assert !p.json().has("symbol") && !p.json().has("customColor");
    p.symbol = "star";
    p.customColor = true;
    for (boolean local : new boolean[] {false, true}) {
      Project copy = new Book(b.encode(local), local).find(p.id);
      assert copy.customColor && copy.color == 4 && copy.symbol.equals("star");
    }
    Project shared = p.copy();
    shared.symbol = "timer";
    shared.customColor = false;
    p.merge(shared);
    assert p.symbol.equals("star") && p.customColor;
    Book restored = new Book();
    restored.importCopies(b, 0);
    assert restored.projects.get(1).symbol.equals("star") && restored.projects.get(1).customColor;
    assert new Project(p.json().put("symbol", "unknown symbol")).symbol.isEmpty();
    System.out.println("PASS project icon and tint, legacy defaults, sharing and recovery");

    Milestone m = new Milestone();
    m.date = LocalDate.of(2000, 2, 29);
    assert m.ageOn(LocalDate.of(2001, 2, 28)).equals(Period.of(1, 0, 0));
    assert m.ageOn(LocalDate.of(2024, 2, 28)).equals(Period.of(23, 11, 30));
    assert m.ageOn(LocalDate.of(2024, 2, 29)).equals(Period.of(24, 0, 0));
    assert m.ageOn(LocalDate.of(2025, 3, 1)).equals(Period.of(25, 0, 1));
    m.date = LocalDate.of(2024, 1, 31);
    assert m.ageOn(LocalDate.of(2024, 2, 29)).equals(Period.of(0, 1, 0));
    assert m.ageOn(LocalDate.of(2024, 3, 1)).equals(Period.of(0, 1, 1));
    assert m.ageOn(LocalDate.of(2024, 3, 31)).equals(Period.of(0, 2, 0));
    assert m.ageOn(m.date).isZero();
    assert m.ageOn(m.date.minusDays(1)) == null;
    m.date = LocalDate.of(1996, 12, 30);
    assert m.ageOn(LocalDate.of(2026, 12, 27)).equals(Period.of(29, 11, 27));
    m.unknown = true;
    assert m.ageOn(LocalDate.now()) == null;
    m.unknown = false;
    m.type(1);
    assert m.ageOn(LocalDate.now()) == null;
    System.out.println(
        "PASS birthday age before and on a birthday, leap days, month ends, unknown and future"
            + " years");
    Focus f = new Focus();
    f.stage = Focus.WATCH;
    f.start(1, 100, 200);
    f.lap(1440);
    f.pause(1750);
    f.reset();
    assert f.history.isEmpty() && f.laps.isEmpty() && !f.active();
    f.start(1, 5000, 6000);
    f.lap(6820);
    f.pause(7000);
    f.finish(8000, 9000);
    assert f.history.size() == 1
        && f.history.get(0).duration == 1000
        && f.history.get(0).splits.get(0) == 820;
    assert !f.active() && f.laps.isEmpty();
    f.reset();
    assert new Focus(f.encode()).history.size() == 1;
    System.out.println(
        "PASS stopwatch save preserves lap history, reset discards only the active session");
  }

  static void organization() throws Exception {
    Book book = new Book();
    Project p = new Project("Studio", 3);
    book.projects.add(p);
    Task task = new Task();
    task.title = "Photo book";
    task.category = "Printing";
    task.touch();
    p.entries.put(task.id, task);
    assert p.changeCategory("", "Research");
    assert !p.changeCategory("", "research");
    assert p.categories().contains("printing");
    Project peer = p.copy();
    assert p.changeCategory("Printing", "Press");
    assert task.category.equals("Press") && peer.merge(p) > 0 && p.merge(peer) == 0;
    assert peer.changeCategory("Press", "") && peer.entries.get(task.id).category.isEmpty();
    assert p.merge(peer) > 0 && !p.categories().contains("Press");
    assert p.merge(peer) == 0;
    assert p.count() == 1 && !p.entries.get(task.id).gone;
    task = p.entries.get(task.id);
    task.category = "Research";
    task.touch();
    assert p.changeCategory("", "Empty");
    assert new Book(book.encode(true), true).find(p.id).categories().size() == 2;
    Book restored = new Book(book.encode(false), false);
    Book copy = new Book();
    copy.importCopies(restored, System.currentTimeMillis());
    assert copy.projects.get(1).categories().contains("Empty");
    assert copy.projects.get(1).entries.firstEntry().getValue().category.equals("Research");
    Project privateCopy =
        Sharing.collection("Public", java.util.Collections.singletonList(task), false, false, 100);
    assert !privateCopy.json().toString().contains("Research");
    task.erase();
    assert !task.json().toString().contains("Research");
    System.out.println(
        "PASS subcategory assignment, rename, safe removal, two-way merge, backups and private"
            + " copies");

    Milestone sub = new Milestone();
    sub.type(3);
    sub.name = "Cloud storage";
    sub.price = "$9.99";
    sub.date = LocalDate.of(2024, 1, 31);
    sub.minute = 9 * 60;
    sub.leads.add(3);
    assert sub.next(LocalDate.of(2024, 2, 2)).equals(LocalDate.of(2024, 2, 29));
    assert sub.next(LocalDate.of(2024, 3, 1)).equals(LocalDate.of(2024, 3, 31));
    assert sub.next(LocalDate.of(2025, 2, 1)).equals(LocalDate.of(2025, 2, 28));
    assert sub.next(LocalDate.of(2025, 4, 30)).equals(LocalDate.of(2025, 4, 30));
    ZoneId zone = ZoneId.of("America/New_York");
    long prior = ZonedDateTime.of(2025, 2, 25, 8, 0, 0, 0, zone).toInstant().toEpochMilli();
    long ahead = sub.nextAlarm(prior, zone);
    assert Instant.ofEpochMilli(ahead).atZone(zone).toLocalDate().equals(LocalDate.of(2025, 2, 25));
    assert sub.alarmDate(ahead, zone).equals(LocalDate.of(2025, 2, 28));
    long today = sub.nextAlarm(ahead, zone);
    assert Instant.ofEpochMilli(today).atZone(zone).toLocalDate().equals(LocalDate.of(2025, 2, 28));
    long march = sub.nextAlarm(today, zone);
    assert Instant.ofEpochMilli(march)
        .atZone(zone)
        .equals(ZonedDateTime.of(2025, 3, 28, 9, 0, 0, 0, zone));
    sub.paused = true;
    assert sub.nextAlarm(today, zone) == 0;
    book.dates.put(sub.id, sub);
    Milestone paused = new Book(book.encode(false), false).dates.get(sub.id);
    assert paused.paused && paused.leads.size() == 2 && paused.price.equals("$9.99");
    paused.paused = false;
    assert paused.nextAlarm(today, zone) == march;
    sub.paused = false;
    sub.frequency(4);
    assert sub.next(LocalDate.of(2025, 2, 1)).equals(LocalDate.of(2025, 4, 30));
    sub.frequency(5);
    assert sub.next(LocalDate.of(2025, 2, 1)).equals(LocalDate.of(2025, 7, 31));
    sub.frequency(6);
    assert sub.next(LocalDate.of(2025, 2, 1)).equals(LocalDate.of(2026, 1, 31));
    sub.type(2);
    sub.price = "";
    sub.date = LocalDate.of(2026, 6, 1);
    sub.frequency(1);
    sub.only(14);
    assert sub.next(LocalDate.of(2026, 6, 2)).equals(LocalDate.of(2026, 6, 8));
    long t = LocalDate.of(2026, 6, 8).atTime(9, 0).atZone(zone).toInstant().toEpochMilli();
    assert sub.alarmDate(t, zone).equals(LocalDate.of(2026, 6, 22));
    assert sub.nextAlarm(t - 1, zone) == t;
    sub.frequency(2);
    assert sub.next(LocalDate.of(2026, 6, 2)).equals(LocalDate.of(2026, 6, 15));
    sub.frequency(0);
    assert sub.nextAlarm(t, zone) == 0;
    System.out.println(
        "PASS subscription schedules, paused alerts, month ends, leap years, repeated events, early"
            + " warnings and DST");
  }

  static void packs() {
    assert IconColors.index(null) == IconColors.PRISM;
    assert IconColors.index("old-value") == IconColors.PRISM;
    assert IconColors.ORDER[0] == IconColors.PRISM;
    java.util.Set<String> keys = new java.util.HashSet<>();
    for (int k : IconColors.ORDER) {
      assert keys.add(IconColors.key(k));
      assert IconColors.index(IconColors.key(k)) == k;
    }
    assert keys.size() == 7 && keys.size() == IconColors.TITLES.length;
    int count = 0, checks = 0;
    for (boolean dark : new boolean[] {true, false})
      for (boolean solid : new boolean[] {true, false})
        for (int h = 0; h < 7; h++)
          for (int k : IconColors.ORDER) {
            IconPalette base = new IconPalette(dark, solid, h == 6);
            IconColors c = new IconColors(base, dark, base.accents[h], k);
            for (int folder : base.folders) {
              assert c.task("Task", false, folder) == (c.original ? folder : c.open);
              assert c.task("Task", true, folder) == c.done;
              assert c.task("Idea", false, folder) == c.idea;
              assert c.task("Note", false, folder) == c.note;
            }
            assert c.capture("Task") == c.inbox;
            for (int tab : new int[] {0, 1, 2, 5, 6}) {
              assert c.tabIcon(tab, true) == c.tab(tab);
              if (c.original) assert c.tab(tab) == base.destination(tab);
              if (k == IconColors.INK) assert c.tab(tab) == base.accents[h];
              if (k != IconColors.VIVID) assert c.tabIcon(tab, false) == base.sub;
              check(c.tab(tab), blend(base.surface, c.tab(tab), dark ? .14f : .075f), 4.5);
              if (!c.original) checks++;
            }
            if (!c.original)
              for (int background : new int[] {base.bg, base.surface, base.lift}) {
                for (int fg :
                    new int[] {
                      c.inbox, c.open, c.idea, c.note, c.reminder, c.pin, c.project, c.tool
                    }) {
                  check(fg, background, 3);
                  checks++;
                }
                for (int fg :
                    new int[] {
                      c.done, c.danger, c.focus, c.birthday, c.anniversary, c.event, c.action
                    }) {
                  check(fg, background, 4.5);
                  checks++;
                }
              }
            count++;
          }
    assert count == 196 && checks == 8400;
    System.out.println(
        "PASS " + count + " icon pack combinations and " + checks + " foreground contrast checks");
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
