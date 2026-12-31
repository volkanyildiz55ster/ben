package com.volkanyildiz.asistan;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.view.View;

/** Ekran geçişi: yana kayma ve saydamlık; açılışta sırayla glitch, portal, kara delik. */
final class FxTransitions {
    static void forward(Activity a) { a.overridePendingTransition(R.anim.fx_in_right, R.anim.fx_out_left); }

    static void back(Activity a) { a.overridePendingTransition(R.anim.fx_in_left, R.anim.fx_out_right); }

    private static int turn;

    /** Yeni ekran açılırken çağrılır: glitch, portal ve kara delik sırayla, aynı anda yalnız biri. Düşükte solma. */
    static void arrive(Activity a, Object savedState) {
        android.content.SharedPreferences p = a.getSharedPreferences("ayarlar", Activity.MODE_PRIVATE);
        Access.read(a, p);
        FxPrefs.read(p);
        if (savedState != null || Access.still || !p.getBoolean("fx", true) || !Fx.on(Fx.TRANSITION)) return;
        final View v = a.findViewById(android.R.id.content);
        if (p.getInt("fxLevel", 1) == 0) {
            v.setAlpha(0);
            v.animate().alpha(1).setDuration(250);
            return;
        }
        final int kind = turn++ % 3;
        ValueAnimator go = ValueAnimator.ofFloat(0, 1);
        go.setDuration(kind == 0 ? 280 : 380);
        go.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            public void onAnimationUpdate(ValueAnimator animation) {
                float k = (Float) animation.getAnimatedValue(), left = 1 - k;
                if (kind == 0) { // glitch: kısa titreme ve kayma
                    v.setTranslationX(left * 40 * (float) Math.sin(k * 45));
                    v.setAlpha(((int) (k * 14)) % 3 == 0 && k < .7f ? .55f : 1);
                    return;
                }
                float size = kind == 1 ? .6f + .4f * k : .2f + .8f * k; // portal ve kara delik
                v.setScaleX(size);
                v.setScaleY(size);
                v.setRotation(kind == 2 ? -90 * left * left : 0);
                v.setAlpha(Math.min(1, k * 1.6f));
            }
        });
        go.addListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator animation) {
                v.setTranslationX(0);
                v.setScaleX(1);
                v.setScaleY(1);
                v.setRotation(0);
                v.setAlpha(1);
            }
        });
        go.start();
    }

}
