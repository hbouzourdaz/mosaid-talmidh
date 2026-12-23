package dz.mosaid.app;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.json.*;

/** يجرب المزودين بالترتيب: إن نفد رصيد أحدهم أو تعطل انتقل إلى التالي. لا يعتمد على أندرويد حتى يمكن اختباره. */
final class Ai {
  interface Out { void text(String full); }
  static final class Fail extends Exception { final String code; Fail(String c, String m) { super(m); code = c; } }
  static final class Reply { final String text, provider; final boolean cut; Reply(String t, String p, boolean c) { text = t; provider = p; cut = c; } }

  /** مزود نفد رصيده يُتخطى مدة قصيرة بدل إضاعة وقت التلميذ في كل سؤال */
  private static final Map<String, Long> rest = new HashMap<>();
  static void forget() { synchronized (rest) { rest.clear(); } }

  static Reply run(JSONArray providers, Map<String, String> builtin, JSONArray msgs, String img, Out out) throws Fail {
    List<JSONObject> now = new ArrayList<>(), later = new ArrayList<>();
    for (int i = 0; i < providers.length(); i++) {
      JSONObject p = providers.optJSONObject(i);
      if (p == null || (img != null && !p.optBoolean("vision"))) continue;
      Long t; synchronized (rest) { t = rest.get(id(p)); }
      (t != null && t > System.currentTimeMillis() ? later : now).add(p);
    }
    now.addAll(later);
    Fail last = new Fail("unavailable", "no provider"); boolean quota = false;
    for (JSONObject p : now) {
      String key = str(p, "key"); if (key == null) key = builtin.get(p.optString("builtin"));
      if (key == null || key.isEmpty()) continue;
      try { return call(p, key, msgs, img, out); }
      catch (Fail f) {
        if (f.code.equals("blocked")) throw f;
        if (f.code.equals("rate_limited")) quota = true;
        if (!f.code.equals("offline")) { synchronized (rest) { rest.put(id(p), System.currentTimeMillis() + 120_000); } }
        last = f;
      }
    }
    throw quota ? new Fail("rate_limited", last.getMessage()) : last;
  }

  private static String id(JSONObject p) { return p.optString("base_url") + '|' + p.optString("model") + '|' + p.optString("key"); }
  static String str(JSONObject o, String k) { return o.isNull(k) || o.optString(k).trim().isEmpty() ? null : o.optString(k).trim(); }

  private static Reply call(JSONObject p, String key, JSONArray msgs, String img, Out out) throws Fail {
    boolean gem = "gemini".equals(p.optString("kind")); String base = p.optString("base_url").replaceAll("/+$", ""), name = p.optString("name");
    if (!base.startsWith("https://")) throw new Fail("unavailable", name + ": base_url");
    StringBuilder sb = new StringBuilder(); boolean cut = false; HttpURLConnection c = null;
    try {
      c = (HttpURLConnection) new URL(gem ? base + "/models/" + p.optString("model") + ":streamGenerateContent?alt=sse" : base + "/chat/completions").openConnection();
      c.setConnectTimeout(10_000); c.setReadTimeout(18_000); c.setRequestMethod("POST"); c.setDoOutput(true); c.setInstanceFollowRedirects(false);
      c.setRequestProperty("Content-Type", "application/json"); c.setRequestProperty("User-Agent", "mosaid-app");
      if (gem) c.setRequestProperty("x-goog-api-key", key); else c.setRequestProperty("Authorization", "Bearer " + key);
      byte[] b = (gem ? gemini(msgs, img) : openai(p.optString("model"), msgs, img)).toString().getBytes(StandardCharsets.UTF_8);
      c.setFixedLengthStreamingMode(b.length);
      try (OutputStream o = c.getOutputStream()) { o.write(b); }
      int s = c.getResponseCode();
      if (s != 200) throw new Fail(s == 429 || s == 402 ? "rate_limited" : "unavailable", name + ": HTTP " + s);
      c.setReadTimeout(30_000); long shown = 0; String line;
      try (BufferedReader r = new BufferedReader(new InputStreamReader(c.getInputStream(), StandardCharsets.UTF_8))) {
        while ((line = r.readLine()) != null) {
          if (!line.startsWith("data:")) continue;
          String d = line.substring(5).trim(); if (d.isEmpty() || d.equals("[DONE]")) continue;
          JSONObject j = new JSONObject(d); String fin;
          if (j.has("error")) throw new IOException("stream error");
          if (gem) {
            JSONObject fb = j.optJSONObject("promptFeedback"); if (fb != null && str(fb, "blockReason") != null) throw new Fail("blocked", name);
            JSONObject k = first(j, "candidates"); if (k == null) continue;
            JSONObject ct = k.optJSONObject("content"); JSONArray ps = ct == null ? null : ct.optJSONArray("parts");
            for (int i = 0; ps != null && i < ps.length(); i++) { JSONObject q = ps.optJSONObject(i); if (q != null && !q.optBoolean("thought")) sb.append(q.optString("text")); }
            fin = str(k, "finishReason");
          } else {
            JSONObject k = first(j, "choices"); if (k == null) continue;
            JSONObject dl = k.optJSONObject("delta"); if (dl != null && !dl.isNull("content")) sb.append(dl.optString("content"));
            fin = str(k, "finish_reason");
          }
          if (fin != null) {
            if (fin.equals("MAX_TOKENS") || fin.equals("length")) cut = true;
            if (fin.equals("SAFETY") || fin.equals("PROHIBITED_CONTENT") || fin.equals("content_filter")) throw new Fail("blocked", name);
          }
          if (sb.length() > 0 && System.currentTimeMillis() - shown > 90) { shown = System.currentTimeMillis(); out.text(clean(sb)); }
        }
      }
    } catch (IOException | JSONException e) {
      if (sb.length() < 40) throw new Fail(e instanceof UnknownHostException || e instanceof ConnectException ? "offline" : "unavailable", name + ": " + e.getClass().getSimpleName());
      cut = true; // وصل جزء مفيد ثم انقطع الاتصال
    } finally { if (c != null) c.disconnect(); }
    String t = clean(sb); if (t.isEmpty()) throw new Fail("unavailable", name + ": empty");
    return new Reply(t, name, cut);
  }

  /** بعض النماذج تكتب تفكيرها بين وسمي think قبل الجواب */
  static String clean(CharSequence s) { return s.toString().replaceAll("(?s)<think>.*?(</think>|$)", "").trim(); }
  private static JSONObject first(JSONObject j, String k) { JSONArray a = j.optJSONArray(k); return a == null ? null : a.optJSONObject(0); }

  private static JSONObject gemini(JSONArray msgs, String img) throws JSONException {
    JSONArray cs = new JSONArray(); boolean put = false;
    for (int i = 0; i < msgs.length(); i++) {
      JSONObject m = msgs.getJSONObject(i); boolean u = m.getString("role").equals("user"); JSONArray ps = new JSONArray();
      if (u && !put && img != null) { put = true; ps.put(new JSONObject().put("inline_data", new JSONObject().put("mime_type", "image/jpeg").put("data", img))); }
      cs.put(new JSONObject().put("role", u ? "user" : "model").put("parts", ps.put(new JSONObject().put("text", m.getString("content")))));
    }
    JSONArray safe = new JSONArray();
    for (String c : new String[]{"HARASSMENT", "HATE_SPEECH", "SEXUALLY_EXPLICIT", "DANGEROUS_CONTENT"}) safe.put(new JSONObject().put("category", "HARM_CATEGORY_" + c).put("threshold", "BLOCK_MEDIUM_AND_ABOVE"));
    return new JSONObject().put("contents", cs).put("safetySettings", safe).put("generationConfig", new JSONObject().put("maxOutputTokens", 8192));
  }

  private static JSONObject openai(String model, JSONArray msgs, String img) throws JSONException {
    JSONArray ms = new JSONArray(); boolean put = false;
    for (int i = 0; i < msgs.length(); i++) {
      JSONObject m = msgs.getJSONObject(i); boolean u = m.getString("role").equals("user"); Object ct = m.getString("content");
      if (u && !put && img != null) { put = true; ct = new JSONArray().put(new JSONObject().put("type", "text").put("text", ct)).put(new JSONObject().put("type", "image_url").put("image_url", new JSONObject().put("url", "data:image/jpeg;base64," + img))); }
      ms.put(new JSONObject().put("role", u ? "user" : "assistant").put("content", ct));
    }
    return new JSONObject().put("model", model).put("messages", ms).put("stream", true).put("max_tokens", 4096);
  }
}
