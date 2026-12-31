package com.volkanyildiz.asistan;

import android.content.Context;
import android.graphics.Canvas;

/** Neural Network: düğümler arasında akan ışık sinyalleri (görsel süs; ayrıntıda gerçek bilgiler). */
final class NeuralPanel extends HoloPanel {
    private static final int[] LAYERS = {3, 4, 4, 2};

    NeuralPanel(Context c) { super(c, "NEURAL NETWORK", FxDraw.VIOLET, 1, -14); }

    float units() { return 80; }

    private static float y(int layer, int i) { return 50 + (i - (LAYERS[layer] - 1) / 2f) * 14; }

    void body(Canvas c) {
        for (int l = 0; l < 3; l++)
            for (int i = 0; i < LAYERS[l]; i++)
                for (int j = 0; j < LAYERS[l + 1]; j++) {
                    float x1 = 12 + l * 25, x2 = x1 + 25;
                    FxDraw.line(c, add, x1, y(l, i), x2, y(l + 1, j), .5f, FxDraw.argb(60, FxDraw.VIOLET));
                    // Her bağlantının kendi gecikmesiyle akan sinyal
                    int id = l * 16 + i * 4 + j;
                    if (FxLevel.level == 0 ? id % 7 != 0 : id % 3 != 0) continue;
                    float k = FxDraw.frac(FxState.phase * .7f + id * .173f);
                    FxDraw.light(c, add, l % 2 == 0 ? 0 : 3, x1 + 25 * k, y(l, i) + (y(l + 1, j) - y(l, i)) * k, 3.6f, 3.6f, 255);
                }
        for (int l = 0; l < 4; l++)
            for (int i = 0; i < LAYERS[l]; i++) {
                float r = 4 + 2 * (.5f + .5f * FxDraw.sin(FxState.phase * 3 - l * 1.4f + i));
                FxDraw.light(c, add, l == 3 ? 3 : 2, 12 + l * 25, y(l, i), r, r, 255);
            }
    }

    String[][] detail() {
        return new String[][]{{"Yapay zekâ", "Google Gemini"}, {"Model", FxState.persona},
                {"Bağlantı", FxState.hasKey ? "Anahtar kayıtlı" : "Anahtar yok"}, {"Ağ", FxState.link},
                {"Şema", "Görsel temsil"}};
    }
}
