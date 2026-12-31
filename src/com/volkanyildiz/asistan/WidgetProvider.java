package com.volkanyildiz.asistan;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.widget.RemoteViews;

/** Ana ekran aracı: saat, hava durumu ve mikrofon. */
public class WidgetProvider extends AppWidgetProvider {
    /** Kayıtlı konumun havasını alır, aracı günceller. Ağ kullanır. */
    static String refresh(Context c) {
        SharedPreferences p = c.getSharedPreferences("ayarlar", Context.MODE_PRIVATE);
        String text = "";
        if (p.contains("lat")) {
            try {
                Weather w = Weather.fetch(Double.parseDouble(p.getString("lat", "0")),
                        Double.parseDouble(p.getString("lon", "0")), p.getString("place", ""));
                store(c, w);
                text = w.summary(0);
            } catch (Exception e) { /* eski değer kalır */ }
        }
        return text;
    }

    static void store(Context c, Weather w) {
        SharedPreferences old = c.getSharedPreferences("ayarlar", Context.MODE_PRIVATE);
        int temp = (int) Math.round(w.temp), before = old.getInt("wxTemp", temp);
        if (before != temp) old.edit().putInt("wxBefore", before).apply();
        c.getSharedPreferences("ayarlar", Context.MODE_PRIVATE).edit()
                .putString("widget", w.place + "  " + Math.round(w.temp) + "°  " + Weather.describe(w.code))
                .putInt("wxCode", w.code).putInt("wxTemp", (int) Math.round(w.temp)).putLong("wxTime", System.currentTimeMillis()).apply();
        draw(c);
    }

    static void draw(Context c) {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        int[] ids = m.getAppWidgetIds(new ComponentName(c, WidgetProvider.class));
        if (ids.length == 0) return;
        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget);
        v.setTextViewText(R.id.weather, c.getSharedPreferences("ayarlar", Context.MODE_PRIVATE)
                .getString("widget", "Hava için uygulamada Hava'yı açın"));
        v.setOnClickPendingIntent(R.id.root, PendingIntent.getActivity(c, 3,
                new Intent(c, MainActivity.class), PendingIntent.FLAG_IMMUTABLE));
        v.setOnClickPendingIntent(R.id.mic, PendingIntent.getActivity(c, 4,
                new Intent(c, MainActivity.class).setAction("com.volkanyildiz.asistan.LISTEN"), PendingIntent.FLAG_IMMUTABLE));
        m.updateAppWidget(ids, v);
    }

    @Override public void onUpdate(final Context context, AppWidgetManager manager, int[] ids) {
        draw(context);
        final PendingResult pending = goAsync();
        new Thread(new Runnable() {
            public void run() {
                try { refresh(context); } finally { pending.finish(); }
            }
        }).start();
    }
}
