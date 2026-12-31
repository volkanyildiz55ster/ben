package com.volkanyildiz.asistan;

import android.graphics.Canvas;
import android.graphics.Paint;

/** Elektrik arkı: ana butonlara dokununca çatallanan kısa şimşekler. Düşükte kapalı. */
final class FxArc {
    private float x, y, born = -9;

    void start(float px, float py, float now) { x = px; y = py; born = now; }
    void clear() { born = -9; }

    boolean draw(Canvas c, Paint add, float now, float d) {
        float k = (now - born) / .28f;
        if (k < 0 || k >= 1) return false;
        int step = (int) (now * 30);
        for (int bolt = 0; bolt < 5; bolt++) {
            double angle = bolt * 1.2566 + FxDraw.frac((bolt + step) * .618f) * .9;
            float px = x, py = y;
            for (int i = 1; i <= 5; i++) {
                float jitter = (FxDraw.frac((step + bolt * 7 + i) * .7548f) - .5f) * 14 * d;
                float nx = x + (float) Math.cos(angle) * i * 11 * d - (float) Math.sin(angle) * jitter;
                float ny = y + (float) Math.sin(angle) * i * 11 * d + (float) Math.cos(angle) * jitter;
                FxDraw.line(c, add, px, py, nx, ny, 1.4f * d, FxDraw.argb(230 * (1 - k), i < 3 ? FxDraw.ICE : FxDraw.TEAL));
                px = nx;
                py = ny;
            }
        }
        return true;
    }
}
