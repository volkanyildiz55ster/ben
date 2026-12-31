package com.volkanyildiz.asistan;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;

/** Holografik enerji çekirdeği: elektrik arkları, 3B yörünge halkaları, şok dalgaları ve kıvılcımlar. */
final class HudCore {
    static final int CYAN = 0x36D6FF;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();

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

        // Şok dalgaları
        paint.setStyle(Paint.Style.STROKE);
        for (int i = 0; i < 3; i++) {
            float k = frac(t * .38f * speed + i / 3f);
            paint.setStrokeWidth((5 * (1 - k) + .5f) * u);
            paint.setColor(argb((int) (150 * (1 - k)), i == 1 ? CYAN : rgb));
            c.drawCircle(cx, cy, (28 + 100 * k) * u, paint);
        }

        // Dış ölçek
        paint.setStrokeWidth(1.2f * u);
        for (int i = 0; i < 72; i++) {
            double a = Math.PI * 2 * i / 72 - t * .08f;
            float lit = frac(i / 72f - t * .25f * speed);
            paint.setColor(argb(40 + (int) (190 * lit * lit * lit), CYAN));
            line(c, cx, cy, a, 114 * u, 123 * u);
        }

        // İçeri çekilen kıvılcımlar
        paint.setStrokeWidth(1.6f * u);
        for (int i = 0; i < 46; i++) {
            float k = frac(t * (.22f + .3f * noise(i)) * speed + noise(i + 50));
            double a = noise(i + 100) * Math.PI * 2 + k * 1.6;
            float from = (118 - 88 * k) * u;
            paint.setColor(argb((int) (230 * Math.sin(k * Math.PI)), i % 4 == 0 ? CYAN : rgb));
            line(c, cx, cy, a, from, from + (3 + 9 * k) * u);
        }

        // 3B yörünge halkaları (arka yarı soluk, ön yarı parlak)
        for (int i = 0; i < 3; i++) {
            double tilt = i * Math.PI / 3 + t * .22f * speed;
            float flat = .24f + .16f * (float) Math.sin(t * .8f + i * 2);
            orbit(c, cx, cy, 98 * u, 98 * u * flat, tilt, i == 1 ? rgb : CYAN, u);
            double a = t * (1.4f + i * .4f) * speed + i * 2;
            float x = (float) Math.cos(a) * 98 * u, y = (float) Math.sin(a) * 98 * u * flat;
            float px = cx + x * (float) Math.cos(tilt) - y * (float) Math.sin(tilt);
            float py = cy + x * (float) Math.sin(tilt) + y * (float) Math.cos(tilt);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(argb(70, i == 1 ? rgb : CYAN));
            c.drawCircle(px, py, 8 * u, paint);
            paint.setColor(0xFFFFFFFF);
            c.drawCircle(px, py, 3 * u, paint);
        }

        // Elektrik arkları: saniyede 14 kez yeni yol
        int step = (int) (t * 14);
        int arcs = 5 + (int) (5 * Math.min(1, level));
        paint.setStyle(Paint.Style.STROKE);
        for (int i = 0; i < arcs; i++) {
            double a = noise(i * 31 + step / 5) * Math.PI * 2;
            float reach = (52 + 34 * noise(i * 7 + step / 3) + 14 * level) * u;
            path.reset();
            point(cx, cy, a, 22 * u, true);
            for (int n = 1; n <= 6; n++) {
                float f = n / 6f;
                double bend = (noise(step * 13 + i * 17 + n) - .5) * .5;
                point(cx, cy, a + bend, 22 * u + (reach - 22 * u) * f, false);
            }
            paint.setStrokeWidth(5 * u);
            paint.setColor(argb(60, rgb));
            c.drawPath(path, paint);
            paint.setStrokeWidth(1.3f * u);
            paint.setColor(argb(235, i % 3 == 0 ? CYAN : 0xFFD9D2));
            c.drawPath(path, paint);
        }

        // Kaynayan plazma küresi
        paint.setStyle(Paint.Style.FILL);
        for (int layer = 0; layer < 3; layer++) {
            path.reset();
            for (int n = 0; n < 48; n++) {
                double a = Math.PI * 2 * n / 48;
                float wob = (float) (Math.sin(a * 3 + t * 3 * speed + layer) + Math.sin(a * 5 - t * 4 * speed));
                point(cx, cy, a, (30 - layer * 7 + 2 * beat + wob * (1.6f + 3 * level)) * u, n == 0);
            }
            path.close();
            paint.setColor(argb(90 + layer * 60, layer == 2 ? 0xFFE9E4 : rgb));
            c.drawPath(path, paint);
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

    private static float frac(float v) { return v - (float) Math.floor(v); }

    /** Tekrarlanabilir 0..1 sözde rastgele sayı. */
    private static float noise(int n) { return frac((float) (Math.sin(n * 12.9898) * 43758.5453)); }

    private void orbit(Canvas c, float cx, float cy, float rx, float ry, double tilt, int rgb, float u) {
        float cos = (float) Math.cos(tilt), sin = (float) Math.sin(tilt), lx = 0, ly = 0;
        paint.setStyle(Paint.Style.STROKE);
        for (int n = 0; n <= 60; n++) {
            double a = Math.PI * 2 * n / 60;
            float x = (float) Math.cos(a) * rx, y = (float) Math.sin(a) * ry;
            float px = cx + x * cos - y * sin, py = cy + x * sin + y * cos;
            if (n > 0) {
                boolean front = Math.sin(a) > 0;
                paint.setStrokeWidth((front ? 2.4f : 1) * u);
                paint.setColor(argb(front ? 220 : 75, rgb));
                c.drawLine(lx, ly, px, py, paint);
            }
            lx = px;
            ly = py;
        }
    }

    private static int argb(int alpha, int rgb) { return (alpha << 24) | rgb; }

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
