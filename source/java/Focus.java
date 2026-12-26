// SPDX-License-Identifier: GPL-3.0-only
package com.wrakeeb.notch;

import java.time.*;
import java.util.*;
import org.json.*;

final class Focus {
  static final int WORK = 0, SHORT = 1, LONG = 2, WATCH = 3;
  static final String[] LABELS = {"Focus", "Short break", "Long break", "Stopwatch"};
  int stage, round, cycle = 4, boot;
  int[] minutes = {25, 5, 15};
  long base, anchor, wall;
  String task = "", label = "";
  ArrayList<Long> laps = new ArrayList<>();
  ArrayList<Log> history = new ArrayList<>();

  static class Log {
    long end, duration;
    String title;
    boolean watch;
    ArrayList<Long> splits;

    Log(long e, long d, String t, boolean w, List<Long> s) {
      end = e;
      duration = d;
      title = t;
      watch = w;
      splits = new ArrayList<>(s);
    }

    JSONObject json() throws JSONException {
      return new JSONObject()
          .put("end", end)
          .put("duration", duration)
          .put("title", title)
          .put("watch", watch)
          .put("laps", new JSONArray(splits));
    }
  }

  boolean running() {
    return wall > 0;
  }

  boolean active() {
    return running() || base > 0;
  }

  boolean watch() {
    return stage == WATCH;
  }

  boolean rest() {
    return stage == SHORT || stage == LONG;
  }

  long target() {
    return watch() ? 0 : minutes[stage] * 60000L;
  }

  long elapsed(long tick) {
    return base + (running() ? Math.max(0, tick - anchor) : 0);
  }

  boolean expired(long tick) {
    return running() && !watch() && elapsed(tick) >= target();
  }

  void recover(int currentBoot, long now, long tick) {
    if (running() && (boot != currentBoot || tick < anchor)) {
      base += Math.max(0, now - wall);
      wall = now;
      anchor = tick;
      boot = currentBoot;
    }
  }

  void start(int b, long now, long tick) {
    if (!running()) {
      boot = b;
      wall = now;
      anchor = tick;
    }
  }

  void pause(long tick) {
    if (running()) {
      base = Math.max(1, elapsed(tick));
      wall = anchor = 0;
    }
  }

  void reset() {
    base = anchor = wall = 0;
    laps.clear();
  }

  void lap(long tick) {
    long time = elapsed(tick);
    if (watch()
        && running()
        && laps.size() < 100
        && (laps.isEmpty() || time > laps.get(laps.size() - 1))) laps.add(time);
  }

  void finish(long now, long tick) {
    long spent = elapsed(tick);
    if (!rest() && spent > 0) {
      long duration = watch() ? spent : Math.min(target(), spent);
      history.add(0, new Log(now - (spent - duration), duration, label, watch(), laps));
      if (history.size() > 500) history.remove(history.size() - 1);
    }
    if (stage == WORK) {
      round++;
      stage = round >= cycle ? LONG : SHORT;
    } else if (rest()) {
      if (stage == LONG) round = 0;
      stage = WORK;
    }
    reset();
  }

  void skip() {
    if (rest()) {
      if (stage == LONG) round = 0;
      stage = WORK;
      reset();
    }
  }

  static ArrayList<Long> numbers(JSONArray a) throws JSONException {
    ArrayList<Long> out = new ArrayList<>();
    for (int i = 0; i < a.length(); i++) out.add(a.getLong(i));
    return out;
  }

  Focus() {}

  Focus(String text) throws JSONException {
    JSONObject o = new JSONObject(text);
    stage = o.getInt("stage");
    round = o.getInt("round");
    cycle = o.getInt("cycle");
    boot = o.getInt("boot");
    for (int i = 0; i < 3; i++) minutes[i] = o.getJSONArray("minutes").getInt(i);
    base = o.getLong("base");
    anchor = o.getLong("anchor");
    wall = o.getLong("wall");
    label = o.getString("label");
    task = o.getString("task");
    laps = numbers(o.getJSONArray("laps"));
    JSONArray logs = o.getJSONArray("log");
    for (int i = 0; i < logs.length(); i++) {
      JSONObject j = logs.getJSONObject(i);
      history.add(
          new Log(
              j.getLong("end"),
              j.getLong("duration"),
              j.getString("title"),
              j.getBoolean("watch"),
              numbers(j.getJSONArray("laps"))));
    }
  }

  String encode() {
    try {
      JSONArray m = new JSONArray(), logs = new JSONArray();
      for (int v : minutes) m.put(v);
      for (Log l : history) logs.put(l.json());
      return new JSONObject()
          .put("stage", stage)
          .put("round", round)
          .put("cycle", cycle)
          .put("boot", boot)
          .put("minutes", m)
          .put("base", base)
          .put("anchor", anchor)
          .put("wall", wall)
          .put("label", label)
          .put("task", task)
          .put("laps", new JSONArray(laps))
          .put("log", logs)
          .toString();
    } catch (Exception e) {
      throw new IllegalStateException(e);
    }
  }
}
