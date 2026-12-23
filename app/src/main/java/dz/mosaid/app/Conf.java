package dz.mosaid.app;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import org.json.*;

/** إعدادات تصل من لوحة التحكم: المزودون وآخر إصدار. لا يعتمد على أندرويد. */
final class Conf {
  static final String DEFAULT = "{\"must\":false,\"release\":null,\"providers\":["
    + "{\"name\":\"Gemini\",\"kind\":\"gemini\",\"base_url\":\"https://generativelanguage.googleapis.com/v1beta\",\"model\":\"gemini-2.5-flash\",\"vision\":true,\"builtin\":\"gemini\"},"
    + "{\"name\":\"Gemini Lite\",\"kind\":\"gemini\",\"base_url\":\"https://generativelanguage.googleapis.com/v1beta\",\"model\":\"gemini-flash-lite-latest\",\"vision\":true,\"builtin\":\"gemini\"},"
    + "{\"name\":\"Groq\",\"kind\":\"openai\",\"base_url\":\"https://api.groq.com/openai/v1\",\"model\":\"qwen/qwen3.8-27b\",\"vision\":true,\"builtin\":\"groq\"},"
    + "{\"name\":\"Groq text\",\"kind\":\"openai\",\"base_url\":\"https://api.groq.com/openai/v1\",\"model\":\"openai/gpt-oss-120b\",\"vision\":false,\"builtin\":\"groq\"}]}";
  interface Bar { void at(int percent); }

  final JSONObject o; final int mine;
  Conf(String json, int mine) {
    JSONObject x; this.mine = mine;
    try { x = new JSONObject(json); if (x.optJSONArray("providers") == null) throw new JSONException(""); } catch (Exception e) { try { x = new JSONObject(DEFAULT); } catch (JSONException z) { throw new IllegalStateException(z); } }
    o = x;
  }
  JSONArray providers() { JSONArray a = o.optJSONArray("providers"); return a.length() > 0 ? a : new Conf(DEFAULT, mine).providers(); }
  /** الإصدار الجديد، أو null إن كان هذا الهاتف محدثًا (حتى لو كانت الإعدادات المحفوظة قديمة) */
  JSONObject release() { JSONObject r = o.optJSONObject("release"); return r != null && r.optInt("code") > mine ? r : null; }
  boolean must() { return release() != null && o.optBoolean("must"); }

  static String fetch(String api, String key, int v) throws IOException {
    HttpURLConnection c = (HttpURLConnection) new URL(api + "/rest/v1/rpc/app_config").openConnection();
    try {
      c.setConnectTimeout(8000); c.setReadTimeout(8000); c.setRequestMethod("POST"); c.setDoOutput(true);
      c.setRequestProperty("apikey", key); c.setRequestProperty("Content-Type", "application/json");
      try (OutputStream s = c.getOutputStream()) { s.write(("{\"v\":" + v + "}").getBytes(StandardCharsets.UTF_8)); }
      if (c.getResponseCode() != 200) throw new IOException("HTTP " + c.getResponseCode());
      ByteArrayOutputStream b = new ByteArrayOutputStream(); byte[] f = new byte[8192]; int n;
      try (InputStream i = c.getInputStream()) { while ((n = i.read(f)) > 0) b.write(f, 0, n); }
      String s = b.toString("UTF-8"); try { new JSONObject(s).getJSONArray("providers"); } catch (JSONException e) { throw new IOException("bad config"); }
      return s;
    } finally { c.disconnect(); }
  }

  static void download(String api, JSONObject r, File to, Bar bar) throws IOException {
    String file = r.optString("file"); if (!file.matches("[A-Za-z0-9._-]+\\.apk")) throw new IOException("file name");
    HttpURLConnection c = (HttpURLConnection) new URL(api + "/storage/v1/object/public/apk/" + file + "?v=" + r.optInt("code")).openConnection();
    try {
      c.setConnectTimeout(15000); c.setReadTimeout(30000); if (c.getResponseCode() != 200) throw new IOException("HTTP " + c.getResponseCode());
      long all = c.getContentLengthLong(), got = 0; int n, p = -1; byte[] f = new byte[65536];
      MessageDigest d; try { d = MessageDigest.getInstance("SHA-256"); } catch (Exception e) { throw new IOException(e); }
      try (InputStream i = c.getInputStream(); OutputStream s = new FileOutputStream(to)) {
        while ((n = i.read(f)) > 0) { s.write(f, 0, n); d.update(f, 0, n); got += n; int q = all > 0 ? (int) (got * 100 / all) : 0; if (q != p) bar.at(p = q); }
      }
      if (all > 0 && got != all) throw new IOException("incomplete");
      StringBuilder h = new StringBuilder(); for (byte x : d.digest()) h.append(String.format(java.util.Locale.ROOT, "%02x", x));
      String want = Ai.str(r, "sha256"); if (want != null && !want.equals(h.toString())) { to.delete(); throw new IOException("sha256"); }
    } finally { c.disconnect(); }
  }
}
