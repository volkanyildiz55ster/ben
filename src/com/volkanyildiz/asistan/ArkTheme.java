package com.volkanyildiz.asistan;

import android.graphics.drawable.GradientDrawable;

/** Ark ekranının dört teması: halka, çekirdek, çerçeve, panel, yazı ve arka plan birlikte değişir. */
final class ArkTheme {
    static final ArkTheme[] ALL = {
            new ArkTheme("Kızıl Reaktör", 0xFFFF3B3B, 0xFFFF6A4A, 0xFFB0525A, 0xD0160A0C, 0xFFF8EDED, 0xFFC9A3A6, 0xFF0B0405, 0xFF000000),
            new ArkTheme("Altın Kozmos", 0xFFF2CE7A, 0xFF4FB8FF, 0xFFE8C36A, 0xD00C0E2A, 0xFFF7F2E4, 0xFFC3BBD6, 0xFF0A1038, 0xFF1B0833),
            new ArkTheme("Turkuaz Pulsar", 0xFF2CF5E0, 0xFF2CF5E0, 0xFF2AA89C, 0xD0031A1E, 0xFFE6FFFB, 0xFF93C7C2, 0xFF04262A, 0xFF010A10),
            new ArkTheme("Kehribar Şehir", 0xFFFFA632, 0xFFFFC15A, 0xFFC9862E, 0xD8120D0A, 0xFFFFF3E0, 0xFFD6BC98, 0xFF1A1220, 0xFF07060A)};

    final String name;
    final int ring, core, frame, panel, text, dim, top, bottom;

    private ArkTheme(String name, int ring, int core, int frame, int panel, int text, int dim, int top, int bottom) {
        this.name = name;
        this.ring = ring;
        this.core = core;
        this.frame = frame;
        this.panel = panel;
        this.text = text;
        this.dim = dim;
        this.top = top;
        this.bottom = bottom;
    }

    static int index(int i) { return i < 0 || i >= ALL.length ? 2 : i; }

    static String[] names() {
        String[] out = new String[ALL.length];
        for (int i = 0; i < out.length; i++) out[i] = ALL[i].name;
        return out;
    }

    /** Düğme ve simge çerçevesi. */
    GradientDrawable frame(float density, boolean oval) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(oval ? GradientDrawable.OVAL : GradientDrawable.RECTANGLE);
        if (!oval) d.setCornerRadius(10 * density);
        d.setColor(panel);
        d.setStroke(Math.max(1, Math.round(1.5f * density)), frame);
        return d;
    }
}
