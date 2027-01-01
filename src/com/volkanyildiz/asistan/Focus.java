package com.volkanyildiz.asistan;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

/** Odak sayacı: çalışma, ardından 5 dakika mola. Süre kürenin çevresinde halka olarak dolar. */
public class Focus extends BroadcastReceiver {
    static final int WORK = 25, REST = 5;
    /** Çizimde okunur; 0 ise sayaç kapalı. */
    static long start, end;
    static boolean rest;

    private static SharedPreferences prefs(Context c) { return c.getSharedPreferences("ayarlar", Context.MODE_PRIVATE); }

    static void read(Context c) {
        SharedPreferences p = prefs(c);
        start = p.getLong("odakBas", 0);
        end = p.getLong("odakSon", 0);
        rest = p.getBoolean("odakMola", false);
    }

    static boolean running() { return end > System.currentTimeMillis(); }

    private static PendingIntent pending(Context c) {
        return PendingIntent.getBroadcast(c, 0, new Intent(c, Focus.class), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    static void begin(Context c, int minutes, boolean pause) {
        long now = System.currentTimeMillis();
        prefs(c).edit().putLong("odakBas", now).putLong("odakSon", now + minutes * 60000L).putBoolean("odakMola", pause).apply();
        read(c);
        arm(c);
    }

    static void stop(Context c) {
        prefs(c).edit().remove("odakBas").remove("odakSon").remove("odakMola").apply();
        ((AlarmManager) c.getSystemService(Context.ALARM_SERVICE)).cancel(pending(c));
        read(c);
    }

    /** Telefon yeniden başlarsa kalan süre için alarm yeniden kurulur. */
    static void arm(Context c) {
        read(c);
        if (end == 0) return;
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        try {
            if (Reminders.exact(c)) { am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, end, pending(c)); return; }
        } catch (SecurityException e) { /* yaklaşık kurulur */ }
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, end, pending(c));
    }

    @Override public void onReceive(Context c, Intent intent) {
        read(c);
        if (end == 0 || end > System.currentTimeMillis() + 1000) return;
        if (rest) {
            stop(c);
            Morning.show(c, "odak", "Odak sayacı", 94, "Mola bitti", "Yeni tur için \"odaklan\" de.", 4);
        } else {
            begin(c, REST, true);
            Morning.show(c, "odak", "Odak sayacı", 94, "Süre doldu, mola zamanı", REST + " dakika dinlen. Mola bitince haber veririm.", 4);
        }
    }

    /** Kalan süre, "24:10" biçiminde. */
    static String left() {
        long s = Math.max(0, (end - System.currentTimeMillis() + 999) / 1000);
        return String.format(java.util.Locale.US, "%02d:%02d", s / 60, s % 60);
    }
}
