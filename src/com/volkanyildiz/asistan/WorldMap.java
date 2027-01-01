package com.volkanyildiz.asistan;

import android.graphics.*;

/** Noktalı dünya: düz harita ve dönen küre. Kara maskesi Natural Earth 110m verisinden (kamu malı) üretildi. */
final class WorldMap {
    static final int COLS = 96, ROWS = 36;
    /** 82K - 58G arası; her satır 96 bit. */
    private static final String[] LAND = {
            "000003fbffe0060000600000",
            "00014503ffe00000c03c0000",
            "0001f4d07f80000223ffc700",
            "0fffd1cc3f00000000000000",
            "0fffffde38301fbffffffffe",
            "0e7ffe1808007bffffffff9c",
            "0007ff0f000233fffffff820",
            "0003ffdf80017ffffffffc00",
            "0003fffec000fffffffff800",
            "0001fffd0000ef7bfffff000",
            "0001fff8000307d9ffffe400",
            "0001fff0000321fbffff8400",
            "00007fe00003e07fffff1000",
            "00007e000007ffffffff8000",
            "00001c20000fffb8ffff0000",
            "00000c00001fffff1f7c0000",
            "00000700000fffde0c708000",
            "000000c0001fffe808388000",
            "0000004f000ffffc08080000",
            "0000001f8007fff804004000",
            "0000001fc0001ff000320000",
            "0000003ff0003fe000169000",
            "0000003ffe001fc000000600",
            "0000001ffe001fe000000100",
            "0000000ffc001fe000001000",
            "00000007fc001fc800007a00",
            "00000007f8000f880001ff00",
            "00000007e0000f880003ff80",
            "00000007e0000f800001ff80",
            "00000007c000070000018f80",
            "000000078000000000000702",
            "0000000e0000000000000000",
            "0000000e0000000000000004",
            "0000000c0000000000000000",
            "0000000c0000000000000000",
            "000000000000000000000000"};
    private static float[] flat, lon, lat;
    private final float[] near = new float[2400], far = new float[2400];

    /** Haritadaki yer: 0..1. */
    static float mapX(double longitude) { return (float) ((longitude + 180) / 360); }
    static float mapY(double latitude) { return (float) Math.max(0, Math.min(1, (82 - latitude) / 140)); }

    private static void build() {
        int n = 0;
        float[] a = new float[COLS * ROWS * 2], b = new float[COLS * ROWS], d = new float[COLS * ROWS];
        for (int j = 0; j < ROWS; j++)
            for (int i = 0; i < COLS; i++) {
                int digit = Character.digit(LAND[j].charAt(i / 4), 16);
                if ((digit >> (3 - i % 4) & 1) == 0) continue;
                a[n * 2] = (i + .5f) / COLS;
                a[n * 2 + 1] = (j + .5f) / ROWS;
                b[n] = (float) Math.toRadians(-180 + (i + .5f) * 3.75f);
                d[n++] = (float) Math.toRadians(82 - (j + .5f) * 140f / ROWS);
            }
        lon = java.util.Arrays.copyOf(b, n);
        lat = java.util.Arrays.copyOf(d, n);
        flat = java.util.Arrays.copyOf(a, n * 2);
    }

    /** Harita tek seferde çizilen noktalardan oluşur; yer değişmedikçe diziler yeniden kurulmaz. */
    void flat(Canvas c, Paint p, float x, float y, float w, int color) {
        if (placed == null) {
            if (flat == null) build();
            placed = new float[flat.length];
            for (int i = 0; i < flat.length; i += 2) {
                placed[i] = x + flat[i] * w;
                placed[i + 1] = y + flat[i + 1] * w * 140 / 360;
            }
        }
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.SQUARE);
        p.setStrokeWidth(w / COLS * .7f);
        p.setColor(color);
        c.drawPoints(placed, p);
    }

    private float[] placed;

    /** Dönen küre: arka yüz silik, ön yüz parlak noktalar; üstünde enlem ve boylam çizgileri. */
    void globe(Canvas c, Paint add, RectF box, float cx, float cy, float r, float turn, float bright, int color) {
        if (flat == null) build();
        int f = 0, b = 0;
        float ct = .94f, st = .34f; // eksen eğikliği
        int step = FxLevel.level == 0 ? 2 : 1;
        for (int i = 0; i < lon.length; i += step) {
            float cl = FxDraw.cos(lat[i]), a = lon[i] + turn;
            float px = cl * FxDraw.sin(a), z = cl * FxDraw.cos(a), py = -FxDraw.sin(lat[i]);
            float y2 = py * ct + z * st, z2 = z * ct - py * st;
            if (z2 > 0 && f < near.length) { near[f++] = cx + px * r; near[f++] = cy + y2 * r; }
            else if (z2 <= 0 && b < far.length) { far[b++] = cx + px * r; far[b++] = cy + y2 * r; }
        }
        add.setStrokeCap(Paint.Cap.ROUND);
        add.setStyle(Paint.Style.STROKE);
        add.setStrokeWidth(r * .022f);
        add.setColor(FxDraw.argb(55 * bright, color));
        c.drawPoints(far, 0, b, add);
        add.setStrokeWidth(r * .034f);
        add.setColor(FxDraw.argb(215 * bright, color));
        c.drawPoints(near, 0, f, add);
        add.setStrokeWidth(r * .009f);
        add.setColor(FxDraw.argb(70 * bright, color));
        for (int i = 0; i < 5; i++) {
            float k = Math.abs(FxDraw.cos(turn + i * .6283f));
            box.set(cx - r * k, cy - r, cx + r * k, cy + r);
            c.drawOval(box, add);
        }
        for (int i = -2; i <= 2; i++) {
            float q = i * .42f, w = (float) Math.sqrt(1 - q * q) * r;
            box.set(cx - w, cy + q * ct * r - w * st * .5f, cx + w, cy + q * ct * r + w * st * .5f);
            c.drawOval(box, add);
        }
        add.setStrokeWidth(r * .018f);
        add.setColor(FxDraw.argb(170 * bright, color));
        c.drawCircle(cx, cy, r, add);
    }
}
