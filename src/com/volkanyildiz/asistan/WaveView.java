package com.volkanyildiz.asistan;

import android.content.Context;
import android.graphics.*;
import android.view.View;

/** Dinlerken ve konuşurken sesle oynayan ince çubuklar. */
final class WaveView extends View {
    private static final int BARS = 41;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float d;

    WaveView(Context c) {
        super(c);
        d = c.getResources().getDisplayMetrics().density;
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(2.6f * d);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    @Override protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        float half = BARS * 3 * d;
        p.setShader(new LinearGradient(w / 2f - half, 0, w / 2f + half, 0, new int[]{0xFF000000 | FxDraw.TEAL,
                0xFF000000 | FxDraw.VIOLET, 0xFF000000 | FxDraw.FUCHSIA}, null, Shader.TileMode.CLAMP));
    }

    @Override protected void onDraw(Canvas c) {
        boolean voice = FxState.state == FxState.LISTENING || FxState.state == FxState.SPEAKING;
        if (!voice || !Fx.on(Fx.SPECTRUM)) return;
        float x = getWidth() / 2f, y = getHeight() / 2f, room = getHeight() - 8 * d;
        for (int i = 0; i < BARS; i++) {
            float k = (i - BARS / 2) / (BARS / 2f), hill = (float) Math.exp(-k * k * 3);
            float beat = .25f + .75f * Math.abs(FxDraw.sin(FxState.t * 7 + i * 1.9f) * FxDraw.cos(FxState.t * 3 + i * .7f));
            float half = (3 * d + (room - 3 * d) * hill * beat * FxState.loud) / 2;
            c.drawLine(x + (i - BARS / 2) * 6 * d, y - half, x + (i - BARS / 2) * 6 * d, y + half, p);
        }
    }
}
