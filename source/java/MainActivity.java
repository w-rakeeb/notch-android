// SPDX-License-Identifier: GPL-3.0-only
package com.wrakeeb.notch;

import static com.wrakeeb.notch.Book.*;

import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.content.res.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.*;
import android.os.*;
import android.provider.Settings;
import android.text.*;
import android.view.*;
import android.view.inputmethod.*;
import android.widget.*;
import java.io.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class MainActivity extends Activity {
  final int W = -1, H = -2;
  final Handler main = new Handler(Looper.getMainLooper());
  Book book;
  SharedPreferences pref;
  int bg, surface, lift, ink, sub, edge, accent, on, theme, hue, font;
  boolean dark, visible, solid;
  Typeface normal, bold, display, serif;
  final ReminderUI reminders = new ReminderUI(this);
  PageMotion motion;
  int settingsOriginY;
  FrameLayout root;
  LinearLayout page, list, nav;
  ScrollView scroll;
  Dialog sheet;
  FocusUI focusUI;
  DatesUI datesUI;
  int dateCount;
  int tab, filter, dayFilter = -1, visibleRows = 50;
  String project = "", query = "", draft = "", kind = "Task", status = "";
  Set<String> running = new HashSet<>();
  int[] colors;
  IconPalette tones;
  IconColors inks;
  final Subcategories categories = new Subcategories(this);
  String[] accents = {"Apricot", "Mint", "Sky", "Lilac", "Rose", "Honey", "Graphite"};
  String[] kinds = {"Task", "Idea", "Note"};
  int[] marks = {R.drawable.i_circle_check, R.drawable.i_lightbulb, R.drawable.i_file_text};

  int d(float v) {
    return Math.round(v * getResources().getDisplayMetrics().density);
  }

  void pad(View v, int x, int y) {
    v.setPadding(d(x), d(y), d(x), d(y));
  }

  LinearLayout.LayoutParams lp(int w, int h) {
    return new LinearLayout.LayoutParams(w, h);
  }

  LinearLayout.LayoutParams wt() {
    return new LinearLayout.LayoutParams(0, H, 1);
  }

  LinearLayout box(boolean row) {
    LinearLayout b = new LinearLayout(this);
    b.setOrientation(row ? 0 : 1);
    if (row) b.setGravity(Gravity.CENTER_VERTICAL);
    return b;
  }

  void gap(LinearLayout l, int dp) {
    l.addView(new Space(this), l.getOrientation() == 0 ? lp(d(dp), 1) : lp(1, d(dp)));
  }

  GradientDrawable shape(int color, int radius) {
    GradientDrawable g = new GradientDrawable();
    g.setColor(color);
    g.setCornerRadius(d(solid && radius >= 15 ? 14 : radius));
    return g;
  }

  void touch(View v, int color, int rad, Runnable fn) {
    v.setBackground(
        new RippleDrawable(
            ColorStateList.valueOf(0x30aaaaaa), shape(color, rad), shape(Color.WHITE, rad)));
    v.setOnClickListener(x -> fn.run());
    v.setFocusable(true);
  }

  int mix(int a, int b, float w) {
    return Color.rgb(
        (int) (Color.red(a) * (1 - w) + Color.red(b) * w),
        (int) (Color.green(a) * (1 - w) + Color.green(b) * w),
        (int) (Color.blue(a) * (1 - w) + Color.blue(b) * w));
  }

  TextView txt(String s, float size, int color, boolean heavy) {
    TextView t = new TextView(this);
    t.setText(s);
    t.setTextSize(size);
    if (heavy && font != 2) t.setLetterSpacing(size >= 21 ? -.03f : size >= 15 ? -.012f : 0);
    t.setTextColor(color);
    t.setTypeface(heavy ? bold : normal);
    t.setIncludeFontPadding(false);
    return t;
  }

  TextView title(String s, int size) {
    TextView t = txt(s, size, ink, true);
    t.setTypeface(solid || font != 0 ? bold : display);
    return t;
  }

  boolean roomyText() {
    Configuration config = getResources().getConfiguration();
    return config.fontScale >= 1.24f || config.screenWidthDp < 345;
  }

  // Only shrink bounded, single-line controls. Body text keeps the user's scale.
  void fit(TextView view, int minDp, int maxSp) {
    view.setMaxLines(1);
    view.setHorizontallyScrolling(false);
    int maxPx =
        Math.round(
            android.util.TypedValue.applyDimension(
                android.util.TypedValue.COMPLEX_UNIT_SP,
                maxSp,
                getResources().getDisplayMetrics()));
    view.setAutoSizeTextTypeUniformWithConfiguration(
        d(minDp),
        Math.max(d(minDp) + 1, maxPx),
        Math.max(1, d(.5f)),
        android.util.TypedValue.COMPLEX_UNIT_PX);
  }

  void limit(TextView t, int lines) {
    t.setMaxLines(lines);
    t.setEllipsize(TextUtils.TruncateAt.END);
  }

  Drawable icon(int id, int color, int size) {
    return packIcon(id, color, size, inks);
  }

  Drawable packIcon(int id, int color, int size, IconColors pack) {
    int resource = solid ? PrismIcons.resolve(id, color, pack, dark) : 0;
    Drawable r =
        getDrawable(resource != 0 ? resource : solid ? SolidIcons.resolve(id) : id).mutate();
    if (resource == 0) r.setTint(color);
    r.setBounds(0, 0, d(size), d(size));
    return r;
  }

  void glyph(TextView t, int id, int color, int size) {
    t.setCompoundDrawables(icon(id, color, size), null, null, null);
    t.setCompoundDrawablePadding(d(7));
  }

  TextView tool(int id, String label, int color, Runnable run) {
    TextView v = txt("", 1, color, false);
    v.setContentDescription(label);
    v.setTooltipText(label);
    v.setGravity(Gravity.CENTER);
    v.setMinHeight(d(48));
    v.setMinWidth(d(48));
    if (!inks.original && color == ink) color = inks.tool;
    glyph(v, id, color, 22);
    v.setCompoundDrawablePadding(0);
    pad(v, 11, 10);
    touch(v, 0, 16, run);
    return v;
  }

  TextView button(String text, int ic, boolean primary, Runnable run) {
    TextView b = txt(text, 15, primary ? on : ink, true);
    b.setGravity(Gravity.CENTER);
    b.setMinHeight(d(49));
    pad(b, 15, 12);
    if (ic != 0) glyph(b, ic, primary ? on : accent, 19);
    touch(b, primary ? accent : lift, 16, run);
    return b;
  }

  TextView pill(String s, int ic, boolean active, Runnable run) {
    TextView b = txt(s, 13, active ? on : sub, true);
    if (ic != 0) glyph(b, ic, active ? on : sub, 16);
    b.setMinHeight(d(37));
    b.setGravity(Gravity.CENTER);
    pad(b, 10, 9);
    b.setSelected(active);
    touch(b, active ? accent : lift, 22, run);
    return b;
  }

  void line(LinearLayout l) {
    View v = new View(this);
    v.setBackgroundColor(edge);
    l.addView(v, lp(W, 1));
  }

  LinearLayout card(LinearLayout l) {
    LinearLayout c = box(false);
    c.setBackground(shape(surface, 22));
    pad(c, solid ? 12 : 14, solid ? 3 : 6);
    l.addView(c, lp(W, H));
    return c;
  }

  int folderColor(Project p) {
    return p.customColor ? tones.project(false, p.color) : inks.tabIcon(1, false);
  }

  int folderIcon(Project p) {
    return ProjectStyle.icon(p, p == book.inbox());
  }

  int symbolColor(int id) {
    if (!inks.original) return inks.glyph(id);
    if (id == R.drawable.i_inbox
        || id == R.drawable.i_calendar_days
        || id == R.drawable.i_calendar_check_2
        || id == R.drawable.i_list_checks
        || id == R.drawable.i_layers_3
        || id == R.drawable.i_folder_plus
        || id == R.drawable.i_link
        || id == R.drawable.i_cloud
        || id == R.drawable.i_users
        || id == R.drawable.i_share_2
        || id == R.drawable.i_download
        || id == R.drawable.i_upload
        || id == R.drawable.i_refresh_cw) return tones.inbox;
    if (id == R.drawable.i_lightbulb || id == R.drawable.i_sun || id == R.drawable.i_pin)
      return tones.idea;
    if (id == R.drawable.i_moon || id == R.drawable.i_file_text || id == R.drawable.i_square_pen)
      return tones.note;
    if (id == R.drawable.i_bell || id == R.drawable.i_timer || id == R.drawable.i_clock_3)
      return tones.reminder;
    if (id == R.drawable.i_trash_2) return tones.warning;
    if (id == R.drawable.i_archive
        || id == R.drawable.i_circle_check
        || id == R.drawable.i_check_check
        || id == R.drawable.i_folder) return tones.done;
    if (id == R.drawable.i_layout_grid || id == R.drawable.i_type) return tones.note;
    if (id == R.drawable.i_info || id == R.drawable.i_settings) return sub;
    return accent;
  }

  void row(LinearLayout c, int ic, String name, String hint, Runnable fn) {
    tintedRow(c, ic, symbolColor(ic), name, hint, fn);
  }

  void tintedRow(LinearLayout c, int ic, int tint, String name, String hint, Runnable fn) {
    if (c.getChildCount() > 0) line(c);
    LinearLayout l = box(true);
    pad(l, 2, solid ? 10 : 14);
    l.setMinimumHeight(d(48));
    c.addView(l, lp(W, H));
    ImageView v = new ImageView(this);
    v.setImageDrawable(icon(ic, tint, 22));
    l.addView(v, lp(d(22), d(22)));
    gap(l, 13);
    LinearLayout text = box(false);
    l.addView(text, wt());
    text.addView(txt(name, 16, ink, true));
    if (hint != null && !hint.isEmpty()) {
      gap(text, solid ? 2 : 4);
      text.addView(txt(hint, 13, sub, false));
    }
    if (fn != null) {
      gap(l, 4);
      ImageView end = new ImageView(this);
      end.setImageDrawable(icon(R.drawable.i_chevron_right, sub, 18));
      l.addView(end, lp(d(18), d(18)));
      touch(l, 0, 12, fn);
    }
  }

  void heading(LinearLayout l, String s) {
    gap(l, solid ? 14 : 20);
    l.addView(txt(s, solid ? 14 : 15, accent, true));
    gap(l, solid ? 7 : 10);
  }

  void note(LinearLayout l, String s) {
    TextView t = txt(s, 14, sub, false);
    t.setLineSpacing(d(2), 1);
    pad(t, 1, 9);
    l.addView(t);
  }

  private static final int[][] DIALOG_THEMES = {
    {
      R.style.NotchDark0,
      R.style.NotchDark1,
      R.style.NotchDark2,
      R.style.NotchDark3,
      R.style.NotchDark4,
      R.style.NotchDark5,
      R.style.NotchDark6
    },
    {
      R.style.NotchLight0,
      R.style.NotchLight1,
      R.style.NotchLight2,
      R.style.NotchLight3,
      R.style.NotchLight4,
      R.style.NotchLight5,
      R.style.NotchLight6
    }
  };

  int dialogTheme() {
    return DIALOG_THEMES[dark ? 0 : 1][hue];
  }

  EditText field(String hint, String s, int max, boolean multi) {
    EditText e = new EditText(new ContextThemeWrapper(this, dialogTheme()));
    e.setHighlightColor(mix(lift, accent, .32f));
    e.setBackground(shape(lift, 16));
    e.setHint(hint);
    e.setText(s);
    e.setSelection(e.length());
    e.setHintTextColor(sub);
    e.setTextColor(ink);
    e.setTextSize(16);
    e.setTypeface(normal);
    e.setSingleLine(!multi);
    e.setInputType(
        InputType.TYPE_CLASS_TEXT
            | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            | (multi ? InputType.TYPE_TEXT_FLAG_MULTI_LINE : 0));
    e.setFilters(new InputFilter[] {new InputFilter.LengthFilter(max)});
    if (multi) e.setMaxLines(10);
    pad(e, 14, solid ? 11 : 14);
    return e;
  }

  String val(EditText e) {
    return e.getText().toString().trim();
  }

  void focus(EditText e) {
    e.requestFocus();
    e.postDelayed(
        () -> {
          if (e.isAttachedToWindow())
            getSystemService(InputMethodManager.class)
                .showSoftInput(e, InputMethodManager.SHOW_IMPLICIT);
        },
        180);
  }

  void watch(EditText e, java.util.function.Consumer<String> cb) {
    e.addTextChangedListener(
        new TextWatcher() {
          public void beforeTextChanged(CharSequence s, int a, int b, int c) {}

          public void onTextChanged(CharSequence s, int a, int b, int c) {}

          public void afterTextChanged(Editable s) {
            cb.accept(s.toString());
          }
        });
  }

  void say(String s) {
    Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
  }

  void close() {
    if (sheet != null) {
      sheet.dismiss();
      sheet = null;
    }
  }

  LinearLayout panel(String name) {
    close();
    Dialog dlg =
        new Dialog(
            this,
            dark
                ? android.R.style.Theme_Material_Dialog_NoActionBar
                : android.R.style.Theme_Material_Light_Dialog_NoActionBar);
    sheet = dlg;
    ScrollView sc =
        new ScrollView(this) {
          protected void onMeasure(int w, int h) {
            super.onMeasure(
                w,
                MeasureSpec.makeMeasureSpec(
                    Math.min(
                        MeasureSpec.getSize(h),
                        (int) (getResources().getDisplayMetrics().heightPixels * .82)),
                    MeasureSpec.AT_MOST));
          }
        };
    LinearLayout l = box(false);
    l.setPadding(d(solid ? 16 : 20), d(solid ? 6 : 12), d(solid ? 16 : 20), d(solid ? 17 : 25));
    sc.addView(l);
    sc.setVerticalScrollBarEnabled(false);
    sc.setBackground(shape(surface, 28));
    sc.setClipToOutline(true);
    LinearLayout h = box(true);
    h.addView(title(name, 23), wt());
    h.addView(tool(R.drawable.i_x, "Close", sub, this::close));
    l.addView(h);
    gap(l, 12);
    dlg.setContentView(sc);
    Window w = dlg.getWindow();
    w.setBackgroundDrawable(new ColorDrawable(0));
    w.setGravity(Gravity.BOTTOM);
    w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
    w.setDimAmount(.54f);
    dlg.setCanceledOnTouchOutside(true);
    w.setWindowAnimations(PageMotion.enabled() ? R.style.NotchSheet : 0);
    return l;
  }

  void show() {
    sheet.show();
    sizeSheet();
  }

  void sizeSheet() {
    sheet
        .getWindow()
        .setLayout(Math.min(d(580), getResources().getDisplayMetrics().widthPixels - d(12)), H);
  }

  void confirm(String name, String message, String yes, Runnable run) {
    LinearLayout l = panel(name);
    note(l, message);
    gap(l, 10);
    l.addView(
        button(
            yes,
            0,
            true,
            () -> {
              close();
              run.run();
            }));
    show();
  }

  void choose(String head, String[] items, int index, java.util.function.IntConsumer action) {
    LinearLayout l = panel(head);
    for (int i = 0; i < items.length; i++) {
      int k = i;
      row(
          l,
          i == index ? R.drawable.i_circle_check : R.drawable.i_circle,
          items[i],
          null,
          () -> {
            close();
            action.accept(k);
          });
    }
    show();
  }

  void palette() {
    solid = pref.getBoolean("solid", true);
    theme = pref.getInt("theme", 0);
    hue = pref.getInt("accent", 0);
    font = pref.getInt("font", 0);
    if (theme == 3) {
      theme = 0;
      hue = 6;
      pref.edit().putInt("theme", 0).putInt("accent", 6).apply();
    }
    theme = IconPalette.index(theme, AppearanceUI.THEMES.length);
    hue = IconPalette.index(hue, accents.length);
    font = IconPalette.index(font, AppearanceUI.FONTS.length);
    dark = theme == 0 || theme == 2 && (getResources().getConfiguration().uiMode & 48) == 32;
    tones = new IconPalette(dark, solid, hue == 6);
    bg = tones.bg;
    surface = tones.surface;
    lift = tones.lift;
    ink = tones.ink;
    sub = tones.sub;
    edge = tones.edge;
    colors = tones.accents;
    accent = colors[hue];
    inks =
        new IconColors(
            tones, dark, accent, IconColors.index(pref.getString(IconColors.PREF, null)));
    on = tones.on;
    normal = AppearanceUI.face(this, font);
    bold = Typeface.create(normal, Typeface.BOLD);
    display = getResources().getFont(R.font.cal_sans);
    serif = getResources().getFont(R.font.instrument_serif);
    if (Build.VERSION.SDK_INT >= 28 && font != 2) {
      bold = Typeface.create(normal, solid ? 740 : 680, false);
      normal = Typeface.create(normal, solid ? 495 : 440, false);
    }
  }

  class Scene extends View {
    final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

    Scene() {
      super(MainActivity.this);
    }

    void rect(Canvas c, float x, float y, float w, float h, float r, int color) {
      p.setColor(color);
      c.drawRoundRect(x, y, x + w, y + h, r, r, p);
    }

    void star(Canvas c, float x, float y, float s, int col) {
      Path a = new Path();
      a.moveTo(x, y - s);
      a.quadTo(x + 1, y - 1, x + s, y);
      a.quadTo(x + 1, y + 1, x, y + s);
      a.quadTo(x - 1, y + 1, x - s, y);
      a.quadTo(x - 1, y - 1, x, y - s);
      p.setColor(col);
      c.drawPath(a, p);
    }

    protected void onDraw(Canvas c) {
      int w = getWidth(), h = getHeight();
      int paper = dark ? accent : mix(accent, Color.WHITE, .48f);
      int a = hue == 6 ? 0xff202124 : mix(0xff191922, paper, .11f);
      int b = mix(a, paper, hue == 6 ? .14f : .24f);
      p.setShader(new LinearGradient(0, 0, w, h, a, b, Shader.TileMode.CLAMP));
      c.drawPaint(p);
      p.setShader(null);
      float scale = Math.min(h / 126f, w / 337f);
      c.translate(w - 175 * scale, h * .5f - 63 * scale);
      c.scale(scale, scale);
      p.setColor(0x27ffffff);
      for (int i = 12; i < 180; i += 12)
        for (int j = 5; j < 132; j += 12) c.drawCircle(i, j, .85f, p);
      c.save();
      c.rotate(14, 98, 64);
      rect(c, 64, 21, 75, 91, 10, 0x44000000);
      rect(c, 64, 18, 75, 91, 10, paper);
      rect(c, 106, 13, 29, 17, 5, paper);
      c.restore();
      c.save();
      c.rotate(-10, 81, 64);
      rect(c, 44, 22, 76, 93, 10, 0x44000000);
      rect(c, 44, 18, 76, 93, 10, 0xfffcf9f3);
      rect(c, 55, 32, 42, 5, 2.5f, 0xff2c2b30);
      for (int j = 0; j < 3; j++) {
        int y = 47 + 18 * j;
        rect(c, 55, y, 11, 11, 3, j < 2 ? 0xff33323a : 0xffd4d0ce);
        if (j < 2) {
          p.setColor(Color.WHITE);
          p.setStrokeWidth(1.8f);
          p.setStrokeCap(Paint.Cap.ROUND);
          c.drawLine(58, y + 5, 60, y + 7, p);
          c.drawLine(60, y + 7, 63.5f, y + 3.5f, p);
        } else rect(c, 57, y + 2, 7, 7, 1.8f, 0xfffcf9f3);
        rect(c, 72, y + 3, j == 0 ? 35 : j == 1 ? 27 : 21, 4, 2, j == 2 ? 0xff858388 : 0xffc1bfc2);
      }
      c.restore();
      c.save();
      c.rotate(39, 128, 70);
      rect(c, 121, 27, 15, 76, 4, 0x33000000);
      rect(c, 120, 24, 14, 70, 4, 0xff26252c);
      rect(c, 120, 24, 14, 13, 4, 0xffff987f);
      rect(c, 120, 34, 14, 6, 1, 0xffcac8c2);
      rect(c, 120, 40, 14, 54, 0, 0xffffc765);
      rect(c, 128, 40, 6, 54, 0, 0xffe79842);
      Path tip = new Path();
      tip.moveTo(120, 94);
      tip.lineTo(134, 94);
      tip.lineTo(127, 110);
      tip.close();
      p.setColor(0xffffe1ba);
      c.drawPath(tip, p);
      c.clipPath(tip);
      rect(c, 120, 103, 14, 8, 0, 0xff25242a);
      c.restore();
      star(c, 23, 31, 7, paper);
      star(c, 149, 98, 6, 0xffffd47c);
      star(c, 33, 19, 3, Color.WHITE);
    }
  }

  final BroadcastReceiver changed =
      new BroadcastReceiver() {
        public void onReceive(Context c, Intent i) {
          if (visible) reminders.refresh();
          if (visible && (tab == 5 || sheet == null || !sheet.isShowing())) render(false);
          if (!i.getBooleanExtra("synced", false)) queue();
        }
      };

  protected void onCreate(Bundle b) {
    super.onCreate(b);
    book = Alarm.load(this);
    pref = Alarm.prefs;
    palette();
    focusUI = new FocusUI(this);
    datesUI = new DatesUI(this);
    kind = pref.getString("default", "Task");
    if (Build.VERSION.SDK_INT >= 33)
      getOnBackInvokedDispatcher()
          .registerOnBackInvokedCallback(
              android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT, this::back);
    root = new FrameLayout(this);
    setContentView(root);
    frame = box(false);
    root.addView(frame, new FrameLayout.LayoutParams(W, W));
    FrameLayout stage = new FrameLayout(this);
    frame.addView(stage, new LinearLayout.LayoutParams(W, 0, 1));
    motion = new PageMotion(stage);
    if (Build.VERSION.SDK_INT >= 30) getWindow().setDecorFitsSystemWindows(false);
    // The first insets pass can precede measurement, especially in split screen.
    root.addOnLayoutChangeListener(
        (v, l, t, r, bottom, oldL, oldT, oldR, oldB) -> {
          if (r - l != oldR - oldL) v.requestApplyInsets();
        });
    root.setOnApplyWindowInsetsListener(
        (v, i) -> {
          if (Build.VERSION.SDK_INT >= 30) {
            Insets a =
                i.getInsets(
                    WindowInsets.Type.systemBars()
                        | WindowInsets.Type.displayCutout()
                        | WindowInsets.Type.ime());
            int side = Math.max(Math.max(a.left, a.right), (v.getWidth() - d(680)) / 2);
            v.setPadding(side, a.top, side, a.bottom);
          } else {
            int side = Math.max(0, (v.getWidth() - d(680)) / 2);
            v.setPadding(side, 0, side, 0);
          }
          return i;
        });
    if (Build.VERSION.SDK_INT >= 33)
      registerReceiver(
          changed, new IntentFilter("com.wrakeeb.notch.CHANGE"), RECEIVER_NOT_EXPORTED);
    else registerReceiver(changed, new IntentFilter("com.wrakeeb.notch.CHANGE"));
    render(false);
    receive(getIntent());
    root.postDelayed(prepareIdle, 750);
    if (pref.getBoolean("recovered", false))
      confirm(
          "Check your notes",
          "Local data could not be read. Notch tried the latest recovery copy. Check Backups and"
              + " rejoin shared projects if needed.",
          "Review backups",
          () -> {
            pref.edit().remove("recovered").apply();
            backups();
          });
  }

  protected void onNewIntent(Intent in) {
    super.onNewIntent(in);
    receive(in);
  }

  void receive(Intent in) {
    String action = in.getAction();
    if ("diagnostics".equals(action)) {
      go(3);
      reminders.diagnostics();
      return;
    }
    if ("focus".equals(action)) {
      go(5);
      return;
    }
    if (action != null && action.startsWith("date:")) {
      datesUI.reset();
      go(6);
      Milestone m = book.dates.get(action.substring(5));
      if (m != null) datesUI.detail(m);
      return;
    }
    if (Intent.ACTION_SEND.equals(in.getAction())) {
      String text = in.getStringExtra(Intent.EXTRA_TEXT);
      if (text != null) {
        Task t = new Task();
        t.type = "Note";
        t.body = text.substring(0, Math.min(30000, text.length()));
        editor(book.inbox(), t);
      }
    } else if ("com.wrakeeb.notch.CAPTURE".equals(in.getAction())) editor(book.inbox(), null);
    else if ("open".equals(in.getAction())) {
      Project p = book.find(in.getStringExtra("project"));
      if (p != null && in.getStringExtra("item") != null) {
        Task t = p.entries.get(in.getStringExtra("item"));
        if (t != null && !t.gone) editor(p, t);
      }
    }
  }

  protected void onResume() {
    super.onResume();
    visible = true;
    Alarm.restore(this);
    PlannerAlarm.restore(this, false);
    reminders.refresh();
    main.post(midnight);
    if (page != null && (tab == 5 || sheet == null || !sheet.isShowing())) render(false);
    main.removeCallbacks(poll);
    main.postDelayed(poll, 800);
  }

  final Runnable midnight =
      new Runnable() {
        public void run() {
          if (!visible) return;
          if (datesUI.shown == null) datesUI.shown = LocalDate.now();
          if (!LocalDate.now().equals(datesUI.shown)) {
            datesUI.shown = LocalDate.now();
            render(false);
          }
          long next =
              LocalDate.now()
                  .plusDays(1)
                  .atStartOfDay(ZoneId.systemDefault())
                  .toInstant()
                  .toEpochMilli();
          main.postDelayed(this, Math.max(1000, next - System.currentTimeMillis() + 250));
        }
      };

  protected void onPause() {
    super.onPause();
    preparedAppearance = null;
    root.removeCallbacks(prepareIdle);
    recent.clear();
    focusUI.stop();
    main.removeCallbacks(midnight);
    visible = false;
    main.removeCallbacks(poll);
    if (pending) {
      pending = false;
      for (Project p : book.projects) if (!p.code.isEmpty()) sync(p, p.code, false);
    }
  }

  protected void onDestroy() {
    unregisterReceiver(changed);
    main.removeCallbacksAndMessages(null);
    close();
    super.onDestroy();
  }

  public void onConfigurationChanged(Configuration c) {
    super.onConfigurationChanged(c);
    palette();
    root.requestApplyInsets();
    if (sheet != null && sheet.isShowing()) sizeSheet();
    render(false);
  }

  boolean folder() {
    return tab == 1 && !project.isEmpty();
  }

  boolean directory() {
    return tab == 1 && project.isEmpty();
  }

  final Map<String, String> drafts = new HashMap<>();
  int previousTab, projectScroll;

  void navigate(int next, String id) {
    if (next == 3 && scroll != null) settingsOriginY = scroll.getScrollY();
    boolean returning = tab == 3 && next == previousTab;
    if (!draft.isEmpty() || visibleRows != 50) recent.remove(tab);
    drafts.put(project, draft);
    close();
    tab = next;
    if (!project.equals(id)) categories.selected = null;
    project = id;
    draft = drafts.getOrDefault(id, "");
    visibleRows = 50;
    dayFilter = -1;
    filter = 0;
    query = "";
    render(true, true);
    if (returning && settingsOriginY > 0) {
      ScrollView restored = scroll;
      int y = settingsOriginY;
      restored.post(() -> restored.scrollTo(0, y));
    }
  }

  void go(int i) {
    if (i == 3 || i == 4) previousTab = tab == 3 || tab == 4 ? 0 : tab;
    navigate(i, i == 4 ? project : "");
  }

  void open(Project p) {
    if (directory()) projectScroll = scroll.getScrollY();
    navigate(1, p.id);
  }

  void back() {
    if (tab == 4 && !project.isEmpty()) {
      open(selected());
      return;
    }
    if (folder()) {
      go(1);
      ScrollView target = scroll;
      target.post(() -> target.scrollTo(0, projectScroll));
      return;
    }
    if (tab == 3 || tab == 4) {
      go(previousTab);
      return;
    }
    if (tab != 0 || filter != 0) {
      go(0);
      return;
    }
    if (Build.VERSION.SDK_INT >= 33) moveTaskToBack(true);
    else super.onBackPressed();
  }

  public void onBackPressed() {
    back();
  }

  void addHere() {
    if (tab == 6)
      datesUI.edit(null, datesUI.filter >= 1 && datesUI.filter <= 4 ? datesUI.filter - 1 : 0);
    else if (tab == 5) focusUI.history();
    else if (directory()) projectEditor(null);
    else editor(selected(), null);
  }

  private final int[] destinations = {0, 1, 5, 2, 6};
  private final int[] tabIcons = {
    R.drawable.i_inbox,
    R.drawable.i_layers_3,
    R.drawable.i_timer,
    R.drawable.i_bell,
    R.drawable.i_calendar_days
  };
  private LinearLayout frame, bar;
  private IconColors barColors;
  private ImageView plus;

  // Keep the navigation controls attached between pages. Only the selected tab and action change.
  void solidNav() {
    if (tab == 3 || tab == 4) {
      if (bar != null) bar.setVisibility(View.GONE);
      return;
    }
    int tint = mix(surface, inks.tab(tab), dark ? .14f : .075f);
    if (bar == null || barColors != inks) {
      if (bar != null) frame.removeView(bar);
      barColors = inks;
      bar = box(true);
      int width = getResources().getConfiguration().screenWidthDp;
      int inset = d(width < 350 ? 7 : 12);
      bar.setPadding(inset, d(5), inset, d(8));
      frame.addView(bar);
      nav = motion.navigation(tint, solid ? 11 : 24);
      nav.setBackground(shape(surface, solid ? 14 : 28));
      pad(nav, 3, 3);
      bar.addView(nav, wt());
      String[] names = {"Home", "Projects", "Focus", width < 350 ? "Next" : "Upcoming", "Dates"};
      for (int i = 0; i < destinations.length; i++) {
        int k = destinations[i];
        LinearLayout item = box(false);
        item.setGravity(Gravity.CENTER);
        String label = k == 2 ? "Upcoming" : names[i];
        item.setContentDescription(label);
        item.setTooltipText(label);
        item.addView(new ImageView(this), lp(d(19), d(19)));
        gap(item, 2);
        TextView caption = txt(names[i], 11, sub, true);
        caption.setGravity(Gravity.CENTER);
        fit(caption, 9, 11);
        item.addView(caption, lp(W, d(17)));
        touch(
            item,
            0,
            solid ? 11 : 24,
            () -> {
              if (k != tab || folder()) go(k);
              else scroll.smoothScrollTo(0, 0);
            });
        nav.addView(item, new LinearLayout.LayoutParams(0, d(48), 1));
      }
      gap(bar, width < 350 ? 5 : 8);
      plus = new ImageView(this);
      plus.setScaleType(ImageView.ScaleType.CENTER);
      touch(plus, accent, solid ? 14 : 26, this::addHere);
      bar.addView(plus, lp(d(54), d(54)));
    }
    boolean returning = bar.getVisibility() != View.VISIBLE;
    bar.setVisibility(View.VISIBLE);
    for (int i = 0; i < destinations.length; i++) {
      int k = destinations[i];
      LinearLayout item = (LinearLayout) nav.getChildAt(i);
      boolean selected = k == tab;
      ImageView glyph = (ImageView) item.getChildAt(0);
      if (item.isSelected() == selected && glyph.getDrawable() != null) continue;
      item.setSelected(selected);
      glyph.setImageDrawable(icon(tabIcons[i], inks.tabIcon(k, selected), 19));
      ((TextView) item.getChildAt(2)).setTextColor(selected ? inks.tab(k) : sub);
    }
    motion.destination(tint, returning);
    String action =
        tab == 6
            ? "New date"
            : tab == 5 ? "Focus history" : directory() ? "New project" : "New entry";
    if (!action.contentEquals(
        plus.getContentDescription() == null ? "" : plus.getContentDescription())) {
      boolean changed =
          plus.getDrawable() != null
              && ("Focus history".contentEquals(plus.getContentDescription()) != (tab == 5));
      plus.setImageDrawable(icon(tab == 5 ? R.drawable.i_clock_3 : R.drawable.i_plus, on, 25));
      plus.setContentDescription(action);
      plus.setTooltipText(action);
      if (changed && !returning) motion.pick(plus);
    }
  }

  void summaryBar(int n) {
    Project p = selected();
    int done = 0;
    for (Project section : book.projects)
      if (!folder() || p == section)
        for (Task entry : section.entries.values()) if (entry.done && !entry.gone) done++;
    LinearLayout info = box(true);
    if (folder()) page.addView(info);
    if (folder()) {
      TextView name = title(p.name, 23);
      glyph(name, folderIcon(p), folderColor(p), 23);
      limit(name, 3);
      info.addView(name, wt());
      if (!p.code.isEmpty()) info.addView(txt("Shared", 12, sub, true));
      gap(page, 5);
    }
    LinearLayout line = box(true);
    page.addView(line);
    TextView left =
        txt(
            folder()
                ? n + " open"
                : LocalDate.now().format(DateTimeFormatter.ofPattern("EEE, MMM d")),
            14,
            ink,
            true);
    if (!folder())
      glyph(left, R.drawable.i_calendar_days, inks.original ? tones.inbox : inks.event, 16);
    limit(left, roomyText() ? 2 : 1);
    line.addView(left, wt());
    if (roomyText() && !folder() && done > 0) {
      LinearLayout counts = box(true);
      gap(page, 4);
      page.addView(counts);
      line = counts;
    }
    TextView count = txt(folder() ? done + " done" : n + " open", 13, sub, true);
    line.addView(count);
    if (!folder() && done > 0) {
      gap(line, 9);
      line.addView(txt(done + " done", 13, sub, true));
    }
    gap(page, 10);
  }

  void filters() {
    HorizontalScrollView rail = new HorizontalScrollView(this);
    rail.setHorizontalScrollBarEnabled(false);
    rail.setFillViewport(true);
    LinearLayout strip = motion.filters(accent);
    rail.addView(strip);
    page.addView(rail);
    String[] names = {"All", "Tasks", "Ideas", "Notes", "Pinned", "Done"};
    for (int i = 0; i < names.length; i++) {
      int k = i;
      boolean active = i == filter;
      LinearLayout item = box(false);
      item.setGravity(Gravity.CENTER);
      item.setSelected(active);
      TextView name = txt(names[i], 13, active ? accent : sub, true);
      name.setSingleLine();
      name.setGravity(Gravity.CENTER);
      pad(name, 7, 0);
      name.setMinHeight(d(42));
      item.addView(name, lp(W, H));
      View indicator = new View(this);
      indicator.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
      item.addView(indicator, lp(W, d(3)));
      touch(
          item,
          0,
          6,
          () -> {
            if (k == filter) return;
            filter = k;
            visibleRows = 50;
            if (k > 0 && k < 4) kind = kinds[k - 1];
            render(false);
            reveal(list);
          });
      strip.addView(item, new LinearLayout.LayoutParams(H, H, 1));
      if (active) item.post(() -> rail.scrollTo(Math.max(0, item.getRight() - rail.getWidth()), 0));
    }
    line(page);
  }

  void appearance() {
    LinearLayout l = panel("Interface");
    row(
        l,
        solid ? R.drawable.i_circle_check : R.drawable.i_circle,
        "Solid",
        "Stronger icons and tighter spacing",
        () -> style(true));
    row(
        l,
        !solid ? R.drawable.i_circle_check : R.drawable.i_circle,
        "Classic",
        "Original layout and illustration",
        () -> style(false));
    show();
  }

  void style(boolean useSolid) {
    close();
    pref.edit().putBoolean("solid", useSolid).apply();
    palette();
    render(false);
  }

  Project selected() {
    Project p = book.find(project);
    return p == null ? book.inbox() : p;
  }

  void reveal(View view) {
    motion.reveal(view);
  }

  // During a run of tab taps, reuse the already bound lists. No bitmaps or disk cache.
  // Rebuild on edits, on resume, at a minute boundary or if the notebook has changed.
  private final Map<Integer, RecentPage> recent = new HashMap<>();

  void settingsChanged() {
    recent.clear();
    preparedAppearance = null;
  }

  private final class RecentPage {
    final LinearLayout body,
        content = page,
        entries = (tab == 0 || tab == 2) ? list : null,
        dates = tab == 6 ? datesUI.results : null;
    final ScrollView scroller = scroll;
    final int count = dateCount;
    final String revision = pref.getString("book", ""), type = kind;
    final String syncStatus = status;
    final FocusUI.IdlePage timer = tab == 5 ? focusUI.new IdlePage() : null;
    final boolean remindersFirst = pref.getBoolean("dueSort", false);
    final long syncTime = pref.getLong("bgLast", 0);
    final boolean syncFailed = pref.getBoolean("bgFailed", false);
    final boolean backupFailed = pref.getBoolean("backupFailed", false);
    final long minute = System.currentTimeMillis() / 60000L;

    RecentPage(LinearLayout body) {
      this.body = body;
    }

    boolean current() {
      return minute == System.currentTimeMillis() / 60000L
          && type.equals(kind)
          && remindersFirst == pref.getBoolean("dueSort", false)
          && (timer == null || timer.current())
          && (tab != 3
              || (syncStatus.equals(status)
                  && syncTime == pref.getLong("bgLast", 0)
                  && syncFailed == pref.getBoolean("bgFailed", false)
                  && backupFailed == pref.getBoolean("backupFailed", false)))
          && revision.equals(pref.getString("book", ""));
    }

    void restore() {
      scroll = scroller;
      scroll.scrollTo(0, 0);
      page = content;
      list = entries;
      dateCount = count;
      if (tab == 6) datesUI.results = dates;
      if (timer != null) timer.restore();
      solidNav();
      motion.replace(body, true, bg);
    }
  }

  private boolean reusable() {
    if (tab == 3) return true;
    if (tab == 5) return !focusUI.f.active();
    if (!project.isEmpty()
        || !draft.isEmpty()
        || filter != 0
        || dayFilter >= 0
        || visibleRows != 50
        || book.projects.size() > 30
        || book.dates.size() > 90) return false;
    if (tab == 6) return !datesUI.search && datesUI.group.isEmpty() && datesUI.filter == 0;
    return tab == 0 || tab == 1 || tab == 2;
  }

  void render(boolean animate) {
    render(animate, false);
  }

  private void render(boolean animate, boolean navigation) {
    focusUI.stop();
    if (!navigation) settingsChanged();
    else if (reusable()) {
      RecentPage ready = recent.get(tab);
      if (ready != null && ready.current()) {
        ready.restore();
        return;
      }
    }
    if (!project.isEmpty() && book.find(project) == null) {
      tab = 1;
      project = "";
      draft = drafts.getOrDefault("", "");
    }
    int old = scroll == null || animate ? 0 : scroll.getScrollY();
    if (!navigation) applyWindowColors();
    buildPage(animate, old);
  }

  private void applyWindowColors() {
    root.setBackgroundColor(bg);
    getWindow().setStatusBarColor(bg);
    getWindow().setNavigationBarColor(bg);
    if (Build.VERSION.SDK_INT >= 30) {
      WindowInsetsController bars = getWindow().getInsetsController();
      int light =
          WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
              | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
      if (bars != null) bars.setSystemBarsAppearance(dark ? 0 : light, light);
    } else {
      getWindow()
          .getDecorView()
          .setSystemUiVisibility(
              dark
                  ? 0
                  : View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
                      | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
    }
  }

  private void buildPage(boolean animate, int old) {
    LinearLayout all = box(false);
    LinearLayout top = box(true);
    top.setPadding(d(solid ? 14 : 17), d(solid ? 3 : 8), d(7), d(solid ? 3 : 6));
    top.setMinimumHeight(d(solid ? 54 : 62));
    all.addView(top, lp(W, H));
    if (tab == 3 || tab == 4 || !project.isEmpty())
      top.addView(tool(R.drawable.i_chevron_left, "Back", ink, this::back));
    String head =
        tab == 0
            ? (project.isEmpty() ? "Notch" : selected().name)
            : new String[] {"", "Projects", "Upcoming", "Settings", "Search", "Focus", "Dates"}
                [tab];
    TextView label = folder() ? txt("Projects", 16, sub, true) : title(head, solid ? 27 : 29);
    fit(label, 15, folder() ? 16 : solid ? 27 : 29);
    if (folder()) touch(label, 0, 8, this::back);
    top.addView(label, wt());
    if (tab < 3) {
      if (directory()) {
        top.addView(tool(R.drawable.i_link, "Join by code", ink, this::join));
        top.addView(tool(R.drawable.i_share_2, "Share", ink, this::sharing));
      }
      if (tab == 0 && project.isEmpty())
        top.addView(tool(R.drawable.i_layout_grid, "Home view", ink, this::viewSheet));
      if (!project.isEmpty())
        top.addView(tool(R.drawable.i_ellipsis, "Project options", ink, () -> options(selected())));
      top.addView(tool(R.drawable.i_search, "Find entries", ink, () -> go(4)));
      if (!folder() && (tab != 1 || getResources().getConfiguration().screenWidthDp >= 385))
        top.addView(tool(R.drawable.i_settings, "Settings", ink, () -> go(3)));
    }
    if (tab == 5 && !focusUI.f.watch())
      top.addView(tool(R.drawable.i_settings_2, "Pomo settings", ink, focusUI::settings));
    if (tab == 6) {
      top.addView(tool(R.drawable.i_list_filter, "Filter by group", ink, datesUI::groups));
      top.addView(
          tool(
              datesUI.search ? R.drawable.i_x : R.drawable.i_search,
              "Search dates",
              ink,
              () -> {
                datesUI.search = !datesUI.search;
                datesUI.query = "";
                render(true);
              }));
    }
    scroll = new ScrollView(this);
    scroll.setVerticalScrollBarEnabled(false);
    all.addView(scroll, new LinearLayout.LayoutParams(W, 0, 1));
    page = box(false);
    page.setPadding(d(solid ? 13 : 19), d(solid ? 4 : 8), d(solid ? 13 : 19), d(20));
    scroll.addView(page);
    if (tab == 5) focusUI.render();
    else if (tab == 6) datesUI.render();
    else if (tab == 3) settings();
    else if (directory()) projects();
    else entries();
    solidNav();
    if (old > 0) {
      ScrollView target = scroll;
      target.post(() -> target.scrollTo(0, old));
    }
    motion.replace(all, animate, bg);
    if (reusable()) recent.put(tab, new RecentPage(all));
  }

  String date(long time) {
    ZonedDateTime z = Instant.ofEpochMilli(time).atZone(ZoneId.systemDefault());
    LocalDate t = LocalDate.now(), day = z.toLocalDate();
    return (day.equals(t)
            ? "Today"
            : day.equals(t.plusDays(1))
                ? "Tomorrow"
                : z.format(
                    DateTimeFormatter.ofPattern(
                        day.getYear() == t.getYear() ? "MMM d" : "MMM d, yyyy")))
        + " · "
        + android.text.format.DateFormat.getTimeFormat(this).format(new Date(time));
  }

  String summary(Project p) {
    return p.count() + " open" + (p.code.isEmpty() ? "" : "  ·  Shared");
  }

  void entries() {
    if (tab == 0 || folder()) {
      int n = 0;
      for (Project p : book.projects) if (project.isEmpty() || p.id.equals(project)) n += p.count();
      if (solid || folder() || roomyText()) summaryBar(n);
      else {
        FrameLayout hero = new FrameLayout(this);
        hero.setBackground(shape(surface, 25));
        hero.setClipToOutline(true);
        hero.addView(new Scene(), new FrameLayout.LayoutParams(W, W));
        page.addView(hero, lp(W, d(125)));
        LinearLayout inner = box(false);
        inner.setGravity(Gravity.CENTER_VERTICAL);
        inner.setPadding(d(17), d(5), d(4), d(5));
        LinearLayout overlay = box(true);
        hero.addView(overlay, new FrameLayout.LayoutParams(W, W));
        overlay.addView(inner, new LinearLayout.LayoutParams(0, W, .55f));
        overlay.addView(new Space(this), new LinearLayout.LayoutParams(0, W, .45f));
        TextView day =
            txt(
                LocalDate.now()
                    .format(DateTimeFormatter.ofPattern("EEE, MMM d"))
                    .toUpperCase(Locale.getDefault()),
                12,
                0xffeeebef,
                true);
        day.setLetterSpacing(.1f);
        inner.addView(day);
        gap(inner, 5);
        TextView big = txt(n == 0 ? "All clear" : n + " open", 35, Color.WHITE, false);
        big.setTypeface(serif);
        fit(big, 18, 35);
        inner.addView(big);
        gap(inner, 5);
        TextView context =
            txt(
                project.isEmpty()
                    ? (book.inbox().code.isEmpty() ? "Across all projects" : "Shared Inbox")
                    : selected().code.isEmpty() ? "On this phone" : "Shared project",
                13,
                0xffe5e4e8,
                false);
        limit(context, 1);
        inner.addView(context);
        gap(page, 15);
      }
      if (folder()) categories.strip(selected());
      quick();
      if (solid) {
        filters();
      } else {
        gap(page, 11);
        HorizontalScrollView hv = new HorizontalScrollView(this);
        hv.setHorizontalScrollBarEnabled(false);
        LinearLayout tags = box(true);
        hv.addView(tags);
        page.addView(hv);
        String[] filters = {"All", "Tasks", "Ideas", "Notes", "Pinned", "Done"};
        for (int i = 0; i < filters.length; i++) {
          int k = i;
          TextView item =
              pill(
                  filters[i],
                  0,
                  filter == i,
                  () -> {
                    visibleRows = 50;
                    filter = k;
                    if (k >= 1 && k <= 3) {
                      kind = kinds[k - 1];
                      render(false);
                      reveal(list);
                      return;
                    }
                    for (int j = 0; j < tags.getChildCount(); j += 2) {
                      TextView t = (TextView) tags.getChildAt(j);
                      t.setTextColor(j / 2 == filter ? on : sub);
                      t.setBackground(shape(j / 2 == filter ? accent : lift, 22));
                    }
                    drawList();
                  });
          item.setTextSize(12);
          pad(item, 9, 9);
          tags.addView(item);
          if (i < 5) gap(tags, 5);
        }
      }
    }
    if (tab == 4) {
      EditText e =
          field(
              project.isEmpty()
                  ? "Search titles, notes and projects"
                  : "Search in " + selected().name,
              query,
              120,
              false);
      page.addView(e);
      watch(
          e,
          s -> {
            query = s;
            drawList();
          });
      focus(e);
    }
    if (tab == 2) {
      LinearLayout calendar = card(page);
      gap(calendar, 9);
      LinearLayout month = box(true);
      TextView monthLabel =
          title(
              LocalDate.now()
                  .format(DateTimeFormatter.ofPattern(roomyText() ? "MMM yyyy" : "MMMM yyyy")),
              20);
      fit(monthLabel, 14, 20);
      month.addView(monthLabel, wt());
      gap(month, 6);
      month.addView(
          pill(
              "All dates",
              0,
              dayFilter < 0,
              () -> {
                dayFilter = -1;
                render(false);
              }));
      calendar.addView(month);
      gap(calendar, 16);
      LinearLayout days = box(true);
      calendar.addView(days);
      gap(calendar, 10);
      LocalDate start = LocalDate.now();
      ZoneId zone = ZoneId.systemDefault();
      int[] counts = new int[7];
      for (Project section : book.projects)
        for (Task entry : section.entries.values()) {
          if (entry.gone || entry.done || entry.due == 0) continue;
          long offset =
              Instant.ofEpochMilli(entry.due).atZone(zone).toLocalDate().toEpochDay()
                  - start.toEpochDay();
          if (offset >= 0 && offset < 7) counts[(int) offset]++;
        }
      for (Milestone event : book.dates.values()) {
        if (event.paused) continue;
        long offset = event.days(start);
        if (offset >= 0 && offset < 7) counts[(int) offset]++;
      }
      DateTimeFormatter weekLabel = DateTimeFormatter.ofPattern(roomyText() ? "EEEEE" : "EEE");
      DateTimeFormatter dateLabel = DateTimeFormatter.ofPattern("EEEE, MMMM d");
      for (int i = 0; i < 7; i++) {
        int k = i;
        LocalDate date = start.plusDays(i);
        boolean today = i == 0, chosen = i == dayFilter;
        LinearLayout col = box(false);
        col.setGravity(Gravity.CENTER);
        pad(col, 0, 9);
        int count = counts[i];
        col.setContentDescription(
            date.format(dateLabel)
                + (count > 0 ? ", " + count + (count == 1 ? " item" : " items") : ""));
        col.setSelected(chosen);
        TextView week = txt(date.format(weekLabel), 11, chosen ? on : sub, false);
        week.setGravity(Gravity.CENTER);
        fit(week, 9, 11);
        col.addView(week, lp(W, d(18)));
        gap(col, 4);
        TextView number =
            txt("" + date.getDayOfMonth(), 17, chosen ? on : today ? accent : ink, true);
        number.setGravity(Gravity.CENTER);
        fit(number, 12, 17);
        col.addView(number, lp(W, d(25)));
        gap(col, 6);
        View dot = new View(this);
        dot.setBackground(shape(count == 0 ? 0 : chosen ? on : accent, 4));
        col.addView(dot, lp(d(5), d(5)));
        touch(
            col,
            chosen ? accent : today ? lift : 0,
            16,
            () -> {
              dayFilter = k == dayFilter ? -1 : k;
              render(false);
              reveal(list);
            });
        days.addView(col, wt());
      }
    }
    dateCount = tab == 2 ? datesUI.upcoming(page, dayFilter) : 0;
    list = box(false);
    page.addView(list);
    drawList();
  }

  void quick() {
    LinearLayout q = box(true);
    q.setBackground(shape(surface, 20));
    q.setPadding(d(2), d(solid ? 2 : 4), d(solid ? 3 : 7), d(solid ? 2 : 4));
    page.addView(q);
    TextView type =
        tool(
            marks[Arrays.asList(kinds).indexOf(kind)],
            "Entry type",
            inks.capture(kind),
            () ->
                choose(
                    "Quick capture",
                    kinds,
                    Arrays.asList(kinds).indexOf(kind),
                    i -> {
                      kind = kinds[i];
                      render(false);
                      reveal(list);
                    }));
    q.addView(type);
    EditText e =
        field(
            "New "
                + kind.toLowerCase(Locale.ROOT)
                + (selected().code.isEmpty() ? "…" : " · shared"),
            draft,
            500,
            false);
    e.setBackground(null);
    pad(e, 2, 12);
    q.addView(e, wt());
    watch(
        e,
        s -> {
          draft = s;
          recent.remove(tab);
        });
    Runnable capture =
        () -> {
          if (val(e).isEmpty()) {
            editor(selected(), null);
            return;
          }
          Task t = new Task();
          t.type = kind;
          t.title = val(e);
          t.category = categories.current();
          t.touch();
          selected().entries.put(t.id, t);
          pref.edit().remove("fold." + selected().id).apply();
          draft = "";
          filter = 0;
          getSystemService(InputMethodManager.class).hideSoftInputFromWindow(e.getWindowToken(), 0);
          commit();
          render(false);
        };
    TextView send = tool(R.drawable.i_arrow_right, "Save", solid ? on : accent, capture);
    touch(send, solid ? accent : mix(surface, accent, .13f), solid ? 10 : 15, capture);
    q.addView(send);
    e.setImeOptions(EditorInfo.IME_ACTION_DONE);
    e.setOnEditorActionListener(
        (v, a, key) -> {
          if (a == EditorInfo.IME_ACTION_DONE
              || key != null
                  && key.getKeyCode() == KeyEvent.KEYCODE_ENTER
                  && key.getAction() == 0) {
            capture.run();
            return true;
          }
          return false;
        });
  }

  boolean onDay(Task t, LocalDate date) {
    return Instant.ofEpochMilli(t.due).atZone(ZoneId.systemDefault()).toLocalDate().equals(date);
  }

  void drawList() {
    list.removeAllViews();
    List<Task> items = new ArrayList<>();
    Map<Task, Project> owners = new HashMap<>();
    for (Project p : book.projects)
      if (project.isEmpty() || p.id.equals(project))
        for (Task t : p.entries.values()) {
          if (t.gone || !categories.visible(t)) continue;
          if (tab == 2
              && (t.done
                  || t.due == 0
                  || dayFilter >= 0 && !onDay(t, LocalDate.now().plusDays(dayFilter)))) continue;
          if ((tab == 0 || folder())
              && (t.done != (filter == 5)
                  || filter == 4 && !t.pin
                  || filter > 0 && filter < 4 && !t.type.equals(kinds[filter - 1]))) continue;
          if (tab == 4
              && !(t.title + " " + t.body + " " + p.name + " " + t.type + " " + t.category)
                  .toLowerCase(Locale.ROOT)
                  .contains(query.trim().toLowerCase(Locale.ROOT))) continue;
          items.add(t);
          owners.put(t, p);
        }
    boolean due = tab == 2 || pref.getBoolean("dueSort", false);
    items.sort(
        (a, b) -> {
          if (tab != 2 && a.pin != b.pin) return a.pin ? -1 : 1;
          if (due && a.due != b.due)
            return Long.compare(
                a.due == 0 ? Long.MAX_VALUE : a.due, b.due == 0 ? Long.MAX_VALUE : b.due);
          return Long.compare(b.edit, a.edit);
        });
    boolean group = tab == 0 && project.isEmpty() && viewMode() == 2;
    gap(list, solid ? (group ? 4 : 12) : (group ? 10 : 19));
    if (group && (!items.isEmpty() || filter == 0)) {
      groups(items, owners);
      return;
    }
    if (items.isEmpty()) {
      if (tab == 2 && dateCount > 0) return;
      if (folder() && filter == 0) {
        list.addView(title("No entries yet", 18));
        note(list, "Use + to add an entry here.");
      } else if (tab == 0 && filter == 0) {
        list.addView(title("Quick start", 20));
        gap(list, 10);
        LinearLayout c = card(list);
        row(
            c,
            R.drawable.i_lightbulb,
            "Capture an idea",
            solid ? null : "Jot it down before it slips away",
            () -> {
              kind = "Idea";
              editor(selected(), null);
            });
        row(
            c,
            R.drawable.i_folder_plus,
            "Create a project",
            solid ? null : "Group related tasks and notes",
            () -> projectEditor(null));
        row(c, R.drawable.i_layout_grid, "Home view", views[viewMode()], this::viewSheet);
      } else {
        gap(list, 24);
        list.addView(
            title(
                tab == 2 ? "Nothing scheduled" : tab == 4 ? "No matches" : "Nothing here yet", 23));
        note(
            list,
            tab == 2
                ? "Tap + to set a reminder for "
                    + (dayFilter >= 0
                        ? LocalDate.now()
                            .plusDays(dayFilter)
                            .format(DateTimeFormatter.ofPattern("EEEE"))
                        : "a task or idea")
                    + "."
                : "Try a different view or add an entry.");
      }
      return;
    }
    list.addView(
        title(
            tab == 2
                ? "Reminders"
                : tab == 4
                    ? "Results"
                    : filter == 5
                        ? "Completed"
                        : due ? "By reminder" : folder() ? "Entries" : "Recently updated",
            solid ? 17 : 19));
    gap(list, 10);
    appendRows(items, owners, 0);
  }

  void appendRows(List<Task> items, Map<Task, Project> owners, int start) {
    int end = Math.min(items.size(), visibleRows);
    for (int i = start; i < end; i++) {
      Task t = items.get(i);
      entryRow(list, owners.get(t), t, viewMode() == 1, false);
    }
    if (end < items.size()) {
      TextView more =
          button(
              "Show more · " + (items.size() - end) + " left",
              R.drawable.i_chevron_down,
              false,
              null);
      touch(
          more,
          lift,
          16,
          () -> {
            list.removeView(more);
            visibleRows += 50;
            appendRows(items, owners, end);
          });
      list.addView(more);
    }
  }

  final String[] views = {"Cards", "Compact", "By project"};

  int viewMode() {
    return pref.getInt("view", pref.getBoolean("compact", false) ? 1 : 0);
  }

  void viewSheet() {
    LinearLayout l = panel("Home view");
    String[] hints = {
      "Details and note previews",
      "More entries on each screen",
      "Collapsible sections with project colors"
    };
    for (int i = 0; i < 3; i++) {
      int k = i;
      row(
          l,
          viewMode() == i ? R.drawable.i_circle_check : R.drawable.i_circle,
          views[i],
          hints[i],
          () -> {
            pref.edit().putInt("view", k).apply();
            close();
            render(true);
          });
    }
    show();
  }

  void accentSheet() {
    LinearLayout l = panel("Accent");
    for (int i = 0; i < accents.length; i++) {
      int k = i;
      LinearLayout r = box(true);
      pad(r, 4, 12);
      l.addView(r);
      View chip = new View(this);
      chip.setBackground(shape(colors[i], 14));
      r.addView(chip, lp(d(23), d(23)));
      gap(r, 14);
      r.addView(txt(accents[i], 16, ink, true), wt());
      if (i == hue) {
        ImageView check = new ImageView(this);
        check.setImageDrawable(icon(R.drawable.i_check, ink, 20));
        r.addView(check, lp(d(22), d(22)));
      }
      touch(
          r,
          0,
          12,
          () -> {
            pref.edit().putInt("accent", k).apply();
            close();
            palette();
            render(false);
          });
    }
    show();
  }

  final Set<String> expanded = new HashSet<>();

  void groups(List<Task> items, Map<Task, Project> owners) {
    LinkedHashMap<Project, List<Task>> by = new LinkedHashMap<>();
    for (Project p : book.projects) by.put(p, new ArrayList<>());
    for (Task t : items) by.get(owners.get(t)).add(t);
    LinearLayout titleRow = box(true);
    list.addView(titleRow);
    TextView projectsLabel = title("Projects", 19);
    fit(projectsLabel, 15, 19);
    titleRow.addView(projectsLabel, wt());
    gap(titleRow, 8);
    boolean any = false;
    for (Project p : book.projects)
      if (!by.get(p).isEmpty() && !pref.getBoolean("fold." + p.id, false)) any = true;
    boolean[] opened = {any};
    TextView all = txt(any ? "Collapse all" : "Expand all", 13, accent, true);
    pad(all, 6, 10);
    all.setMinHeight(d(45));
    touch(
        all,
        0,
        12,
        () -> {
          boolean fold = opened[0];
          SharedPreferences.Editor ed = pref.edit();
          for (Project p : book.projects)
            if (!by.get(p).isEmpty()) ed.putBoolean("fold." + p.id, fold);
          ed.apply();
          drawList();
          reveal(list);
        });
    if (!items.isEmpty()) titleRow.addView(all);
    gap(list, 5);
    for (Project p : book.projects) {
      List<Task> tasks = by.get(p);
      if (tasks.isEmpty() && filter != 0) continue;
      boolean closed = pref.getBoolean("fold." + p.id, false);
      LinearLayout section = box(false);
      section.setBackground(shape(surface, 19));
      list.addView(section);
      gap(list, solid ? 6 : 10);
      LinearLayout header = box(true);
      pad(header, solid ? 2 : 5, solid ? 0 : 5);
      section.addView(header);
      LinearLayout toggle = box(true);
      toggle.setMinimumHeight(d(44));
      header.addView(toggle, wt());
      gap(toggle, 10);
      ImageView folder = new ImageView(this);
      folder.setImageDrawable(icon(folderIcon(p), folderColor(p), 19));
      toggle.addView(folder, lp(d(20), d(20)));
      gap(toggle, 9);
      TextView name = txt(p.name, 16, ink, true);
      limit(name, 1);
      toggle.addView(name, wt());
      toggle.setOnLongClickListener(
          view -> {
            open(p);
            return true;
          });
      TextView count = txt("" + tasks.size(), 12, sub, true);
      pad(count, 9, 4);
      count.setBackground(shape(lift, 12));
      toggle.addView(count);
      gap(toggle, 8);
      ImageView chev = new ImageView(this);
      chev.setImageDrawable(
          icon(
              closed || tasks.isEmpty() ? R.drawable.i_chevron_right : R.drawable.i_chevron_down,
              sub,
              17));
      toggle.addView(chev, lp(d(18), d(18)));
      LinearLayout children = box(false);
      section.addView(children);
      Runnable fill =
          () -> {
            int max = expanded.contains(p.id) ? tasks.size() : Math.min(tasks.size(), 8);
            for (int i = 0; i < max; i++) {
              line(children);
              entryRow(children, p, tasks.get(i), true, true);
            }
            if (tasks.size() > 8) {
              TextView more =
                  txt(
                      max < tasks.size() ? "Show " + (tasks.size() - max) + " more" : "Show fewer",
                      14,
                      accent,
                      true);
              pad(more, 18, 14);
              touch(
                  more,
                  0,
                  14,
                  () -> {
                    if (!expanded.add(p.id)) expanded.remove(p.id);
                    children.removeAllViews();
                    drawList();
                  });
              children.addView(more);
            }
          };
      if (!closed) fill.run();
      touch(
          toggle,
          0,
          14,
          () -> {
            if (tasks.isEmpty()) {
              open(p);
              return;
            }
            boolean hide = children.getChildCount() > 0;
            pref.edit().putBoolean("fold." + p.id, hide).apply();
            opened[0] = false;
            for (Project other : book.projects)
              if (!by.get(other).isEmpty() && !pref.getBoolean("fold." + other.id, false)) {
                opened[0] = true;
                break;
              }
            all.setText(opened[0] ? "Collapse all" : "Expand all");
            motion.fold(list);
            if (hide) children.removeAllViews();
            else {
              fill.run();
              reveal(children);
            }
            chev.setImageDrawable(
                icon(hide ? R.drawable.i_chevron_right : R.drawable.i_chevron_down, sub, 17));
          });
      header.addView(tool(R.drawable.i_plus, "Add to " + p.name, sub, () -> editor(p, null)));
    }
  }

  void entryRow(LinearLayout parent, Project p, Task t, boolean small, boolean grouped) {
    LinearLayout c = box(true);
    pad(c, solid ? 2 : 5, solid ? (small ? 0 : 7) : (small ? 4 : 10));
    touch(c, grouped ? 0 : surface, 16, () -> editor(p, t));
    parent.addView(c, lp(W, H));
    if (!grouped) gap(parent, solid ? (small ? 3 : 6) : (small ? 5 : 9));
    int ic =
        t.done
            ? R.drawable.i_circle_check
            : t.type.equals("Task")
                ? R.drawable.i_circle
                : t.type.equals("Idea") ? R.drawable.i_lightbulb : R.drawable.i_file_text;
    c.addView(
        tool(
            ic,
            t.done ? "Reopen" : "Complete",
            inks.task(t.type, t.done, folderColor(p)),
            () -> toggle(p, t)));
    LinearLayout info = box(false);
    c.addView(info, wt());
    TextView label = txt(t.title, small ? 15 : 17, t.done ? sub : ink, true);
    limit(label, small && !roomyText() ? 1 : 2);
    if (t.done) label.setPaintFlags(label.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
    info.addView(label);
    if (!t.body.isEmpty() && !small) {
      gap(info, solid ? 2 : 5);
      TextView body = txt(t.body, 14, sub, false);
      limit(body, solid ? 1 : 2);
      info.addView(body);
    }
    boolean timed = t.due > 0 && !t.done;
    if ((!grouped && !folder()) || timed || !t.category.isEmpty()) {
      gap(info, solid ? (small ? 1 : 4) : (small ? 3 : 7));
      String meta = grouped || folder() ? "" : p.name;
      if (!t.category.isEmpty()) meta += (meta.isEmpty() ? "" : "  /  ") + t.category;
      if (timed) meta += (meta.isEmpty() ? "" : "   /   ") + date(t.due);
      TextView mt =
          txt(meta, 12, timed && t.due < System.currentTimeMillis() ? inks.danger : sub, false);
      limit(mt, small && !roomyText() ? 1 : 2);
      info.addView(mt);
    }
    c.addView(
        tool(
            t.pin ? R.drawable.i_pin : R.drawable.i_ellipsis,
            "Actions",
            t.pin ? inks.pin : sub,
            () -> taskOptions(p, t)));
    c.setOnLongClickListener(
        v -> {
          taskOptions(p, t);
          return true;
        });
  }

  void toggle(Project p, Task t) {
    t.done = !t.done;
    if (!t.done && t.due < System.currentTimeMillis()) t.due = 0;
    t.touch();
    Alarm.set(this, p, t);
    commit();
    render(false);
  }

  void taskOptions(Project p, Task t) {
    LinearLayout l = panel("Entry actions");
    row(l, R.drawable.i_square_pen, "Edit", null, () -> editor(p, t));
    tintedRow(
        l,
        R.drawable.i_circle_check,
        inks.done,
        t.done ? "Reopen" : "Mark done",
        null,
        () -> {
          close();
          toggle(p, t);
        });
    if (!t.done)
      tintedRow(
          l,
          R.drawable.i_timer,
          inks.original ? tones.inbox : inks.focus,
          "Focus on this",
          null,
          () -> {
            if (focusUI.f.active()) say("Finish or reset the current session first");
            else focusUI.link(t);
          });
    row(
        l,
        R.drawable.i_pin,
        t.pin ? "Unpin" : "Pin to top",
        null,
        () -> {
          t.pin = !t.pin;
          t.touch();
          close();
          commit();
          render(false);
        });
    row(
        l,
        R.drawable.i_share_2,
        "Share entry",
        "Choose details and reminders",
        () -> shareSelection(new LinkedHashSet<>(Collections.singletonList(t))));
    row(
        l,
        R.drawable.i_trash_2,
        "Delete",
        null,
        () ->
            confirm(
                "Delete entry?",
                p.code.isEmpty()
                    ? "Remove this entry and its reminder?"
                    : "This will delete the entry for everyone in the project.",
                "Delete",
                () -> {
                  t.erase();
                  Alarm.set(this, p, t);
                  commit();
                  render(false);
                }));
    show();
  }

  void editor(Project from, Task original) {
    boolean exists = original != null && from.entries.containsKey(original.id);
    Task t = original == null ? new Task() : original.copy();
    if (original == null) {
      t.type = kind;
      t.title = draft;
      t.category = categories.current();
    }
    if (!exists && tab == 2)
      t.due =
          dayFilter > 0
              ? LocalDate.now()
                  .plusDays(dayFilter)
                  .atTime(9, 0)
                  .atZone(ZoneId.systemDefault())
                  .toInstant()
                  .toEpochMilli()
              : System.currentTimeMillis() + 3600000;
    Project[] target = {from};
    long rev = t.edit;
    LinearLayout l = panel(exists ? "Edit entry" : "New entry");
    LinearLayout types = box(true);
    l.addView(types);
    Runnable redraw =
        new Runnable() {
          public void run() {
            types.removeAllViews();
            for (int i = 0; i < 3; i++) {
              int k = i;
              TextView b =
                  pill(
                      kinds[i],
                      marks[i],
                      t.type.equals(kinds[i]),
                      () -> {
                        if (t.type.equals(kinds[k])) return;
                        t.type = kinds[k];
                        run();
                        motion.pick(types.getChildAt(k * 2));
                      });
              b.setCompoundDrawables(null, null, null, null);
              pad(b, 4, 10);
              types.addView(b, wt());
              if (i < 2) gap(types, 6);
            }
          }
        };
    redraw.run();
    gap(l, solid ? 10 : 16);
    EditText title = field(solid ? "Title" : "What's on your mind?", t.title, 500, false);
    title.setTextSize(18);
    title.setTypeface(bold);
    l.addView(title);
    gap(l, 9);
    EditText body =
        field(
            solid ? "Details or links" : "Details, links or a prompt for Codex",
            t.body,
            30000,
            true);
    body.setMinLines(solid ? 2 : 3);
    body.setGravity(Gravity.TOP);
    l.addView(body);
    gap(l, 10);
    LinearLayout controls = box(false);
    l.addView(controls);
    Runnable refresh =
        new Runnable() {
          public void run() {
            controls.removeAllViews();
            tintedRow(
                controls,
                folderIcon(target[0]),
                folderColor(target[0]),
                target[0].name,
                target[0].code.isEmpty() ? "Project" : "Shared with collaborators",
                () -> {
                  String[] names = new String[book.projects.size() + 1];
                  int i = 0;
                  for (Project p : book.projects)
                    names[i++] = p.name + (p.code.isEmpty() ? "" : "  ·  Shared");
                  names[i] = "+ New project";
                  picker(
                      "Choose project",
                      names,
                      null,
                      index -> {
                        if (index == book.projects.size()) {
                          EditText input = field("Project name", "", 60, false);
                          new AlertDialog.Builder(MainActivity.this, dialogTheme())
                              .setTitle("New project")
                              .setView(input)
                              .setNegativeButton("Cancel", null)
                              .setPositiveButton(
                                  "Create",
                                  (x, y) -> {
                                    if (!validName(val(input), null)) {
                                      say("Use a unique project name");
                                      return;
                                    }
                                    Project added = new Project(val(input), 0);
                                    book.projects.add(added);
                                    Alarm.save();
                                    target[0] = added;
                                    t.category = "";
                                    run();
                                  })
                              .show();
                        } else {
                          if (target[0] != book.projects.get(index)) t.category = "";
                          target[0] = book.projects.get(index);
                          run();
                        }
                      });
                });
            tintedRow(
                controls,
                R.drawable.i_tag,
                inks.original ? tones.inbox : inks.action,
                t.category.isEmpty() ? "Subcategory" : t.category,
                t.category.isEmpty() ? null : "Subcategory",
                () -> categories.assign(target[0], t, this));
            row(
                controls,
                R.drawable.i_bell,
                t.due == 0 ? "Remind me" : date(t.due),
                null,
                () -> reminder(t, this));
            row(
                controls,
                R.drawable.i_pin,
                t.pin ? "Pinned" : "Pin to top",
                null,
                () -> {
                  t.pin = !t.pin;
                  run();
                });
          }
        };
    refresh.run();
    gap(l, 14);
    Runnable saveEntry =
        () -> {
          t.title = val(title);
          t.body = val(body);
          if (t.title.isEmpty() && t.body.isEmpty()) {
            title.setError("Add a title or a note");
            return;
          }
          if (t.title.isEmpty()) {
            String first = t.body.split("\n")[0];
            t.title = first.substring(0, Math.min(first.length(), 90));
          }
          if (t.due > 0
              && t.due <= System.currentTimeMillis()
              && (!exists || t.due != original.due)) {
            say("Choose a future reminder");
            return;
          }
          if (exists && (from.entries.get(t.id) == null || from.entries.get(t.id).edit != rev)) {
            say("Updated elsewhere. Reopen before editing.");
            return;
          }
          if (exists && target[0] != from) {
            original.erase();
            Alarm.set(this, from, original);
            t.id = Book.id();
          }
          t.touch();
          target[0].entries.put(t.id, t);
          if (!exists) pref.edit().remove("fold." + target[0].id).apply();
          Alarm.set(this, target[0], t);
          commit();
          if (!exists) draft = "";
          if (t.due > 0 && !Alarm.enabled(this)) allow();
          if (folder() && target[0] == from) {
            if (!categories.visible(t)) categories.selected = t.category;
            close();
            if (!exists) filter = 0;
            render(false);
          } else if (tab == 0 && project.isEmpty() && viewMode() == 2) {
            close();
            filter = 0;
            render(false);
          } else if (tab == 4 && exists) {
            close();
            render(false);
          } else if (tab == 2 && t.due > 0) go(2);
          else if (!project.isEmpty() || target[0] != from) open(target[0]);
          else go(0);
        };
    if (!solid)
      l.addView(
          button(exists ? "Save changes" : "Save entry", R.drawable.i_check, true, saveEntry));
    LinearLayout top = (LinearLayout) l.getChildAt(0);
    if (solid) {
      TextView save = txt("Save", 15, on, true);
      pad(save, 14, 8);
      save.setGravity(Gravity.CENTER);
      save.setMinHeight(d(40));
      touch(save, accent, 10, saveEntry);
      top.addView(save, 1);
    } else top.addView(tool(R.drawable.i_check, "Save entry", accent, saveEntry), 1);
    show();
    if (!exists && t.title.isEmpty()) focus(title);
  }

  void allow() {
    if (Build.VERSION.SDK_INT >= 33
        && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != 0)
      requestPermissions(new String[] {android.Manifest.permission.POST_NOTIFICATIONS}, 1);
    else
      startActivity(
          new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
              .putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName()));
  }

  public void onRequestPermissionsResult(int n, String[] p, int[] result) {
    super.onRequestPermissionsResult(n, p, result);
    if (!Alarm.enabled(this)) say("Notifications are off. Enable them in Settings.");
    else {
      Alarm.restore(this);
      PlannerAlarm.restore(this, false);
    }
    reminders.refresh();
  }

  void picker(String label, String[] names, int[] icons, java.util.function.IntConsumer pick) {
    Dialog popup =
        new Dialog(
            this,
            dark
                ? android.R.style.Theme_Material_Dialog_NoActionBar
                : android.R.style.Theme_Material_Light_Dialog_NoActionBar);
    ScrollView sc = new ScrollView(this);
    LinearLayout l = box(false);
    pad(l, 18, 12);
    sc.setBackground(shape(surface, 25));
    sc.setClipToOutline(true);
    sc.addView(l);
    LinearLayout header = box(true);
    header.addView(title(label, 22), wt());
    header.addView(tool(R.drawable.i_x, "Cancel", sub, popup::dismiss));
    l.addView(header);
    for (int i = 0; i < names.length; i++) {
      int k = i;
      Project p = icons == null && i < names.length - 1 ? book.projects.get(i) : null;
      int id = icons != null ? icons[i] : p == null ? R.drawable.i_plus : folderIcon(p);
      tintedRow(
          l,
          id,
          p == null ? symbolColor(id) : folderColor(p),
          names[i],
          null,
          () -> {
            popup.dismiss();
            pick.accept(k);
          });
    }
    popup.setContentView(sc);
    Window w = popup.getWindow();
    w.setBackgroundDrawable(new ColorDrawable(0));
    w.setDimAmount(.55f);
    w.setWindowAnimations(PageMotion.enabled() ? R.style.NotchPicker : 0);
    popup.show();
    w.setLayout(Math.min(d(438), getResources().getDisplayMetrics().widthPixels - d(38)), H);
  }

  void reminder(Task t, Runnable refresh) {
    String[] options = {
      "In 10 minutes",
      "In 1 hour",
      "Tomorrow at 9 AM",
      "Next week at 9 AM",
      "Choose date & time",
      "Remove reminder"
    };
    picker(
        "Remind me",
        options,
        new int[] {
          R.drawable.i_timer,
          R.drawable.i_clock_3,
          R.drawable.i_sun,
          R.drawable.i_calendar_days,
          R.drawable.i_calendar_check_2,
          R.drawable.i_x
        },
        i -> {
          LocalDateTime now = LocalDateTime.now();
          LocalDateTime start =
              t.due == 0
                  ? now.plusHours(1)
                  : Instant.ofEpochMilli(t.due).atZone(ZoneId.systemDefault()).toLocalDateTime();
          if (i == 4) {
            new DatePickerDialog(
                    this,
                    dialogTheme(),
                    (dp, y, m, day) ->
                        new TimePickerDialog(
                                this,
                                dialogTheme(),
                                (tp, h, min) -> {
                                  long time =
                                      LocalDateTime.of(y, m + 1, day, h, min)
                                          .atZone(ZoneId.systemDefault())
                                          .toInstant()
                                          .toEpochMilli();
                                  if (time <= System.currentTimeMillis()) {
                                    say("Choose a future time");
                                    return;
                                  }
                                  t.due = time;
                                  refresh.run();
                                },
                                start.getHour(),
                                start.getMinute(),
                                android.text.format.DateFormat.is24HourFormat(this))
                            .show(),
                    start.getYear(),
                    start.getMonthValue() - 1,
                    start.getDayOfMonth())
                .show();
            return;
          }
          t.due =
              i == 5
                  ? 0
                  : i < 2
                      ? System.currentTimeMillis() + (i == 0 ? 600000 : 3600000)
                      : LocalDate.now()
                          .plusDays(i == 2 ? 1 : 7)
                          .atTime(9, 0)
                          .atZone(ZoneId.systemDefault())
                          .toInstant()
                          .toEpochMilli();
          refresh.run();
        });
  }

  boolean validName(String name, Project editing) {
    if (name.isEmpty()) return false;
    for (Project p : book.projects) if (p != editing && p.name.equalsIgnoreCase(name)) return false;
    return true;
  }

  void projects() {
    gap(page, 3);
    for (Project p : book.projects) {
      LinearLayout line = box(true);
      touch(line, surface, 20, () -> open(p));
      pad(line, solid ? 3 : 6, solid ? 5 : 9);
      line.addView(tool(folderIcon(p), p.name, folderColor(p), () -> open(p)));
      gap(line, 6);
      LinearLayout detail = box(false);
      detail.addView(txt(p.name, 17, ink, true));
      gap(detail, 4);
      detail.addView(txt(summary(p), 13, sub, false));
      line.addView(detail, wt());
      line.addView(tool(R.drawable.i_ellipsis, "Project options", sub, () -> options(p)));
      page.addView(line, lp(W, H));
      gap(page, solid ? 6 : 10);
    }
    if (book.projects.size() == 1) note(page, "Tap + for a project or the link icon to join one.");
  }

  void projectEditor(Project p) {
    new ProjectStyle(this, p).edit();
  }

  void options(Project p) {
    LinearLayout l = panel("Project options");
    note(l, p.name + "  ·  " + summary(p));
    row(l, R.drawable.i_tag, "Subcategories", null, () -> categories.manage(p));
    boolean rename = p != book.inbox() && p.code.isEmpty();
    row(
        l,
        rename ? R.drawable.i_pencil : R.drawable.i_palette,
        rename ? "Edit project" : "Project appearance",
        rename ? "Name, icon and color" : "Icon and color",
        () -> projectEditor(p));
    if (p.code.isEmpty()) {
      row(
          l,
          R.drawable.i_users,
          "Share project",
          "Sync the whole project",
          () -> projectPicker(false, p));
    } else {
      row(l, R.drawable.i_link, "Invitation code", "Copy or share privately", () -> invite(p));
      row(
          l,
          R.drawable.i_refresh_cw,
          "Sync now",
          status,
          () -> {
            close();
            sync(p, p.code, true);
          });
      row(
          l,
          R.drawable.i_cloud,
          "Disconnect",
          "Keep a local copy",
          () ->
              confirm(
                  "Disconnect?",
                  "Others keep their copy. The previous code stays active for them.",
                  "Disconnect",
                  () -> {
                    if (running.contains(p.id)) {
                      say("Wait for sync to finish");
                      return;
                    }
                    for (Task t : p.entries.values())
                      getSystemService(AlarmManager.class)
                          .cancel(Alarm.pending(this, p, t, "fire"));
                    p.code = "";
                    p.id = Book.id();
                    TreeMap<String, Task> fresh = new TreeMap<>();
                    for (Task t : p.entries.values()) {
                      if (t.gone) continue;
                      t.id = Book.id();
                      fresh.put(t.id, t);
                    }
                    p.entries = fresh;
                    Alarm.save();
                    Alarm.restore(this);
                    go(1);
                  }));
    }
    row(
        l,
        R.drawable.i_list_checks,
        "Share selected entries",
        "Choose exactly what to send",
        () -> entryPicker(p, null));
    if (p != book.inbox())
      row(
          l,
          R.drawable.i_trash_2,
          "Remove from phone",
          "Removes this local project and its entries",
          () ->
              confirm(
                  "Remove this project?",
                  "Entries and reminders on this device will be removed. Shared copies remain"
                      + " online.",
                  "Remove project",
                  () -> {
                    if (running.contains(p.id)) {
                      say("Wait for sync to finish");
                      return;
                    }
                    for (Task t : p.entries.values()) {
                      t.erase();
                      Alarm.clear(this, t);
                    }
                    book.projects.remove(p);
                    Alarm.save();
                    Reminders.tasks(this);
                    go(1);
                  }));
    show();
  }

  boolean sharingBusy;

  void sharing() {
    LinearLayout l = panel("Share with a partner");
    row(
        l,
        R.drawable.i_list_checks,
        "Selected entries",
        "Make a shared copy or send as text",
        () -> entryPicker(null, null));
    row(
        l,
        R.drawable.i_layers_3,
        "Choose projects",
        "Sync one or more projects",
        () -> projectPicker(false, null));
    row(
        l,
        R.drawable.i_inbox,
        "Everything",
        "Review all current projects, including Inbox",
        () -> projectPicker(true, null));
    show();
  }

  void selectable(
      LinearLayout l,
      String title,
      String caption,
      int color,
      boolean checked,
      java.util.function.Consumer<Boolean> changed) {
    LinearLayout r = box(true);
    pad(r, 4, 11);
    r.setMinimumHeight(d(48));
    l.addView(r);
    ImageView check = new ImageView(this);
    r.addView(check, lp(d(23), d(23)));
    gap(r, 12);
    LinearLayout labels = box(false);
    r.addView(labels, wt());
    TextView text = txt(title, 15, ink, true);
    limit(text, 2);
    labels.addView(text);
    if (caption != null) {
      gap(labels, 3);
      TextView hint = txt(caption, 12, sub, false);
      limit(hint, 2);
      labels.addView(hint);
    }
    java.util.function.Consumer<Boolean> set =
        on -> {
          r.setSelected(on);
          r.setContentDescription(title + (on ? ", selected" : ", not selected"));
          check.setImageDrawable(
              icon(on ? R.drawable.i_circle_check : R.drawable.i_circle, on ? color : sub, 21));
        };
    set.accept(checked);
    touch(
        r,
        0,
        12,
        () -> {
          boolean value = !r.isSelected();
          set.accept(value);
          changed.accept(value);
        });
  }

  String names(List<Project> projects) {
    List<String> names = new ArrayList<>();
    for (Project p : projects) names.add(p.name);
    return String.join(", ", names);
  }

  void projectPicker(boolean all, Project initial) {
    LinearLayout l = panel(all ? "Share everything" : "Choose projects");
    LinkedHashSet<Project> selected = new LinkedHashSet<>();
    if (all) selected.addAll(book.projects);
    else if (initial != null) selected.add(initial);
    note(l, "Anyone with the code can edit current and future entries in the selected projects.");
    TextView next =
        button(
            "Review",
            R.drawable.i_arrow_right,
            true,
            () -> {
              if (selected.isEmpty()) {
                say("Choose at least one project");
                return;
              }
              List<Project> chosen = new ArrayList<>(selected);
              int total = 0;
              boolean reused = false;
              for (Project p : chosen) {
                total += Sharing.count(p);
                reused |= !p.code.isEmpty();
              }
              String detail =
                  names(chosen)
                      + "\n\n"
                      + total
                      + " entries, including details, completed items and reminders. New projects"
                      + " stay private."
                      + (selected.contains(book.inbox())
                          ? "\n\nInbox is included. New Home entries will also be shared."
                          : "")
                      + (reused ? "\n\nExisting project invitations stay active." : "");
              confirm("Allow editing?", detail, "Get invitation", () -> publish(chosen, false));
            });
    Runnable count = () -> next.setText("Review · " + selected.size() + " selected");
    count.run();
    l.addView(next);
    gap(l, 10);
    for (Project p : book.projects)
      selectable(
          l,
          p.name,
          summary(p),
          folderColor(p),
          selected.contains(p),
          on -> {
            if (on) selected.add(p);
            else selected.remove(p);
            count.run();
          });
    show();
  }

  void entryPicker(Project only, Task first) {
    LinearLayout l = panel("Share entries");
    LinkedHashSet<Task> selected = new LinkedHashSet<>();
    if (first != null) selected.add(first);
    EditText search = field("Search entries", "", 100, false);
    l.addView(search);
    gap(l, 10);
    TextView next =
        button(
            "Continue",
            R.drawable.i_arrow_right,
            true,
            () -> {
              if (selected.isEmpty()) {
                say("Choose at least one entry");
                return;
              }
              shareSelection(selected);
            });
    Runnable count = () -> next.setText("Continue · " + selected.size() + " selected");
    count.run();
    l.addView(next);
    gap(l, 10);
    LinearLayout results = box(false);
    l.addView(results);
    Runnable refresh =
        () -> {
          results.removeAllViews();
          String needle = val(search).toLowerCase(Locale.ROOT);
          for (Project p : book.projects) {
            if (only != null && only != p) continue;
            List<Task> candidates = new ArrayList<>(p.entries.values());
            candidates.sort((a, b) -> Long.compare(b.edit, a.edit));
            boolean head = false;
            for (Task t : candidates) {
              if (t.gone
                  || !needle.isEmpty()
                      && !(p.name + " " + t.title + " " + t.body)
                          .toLowerCase(Locale.ROOT)
                          .contains(needle)) continue;
              if (!head) {
                heading(results, p.name);
                head = true;
              }
              selectable(
                  results,
                  t.title,
                  t.type + (t.done ? " · Done" : t.due > 0 ? " · " + date(t.due) : ""),
                  folderColor(p),
                  selected.contains(t),
                  on -> {
                    if (on) selected.add(t);
                    else selected.remove(t);
                    count.run();
                  });
            }
          }
          if (results.getChildCount() == 0) note(results, "No matching entries");
        };
    watch(search, s -> refresh.run());
    refresh.run();
    show();
  }

  void shareSelection(LinkedHashSet<Task> selected) {
    LinearLayout l = panel("Share selection");
    boolean[] flags = {false, false};
    String name = "Shared entries";
    int index = 2;
    while (!validName(name, null)) name = "Shared entries " + index++;
    EditText title = field("Shared project name", name, 60, false);
    l.addView(title);
    gap(l, 8);
    selectable(
        l,
        "Include details",
        "Notes, links and subcategories",
        accent,
        flags[0],
        on -> flags[0] = on);
    selectable(
        l, "Include reminders", "Future reminders only", accent, flags[1], on -> flags[1] = on);
    note(
        l,
        "Shared copies sync separately. Originals stay in place. Including reminders can cause"
            + " duplicate alerts.");
    l.addView(
        button(
            selected.size() == 1 ? "Create shared copy" : "Share " + selected.size() + " entries",
            R.drawable.i_users,
            true,
            () -> {
              if (!validName(val(title), null)) {
                title.setError("Choose a unique name");
                return;
              }
              try {
                Project copy =
                    Sharing.collection(
                        val(title), selected, flags[0], flags[1], System.currentTimeMillis());
                confirm(
                    "Share copies?",
                    copy.name
                        + " · "
                        + Sharing.count(copy)
                        + " entries\nAnyone with the code can edit these copies.",
                    "Create invitation",
                    () -> publish(Collections.singletonList(copy), true));
              } catch (IllegalArgumentException ex) {
                say("Choose an available entry");
              }
            }));
    gap(l, 10);
    l.addView(
        button(
            "Send text once",
            R.drawable.i_send_horizontal,
            false,
            () -> {
              StringBuilder s = new StringBuilder();
              for (Task t : selected)
                if (!t.gone) {
                  if (s.length() > 0) s.append("\n\n");
                  s.append(t.done ? "✓ " : "").append(t.title);
                  if (flags[0] && !t.category.isEmpty()) s.append(" · ").append(t.category);
                  if (flags[0] && !t.body.isEmpty()) s.append("\n").append(t.body);
                  if (flags[1] && !t.done && t.due > System.currentTimeMillis())
                    s.append("\n")
                        .append(java.text.DateFormat.getDateTimeInstance().format(new Date(t.due)));
                }
              if (s.length() > 90000) {
                say("Selection too large for text. Use a project instead.");
                return;
              }
              if (s.length() > 0) shareText(s.toString());
            }));
    heading(l, "Included");
    for (Task t : selected) {
      TextView line = txt(t.title, 14, sub, false);
      limit(line, 2);
      pad(line, 2, 5);
      l.addView(line);
    }
    show();
  }

  void publish(List<Project> chosen, boolean copied) {
    if (sharingBusy) {
      say("An invitation is in progress");
      return;
    }
    if (chosen.size() > 80) {
      say("Choose up to 80 projects per invitation");
      return;
    }
    List<Project> copies = new ArrayList<>();
    List<String> codes = new ArrayList<>();
    for (Project p : chosen) {
      if (running.contains(p.id)) {
        say("Wait for sync to finish");
        return;
      }
      copies.add(p.copy());
      codes.add(p.code.isEmpty() ? Sync.code() : p.code);
    }
    for (Project p : chosen) running.add(p.id);
    sharingBusy = true;
    say("Preparing invitation…");
    Handler finish = new Handler(Looper.getMainLooper());
    new Thread(
            () -> {
              String failure = null;
              try {
                for (int i = 0; i < copies.size(); i++)
                  if (copies.get(i).code.isEmpty())
                    Sync.exchange(copies.get(i), codes.get(i), true);
              } catch (Exception e) {
                failure = e instanceof IOException ? e.getMessage() : "Could not create invitation";
              }
              String error = failure;
              finish.post(
                  () -> {
                    sharingBusy = false;
                    for (Project p : chosen) running.remove(p.id);
                    if (error != null) {
                      say(error);
                      return;
                    }
                    for (int i = 0; i < chosen.size(); i++) {
                      Project p = chosen.get(i);
                      p.code = codes.get(i);
                      if (copied) {
                        book.projects.add(p);
                        Reminders.tasks(this);
                      }
                    }
                    Alarm.save();
                    if (isDestroyed()) return;
                    queue();
                    render(false);
                    inviteCodes(
                        Sharing.pack(codes),
                        chosen.size() == 1 ? chosen.get(0).name : chosen.size() + " projects");
                  });
            },
            "Notch invitation")
        .start();
  }

  void invite(Project p) {
    inviteCodes(p.code, p.name);
  }

  void inviteCodes(String value, String name) {
    LinearLayout l = panel("Private invitation");
    sheet.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
    note(
        l,
        "In Projects, tap the link icon and paste this code. Anyone with the code can edit "
            + name
            + ".");
    TextView code = txt(value, value.length() > 32 ? 14 : 17, ink, true);
    code.setTextIsSelectable(true);
    pad(code, 6, 14);
    limit(code, 4);
    l.addView(code);
    l.addView(
        button(
            "Copy code",
            R.drawable.i_copy,
            true,
            () -> {
              ClipData clip = ClipData.newPlainText("Notch", value);
              if (Build.VERSION.SDK_INT >= 33) {
                PersistableBundle extras = new PersistableBundle();
                extras.putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true);
                clip.getDescription().setExtras(extras);
              }
              getSystemService(android.content.ClipboardManager.class).setPrimaryClip(clip);
              close();
              say("Copied");
            }));
    gap(l, 10);
    l.addView(button("Share code", R.drawable.i_share_2, false, () -> shareText(value)));
    show();
  }

  void join() {
    LinearLayout l = panel("Join by code");
    sheet.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
    EditText e = field("Paste invitation code", "", 4096, false);
    e.setInputType(
        InputType.TYPE_CLASS_TEXT
            | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
            | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
    l.addView(e);
    note(l, "Preview the shared projects before adding them. Your other entries stay private.");
    l.addView(
        button(
            "Preview invitation",
            R.drawable.i_users,
            true,
            () -> {
              List<String> codes;
              try {
                codes = Sharing.parse(val(e));
              } catch (Exception ex) {
                e.setError("Enter the full invitation code");
                return;
              }
              if (sharingBusy) {
                say("An invitation is in progress");
                return;
              }
              List<String> fresh = new ArrayList<>(codes);
              for (Project p : book.projects) fresh.remove(p.code);
              if (fresh.isEmpty()) {
                go(1);
                say("Already joined");
                return;
              }
              sharingBusy = true;
              close();
              say("Checking invitation…");
              new Thread(
                      () -> {
                        try {
                          List<Project> loaded = new ArrayList<>();
                          for (String code : fresh) loaded.add(Sync.exchange(null, code, false));
                          main.post(
                              () -> {
                                sharingBusy = false;
                                if (isDestroyed()) return;
                                int n = 0;
                                Set<String> ids = new HashSet<>();
                                for (Project p : loaded) {
                                  if (book.find(p.id) != null || !ids.add(p.id)) {
                                    say("A project is already saved locally");
                                    return;
                                  }
                                  n += Sharing.count(p);
                                }
                                Sharing.distinguish(book, loaded);
                                confirm(
                                    "Join "
                                        + loaded.size()
                                        + (loaded.size() == 1 ? " project?" : " projects?"),
                                    names(loaded)
                                        + "\n\n"
                                        + n
                                        + " entries. Changes sync both ways. Reminders will be"
                                        + " scheduled on this device.",
                                    "Join",
                                    () -> {
                                      for (Project p : loaded)
                                        if (book.find(p.id) != null) {
                                          say("Already joined");
                                          return;
                                        }
                                      book.projects.addAll(loaded);
                                      Alarm.save();
                                      Alarm.restore(this);
                                      if (loaded.size() == 1) open(loaded.get(0));
                                      else go(1);
                                    });
                              });
                        } catch (Exception ex) {
                          main.post(
                              () -> {
                                sharingBusy = false;
                                say("Could not load invitation. Check the code and connection.");
                              });
                        }
                      },
                      "Notch join")
                  .start();
            }));
    show();
    focus(e);
  }

  void shareText(String s) {
    startActivity(
        Intent.createChooser(
            new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, s),
            "Share via"));
  }

  void commit() {
    Alarm.save();
    queue();
  }

  boolean pending;

  void queue() {
    pending = true;
    main.removeCallbacks(poll);
    main.postDelayed(poll, 1200);
  }

  final Runnable poll =
      new Runnable() {
        public void run() {
          if (!visible) return;
          pending = false;
          for (Project p : new ArrayList<>(book.projects))
            if (!p.code.isEmpty()) sync(p, p.code, false);
          if (pref.getBoolean("autosync", true)) main.postDelayed(this, 120000);
        }
      };
  static final java.util.concurrent.ExecutorService network =
      java.util.concurrent.Executors.newFixedThreadPool(3);

  void sync(Project p, String code, boolean manual) {
    String key = p.id;
    if (!running.add(key)) {
      if (manual) say("Sync in progress");
      return;
    }
    if (manual) say("Syncing…");
    Project snapshot = p.copy();
    network.execute(
        () -> {
          try {
            Project remote = Sync.exchange(snapshot, code, false);
            main.post(
                () -> {
                  running.remove(key);
                  try {
                    Project here = book.find(remote.id);
                    if (here != p || !code.equals(here.code)) return;
                    Map<String, Task> old = new TreeMap<>(here.entries);
                    int n = here.merge(remote);
                    here.code = code;
                    for (Task task : here.entries.values())
                      if (old.get(task.id) != task) Alarm.clear(this, task);
                    if (n > 0) Reminders.tasks(this);
                    if (n > 0) Alarm.save();
                    status =
                        "Synced at "
                            + android.text.format.DateFormat.getTimeFormat(this).format(new Date());
                    if (remote.merge(here) > 0) queue();
                    if (isDestroyed()) return;
                    if ((n > 0 || manual) && visible && (sheet == null || !sheet.isShowing()))
                      render(false);
                    if (manual) say("Project synced");
                  } catch (Exception e) {
                    say("Could not merge project");
                  }
                });
          } catch (Exception e) {
            main.post(
                () -> {
                  running.remove(key);
                  status = "Pending · waiting to retry";
                  if (manual)
                    say(
                        e instanceof IOException
                            ? e.getMessage()
                            : "Unable to sync. Check your connection.");
                });
          }
        });
  }

  void pick(String key, String name, String[] names, int current) {
    choose(
        name,
        names,
        current,
        i -> {
          pref.edit().putInt(key, i).apply();
          palette();
          render(false);
        });
  }

  final String[] iconNames = {"Apricot", "Mint", "Sky", "Lilac", "Rose", "Honey", "Graphite"};
  final int[] launchIcons = {
    R.drawable.launcher,
    R.drawable.launcher_mint,
    R.drawable.launcher_sky,
    R.drawable.launcher_lilac,
    R.drawable.launcher_rose,
    R.drawable.launcher_honey,
    R.drawable.launcher_graphite
  };

  ComponentName launcher(int i) {
    return new ComponentName(
        this, getPackageName() + "." + (i == 0 ? "MainActivity" : "Icon" + iconNames[i]));
  }

  int currentIcon() {
    for (int i = 1; i < iconNames.length; i++)
      if (getPackageManager().getComponentEnabledSetting(launcher(i))
          == PackageManager.COMPONENT_ENABLED_STATE_ENABLED) return i;
    return 0;
  }

  void changeIcon(int selected) {
    PackageManager pm = getPackageManager();
    int yes = PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
        no = PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
        keep = PackageManager.DONT_KILL_APP;
    try {
      if (Build.VERSION.SDK_INT >= 33) {
        List<PackageManager.ComponentEnabledSetting> options = new ArrayList<>();
        for (int i = 0; i < iconNames.length; i++)
          options.add(
              new PackageManager.ComponentEnabledSetting(
                  launcher(i), i == selected ? yes : no, keep));
        pm.setComponentEnabledSettings(options);
      } else {
        pm.setComponentEnabledSetting(launcher(selected), yes, keep);
        for (int i = 0; i < iconNames.length; i++)
          if (i != selected) pm.setComponentEnabledSetting(launcher(i), no, keep);
      }
      say("Icon changed · allow a moment for your launcher");
    } catch (RuntimeException e) {
      say("Couldn’t change the launcher icon");
    }
    close();
    render(false);
  }

  void pickIcon() {
    LinearLayout l = panel("App icon");
    int selected = currentIcon();
    LinearLayout group = null;
    int columns =
        getResources().getConfiguration().screenWidthDp < 360
                || getResources().getConfiguration().fontScale > 1.15
            ? 3
            : 4;
    for (int i = 0; i < ((iconNames.length + columns - 1) / columns) * columns; i++) {
      if (i % columns == 0) {
        group = box(true);
        l.addView(group, lp(W, H));
        gap(l, 10);
      } else gap(group, 5);
      if (i >= iconNames.length) {
        group.addView(new Space(this), wt());
        continue;
      }
      int k = i;
      LinearLayout tile = box(false);
      tile.setGravity(Gravity.CENTER);
      pad(tile, 1, 11);
      ImageView preview = new ImageView(this);
      preview.setImageResource(launchIcons[i]);
      tile.addView(preview, lp(d(46), d(46)));
      gap(tile, 7);
      TextView caption = txt(iconNames[i], 12, i == selected ? on : ink, true);
      caption.setGravity(Gravity.CENTER);
      fit(caption, 10, 12);
      tile.addView(caption, lp(W, d(roomyText() ? 26 : 18)));
      tile.setContentDescription(iconNames[i] + (i == selected ? ", selected" : ""));
      tile.setSelected(i == selected);
      touch(
          tile,
          i == selected ? accent : lift,
          18,
          () -> {
            if (k == selected) close();
            else changeIcon(k);
          });
      group.addView(tile, wt());
    }
    note(l, "Independent of the theme. Some launchers move the shortcut when the icon changes.");
    show();
  }

  // Prepare only static controls once, after the first page has settled. Permission,
  // backup, timer and sync state must be read from the device when actually displayed.
  private LinearLayout preparedAppearance;
  private final Runnable prepareIdle = this::prepareAppearance;

  private void prepareAppearance() {
    if (!visible || tab != 0 || isFinishing() || isDestroyed() || recent.containsKey(3)) return;
    Looper.myQueue().addIdleHandler(
        () -> {
          if (visible && tab == 0 && hasWindowFocus() && sheet == null && draft.isEmpty()
              && !recent.containsKey(3) && !isFinishing() && !isDestroyed()) {
            preparedAppearance = appearanceControls();
          }
          return false;
        });
  }

  private LinearLayout appearanceControls() {
    LinearLayout page = box(false);
    new AppearanceUI(this).show(page);
    heading(page, "Capture");
    LinearLayout c = card(page);
    row(
        c,
        R.drawable.i_square_pen,
        "Default entry",
        pref.getString("default", "Task"),
        () ->
            choose(
                "Default entry",
                kinds,
                Arrays.asList(kinds).indexOf(kind),
                i -> {
                  kind = kinds[i];
                  pref.edit().putString("default", kind).apply();
                  render(false);
                }));
    row(c, R.drawable.i_layout_grid, "Home view", views[viewMode()], this::viewSheet);
    option(c, "dueSort", "Reminders first", "Prioritize upcoming items", false);
    return page;
  }

  void settings() {
    LinearLayout header = preparedAppearance;
    preparedAppearance = null;
    page.addView(header == null ? appearanceControls() : header, lp(W, H));
    heading(page, "Reminders");
    LinearLayout c = card(page);
    row(
        c,
        R.drawable.i_bell,
        "Notifications",
        Alarm.enabled(this) ? "Enabled" : "Tap to enable",
        reminders::channel);
    reminders.settings(c);
    heading(page, "Storage & sharing");
    c = card(page);
    row(
        c,
        R.drawable.i_users,
        "Shared projects",
        status.isEmpty() ? "Join or share with a private code" : status,
        () -> go(1));
    option(c, "autosync", "While open", "Check every two minutes", true);
    long last = pref.getLong("bgLast", 0);
    String detail =
        pref.getBoolean("bgFailed", false)
            ? "Couldn’t sync · will retry"
            : last == 0 ? "Checks about every 15 min" : "Last check " + date(last);
    option(
        c,
        "background",
        "Background sync",
        pref.getBoolean("background", true) ? detail : "Sync only while using Notch",
        true);
    note(
        page,
        "Android may delay background checks during sleep. Short-notice reminders can arrive"
            + " late.");
    heading(page, "Backups");
    c = card(page);
    row(
        c,
        R.drawable.i_archive,
        "Backup & restore",
        pref.getBoolean("backupFailed", false)
            ? "Local backup failed · check free space"
            : pref.getBoolean("snapshots", true)
                ? "Automatic copies on this phone"
                : "Manual backups only",
        this::backups);
    heading(page, "Notch");
    c = card(page);
    row(c, R.drawable.i_refresh_cw, "Check for updates", "Version " + Sync.VERSION, this::updates);
    row(c, R.drawable.i_info, "About Notch", "Guide, creator and GitHub", this::about);
  }

  void backups() {
    LinearLayout c = panel("Backup & restore");
    row(
        c,
        R.drawable.i_clock_3,
        "Automatic copies",
        pref.getBoolean("snapshots", true)
            ? "On · seven active days and the last edit"
            : "Off · tap to enable",
        () -> {
          boolean enabled = !pref.getBoolean("snapshots", true);
          pref.edit().putBoolean("snapshots", enabled).apply();
          if (enabled) Recovery.record(getApplicationContext(), "", book.encode(true));
          render(false);
          Recovery.io.execute(
              () ->
                  main.post(
                      () -> {
                        if (!isDestroyed()) backups();
                      }));
        });
    row(
        c,
        R.drawable.i_download,
        "Export backup",
        "Private JSON file without invitation codes",
        () ->
            startActivityForResult(
                new Intent(Intent.ACTION_CREATE_DOCUMENT)
                    .setType("application/json")
                    .addCategory(Intent.CATEGORY_OPENABLE)
                    .putExtra(Intent.EXTRA_TITLE, "Notch-" + LocalDate.now() + ".json"),
                1));
    row(
        c,
        R.drawable.i_upload,
        "Restore backup",
        "Import a separate local copy",
        () ->
            startActivityForResult(
                new Intent(Intent.ACTION_OPEN_DOCUMENT)
                    .setType("*/*")
                    .addCategory(Intent.CATEGORY_OPENABLE),
                2));
    note(
        c,
        "Export a file before changing phones or uninstalling. Files include readable notes and"
            + " dates. Focus history and invitation codes stay on this phone.");
    File[] files = Recovery.list(this);
    if (files.length > 0) {
      heading(c, "Restore a local copy");
      for (File f : files)
        row(
            c,
            R.drawable.i_archive,
            f.getName().startsWith("previous")
                ? "Before the last change"
                : f.getName().replace(".json", ""),
            date(f.lastModified()),
            () -> readBackup(() -> Recovery.read(f)));
      row(
          c,
          R.drawable.i_trash_2,
          "Clear recovery copies",
          "Leave current notes untouched",
          () ->
              confirm(
                  "Clear local copies?",
                  "This removes the recovery history on this device. Exported files stay intact.",
                  "Clear copies",
                  () ->
                      Recovery.io.execute(
                          () -> {
                            for (File f : Recovery.list(this))
                              new android.util.AtomicFile(f).delete();
                            main.post(
                                () -> {
                                  if (!isDestroyed()) backups();
                                });
                          })));
    }
    show();
  }

  void option(LinearLayout c, String key, String label, String desc, boolean fallback) {
    new AppearanceUI(this).toggle(c, key, label, desc, fallback);
  }

  void about() {
    LinearLayout l = panel("Notch  " + Sync.VERSION);
    note(
        l,
        "Capture ideas, tasks and notes. Tap the symbol beside the quick-entry field to switch"
            + " types. Hold the launcher icon for Quick capture, or send text here from another"
            + " app.");
    note(
        l,
        "Tap a title to edit it. Tap the left icon to finish it. Use Done to reopen it. Use + to"
            + " add details and a reminder.");
    note(
        l,
        "Use the grid on Home to change views. In Projects, tap the three dots to choose an icon"
            + " and color. The link icon lets you join a shared list.");
    note(
        l,
        "Choose a task below the timer. Tap the Pomo dial to set durations. Pause the stopwatch to"
            + " save a session with laps or reset to discard it. Tap the clock for history.");
    note(
        l,
        "Use + in Dates for birthdays, anniversaries, events and subscriptions. Select multiple"
            + " reminders and one local time. Upcoming includes the next seven days. February 29"
            + " repeats on February 28 in other years.");
    note(
        l,
        "Project codes allow editing from any network. Shared entries sync on open, after edits and"
            + " periodically in the background. Android may delay checks. Latest entry edit wins."
            + " Backups include readable notes and dates. Dates and focus history stay out of"
            + " shared projects.");
    row(l, R.drawable.i_github, "w-rakeeb", "Creator", () -> web("https://github.com/w-rakeeb"));
    row(
        l,
        R.drawable.i_arrow_up_right,
        "GitHub releases",
        "APK and release notes",
        () -> web(Sync.repo + "/releases"));
    row(
        l,
        R.drawable.i_github,
        "Android source",
        "GPL-3.0-only · No warranty",
        () -> web(Sync.repo + "/tree/main"));
    row(
        l,
        R.drawable.i_file_text,
        "License and credits",
        "Copyright © 2026 w-rakeeb",
        reminders::licenses);
    row(
        l,
        R.drawable.i_info,
        "Help and support",
        "Guides, issues and discussions",
        () -> web(Sync.repo + "/blob/main/SUPPORT.md"));
    note(l, "Lucide icons · Geist, Cal Sans, Inter and Instrument Serif");
    show();
  }

  void web(String url) {
    try {
      startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
    } catch (Exception e) {
      say("No browser installed");
    }
  }

  void updates() {
    say("Checking for updates…");
    new Thread(
            () -> {
              try {
                String tag = Sync.latest();
                main.post(
                    () -> {
                      if (isDestroyed()) return;
                      confirm(
                          Sync.newer(tag) ? "Update available" : "You’re up to date",
                          "Installed v" + Sync.VERSION + "  ·  Latest " + tag,
                          "View release",
                          () -> web(Sync.repo + "/releases/latest"));
                    });
              } catch (Exception e) {
                main.post(
                    () -> {
                      if (!isDestroyed())
                        confirm(
                            "Check unavailable",
                            "Check releases directly on GitHub.",
                            "Open releases",
                            () -> web(Sync.repo + "/releases"));
                    });
              }
            })
        .start();
  }

  protected void onActivityResult(int req, int res, Intent in) {
    super.onActivityResult(req, res, in);
    if (res != RESULT_OK || in == null || in.getData() == null) return;
    Uri uri = in.getData();
    if (req == 1) {
      String raw = book.encode(false);
      Recovery.io.execute(
          () -> {
            try (OutputStream out = getContentResolver().openOutputStream(uri, "wt")) {
              byte[] bytes = raw.getBytes(java.nio.charset.StandardCharsets.UTF_8);
              if (bytes.length > 64000000) throw new IOException();
              out.write(bytes);
            } catch (Exception e) {
              main.post(() -> say("Could not save this backup"));
              return;
            }
            main.post(() -> say("Backup saved"));
          });
    }
    if (req == 2)
      readBackup(
          () -> new Book(Sync.read(getContentResolver().openInputStream(uri), 64000000), false));
  }

  void readBackup(java.util.concurrent.Callable<Book> source) {
    Recovery.io.execute(
        () -> {
          try {
            Book backup = source.call();
            int total = 0;
            for (Project p : backup.projects)
              for (Task t : p.entries.values()) if (!t.gone) total++;
            boolean calendarOnly =
                total == 0 && backup.projects.size() == 1 && !backup.dates.isEmpty();
            String msg =
                calendarOnly
                    ? "Add "
                        + backup.dates.size()
                        + " dates and their reminder schedules? Existing date IDs will be skipped."
                        + " Your projects stay unchanged."
                    : total
                        + " entries across "
                        + backup.projects.size()
                        + " projects and "
                        + backup.dates.size()
                        + " dates. Existing date IDs are skipped. Restore as separate local copies."
                        + " Your current entries stay in place. Past reminders won’t fire.";
            main.post(
                () -> {
                  if (isDestroyed()) return;
                  confirm(
                      calendarOnly ? "Import dates?" : "Restore backup?",
                      msg,
                      calendarOnly ? "Import dates" : "Restore copies",
                      () -> {
                        int before = book.dates.size();
                        int n = book.importCopies(backup, System.currentTimeMillis());
                        Alarm.save();
                        Alarm.restore(this);
                        PlannerAlarm.restore(this, true);
                        if (calendarOnly) datesUI.reset();
                        go(calendarOnly ? 6 : 1);
                        say(
                            (calendarOnly ? "" : n + " entries and ")
                                + (book.dates.size() - before)
                                + " dates restored");
                      });
                });
          } catch (Exception e) {
            main.post(() -> say("Could not read this backup. Nothing changed."));
          }
        });
  }
}
