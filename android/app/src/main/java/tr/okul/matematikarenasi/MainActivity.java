package tr.okul.matematikarenasi;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.print.PrintAttributes;
import android.print.PrintManager;
import android.provider.MediaStore;
import android.text.InputType;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.webkit.CookieManager;
import android.webkit.JavascriptInterface;
import android.webkit.PermissionRequest;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.Toast;

import java.io.File;
import java.util.regex.Pattern;

/**
 * Matematik Arenası — Android kabuğu.
 * Apps Script web uygulamasının adresini tam ekran açar. Arayüz o adresten geldiği için
 * Apps Script'te "Yeni sürüm" dağıtıldığında uygulama kendiliğinden güncellenir.
 */
public class MainActivity extends Activity {

    private static final int DOSYA_SEC = 41, KAMERA_IZNI = 42;
    private static final Pattern GECERLI = Pattern.compile("^https://script\\.google\\.com/(a/[^/]+/)?macros/s/[A-Za-z0-9_-]+/(exec|dev).*");
    private static final Pattern GOOGLE = Pattern.compile("^https://([a-z0-9-]+\\.)*(google\\.com|googleusercontent\\.com|gstatic\\.com|googleapis\\.com)(/.*)?$", Pattern.CASE_INSENSITIVE);

    private WebView web;
    private ValueCallback<Uri[]> dosyaCb;
    private Uri kameraUri;
    private PermissionRequest bekleyenIzin;
    private WebChromeClient.FileChooserParams bekleyenSecici;
    private static final int SECICI_IZNI = 43;
    private boolean hataSayfasi = false;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Window w = getWindow();
        w.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);      // ders sırasında ekran kararmasın
        w.setStatusBarColor(Color.BLACK);

        web = new WebView(this);
        web.setBackgroundColor(Color.parseColor("#0f172a"));
        FrameLayout kok = new FrameLayout(this);
        kok.addView(web, new FrameLayout.LayoutParams(-1, -1));
        setContentView(kok);
        tamEkran();

        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setAllowFileAccess(false);
        s.setSupportZoom(false);                 // sayfa kendi yakınlaştırmasını yapar; tüm ekran büyümez
        s.setBuiltInZoomControls(false);
        s.setDisplayZoomControls(false);
        s.setUseWideViewPort(true);
        s.setLoadWithOverviewMode(true);
        s.setTextZoom(100);
        s.setSupportMultipleWindows(false);      // yeni pencere açan bağlantılar aynı ekranda açılır
        s.setUserAgentString(s.getUserAgentString() + " MatematikArenasiApp/1");

        CookieManager cm = CookieManager.getInstance();
        cm.setAcceptCookie(true);
        cm.setAcceptThirdPartyCookies(web, true); // Apps Script içeriği googleusercontent çerçevesinde çalışır

        // Uzun basınca çıkan seçim / "kopyala-paylaş" menüleri: yazı kutuları dışında kapalı
        web.setHapticFeedbackEnabled(false);
        web.setOnLongClickListener(v -> {
            WebView.HitTestResult h = web.getHitTestResult();
            return h == null || h.getType() != WebView.HitTestResult.EDIT_TEXT_TYPE;
        });

        web.addJavascriptInterface(new Kopru(), "ArenaApp");
        web.setWebViewClient(new Istemci());
        web.setWebChromeClient(new Krom());

        web.clearCache(true);                    // her açılışta en yeni dağıtım yüklensin
        if (b != null) web.restoreState(b);
        else anaSayfa();
    }

    private SharedPreferences ayar() { return getSharedPreferences("arena", MODE_PRIVATE); }

    private String adres() {
        String a = ayar().getString("url", "");
        if (a == null || a.isEmpty()) a = getString(R.string.default_url);
        return a == null ? "" : a.trim();
    }

    private void anaSayfa() {
        String a = adres();
        hataSayfasi = false;
        if (GECERLI.matcher(a).matches()) web.loadUrl(a);
        else adresSor(true);
    }

    private void adresSor(boolean zorunlu) {
        final EditText e = new EditText(this);
        e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        e.setHint("https://script.google.com/macros/s/…/exec");
        e.setText(adres());
        e.setSingleLine(true);
        int p = (int) (20 * getResources().getDisplayMetrics().density);
        FrameLayout f = new FrameLayout(this);
        f.setPadding(p, p / 2, p, 0);
        f.addView(e);
        AlertDialog.Builder d = new AlertDialog.Builder(this)
                .setTitle("Matematik Arenası adresi")
                .setMessage("Apps Script → Dağıt → Dağıtımları yönet'teki /exec ile biten web uygulaması adresini yapıştırın.")
                .setView(f)
                .setCancelable(!zorunlu)
                .setPositiveButton("Kaydet ve aç", null);
        if (!zorunlu) d.setNegativeButton("Vazgeç", null);
        final AlertDialog dlg = d.create();
        dlg.setOnShowListener(x -> dlg.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String u = e.getText().toString().trim();
            if (!GECERLI.matcher(u).matches()) { e.setError("Adres https://script.google.com/macros/s/…/exec biçiminde olmalı"); return; }
            ayar().edit().putString("url", u).apply();
            dlg.dismiss();
            hataSayfasi = false;
            web.loadUrl(u);
        }));
        dlg.show();
    }

    private void tamEkran() {
        if (Build.VERSION.SDK_INT >= 30) {
            WindowInsetsController c = getWindow().getInsetsController();
            if (c != null) {
                c.hide(WindowInsets.Type.statusBars() | WindowInsets.Type.navigationBars());
                c.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            }
        } else {
            getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                    | View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN);
        }
    }

    @Override
    public void onWindowFocusChanged(boolean f) { super.onWindowFocusChanged(f); if (f) tamEkran(); }

    @Override
    protected void onSaveInstanceState(Bundle o) { super.onSaveInstanceState(o); web.saveState(o); }

    @Override
    protected void onResume() { super.onResume(); web.onResume(); }

    @Override
    protected void onPause() { web.onPause(); CookieManager.getInstance().flush(); super.onPause(); }

    /** Geri tuşu: önce sayfa içinde geri; en başta küçük bir menü (yanlışlıkla çıkış olmasın) */
    @Override
    public void onBackPressed() {
        if (!hataSayfasi && web.canGoBack()) { web.goBack(); return; }
        new AlertDialog.Builder(this)
                .setTitle("Matematik Arenası")
                .setItems(new String[]{"Yenile", "Adresi değiştir", "Uygulamadan çık"}, (d, i) -> {
                    if (i == 0) { web.clearCache(true); anaSayfa(); }
                    else if (i == 1) adresSor(false);
                    else finish();
                })
                .setNegativeButton("Vazgeç", null)
                .show();
    }

    /* ---------- Sayfa gezinme ve hata ---------- */
    private class Istemci extends WebViewClient {
        @Override
        public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
            String u = r.getUrl().toString();
            if (GOOGLE.matcher(u).matches()) return false;          // Google / Apps Script uygulama içinde
            if (u.startsWith("http:") || u.startsWith("https:") || u.startsWith("mailto:") || u.startsWith("intent:")) {
                try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(u))); } catch (Exception e) { /* yok say */ }
                return true;
            }
            return true;
        }

        @Override
        public void onReceivedError(WebView v, WebResourceRequest r, WebResourceError e) {
            if (!r.isForMainFrame()) return;
            hataSayfasi = true;
            String html = "<html><head><meta name=viewport content='width=device-width,initial-scale=1'><style>"
                    + "body{margin:0;min-height:100vh;display:flex;align-items:center;justify-content:center;background:#0f172a;color:#fff;font:18px sans-serif;text-align:center}"
                    + "button{font:inherit;font-weight:bold;padding:14px 28px;border:0;border-radius:12px;background:#facc15;color:#1e293b}</style></head>"
                    + "<body><div><h2>İnternete bağlanılamadı</h2><p>Bağlantıyı kontrol edip tekrar deneyin.</p>"
                    + "<button onclick='ArenaApp.yenile()'>Tekrar dene</button></div></body></html>";
            v.loadDataWithBaseURL(null, html, "text/html", "utf-8", null);
        }
    }

    /* ---------- Dosya seçme / kamera / izinler ---------- */
    private static boolean resimMi(WebChromeClient.FileChooserParams p) {
        String[] tur = p.getAcceptTypes();
        if (tur == null || tur.length == 0) return true;
        for (String t : tur) if (t == null || t.isEmpty() || t.startsWith("image") || t.equals("*/*")) return true;
        return false;
    }

    private void seciciAc(WebChromeClient.FileChooserParams p) {
        Intent sec;
        try { sec = p.createIntent(); } catch (Exception e) { sec = new Intent(Intent.ACTION_GET_CONTENT).setType("*/*"); }
        sec.addCategory(Intent.CATEGORY_OPENABLE);
        if (p.getMode() == WebChromeClient.FileChooserParams.MODE_OPEN_MULTIPLE) sec.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);

        Intent[] ek = new Intent[0];
        kameraUri = null;
        boolean kameraVar = resimMi(p) && getPackageManager().hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)
                && checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED;
        if (kameraVar) {
            File f = new File(new File(getCacheDir(), "kamera"), "kagit_" + System.currentTimeMillis() + ".jpg");
            //noinspection ResultOfMethodCallIgnored
            f.getParentFile().mkdirs();
            kameraUri = KameraDosyasi.uri(f);
            Intent cek = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
            cek.putExtra(MediaStore.EXTRA_OUTPUT, kameraUri);
            cek.setClipData(ClipData.newRawUri("", kameraUri));
            cek.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_READ_URI_PERMISSION);
            ek = new Intent[]{cek};
            if (p.isCaptureEnabled()) {          // <input capture>: doğrudan kamera
                try { startActivityForResult(cek, DOSYA_SEC); return; } catch (ActivityNotFoundException e) { /* seçiciye düş */ }
            }
        }
        Intent ch = Intent.createChooser(sec, "Dosya ya da fotoğraf seç");
        ch.putExtra(Intent.EXTRA_INITIAL_INTENTS, ek);
        try { startActivityForResult(ch, DOSYA_SEC); }
        catch (ActivityNotFoundException e) {
            if (dosyaCb != null) dosyaCb.onReceiveValue(null);
            dosyaCb = null;
            Toast.makeText(this, "Dosya seçici bulunamadı", Toast.LENGTH_LONG).show();
        }
    }

    private class Krom extends WebChromeClient {
        @Override
        public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams p) {
            if (dosyaCb != null) dosyaCb.onReceiveValue(null);
            dosyaCb = cb;
            // Kamera izni verilmeden kamera açılırsa Android hata verir: önce izin istenir, sonra seçici açılır
            if (resimMi(p) && getPackageManager().hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)
                    && checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
                bekleyenSecici = p;
                requestPermissions(new String[]{Manifest.permission.CAMERA}, SECICI_IZNI);
                return true;
            }
            seciciAc(p);
            return true;
        }

        @Override
        public void onPermissionRequest(final PermissionRequest r) {
            runOnUiThread(() -> {
                boolean kamera = false;
                for (String k : r.getResources()) if (PermissionRequest.RESOURCE_VIDEO_CAPTURE.equals(k)) kamera = true;
                if (!kamera) { r.deny(); return; }
                if (checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                    r.grant(new String[]{PermissionRequest.RESOURCE_VIDEO_CAPTURE});
                } else {
                    bekleyenIzin = r;
                    requestPermissions(new String[]{Manifest.permission.CAMERA}, KAMERA_IZNI);
                }
            });
        }
    }

    @Override
    public void onRequestPermissionsResult(int k, String[] p, int[] s) {
        super.onRequestPermissionsResult(k, p, s);
        if (k == SECICI_IZNI && bekleyenSecici != null) {      // izin verilse de verilmese de seçici açılır
            WebChromeClient.FileChooserParams p0 = bekleyenSecici;
            bekleyenSecici = null;
            if (dosyaCb != null) seciciAc(p0);
            return;
        }
        if (k == KAMERA_IZNI && bekleyenIzin != null) {
            if (s.length > 0 && s[0] == PackageManager.PERMISSION_GRANTED) bekleyenIzin.grant(new String[]{PermissionRequest.RESOURCE_VIDEO_CAPTURE});
            else bekleyenIzin.deny();
            bekleyenIzin = null;
        }
    }

    @Override
    protected void onActivityResult(int k, int sonuc, Intent d) {
        super.onActivityResult(k, sonuc, d);
        if (k != DOSYA_SEC || dosyaCb == null) return;
        Uri[] r = null;
        if (sonuc == RESULT_OK) {
            if (kameraUri != null && KameraDosyasi.dolu(this, kameraUri)) {
                r = new Uri[]{kameraUri};                        // kamerayla çekildi
            } else if (d != null && d.getClipData() != null && d.getClipData().getItemCount() > 1) {
                int n = d.getClipData().getItemCount();
                r = new Uri[n];
                for (int i = 0; i < n; i++) r[i] = d.getClipData().getItemAt(i).getUri();
            } else if (d != null && d.getData() != null) {
                r = new Uri[]{d.getData()};
            } else if (d != null && d.getClipData() != null && d.getClipData().getItemCount() == 1) {
                r = new Uri[]{d.getClipData().getItemAt(0).getUri()};
            }
        }
        dosyaCb.onReceiveValue(r);
        dosyaCb = null;
    }

    /* ---------- Sayfadan çağrılabilen küçük köprü: window.ArenaApp ---------- */
    private class Kopru {
        @JavascriptInterface
        public void print(final String baslik) {
            runOnUiThread(() -> {
                PrintManager pm = (PrintManager) getSystemService(Context.PRINT_SERVICE);
                String ad = (baslik == null || baslik.isEmpty()) ? "Matematik Arenası" : baslik;
                pm.print(ad, web.createPrintDocumentAdapter(ad), new PrintAttributes.Builder().setMediaSize(PrintAttributes.MediaSize.ISO_A4).build());
            });
        }

        @JavascriptInterface
        public void yenile() { runOnUiThread(() -> { web.clearCache(true); anaSayfa(); }); }

        @JavascriptInterface
        public String surum() {
            try { return getPackageManager().getPackageInfo(getPackageName(), 0).versionName; } catch (Exception e) { return ""; }
        }
    }
}
