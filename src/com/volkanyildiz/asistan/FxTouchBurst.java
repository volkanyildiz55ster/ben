package com.volkanyildiz.asistan;

import android.graphics.*;

/** Dokunulan yerde küçük ışık patlaması ve parçacıklar; Düşükte yalnızca küçük halka. */
final class FxTouchBurst {
    private static final int MAX = 5;
    private static final float LIFE = .55f;
    private final float[] x = new float[MAX], y = new float[MAX], born = {-9, -9, -9, -9, -9};
    private int next;

    void add(float px, float py, float now) {
        x[next] = px;
        y[next] = py;
        born[next] = now;
        next = (next + 1) % MAX;
    }

    void clear() { java.util.Arrays.fill(born, -9); }

    /** Sürüyorsa true döner. */
    boolean draw(Canvas c, Paint add, float now, float d) {
        boolean alive = false;
        for (int i = 0; i < MAX; i++) {
            float k = (now - born[i]) / LIFE;
            if (k < 0 || k >= 1) continue;
            alive = true;
            add.setStyle(Paint.Style.STROKE);
            add.setStrokeWidth(2 * d * (1 - k));
            add.setColor(FxDraw.argb(200 * (1 - k), FxDraw.TEAL));
            c.drawCircle(x[i], y[i], (6 + 20 * k) * d, add);
            if (FxLevel.level == 0) continue;
            FxDraw.light(c, add, 0, x[i], y[i], 22 * d, 22 * d, 150 * (1 - k) * (1 - k));
            int n = FxLevel.level == 1 ? 7 : 12;
            for (int j = 0; j < n; j++) {
                float a = j * 6.2832f / n + i, far = (10 + 34 * k + (j % 3) * 5 * k) * d, s = 3.5f * d * (1 - k);
                FxDraw.light(c, add, j % 4, x[i] + FxDraw.cos(a) * far, y[i] + FxDraw.sin(a) * far, s, s, 255 * (1 - k));
            }
        }
        return alive;
    }
}
