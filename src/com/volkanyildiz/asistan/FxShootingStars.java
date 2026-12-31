package com.volkanyildiz.asistan;

import android.graphics.*;

/** Arada bir geçen kayan yıldız. */
final class FxShootingStars {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float next = 2.5f, start = -10, x, y;
    private int seed;
    private LinearGradient tail;
    private float length;

    void draw(Canvas c, float w, float h, float t) {
        if (tail == null || length != w * .22f) {
            length = w * .22f;
            tail = new LinearGradient(-length, 0, 0, 0, 0x00FFFFFF, 0xFFFFFFFF, Shader.TileMode.CLAMP);
        }
        if (t > next || next - t > 20) {
            start = t;
            seed++;
            x = w * (.05f + .6f * FxDraw.frac(seed * .618f));
            y = h * (.04f + .45f * FxDraw.frac(seed * .377f));
            next = t + 4 + 6 * FxDraw.frac(seed * .271f);
        }
        float k = (t - start) / .9f;
        if (k < 0 || k > 1) return;
        c.save();
        c.translate(x + k * w * .5f, y + k * w * .28f);
        c.rotate(29);
        paint.setShader(tail);
        paint.setStrokeWidth(length * .012f);
        paint.setAlpha((int) (255 * FxDraw.sin(k * 3.14159f)));
        c.drawLine(-length, 0, 0, 0, paint);
        c.restore();
    }
}
