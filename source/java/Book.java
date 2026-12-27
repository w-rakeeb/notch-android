// SPDX-License-Identifier: GPL-3.0-only
package com.wrakeeb.notch;

import java.util.*;
import org.json.*;

final class Book {
  static String id() {
    return UUID.randomUUID().toString();
  }

  static class Task {
    String id = id(), title = "", body = "", category = "", type = "Task";
    boolean done, pin, gone;
    long due, edit, created = System.currentTimeMillis();

    Task() {}

    Task(JSONObject o) throws JSONException {
      id = UUID.fromString(o.getString("id")).toString();
      title = o.getString("title");
      body = o.getString("body");
      category = o.optString("category", "").trim();
      if (!category.isEmpty()) validCategory(category);
      type = o.getString("type");
      done = o.getBoolean("done");
      pin = o.getBoolean("pin");
      gone = o.getBoolean("gone");
      due = o.getLong("due");
      edit = o.getLong("edit");
      created = o.getLong("created");
      if (title.length() > 500
          || body.length() > 30000
          || due < 0
          || due > 32503680000000L
          || edit < 0
          || edit > 32503680000000L
          || (!gone && title.trim().isEmpty())
          || !Arrays.asList("Idea", "Task", "Note").contains(type))
        throw new JSONException("Invalid entry");
    }

    void touch() {
      edit = Math.max(System.currentTimeMillis(), edit + 1);
    }

    void erase() {
      title = body = category = "";
      due = 0;
      pin = done = false;
      gone = true;
      touch();
    }

    JSONObject json() throws JSONException {
      return new JSONObject()
          .put("id", id)
          .put("category", category.isEmpty() ? null : category)
          .put("title", title)
          .put("body", body)
          .put("type", type)
          .put("done", done)
          .put("gone", gone)
          .put("pin", pin)
          .put("due", due)
          .put("edit", edit)
          .put("created", created);
    }

    Task copy() {
      try {
        return new Task(json());
      } catch (Exception e) {
        throw new IllegalStateException(e);
      }
    }
  }

  static void validCategory(String title) throws JSONException {
    if (title.trim().isEmpty()
        || title.length() > 40
        || title.indexOf('\n') >= 0
        || title.indexOf('\r') >= 0) throw new JSONException("Invalid subcategory");
  }

  static class Project {
    String id = id(), name, code = "";
    int color;
    // Earlier builds cycled through six tints automatically. Keep that index for old clients.
    boolean customColor;
    String symbol = "";
    TreeMap<String, Task> entries = new TreeMap<>();

    // Positive stamps keep empty subcategories visible. Negative stamps propagate removals
    // when two devices merge. Entries carry their own label for moves and individual copies.
    private final TreeMap<String, Long> labels = new TreeMap<>();

    SortedSet<String> categories() {
      TreeSet<String> names = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
      for (Map.Entry<String, Long> e : labels.entrySet())
        if (e.getValue() > 0) names.add(e.getKey());
      for (Task t : entries.values()) if (!t.gone && !t.category.isEmpty()) names.add(t.category);
      return names;
    }

    private void mark(String name, boolean live) {
      long stamp =
          Math.max(System.currentTimeMillis(), Math.abs(labels.getOrDefault(name, 0L)) + 1);
      labels.put(name, live ? stamp : -stamp);
    }

    boolean changeCategory(String old, String name) {
      name = name.trim();
      if (old.equals(name)
          || name.length() > 40
          || (name.isEmpty() && old.isEmpty())
          || name.contains("\n")
          || name.contains("\r")
          || (!old.equalsIgnoreCase(name) && categories().contains(name))) return false;
      if (!old.isEmpty()) {
        if (!categories().contains(old)) return false;
        for (String key : new ArrayList<>(labels.keySet()))
          if (key.equalsIgnoreCase(old)) mark(key, false);
        if (!labels.containsKey(old)) mark(old, false);
        for (Task t : entries.values())
          if (!t.gone && t.category.equalsIgnoreCase(old)) {
            t.category = name;
            t.touch();
          }
      }
      if (!name.isEmpty()) mark(name, true);
      return true;
    }

    Project(String n, int c) {
      name = n;
      color = c;
    }

    Project(JSONObject o) throws JSONException {
      id = UUID.fromString(o.getString("id")).toString();
      name = o.getString("name");
      color = o.getInt("color");
      customColor = o.optBoolean("customColor");
      symbol = o.optString("symbol", "");
      if (!symbol.matches("[a-z_]{0,24}")) symbol = "";
      if (color < 0 || color >= 6 || name.trim().isEmpty() || name.length() > 60)
        throw new JSONException("Invalid project");
      JSONArray groups = o.optJSONArray("categories");
      if (groups != null)
        for (int i = 0; i < groups.length(); i++) {
          JSONObject value = groups.getJSONObject(i);
          String key = value.getString("name");
          validCategory(key);
          long stamp = value.getLong("stamp");
          if (stamp == 0 || stamp < -32503680000000L || stamp > 32503680000000L)
            throw new JSONException("Invalid category timestamp");
          labels.put(key, stamp);
        }
      JSONArray a = o.getJSONArray("entries");
      for (int i = 0; i < a.length(); i++) {
        Task t = new Task(a.getJSONObject(i));
        if (entries.put(t.id, t) != null) throw new JSONException("Duplicate entry");
      }
    }

    JSONObject json() throws JSONException {
      JSONArray a = new JSONArray();
      for (Task t : entries.values()) a.put(t.json());
      JSONArray groups = new JSONArray();
      for (Map.Entry<String, Long> item : labels.entrySet())
        groups.put(new JSONObject().put("name", item.getKey()).put("stamp", item.getValue()));
      return new JSONObject()
          .put("id", id)
          .put("name", name)
          .put("color", color)
          .put("customColor", customColor ? Boolean.TRUE : null)
          .put("symbol", symbol.isEmpty() ? null : symbol)
          .put("entries", a)
          .put("categories", groups.length() == 0 ? null : groups);
    }

    int merge(Project other) throws JSONException {
      if (!id.equals(other.id)) throw new JSONException("Different projects");
      int n = 0;
      for (Map.Entry<String, Long> e : other.labels.entrySet()) {
        long current = labels.getOrDefault(e.getKey(), 0L), next = e.getValue();
        if (Math.abs(next) > Math.abs(current)
            || Math.abs(next) == Math.abs(current) && next < current) {
          labels.put(e.getKey(), next);
          n++;
        }
      }
      for (Task t : other.entries.values()) {
        Task old = entries.get(t.id);
        if (old == null
            || old.edit < t.edit
            || old.edit == t.edit && old.json().toString().compareTo(t.json().toString()) < 0) {
          entries.put(t.id, t.copy());
          n++;
        }
      }
      return n;
    }

    Project copy() {
      try {
        Project p = new Project(json());
        p.code = code;
        return p;
      } catch (Exception e) {
        throw new IllegalStateException(e);
      }
    }

    int count() {
      int n = 0;
      for (Task t : entries.values()) if (!t.gone && !t.done) n++;
      return n;
    }
  }

  final LinkedHashMap<String, Milestone> dates = new LinkedHashMap<>();
  final List<Project> projects = new ArrayList<>();

  Book() {
    projects.add(new Project("Inbox", 0));
  }

  Book(String raw, boolean local) throws JSONException {
    JSONObject o = new JSONObject(raw);
    if (o.getInt("notch") != 1) throw new JSONException("Unknown version");
    JSONArray a = o.getJSONArray("projects");
    for (int i = 0; i < a.length(); i++) {
      JSONObject j = a.getJSONObject(i);
      Project p = new Project(j);
      if (find(p.id) != null) throw new JSONException("Duplicate project");
      if (local) p.code = j.optString("code", "");
      projects.add(p);
    }
    if (o.has("dates")) {
      JSONArray calendar = o.getJSONArray("dates");
      for (int i = 0; i < calendar.length(); i++) {
        Milestone date = new Milestone(calendar.getJSONObject(i));
        if (dates.put(date.id, date) != null) throw new JSONException("Duplicate date");
      }
    }
    if (projects.isEmpty()) throw new JSONException("Missing inbox");
  }

  Project find(String id) {
    for (Project p : projects) if (p.id.equals(id)) return p;
    return null;
  }

  Project inbox() {
    return projects.get(0);
  }

  int importCopies(Book src, long now) {
    int n = 0;
    for (Milestone event : src.dates.values())
      if (!dates.containsKey(event.id)) {
        Milestone copy = event.copy();
        copy.fired = copy.pending = 0;
        dates.put(copy.id, copy);
      }
    for (Project old : src.projects) {
      Project copy =
          new Project(
              old.name.substring(0, Math.min(49, old.name.length())) + " (copy)", old.color);
      copy.customColor = old.customColor;
      copy.symbol = old.symbol;
      for (String name : old.categories()) copy.mark(name, true);
      for (Task entry : old.entries.values())
        if (!entry.gone) {
          Task task = entry.copy();
          task.id = Book.id();
          if (task.due <= now) task.due = 0;
          copy.entries.put(task.id, task);
          n++;
        }
      if (!copy.entries.isEmpty() || !copy.labels.isEmpty() || old != src.inbox())
        projects.add(copy);
    }
    return n;
  }

  String encode(boolean local) {
    try {
      JSONArray a = new JSONArray();
      for (Project p : projects) {
        JSONObject j = p.json();
        if (local) j.put("code", p.code);
        else {
          if (j.has("categories")) {
            JSONArray cats = new JSONArray();
            for (String name : p.categories())
              cats.put(
                  new JSONObject()
                      .put("name", name)
                      .put("stamp", Math.max(1, p.labels.getOrDefault(name, 1L))));
            j.put("categories", cats);
          }
          JSONArray live = new JSONArray();
          for (Task t : p.entries.values()) if (!t.gone) live.put(t.json());
          j.put("entries", live);
        }
        a.put(j);
      }
      JSONArray calendar = new JSONArray();
      for (Milestone m : dates.values()) calendar.put(m.json());
      return new JSONObject().put("notch", 1).put("dates", calendar).put("projects", a).toString();
    } catch (Exception e) {
      throw new IllegalStateException(e);
    }
  }
}
