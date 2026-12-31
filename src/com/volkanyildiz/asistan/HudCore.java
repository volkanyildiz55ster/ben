package com.volkanyildiz.asistan;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;

/** Holografik yapay zekâ çekirdeği: petek zemin, zırh dilimleri, dönen halkalar ve ses çubukları. */
final class HudCore {
    static final int CYAN = 0x36D6FF;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF box = new RectF();

    /** rgb: ana renk (24 bit). level: 0..1 ses şiddeti. speed: hareket hızı. */
    void draw(Canvas c, float w, float h, float t, float speed, float level, int rgb) {
        float cx = w / 2, cy = h * .38f, r = Math.min(w * .39f, h * .2f), u = r / 100;
        float beat = .5f + .5f * (float) Math.sin(t * 2.4f * speed);

        // Petek zemin
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(Math.max(1, u * .5f));
        float cell = w / 11, row = cell * .866f;
        for (int j = 0; j * row < h + cell; j++)
            for (int i = 0; i * cell * 1.5f < w + cell; i++) {
                float x = i * cell * 1.5f + (j % 2) * cell * .75f, y = j * row;
                float near = Math.max(0, 1 - (float) Math.hypot(x - cx, y - cy) / (r * 2.6f));
                paint.setColor(argb((int) (14 + 46 * near), CYAN));
                polygon(c, x, y, cell * .46f, 6, 0);
            }

        // Merkez ışıması
        paint.setStyle(Paint.Style.FILL);
        for (int i = 10; i >= 1; i--) {
            paint.setColor(argb(9 + (int) (8 * beat), rgb));
            c.drawCircle(cx, cy, r * (.18f + .075f * i), paint);
        }

        // Dış ölçek çizgileri
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1.2f * u);
        for (int i = 0; i < 90; i++) {
            double a = Math.PI * 2 * i / 90 + t * .06f;
            float from = i % 5 == 0 ? 112 : 116;
            paint.setColor(argb(i % 5 == 0 ? 190 : 90, CYAN));
            line(c, cx, cy, a, from * u, 121 * u);
        }
        ring(c, cx, cy, 108 * u, t * 24 * speed, 3, 70, 2.5f * u, argb(220, CYAN));
        ring(c, cx, cy, 101 * u, -t * 38 * speed, 6, 26, 1.2f * u, argb(160, rgb));

        // Sivri zırh dilimleri
        paint.setStyle(Paint.Style.FILL);
        for (int i = 0; i < 8; i++) {
            double a = Math.PI * 2 * i / 8 - t * .12f * speed;
            float out = (i % 2 == 0 ? 95 : 86) + 3 * beat;
            path.reset();
            point(cx, cy, a - .30, 70 * u, true);
            point(cx, cy, a - .16, (out - 7) * u, false);
            point(cx, cy, a, out * u, false);
            point(cx, cy, a + .16, (out - 7) * u, false);
            point(cx, cy, a + .30, 70 * u, false);
            path.close();
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(argb(55, rgb));
            c.drawPath(path, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(1.6f * u);
            paint.setColor(argb(230, rgb));
            c.drawPath(path, paint);
        }

        // Ses çubukları
        paint.setStrokeWidth(1.8f * u);
        for (int i = 0; i < 64; i++) {
            double a = Math.PI * 2 * i / 64;
            float wave = (float) Math.abs(Math.sin(t * 5 * speed + i * .7) * Math.cos(t * 2 + i * .23));
            paint.setColor(argb(200, i % 8 == 0 ? CYAN : rgb));
            line(c, cx, cy, a, 49 * u, (52 + 15 * wave * (.25f + level)) * u);
        }
        ring(c, cx, cy, 45 * u, t * 90 * speed, 2, 120, 3 * u, argb(235, CYAN));

        // Altıgen çekirdek
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(3 * u);
        paint.setColor(argb(255, rgb));
        polygon(c, cx, cy, (34 + 3 * beat) * u, 6, t * .5f * speed);
        paint.setStrokeWidth(1.4f * u);
        polygon(c, cx, cy, 25 * u, 6, -t * .8f * speed);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(argb(120, rgb));
        c.drawCircle(cx, cy, (15 + 5 * beat) * u, paint);
        paint.setColor(argb(255, 0xFFE9E4));
        c.drawCircle(cx, cy, (7 + 3 * beat) * u, paint);

        // Yörünge noktaları
        for (int i = 0; i < 3; i++) {
            double a = t * (.7f + i * .25f) * speed + i * 2.1;
            paint.setColor(argb(255, i == 1 ? rgb : CYAN));
            c.drawCircle(cx + (float) Math.cos(a) * 108 * u, cy + (float) Math.sin(a) * 108 * u, 3.2f * u, paint);
        }

        // Köşe ayraçları
        paint.setStrokeWidth(2 * u);
        paint.setColor(argb(170, CYAN));
        float bx = Math.min(w * .46f, 132 * u), by = 132 * u, len = 18 * u;
        for (int sx = -1; sx <= 1; sx += 2)
            for (int sy = -1; sy <= 1; sy += 2) {
                c.drawLine(cx + sx * bx, cy + sy * by, cx + sx * (bx - len), cy + sy * by, paint);
                c.drawLine(cx + sx * bx, cy + sy * by, cx + sx * bx, cy + sy * (by - len), paint);
            }
        paint.setStyle(Paint.Style.FILL);
    }

    private static int argb(int alpha, int rgb) { return (alpha << 24) | rgb; }

    private void ring(Canvas c, float cx, float cy, float r, float turn, int count, float sweep, float width, int color) {
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(width);
        paint.setColor(color);
        box.set(cx - r, cy - r, cx + r, cy + r);
        for (int i = 0; i < count; i++) c.drawArc(box, turn + i * 360f / count, sweep, false, paint);
    }

    private void line(Canvas c, float cx, float cy, double a, float from, float to) {
        float x = (float) Math.cos(a), y = (float) Math.sin(a);
        c.drawLine(cx + x * from, cy + y * from, cx + x * to, cy + y * to, paint);
    }

    private void point(float cx, float cy, double a, float r, boolean first) {
        float x = cx + (float) Math.cos(a) * r, y = cy + (float) Math.sin(a) * r;
        if (first) path.moveTo(x, y); else path.lineTo(x, y);
    }

    private void polygon(Canvas c, float cx, float cy, float r, int sides, float turn) {
        path.reset();
        for (int i = 0; i < sides; i++) point(cx, cy, turn + Math.PI * 2 * i / sides, r, i == 0);
        path.close();
        c.drawPath(path, paint);
    }
}
