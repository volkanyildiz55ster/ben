package com.volkanyildiz.asistan;

import android.graphics.*;

/** Retro tema: başlıklar için 5x7 piksel yazı ve arka plana tarama çizgileri. */
final class FxRetro {
    private static final String CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789%";
    /** Her harf 7 satır, her satır 5 bit. */
    private static final int[][] GLYPHS = {
        {14,17,17,31,17,17,17}, {30,17,17,30,17,17,30}, {14,17,16,16,16,17,14}, {30,17,17,17,17,17,30}, {31,16,16,30,16,16,31},
        {31,16,16,30,16,16,16}, {14,17,16,23,17,17,15}, {17,17,17,31,17,17,17}, {14,4,4,4,4,4,14}, {7,2,2,2,2,18,12},
        {17,18,20,24,20,18,17}, {16,16,16,16,16,16,31}, {17,27,21,21,17,17,17}, {17,25,21,19,17,17,17}, {14,17,17,17,17,17,14},
        {30,17,17,30,16,16,16}, {14,17,17,17,21,18,13}, {30,17,17,30,20,18,17}, {15,16,16,14,1,1,30}, {31,4,4,4,4,4,4},
        {17,17,17,17,17,17,14}, {17,17,17,17,17,10,4}, {17,17,17,21,21,21,10}, {17,17,10,4,10,17,17}, {17,17,10,4,4,4,4},
        {31,1,2,4,8,16,31}, {14,17,19,21,25,17,14}, {4,12,4,4,4,4,14}, {14,17,1,2,4,8,31}, {31,2,4,2,1,17,14},
        {2,6,10,18,31,2,2}, {31,16,30,1,1,17,14}, {6,8,16,30,17,17,14}, {31,1,2,4,8,8,8}, {14,17,17,14,17,17,14},
        {14,17,17,15,1,2,12}, {24,25,2,4,8,19,3}};

    /** Piksel yazıda olmayan Türkçe harfleri en yakın harfe çevirir. */
    static String plain(String s) {
        return java.text.Normalizer.normalize(s.replace('ı', 'i'), java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").toUpperCase(java.util.Locale.ROOT);
    }

    static float width(String s, float pixel) { return s.length() * 6 * pixel - pixel; }

    /** y yazının taban çizgisidir; desteklenmeyen karakter boşluk olur. */
    static void text(Canvas c, Paint p, String s, float x, float y, float pixel) {
        p.setStyle(Paint.Style.FILL);
        for (int i = 0; i < s.length(); i++) {
            int g = CHARS.indexOf(s.charAt(i));
            if (g < 0) continue;
            for (int row = 0; row < 7; row++)
                for (int col = 0; col < 5; col++)
                    if ((GLYPHS[g][row] & (16 >> col)) != 0) {
                        float px = x + (i * 6 + col) * pixel, py = y - (7 - row) * pixel;
                        c.drawRect(px, py, px + pixel * .94f, py + pixel * .94f, p);
                    }
        }
    }

    static void scanlines(Canvas c, Paint p, float w, float h, float density) {
        p.setShader(null);
        p.setStyle(Paint.Style.FILL);
        p.setColor(0x38000000);
        for (float y = 0; y < h; y += 4 * density) c.drawRect(0, y, w, y + 1.5f * density, p);
    }
}
