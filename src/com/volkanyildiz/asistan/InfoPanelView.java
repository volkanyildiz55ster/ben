package com.volkanyildiz.asistan;

import android.content.Context;
import android.graphics.*;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;
import android.content.SharedPreferences;
import android.os.BatteryManager;
import android.os.Environment;
import android.os.StatFs;
import android.view.MotionEvent;
import android.view.View;
import java.util.Calendar;
import java.util.Locale;

/** Bilgi paneli: solda hava, ortada yuvarlak analog ve dijital saat, sağda pil, depolama ve Wi-Fi. */
final class InfoPanelView extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path frame = new Path();
    private final Calendar now = Calendar.getInstance();
    private ArkTheme theme = ArkTheme.ALL[2];
    private String time = "", city = "Hava", temp = "--°", sky = "Dokunun", battery = "", storage = "", wifi = "";
    private float touchX;

    InfoPanelView(Context c) { super(c); }

    void theme(ArkTheme t) {
        theme = t;
        invalidate();
    }

    /** Dokunuş sol bölümde mi (hava). */
    boolean onWeather() { return touchX < getWidth() / 3f; }

    @Override public boolean onTouchEvent(MotionEvent e) {
        touchX = e.getX();
        return super.onTouchEvent(e);
    }

    /** Saniyede bir çağrılır. */
    void tick() {
        now.setTimeInMillis(System.currentTimeMillis());
        time = String.format(Locale.US, "%02d:%02d", now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE));
        invalidate();
    }

    /** Hava (önbellekten), pil, depolama ve ağ bilgisini okur. */
    void read(SharedPreferences prefs) {
        boolean known = System.currentTimeMillis() - prefs.getLong("wxTime", 0) < 3 * 3600000L && prefs.contains("wxCode");
        city = prefs.getString("place", "Hava");
        temp = known ? prefs.getInt("wxTemp", 0) + "°" : "--°";
        sky = known ? Weather.describe(prefs.getInt("wxCode", 0)) : prefs.contains("lat") ? "Güncelleniyor" : "Dokunup konum seçin";
        Context c = getContext();
        BatteryManager bm = (BatteryManager) c.getSystemService(Context.BATTERY_SERVICE);
        battery = "Pil %" + bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY);
        try {
            StatFs s = new StatFs(Environment.getDataDirectory().getPath());
            storage = "Depo %" + Math.round(100 - 100f * s.getAvailableBytes() / s.getTotalBytes());
        } catch (RuntimeException e) { storage = "Depo --"; }
        wifi = "Wi-Fi kapalı";
        try {
            ConnectivityManager cm = (ConnectivityManager) c.getSystemService(Context.CONNECTIVITY_SERVICE);
            NetworkCapabilities n = cm.getNetworkCapabilities(cm.getActiveNetwork());
            if (n != null && n.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) wifi = "Wi-Fi bağlı";
            else if (n != null && n.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) wifi = "Mobil veri";
        } catch (RuntimeException e) { wifi = "Wi-Fi --"; }
        tick();
        setContentDescription("Saat " + time + ". " + city + " " + temp + " " + sky + ". " + battery + ", " + storage + ", " + wifi);
    }

    @Override protected void onMeasure(int w, int h) {
        float d = getResources().getDisplayMetrics().density;
        int width = Math.min(MeasureSpec.getSize(w), Math.round(600 * d));
        setMeasuredDimension(width, Math.round(112 * d));
    }

    @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
        float cut = h * .18f, m = 2;
        frame.reset();
        frame.moveTo(m + cut, m);
        frame.lineTo(w - m - cut, m);
        frame.lineTo(w - m, m + cut);
        frame.lineTo(w - m, h - m - cut);
        frame.lineTo(w - m - cut, h - m);
        frame.lineTo(m + cut, h - m);
        frame.lineTo(m, h - m - cut);
        frame.lineTo(m, m + cut);
        frame.close();
    }

    @Override protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight(), cx = w / 2, cy = h / 2, r = h * .43f;
        float side = cx - r - 8; // yan sütunların genişliği
        p.setStyle(Paint.Style.FILL);
        p.setColor(theme.panel);
        c.drawPath(frame, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(2);
        p.setColor(theme.frame);
        c.drawPath(frame, p);
        c.drawCircle(cx, cy, r, p);
        p.setColor(theme.ring);
        for (int i = 0; i < 12; i++) {
            c.save();
            c.rotate(i * 30, cx, cy);
            c.drawLine(cx, cy - r + 3, cx, cy - r + (i % 3 == 0 ? r * .2f : r * .1f), p);
            c.restore();
        }
        float minute = now.get(Calendar.MINUTE) + now.get(Calendar.SECOND) / 60f;
        hand(c, cx, cy, (now.get(Calendar.HOUR) + minute / 60f) * 30, r * .48f, r * .08f, theme.text);
        hand(c, cx, cy, minute * 6, r * .7f, r * .05f, theme.text);
        hand(c, cx, cy, now.get(Calendar.SECOND) * 6, r * .78f, 2, theme.ring);
        p.setStyle(Paint.Style.FILL);
        p.setTextAlign(Paint.Align.CENTER);
        // ibreler dijital saatin okunmasını bozmasın
        p.setColor(theme.panel | 0xFF000000);
        c.drawRect(cx - r * .55f, cy + r * .3f, cx + r * .55f, cy + r * .68f, p);
        line(c, time, cx, cy + r * .6f, r * .3f, r * 1.3f, theme.text, true);
        float left = 8 + side / 2, right = w - 8 - side / 2;
        line(c, city, left, h * .27f, h * .13f, side - 8, theme.dim, false);
        line(c, temp, left, h * .6f, h * .27f, side - 8, theme.text, true);
        line(c, sky, left, h * .82f, h * .12f, side - 8, theme.dim, false);
        line(c, battery, right, h * .29f, h * .14f, side - 8, theme.text, true);
        line(c, storage, right, h * .55f, h * .14f, side - 8, theme.text, false);
        line(c, wifi, right, h * .81f, h * .13f, side - 8, theme.dim, false);
    }

    private void hand(Canvas c, float cx, float cy, float degrees, float length, float width, int color) {
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(width);
        p.setColor(color);
        c.save();
        c.rotate(degrees, cx, cy);
        c.drawLine(cx, cy, cx, cy - length, p);
        c.restore();
    }

    /** Sığmayan yazı küçültülür. */
    private void line(Canvas c, String s, float x, float y, float size, float max, int color, boolean bold) {
        p.setStyle(Paint.Style.FILL);
        p.setTypeface(bold ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        p.setColor(color);
        size *= Access.text;
        p.setTextSize(size);
        float wide = p.measureText(s);
        if (wide > max && wide > 0) p.setTextSize(size * max / wide);
        c.drawText(s, x, y, p);
    }
}
