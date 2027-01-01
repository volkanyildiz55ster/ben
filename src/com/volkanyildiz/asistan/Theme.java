package com.volkanyildiz.asistan;

/** Renk temaları. */
public final class Theme {
    public final String name;
    public final int accent, glow, panel, text, background, card;
    public final boolean light;

    Theme(String name, int accent, int glow, int panel, int text, int background, int card, boolean light) {
        this.name = name; this.accent = accent; this.glow = glow; this.panel = panel; this.text = text;
        this.background = background; this.card = card; this.light = light;
    }

    public static final Theme[] ALL = {
        new Theme("Neon Yeşil", 0xFF5CFFE1, 0xFF5CFFE1, 0xC0081420, 0xFFD6F6FF, 0xFF081018, 0xFF122230, false),
        new Theme("Buz Mavisi", 0xFF5CB8FF, 0xFF5CB8FF, 0xC0071230, 0xFFDCEBFF, 0xFF07102A, 0xFF12214A, false),
        new Theme("Mor Gece", 0xFFC78CFF, 0xFFC78CFF, 0xC0160A28, 0xFFF0E4FF, 0xFF120822, 0xFF27143F, false),
        new Theme("Altın", 0xFFFFC83C, 0xFFFFC83C, 0xC01C1405, 0xFFFFF1CC, 0xFF140E03, 0xFF2B2008, false),
        new Theme("Açık", 0xFF00695C, 0xFF5CFFE1, 0xF0F4F8FB, 0xFF10202B, 0xFFEEF4F8, 0xFFFFFFFF, true),
        new Theme("Kızıl Çekirdek", 0xFFFF4A3D, 0xFFFF4A3D, 0xD0140A10, 0xFFF2E9EC, 0xFF07080E, 0xFF15121C, false),
        new Theme("NEXUS", 0xFF6F9BFF, 0xFF8A5CFF, 0xC00A1033, 0xFFF1F4FF, 0xFF04061A, 0xFF10163C, false),
    };
    /** Varsayılan görünümün listedeki yeri; eski seçimler bozulmasın diye sonda durur. */
    static final int NEXUS = 6;

    /** Ana ekranın sabit görünümü; tema listesinde yer almaz. */
    static final Theme NEBULA = new Theme("Yıldız", 0xFF2CF5E0, 0xFF2CF5E0, 0xC0081231, 0xFFE2F1FF, 0xFF01020A, 0x99091633, false);

    public static Theme get(int i) { return ALL[i < 0 || i >= ALL.length ? 0 : i]; }
}
