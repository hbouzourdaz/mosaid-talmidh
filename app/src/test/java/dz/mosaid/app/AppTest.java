package dz.mosaid.app;

import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;
import android.content.*;
import android.content.pm.PackageInstaller;
import android.net.Uri;
import android.os.Looper;
import android.webkit.*;
import java.io.*;
import java.time.Duration;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.util.ReflectionHelpers;
import org.robolectric.util.ReflectionHelpers.ClassParameter;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = {26, 34})
public class AppTest {
  private static final String MUST = "{\"must\":true,\"providers\":[],\"release\":{\"code\":99,\"name\":\"9.9\",\"file\":\"x.apk\",\"notes\":\"n\"}}";
  private void conf(String j) { RuntimeEnvironment.getApplication().getSharedPreferences("app", 0).edit().putString("conf", j).commit(); }
  private WebView web(MainActivity a) { return ReflectionHelpers.getField(a, "web"); }
  private static void settle(int sec) throws Exception { for (int i = 0; i < sec * 5; i++) { Thread.sleep(40); shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(200)); } }

  @Test public void opensAppEvenWithoutNetwork() throws Exception {
    ActivityController<MainActivity> c = Robolectric.buildActivity(MainActivity.class).setup(); settle(5);
    assertEquals("https://appassets.androidplatform.net/index.html", shadowOf(web(c.get())).getLastLoadedUrl());
    c.pause().resume().pause().stop().destroy();
  }
  @Test public void mandatoryUpdateBlocksApp() throws Exception {
    conf(MUST); MainActivity a = Robolectric.buildActivity(MainActivity.class).create().get();
    assertEquals("https://appassets.androidplatform.net/update.html", shadowOf(web(a)).getLastLoadedUrl());
    Object b = shadowOf(web(a)).getJavascriptInterface("Native");
    assertTrue(((MainActivity.Bridge) b).update().contains("9.9"));
  }
  @Test public void updateAsksForPermissionFirst() throws Exception {
    conf(MUST); MainActivity a = Robolectric.buildActivity(MainActivity.class).create().get();
    shadowOf(a.getPackageManager()).setCanRequestPackageInstalls(false);
    ReflectionHelpers.callInstanceMethod(a, "update");
    assertEquals("android.settings.MANAGE_UNKNOWN_APP_SOURCES", shadowOf(a).getNextStartedActivity().getAction());
  }
  @Test public void installCommitsSessionAndShowsSystemDialog() throws Exception {
    MainActivity a = Robolectric.buildActivity(MainActivity.class).create().get();
    File f = new File(a.getCacheDir(), "update.apk"); try (OutputStream o = new FileOutputStream(f)) { o.write(new byte[1000]); }
    ReflectionHelpers.callInstanceMethod(a, "install", ClassParameter.from(File.class, f)); assertFalse(f.exists());
    Intent confirm = new Intent("confirm");
    new Done().onReceive(a, new Intent().putExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_PENDING_USER_ACTION).putExtra(Intent.EXTRA_INTENT, confirm));
    assertEquals("confirm", shadowOf(a).getNextStartedActivity().getAction());
  }
  @Test public void servesBundledFilesOnly() throws Exception {
    MainActivity a = Robolectric.buildActivity(MainActivity.class).create().get();
    for (String p : new String[]{"/index.html", "/app.js", "/style.css", "/data/math.js", "/fonts.css"}) {
      WebResourceResponse r = ReflectionHelpers.callInstanceMethod(a, "asset", ClassParameter.from(String.class, p));
      assertTrue(p, r.getStatusCode() != 404 && r.getData().read() > 0);
    }
    WebResourceResponse r = ReflectionHelpers.callInstanceMethod(a, "asset", ClassParameter.from(String.class, "/../x")); assertEquals(404, r.getStatusCode());
  }
  @Test public void cameraAndPicker() throws Exception {
    MainActivity a = Robolectric.buildActivity(MainActivity.class).create().get(); Uri[][] got = new Uri[1][]; ValueCallback<Uri[]> cb = u -> got[0] = u;
    ReflectionHelpers.setField(a, "picked", cb); ReflectionHelpers.callInstanceMethod(a, "choose", ClassParameter.from(boolean.class, true));
    assertEquals("android.media.action.IMAGE_CAPTURE", shadowOf(a).getNextStartedActivity().getAction());
    try (OutputStream o = new FileOutputStream(Shots.file(a))) { o.write(5); }
    a.onActivityResult(2, -1, null); assertEquals(Shots.URI, got[0][0]);
    ReflectionHelpers.setField(a, "picked", cb); a.onActivityResult(1, 0, null); assertNull(got[0]);
  }
  @Test public void opensWebsite() {
    MainActivity a = Robolectric.buildActivity(MainActivity.class).create().get();
    ((MainActivity.Bridge) shadowOf(web(a)).getJavascriptInterface("Native")).site(); shadowOf(Looper.getMainLooper()).idle();
    assertEquals(MainActivity.SITE, shadowOf(a).getNextStartedActivity().getDataString());
  }
  @Test public void builtinKeysReadable() {
    org.junit.Assume.assumeFalse("no secrets.properties", BuildConfig.K_GEMINI.isEmpty());
    assertTrue(MainActivity.open(BuildConfig.K_GEMINI).startsWith("AQ.")); assertTrue(MainActivity.open(BuildConfig.K_GROQ).startsWith("gsk_"));
  }
}
