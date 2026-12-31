package com.volkanyildiz.asistan;

import android.graphics.Canvas;
import android.graphics.Paint;

/** Gizli sürpriz: logoya 5 kez dokununca havai fişek. Düşükte kapalı. */
final class FxFireworks {
    private static final float LIFE = 3;
    private float born = -9;
    void start(float now) { born = now; }
    void clear() { born = -9; }

    boolean draw(Canvas c, Paint add, float w, float h, float now, float d) {
        float t = now - born;
        if (t < 0 || t >= LIFE) return false;
        int sparks = FxLevel.level == 2 ? 48 : 30;
        for (int burst = 0; burst < 5; burst++) {
            float k = (t - burst * .4f) / 1.3f;
            if (k < 0 || k >= 1) continue;
            float cx = w * (.18f + .64f * FxDraw.frac(burst * .618034f + .2f)), cy = h * (.15f + .35f * FxDraw.frac(burst * .754877f));
            float reach = w * .3f * (1 - (1 - k) * (1 - k));
            for (int i = 0; i < sparks; i++) {
                double a = i * Math.PI * 2 / sparks + burst;
                float r = reach * (.6f + .4f * FxDraw.frac(i * .377f));
                float x = cx + r * (float) Math.cos(a), y = cy + r * (float) Math.sin(a) + 60 * d * k * k;
                FxDraw.light(c, add, 3, x, y, 5 * d, 5 * d, 255 * (1 - k));
                FxDraw.line(c, add, x, y, x - (float) Math.cos(a) * 9 * d, y - (float) Math.sin(a) * 9 * d, 1.2f * d,
                        FxDraw.argb(170 * (1 - k), FxDraw.holo(burst * .23f)));
            }
        }
        return true;
    }
}
