package com.volkanyildiz.asistan;

import android.graphics.Canvas;
import android.graphics.Paint;

/** Kozmik toz izi: parmak sürüklenince arkasında sönen ışık tozu. Düşükte kapalı. */
final class FxDust {
    private static final int MAX = 40;
    private static final float LIFE = .7f;
    private final float[] xs = new float[MAX], ys = new float[MAX], born = new float[MAX];
    private int next;

    FxDust() { clear(); }

    void add(float x, float y, float now) {
        xs[next] = x;
        ys[next] = y;
        born[next] = now;
        next = (next + 1) % MAX;
    }

    void clear() { for (int i = 0; i < MAX; i++) born[i] = -9; }

    boolean draw(Canvas c, Paint add, float now, float d) {
        boolean alive = false;
        for (int i = 0; i < MAX; i++) {
            float k = (now - born[i]) / LIFE;
            if (k < 0 || k >= 1) continue;
            alive = true;
            float size = (7 - 5 * k) * d;
            FxDraw.light(c, add, 3, xs[i] + (FxDraw.frac(i * .618f) - .5f) * 22 * d * k, ys[i] + 16 * d * k, size, size, 200 * (1 - k));
        }
        return alive;
    }
}
