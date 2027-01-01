package com.volkanyildiz.asistan;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;

/** Matrix yazısı: yanıt beklerken arka planda silik akan karakterler. Düşükte kapalı. */
final class FxMatrix {
    private static final String[] GLYPHS = {"0", "1", "7", "A", "E", "K", "N", "X", "Y", "Z", "+", "<", ">", "=", "*", "#"};
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

    void draw(Canvas c, float w, float h, float t, float d) {
        if (!Fx.on(Fx.MATRIX) || FxLevel.level == 0 || FxState.state != FxState.THINKING) return;
        p.setTypeface(Typeface.MONOSPACE);
        p.setTextSize(13 * d);
        float column = 20 * d, row = 16 * d;
        for (int i = 0; i * column < w; i++) {
            float head = FxDraw.frac(i * .618034f + t * (.12f + .15f * FxDraw.frac(i * .377f))) * (h + 10 * row);
            for (int j = 0; j < 9; j++) {
                p.setColor(FxDraw.argb((FxSkin.skin == FxSkin.SPACE ? 46 : 75) - j * 5, FxSkin.skin == FxSkin.SPACE ? FxDraw.TEAL & 0xFFFFFF : 0x4DFF8A));
                c.drawText(GLYPHS[(i * 7 + j * 3 + (int) (t * 8)) & 15], i * column, head - j * row, p);
            }
        }
    }
}
