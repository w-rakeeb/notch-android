// SPDX-License-Identifier: GPL-3.0-only
package com.wrakeeb.notch;

import static com.wrakeeb.notch.Book.*;
import static java.nio.charset.StandardCharsets.UTF_8;

import java.io.*;
import java.net.*;
import java.security.*;
import java.util.*;
import javax.crypto.*;
import javax.crypto.spec.*;
import org.json.*;

final class Sync {
  static final String endpoint = "https://notch-project-sync.vercel.app/api/sync",
      repo = "https://github.com/w-rakeeb/notch-android";
  static final SecureRandom random = new SecureRandom();

  static byte[] bytes(int count) {
    byte[] b = new byte[count];
    random.nextBytes(b);
    return b;
  }

  static String hex(byte[] b) {
    StringBuilder s = new StringBuilder();
    for (byte x : b) s.append(String.format(Locale.ROOT, "%02x", x));
    return s.toString();
  }

  static String code() {
    return hex(bytes(16));
  }

  static byte[] hash(String s) throws Exception {
    return MessageDigest.getInstance("SHA-256").digest(s.getBytes(UTF_8));
  }

  static String seal(String code, String text) throws Exception {
    byte[] iv = bytes(12);
    Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
    c.init(
        Cipher.ENCRYPT_MODE,
        new SecretKeySpec(hash("data:" + code), "AES"),
        new GCMParameterSpec(128, iv));
    ByteArrayOutputStream b = new ByteArrayOutputStream();
    b.write(iv);
    b.write(c.doFinal(text.getBytes(UTF_8)));
    if (b.size() > 196608) throw new IOException("Project too large. Split it before syncing.");
    return Base64.getEncoder().encodeToString(b.toByteArray());
  }

  static String open(String code, String value) throws Exception {
    byte[] b = Base64.getDecoder().decode(value);
    Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
    c.init(
        Cipher.DECRYPT_MODE,
        new SecretKeySpec(hash("data:" + code), "AES"),
        new GCMParameterSpec(128, b, 0, 12));
    return new String(c.doFinal(b, 12, b.length - 12), UTF_8);
  }

  static String read(InputStream in, int max) throws IOException {
    try (InputStream input = in;
        ByteArrayOutputStream out = new ByteArrayOutputStream()) {
      byte[] buf = new byte[8192];
      int n;
      while ((n = input.read(buf)) != -1) {
        if (out.size() + n > max) throw new IOException("File too large");
        out.write(buf, 0, n);
      }
      return out.toString("UTF-8");
    }
  }

  static JSONObject request(String url, JSONObject q) throws Exception {
    HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
    try {
      conn.setInstanceFollowRedirects(false);
      conn.setConnectTimeout(9000);
      conn.setReadTimeout(30000);
      conn.setRequestProperty("User-Agent", "Notch-Android");
      if (q != null) {
        conn.setRequestMethod("POST");
        conn.setRequestProperty("Content-Type", "application/json");
        conn.setDoOutput(true);
        try (OutputStream out = conn.getOutputStream()) {
          out.write(q.toString().getBytes(UTF_8));
        }
      }
      int status = conn.getResponseCode();
      if (status == 409) return null;
      if (status != 200) throw new IOException("Service unavailable (" + status + ")");
      return new JSONObject(read(conn.getInputStream(), 420000));
    } finally {
      conn.disconnect();
    }
  }

  static boolean releaseTag(String tag) {
    return tag != null && tag.matches("v[0-9]{1,8}[.][0-9]{1,8}[.][0-9]{1,8}");
  }

  static String releaseLocation(String location) throws IOException {
    String prefix = repo + "/releases/tag/";
    if (location != null && location.startsWith(prefix)) {
      String tag = location.substring(prefix.length());
      if (releaseTag(tag)) return tag;
    }
    throw new IOException("Unrecognized release link");
  }

  // Resolve only the official GitHub tag. Never follow a server-supplied URL.
  static String latest() throws Exception {
    try {
      HttpURLConnection link =
          (HttpURLConnection) new URL(repo + "/releases/latest").openConnection();
      try {
        link.setInstanceFollowRedirects(false);
        link.setUseCaches(false);
        link.setRequestMethod("HEAD");
        link.setRequestProperty("User-Agent", "Notch-Android");
        link.setConnectTimeout(5000);
        link.setReadTimeout(5000);
        int response = link.getResponseCode();
        if (response == 301
            || response == 302
            || response == 303
            || response == 307
            || response == 308) return releaseLocation(link.getHeaderField("Location"));
      } finally {
        link.disconnect();
      }
    } catch (IOException unavailable) {
      // Some networks drop HEAD requests. Keep the public API as a fallback.
    }
    String tag =
        request("https://api.github.com/repos/w-rakeeb/notch-android/releases/latest", null)
            .getString("tag_name");
    if (!releaseTag(tag)) throw new IOException("Unrecognized release");
    return tag;
  }

  static final String VERSION = "1.4.3";

  static boolean newer(String tag) {
    if (!releaseTag(tag)) return false;
    String[] v = tag.substring(1).split("[.]");
    for (int i = 0; i < 3; i++) {
      int d = Integer.parseInt(v[i]) - Integer.parseInt(VERSION.split("[.]")[i]);
      if (d != 0) return d > 0;
    }
    return false;
  }

  static Project exchange(Project local, String code, boolean create) throws Exception {
    String key = hex(hash("room:" + code));
    for (int i = 0; i < 3; i++) {
      JSONObject q = new JSONObject().put("Key", key);
      JSONObject r = request(endpoint, q);
      Project p;
      if (!r.isNull("Data")) {
        p = new Project(new JSONObject(open(code, r.getString("Data"))));
        if (local == null || p.merge(local) == 0) {
          p.code = code;
          return p;
        }
      } else {
        if (!create || local == null) throw new IOException("No project found. Check the code.");
        p = local.copy();
      }
      if (request(
              endpoint,
              q.put("Base", r.getString("Rev")).put("Data", seal(code, p.json().toString())))
          != null) {
        p.code = code;
        return p;
      }
    }
    throw new IOException("Another edit just arrived. Sync again.");
  }
}
