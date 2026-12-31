package com.volkanyildiz.asistan;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/** Namaz vakitlerini alır, gün boyunca saklar ve istenirse vakit bildirimleri kurar. */
public class Prayer extends BroadcastReceiver {
    static final String REFRESH = "com.volkanyildiz.asistan.PRAYER_REFRESH";
    private static final String TIME = "com.volkanyildiz.asistan.PRAYER_TIME";

    private static SharedPreferences prefs(Context c) { return c.getSharedPreferences("ayarlar", Context.MODE_PRIVATE); }

    /** Ağ kullanır; arka planda çağrılmalıdır. Konum yoksa null döner. */
    static String[] today(Context c) throws Exception {
        SharedPreferences p = prefs(c);
        if (!p.contains("lat")) return null;
        String date = new SimpleDateFormat("dd-MM-yyyy", Locale.US).format(new Date());
        String where = "latitude=" + Double.parseDouble(p.getString("lat", "0")) + "&longitude=" + Double.parseDouble(p.getString("lon", "0"));
        String stamp = date + " " + where;
        if (stamp.equals(p.getString("prayerStamp", ""))) return p.getString("prayerTimes", "").split(",");
        String[] times = Info.prayers(Net.get(Info.PRAYER_URL + date + "?" + where + "&method=13"));
        StringBuilder s = new StringBuilder();
        for (String t : times) s.append(s.length() == 0 ? "" : ",").append(t);
        p.edit().putString("prayerStamp", stamp).putString("prayerTimes", s.toString()).apply();
        return times;
    }

    private static PendingIntent pending(Context c, int code, String action, int index) {
        return PendingIntent.getBroadcast(c, code, new Intent(c, Prayer.class).setAction(action).putExtra("i", index),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    /** Ayara göre alarmları kurar veya kaldırır. Ağ kullanır. */
    static void sync(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        am.cancel(pending(c, 20, REFRESH, 0));
        for (int i = 0; i < 6; i++) am.cancel(pending(c, 21 + i, TIME, i));
        if (!prefs(c).getBoolean("prayer", false)) return;
        Calendar next = Calendar.getInstance();
        try {
            String[] times = today(c);
            if (times == null) return;
            for (int i = 0; i < 6; i++) {
                if (i == 1) continue;
                Calendar at = Calendar.getInstance();
                at.set(Calendar.HOUR_OF_DAY, Info.minutes(times[i]) / 60);
                at.set(Calendar.MINUTE, Info.minutes(times[i]) % 60);
                at.set(Calendar.SECOND, 0);
                if (at.getTimeInMillis() > System.currentTimeMillis() + 30000)
                    am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at.getTimeInMillis(), pending(c, 21 + i, TIME, i));
            }
            next.add(Calendar.DAY_OF_MONTH, 1);
            next.set(Calendar.HOUR_OF_DAY, 0);
            next.set(Calendar.MINUTE, 20);
        } catch (Exception e) {
            next.add(Calendar.HOUR_OF_DAY, 1); // ağ yoksa bir saat sonra yeniden dene
        }
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.getTimeInMillis(), pending(c, 20, REFRESH, 0));
    }

    static void syncLater(final Context c) {
        new Thread(new Runnable() { public void run() { sync(c.getApplicationContext()); } }).start();
    }

    @Override public void onReceive(final Context context, Intent intent) {
        if (TIME.equals(intent.getAction())) {
            int i = intent.getIntExtra("i", 0);
            if (prefs(context).getBoolean("prayer", false) && i >= 0 && i < 6)
                Morning.show(context, "prayer", "Namaz vakitleri", 3 + i, Info.PRAYERS[i] + " vakti",
                        "Hesaplanan " + Info.PRAYERS[i] + " vakti girdi.");
            return;
        }
        final PendingResult pending = goAsync();
        new Thread(new Runnable() {
            public void run() {
                try { sync(context); } finally { pending.finish(); }
            }
        }).start();
    }
}
