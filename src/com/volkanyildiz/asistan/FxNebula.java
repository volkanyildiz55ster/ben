package com.volkanyildiz.asistan;

import android.graphics.*;

/** Yavaşça dalgalanan nebula: RadialGradient lekeleri bir kez hazırlanır, her karede yalnızca yer değiştirir. */
final class FxNebula {
    private final Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final RectF box = new RectF();
    private final Bitmap[] clouds = new Bitmap[4];
    /** x, y, yarıçap (genişliğe oranla), saydamlık. */
    private static final float[][] AT = {{.1f, .2f, .8f, 80}, {.95f, .38f, .75f, 85}, {.25f, .62f, .7f, 46}, {.85f, .78f, .7f, 55}};
    private final int[] colors = {FxDraw.VIOLET, FxDraw.BLUE, FxDraw.TEAL, FxDraw.FUCHSIA};

    FxNebula() {
        for (int i = 0; i < 4; i++) clouds[i] = FxDraw.sprite(colors[i], 128);
    }

    void draw(Canvas c, float w, float h, float t) {
        for (int i = 0; i < (FxLevel.level == 0 ? 2 : 4); i++) {
            float x = w * AT[i][0] + FxDraw.sin(t * .11f + i * 1.7f) * w * .09f;
            float y = h * AT[i][1] + FxDraw.cos(t * .08f + i * 2.3f) * h * .04f;
            // Yatay ekranda lekeler büyüyüp yazıları bastırmasın
            float r = Math.min(w, h * .6f) * AT[i][2] * (1 + .08f * FxDraw.sin(t * .17f + i));
            paint.setAlpha((int) AT[i][3]);
            box.set(x - r, y - r, x + r, y + r);
            c.drawBitmap(clouds[i], null, box, paint);
        }
    }
}
