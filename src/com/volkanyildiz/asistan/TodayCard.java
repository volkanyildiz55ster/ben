package com.volkanyildiz.asistan;

import android.content.Context;
import android.graphics.Canvas;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Bugünün tarihi; büyüyünce seçili asistanı ve durumunu gösterir. */
final class TodayCard extends HoloPanel {
    private static final Locale TR = new Locale("tr", "TR");
    private final SimpleDateFormat dayFormat = new SimpleDateFormat("d MMMM", TR), weekFormat = new SimpleDateFormat("EEEE", TR);
    private String read, day = "", week = "";

    TodayCard(Context c) { super(c, "Bugün", FxDraw.TEAL, 0, 0); }

    float units() { return 50; }

    void body(Canvas c) {
        if (!FxState.clock.equals(read)) { // dakikada bir yenilenir
            Date now = new Date();
            read = FxState.clock;
            day = dayFormat.format(now);
            week = weekFormat.format(now);
        }
        text(c, day, 7, 33, 12.5f, Hud.TEXT, true);
        text(c, week, 7, 44, 8.4f, FxSkin.dim, false);
    }

    String[][] detail() {
        return new String[][]{{"Asistan", FxState.persona}, {"Durum", FxState.NAMES[FxState.state]}, {"Yanıt sayısı", String.valueOf(FxState.replies)}};
    }
}
