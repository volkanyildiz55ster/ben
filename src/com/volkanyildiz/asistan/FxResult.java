package com.volkanyildiz.asistan;

import android.graphics.Canvas;
import android.graphics.Paint;

/** Başarıda yeşil, hatada kırmızı kısa çerçeve parlaması. */
final class FxResult {
    private float born = -9;
    private int color;

    void start(boolean good, float now) { born = now; color = good ? 0x3DFF8A : 0xFF4D6D; }
    void clear() { born = -9; }

    boolean draw(Canvas c, Paint add, float w, float h, float now, float d) {
        float k = (now - born) / .7f;
        if (k < 0 || k >= 1) return false;
        for (int i = 1; i <= 3; i++) {
            float width = i * 5 * d;
            int argb = FxDraw.argb((1 - k) * (130 - i * 30), color);
            FxDraw.line(c, add, 0, 0, w, 0, width, argb);
            FxDraw.line(c, add, 0, h, w, h, width, argb);
            FxDraw.line(c, add, 0, 0, 0, h, width, argb);
            FxDraw.line(c, add, w, 0, w, h, width, argb);
        }
        return true;
    }
}
