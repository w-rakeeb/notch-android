// SPDX-License-Identifier: GPL-3.0-only
package com.wrakeeb.notch;

import android.content.res.ColorStateList;
import android.graphics.*;
import android.view.*;
import android.widget.*;

final class AppearanceUI {
  final MainActivity a;
  static final String[] THEMES = {"Dark", "Light", "Follow system"},
      FONTS = {"Geist", "Inter", "Cal Sans", "System"};

  static Typeface face(MainActivity a, int i) {
    if (i == 3) return Typeface.DEFAULT;
    return a.getResources().getFont(new int[] {R.font.geist, R.font.inter, R.font.cal_sans}[i]);
  }

  AppearanceUI(MainActivity a) {
    this.a = a;
  }

  void option(
      LinearLayout parent, int icon, int color, String title, String current, Runnable run) {
    if (parent.getChildCount() > 0) a.line(parent);
    LinearLayout r = a.box(true);
    a.touch(r, 0, 12, run);
    a.pad(r, 2, 9);
    r.setMinimumHeight(a.d(a.solid ? 52 : 56));
    parent.addView(r, a.lp(-1, -2));
    ImageView symbol = new ImageView(a);
    symbol.setImageDrawable(a.icon(icon, color, 21));
    r.addView(symbol, a.lp(a.d(22), a.d(22)));
    a.gap(r, 12);
    TextView value = a.txt(current, 14, a.sub, false), label = a.txt(title, 16, a.ink, true);
    if (a.getResources().getConfiguration().fontScale > 1.24f
        || a.getResources().getConfiguration().screenWidthDp < 345) {
      LinearLayout group = a.box(false);
      group.addView(label);
      a.gap(group, 3);
      group.addView(value);
      r.addView(group, a.wt());
    } else {
      r.addView(label, a.wt());
      a.gap(r, 6);
      r.addView(value);
    }
    a.gap(r, 6);
    ImageView chevron = new ImageView(a);
    chevron.setImageDrawable(a.icon(R.drawable.i_chevron_right, a.sub, 16));
    r.addView(chevron, a.lp(a.d(17), a.d(17)));
  }

  void show() {
    LinearLayout c = a.card(a.page);
    option(
        c,
        R.drawable.i_layers_3,
        a.tones.inbox,
        "Interface",
        a.solid ? "Solid" : "Classic",
        a::appearance);
    option(
        c,
        a.dark ? R.drawable.i_moon : R.drawable.i_sun,
        a.dark ? a.tones.note : a.tones.idea,
        "Theme",
        THEMES[a.theme],
        () -> a.pick("theme", "Theme", THEMES, a.theme));
    option(c, R.drawable.i_palette, a.accent, "Accent", a.accents[a.hue], a::accentSheet);
    LinearLayout strip = a.box(true);
    HorizontalScrollView rail = new HorizontalScrollView(a);
    rail.setFillViewport(true);
    rail.setHorizontalScrollBarEnabled(false);
    rail.addView(strip);
    c.addView(rail, a.lp(-1, -2));
    for (int i = 0; i < a.accents.length; i++) {
      int k = i;
      boolean selected = k == a.hue;
      FrameLayout cell = new FrameLayout(a);
      cell.setContentDescription(a.accents[i]);
      cell.setSelected(selected);
      ImageView dot = new ImageView(a);
      dot.setBackground(a.shape(a.tones.accents[i], 14));
      dot.setScaleType(ImageView.ScaleType.CENTER);
      if (selected) dot.setImageDrawable(a.icon(R.drawable.i_check, a.on, 19));
      int size = a.d(selected ? 34 : 28);
      cell.addView(dot, new FrameLayout.LayoutParams(size, size, Gravity.CENTER));
      strip.addView(cell, new LinearLayout.LayoutParams(a.d(44), a.d(48), 1));
      if (selected)
        cell.post(() -> rail.scrollTo(Math.max(0, cell.getRight() - rail.getWidth()), 0));
      a.touch(
          cell,
          0,
          12,
          () -> {
            if (selected) return;
            a.pref.edit().putInt("accent", k).apply();
            a.palette();
            a.render(false);
          });
    }
    a.gap(c, 6);
    option(
        c,
        R.drawable.i_layout_grid,
        a.tones.reminder,
        "App icon",
        a.iconNames[a.currentIcon()],
        a::pickIcon);
    option(c, R.drawable.i_type, a.tones.done, "Typeface", FONTS[a.font], this::fonts);
  }

  void fonts() {
    LinearLayout l = a.panel("Typeface");
    for (int i = 0; i < FONTS.length; i++) {
      int k = i;
      boolean selected = i == a.font;
      Typeface face = face(a, i);
      LinearLayout row = a.box(true);
      a.pad(row, 10, 12);
      l.addView(row);
      LinearLayout content = a.box(false);
      row.addView(content, a.wt());
      TextView name = a.txt(FONTS[k], 19, a.ink, true);
      name.setTypeface(Typeface.create(face, Typeface.BOLD));
      content.addView(name);
      a.gap(content, 5);
      TextView sample = a.txt("Review sketches · 9:30 AM", 15, a.sub, false);
      sample.setTypeface(face);
      content.addView(sample);
      ImageView check = new ImageView(a);
      check.setImageDrawable(
          a.icon(
              selected ? R.drawable.i_circle_check : R.drawable.i_circle,
              selected ? a.accent : a.sub,
              21));
      row.addView(check, a.lp(a.d(23), a.d(23)));
      row.setSelected(selected);
      a.touch(
          row,
          selected ? a.lift : 0,
          12,
          () -> {
            a.pref.edit().putInt("font", k).apply();
            a.close();
            a.palette();
            a.render(false);
          });
    }
    a.show();
  }

  void toggle(LinearLayout c, String key, String label, String desc, boolean fallback) {
    boolean current = a.pref.getBoolean(key, fallback);
    if (c.getChildCount() > 0) a.line(c);
    LinearLayout r = a.box(true);
    a.pad(r, 2, 10);
    c.addView(r, a.lp(-1, -2));
    r.setMinimumHeight(a.d(54));
    int icon =
        key.equals("dueSort")
            ? R.drawable.i_list_filter
            : key.equals("background") ? R.drawable.i_cloud : R.drawable.i_refresh_cw;
    ImageView symbol = new ImageView(a);
    symbol.setImageDrawable(a.icon(icon, key.equals("dueSort") ? a.tones.note : a.tones.inbox, 21));
    r.addView(symbol, a.lp(a.d(22), a.d(22)));
    a.gap(r, 12);
    LinearLayout texts = a.box(false);
    r.addView(texts, a.wt());
    texts.addView(a.txt(label, 16, a.ink, true));
    a.gap(texts, 3);
    TextView subtitle = a.txt(desc, 13, a.sub, false);
    texts.addView(subtitle);
    a.gap(r, 8);
    Switch sw = new Switch(a);
    sw.setShowText(false);
    sw.setChecked(current);
    int[][] states = {{android.R.attr.state_checked}, {}};
    sw.setTrackTintList(
        new ColorStateList(
            states, new int[] {a.mix(a.surface, a.accent, .5f), a.mix(a.surface, a.sub, .42f)}));
    sw.setThumbTintList(
        new ColorStateList(states, new int[] {a.accent, a.dark ? 0xffd6d9df : 0xffffffff}));
    sw.setContentDescription(label);
    sw.setMinHeight(a.d(46));
    r.addView(sw);
    a.touch(r, 0, 12, sw::toggle);
    sw.setOnCheckedChangeListener(
        (button, enabled) -> {
          a.pref.edit().putBoolean(key, enabled).apply();
          if (key.equals("autosync")) a.queue();
          if (key.equals("background")) {
            BackgroundSync.schedule(a, enabled);
            subtitle.setText(enabled ? "Checks about every 15 min" : "Sync only while using Notch");
          }
        });
  }
}
