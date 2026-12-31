package com.volkanyildiz.asistan;

import android.graphics.*;

/** Cevap gelirken kristalden dışa yayılan ışık halkaları ve dokunma patlaması. */
final class FxRings {
    private final float[] born = {-10, -10, -10, -10, -10};
    private int next;
    private float last = -10, burstX, burstY, burstAt = -10;

    void pulse() {
        born[next] = FxState.t;
        next = (next + 1) % born.length;
        last = FxState.t;
    }

    void burst(float x, float y) {
        burstX = x;
        burstY = y;
        burstAt = FxState.t;
    }

    void draw(Canvas c, Paint add, float cx, float cy, float r, float density) {
        if (FxState.state == FxState.SPEAKING && (FxState.t - last > .45f || FxState.t < last)) pulse();
        add.setStyle(Paint.Style.STROKE);
        for (int i = 0; i < born.length; i++) {
            float k = (FxState.t - born[i]) / 1.5f;
            if (k < 0 || k >= 1) continue;
            float radius = r * (.7f + 1.2f * k);
            int color = i % 2 == 0 ? FxDraw.FUCHSIA : FxDraw.TEAL;
            add.setStrokeWidth(7 * density * (1 - k));
            add.setColor(FxDraw.argb(50 * (1 - k), color));
            c.drawCircle(cx, cy, radius, add);
            add.setStrokeWidth(1.6f * density);
            add.setColor(FxDraw.argb(220 * (1 - k), color));
            c.drawCircle(cx, cy, radius, add);
        }
        float k = (FxState.t - burstAt) / .7f;
        if (k < 0 || k >= 1) return;
        for (int i = 0; i < 16; i++) {
            float a = i * .3927f, in = r * .8f * k, out = in + r * .25f * (1 - k);
            FxDraw.line(c, add, burstX + FxDraw.cos(a) * in, burstY + FxDraw.sin(a) * in, burstX + FxDraw.cos(a) * out,
                    burstY + FxDraw.sin(a) * out, 2.5f * density * (1 - k), FxDraw.argb(255 * (1 - k), FxDraw.holo(i / 16f)));
        }
    }
}
