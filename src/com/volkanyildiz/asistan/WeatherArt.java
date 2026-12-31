package com.volkanyildiz.asistan;

import android.content.Context;
import android.graphics.*;
import android.view.View;

/** Hava durumuna özel çizim: güneş, ay, bulut, yağmur, kar, sis, şimşek. */
public class WeatherArt extends View {
    private final int kind;
    private final boolean day, sky, animated;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

    public WeatherArt(Context c, int code, boolean day, boolean sky, boolean animated) {
        super(c);
        this.kind = Weather.category(code);
        this.day = day;
        this.sky = sky;
        this.animated = animated;
        setContentDescription(Weather.describe(code));
    }

    private void cloud(Canvas c, float x, float y, float r, int color) {
        p.setColor(color);
        c.drawCircle(x - r, y, r * .7f, p);
        c.drawCircle(x, y - r * .45f, r, p);
        c.drawCircle(x + r, y, r * .75f, p);
        c.drawRect(x - r, y, x + r, y + r * .7f, p);
    }

    @Override protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight(), u = Math.min(w, h);
        if (u <= 0) return;
        float t = animated ? (System.nanoTime() / 1000000 % 3600000) / 1000f : 0;
        if (sky) {
            int top = kind == CLEAR() ? (day ? 0xFF2E8BE6 : 0xFF0B1440) : day ? 0xFF51708C : 0xFF18202E;
            int bottom = kind == CLEAR() ? (day ? 0xFF8FD0FF : 0xFF2A3570) : day ? 0xFF9DB2C4 : 0xFF33405A;
            p.setShader(new LinearGradient(0, 0, 0, h, top, bottom, Shader.TileMode.CLAMP));
            c.drawRoundRect(new RectF(0, 0, w, h), u * .12f, u * .12f, p);
            p.setShader(null);
        }
        float cx = w / 2, cy = h / 2;
        if (kind == Weather.CLEAR || kind == Weather.CLOUD) {
            float sx = kind == Weather.CLOUD ? cx + u * .18f : cx, sy = kind == Weather.CLOUD ? cy - u * .16f : cy;
            if (day) {
                p.setColor(0xFFFFC83C);
                c.drawCircle(sx, sy, u * .2f, p);
                p.setStrokeWidth(u * .035f);
                p.setStrokeCap(Paint.Cap.ROUND);
                for (int i = 0; i < 10; i++) {
                    double a = i * Math.PI / 5 + t * .5;
                    float cos = (float) Math.cos(a), sin = (float) Math.sin(a);
                    c.drawLine(sx + cos * u * .26f, sy + sin * u * .26f, sx + cos * u * .34f, sy + sin * u * .34f, p);
                }
            } else {
                Path moon = new Path(), bite = new Path();
                moon.addCircle(sx, sy, u * .22f, Path.Direction.CW);
                bite.addCircle(sx + u * .11f, sy - u * .07f, u * .19f, Path.Direction.CW);
                moon.op(bite, Path.Op.DIFFERENCE);
                p.setColor(0xFFF2E9B8);
                c.drawPath(moon, p);
                for (int i = 0; i < 12; i++) {
                    p.setColor(((int) (140 + 110 * Math.sin(t * 2 + i)) << 24) | 0xFFFFFF);
                    c.drawCircle((i * 97 % 100) / 100f * w, (i * 53 % 100) / 100f * h, u * .008f, p);
                }
            }
        }
        float drift = (float) Math.sin(t * .8f) * u * .05f;
        if (kind == Weather.CLOUD) cloud(c, cx - u * .06f + drift, cy + u * .06f, u * .2f, 0xFFE8EEF4);
        if (kind == Weather.RAIN || kind == Weather.SNOW || kind == Weather.STORM) {
            cloud(c, cx + drift, cy - u * .1f, u * .2f, kind == Weather.STORM ? 0xFF6B7488 : 0xFFD5DEE8);
            for (int i = 0; i < 14; i++) {
                float k = (t * (kind == Weather.SNOW ? .35f : 1.3f) + i * .173f) % 1;
                float x = cx - u * .32f + (i * 37 % 14) * u * .048f, y = cy + u * .08f + k * u * .36f;
                if (kind == Weather.SNOW) {
                    p.setColor(0xFFFFFFFF);
                    c.drawCircle(x + (float) Math.sin(t * 2 + i) * u * .02f, y, u * .018f, p);
                } else {
                    p.setColor(0xFF62C4FF);
                    p.setStrokeWidth(u * .016f);
                    c.drawLine(x, y, x - u * .02f, y + u * .06f, p);
                }
            }
            if (kind == Weather.STORM && (!animated || t % 2.2f < .25f)) {
                Path bolt = new Path();
                bolt.moveTo(cx + u * .03f, cy);
                bolt.lineTo(cx - u * .09f, cy + u * .22f);
                bolt.lineTo(cx, cy + u * .21f);
                bolt.lineTo(cx - u * .06f, cy + u * .42f);
                bolt.lineTo(cx + u * .13f, cy + u * .14f);
                bolt.lineTo(cx + u * .03f, cy + u * .15f);
                bolt.close();
                p.setColor(0xFFFFE14D);
                c.drawPath(bolt, p);
            }
        }
        if (kind == Weather.FOG) {
            p.setStrokeWidth(u * .07f);
            p.setStrokeCap(Paint.Cap.ROUND);
            for (int i = 0; i < 5; i++) {
                float x = cx + (float) Math.sin(t * .7f + i * 1.7f) * u * .1f, y = cy - u * .28f + i * u * .14f;
                p.setColor(0xCCDDE6EE);
                c.drawLine(x - u * .3f, y, x + u * .3f, y, p);
            }
        }
        if (animated) postInvalidateDelayed(40);
    }

    private static int CLEAR() { return Weather.CLEAR; }
}
