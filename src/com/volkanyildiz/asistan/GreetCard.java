package com.volkanyildiz.asistan;

import android.content.Context;
import android.graphics.Canvas;

/** Karşılama kartı: günün saatine göre selam. */
final class GreetCard extends HoloPanel {
    GreetCard(Context c) { super(c, "", Hud.EDGE, 0, 0); }

    float units() { return 72; }

    private static String hello() {
        int h = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY);
        return h < 5 ? "İyi geceler," : h < 12 ? "Günaydın," : h < 18 ? "İyi günler," : "İyi akşamlar,";
    }

    void body(Canvas c) {
        text(c, hello(), 9, 18, 10, Hud.SOFT, false);
        text(c, "Volkan", 9, 35, 16, 0xFFFFFFFF, true);
        text(c, FxState.persona + " hazır.", 9, 52, 8.5f, Hud.TEXT, false);
        text(c, "Saat " + FxState.clock, 9, 64, 8.5f, 0xFF000000 | Hud.CYAN, false);
    }

    String[][] detail() {
        return new String[][]{{"Asistan", FxState.persona}, {"Durum", FxState.NAMES[FxState.state]}, {"Saat", FxState.clock}};
    }
}
