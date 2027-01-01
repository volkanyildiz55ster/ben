package com.volkanyildiz.asistan;

import android.graphics.*;

/** Efektlerin ortak çizim yardımcıları: renkler ve bir kez hazırlanan ışık lekeleri. */
final class FxDraw {
    static int TEAL = 0x2CF5E0, BLUE = 0x2F8CFF, VIOLET = 0x8A4DFF, FUCHSIA = 0xFF3FC8, ICE = 0xE6FCFF;
    private static final int[] HOLO = {0x2CF5E0, 0x2F8CFF, 0x8A4DFF, 0xFF3FC8};
    private static final Bitmap[] GLOW = new Bitmap[5];
    private static final RectF box = new RectF();

    static final Typeface MONO = Typeface.MONOSPACE, MONO_BOLD = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD);
    static Typeface SANS = Typeface.SANS_SERIF, SANS_BOLD = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD);
    private static boolean fonts;

    /** Ana ekranın yazı tipi (Outfit, assets); okunamazsa telefonun yazı tipi kalır. */
    static void fonts(android.content.Context c) {
        if (fonts) return;
        fonts = true;
        try {
            Typeface plain = Typeface.createFromAsset(c.getAssets(), "Outfit_400Regular.ttf");
            SANS_BOLD = Typeface.createFromAsset(c.getAssets(), "Outfit_500Medium.ttf");
            SANS = plain;
        } catch (RuntimeException e) { /* telefonun yazı tipi */ }
    }

    /** Tema renklerini kurar; hazır ışık lekeleri yeni renklerle yeniden üretilir. */
    static void palette(int a, int b, int c, int d, int ice) {
        HOLO[0] = TEAL = a;
        HOLO[1] = BLUE = b;
        HOLO[2] = VIOLET = c;
        HOLO[3] = FUCHSIA = d;
        ICE = ice;
        java.util.Arrays.fill(GLOW, null);
    }

    static float sin(float v) { return (float) Math.sin(v); }
    static float cos(float v) { return (float) Math.cos(v); }
    static float frac(float v) { return v - (float) Math.floor(v); }
    static int argb(float a, int rgb) { return (Math.max(0, Math.min(255, (int) a)) << 24) | rgb; }

    static int mix(int a, int b, float k) {
        int r = (int) (((a >> 16) & 255) * (1 - k) + ((b >> 16) & 255) * k);
        int g = (int) (((a >> 8) & 255) * (1 - k) + ((b >> 8) & 255) * k);
        int bl = (int) ((a & 255) * (1 - k) + (b & 255) * k);
        return (r << 16) | (g << 8) | bl;
    }

    static int holo(float k) {
        float v = frac(k) * HOLO.length;
        int i = (int) v % HOLO.length;
        return mix(HOLO[i], HOLO[(i + 1) % HOLO.length], v - (int) v);
    }

    /** Üst üste binince parlayan (toplamalı) boya. */
    static Paint additive() {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        p.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.ADD));
        return p;
    }

    static Bitmap sprite(int rgb, int size) {
        Bitmap b = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Paint s = new Paint(Paint.ANTI_ALIAS_FLAG);
        float h = size / 2f;
        s.setShader(new RadialGradient(h, h, h, new int[]{0xFF000000 | rgb, 0x66000000 | rgb, rgb},
                new float[]{0, .35f, 1}, Shader.TileMode.CLAMP));
        new Canvas(b).drawRect(0, 0, size, size, s);
        return b;
    }

    /** which: 0 turkuaz, 1 mavi, 2 mor, 3 pembe, 4 buz beyazı. */
    static void light(Canvas c, Paint add, int which, float x, float y, float rx, float ry, float alpha) {
        if (GLOW[which] == null) GLOW[which] = sprite(which == 4 ? ICE : HOLO[which], 96);
        add.setAlpha(Math.max(0, Math.min(255, (int) alpha)));
        box.set(x - rx, y - ry, x + rx, y + ry);
        c.drawBitmap(GLOW[which], null, box, add);
    }

    static void line(Canvas c, Paint p, float x1, float y1, float x2, float y2, float width, int color) {
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(width);
        p.setColor(color);
        c.drawLine(x1, y1, x2, y2, p);
    }
}
