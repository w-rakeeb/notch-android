// SPDX-License-Identifier: GPL-3.0-only
package com.wrakeeb.notch;

final class PrismIcons {
  static int resolve(int id, int color, IconColors c, boolean dark) {
    if (c == null || c.pack != IconColors.PRISM) return 0;
    if (id == R.drawable.i_inbox && color == c.inbox)
      return dark ? R.drawable.pr_dark_inbox : R.drawable.pr_light_inbox;
    if (id == R.drawable.i_file_text && color == c.note)
      return dark ? R.drawable.pr_dark_file_text : R.drawable.pr_light_file_text;
    if (id == R.drawable.i_lightbulb && color == c.idea)
      return dark ? R.drawable.pr_dark_lightbulb : R.drawable.pr_light_lightbulb;
    if (id == R.drawable.i_pin && color == c.pin)
      return dark ? R.drawable.pr_dark_pin : R.drawable.pr_light_pin;
    if (id == R.drawable.i_bell && color == c.reminder)
      return dark ? R.drawable.pr_dark_bell : R.drawable.pr_light_bell;
    if (id == R.drawable.i_calendar_days && color == c.event)
      return dark ? R.drawable.pr_dark_calendar_days : R.drawable.pr_light_calendar_days;
    if (id == R.drawable.i_timer && color == c.focus)
      return dark ? R.drawable.pr_dark_timer : R.drawable.pr_light_timer;
    if (id == R.drawable.i_folder_plus && color == c.project)
      return dark ? R.drawable.pr_dark_folder_plus : R.drawable.pr_light_folder_plus;
    if (id == R.drawable.i_layers_3 && color == c.action)
      return dark ? R.drawable.pr_dark_layers_3 : R.drawable.pr_light_layers_3;
    return 0;
  }
}
