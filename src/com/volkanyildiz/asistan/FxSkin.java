package com.volkanyildiz.asistan;

import android.content.SharedPreferences;

/** Ana ekran temaları: Nexus, Siberpunk, Minimal, Retro oyun. Ekran kurulmadan önce apply() çağrılır. */
final class FxSkin {
    static final int SPACE = 0, CYBER = 1, MINIMAL = 2, RETRO = 3;
    static final String[] NAMES = {"Nexus", "Siberpunk", "Minimal", "Retro oyun"};
    static final String[] ACCENT_NAMES = {"Temanın rengi", "Camgöbeği", "Mor", "Pembe", "Sarı", "Yeşil", "Turuncu", "Mavi"};
    private static final int[] ACCENTS = {0, 0x2CF5E0, 0xA46BFF, 0xFF4FC8, 0xFFE14D, 0x4DFF8A, 0xFF9A3C, 0x4AA8FF};

    static int skin = SPACE;
    /** Kullanıcının resmi arka plan ise paneller daha koyu olur. */
    static boolean image;
    static int[] background = {0xFF02030C, 0xFF050A24, 0xFF070A2A, 0xFF03040F};
    static int panel = 0xA60A1033, dim = 0xFFA9B4DA, bar = 0xD90A1033, listen = 0x35DEFF;

    /** Değişince ana ekran yeniden kurulur. */
    static String key(SharedPreferences p) {
        return p.getInt("skin", 0) + "/" + p.getInt("accent", 0) + "/" + p.getLong("bgStamp", 0);
    }

    static void apply(SharedPreferences p) {
        skin = Math.max(0, Math.min(NAMES.length - 1, p.getInt("skin", 0)));
        image = p.getLong("bgStamp", 0) != 0;
        int chosen = ACCENTS[Math.max(0, Math.min(ACCENTS.length - 1, p.getInt("accent", 0)))];
        int a, b, c, d, ice;
        listen = 0x4DFFA6;
        if (skin == CYBER) {
            a = 0xFFE14D; b = 0xFF2E97; c = 0xB026FF; d = 0xFF5FA8; ice = 0xFFF4FB;
            background = new int[]{0xFF07010F, 0xFF1A0530, 0xFF2A0838, 0xFF06010C};
            panel = 0xC0180624; dim = 0xFFE3B8E8; bar = 0xE0190726;
        } else if (skin == MINIMAL) {
            a = chosen != 0 ? chosen : 0x6FB1FF;
            b = c = d = a; ice = 0xF2F5F8; listen = a;
            background = new int[]{0xFF0C0E12, 0xFF0C0E12, 0xFF0C0E12, 0xFF0C0E12};
            panel = 0xE0151922; dim = 0xFFAAB2C0; bar = 0xF0161A23;
        } else if (skin == RETRO) {
            a = 0x29ADFF; b = 0x00E436; c = 0xFFEC27; d = 0xFF4D6D; ice = 0xFFF1E8; listen = 0x00E436;
            background = new int[]{0xFF0B0B2A, 0xFF121240, 0xFF1D1446, 0xFF0B0B2A};
            panel = 0xE0101034; dim = 0xFFC2C3E7; bar = 0xF0101034;
        } else {
            a = 0x4A8FFF; b = 0x2F63FF; c = 0x8A4DFF; d = 0xB65CFF; ice = 0xEAF0FF; listen = 0x35DEFF;
            background = new int[]{0xFF02030C, 0xFF050A24, 0xFF070A2A, 0xFF03040F};
            panel = 0xA60A1033; dim = 0xFFA9B4DA; bar = 0xD90A1033;
        }
        if (chosen != 0) a = chosen;
        if (image) panel = (panel & 0x00FFFFFF) | 0xD8000000;
        if (Access.contrast) {
            panel = 0xFA000000;
            dim = 0xFFFFFFFF;
            bar = 0xFF000000;
            ice = 0xFFFFFF;
        }
        FxDraw.palette(a, b, c, d, ice);
    }

    static int accent(int choice) { return ACCENTS[Math.max(0, Math.min(ACCENTS.length - 1, choice))]; }

    /** Parlak geniş ışık yalnızca Nexus ve Siberpunk'ta. */
    static boolean glows() { return skin == SPACE || skin == CYBER; }

    /** Sohbet balonları ve sekme tuşları için renk kümesi. */
    static Theme theme() {
        int a = 0xFF000000 | FxDraw.TEAL;
        return new Theme("Ana ekran", a, a, 0xC0000000 | (bar & 0x00FFFFFF), 0xFF000000 | FxDraw.ICE, background[0],
                0x99000000 | (panel & 0x00FFFFFF), false);
    }
}
