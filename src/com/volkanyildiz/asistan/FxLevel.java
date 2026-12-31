package com.volkanyildiz.asistan;

/** Efekt yoğunluğu (0 Düşük, 1 Orta, 2 Yüksek): parçacık ve ışık miktarını belirler. */
final class FxLevel {
    static final String[] NAMES = {"Düşük", "Orta", "Yüksek"};
    static int level = 1;

    static void set(int value) { level = Math.max(0, Math.min(2, value)); }

    static int stars() { return level == 0 ? 40 : level == 1 ? 80 : 130; }
    static int particles() { return level == 0 ? 18 : level == 1 ? 44 : 72; }
    static int shards() { return level == 0 ? 0 : level == 1 ? 6 : 9; }
    static int dust() { return level == 0 ? 8 : level == 1 ? 18 : 30; }
    /** Kenar çevresine geniş yarı saydam ışık (bulanıklık yerine). */
    static boolean softGlow() { return level > 0 && FxSkin.glows(); }
}
