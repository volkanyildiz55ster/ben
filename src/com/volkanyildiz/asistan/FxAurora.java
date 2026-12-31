package com.volkanyildiz.asistan;

import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;

/** Aurora perdesi: üstte yavaşça dalgalanan kuzey ışıkları. Düşükte sabit renk geçişi. */
final class FxAurora {
    private final Paint[] paints = new Paint[3];
    private final Path path = new Path();
    private float height;

    void draw(Canvas c, float w, float h, float t) {
        if (!Fx.on(Fx.AURORA)) return;
        if (height != h) {
            height = h;
            int[] colors = {0x4DFFA6, 0x2CF5E0, 0xA46BFF};
            for (int i = 0; i < 3; i++) {
                paints[i] = new Paint(Paint.ANTI_ALIAS_FLAG);
                paints[i].setShader(new LinearGradient(0, h * .02f, 0, h * .36f, new int[]{colors[i], 0x50000000 | colors[i], colors[i]},
                        new float[]{0, .4f, 1}, Shader.TileMode.CLAMP));
            }
        }
        float move = FxLevel.level == 0 ? 0 : t * .25f;
        for (int i = 0; i < 3; i++) {
            path.rewind();
            path.moveTo(0, 0);
            for (int x = 0; x <= 12; x++)
                path.lineTo(w * x / 12f, h * (.16f + .05f * i + .06f * FxDraw.sin(move * (1 + i * .4f) + x * .6f + i * 2)));
            path.lineTo(w, 0);
            path.close();
            c.drawPath(path, paints[i]);
        }
    }
}
