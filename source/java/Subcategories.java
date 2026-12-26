// SPDX-License-Identifier: GPL-3.0-only
package com.wrakeeb.notch;

import static com.wrakeeb.notch.Book.*;

import android.app.AlertDialog;
import android.view.*;
import android.widget.*;
import java.util.*;
import java.util.function.Consumer;

final class Subcategories {
  final MainActivity a;
  // null selects the whole folder. An empty string selects unassigned entries.
  String selected;

  Subcategories(MainActivity a) {
    this.a = a;
  }

  String current() {
    return a.folder() && selected != null ? selected : "";
  }

  boolean visible(Task t) {
    return !a.folder() || selected == null || selected.equalsIgnoreCase(t.category);
  }

  void strip(Project p) {
    SortedSet<String> names = p.categories();
    if (selected != null && !selected.isEmpty() && !names.contains(selected)) selected = null;
    LinearLayout row = a.box(true);
    a.page.addView(row, a.lp(-1, -2));
    if (names.isEmpty()) {
      selected = null;
      TextView add = a.txt("New subcategory", 14, a.inks.action, true);
      add.setGravity(Gravity.CENTER_VERTICAL);
      add.setMinHeight(a.d(44));
      a.glyph(add, R.drawable.i_tag, a.inks.action, 17);
      a.touch(add, 0, 10, () -> create(p));
      row.addView(add, a.wt());
    } else {
      HorizontalScrollView scroll = new HorizontalScrollView(a);
      scroll.setHorizontalScrollBarEnabled(false);
      row.addView(scroll, a.wt());
      LinearLayout items = a.box(true);
      scroll.addView(items);
      filter(items, scroll, "All", null);
      filter(items, scroll, "Unassigned", "");
      for (String name : names) filter(items, scroll, name, name);
      row.addView(a.tool(R.drawable.i_tag, "Manage subcategories", a.inks.action, () -> manage(p)));
    }
    a.gap(a.page, 4);
  }

  void filter(LinearLayout items, HorizontalScrollView scroll, String text, String value) {
    boolean chosen = Objects.equals(selected, value);
    if (items.getChildCount() > 0) a.gap(items, 5);
    TextView chip =
        a.pill(
            text,
            0,
            chosen,
            () -> {
              selected = value;
              a.filter = 0;
              a.render(false);
              a.scroll.scrollTo(0, 0);
              a.reveal(a.list);
            });
    chip.setSelected(chosen);
    chip.setMinHeight(a.d(42));
    chip.setMaxWidth(a.d(206));
    a.limit(chip, 2);
    items.addView(chip);
    if (chosen)
      chip.post(() -> scroll.scrollTo(Math.max(0, chip.getRight() - scroll.getWidth()), 0));
  }

  // A separate dialog keeps an open entry editor and all unsaved text intact.
  void prompt(Project p, String old, Consumer<String> action) {
    boolean creating = old.isEmpty();
    EditText input = a.field("Subcategory name", old, 40, false);
    FrameLayout host = new FrameLayout(a);
    a.pad(host, 22, 8);
    host.addView(input);
    AlertDialog dialog =
        new AlertDialog.Builder(a, a.dialogTheme())
            .setTitle(creating ? "New subcategory" : "Rename subcategory")
            .setView(host)
            .setNegativeButton("Cancel", null)
            .setPositiveButton(creating ? "Create" : "Save", null)
            .create();
    dialog.show();
    dialog
        .getButton(AlertDialog.BUTTON_POSITIVE)
        .setOnClickListener(
            v -> {
              String value = a.val(input);
              if (value.isEmpty() || value.contains("\n") || value.contains("\r")) {
                input.setError("Enter a name");
                return;
              }
              if (!value.equalsIgnoreCase(old) && p.categories().contains(value)) {
                input.setError("Name already in use");
                return;
              }
              dialog.dismiss();
              if (!old.equals(value)) action.accept(value);
            });
    a.focus(input);
  }

  void assign(Project p, Task task, Runnable redraw) {
    ArrayList<String> entries = new ArrayList<>(p.categories());
    if (!task.category.isEmpty() && !p.categories().contains(task.category))
      entries.add(task.category);
    entries.add(0, "Unassigned");
    entries.add("New subcategory");
    int[] icons = new int[entries.size()];
    Arrays.fill(icons, R.drawable.i_tag);
    icons[0] = R.drawable.i_x;
    icons[icons.length - 1] = R.drawable.i_plus;
    for (int i = 0; i < entries.size() - 1; i++)
      if (task.category.equalsIgnoreCase(i == 0 ? "" : entries.get(i)))
        icons[i] = R.drawable.i_circle_check;
    a.picker(
        "Subcategory",
        entries.toArray(new String[0]),
        icons,
        i -> {
          if (i == entries.size() - 1)
            prompt(
                p,
                "",
                name -> {
                  task.category = name;
                  redraw.run();
                });
          else {
            task.category = i == 0 ? "" : entries.get(i);
            redraw.run();
          }
        });
  }

  void create(Project p) {
    prompt(p, "", value -> change(p, "", value));
  }

  void change(Project p, String old, String value) {
    if (!p.changeCategory(old, value)) {
      a.say("Check the subcategory name");
      return;
    }
    a.commit();
    a.close();
    if (a.folder() && a.selected() == p) {
      selected = value.isEmpty() ? null : value;
      a.filter = 0;
    }
    a.render(false);
  }

  void manage(Project p) {
    LinearLayout sheet = a.panel("Subcategories");
    a.row(sheet, R.drawable.i_plus, "New subcategory", null, () -> create(p));
    Map<String, Integer> counts = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
    for (Task t : p.entries.values()) if (!t.gone) counts.merge(t.category, 1, Integer::sum);
    for (String label : p.categories()) {
      int count = counts.getOrDefault(label, 0);
      a.row(
          sheet,
          R.drawable.i_tag,
          label,
          count + (count == 1 ? " entry" : " entries"),
          () -> {
            LinearLayout actions = a.panel("Subcategory");
            a.note(actions, label);
            a.row(
                actions,
                R.drawable.i_folder,
                "View entries",
                null,
                () -> {
                  a.close();
                  a.open(p);
                  selected = label;
                  a.render(false);
                });
            a.row(
                actions,
                R.drawable.i_pencil,
                "Rename",
                null,
                () -> prompt(p, label, name -> change(p, label, name)));
            a.row(
                actions,
                R.drawable.i_trash_2,
                "Remove subcategory",
                "Keep every entry",
                () ->
                    a.confirm(
                        "Remove subcategory?",
                        "Entries in “" + label + "” will stay in " + p.name + " as unassigned.",
                        "Remove",
                        () -> change(p, label, "")));
            a.show();
          });
    }
    a.show();
  }
}
