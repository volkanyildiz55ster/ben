package com.volkanyildiz.asistan;

import android.content.Context;
import android.content.SharedPreferences;
import android.provider.Settings;

/** Erişilebilirlik: sistem yazı boyutu, yüksek kontrast ve sistemdeki "animasyonları kaldır" ayarı. */
final class Access {
    /** Çizilen yazıların büyütme oranı (düzen bozulmasın diye en çok 1,3). */
    static float text = 1;
    static boolean contrast, still;

    static void read(Context c, SharedPreferences p) {
        text = Math.max(1, Math.min(1.3f, c.getResources().getConfiguration().fontScale));
        contrast = p.getBoolean("contrast", false);
        still = Settings.Global.getFloat(c.getContentResolver(), Settings.Global.ANIMATOR_DURATION_SCALE, 1) == 0;
    }

    static String key(Context c, SharedPreferences p) {
        return p.getBoolean("contrast", false) + "/"
                + (Settings.Global.getFloat(c.getContentResolver(), Settings.Global.ANIMATOR_DURATION_SCALE, 1) == 0);
    }
}
