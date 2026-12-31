package com.volkanyildiz.asistan;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Shader;
import android.widget.TextView;

/** Üzerinden ışık geçen başlık. */
public class ShimmerText extends TextView {
    public int color = 0xFF5CFFE1;
    public boolean animated = true;
    private final Matrix matrix = new Matrix();
    private LinearGradient gradient;

    public ShimmerText(Context c) { super(c); }

    @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
        super.onSizeChanged(w, h, ow, oh);
        if (w > 0) gradient = new LinearGradient(0, 0, w / 3f, 0, new int[]{color, 0xFFFFFFFF, color},
                new float[]{0, .5f, 1}, Shader.TileMode.CLAMP);
    }

    @Override protected void onDraw(Canvas c) {
        if (gradient != null && animated) {
            float k = (System.nanoTime() / 1000000 % 3200) / 3200f;
            matrix.setTranslate(-getWidth() / 2f + k * getWidth() * 1.7f, 0);
            gradient.setLocalMatrix(matrix);
            getPaint().setShader(gradient);
        } else getPaint().setShader(null);
        super.onDraw(c);
        if (animated) postInvalidateDelayed(32);
    }
}
