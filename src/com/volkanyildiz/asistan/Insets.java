package com.volkanyildiz.asistan;

import android.app.Activity;
import android.view.View;
import android.view.WindowInsets;

/** Android 15+ kenardan kenara çizer; içeriği sistem çubuklarından uzak tutar. */
final class Insets {
    static void apply(Activity a, int color) {
        View content = a.findViewById(android.R.id.content);
        content.setBackgroundColor(color);
        content.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            public WindowInsets onApplyWindowInsets(View v, WindowInsets i) {
                v.setPadding(i.getSystemWindowInsetLeft(), i.getSystemWindowInsetTop(),
                        i.getSystemWindowInsetRight(), i.getSystemWindowInsetBottom());
                return i.consumeSystemWindowInsets();
            }
        });
    }
}
