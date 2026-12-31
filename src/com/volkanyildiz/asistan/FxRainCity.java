package com.volkanyildiz.asistan;

import android.graphics.*;

/** Siberpunk tema: neon pencereli şehir silueti ve yağmur. Siluet bir kez çizilip saklanır. */
final class FxRainCity {
    private static final int MAX = 110;
    private final float[] lines = new float[MAX * 4];
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private Bitmap city;

    void size(int w, int h) {
        if (w <= 0 || h <= 0) return;
        int ch = Math.max(1, h / 2);
        city = Bitmap.createBitmap(w, ch, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(city);
        for (int layer = 0; layer < 2; layer++) {
            float x = 0;
            for (int i = 0; x < w; i++) {
                float bw = w * (.07f + .09f * FxDraw.frac(i * .618f + layer * .3f));
                float top = ch * (.2f + .2f * layer + .4f * FxDraw.frac(i * .377f + layer * .71f));
                p.setColor(layer == 0 ? 0xAA2A0E4A : 0xFF0C0418);
                c.drawRect(x, top, x + bw - 2, ch, p);
                float cell = w * .016f;
                for (int row = 0; top + cell * (row * 1.9f + 1) < ch; row++)
                    for (int col = 0; cell * (col * 1.8f + 2) < bw; col++) {
                        float seed = FxDraw.frac((i * 7 + row * 13 + col * 29 + layer) * .618034f);
                        if (seed > .3f) continue;
                        p.setColor(FxDraw.argb(layer == 0 ? 90 : 170, seed > .18f ? 0xFFE14D : seed > .08f ? 0xFF2E97 : 0x35E8FF));
                        float wx = x + cell * (col * 1.8f + .8f), wy = top + cell * (row * 1.9f + .9f);
                        c.drawRect(wx, wy, wx + cell * .8f, wy + cell, p);
                    }
                x += bw;
            }
        }
    }

    void draw(Canvas c, float w, float h, float t, float density) {
        if (city == null) return;
        p.setAlpha(255);
        p.setColor(0xFFFFFFFF);
        c.drawBitmap(city, 0, h - city.getHeight(), p);
        int n = FxLevel.level == 0 ? 30 : FxLevel.level == 1 ? 70 : MAX;
        for (int i = 0; i < n; i++) {
            float x = FxDraw.frac(i * .618034f - t * .03f) * w, y = FxDraw.frac(i * .754877f + t * (.9f + (i % 5) * .12f)) * h;
            lines[i * 4] = x;
            lines[i * 4 + 1] = y;
            lines[i * 4 + 2] = x - 3 * density;
            lines[i * 4 + 3] = y + (10 + i % 3 * 5) * density;
        }
        p.setStrokeWidth(density);
        p.setColor(0x55C9A8FF);
        c.drawLines(lines, 0, n * 4, p);
    }
}
