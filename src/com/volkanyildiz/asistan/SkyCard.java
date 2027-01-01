package com.volkanyildiz.asistan;

import android.content.Context;
import android.graphics.*;

/** Hava kartı: son alınan sıcaklık; veri yoksa nasıl alınacağını söyler. */
final class SkyCard extends HoloPanel {
    SkyCard(Context c) { super(c, "Hava", FxDraw.TEAL, 0, 0); }

    float units() { return 50; }

    void body(Canvas c) {
        if (FxState.wx < 0) {
            text(c, "Henüz veri yok", 7, 32, 8.4f, Hud.TEXT, false);
            text(c, "“Hava durumu” deyin", 7, 43, 7.6f, FxSkin.dim, false);
            return;
        }
        WeatherChip.draw(c, p, FxState.wx, FxState.day, 20, 34, 10);
        text(c, FxState.tempValue + "°", 42, 42, 21, 0xFFFFFFFF, true);
    }

    String[][] detail() {
        return new String[][]{{"Sıcaklık", FxState.wx < 0 ? "Veri yok" : FxState.tempValue + "°"}, {"Güncellemek için", "“Hava” deyin"}};
    }
}
