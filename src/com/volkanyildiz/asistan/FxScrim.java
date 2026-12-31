package com.volkanyildiz.asistan;

import android.animation.ValueAnimator;
import android.graphics.Shader;
import android.os.Build;
import android.view.View;

/**
 * Bir panel büyüyünce arkasındaki her şeyi koyulaştırır; Android 12 ve üstünde ayrıca bulanıklaştırır.
 * Düşük yoğunlukta yalnızca koyulaştırma yapılır.
 */
final class FxScrim {
    private final View[] behind;
    private final View[] panels;
    private final float density;
    private ValueAnimator animator;
    private View front;
    private float k;

    FxScrim(View[] behind, View[] panels, float density) {
        this.behind = behind;
        this.panels = panels;
        this.density = density;
    }

    void set(View panel, boolean open, boolean animate) {
        front = panel;
        if (animator != null) animator.cancel();
        float target = open ? 1 : 0;
        if (!animate) { apply(target); return; }
        animator = ValueAnimator.ofFloat(k, target);
        animator.setDuration(280);
        animator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            public void onAnimationUpdate(ValueAnimator a) { apply((Float) a.getAnimatedValue()); }
        });
        animator.start();
    }

    private void apply(float value) {
        k = value;
        float radius = FxLevel.level == 0 || !Fx.on(Fx.BLUR) ? 0 : (FxLevel.level == 1 ? 3 : 6) * density * k;
        for (View v : behind) dim(v, radius);
        for (View v : panels) {
            if (v != front) dim(v, radius);
            else { v.setAlpha(1); blur(v, 0); }
        }
    }

    private void dim(View v, float radius) {
        v.setAlpha(1 - .72f * k);
        blur(v, radius);
    }

    /** RenderEffect (API 31) derleme SDK'sında olmadığı için yansıma ile çağrılır. */
    static void blur(View v, float radius) {
        if (Build.VERSION.SDK_INT < 31) return;
        try {
            Class<?> effect = Class.forName("android.graphics.RenderEffect");
            Object value = radius < .5f ? null : effect.getMethod("createBlurEffect", float.class, float.class, Shader.TileMode.class)
                    .invoke(null, radius, radius, Shader.TileMode.CLAMP);
            View.class.getMethod("setRenderEffect", effect).invoke(v, value);
        } catch (Exception e) { /* bulanıklık yoksa yalnızca koyulaşır */ }
    }
}
