package com.volkanyildiz.asistan;

import android.content.SharedPreferences;

/** Efekt anahtarlarını ayarlardan okur. */
final class FxPrefs {
    static boolean[] wanted(SharedPreferences p) {
        boolean[] w = Fx.defaults();
        for (int i = 0; i < w.length; i++) w[i] = p.getBoolean("efekt" + i, w[i]);
        return w;
    }
    static void read(SharedPreferences p) {
        boolean[] w = wanted(p);
        // Ana "Görsel efektler" anahtarı kapalıysa yalnızca titreşim kalır
        if (!p.getBoolean("fx", true)) for (int i = 0; i < w.length; i++) w[i] &= i == Fx.HAPTIC;
        Fx.load(w);
    }
}
