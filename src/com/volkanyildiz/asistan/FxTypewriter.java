package com.volkanyildiz.asistan;

import android.view.View;
import android.widget.TextView;
import java.util.ArrayList;

/** Yanıtı parça parça yazar: biçimli yazılar harf harf, kod ve tablolar sırası gelince. Arka plana geçince hemen tamamlanır. */
final class FxTypewriter implements Runnable {
    private static FxTypewriter current;
    private final ArrayList<View> parts;
    private final ArrayList<CharSequence> texts = new ArrayList<CharSequence>();
    private final Runnable after;
    private int part, n, step = 1;

    private FxTypewriter(ArrayList<View> parts, Runnable after) {
        this.parts = parts;
        this.after = after;
        int total = 0;
        for (View v : parts) {
            CharSequence s = v instanceof TextView ? ((TextView) v).getText() : null;
            texts.add(s);
            total += s == null ? 40 : s.length();
        }
        step = Math.max(2, total / 130);
    }

    /** parts: yukarıdan aşağı görünümler; metin olmayanlar tek seferde belirir. */
    static void type(ArrayList<View> parts, Runnable after) {
        finish();
        if (parts.isEmpty()) return;
        current = new FxTypewriter(parts, after);
        for (View v : parts) v.setVisibility(View.GONE);
        parts.get(0).post(current);
    }

    static void finish() {
        FxTypewriter t = current;
        if (t == null) return;
        current = null;
        t.parts.get(0).removeCallbacks(t);
        for (int i = t.part; i < t.parts.size(); i++) t.complete(i);
        t.after.run();
    }

    private void complete(int i) {
        if (texts.get(i) != null) ((TextView) parts.get(i)).setText(texts.get(i));
        parts.get(i).setVisibility(View.VISIBLE);
    }

    public void run() {
        if (current != this) return;
        View v = parts.get(part);
        CharSequence s = texts.get(part);
        v.setVisibility(View.VISIBLE);
        n += step;
        if (s == null || n >= s.length()) {
            complete(part++);
            n = 0;
        } else ((TextView) v).setText(s.subSequence(0, n));
        after.run();
        if (part < parts.size()) parts.get(0).postDelayed(this, 18);
        else current = null;
    }
}
