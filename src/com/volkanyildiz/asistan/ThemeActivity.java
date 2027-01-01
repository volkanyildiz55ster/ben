package com.volkanyildiz.asistan;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** 3 boyutlu tema galerisi: kaydırdıkça kartlar döner, dokununca tema seçilir. */
public class ThemeActivity extends Activity {
    private SharedPreferences prefs;
    private HorizontalScrollView scroll;
    private LinearLayout row;
    private int cardWidth, gap;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("ayarlar", MODE_PRIVATE);
        final int selected = prefs.getInt("theme", 0);
        float density = getResources().getDisplayMetrics().density;
        int screen = getResources().getDisplayMetrics().widthPixels;
        cardWidth = Math.min((int) (screen * .66f), (int) (320 * density));
        gap = (int) (8 * density);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        LinearLayout head = new LinearLayout(this);
        head.setPadding((int) (14 * density), (int) (10 * density), (int) (14 * density), 0);
        View back = Nexus.header(this, "Temalar");
        head.addView(back, new LinearLayout.LayoutParams(-1, -2));
        root.addView(head);
        root.addView(new View(this), new LinearLayout.LayoutParams(1, 0, 1));
        root.addView(label("Kaydırın, beğendiğiniz karta dokunun", 15, 0xFFB6C2F2));

        scroll = new HorizontalScrollView(this);
        scroll.setHorizontalScrollBarEnabled(false);
        scroll.setClipChildren(false);
        row = new LinearLayout(this);
        row.setClipChildren(false);
        int side = Math.max(0, (screen - cardWidth) / 2 - gap);
        row.setPadding(side, (int) (24 * density), side, (int) (24 * density));
        for (int i = 0; i < Theme.ALL.length; i++) {
            final int index = i;
            Card card = new Card(this, Theme.ALL[i], i == selected);
            card.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    prefs.edit().putInt("theme", index).apply();
                    finish();
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(cardWidth, (int) (cardWidth * 1.45f));
            lp.setMargins(gap, 0, gap, 0);
            row.addView(card, lp);
        }
        scroll.addView(row);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, -2));
        root.addView(label("Tema; ayarlar, notlar ve diğer ekranların rengini belirler.", 13, 0xFF98A4D2));
        root.addView(new View(this), new LinearLayout.LayoutParams(1, 0, 1));
        FrameLayout frame = new FrameLayout(this);
        frame.addView(root);
        setContentView(frame);
        Insets.main(this, 0xFF04061A);
        findViewById(android.R.id.content).setBackground(new NexusBackdrop(Theme.ALL[Theme.NEXUS]));

        scroll.setOnScrollChangeListener(new View.OnScrollChangeListener() {
            public void onScrollChange(View v, int x, int y, int oldX, int oldY) { turn(); }
        });
        scroll.post(new Runnable() {
            public void run() {
                scroll.scrollTo(selected * (cardWidth + 2 * gap), 0);
                turn();
            }
        });
    }

    /** Ortadan uzaklaşan kartlar geriye döner ve küçülür. */
    private void turn() {
        float middle = scroll.getScrollX() + scroll.getWidth() / 2f;
        for (int i = 0; i < row.getChildCount(); i++) {
            View card = row.getChildAt(i);
            float off = Math.max(-1.4f, Math.min(1.4f, (card.getLeft() + card.getWidth() / 2f - middle) / cardWidth));
            card.setCameraDistance(9000 * getResources().getDisplayMetrics().density);
            card.setRotationY(-38 * off);
            card.setScaleX(1 - .14f * Math.abs(off));
            card.setScaleY(1 - .14f * Math.abs(off));
            card.setAlpha(1 - .35f * Math.min(1, Math.abs(off)));
        }
    }

    private TextView label(String s, int size, int color) {
        TextView v = new TextView(this);
        v.setText(s);
        v.setTextSize(size);
        v.setTextColor(color);
        v.setGravity(Gravity.CENTER);
        return v;
    }

    private final class Card extends View {
        private final Theme theme;
        private final boolean selected;
        private final ThemeArt art = new ThemeArt();
        private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);

        Card(Context c, Theme theme, boolean selected) {
            super(c);
            this.theme = theme;
            this.selected = selected;
            setClickable(true);
            setFocusable(true);
            setContentDescription(theme.name + (selected ? ", seçili" : ""));
        }

        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight();
            boolean move = prefs.getBoolean("fx", true);
            art.draw(c, theme, w, h, move ? (System.nanoTime() / 1000000 % 3600000) / 1000f : 1.4f);
            text.setTextAlign(Paint.Align.CENTER);
            text.setTypeface(Nexus.font(getContext(), 2));
            text.setTextSize(w * .09f);
            text.setColor(theme.light ? 0xFF10202B : theme.text);
            c.drawText(theme.name, w / 2, h * .9f, text);
            if (selected) {
                text.setTextSize(w * .055f);
                text.setColor(theme.accent);
                c.drawText("✓ Seçili", w / 2, h * .96f, text);
            }
            if (move) postInvalidateDelayed(33);
        }
    }

    @Override protected void onPostCreate(android.os.Bundle saved) {
        super.onPostCreate(saved);
        FxTransitions.arrive(this, saved);
    }

    @Override public void finish() {
        super.finish();
        FxTransitions.back(this);
    }
}
