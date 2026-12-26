// SPDX-License-Identifier: GPL-3.0-only
package com.wrakeeb.notch;

import java.util.*;
import org.json.*;

final class Book {
  static String id() {
    return UUID.randomUUID().toString();
  }

  static class Task {
    String id = id(), title = "", body = "", type = "Task";
    boolean done, pin, gone;
    long due, edit, created = System.currentTimeMillis();

    Task() {}

    Task(JSONObject o) throws JSONException {
      id = UUID.fromString(o.getString("id")).toString();
      title = o.getString("title");
      body = o.getString("body");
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
      title = body = "";
      due = 0;
      pin = done = false;
      gone = true;
      touch();
    }

    JSONObject json() throws JSONException {
      return new JSONObject()
          .put("id", id)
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

  static class Project {
    String id = id(), name, code = "";
    int color;
    TreeMap<String, Task> entries = new TreeMap<>();

    Project(String n, int c) {
      name = n;
      color = c;
    }

    Project(JSONObject o) throws JSONException {
      id = UUID.fromString(o.getString("id")).toString();
      name = o.getString("name");
      color = o.getInt("color");
      if (color < 0 || color >= 6 || name.trim().isEmpty() || name.length() > 60)
        throw new JSONException("Invalid project");
      JSONArray a = o.getJSONArray("entries");
      for (int i = 0; i < a.length(); i++) {
        Task t = new Task(a.getJSONObject(i));
        if (entries.put(t.id, t) != null) throw new JSONException("Duplicate entry");
      }
    }

    JSONObject json() throws JSONException {
      JSONArray a = new JSONArray();
      for (Task t : entries.values()) a.put(t.json());
      return new JSONObject().put("id", id).put("name", name).put("color", color).put("entries", a);
    }

    int merge(Project other) throws JSONException {
      if (!id.equals(other.id)) throw new JSONException("Different projects");
      int n = 0;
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
      for (Task entry : old.entries.values())
        if (!entry.gone) {
          Task task = entry.copy();
          task.id = Book.id();
          if (task.due <= now) task.due = 0;
          copy.entries.put(task.id, task);
          n++;
        }
      if (!copy.entries.isEmpty() || old != src.inbox()) projects.add(copy);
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
