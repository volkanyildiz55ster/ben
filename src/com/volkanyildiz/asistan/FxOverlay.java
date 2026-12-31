package com.volkanyildiz.asistan;

import android.content.Context;
import android.graphics.*;
import android.view.View;

/** Ekranın üstündeki dokunmayı engellemeyen katman; yalnızca bir efekt sürerken çizim yapar. */
final class FxOverlay extends View {
    private final Paint add = FxDraw.additive();
    private final FxTouchBurst touches = new FxTouchBurst();
    private final FxEnergyWave wave = new FxEnergyWave();
    private final FxStarRain rain = new FxStarRain();
    private final float d;
    /** "Görsel efektler" kapalıysa veya sistem animasyonları kaldırdıysa false. */
    boolean enabled = true;

    FxOverlay(Context c) {
        super(c);
        d = c.getResources().getDisplayMetrics().density;
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    private static float now() { return (System.nanoTime() / 1000000 % 100000000) / 1000f; }

    void touch(float x, float y) { if (enabled) { touches.add(x, y, now()); invalidate(); } }

    void wave() { if (enabled) { wave.start(now()); invalidate(); } }

    void starRain() { if (enabled) { rain.start(now()); invalidate(); } }

    void clear() {
        touches.clear();
        wave.clear();
        rain.clear();
        invalidate();
    }

    @Override protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight(), t = now();
        boolean alive = touches.draw(c, add, t, d);
        alive |= wave.draw(c, add, w, h, t, d);
        alive |= rain.draw(c, add, w, h, t, d);
        if (alive) postInvalidateOnAnimation();
    }
}
