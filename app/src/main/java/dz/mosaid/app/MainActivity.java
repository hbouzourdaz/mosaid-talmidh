package dz.mosaid.app;

import android.app.*;
import android.content.*;
import android.content.pm.PackageInstaller;
import android.net.Uri;
import android.os.*;
import android.provider.*;
import android.util.Base64;
import android.webkit.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;
import org.json.*;

public class MainActivity extends Activity {
  private static final String HOST = "appassets.androidplatform.net", HOME = "https://" + HOST + "/";
  static final String SITE = "https://hbouzourdaz.github.io/mosaid-talmidh/";
  private static final int PICK = 1, SHOT = 2;
  private final ExecutorService bg = Executors.newCachedThreadPool();
  private final Handler ui = new Handler(Looper.getMainLooper());
  private WebView web; private SharedPreferences prefs; private volatile Conf conf;
  private ValueCallback<Uri[]> picked; private String page = ""; private long checked; private boolean waitPerm, updating;

  @Override protected void onCreate(Bundle b) {
    super.onCreate(b); Done.to = this;
    prefs = getSharedPreferences("app", MODE_PRIVATE); conf = new Conf(prefs.getString("conf", Conf.DEFAULT), BuildConfig.VERSION_CODE);
    web = new WebView(this); web.setBackgroundColor(getColor(R.color.deep)); setContentView(web);
    WebSettings s = web.getSettings(); s.setJavaScriptEnabled(true); s.setDomStorageEnabled(true); s.setAllowFileAccess(false); s.setAllowContentAccess(true); s.setTextZoom(100);
    web.addJavascriptInterface(new Bridge(), "Native");
    web.setWebViewClient(new WebViewClient() {
      @Override public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) { return HOST.equals(r.getUrl().getHost()) ? asset(r.getUrl().getPath()) : "blob".equals(r.getUrl().getScheme()) || "data".equals(r.getUrl().getScheme()) ? null : none(); }
      @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) { return !HOST.equals(r.getUrl().getHost()); }
      @Override public boolean onRenderProcessGone(WebView v, RenderProcessGoneDetail d) { gone(); return true; }
    });
    web.setWebChromeClient(new WebChromeClient() {
      @Override public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams p) { if (picked != null) picked.onReceiveValue(null); picked = cb; choose(p.isCaptureEnabled()); return true; }
    });
    if (conf.must()) show("update.html");
    else { check(false); ui.postDelayed(() -> { if (page.isEmpty()) show("index.html"); }, 3500); } // لا ننتظر الشبكة أكثر من ذلك
  }

  /** توقف محرك العرض (نقص ذاكرة غالبًا): نعيد الفتح مرة، وإن تكرر نشرح الحل بدل حلقة لا تنتهي */
  private static long lastGone;
  private void gone() {
    long now = SystemClock.elapsedRealtime(); boolean again = lastGone > 0 && now - lastGone < 60_000; lastGone = now;
    if (!again) { recreate(); return; }
    new AlertDialog.Builder(this).setMessage("توقف عرض التطبيق. أغلق التطبيقات المفتوحة وحدّث «Android System WebView» من Google Play، ثم أعد المحاولة.").setCancelable(false)
      .setPositiveButton("أعد المحاولة", (d, w) -> recreate()).setNegativeButton("إغلاق", (d, w) -> finish()).show();
  }

  private void show(String p) { if (page.equals(p)) return; page = p; web.clearHistory(); web.loadUrl(HOME + p); }

  /** يسأل لوحة التحكم عن المزودين والإصدار. دون إنترنت تبقى آخر إعدادات محفوظة سارية. */
  private void check(boolean say) {
    checked = SystemClock.elapsedRealtime();
    bg.execute(() -> {
      boolean ok = false;
      try { String j = Conf.fetch(BuildConfig.API, BuildConfig.API_KEY, BuildConfig.VERSION_CODE); if (!j.equals(prefs.getString("conf", null))) { prefs.edit().putString("conf", j).apply(); Ai.forget(); } conf = new Conf(j, BuildConfig.VERSION_CODE); ok = true; } catch (Exception e) { }
      final boolean got = ok;
      ui.post(() -> {
        if (isDestroyed()) return;
        if (conf.must()) { show("update.html"); return; }
        if (page.equals("update.html") && conf.release() == null) { page = ""; }
        boolean fresh = page.isEmpty(); show("index.html");
        if (say || (!fresh && conf.release() != null)) js("window.onUpdate&&onUpdate(" + info(got) + "," + say + ")");
      });
    });
  }
  private JSONObject info(boolean ok) {
    JSONObject r = conf.release();
    try { return new JSONObject().put("ok", ok).put("mine", BuildConfig.VERSION_NAME).put("must", conf.must()).put("name", r == null ? JSONObject.NULL : r.optString("name")).put("notes", r == null ? "" : r.optString("notes")); } catch (JSONException e) { return new JSONObject(); }
  }
  private void js(String code) { ui.post(() -> { if (!isDestroyed()) web.evaluateJavascript(code, null); }); }

  private static WebResourceResponse none() { return new WebResourceResponse("text/plain", "utf-8", 404, "Not Found", null, new ByteArrayInputStream(new byte[0])); }
  private WebResourceResponse asset(String path) {
    String p = path == null || path.equals("/") ? "index.html" : path.substring(1), e = p.substring(p.lastIndexOf('.') + 1);
    String t = e.equals("html") ? "text/html" : e.equals("js") ? "text/javascript" : e.equals("css") ? "text/css" : e.equals("woff2") ? "font/woff2" : "application/octet-stream";
    try { return new WebResourceResponse(t, e.equals("woff2") ? null : "utf-8", getAssets().open(p)); } catch (IOException x) { return none(); }
  }

  /* ---- الصور ---- */
  private void choose(boolean camera) {
    try {
      if (camera) {
        Shots.file(this).delete();
        Intent i = new Intent(MediaStore.ACTION_IMAGE_CAPTURE).putExtra(MediaStore.EXTRA_OUTPUT, Shots.URI).addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_READ_URI_PERMISSION);
        i.setClipData(ClipData.newRawUri("", Shots.URI)); startActivityForResult(i, SHOT);
      } else startActivityForResult(new Intent(Intent.ACTION_GET_CONTENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE), PICK);
    } catch (ActivityNotFoundException e) { if (camera) choose(false); else give(null); }
  }
  private void give(Uri u) { if (picked != null) picked.onReceiveValue(u == null ? null : new Uri[]{u}); picked = null; }
  @Override protected void onActivityResult(int q, int r, Intent d) {
    super.onActivityResult(q, r, d);
    if (q == SHOT) give(r == RESULT_OK && Shots.file(this).length() > 0 ? Shots.URI : null);
    if (q == PICK) give(r == RESULT_OK && d != null ? d.getData() : null);
  }

  /* ---- التحديث ---- */
  private void state(String s, int p) { js("window.onInstall&&onInstall('" + s + "'," + p + ")"); }
  private void update() {
    JSONObject r = conf.release(); if (r == null || updating) return;
    if (!getPackageManager().canRequestPackageInstalls()) {
      waitPerm = true; state("perm", 0);
      try { startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + getPackageName()))); } catch (ActivityNotFoundException e) { state("fail", 0); }
      return;
    }
    updating = true; state("down", 0);
    bg.execute(() -> {
      File f = new File(getCacheDir(), "update.apk");
      try { Conf.download(BuildConfig.API, r, f, p -> state("down", p)); state("install", 100); install(f); }
      catch (Exception e) { state("fail", 0); }
      finally { updating = false; }
    });
  }
  private void install(File f) throws IOException {
    PackageInstaller pi = getPackageManager().getPackageInstaller(); PackageInstaller.SessionParams sp = new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
    sp.setAppPackageName(getPackageName()); sp.setSize(f.length()); int id = pi.createSession(sp);
    try (PackageInstaller.Session s = pi.openSession(id)) {
      try (InputStream i = new FileInputStream(f); OutputStream o = s.openWrite("app", 0, f.length())) { byte[] b = new byte[65536]; int n; while ((n = i.read(b)) > 0) o.write(b, 0, n); s.fsync(o); }
      PendingIntent p = PendingIntent.getBroadcast(this, id, new Intent(this, Done.class), PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 31 ? PendingIntent.FLAG_MUTABLE : 0));
      s.commit(p.getIntentSender());
    }
    f.delete();
  }
  @SuppressWarnings("deprecation")
  void installed(Intent i) {
    int st = i.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE);
    if (st == PackageInstaller.STATUS_PENDING_USER_ACTION) { Intent c = i.getParcelableExtra(Intent.EXTRA_INTENT); if (c != null) startActivity(c); }
    else if (st != PackageInstaller.STATUS_SUCCESS) state(st == PackageInstaller.STATUS_FAILURE_ABORTED ? "stop" : "bad", 0);
  }

  @Override protected void onResume() {
    super.onResume(); web.onResume();
    if (waitPerm) { waitPerm = false; if (getPackageManager().canRequestPackageInstalls()) update(); else state("stop", 0); }
    else if (checked > 0 && SystemClock.elapsedRealtime() - checked > 300_000 || conf.must() && checked == 0) check(false);
  }
  @Override protected void onPause() { super.onPause(); web.onPause(); }
  @Override protected void onDestroy() { if (Done.to == this) Done.to = null; bg.shutdownNow(); ((android.view.ViewGroup) web.getParent()).removeView(web); web.destroy(); super.onDestroy(); }
  @SuppressWarnings("deprecation")
  @Override public void onBackPressed() {
    if (!page.equals("index.html")) { finish(); return; }
    web.evaluateJavascript("window.onBack?onBack():false", v -> { if (!"true".equals(v)) finish(); });
  }

  static String open(String s) { byte[] b = Base64.decode(s, Base64.DEFAULT); for (int i = 0; i < b.length; i++) b[i] ^= (byte) (0x5A + i * 7); return new String(b, StandardCharsets.UTF_8); }

  final class Bridge {
    @JavascriptInterface public String version() { return BuildConfig.VERSION_NAME; }
    @JavascriptInterface public String update() { return info(true).toString(); }
    @JavascriptInterface public void check() { ui.post(() -> MainActivity.this.check(true)); }
    @JavascriptInterface public void install() { ui.post(MainActivity.this::update); }
    @JavascriptInterface public void copy(String t) { ui.post(() -> ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("", t))); }
    @JavascriptInterface public void site() { ui.post(() -> { try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(SITE))); } catch (ActivityNotFoundException e) { copy(SITE); } }); }
    @JavascriptInterface public void share(String t) { ui.post(() -> startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, t), null))); }
    @JavascriptInterface public void ask(int id, String json) {
      bg.execute(() -> {
        JSONObject r = new JSONObject();
        try {
          try {
            if (conf.must()) throw new Ai.Fail("update", "");
            JSONObject q = new JSONObject(json); Map<String, String> k = new HashMap<>(); k.put("gemini", open(BuildConfig.K_GEMINI)); k.put("groq", open(BuildConfig.K_GROQ));
            Ai.Reply a = Ai.run(conf.providers(), k, q.getJSONArray("msgs"), Ai.str(q, "img"), t -> js("onAi(" + id + "," + JSONObject.quote(t) + ")"));
            r.put("text", a.text).put("truncated", a.cut);
          } catch (Ai.Fail f) { r.put("code", f.code); }
        } catch (Exception e) { try { r.put("code", "unavailable"); } catch (JSONException x) { } }
        js("onAi(" + id + ",null," + r + ")");
      });
    }
  }
}
