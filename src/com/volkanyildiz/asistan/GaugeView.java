package com.volkanyildiz.asistan;

import android.content.Context;
import android.graphics.*;
import android.view.View;

/** Detay göstergeleri: nem, rüzgar pusulası, UV, güneş yayı. */
public class GaugeView extends View {
    public static final int HUMIDITY = 0, WIND = 1, UV = 2, SUN = 3;
    private final int kind;
    private final Weather w;
    private final Theme theme;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final long born = System.nanoTime();

    public GaugeView(Context c, int kind, Weather w, Theme theme) {
        super(c);
        this.kind = kind;
        this.w = w;
        this.theme = theme;
        String[] names = {"Nem yüzde " + w.humidity, "Rüzgar " + Math.round(w.wind) + " kilometre",
                "UV " + Math.round(w.uv), "Gün doğumu " + w.sunrise + " batımı " + w.sunset};
        setContentDescription(names[kind]);
    }

    private void text(Canvas c, String s, float x, float y, float size) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(theme.text);
        p.setTextSize(size);
        p.setTextAlign(Paint.Align.CENTER);
        c.drawText(s, x, y, p);
    }

    @Override protected void onDraw(Canvas c) {
        float width = getWidth(), height = getHeight(), u = Math.min(width, height);
        if (u <= 0) return;
        float k = Math.min(1, (System.nanoTime() - born) / 9e8f);
        float cx = width / 2, cy = height * .46f, r = u * .33f;
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(u * .06f);
        RectF box = new RectF(cx - r, cy - r, cx + r, cy + r);
        String label;
        if (kind == HUMIDITY) {
            p.setStyle(Paint.Style.STROKE);
            p.setColor(0x33888888);
            c.drawArc(box, 135, 270, false, p);
            p.setColor(theme.accent);
            c.drawArc(box, 135, 270 * k * w.humidity / 100f, false, p);
            text(c, "%" + w.humidity, cx, cy + u * .06f, u * .16f);
            label = "Nem";
        } else if (kind == WIND) {
            p.setStyle(Paint.Style.STROKE);
            p.setColor(0x55888888);
            c.drawCircle(cx, cy, r, p);
            text(c, "K", cx, cy - r + u * .11f, u * .08f);
            // Ok rüzgarın estiği yönü gösterir
            c.save();
            c.rotate((w.windDir + 180) * k, cx, cy);
            Path arrow = new Path();
            arrow.moveTo(cx, cy - r * .72f);
            arrow.lineTo(cx - r * .2f, cy - r * .3f);
            arrow.lineTo(cx + r * .2f, cy - r * .3f);
            arrow.close();
            p.setStyle(Paint.Style.FILL);
            p.setColor(theme.accent);
            c.drawPath(arrow, p);
            c.restore();
            text(c, Math.round(w.wind) + " km/s", cx, cy + u * .09f, u * .11f);
            label = "Rüzgar";
        } else if (kind == UV) {
            int[] colors = {0xFF4CD964, 0xFFFFD60A, 0xFFFF9500, 0xFFFF3B30, 0xFFAF52DE};
            float left = width * .1f, step = width * .8f / 5;
            for (int i = 0; i < 5; i++) {
                p.setStyle(Paint.Style.FILL);
                p.setColor(colors[i]);
                c.drawRect(left + i * step, cy, left + (i + 1) * step, cy + u * .1f, p);
            }
            float x = left + width * .8f * k * (float) Math.min(w.uv, 12) / 12f;
            p.setColor(theme.text);
            c.drawCircle(x, cy + u * .05f, u * .07f, p);
            text(c, String.valueOf(Math.round(w.uv)), cx, cy - u * .12f, u * .18f);
            label = "UV indeksi";
        } else {
            p.setStyle(Paint.Style.STROKE);
            p.setColor(0x55888888);
            RectF arc = new RectF(cx - r * 1.2f, cy - r * .9f, cx + r * 1.2f, cy + r * 1.3f);
            c.drawArc(arc, 180, 180, false, p);
            float day = progress();
            double a = Math.PI * (1 + day * k);
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xFFFFC83C);
            c.drawCircle(cx + (float) Math.cos(a) * r * 1.2f, cy + r * .2f + (float) Math.sin(a) * r * 1.1f, u * .08f, p);
            text(c, "↑ " + w.sunrise + "   ↓ " + w.sunset, cx, cy + u * .24f, u * .09f);
            label = "Güneş";
        }
        text(c, label, cx, height - u * .05f, u * .09f);
        if (k < 1) postInvalidateOnAnimation();
    }

    private static int minutes(String s) {
        try {
            String[] a = s.substring(s.indexOf('T') + 1).split(":");
            return Integer.parseInt(a[0]) * 60 + Integer.parseInt(a[1]);
        } catch (RuntimeException e) { return 0; }
    }

    private float progress() {
        int rise = minutes(w.sunrise), set = minutes(w.sunset);
        if (set <= rise) return .5f;
        return Math.max(0, Math.min(1, (minutes(w.now) - rise) / (float) (set - rise)));
    }
}
