package com.volkanyildiz.asistan;

import android.widget.TextView;

/** Cevabı harf harf yazar; uygulama arka plana geçerse kalan metin hemen tamamlanır. */
final class FxTypewriter implements Runnable {
    private static FxTypewriter current;
    private final TextView view;
    private final String text;
    private final Runnable after;
    private final int step;
    private int n;

    private FxTypewriter(TextView view, String text, Runnable after) {
        this.view = view;
        this.text = text;
        this.after = after;
        step = Math.max(1, text.length() / 140);
    }

    static void type(TextView view, String text, Runnable after) {
        finish();
        current = new FxTypewriter(view, text, after);
        view.setText("");
        view.post(current);
    }

    static void finish() {
        if (current == null) return;
        current.view.removeCallbacks(current);
        current.view.setText(current.text);
        current = null;
    }

    public void run() {
        n = Math.min(text.length(), n + step);
        view.setText(text.substring(0, n));
        after.run();
        if (n < text.length()) view.postDelayed(this, 18);
        else if (current == this) current = null;
    }
}
