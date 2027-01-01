package com.volkanyildiz.asistan;

import android.content.Context;
import android.graphics.*;

/** Hava kartı: son alınan sıcaklık; veri yoksa nasıl alınacağını söyler. */
final class SkyCard extends HoloPanel {
    SkyCard(Context c) { super(c, "HAVA DURUMU", Hud.EDGE, 0, 0); }

    float units() { return 58; }

    void body(Canvas c) {
        if (FxState.wx < 0) {
            text(c, "Henüz veri yok", 9, 34, 8.4f, Hud.TEXT, false);
            text(c, "“Hava durumu” deyin", 9, 46, 7.6f, Hud.SOFT, false);
            return;
        }
        WeatherChip.draw(c, p, FxState.wx, FxState.day, 22, 38, 11);
        text(c, FxState.tempValue + "°", 45, 47, 24, 0xFFFFFFFF, true);
    }

    String[][] detail() {
        return new String[][]{{"Sıcaklık", FxState.wx < 0 ? "Veri yok" : FxState.tempValue + "°"}, {"Güncellemek için", "“Hava” deyin"}};
    }
}
