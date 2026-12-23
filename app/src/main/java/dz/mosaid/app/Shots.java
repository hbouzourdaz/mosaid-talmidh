package dz.mosaid.app;

import android.content.*;
import android.database.*;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import java.io.*;

/** يعطي تطبيق الكاميرا مكانًا واحدًا مؤقتًا ليكتب فيه الصورة */
public class Shots extends ContentProvider {
  static final Uri URI = Uri.parse("content://dz.mosaid.app.shots/shot.jpg");
  static File file(Context c) { return new File(c.getCacheDir(), "shot.jpg"); }
  @Override public boolean onCreate() { return true; }
  @Override public String getType(Uri u) { return "image/jpeg"; }
  @Override public ParcelFileDescriptor openFile(Uri u, String mode) throws FileNotFoundException {
    if (!URI.equals(u)) throw new FileNotFoundException();
    return ParcelFileDescriptor.open(file(getContext()), ParcelFileDescriptor.parseMode(mode));
  }
  @Override public Cursor query(Uri u, String[] p, String s, String[] a, String o) {
    MatrixCursor c = new MatrixCursor(new String[]{"_display_name", "_size"}); c.addRow(new Object[]{"shot.jpg", file(getContext()).length()}); return c;
  }
  @Override public Uri insert(Uri u, ContentValues v) { return null; }
  @Override public int delete(Uri u, String s, String[] a) { return 0; }
  @Override public int update(Uri u, ContentValues v, String s, String[] a) { return 0; }
}
