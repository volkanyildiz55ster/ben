package com.volkanyildiz.asistan;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PathMeasure;

/** Neon çerçeve akışı: seçili (büyümüş) panelin kenarında dönen ışık. Düşükte sabit kalın çerçeve. */
final class FxNeonFrame {
    private final PathMeasure measure = new PathMeasure();
    private final float[] at = new float[2];

    void draw(Canvas c, Paint add, Path outline, int color) {
        if (!Fx.on(Fx.NEON)) return;
        add.setStyle(Paint.Style.STROKE);
        if (FxLevel.level == 0) {
            add.setStrokeWidth(1.8f);
            add.setColor(FxDraw.argb(230, color));
            c.drawPath(outline, add);
            return;
        }
        measure.setPath(outline, false);
        float length = measure.getLength();
        add.setStyle(Paint.Style.FILL);
        for (int i = 0; i < 22; i++) {
            float k = FxDraw.frac(FxState.t * .35f - i * .008f);
            if (!measure.getPosTan(k * length, at, null)) continue;
            add.setColor(FxDraw.argb(255 - i * 11, i < 3 ? FxDraw.ICE : color));
            c.drawCircle(at[0], at[1], 1.7f - i * .05f, add);
        }
    }
}
