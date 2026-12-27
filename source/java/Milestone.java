// SPDX-License-Identifier: GPL-3.0-only
package com.wrakeeb.notch;

import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;
import org.json.*;

final class Milestone {
  static final String[] TYPES = {"Birthday", "Anniversary", "Event", "Subscription"};
  static final int SUBSCRIPTION = 3;
  static final String[] SCHEDULES = {
    "Once", "Weekly", "Every 2 weeks", "Monthly", "Quarterly", "Every 6 months", "Yearly"
  };
  static final int MONTHLY = 3, YEARLY = 6;
  int period;
  String price = "";
  boolean paused;

  int frequency() {
    return annual ? YEARLY : period;
  }

  void frequency(int value) {
    annual = value == YEARLY;
    period = annual ? 0 : value;
  }

  void type(int k) {
    kind = k;
    unknown = false;
    paused = false;
    frequency(k == SUBSCRIPTION ? MONTHLY : k == 2 ? 0 : YEARLY);
  }

  boolean recurring() {
    return annual || period > 0;
  }

  String schedule() {
    return SCHEDULES[frequency()];
  }

  String id = Book.id(), name = "", group = "", notes = "";
  int kind, minute = 540;
  final TreeSet<Integer> leads = new TreeSet<>();

  void only(int days) {
    leads.clear();
    if (days >= 0) leads.add(days);
  }

  boolean alerts() {
    return !paused && !leads.isEmpty();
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
    period = j.optInt("period", 0);
    price = j.optString("price", "").trim();
    paused = j.optBoolean("paused", false);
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
        || kind >= TYPES.length
        || period < 0
        || period >= YEARLY
        || (period > 0 && (annual || kind < 2))
        || (kind == SUBSCRIPTION && (!recurring() || unknown))
        || price.length() > 32
        || (kind != SUBSCRIPTION && (paused || !price.isEmpty()))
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
        .put("price", price.isEmpty() ? null : price)
        .put("period", period == 0 ? null : Integer.valueOf(period))
        .put("paused", paused ? Boolean.TRUE : null)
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
    // Always advance from the original day. Jan 31 -> Feb 28 -> Mar 31.
    if (period > 0 && today.isAfter(date)) {
      if (period <= 2) {
        long stride = period * 7L;
        long days = ChronoUnit.DAYS.between(date, today);
        return date.plusDays(((days + stride - 1) / stride) * stride);
      }
      int months = period == MONTHLY ? 1 : period == 4 ? 3 : 6;
      long elapsed = ChronoUnit.MONTHS.between(YearMonth.from(date), YearMonth.from(today));
      long base = (elapsed / months) * months;
      LocalDate candidate = date.plusMonths(base);
      return candidate.isBefore(today) ? date.plusMonths(base + months) : candidate;
    }
    if (!annual || (!unknown && date.isAfter(today))) return date;
    MonthDay md = MonthDay.from(date);
    LocalDate d = md.atYear(today.getYear());
    return d.isBefore(today) ? md.atYear(today.getYear() + 1) : d;
  }

  long days(LocalDate today) {
    return ChronoUnit.DAYS.between(today, next(today));
  }

  // Match the birthday observance used by next(), including February 29 in common years.
  // Anchor months to the birth date so a short February does not shift later months.
  Period ageOn(LocalDate today) {
    if (kind != 0 || unknown || today.isBefore(date)) return null;
    int years = today.getYear() - date.getYear();
    if (date.plusYears(years).isAfter(today)) years--;
    LocalDate anniversary = date.plusYears(years);
    int months =
        (int) ChronoUnit.MONTHS.between(YearMonth.from(anniversary), YearMonth.from(today));
    months = Math.min(11, months);
    if (date.plusMonths(years * 12L + months).isAfter(today)) months--;
    int days = (int) ChronoUnit.DAYS.between(date.plusMonths(years * 12L + months), today);
    return Period.of(years, months, days);
  }

  int years(LocalDate on) {
    return unknown ? -1 : on.getYear() - date.getYear();
  }

  // Solve each reminder independently. A long lead can fall before the preceding renewal.
  long nextAlarm(long now, ZoneId zone) {
    if (!alerts()) return 0;
    long after = Math.max(now, fired);
    LocalDate today = Instant.ofEpochMilli(after).atZone(zone).toLocalDate();
    long first = Long.MAX_VALUE;
    for (int lead : leads) {
      LocalDate from = today.plusDays(lead);
      LocalDate target = next(from);
      if (target.isBefore(from)) continue;
      long at = atTime(target.minusDays(lead), zone);
      if (at <= after && recurring()) {
        target = next(from.plusDays(1));
        at = atTime(target.minusDays(lead), zone);
      }
      if (at > after) first = Math.min(first, at);
    }
    return first == Long.MAX_VALUE ? 0 : first;
  }

  private long atTime(LocalDate local, ZoneId zone) {
    return local.atTime(minute / 60, minute % 60).atZone(zone).toInstant().toEpochMilli();
  }

  LocalDate alarmDate(long at, ZoneId zone) {
    LocalDate alert = Instant.ofEpochMilli(at).atZone(zone).toLocalDate();
    for (int lead : leads) {
      LocalDate target = alert.plusDays(lead);
      if (next(target).equals(target)) return target;
    }
    return next(alert);
  }
}
