package com.volkanyildiz.asistan;

import android.content.Context;
import android.graphics.Canvas;

/** Data Processing: canlı kayan grafik; dinlerken ve işlerken yükselir. */
final class DataPanel extends HoloPanel {
    private final float[] history = new float[30];
    private float sampled;

    DataPanel(Context c) { super(c, "DATA PROCESSING", FxDraw.BLUE, 2, 14); }

    float units() { return 82; }

    private void sample() {
        if (Math.abs(FxState.t - sampled) < .09f) return;
        sampled = FxState.t;
        System.arraycopy(history, 1, history, 0, history.length - 1);
        float wave = Math.abs(FxDraw.sin(FxState.phase * 1.6f) * FxDraw.cos(FxState.phase * .7f));
        history[history.length - 1] = Math.min(1, (FxState.state == FxState.IDLE ? .12f + .3f * wave : .35f + .6f * wave)
                + FxState.loud * .4f);
    }

    void body(Canvas c) {
        sample();
        for (int i = 0; i < 4; i++) FxDraw.line(c, add, 7, 36 + i * 12, 93, 36 + i * 12, .3f, FxDraw.argb(70, FxDraw.BLUE));
        float step = 86f / (history.length - 1);
        for (int i = 0; i < history.length; i++) {
            float x = 7 + i * step, y = 72 - history[i] * 42;
            FxDraw.line(c, add, x, 72, x, y, 1.6f, FxDraw.argb(70, FxDraw.BLUE));
            if (i > 0) FxDraw.line(c, add, x - step, 72 - history[i - 1] * 42, x, y, 1.3f, FxDraw.argb(240, FxDraw.TEAL));
        }
        FxDraw.light(c, add, 3, 93, 72 - history[history.length - 1] * 42, 5, 5, 255);
    }

    String[][] detail() {
        long ms = FxState.lastReplyMs;
        return new String[][]{{"İşlem", FxState.NAMES[FxState.state]},
                {"Son yanıt", ms == 0 ? "Henüz yok" : (ms / 1000) + "," + (ms % 1000 / 100) + " sn"},
                {"Yanıt sayısı", String.valueOf(FxState.replies)}, {"Efekt", FxLevel.NAMES[FxLevel.level]}, {"Grafik", "Canlı temsil"}};
    }
}
