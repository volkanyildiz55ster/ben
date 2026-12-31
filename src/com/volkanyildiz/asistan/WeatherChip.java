package com.volkanyildiz.asistan;

import android.graphics.*;

/** Başlıktaki küçük hava ikonu (güneş, bulut, yağmur, kar, şimşek, sis). */
final class WeatherChip {
    private static final RectF box = new RectF();

    /** (x, y) ikonun merkezi, r yarıçapı. */
    static void draw(Canvas c, Paint p, int kind, boolean day, float x, float y, float r) {
        p.setShader(null);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(r * .22f);
        if (kind == Weather.CLEAR) {
            p.setStyle(Paint.Style.FILL);
            p.setColor(day ? 0xFFFFD34D : 0xFFD8E6FF);
            c.drawCircle(x, y, r * .55f, p);
            for (int i = 0; day && i < 8; i++) {
                float a = i * .785398f;
                c.drawLine(x + FxDraw.cos(a) * r * .78f, y + FxDraw.sin(a) * r * .78f, x + FxDraw.cos(a) * r, y + FxDraw.sin(a) * r, p);
            }
            return;
        }
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFFC9D6EA);
        c.drawCircle(x - r * .4f, y - r * .05f, r * .42f, p);
        c.drawCircle(x + r * .1f, y - r * .3f, r * .55f, p);
        c.drawCircle(x + r * .55f, y, r * .38f, p);
        box.set(x - r * .8f, y - r * .1f, x + r * .9f, y + r * .38f);
        c.drawRoundRect(box, r * .24f, r * .24f, p);
        if (kind == Weather.CLOUD) return;
        p.setColor(kind == Weather.STORM ? 0xFFFFD34D : kind == Weather.SNOW ? 0xFFFFFFFF : 0xFF5CC8FF);
        for (int i = -1; i <= 1; i++) {
            float px = x + i * r * .5f;
            if (kind == Weather.SNOW) c.drawCircle(px, y + r * .75f, r * .13f, p);
            else if (kind == Weather.FOG) { if (i == 0) c.drawLine(x - r * .7f, y + r * .75f, x + r * .7f, y + r * .75f, p); }
            else c.drawLine(px, y + r * .55f, px - r * .18f, y + r * .95f, p);
        }
    }
}
