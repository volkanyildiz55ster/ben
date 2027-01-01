package com.volkanyildiz.asistan;

import android.content.Context;
import android.graphics.*;
import android.view.View;

/** Ortadaki robot: ışıklı platformda durur, yanında dönen küre; dinlerken ve konuşurken ışıkları canlanır. */
final class CrystalView extends View {
    private final Paint add = FxDraw.additive();
    final ArmorScene scene;
    private final FxRings rings = new FxRings();
    private final float d;
    private float dragX, last;
    private boolean held;

    CrystalView(Context c) {
        super(c);
        d = c.getResources().getDisplayMetrics().density;
        scene = new ArmorScene(c.getResources());
    }

    /** Asistan durumu değişince çağrılır. */
    Runnable changed;

    void setState(int s) {
        boolean differs = FxState.state != s;
        if (s == FxState.SPEAKING && FxState.state != s) rings.pulse();
        FxState.state = s;
        FxSound.sync();
        invalidate();
        if (differs && changed != null) changed.run();
    }

    /** Yanıt geldiğinde (ses kapalı olsa da) halka yayar. */
    void answered() { rings.pulse(); }

    void drag(float dx, float dy, boolean down) {
        held = down;
        dragX += dx;
        invalidate();
    }

    void burst(float x, float y) {
        rings.burst(x, y);
        invalidate();
    }

    @Override protected void onDraw(Canvas c) {
        float dt = Math.max(0, Math.min(.1f, FxState.t - last));
        last = FxState.t;
        if (!held) dragX *= (float) Math.exp(-dt * .9);
        scene.draw(c, add, rings, dragX);
        // Ses çubukları robotun ayaklarının önünde, tabelanın üstünde
        float w = scene.room.width() * 1.7f;
        c.save();
        c.translate(scene.room.centerX() - w / 2, 0);
        FxSpectrum.draw(c, add, w, scene.room.bottom - 34 * d, d);
        c.restore();
    }
}
