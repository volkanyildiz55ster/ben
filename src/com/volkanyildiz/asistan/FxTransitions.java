package com.volkanyildiz.asistan;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.graphics.Shader;
import android.os.Build;
import android.view.View;

/** Ekran geçişi: yana kayma ve saydamlık; Android 12 ve üstünde ek olarak kısa bir bulanıklık çözülmesi. */
final class FxTransitions {
    static void forward(Activity a) { a.overridePendingTransition(R.anim.fx_in_right, R.anim.fx_out_left); }

    static void back(Activity a) { a.overridePendingTransition(R.anim.fx_in_left, R.anim.fx_out_right); }

    /** Yeni ekran açılırken çağrılır. */
    static void arrive(Activity a, Object savedState) {
        if (savedState != null || Build.VERSION.SDK_INT < 31) return;
        if (!a.getSharedPreferences("ayarlar", Activity.MODE_PRIVATE).getBoolean("fx", true)) return;
        final View v = a.findViewById(android.R.id.content);
        final float radius = new float[]{6, 12, 22}[a.getSharedPreferences("ayarlar", Activity.MODE_PRIVATE).getInt("fxLevel", 1)];
        ValueAnimator blur = ValueAnimator.ofFloat(radius, 0);
        blur.setDuration(320);
        blur.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            public void onAnimationUpdate(ValueAnimator animation) { blur(v, (Float) animation.getAnimatedValue()); }
        });
        blur.addListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator animation) { blur(v, 0); }
        });
        blur.start();
    }

    /** RenderEffect (API 31) derleme SDK'sında olmadığı için yansıma ile çağrılır. */
    private static void blur(View v, float radius) {
        try {
            Class<?> effect = Class.forName("android.graphics.RenderEffect");
            Object value = radius < .5f ? null : effect.getMethod("createBlurEffect", float.class, float.class, Shader.TileMode.class)
                    .invoke(null, radius, radius, Shader.TileMode.CLAMP);
            View.class.getMethod("setRenderEffect", effect).invoke(v, value);
        } catch (Exception e) { /* bulanıklık yoksa yalnızca kayma görünür */ }
    }
}
