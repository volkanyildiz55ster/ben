package com.volkanyildiz.asistan;

import android.graphics.*;

/** Holografik tarama: 10 saniyede bir panellerin üstünden yukarıdan aşağı ince bir ışık geçer. Düşükte kapalı. */
final class FxScanLine {
    private static final float EVERY = 10, TAKES = 1.8f;

    /** Panelin kendi 100 birimlik tuvaline çizer. top: panelin sahnedeki yeri, area: sahne yüksekliği (piksel). */
    static void draw(Canvas c, Paint add, float units, float unit, float top, float area, int color) {
        if (FxLevel.level == 0 || !Fx.on(Fx.SCAN)) return;
        float k = (FxState.t % EVERY) / TAKES;
        if (k > 1 || unit <= 0) return;
        float y = (k * area - top) / unit;
        if (y < 1 || y > units - 1) return;
        FxDraw.line(c, add, 3, y, 97, y, 3.5f, FxDraw.argb(40, color));
        FxDraw.line(c, add, 3, y, 97, y, .7f, FxDraw.argb(170, FxDraw.ICE));
    }
}
