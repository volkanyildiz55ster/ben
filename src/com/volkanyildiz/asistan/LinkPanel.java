package com.volkanyildiz.asistan;

import android.content.Context;
import android.graphics.Canvas;

/** System Connection: gerçek ağ durumu. */
final class LinkPanel extends HoloPanel {
    LinkPanel(Context c) { super(c, "SYSTEM CONNECTION", FxDraw.FUCHSIA, 3, -14); }

    float units() { return 78; }

    void body(Canvas c) {
        boolean on = FxState.online;
        text(c, FxState.link, 7, 33, 9.5f, on ? 0xFF4DFFA6 : 0xFFFF5C7A, true);
        for (int i = 0; i < 5; i++) FxDraw.line(c, add, 72 + i * 5, 34, 72 + i * 5, 31 - i * 2.4f, 2.6f, FxDraw.argb(on ? 230 : 50, FxDraw.TEAL));
        FxDraw.line(c, add, 16, 54, 84, 54, .7f, FxDraw.argb(130, FxDraw.FUCHSIA));
        for (int i = 0; i < 3 && on; i++)
            FxDraw.light(c, add, i % 2 == 0 ? 0 : 3, 16 + 68 * FxDraw.frac(FxState.phase * .35f + i / 3f), 54, 5, 5, 255);
        FxDraw.light(c, add, 0, 16, 54, 9, 9, 230);
        FxDraw.light(c, add, 3, 84, 54, 9, 9, on ? 230 : 60);
        text(c, "CİHAZ", 7, 71, 6.5f, FxSkin.dim, false);
        text(c, "AĞ", 80, 71, 6.5f, FxSkin.dim, false);
    }

    String[][] detail() {
        return new String[][]{{"İnternet", FxState.online ? "Var" : "Yok"}, {"Bağlantı", FxState.link},
                {"Gemini anahtarı", FxState.hasKey ? "Kayıtlı" : "Yok"}, {"Saat", FxState.clock}, {"Pil", "%" + FxState.battery}};
    }
}
