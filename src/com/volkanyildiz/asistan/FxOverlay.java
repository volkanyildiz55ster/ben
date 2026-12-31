package com.volkanyildiz.asistan;

import android.content.Context;
import android.graphics.*;
import android.view.View;

/** Ekranın üstündeki dokunmayı engellemeyen katman; yalnızca bir efekt sürerken çizim yapar. */
final class FxOverlay extends View {
    private final Paint add = FxDraw.additive();
    private final FxTouchBurst touches = new FxTouchBurst();
    private final FxEnergyWave wave = new FxEnergyWave();
    private final FxFireworks fireworks = new FxFireworks();
    private final FxArc arcs = new FxArc();
    private final FxDust dust = new FxDust();
    private final FxResult result = new FxResult();
    private final float d;
    /** "Görsel efektler" kapalıysa veya sistem animasyonları kaldırdıysa false. */
    boolean enabled = true;

    FxOverlay(Context c) {
        super(c);
        d = c.getResources().getDisplayMetrics().density;
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    private static float now() { return (System.nanoTime() / 1000000 % 100000000) / 1000f; }

    private boolean allowed(int effect) { return enabled && Fx.on(effect); }
    void touch(float x, float y) { if (allowed(Fx.TOUCH)) { touches.add(x, y, now()); invalidate(); } }
    void wave() { if (allowed(Fx.WAVE) && FxLevel.level > 0) { wave.start(now()); invalidate(); } }
    void fireworks() { if (allowed(Fx.FIREWORKS) && FxLevel.level > 0) { fireworks.start(now()); invalidate(); } }
    void arc(float x, float y) { if (allowed(Fx.ARC) && FxLevel.level > 0) { arcs.start(x, y, now()); invalidate(); } }
    void dust(float x, float y) { if (allowed(Fx.DUST) && FxLevel.level > 0) { dust.add(x, y, now()); invalidate(); } }
    /** Renk parlaması Düşükte ve animasyonlar kapalıyken de gösterilir. */
    void result(boolean good) { if (Fx.on(Fx.RESULT)) { result.start(good, now()); invalidate(); } }
    void clear() {
        touches.clear();
        wave.clear();
        fireworks.clear();
        arcs.clear();
        dust.clear();
        result.clear();
        invalidate();
    }

    @Override protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight(), t = now();
        boolean alive = touches.draw(c, add, t, d);
        alive |= wave.draw(c, add, w, h, t, d);
        alive |= fireworks.draw(c, add, w, h, t, d);
        alive |= arcs.draw(c, add, t, d);
        alive |= dust.draw(c, add, t, d);
        alive |= result.draw(c, add, w, h, t, d);
        if (alive) postInvalidateOnAnimation();
    }
}
