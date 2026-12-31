package com.volkanyildiz.asistan;

import android.graphics.Canvas;
import android.graphics.Paint;

/** Ses spektrumu: dinlerken ve konuşurken ses gücüne bağlı çubuklar. Düşükte az çubuk. */
final class FxSpectrum {
    static void draw(Canvas c, Paint add, float w, float h, float d) {
        if (!Fx.on(Fx.SPECTRUM) || FxState.state != FxState.LISTENING && FxState.state != FxState.SPEAKING) return;
        int n = FxLevel.level == 0 ? 9 : FxLevel.level == 1 ? 21 : 31;
        float span = w * .5f, step = span / n, left = (w - span) / 2, base = h - 4 * d;
        for (int i = 0; i < n; i++) {
            float wave = .35f + .65f * Math.abs(FxDraw.sin(FxState.t * 9 + i * 1.7f) * FxDraw.cos(FxState.t * 4 + i * .6f));
            float x = left + step * (i + .5f);
            FxDraw.line(c, add, x, base, x, base - 3 * d - 34 * d * FxState.loud * wave, step * .55f,
                    FxDraw.argb(210, FxState.color()));
        }
    }
}
