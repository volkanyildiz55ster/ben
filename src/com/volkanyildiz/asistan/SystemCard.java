package com.volkanyildiz.asistan;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.*;

/** Sistem durumu: internet, pil, mikrofon izni ve yapay zekâ anahtarı (hepsi gerçek veri). */
final class SystemCard extends HoloPanel {
    private final RectF ring = new RectF();
    SystemCard(Context c) { super(c, "SİSTEM DURUMU", Hud.EDGE, 0, 0); }

    float units() { return 112; }

    private boolean mic() { return getContext().checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED; }

    private void row(Canvas c, float y, String label, String value, boolean good) {
        p.setColor(good ? 0xFF2FE6A0 : 0xFFFFC857);
        c.drawCircle(10, y - 2.6f, 2.8f, p);
        text(c, label, 16, y, 7.4f, Hud.TEXT, false);
        p.setTextAlign(Paint.Align.RIGHT);
        text(c, value, 94, y, 7.4f, 0xFFFFFFFF, true);
        p.setTextAlign(Paint.Align.LEFT);
    }

    void body(Canvas c) {
        boolean mic = mic(), ready = FxState.online && mic && FxState.hasKey;
        int tone = ready ? 0x2FE6A0 : 0xFFC857;
        ring.set(34, 24, 66, 56);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(3.4f);
        p.setColor(0x33000000 | tone);
        c.drawOval(ring, p);
        p.setColor(0xFF000000 | tone);
        c.drawArc(ring, FxState.phase * 40 % 360, 280, false, p);
        p.setStyle(Paint.Style.FILL);
        p.setTextAlign(Paint.Align.CENTER);
        text(c, ready ? "✓" : "!", 50, 45, 15, 0xFF000000 | tone, true);
        text(c, ready ? "HAZIR" : "EKSİK VAR", 50, 69, 10, 0xFF000000 | tone, true);
        p.setTextAlign(Paint.Align.LEFT);
        row(c, 80, "İnternet", FxState.online ? "Var" : "Yok", FxState.online);
        row(c, 90, "Pil", "%" + FxState.battery, FxState.battery > 20);
        row(c, 100, "Mikrofon", mic ? "İzinli" : "Kapalı", mic);
        row(c, 110, "Anahtar", FxState.hasKey ? "Kayıtlı" : "Yok", FxState.hasKey);
    }

    String[][] detail() {
        return new String[][]{{"İnternet", FxState.link}, {"Pil", "%" + FxState.battery}, {"Mikrofon izni", mic() ? "Verildi" : "Yok"},
                {"Gemini anahtarı", FxState.hasKey ? "Kayıtlı" : "Ayarlardan girin"}, {"Yanıt sayısı", String.valueOf(FxState.replies)}};
    }
}
