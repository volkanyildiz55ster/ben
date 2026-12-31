package com.volkanyildiz.asistan;

import android.content.Context;
import android.graphics.*;
import android.view.View;

/** Derin uzay arka planı: renk geçişi, nebula, yıldız katmanları ve kayan yıldızlar. */
final class SpaceView extends View {
    private final FxNebula nebula = new FxNebula();
    private final FxStars stars = new FxStars();
    private final FxShootingStars shooting = new FxShootingStars();
    private final Paint paint = new Paint();
    private final float density;

    SpaceView(Context c) {
        super(c);
        density = c.getResources().getDisplayMetrics().density;
    }

    @Override protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        paint.setShader(new LinearGradient(0, 0, 0, h, new int[]{0xFF010208, 0xFF050B22, 0xFF090A20, 0xFF01020A},
                new float[]{0, .34f, .66f, 1}, Shader.TileMode.CLAMP));
    }

    @Override protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight(), t = FxState.t;
        c.drawRect(0, 0, w, h, paint);
        nebula.draw(c, w, h, t);
        stars.draw(c, w, h, t, FxState.tiltX, FxState.tiltY, density);
        if (FxLevel.level > 0) shooting.draw(c, w, h, t);
    }
}
