// SPDX-License-Identifier: GPL-3.0-only
package com.wrakeeb.notch;

// The stored key is independent of presentation order. Folder colors belong to the notebook.
final class IconColors {
  static final String PREF = "iconColors";
  private static final String[] KEYS = {
    "everyday", "vivid", "lagoon", "autumn", "ink", "prism", "original"
  };

  static int index(String key) {
    for (int i = 0; i < KEYS.length; i++) if (KEYS[i].equals(key)) return i;
    return PRISM;
  }

  static String key(int i) {
    return KEYS[i];
  }

  static final String[] TITLES = {
    "Everyday", "Vivid", "Lagoon", "Autumn", "Ink", "Prism", "Original"
  };
  static final String[] NOTES = {
    "Blue navigation, neutral tasks",
    "Color on every tab",
    "Teal controls, cool blues",
    "Copper, honey and plum",
    "Your accent, quiet controls",
    "Two-tone in Solid",
    "Classic Notch colors"
  };
  static final int ORIGINAL = TITLES.length - 1;
  static final int VIVID = 1, INK = 4, PRISM = 5;
  static final int[] ORDER = {PRISM, 0, VIVID, 2, 3, INK, ORIGINAL};

  // Each pair contains light then dark. Column names follow the final role fields below.
  private static final int[][] DATA = {
    {
      0xff2B66DE,
      0xff63758B,
      0xffAE7200,
      0xff7053BD,
      0xff077946,
      0xffC45E08,
      0xffB36900,
      0xffBD2E38,
      0xff5957BF,
      0xffB8347D,
      0xffBF3167,
      0xff2B64C8,
      0xffB5700C,
      0xff3063D1,
      0xff556479
    },
    {
      0xff70A7FF,
      0xff94A3B8,
      0xffFFD04D,
      0xffB598FF,
      0xff4DD58C,
      0xffFFA04B,
      0xffF6B84C,
      0xffFF7881,
      0xffA99BFF,
      0xffFF81BD,
      0xffFF82A3,
      0xff75B4FF,
      0xffF6B95A,
      0xff79AAFF,
      0xffA7B5C7
    },
    {
      0xff005AF7,
      0xff0965F2,
      0xffB27400,
      0xff1669DD,
      0xff007A38,
      0xffB84304,
      0xffDF315F,
      0xffCF1D2C,
      0xff7038EE,
      0xffC11987,
      0xffCD125B,
      0xff0067CF,
      0xff9C5900,
      0xff075DF3,
      0xff435B7C
    },
    {
      0xff499CFF,
      0xff4A9EFF,
      0xffFFDB29,
      0xff53C8FF,
      0xff34E17F,
      0xffFF9026,
      0xffFF7297,
      0xffFF636F,
      0xffB189FF,
      0xffFF66C5,
      0xffFF6098,
      0xff50B1FF,
      0xffFFB51C,
      0xff579EFF,
      0xff9BB2D5
    },
    {
      0xff037A86,
      0xff51828F,
      0xffA87916,
      0xff326CA1,
      0xff00785D,
      0xffC26821,
      0xff197889,
      0xffB93646,
      0xff16738C,
      0xffA94375,
      0xffAE4563,
      0xff336B96,
      0xff387E8C,
      0xff026D75,
      0xff4A6D77
    },
    {
      0xff48D2D0,
      0xff7DA9B9,
      0xffF3CD78,
      0xff8FC7FA,
      0xff61D7A8,
      0xffFFA66C,
      0xff6FD4D0,
      0xffFF7F88,
      0xff6FCDD9,
      0xffDFA3CD,
      0xffF99BAE,
      0xff84BCED,
      0xff73BAC3,
      0xff5AD4CD,
      0xffA0B9C4
    },
    {
      0xffAE5326,
      0xff906E58,
      0xffB27601,
      0xff8C4C94,
      0xff357542,
      0xffCC5218,
      0xffAD495C,
      0xffBA2636,
      0xff8B5186,
      0xffAD3967,
      0xffB73F4A,
      0xff9D512B,
      0xffB97011,
      0xff9D4619,
      0xff745F57
    },
    {
      0xffFF9962,
      0xffB7A298,
      0xffF9C650,
      0xffD9A4E4,
      0xff96CF82,
      0xffFF894A,
      0xffF39898,
      0xffFF717B,
      0xffD5A1D3,
      0xffF491B5,
      0xffF99891,
      0xffEEB183,
      0xffEDB052,
      0xffFFA773,
      0xffC7B5AC
    },
    {
      0xff353B46,
      0xff737780,
      0xff484F5C,
      0xff4F5560,
      0xff08774D,
      0xffB85C0B,
      0xff404650,
      0xffB42641,
      0xff3C4350,
      0xff545765,
      0xff505362,
      0xff434A55,
      0xff505463,
      0xff333841,
      0xff535862
    },
    {
      0xffDFE0E5,
      0xff90929E,
      0xffE3E3E8,
      0xffC4C6CD,
      0xff62CF95,
      0xffF9B361,
      0xffDFE1E9,
      0xffFF7F89,
      0xffDBDCE3,
      0xffD0D1D9,
      0xffE0E1E7,
      0xffD2D5DC,
      0xffCACBD3,
      0xffE1E2E7,
      0xffBABDC6
    },
    {
      0xff2259CE,
      0xff627389,
      0xffAF6D00,
      0xff6150C0,
      0xff097947,
      0xffC75B13,
      0xffD83B57,
      0xffB52E44,
      0xff2354BB,
      0xffB33A81,
      0xffBA345B,
      0xff275DC1,
      0xffB26F0C,
      0xff2C61CB,
      0xff4E6078
    },
    {
      0xff74ACFF,
      0xff90A6C8,
      0xffFFD03B,
      0xffAF9DFF,
      0xff45D899,
      0xffFF9740,
      0xffFF8398,
      0xffFE7C80,
      0xff75A3FF,
      0xffFF84BC,
      0xffFF8FAD,
      0xff86B1FF,
      0xffF8B75B,
      0xff85AFFF,
      0xffAAB9CC
    }
  };
  final int inbox,
      open,
      idea,
      note,
      done,
      reminder,
      pin,
      danger,
      focus,
      birthday,
      anniversary,
      event,
      project,
      action,
      tool;
  final int pack;
  final IconPalette base;
  final boolean original;

  IconColors(IconPalette base, boolean dark, int accent, int which) {
    this.base = base;
    this.pack = which >= 0 && which < TITLES.length ? which : PRISM;
    original = pack == ORIGINAL;
    int[] c =
        original
            ? new int[] {
              base.inbox,
              base.inbox,
              base.idea,
              base.note,
              base.done,
              base.reminder,
              base.idea,
              base.warning,
              base.selected,
              base.folders[4],
              base.note,
              base.selected,
              base.done,
              base.selected,
              base.sub
            }
            : DATA[pack * 2 + (dark ? 1 : 0)];
    inbox = pack == INK ? accent : c[0];
    open = c[1];
    idea = c[2];
    note = c[3];
    done = c[4];
    reminder = c[5];
    pin = c[6];
    danger = c[7];
    focus = c[8];
    birthday = c[9];
    anniversary = c[10];
    event = c[11];
    project = c[12];
    action = pack == INK ? accent : c[13];
    tool = c[14];
  }

  int task(String kind, boolean completed, int projectColor) {
    if (original) return base.entry(kind, completed, projectColor);
    if (completed) return done;
    if ("Idea".equals(kind)) return idea;
    if ("Note".equals(kind)) return note;
    return open;
  }

  int capture(String kind) {
    return "Task".equals(kind) ? inbox : task(kind, false, inbox);
  }

  int tab(int k) {
    if (original) return base.destination(k);
    if (pack != VIVID) return action;
    switch (k) {
      case 1:
        return project;
      case 2:
        return reminder;
      case 5:
        return focus;
      case 6:
        return birthday;
      default:
        return inbox;
    }
  }

  int tabIcon(int k, boolean active) {
    return active || pack == VIVID ? tab(k) : base.sub;
  }

  int glyph(int id) {
    if (id == R.drawable.i_calendar_days || id == R.drawable.i_calendar_check_2) return event;
    if (id == R.drawable.cake) return birthday;
    if (id == R.drawable.heart) return anniversary;
    if (id == R.drawable.i_folder
        || id == R.drawable.i_folder_plus
        || id == R.drawable.i_layers_3
        || id == R.drawable.i_archive) return project;
    if (id == R.drawable.i_lightbulb || id == R.drawable.i_star || id == R.drawable.i_sun)
      return idea;
    if (id == R.drawable.i_pin || id == R.drawable.i_pin_off) return pin;
    if (id == R.drawable.i_timer || id == R.drawable.i_clock_3) return focus;
    if (id == R.drawable.i_bell || id == R.drawable.i_bell_ring) return reminder;
    if (id == R.drawable.i_file_text || id == R.drawable.i_moon || id == R.drawable.i_book_open)
      return note;
    if (id == R.drawable.i_circle_check
        || id == R.drawable.i_check_check
        || id == R.drawable.i_cloud_check
        || id == R.drawable.i_check) return done;
    if (id == R.drawable.i_circle) return open;
    if (id == R.drawable.i_trash_2) return danger;
    if (id == R.drawable.i_inbox
        || id == R.drawable.i_list_checks
        || id == R.drawable.i_check_square_2) return inbox;
    if (id == R.drawable.i_link
        || id == R.drawable.i_users
        || id == R.drawable.i_share_2
        || id == R.drawable.i_cloud
        || id == R.drawable.i_download
        || id == R.drawable.i_upload
        || id == R.drawable.i_refresh_cw
        || id == R.drawable.i_send_horizontal) return action;
    return tool;
  }
}
