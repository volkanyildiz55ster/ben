package com.volkanyildiz.asistan;

import android.graphics.*;

/** Sahnenin derinliği: ufukta ışıyan gezegen kenarı, çok silik perspektif ızgara ve işaretçiyi izleyen ışık. */
final class FxHorizon {
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG), edge = FxDraw.additive(), grid = new Paint(), spot = FxDraw.additive();
    private Shader planet, rim;
    private float cx, cy, radius;

    void size(float w, float h) {
        boolean wide = w > h;
        radius = wide ? w * 1.05f : h * .95f;
        cx = w * (wide ? .5f : .5f);
        cy = h * (wide ? .64f : .7f) + radius;
        int deep = FxSkin.background[0] & 0xFFFFFF;
        float top = (cy - radius) / 1f;
        planet = new LinearGradient(0, top, 0, h, new int[]{0xE0000000 | FxDraw.mix(deep, FxDraw.BLUE, .22f), 0xF0000000 | FxDraw.mix(deep, FxDraw.VIOLET, .05f),
                0xFF000000 | deep}, new float[]{0, .35f, 1}, Shader.TileMode.CLAMP);
        rim = new LinearGradient(0, 0, w, 0, new int[]{FxDraw.BLUE, 0xFF000000 | FxDraw.TEAL, 0xFF000000 | FxDraw.ICE, 0xFF000000 | FxDraw.VIOLET, FxDraw.VIOLET},
                new float[]{0, .28f, .5f, .74f, 1}, Shader.TileMode.CLAMP);
        edge.setStyle(Paint.Style.STROKE);
    }

    void draw(Canvas c, float w, float h, float d) {
        if (planet == null) return;
        float show = (1 - .62f * FxState.calm) * (1 - .45f * FxState.robot), y = cy + h * .17f * FxState.robot + FxState.tiltY * 5 * d;
        fill.setShader(planet);
        fill.setAlpha(255);
        c.drawCircle(cx, y, radius, fill);
        // Kenar ışığı: geniş ve soluktan ince ve parlağa
        edge.setShader(rim);
        float[] width = {46, 22, 8, 1.6f};
        int[] alpha = {16, 26, 52, 190};
        for (int i = FxLevel.level == 0 ? 2 : 0; i < 4; i++) {
            edge.setStrokeWidth(width[i] * d);
            edge.setAlpha((int) (alpha[i] * show));
            c.drawCircle(cx, y, radius, edge);
        }
        edge.setShader(null);
        if (FxLevel.level > 0) grid(c, w, h, d, y - radius, show);
    }

    /** Ufka kaçan ızgara; yazıları bozmayacak kadar silik. */
    private void grid(Canvas c, float w, float h, float d, float top, float show) {
        float from = top + (h - top) * .2f, drift = Access.still ? 0 : FxDraw.frac(FxState.t * .05f);
        grid.setStrokeWidth(Math.max(1, .7f * d));
        for (int i = 0; i < 9; i++) {
            float k = (i + drift) / 9, yy = from + (h - from) * k * k;
            grid.setColor(FxDraw.argb(26 * k * show, FxDraw.TEAL));
            c.drawLine(0, yy, w, yy, grid);
        }
        grid.setColor(FxDraw.argb(12 * show, FxDraw.VIOLET));
        for (int i = -8; i <= 8; i++) c.drawLine(w / 2 + i * w * .05f, from, w / 2 + i * w * .2f, h, grid);
    }

    /** Dokunulan ya da fareyle gezilen yerde yumuşak ışık. */
    void pointer(Canvas c, float d) {
        if (FxState.pointer <= .01f || FxLevel.level == 0) return;
        float r = 210 * d;
        FxDraw.light(c, spot, 2, FxState.pointerX, FxState.pointerY, r, r, 46 * FxState.pointer);
        FxDraw.light(c, spot, 0, FxState.pointerX, FxState.pointerY, r * .5f, r * .5f, 34 * FxState.pointer);
    }
}
