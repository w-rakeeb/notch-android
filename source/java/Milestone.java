// SPDX-License-Identifier: GPL-3.0-only
package com.wrakeeb.notch;

import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;
import org.json.*;

final class Milestone {
  static final String[] TYPES = {"Birthday", "Anniversary", "Event"};
  String id = Book.id(), name = "", group = "", notes = "";
  int kind, minute = 540;
  final TreeSet<Integer> leads = new TreeSet<>();

  void only(int days) {
    leads.clear();
    if (days >= 0) leads.add(days);
  }

  boolean alerts() {
    return !leads.isEmpty();
  }

  boolean annual = true, unknown;
  LocalDate date = LocalDate.now();
  long fired, pending;

  Milestone() {
    only(0);
  }

  Milestone(JSONObject j) throws JSONException {
    id = UUID.fromString(j.getString("id")).toString();
    name = j.getString("name");
    group = j.optString("group", "");
    notes = j.optString("notes", "");
    kind = j.getInt("kind");
    minute = j.getInt("minute");
    int lead = j.getInt("lead");
    if (j.has("leads")) {
      JSONArray values = j.getJSONArray("leads");
      if (values.length() > 366) throw new JSONException("Invalid reminder count");
      for (int i = 0; i < values.length(); i++) {
        int days = values.getInt(i);
        if (days < 0 || days > 365) throw new JSONException("Invalid reminder");
        leads.add(days);
      }
    } else only(lead);
    annual = j.getBoolean("annual");
    unknown = j.optBoolean("unknown", false);
    date = LocalDate.parse(j.getString("date"));
    fired = j.optLong("fired", 0);
    pending = j.optLong("pending", 0);
    if (kind < 0
        || kind > 2
        || minute < 0
        || minute >= 1440
        || lead < -1
        || lead > 365
        || name.trim().isEmpty()
        || name.length() > 120
        || group.length() > 40
        || notes.length() > 4000
        || date.getYear() < 1
        || date.getYear() > 9999
        || (unknown && !annual)) throw new JSONException("Invalid date");
  }

  JSONObject json() throws JSONException {
    return new JSONObject()
        .put("id", id)
        .put("name", name)
        .put("group", group)
        .put("notes", notes)
        .put("kind", kind)
        .put("date", date.toString())
        .put("annual", annual)
        .put("unknown", unknown)
        .put("lead", alerts() ? leads.first() : -1)
        .put("leads", new JSONArray(leads))
        .put("minute", minute)
        .put("fired", fired)
        .put("pending", pending);
  }

  Milestone copy() {
    try {
      return new Milestone(json());
    } catch (Exception e) {
      throw new IllegalStateException(e);
    }
  }

  LocalDate next(LocalDate today) {
    if (!annual || (!unknown && date.isAfter(today))) return date;
    MonthDay md = MonthDay.from(date);
    LocalDate d = md.atYear(today.getYear());
    return d.isBefore(today) ? md.atYear(today.getYear() + 1) : d;
  }

  long days(LocalDate today) {
    return ChronoUnit.DAYS.between(today, next(today));
  }

  int years(LocalDate on) {
    return unknown ? -1 : on.getYear() - date.getYear();
  }

  // Include the following year because its early warnings can fall in December.
  // The stored primary "lead" keeps older backups and clients usable.
  long nextAlarm(long now, ZoneId zone) {
    if (!alerts()) return 0;
    long after = Math.max(now, fired);
    LocalDate day = Instant.ofEpochMilli(after).atZone(zone).toLocalDate();
    LocalDate occurrence = next(day);
    long first = Long.MAX_VALUE;
    for (int n = 0; n < (annual ? 3 : 1); n++) {
      for (int days : leads.descendingSet()) {
        long at =
            occurrence
                .minusDays(days)
                .atTime(minute / 60, minute % 60)
                .atZone(zone)
                .toInstant()
                .toEpochMilli();
        if (at > after) {
          first = Math.min(first, at);
          break;
        }
      }
      if (first != Long.MAX_VALUE && leads.last() < 365) break;
      occurrence = MonthDay.from(date).atYear(occurrence.getYear() + 1);
    }
    return first == Long.MAX_VALUE ? 0 : first;
  }

  LocalDate alarmDate(long at, ZoneId zone) {
    LocalDate alert = Instant.ofEpochMilli(at).atZone(zone).toLocalDate();
    LocalDate occurrence = next(alert);
    for (int offset : leads) {
      LocalDate target = alert.plusDays(offset);
      if (target.equals(occurrence)
          || annual && target.equals(MonthDay.from(date).atYear(occurrence.getYear() + 1)))
        return target;
    }
    return occurrence;
  }
}
