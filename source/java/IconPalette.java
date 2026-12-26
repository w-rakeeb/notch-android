// SPDX-License-Identifier: GPL-3.0-only
package com.wrakeeb.notch;

// Project indices live in backups and shared projects. Keep the order stable.
// A surface accent belongs to the user. The glyph and label identify the action.
final class IconPalette {
  final int inbox, idea, note, done, reminder, warning, selected;
  final int[] folders, accents;
  final int bg, surface, lift, ink, sub, edge, on;

  IconPalette(boolean dark) {
    this(dark, true, false);
  }

  IconPalette(boolean dark, boolean solid, boolean graphite) {
    if (dark) {
      bg = graphite ? 0xff0c0c0d : solid ? 0xff0e1014 : 0xff111319;
      surface = graphite ? 0xff1a1a1c : solid ? 0xff1a1e25 : 0xff1e222a;
      lift = graphite ? 0xff29292c : 0xff292e38;
      edge = graphite ? 0xff343436 : 0xff363c47;
      ink = 0xfffafafa;
      sub = graphite ? 0xffbcbcc1 : 0xffb7bfce;
      on = 0xff15161a;
      inbox = 0xff76aaff;
      selected = 0xff8cb7ff;
      idea = 0xffffce63;
      note = 0xffbda1ff;
      done = 0xff52d3a4;
      reminder = 0xffffa66d;
      warning = 0xffff838c;
      folders = new int[] {0xffff9b70, 0xff53d2b1, 0xff65c4fb, 0xffb6a0ff, 0xffff86a8, 0xffffc85b};
      accents =
          new int[] {
            0xffffac80, 0xff79e0be, 0xff96cfff, 0xffc3a7ff, 0xffffa1b8, 0xffffd576, 0xffeeeeef
          };
    } else {
      bg = graphite ? 0xfff2f2f3 : solid ? 0xfff2f4f8 : 0xfff8f7f4;
      surface = 0xffffffff;
      lift = graphite ? 0xffececee : 0xffe9edf3;
      edge = graphite ? 0xffdedee1 : 0xffdfe4ed;
      ink = 0xff17191f;
      sub = graphite ? 0xff55555e : 0xff535d6e;
      on = 0xffffffff;
      inbox = 0xff245bd0;
      selected = 0xff1c50be;
      idea = 0xff855300;
      note = 0xff6940bb;
      done = 0xff067154;
      reminder = 0xffa5460b;
      warning = 0xffb22640;
      folders = new int[] {0xffaa410f, 0xff006f59, 0xff08649d, 0xff673db6, 0xffb02659, 0xff875400};
      accents =
          new int[] {
            0xffa53d11, 0xff006a52, 0xff1c589a, 0xff653eb0, 0xffa32b50, 0xff795000, 0xff222327
          };
    }
  }

  static int index(int value, int length) {
    return value >= 0 && value < length ? value : 0;
  }

  int project(boolean isInbox, int choice) {
    return isInbox ? inbox : folders[index(choice, folders.length)];
  }

  int entry(String kind, boolean completed, int projectColor) {
    if (completed) return done;
    if ("Idea".equals(kind)) return idea;
    if ("Note".equals(kind)) return note;
    return projectColor;
  }

  int destination(int tab) {
    switch (tab) {
      case 1:
        return done;
      case 5:
        return note;
      case 2:
        return reminder;
      case 6:
        return folders[4];
      default:
        return selected;
    }
  }
}
