// SPDX-License-Identifier: GPL-3.0-only
package com.wrakeeb.notch;

import static com.wrakeeb.notch.Book.*;

import java.util.*;

final class Sharing {
  static String pack(Collection<String> codes) {
    return codes.size() == 1 ? codes.iterator().next() : "notch:" + String.join(".", codes);
  }

  static List<String> parse(String text) {
    String v = text.replaceAll("[\\s-]", "").toLowerCase(Locale.ROOT);
    if (v.startsWith("notch:")) v = v.substring(6);
    LinkedHashSet<String> out = new LinkedHashSet<>();
    for (String s : v.split("[.]", -1)) {
      if (!s.matches("[0-9a-f]{32}") || !out.add(s) || out.size() > 80)
        throw new IllegalArgumentException();
    }
    return new ArrayList<>(out);
  }

  static Project collection(
      String name, Collection<Task> selected, boolean details, boolean reminders, long now) {
    Project p = new Project(name, 2);
    for (Task original : selected) {
      if (original.gone) continue;
      Task t = original.copy();
      t.id = Book.id();
      t.pin = false;
      if (!details) {
        t.body = "";
        t.category = "";
      }
      if (!reminders || t.due <= now || t.done) t.due = 0;
      t.created = now;
      t.edit = now;
      p.entries.put(t.id, t);
    }
    if (p.entries.isEmpty()) throw new IllegalArgumentException("Choose an entry");
    return p;
  }

  // Project names are local display labels. Never change the shared UUID or code.
  static void distinguish(Book book, List<Project> incoming) {
    Set<String> names = new HashSet<>();
    for (Project p : book.projects) names.add(p.name.trim().toLowerCase(Locale.ROOT));
    for (Project p : incoming) {
      String base = p.name.trim();
      if (base.length() > 40) {
        int end = Character.isHighSurrogate(base.charAt(39)) ? 39 : 40;
        base = base.substring(0, end);
      }
      int n = 1;
      while (!names.add(p.name.trim().toLowerCase(Locale.ROOT))) {
        p.name = base + (n == 1 ? " (shared)" : " (shared " + n + ")");
        n++;
      }
    }
  }

  static int count(Project p) {
    int count = 0;
    for (Task t : p.entries.values()) if (!t.gone) count++;
    return count;
  }
}
