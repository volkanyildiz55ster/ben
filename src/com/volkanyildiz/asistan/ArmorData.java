package com.volkanyildiz.asistan;

import android.Manifest;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.database.Cursor;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** "Robot" temasının panellerinde gösterilen gerçek bilgiler. Değerler telefondan okunur, hiçbir yere gönderilmez. */
final class ArmorData {
    static String greeting = "", next = "", place = "", sky = "", empty = "";
    static boolean mic, notify, located;
    static double lat, lon;
    static String[] said = new String[0], ago = new String[0];
    private static long[] when = new long[0];
    /** Değişince paneller kısaltılmış yazılarını yeniler. */
    static int version;

    /** İki saniyede bir: izinler, hava ve geçen süre. */
    static void device(Context c, SharedPreferences p) {
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        greeting = greet(hour);
        mic = c.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED;
        notify = Reminders.notifications(c);
        located = false;
        place = "Konum seçilmedi";
        sky = "Hava'ya dokunup ekleyin";
        if (p.contains("lat")) try {
            lat = Double.parseDouble(p.getString("lat", "0"));
            lon = Double.parseDouble(p.getString("lon", "0"));
            located = true;
            place = p.getString("place", "Kayıtlı yer");
            sky = FxState.wx < 0 ? "Hava güncelleniyor" : FxState.tempValue + "° " + Weather.describe(p.getInt("wxCode", 0));
        } catch (NumberFormatException e) { /* konum yokmuş gibi gösterilir */ }
        long now = System.currentTimeMillis();
        for (int i = 0; i < ago.length; i++) ago[i] = since(now - when[i]);
        version++;
    }

    /** Ekrana dönünce ve yeni mesajda: son komutlar ve sıradaki hatırlatıcı. */
    static void history(Context c, SharedPreferences p) {
        try {
            boolean keep = p.getBoolean("gecmis", true);
            empty = keep ? "Henüz komut yok" : "Geçmiş kapalı";
            int n = 0;
            String[] text = new String[5];
            long[] time = new long[5];
            if (keep) {
                Cursor q = Db.get(c).commands(5);
                while (q.moveToNext() && n < 5) {
                    time[n] = q.getLong(0);
                    text[n++] = q.getString(1).substring(5).replace('\n', ' ');
                }
                q.close();
            }
            said = java.util.Arrays.copyOf(text, n);
            when = java.util.Arrays.copyOf(time, n);
            ago = new String[n];
            long now = System.currentTimeMillis();
            for (int i = 0; i < n; i++) ago[i] = since(now - when[i]);
            next = "Hatırlatıcı yok";
            if (Reminders.enabled(c)) {
                List<Reminders.Item> all = Reminders.all(c);
                for (Reminders.Item i : all) if (i.when > now) {
                    boolean today = new SimpleDateFormat("yyyyMMdd", Locale.US).format(new Date(i.when))
                            .equals(new SimpleDateFormat("yyyyMMdd", Locale.US).format(new Date(now)));
                    next = new SimpleDateFormat(today ? "HH:mm" : "d MMM HH:mm", new Locale("tr", "TR")).format(new Date(i.when)) + " " + i.text;
                    break;
                }
            } else next = "Hatırlatıcılar kapalı";
        } catch (RuntimeException e) { /* veritabanı okunamazsa paneller boş kalır */ }
        version++;
    }

    static String greet(int hour) {
        return hour < 5 || hour >= 23 ? "İyi geceler" : hour < 12 ? "Günaydın" : hour < 18 ? "İyi günler" : "İyi akşamlar";
    }

    static String since(long ms) {
        long m = Math.max(0, ms) / 60000;
        return m < 1 ? "Az önce" : m < 60 ? m + " dk önce" : m < 1440 ? m / 60 + " saat önce" : m / 1440 + " gün önce";
    }
}
