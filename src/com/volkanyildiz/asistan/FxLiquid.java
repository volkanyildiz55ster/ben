package com.volkanyildiz.asistan;

import android.view.MotionEvent;
import android.view.View;
import android.view.animation.OvershootInterpolator;

/** Sıvı buton: basınca jöle gibi esneyip geri toplanır. Düşükte yalnızca hafif küçülme. */
final class FxLiquid {
    static void attach(View button) {
        button.setOnTouchListener(new View.OnTouchListener() {
            public boolean onTouch(View v, MotionEvent e) {
                if (!Fx.on(Fx.LIQUID) || Access.still) return false;
                int action = e.getActionMasked();
                float rest = v.isSelected() ? 1.12f : 1;
                if (action == MotionEvent.ACTION_DOWN) {
                    boolean soft = FxLevel.level > 0;
                    v.animate().scaleX(rest * (soft ? 1.12f : .96f)).scaleY(rest * (soft ? .86f : .96f)).setStartDelay(0).setDuration(90);
                } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL)
                    v.animate().scaleX(rest).scaleY(rest).setStartDelay(0).setDuration(320).setInterpolator(new OvershootInterpolator(3));
                return false;
            }
        });
    }
}
