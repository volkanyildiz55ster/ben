package com.volkanyildiz.asistan;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.*;

/** Sistem durumu: internet, pil, mikrofon izni ve yapay zekâ anahtarı (hepsi gerçek veri). */
final class SystemCard extends HoloPanel {
    SystemCard(Context c) { super(c, "Sistem", FxDraw.TEAL, 0, 0); }

    float units() { return 69; }

    private boolean mic() { return getContext().checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED; }

    private void row(Canvas c, float y, String label, String value, boolean good) {
        p.setColor(good ? 0xFF000000 | FxDraw.TEAL : 0xFFFFB257);
        c.drawCircle(9, y - 2.6f, 2, p);
        text(c, label, 15, y, 7.8f, Hud.TEXT, false);
        p.setTextAlign(Paint.Align.RIGHT);
        text(c, value, 94, y, 7.8f, good ? 0xFFFFFFFF : 0xFFFFB257, true);
        p.setTextAlign(Paint.Align.LEFT);
    }

    void body(Canvas c) {
        boolean mic = mic();
        row(c, 29, "İnternet", FxState.online ? "Var" : "Yok", FxState.online);
        row(c, 39.5f, "Pil", "%" + FxState.battery, FxState.battery > 20);
        row(c, 50, "Mikrofon", mic ? "İzinli" : "Kapalı", mic);
        row(c, 60.5f, "Anahtar", FxState.hasKey ? "Kayıtlı" : "Yok", FxState.hasKey);
    }

    String[][] detail() {
        return new String[][]{{"İnternet", FxState.link}, {"Pil", "%" + FxState.battery}, {"Mikrofon izni", mic() ? "Verildi" : "Yok"},
                {"Gemini anahtarı", FxState.hasKey ? "Kayıtlı" : "Ayarlardan girin"}, {"Yanıt sayısı", String.valueOf(FxState.replies)}};
    }
}
