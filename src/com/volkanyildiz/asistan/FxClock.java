package com.volkanyildiz.asistan;

import android.view.Choreographer;
import android.view.View;
import java.util.ArrayList;

/** Tek kare saati: kayıtlı görünümleri ekran hızında (Düşük yoğunlukta yarı hızda) yeniden çizdirir. */
final class FxClock implements Choreographer.FrameCallback {
    private final ArrayList<View> views = new ArrayList<View>();
    private boolean running, half;
    private long last;

    void add(View v) { views.add(v); }

    void start() {
        if (running) return;
        running = true;
        last = 0;
        Choreographer.getInstance().postFrameCallback(this);
    }

    /** onPause'da çağrılır; hiçbir animasyon arka planda çalışmaz. */
    void stop() {
        running = false;
        Choreographer.getInstance().removeFrameCallback(this);
    }

    public void doFrame(long now) {
        if (!running) return;
        Choreographer.getInstance().postFrameCallback(this);
        half = !half;
        if (FxLevel.level == 0 && half) return;
        float dt = last == 0 ? 0 : Math.min(.1f, (now - last) / 1e9f);
        last = now;
        if (dt > 0) FxState.fps += (1 / dt - FxState.fps) * (FxState.fps < 1 ? 1 : .04f);
        FxState.advance(dt);
        for (int i = 0; i < views.size(); i++) {
            View v = views.get(i);
            if (v.isShown()) v.invalidate();
        }
    }
}
