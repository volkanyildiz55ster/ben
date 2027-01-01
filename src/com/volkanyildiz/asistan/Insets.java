package com.volkanyildiz.asistan;

import android.app.Activity;
import android.view.View;
import android.view.WindowInsets;

/** Android 15+ kenardan kenara çizer; içeriği sistem çubuklarından uzak tutar. */
final class Insets {
    /** Ana ekran: sahne sistem çubuklarının arkasına da sızmasın diye zemin düz renktir. */
    static void main(Activity a, int color) {
        View content = a.findViewById(android.R.id.content);
        content.setBackgroundColor(color);
        listen(content, 0);
    }

    /** Alt ekranlar: temanın zemini; tablette içerik okunur genişlikte ortalanır. */
    static void apply(Activity a, Theme theme) {
        Nexus.init(a);
        View content = a.findViewById(android.R.id.content);
        content.setBackground(new NexusBackdrop(theme));
        int side = Math.max(0, Nexus.dp(a.getResources().getConfiguration().screenWidthDp - 720) / 2);
        content.setPadding(side, 0, side, 0);
        listen(content, side);
        if (theme.light) return;
        a.getWindow().setStatusBarColor(theme.background);
        a.getWindow().setNavigationBarColor(theme.background);
    }

    private static void listen(View content, final int side) {
        content.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            public WindowInsets onApplyWindowInsets(View v, WindowInsets i) {
                v.setPadding(Math.max(side, i.getSystemWindowInsetLeft()), i.getSystemWindowInsetTop(),
                        Math.max(side, i.getSystemWindowInsetRight()), i.getSystemWindowInsetBottom());
                return i.consumeSystemWindowInsets();
            }
        });
    }
}
