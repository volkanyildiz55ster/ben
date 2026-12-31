package com.volkanyildiz.asistan;

import android.content.Context;
import android.graphics.Canvas;

/** AI System Status: asistan durumu, seçili model ve Gemini anahtarı. */
final class StatusPanel extends HoloPanel {
    StatusPanel(Context c) { super(c, "AI SYSTEM STATUS", FxDraw.TEAL, 0, 14); }

    float units() { return 70; }

    private void row(Canvas c, float y, String label, String value, int argb) {
        text(c, label, 7, y, 7, 0xFFA9C2E8, false);
        text(c, value, 39, y, 7.5f, argb, true);
    }

    void body(Canvas c) {
        row(c, 31, "DURUM", FxState.NAMES[FxState.state], 0xFF000000 | FxState.color());
        row(c, 43, "MODEL", FxState.persona, 0xFF000000 | FxState.accent);
        row(c, 55, "GEMİNİ", FxState.hasKey ? "HAZIR" : "ANAHTAR YOK", FxState.hasKey ? 0xFF4DFFA6 : 0xFFFFC857);
        for (int i = 0; i < 14; i++) {
            boolean on = i <= (int) (FxDraw.frac(FxState.phase * .18f) * 16);
            FxDraw.line(c, add, 8 + i * 6, 63, 11 + i * 6, 63, 2.4f, FxDraw.argb(on ? 230 : 55, FxDraw.TEAL));
        }
    }

    String[][] detail() {
        return new String[][]{{"Durum", FxState.NAMES[FxState.state]}, {"Model", FxState.persona},
                {"Gemini anahtarı", FxState.hasKey ? "Kayıtlı" : "Yok"}, {"Yanıt sayısı", String.valueOf(FxState.replies)},
                {"Saat", FxState.clock}};
    }
}
