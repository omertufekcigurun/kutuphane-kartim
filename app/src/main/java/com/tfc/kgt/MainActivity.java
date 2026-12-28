package com.tfc.kgt;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.journeyapps.barcodescanner.ScanContract;
import com.journeyapps.barcodescanner.ScanOptions;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/**
 * Kütüphane Kartım — Kütüphane Giriş Takip üye uygulaması.
 * Kütüphane sunucusundaki üye sayfasını (/uye) açar. Sayfanın son hâlini telefonda saklar;
 * bağlantı yokken de açılır ve üyenin QR'ı (telefondaki anahtarla) üretilmeye devam eder.
 */
public class MainActivity extends AppCompatActivity {
    private SharedPreferences ayar;
    private WebView web;
    private String adres;                 // ör. http://192.168.1.10:8080 ya da https://kutuphane.ornek.com
    private TextView hataYazi;
    private EditText adresKutu;

    private final ActivityResultLauncher<ScanOptions> qrOkut = registerForActivityResult(new ScanContract(), sonuc -> {
        if (sonuc.getContents() != null) qrGeldi(sonuc.getContents().trim());
    });

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        ayar = getSharedPreferences("kgt", MODE_PRIVATE);
        adres = ayar.getString("adres", BuildConfig.VARSAYILAN_ADRES);
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override public void handleOnBackPressed() {
                if (web != null && web.canGoBack()) web.goBack(); else finish();
            }
        });
        if (!baglantiIsle(getIntent())) {
            if (adres.isEmpty()) kurulumGoster(null); else webGoster(adres + "/uye");
        }
    }

    @Override
    protected void onNewIntent(Intent i) { super.onNewIntent(i); baglantiIsle(i); }

    /** kgt://ac?u=http://.../uye?no=123 bağlantısı (panelin gösterdiği QR) */
    private boolean baglantiIsle(Intent i) {
        Uri u = i == null ? null : i.getData();
        if (u == null || !"kgt".equals(u.getScheme())) return false;
        String hedef = u.getQueryParameter("u");
        if (hedef == null) return false;
        qrGeldi(hedef);
        return true;
    }

    // ------------------------------------------------------------------ kurulum ekranı
    private int dp(int v) { return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics()); }

    private Button dugme(String yazi, boolean ana) {
        Button d = new Button(this);
        d.setText(yazi); d.setAllCaps(false); d.setTextSize(16); d.setTypeface(Typeface.DEFAULT_BOLD);
        d.setTextColor(ana ? Color.WHITE : Color.parseColor("#CBD5E1"));
        GradientDrawable z = new GradientDrawable(); z.setCornerRadius(dp(14));
        if (ana) z.setColor(Color.parseColor("#2463FF")); else { z.setColor(Color.parseColor("#111A2E")); z.setStroke(dp(1), Color.parseColor("#334155")); }
        d.setBackground(z); d.setPadding(dp(16), dp(14), dp(16), dp(14));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2); lp.topMargin = dp(12); d.setLayoutParams(lp);
        return d;
    }

    private TextView yazi(String s, int boy, String renk, boolean kalin) {
        TextView t = new TextView(this); t.setText(s); t.setTextSize(boy); t.setTextColor(Color.parseColor(renk));
        if (kalin) t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setGravity(Gravity.CENTER_HORIZONTAL); t.setLineSpacing(0, 1.15f);
        return t;
    }

    private void kurulumGoster(String mesaj) {
        if (web != null) { web.destroy(); web = null; }
        parlaklik(false);
        ScrollView sv = new ScrollView(this); sv.setBackgroundColor(Color.parseColor("#0B1220")); sv.setFillViewport(true);
        LinearLayout k = new LinearLayout(this); k.setOrientation(LinearLayout.VERTICAL); k.setGravity(Gravity.CENTER_HORIZONTAL);
        k.setPadding(dp(24), dp(48), dp(24), dp(24)); sv.addView(k);

        ImageView logo = new ImageView(this); logo.setImageResource(R.drawable.logo);
        k.addView(logo, new LinearLayout.LayoutParams(dp(96), dp(96)));
        TextView baslik = yazi("Kütüphane Kartım", 24, "#E2E8F0", true); baslik.setPadding(0, dp(16), 0, dp(6)); k.addView(baslik);
        k.addView(yazi("Kütüphanenizin sistemine bağlanmak için görevlinin gösterdiği QR'ı okutun ya da kütüphane adresini yazın.", 15, "#94A3B8", false));

        Button qr = dugme("📷  QR okut", true);
        qr.setOnClickListener(v -> {
            ScanOptions o = new ScanOptions();
            o.setDesiredBarcodeFormats(ScanOptions.QR_CODE); o.setPrompt("Görevlinin gösterdiği QR'ı çerçeveye getirin");
            o.setBeepEnabled(false); o.setOrientationLocked(false);
            qrOkut.launch(o);
        });
        k.addView(qr);

        TextView ya = yazi("ya da", 14, "#64748B", false); ya.setPadding(0, dp(18), 0, dp(6)); k.addView(ya);
        adresKutu = new EditText(this);
        adresKutu.setHint("Kütüphane adresi (ör. uye.kutuphane.com)"); adresKutu.setHintTextColor(Color.parseColor("#64748B"));
        adresKutu.setTextColor(Color.WHITE); adresKutu.setSingleLine(true); adresKutu.setTextSize(16);
        adresKutu.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        GradientDrawable kz = new GradientDrawable(); kz.setCornerRadius(dp(12)); kz.setColor(Color.parseColor("#0F172A")); kz.setStroke(dp(1), Color.parseColor("#334155"));
        adresKutu.setBackground(kz); adresKutu.setPadding(dp(14), dp(14), dp(14), dp(14));
        if (!adres.isEmpty()) adresKutu.setText(adres.replaceFirst("^https?://", ""));
        k.addView(adresKutu, new LinearLayout.LayoutParams(-1, -2));
        Button bagla = dugme("Bağlan", false);
        bagla.setOnClickListener(v -> adresDene(adresKutu.getText().toString(), null));
        k.addView(bagla);

        hataYazi = yazi(mesaj == null ? "" : mesaj, 14, "#FCA5A5", false); hataYazi.setPadding(0, dp(14), 0, 0); k.addView(hataYazi);
        setContentView(sv);
    }

    /** QR içeriği: kütüphanenin üye sayfası bağlantısı (http(s)://.../uye?...) ya da yalnızca adres */
    private void qrGeldi(String icerik) {
        if (icerik.startsWith("kgt://")) { Uri u = Uri.parse(icerik); String h = u.getQueryParameter("u"); if (h != null) icerik = h; }
        Uri u = Uri.parse(icerik.contains("://") ? icerik : "http://" + icerik);
        if (u.getHost() == null) { kurulumGoster("Bu QR bir kütüphane bağlantısı değil."); return; }
        String koken = u.getScheme() + "://" + u.getHost() + (u.getPort() > 0 ? ":" + u.getPort() : "");
        String yol = u.getPath() == null ? "" : u.getPath();
        String hedef = yol.startsWith("/uye") ? icerik : koken + "/uye";
        adresDene(koken, hedef);
    }

    /** Adresi dener (/api/kurulum yanıt veriyorsa kütüphane sunucusudur), kaydeder ve üye sayfasını açar */
    private void adresDene(String girilen, String hedef) {
        String a = girilen.trim().replaceAll("/+$", "");
        if (a.isEmpty()) { if (hataYazi != null) hataYazi.setText("Kütüphane adresini yazın."); return; }
        if (!a.contains("://")) a = (a.matches("^[0-9.]+(:[0-9]+)?$") || a.startsWith("localhost") ? "http://" : "https://") + a;
        Uri u = Uri.parse(a);
        if (u.getHost() == null) { if (hataYazi != null) hataYazi.setText("Adres anlaşılamadı."); return; }
        final String koken = u.getScheme() + "://" + u.getHost() + (u.getPort() > 0 ? ":" + u.getPort() : "");
        if (hataYazi != null) hataYazi.setText("Bağlanılıyor…");
        new Thread(() -> {
            boolean ok = false; String kurum = null;
            try {
                HttpURLConnection c = (HttpURLConnection) new URL(koken + "/api/kurulum").openConnection();
                c.setConnectTimeout(5000); c.setReadTimeout(5000);
                if (c.getResponseCode() == 200) {
                    String s = new String(oku(c.getInputStream()), StandardCharsets.UTF_8);
                    ok = s.contains("\"kurum\"");
                }
                c.disconnect();
            } catch (Exception ignored) { }
            final boolean basarili = ok;
            runOnUiThread(() -> {
                if (!basarili) {
                    // Daha önce kayıtlı aynı adres ise (bağlantı yok) kayıtlı kopyayla aç
                    if (koken.equals(adres)) { webGoster(hedef != null ? hedef : adres + "/uye"); return; }
                    if (hataYazi != null) hataYazi.setText("Kütüphane sunucusuna bağlanılamadı. İnternet bağlantınızı ve adresin doğru olduğunu kontrol edin.");
                    return;
                }
                adres = koken; ayar.edit().putString("adres", adres).apply();
                webGoster(hedef != null ? hedef : adres + "/uye");
            });
        }).start();
    }

    // ------------------------------------------------------------------ üye sayfası
    @SuppressLint({"SetJavaScriptEnabled", "JavascriptInterface"})
    private void webGoster(String url) {
        if (web == null) {
            web = new WebView(this);
            web.setBackgroundColor(Color.parseColor("#0B1220"));
            WebSettings s = web.getSettings();
            s.setJavaScriptEnabled(true); s.setDomStorageEnabled(true); s.setDatabaseEnabled(true);
            s.setMediaPlaybackRequiresUserGesture(false);
            s.setUserAgentString(s.getUserAgentString() + " KGTApp/1.2");
            web.addJavascriptInterface(new Kopru(), "KGTApp");
            web.setWebChromeClient(new WebChromeClient());
            web.setWebViewClient(new Istemci());
        }
        setContentView(web);
        web.loadUrl(url);
    }

    private boolean ayniSunucu(Uri u) {
        Uri a = Uri.parse(adres);
        return u.getHost() != null && u.getHost().equalsIgnoreCase(a.getHost()) && u.getPort() == a.getPort() && u.getScheme().equals(a.getScheme());
    }

    private class Istemci extends WebViewClient {
        @Override
        public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
            Uri u = r.getUrl();
            if (ayniSunucu(u)) return false;
            try { startActivity(new Intent(Intent.ACTION_VIEW, u)); } catch (Exception ignored) { }
            return true;
        }

        /** Üye sayfası dosyalarını önce sunucudan almaya çalışır, alınca telefona kaydeder; bağlantı yoksa kayıtlı kopyayı verir. */
        @Override
        public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
            Uri u = r.getUrl();
            String yol = u.getPath() == null ? "" : u.getPath();
            if (!"GET".equals(r.getMethod()) || !ayniSunucu(u) || !(yol.startsWith("/uye") || yol.equals("/api/logo") || yol.equals("/qrcode.js"))) return null;
            String anahtar = yol.equals("/uye") || yol.equals("/uye/") ? "/uye/index.html" : yol + (yol.equals("/api/logo") && u.getQuery() != null ? "?" + u.getQuery() : "");
            File dosya = new File(new File(getFilesDir(), "onbellek"), ozet(anahtar));
            File tur = new File(dosya.getPath() + ".tur");
            try {
                HttpURLConnection c = (HttpURLConnection) new URL(u.toString()).openConnection();
                c.setConnectTimeout(4000); c.setReadTimeout(8000);
                int kod = c.getResponseCode();
                if (kod == 200) {
                    byte[] veri = oku(c.getInputStream());
                    String ct = c.getContentType() == null ? "text/html; charset=utf-8" : c.getContentType();
                    c.disconnect();
                    //noinspection ResultOfMethodCallIgnored
                    dosya.getParentFile().mkdirs();
                    try (FileOutputStream o = new FileOutputStream(dosya)) { o.write(veri); }
                    try (FileOutputStream o = new FileOutputStream(tur)) { o.write(ct.getBytes(StandardCharsets.UTF_8)); }
                    return yanit(ct, veri);
                }
                c.disconnect();
            } catch (Exception ignored) { }
            if (dosya.exists()) {
                try (FileInputStream f = new FileInputStream(dosya); FileInputStream t = new FileInputStream(tur)) {
                    return yanit(new String(oku(t), StandardCharsets.UTF_8), oku(f));
                } catch (Exception ignored) { }
            }
            return null;
        }

        @Override
        public void onReceivedError(WebView v, WebResourceRequest r, WebResourceError e) {
            if (!r.isForMainFrame()) return;
            String sayfa = "<html><head><meta name=viewport content='width=device-width,initial-scale=1'><style>body{background:#0b1220;color:#e2e8f0;font-family:sans-serif;text-align:center;padding:48px 24px}"
                + "button{display:block;width:100%;margin:12px 0;padding:14px;border-radius:14px;border:1px solid #334155;background:#111a2e;color:#e2e8f0;font-size:16px;font-weight:700}"
                + "button.a{background:#2463ff;border:0;color:#fff}p{color:#94a3b8;line-height:1.5}</style></head><body><h2>Kütüphaneye bağlanılamadı</h2>"
                + "<p>Telefonunuzun internete ya da kütüphanenin Wi-Fi'ına bağlı olduğundan emin olun.</p>"
                + "<button class=a onclick='KGTApp.yenidenDene()'>Tekrar dene</button><button onclick='KGTApp.adresDegistir()'>Kütüphane adresini değiştir</button></body></html>";
            v.loadDataWithBaseURL(null, sayfa, "text/html", "utf-8", null);
        }
    }

    private static WebResourceResponse yanit(String ct, byte[] veri) {
        String mime = ct, cs = null;
        int i = ct.indexOf(';');
        if (i >= 0) { mime = ct.substring(0, i).trim(); int j = ct.toLowerCase().indexOf("charset="); if (j >= 0) cs = ct.substring(j + 8).trim(); }
        return new WebResourceResponse(mime, cs, new ByteArrayInputStream(veri));
    }

    private static byte[] oku(InputStream g) throws java.io.IOException {
        ByteArrayOutputStream o = new ByteArrayOutputStream(); byte[] t = new byte[8192]; int n;
        while ((n = g.read(t)) > 0) o.write(t, 0, n);
        g.close(); return o.toByteArray();
    }

    private static String ozet(String s) {
        try {
            byte[] h = MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8));
            StringBuilder b = new StringBuilder(); for (int i = 0; i < 12; i++) b.append(String.format("%02x", h[i]));
            return b.toString();
        } catch (Exception e) { return Integer.toHexString(s.hashCode()); }
    }

    private void parlaklik(boolean yuksek) {
        WindowManager.LayoutParams lp = getWindow().getAttributes();
        lp.screenBrightness = yuksek ? 1f : WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE;
        getWindow().setAttributes(lp);
        if (yuksek) getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    }

    /** Üye sayfasının (window.KGTApp) çağırabildiği uygulama işlevleri */
    private class Kopru {
        @JavascriptInterface public void parlaklik(boolean yuksek) { runOnUiThread(() -> MainActivity.this.parlaklik(yuksek)); }
        @JavascriptInterface public String surum() { return "1.2"; }
        /** Üye kartı/veli/başvuru bilgisinin uygulama içi yedeği: adres değişince (ör. yerel ağdan internet adresine) kart kaybolmasın */
        @JavascriptInterface public void sakla(String json) { if (json != null && json.length() < 20000) ayar.edit().putString("yedek", json).apply(); }
        @JavascriptInterface public String yedek() { return ayar.getString("yedek", ""); }
        /** Sunucu internet adresini bildirirse (https) uygulama bundan sonra o adresi kullanır: Wi-Fi'da da mobil veride de çalışır */
        @JavascriptInterface public void adresGuncelle(String yeni) {
            if (yeni == null) return;
            String a = yeni.trim().replaceAll("/+$", "");
            if (!a.matches("^https://[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$") || a.equals(adres)) return;
            new Thread(() -> {
                boolean ok = false;
                try {
                    HttpURLConnection c = (HttpURLConnection) new URL(a + "/api/kurulum").openConnection();
                    c.setConnectTimeout(6000); c.setReadTimeout(6000);
                    ok = c.getResponseCode() == 200 && new String(oku(c.getInputStream()), StandardCharsets.UTF_8).contains("\"kurum\"");
                    c.disconnect();
                } catch (Exception ignored) { }
                if (!ok) return;
                runOnUiThread(() -> { adres = a; ayar.edit().putString("adres", adres).apply(); webGoster(adres + "/uye"); });
            }).start();
        }
        @JavascriptInterface public String adres() { return adres; }
        @JavascriptInterface public void yenidenDene() { runOnUiThread(() -> webGoster(adres + "/uye")); }
        @JavascriptInterface public void adresDegistir() {
            runOnUiThread(() -> new AlertDialog.Builder(MainActivity.this)
                .setTitle("Kütüphane adresini değiştir")
                .setMessage("Bu telefondaki üye kartı bilgileri silinmez; aynı kütüphanenin yeni adresine bağlanınca kartınız kendiliğinden gelir.")
                .setPositiveButton("Değiştir", (d, w) -> kurulumGoster(null))
                .setNegativeButton("Vazgeç", null).show());
        }
    }

    @Override
    protected void onPause() { super.onPause(); parlaklik(false); }
}
