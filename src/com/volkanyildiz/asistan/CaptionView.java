package com.volkanyildiz.asistan;

import android.content.Context;
import android.text.SpannableString;
import android.text.style.ForegroundColorSpan;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Kürenin altındaki büyük yazı: boştayken karşılama, dinlerken söylenenler. */
final class CaptionView extends LinearLayout {
    private static final int LONGEST = 150;
    private final TextView head, body, hint;
    private String heard = "";

    CaptionView(Context c) {
        super(c);
        setOrientation(VERTICAL);
        setGravity(Gravity.CENTER_HORIZONTAL);
        float d = c.getResources().getDisplayMetrics().density;
        setPadding((int) (28 * d), (int) (4 * d), (int) (28 * d), 0);
        head = line(c, 17, 0xFF000000 | FxDraw.TEAL);
        body = line(c, 28, 0xFF000000 | FxDraw.ICE);
        body.setPadding(0, (int) (6 * d), 0, (int) (6 * d));
        hint = line(c, 16, FxSkin.dim);
        rest();
    }

    private TextView line(Context c, int size, int color) {
        TextView t = new TextView(c);
        t.setTypeface(FxDraw.SANS);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setGravity(Gravity.CENTER);
        addView(t, new LayoutParams(-1, -2));
        return t;
    }

    void rest() {
        heard = "";
        head.setVisibility(GONE);
        hint.setVisibility(VISIBLE);
        hint.setText("Dokun ve konuş");
        body.setTextSize(28);
        body.setText(HeaderView.hello());
    }

    void listening() {
        heard = "";
        head.setVisibility(VISIBLE);
        head.setText("Dinliyorum");
        hint.setVisibility(GONE);
        body.setText("");
    }

    /** Tanınan metin: kesinleşen kısım parlak, yeni gelen kısım soluk. Uzun cümlenin sonu gösterilir. */
    void partial(String text) {
        int same = 0, max = Math.min(text.length(), heard.length());
        while (same < max && text.charAt(same) == heard.charAt(same)) same++;
        heard = text;
        String shown = text;
        if (text.length() > LONGEST) {
            int cut = text.indexOf(' ', text.length() - LONGEST) + 1;
            if (cut == 0) cut = text.length() - LONGEST;
            shown = "…" + text.substring(cut);
            same = Math.max(0, same - cut + 1);
        }
        SpannableString s = new SpannableString(shown);
        if (same < shown.length()) s.setSpan(new ForegroundColorSpan(FxSkin.dim), same, shown.length(), 0);
        body.setTextSize(shown.length() < 60 ? 28 : shown.length() < 100 ? 23 : 19);
        body.setText(s);
    }
}
