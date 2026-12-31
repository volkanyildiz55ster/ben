package com.volkanyildiz.asistan;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.net.Uri;
import android.widget.Toast;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/** version.json okur: {"versionCode":3,"apkUrl":"https://...","notes":"..."} */
public final class Updater {
    static final String DEFAULT_URL = "https://raw.githubusercontent.com/volkanyildiz55ster/ben/main/version.json";

    /** Ayarlarda adres boşsa GitHub deposu kullanılır. */
    static String address(android.content.SharedPreferences p) {
        String s = p.getString("url", "").trim();
        return s.isEmpty() ? DEFAULT_URL : s;
    }

    @SuppressWarnings("deprecation")
    public static String versionName(Activity a) {
        try { return a.getPackageManager().getPackageInfo(a.getPackageName(), 0).versionName; }
        catch (Exception e) { return "?"; }
    }

    public static void check(final Activity a, final String address, final boolean tellAll) {
        // Play Store kurulumları yalnızca Play üzerinden güncellenir (mağaza kuralı)
        if ("com.android.vending".equals(a.getPackageManager().getInstallerPackageName(a.getPackageName()))) {
            if (tellAll) toast(a, "Güncellemeler Play Store'dan gelir.");
            return;
        }
        if (!address.startsWith("https://")) {
            if (tellAll) toast(a, "Önce Ayarlar'a https:// ile başlayan güncelleme adresini girin.");
            return;
        }
        new Thread(new Runnable() {
            public void run() {
                try {
                    HttpURLConnection c = (HttpURLConnection) new URL(address).openConnection();
                    c.setConnectTimeout(8000);
                    c.setReadTimeout(8000);
                    ByteArrayOutputStream out = new ByteArrayOutputStream();
                    InputStream in = c.getInputStream();
                    try {
                        byte[] buf = new byte[4096];
                        for (int n; (n = in.read(buf)) > 0 && out.size() < 65536;) out.write(buf, 0, n);
                    } finally { in.close(); }
                    final JSONObject j = new JSONObject(out.toString("UTF-8"));
                    final int latest = j.getInt("versionCode");
                    final String apk = j.getString("apkUrl");
                    final int mine = a.getPackageManager().getPackageInfo(a.getPackageName(), 0).versionCode;
                    a.runOnUiThread(new Runnable() {
                        public void run() {
                            if (a.isFinishing() || a.isDestroyed()) return;
                            if (latest <= mine || !apk.startsWith("https://")) {
                                if (tellAll) toast(a, "Uygulama güncel.");
                                return;
                            }
                            new AlertDialog.Builder(a).setTitle("Yeni sürüm var").setMessage(j.optString("notes"))
                                    .setPositiveButton("İndir", new DialogInterface.OnClickListener() {
                                        public void onClick(DialogInterface d, int w) {
                                            try { a.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(apk))); }
                                            catch (Exception e) { toast(a, "Tarayıcı bulunamadı."); }
                                        }
                                    }).setNegativeButton("Sonra", null).show();
                        }
                    });
                } catch (Exception e) {
                    if (tellAll) a.runOnUiThread(new Runnable() {
                        public void run() { toast(a, "Güncelleme kontrol edilemedi."); }
                    });
                }
            }
        }).start();
    }

    private static void toast(Activity a, String s) { Toast.makeText(a, s, Toast.LENGTH_LONG).show(); }
}
