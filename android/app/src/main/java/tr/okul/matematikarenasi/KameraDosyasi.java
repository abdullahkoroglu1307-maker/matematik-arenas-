package tr.okul.matematikarenasi;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;

import java.io.File;
import java.io.FileNotFoundException;

/**
 * Kamerayla çekilen kâğıt fotoğrafını uygulamanın geçici klasöründe tutar (galeriye eklemez).
 * Yalnızca cache/kamera klasöründeki dosyalara erişim verir; dışarıya kapalıdır (exported=false).
 */
public class KameraDosyasi extends ContentProvider {
    static final String YETKI = "tr.okul.matematikarenasi.kamera";

    static Uri uri(File f) { return Uri.parse("content://" + YETKI + "/" + f.getName()); }

    static boolean dolu(Context c, Uri u) {
        File f = dosya(c, u);
        return f != null && f.exists() && f.length() > 0;
    }

    private static File dosya(Context c, Uri u) {
        String ad = u.getLastPathSegment();
        if (ad == null || ad.contains("/") || ad.contains("..")) return null;
        return new File(new File(c.getCacheDir(), "kamera"), ad);
    }

    @Override public boolean onCreate() {
        // eski geçici fotoğrafları temizle
        File k = new File(getContext().getCacheDir(), "kamera");
        File[] L = k.listFiles();
        if (L != null) for (File f : L) if (System.currentTimeMillis() - f.lastModified() > 86400000L) //noinspection ResultOfMethodCallIgnored
            f.delete();
        return true;
    }

    @Override public ParcelFileDescriptor openFile(Uri u, String mode) throws FileNotFoundException {
        File f = dosya(getContext(), u);
        if (f == null) throw new FileNotFoundException();
        //noinspection ResultOfMethodCallIgnored
        f.getParentFile().mkdirs();
        return ParcelFileDescriptor.open(f, ParcelFileDescriptor.parseMode(mode.contains("w") ? "rwt" : "r") | (mode.contains("w") ? ParcelFileDescriptor.MODE_CREATE : 0));
    }

    @Override public String getType(Uri u) { return "image/jpeg"; }

    @Override public Cursor query(Uri u, String[] p, String s, String[] a, String o) {
        File f = dosya(getContext(), u);
        MatrixCursor c = new MatrixCursor(new String[]{OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE});
        if (f != null) c.addRow(new Object[]{f.getName(), f.length()});
        return c;
    }

    @Override public Uri insert(Uri u, ContentValues v) { return null; }
    @Override public int delete(Uri u, String s, String[] a) { return 0; }
    @Override public int update(Uri u, ContentValues v, String s, String[] a) { return 0; }
}
