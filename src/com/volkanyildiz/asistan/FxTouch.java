package com.volkanyildiz.asistan;

import android.content.res.ColorStateList;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.RippleDrawable;
import android.view.HapticFeedbackConstants;
import android.view.View;

/** Dokununca dalga (ripple) ve kısa titreşim. Titreşim, telefonun dokunma titreşimi ayarına uyar; izin istemez. */
final class FxTouch {
    static void ripple(View v, Drawable content, int rgb) {
        v.setBackground(new RippleDrawable(ColorStateList.valueOf(0x99000000 | rgb), content, null));
    }

    static void tick(View v) {
        if (Fx.on(Fx.HAPTIC)) v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
        FxSound.key();
    }
}
