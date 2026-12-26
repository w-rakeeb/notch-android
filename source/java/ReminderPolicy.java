// SPDX-License-Identifier: GPL-3.0-only
package com.wrakeeb.notch;

final class ReminderPolicy {
  static final int PRECISE = 0, AUTOMATIC = 1, STANDARD = 2;
  static final String[] LABELS = {"Precise", "Automatic", "Standard"};

  static int mode(int value) {
    return value >= 0 && value < LABELS.length ? value : PRECISE;
  }

  static boolean alarmClock(int mode, boolean calendar) {
    return mode == PRECISE || (mode == AUTOMATIC && !calendar);
  }

  static boolean pending(Book.Task t, long lastFired) {
    return t.due > 0 && !t.done && !t.gone && t.due != lastFired;
  }

  static long earlier(long chosen, long candidate) {
    return candidate > 0 && (chosen == 0 || candidate < chosen) ? candidate : chosen;
  }
}
