package com.volkanyildiz.asistan;

import android.graphics.*;

/** Gizli sürpriz: logoya 5 kez dokununca kısa yıldız yağmuru. */
final class FxStarRain {
    private static final float LIFE = 3;
    private float born = -9;

    void start(float now) { born = now; }

    void clear() { born = -9; }

    boolean draw(Canvas c, Paint add, float w, float h, float now, float d) {
        float t = now - born;
        if (t < 0 || t >= LIFE) return false;
        float fade = Math.min(1, (LIFE - t) * 1.5f);
        int n = FxLevel.level == 0 ? 20 : FxLevel.level == 1 ? 50 : 90;
        for (int i = 0; i < n; i++) {
            float speed = .55f + FxDraw.frac(i * .377f) * .6f;
            float y = (t * speed - FxDraw.frac(i * .754877f) * .8f) * h;
            if (y < 0 || y > h) continue;
            float x = FxDraw.frac(i * .618034f) * w * 1.2f - y * .18f;
            FxDraw.line(c, add, x + 7 * d, y - 38 * d, x, y, 1.5f * d, FxDraw.argb(120 * fade, FxDraw.holo(i * .13f)));
            FxDraw.light(c, add, 4, x, y, 6 * d, 6 * d, 255 * fade);
        }
        return true;
    }
}
