// SPDX-License-Identifier: GPL-3.0-only
package com.wrakeeb.notch;

import android.content.*;
import android.util.AtomicFile;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.*;

// All file writes run in order. Device-only restore points never contain sharing codes.
final class Recovery {
  static final ExecutorService io = Executors.newSingleThreadExecutor();

  static File folder(Context c) {
    return new File(c.getFilesDir(), "recovery");
  }

  static File[] list(Context c) {
    File[] files = folder(c).listFiles((dir, n) -> n.endsWith(".json"));
    if (files == null) return new File[0];
    Arrays.sort(files, (a, b) -> Long.compare(b.lastModified(), a.lastModified()));
    return files;
  }

  static void write(File file, String raw) throws IOException {
    AtomicFile dest = new AtomicFile(file);
    FileOutputStream out = dest.startWrite();
    try {
      out.write(raw.getBytes(StandardCharsets.UTF_8));
      dest.finishWrite(out);
    } catch (IOException e) {
      dest.failWrite(out);
      throw e;
    }
  }

  static Book read(File f) throws Exception {
    return new Book(Sync.read(new AtomicFile(f).openRead(), 64000000), false);
  }

  static void record(Context c, String before, String after) {
    if (!Alarm.prefs.getBoolean("snapshots", true) || before.equals(after)) return;
    String today = LocalDate.now() + ".json";
    io.execute(
        () -> {
          try {
            File dir = folder(c);
            if (!dir.isDirectory() && !dir.mkdirs()) throw new IOException();
            if (!before.isEmpty())
              write(new File(dir, "previous.json"), new Book(before, true).encode(false));
            write(new File(dir, today), new Book(after, true).encode(false));
            int count = 0;
            for (File f : list(c))
              if (!f.getName().equals("previous.json") && ++count > 7) new AtomicFile(f).delete();
            Alarm.prefs.edit().putBoolean("backupFailed", false).apply();
          } catch (Exception e) {
            Alarm.prefs.edit().putBoolean("backupFailed", true).apply();
          }
        });
  }
}
