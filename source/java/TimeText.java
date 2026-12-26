// SPDX-License-Identifier: GPL-3.0-only
package com.wrakeeb.notch;

import java.time.*;
import java.time.format.*;

final class TimeText {
  static String date(LocalDate d) {
    return d.format(DateTimeFormatter.ofPattern("MMM d, yyyy"));
  }

  static String two(long n) {
    return n < 10 ? "0" + n : Long.toString(n);
  }

  static String clock(long ms, boolean roundUp) {
    long seconds = Math.max(0, ms + (roundUp ? 999 : 0)) / 1000;
    return (seconds >= 3600 ? seconds / 3600 + ":" : "")
        + two(seconds / 60 % 60)
        + ":"
        + two(seconds % 60);
  }

  static String split(long ms) {
    return clock(ms, false) + "." + two((ms % 1000) / 10);
  }

  static String duration(long ms) {
    return ms < 60000
        ? (ms / 1000) + "s"
        : ms < 3600000 ? (ms / 60000) + " min" : (ms / 3600000) + "h " + (ms / 60000 % 60) + "m";
  }
}
