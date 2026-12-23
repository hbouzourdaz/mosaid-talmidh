package dz.mosaid.app;

import android.content.*;

/** نتيجة التثبيت من النظام. مستقبل غير مكشوف لبقية التطبيقات. */
public class Done extends BroadcastReceiver {
  static MainActivity to;
  @Override public void onReceive(Context c, Intent i) { if (to != null) to.installed(i); }
}
