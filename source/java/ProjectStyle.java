// SPDX-License-Identifier: GPL-3.0-only
package com.wrakeeb.notch;

import static com.wrakeeb.notch.Book.Project;

import android.graphics.Color;
import android.view.Gravity;
import android.widget.*;

// Resource numbers can change in every build. Only stable keys belong in a notebook.
final class ProjectStyle {
  private static final String[] KEYS = {
    "folder", "tasks", "book", "star", "idea",
    "calendar", "timer", "people", "laptop", "heart",
    "tag", "pin", "bolt", "archive", "inbox"
  };
  private static final String[] NAMES = {
    "Folder", "Checklist", "Book", "Star", "Idea",
    "Calendar", "Timer", "People", "Laptop", "Heart",
    "Tag", "Pin", "Lightning", "Archive", "Inbox"
  };
  private static final int[] ICONS = {
    R.drawable.i_folder, R.drawable.i_list_checks, R.drawable.i_book_open, R.drawable.i_star,
        R.drawable.i_lightbulb,
    R.drawable.i_calendar_days, R.drawable.i_timer, R.drawable.i_users, R.drawable.i_laptop,
        R.drawable.heart,
    R.drawable.i_tag, R.drawable.i_pin, R.drawable.i_zap, R.drawable.i_archive, R.drawable.i_inbox
  };

  static int index(Project p, boolean inbox) {
    if (p != null) for (int i = 0; i < KEYS.length; i++) if (KEYS[i].equals(p.symbol)) return i;
    return inbox ? ICONS.length - 1 : 0;
  }

  static int icon(Project p, boolean inbox) {
    return ICONS[index(p, inbox)];
  }

  private final MainActivity a;
  private final Project project;
  private int symbol, tint;
  private final ImageView[] glyphs = new ImageView[ICONS.length];
  private final ImageView[] swatches = new ImageView[7];
  private final ImageView preview;
  private final TextView colorLabel;

  ProjectStyle(MainActivity a, Project p) {
    this.a = a;
    project = p;
    symbol = index(p, p == a.book.inbox());
    tint = p != null && p.customColor ? p.color + 1 : 0;
    preview = new ImageView(a);
    preview.setScaleType(ImageView.ScaleType.CENTER);
    colorLabel = a.txt("", 13, a.sub, true);
  }

  int color(int choice) {
    return choice == 0 ? a.inks.tabIcon(1, false) : a.tones.folders[choice - 1];
  }

  void paint() {
    int ink = color(tint);
    preview.setImageDrawable(a.icon(ICONS[symbol], ink, 26));
    preview.setBackground(a.shape(a.mix(a.surface, ink, a.dark ? .14f : .09f), 14));
    for (int i = 0; i < glyphs.length; i++) {
      boolean selected = i == symbol;
      ImageView option = glyphs[i];
      option.setSelected(selected);
      option.setImageDrawable(a.icon(ICONS[i], selected ? ink : a.sub, 22));
      android.graphics.drawable.GradientDrawable background =
          a.shape(selected ? a.mix(a.surface, ink, a.dark ? .13f : .07f) : 0, 12);
      if (selected) background.setStroke(a.d(1.5f), ink);
      option.setBackground(background);
    }
    colorLabel.setText(tint == 0 ? "Default" : a.accents[tint - 1]);
    for (int i = 0; i < swatches.length; i++) {
      ImageView dot = swatches[i];
      ((FrameLayout) dot.getParent()).setSelected(tint == i);
      dot.setImageDrawable(
          tint == i ? a.icon(R.drawable.i_check, a.dark ? 0xff121217 : Color.WHITE, 17) : null);
    }
  }

  void edit() {
    boolean create = project == null;
    boolean rename = create || project != a.book.inbox() && project.code.isEmpty();
    LinearLayout l =
        a.panel(create ? "New project" : rename ? "Edit project" : "Project appearance");
    LinearLayout line = a.box(true);
    l.addView(line);
    line.addView(preview, a.lp(a.d(48), a.d(48)));
    a.gap(line, 10);
    EditText name = a.field("Project name", create ? "" : project.name, 60, false);
    if (rename) line.addView(name, a.wt());
    else line.addView(a.txt(project.name, 17, a.ink, true), a.wt());

    a.heading(l, "Icon");
    LinearLayout grid = a.box(false);
    grid.setBackground(a.shape(a.lift, 15));
    a.pad(grid, 4, 4);
    l.addView(grid);
    LinearLayout row = null;
    for (int i = 0; i < ICONS.length; i++) {
      if (i % 5 == 0) {
        row = a.box(true);
        grid.addView(row);
      }
      final int k = i;
      ImageView glyph = new ImageView(a);
      glyphs[i] = glyph;
      glyph.setScaleType(ImageView.ScaleType.CENTER);
      glyph.setContentDescription(NAMES[i] + " icon");
      glyph.setTooltipText(NAMES[i]);
      glyph.setFocusable(true);
      glyph.setOnClickListener(
          v -> {
            if (k == symbol) return;
            symbol = k;
            paint();
            a.motion.pick(v);
            a.motion.pick(preview);
          });
      row.addView(glyph, new LinearLayout.LayoutParams(0, a.d(48), 1));
    }
    a.gap(l, 16);
    LinearLayout title = a.box(true);
    title.addView(a.txt("Color", 15, a.ink, true), a.wt());
    title.addView(colorLabel);
    l.addView(title);
    a.gap(l, 4);
    LinearLayout strip = a.box(true);
    l.addView(strip);
    for (int i = 0; i < swatches.length; i++) {
      final int k = i;
      FrameLayout slot = new FrameLayout(a);
      strip.addView(slot, new LinearLayout.LayoutParams(0, a.d(48), 1));
      ImageView dot = new ImageView(a);
      dot.setBackground(a.shape(color(i), 14));
      dot.setScaleType(ImageView.ScaleType.CENTER);
      swatches[i] = dot;
      slot.addView(dot, new FrameLayout.LayoutParams(a.d(28), a.d(28), Gravity.CENTER));
      String label = i == 0 ? "Default" : a.accents[i - 1];
      slot.setContentDescription(label + " color");
      slot.setTooltipText(label);
      a.touch(
          slot,
          0,
          18,
          () -> {
            if (tint == k) return;
            tint = k;
            paint();
            a.motion.pick(dot);
            a.motion.pick(preview);
          });
    }
    paint();
    a.gap(l, 12);
    l.addView(
        a.button(
            create ? "Create project" : "Save",
            R.drawable.i_check,
            true,
            () -> {
              String titleText = a.val(name);
              if (rename && !a.validName(titleText, project)) {
                name.setError(
                    titleText.isEmpty() ? "Enter a project name" : "Choose a unique name");
                return;
              }
              Project dest = create ? new Project(titleText, 0) : project;
              if (!create && a.book.find(dest.id) != dest) {
                a.close();
                a.say("Project changed. Open it again.");
                return;
              }
              if (create) a.book.projects.add(dest);
              if (rename) dest.name = titleText;
              dest.symbol = KEYS[symbol];
              dest.customColor = tint > 0;
              if (dest.customColor) dest.color = tint - 1;
              Alarm.save();
              if (create) a.open(dest);
              else {
                a.close();
                a.render(false);
                a.reveal(a.page);
              }
            }));
    a.show();
  }
}
