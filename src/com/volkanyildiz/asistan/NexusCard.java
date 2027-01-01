package com.volkanyildiz.asistan;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.MotionEvent;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Simgeli cam kart: ana ekrandaki hızlı işlemler ve Keşfet kutuları. */
final class NexusCard extends LinearLayout {
    private final ImageView mark;
    private final TextView title, note;
    private final String icon;
    private final int tint;
    private ImageView go;

    NexusCard(Context c, String icon, int color, String name, String about, OnClickListener l) {
        super(c);
        setGravity(android.view.Gravity.CENTER_VERTICAL);
        setBackground(new NexusGlass(20, NexusGlass.CARD));
        setClickable(true);
        setFocusable(true);
        setOnClickListener(l);
        setContentDescription(name + ". " + about);
        this.icon = icon;
        tint = 0xFF000000 | FxDraw.mix(color, 0xFFFFFF, .2f);
        mark = new ImageView(c);
        mark.setScaleType(ImageView.ScaleType.CENTER);
        mark.setImageDrawable(new NexusIcon(icon, 0xFF000000 | FxDraw.mix(color, 0xFFFFFF, .35f), 21));
        GradientDrawable halo = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{0x66000000 | (color & 0xFFFFFF), 0x22000000 | (color & 0xFFFFFF)});
        halo.setCornerRadius(Nexus.dp(13));
        halo.setStroke(Nexus.dp(1), 0x77000000 | (color & 0xFFFFFF));
        mark.setBackground(halo);
        addView(mark, Nexus.at(42, 42, 0, 0, 0, 12, 0));
        LinearLayout words = Nexus.column(c);
        title = Nexus.text(c, name, 15, Nexus.TEXT, 1);
        note = Nexus.text(c, about, 12.5f, Nexus.dim(), 0);
        note.setMaxLines(2);
        note.setEllipsize(android.text.TextUtils.TruncateAt.END);
        words.addView(title);
        words.addView(note, Nexus.at(-2, -2, 0, 0, 2, 0, 0));
        addView(words, Nexus.at(0, -2, 1, 0, 0, 0, 0));
        setPadding(Nexus.dp(13), Nexus.dp(12), Nexus.dp(10), Nexus.dp(12));
        setMinimumHeight(Nexus.dp(68));
        if (Fx.on(Fx.TILT) && !Access.still) setOnTouchListener(new OnTouchListener() {
            public boolean onTouch(View v, MotionEvent e) { tilt(e.getX(), e.getY(), e.getActionMasked()); return false; }
        });
    }

    /** Ana ekran biçimi: kutusuz renkli simge, sağda yuvarlak ok. */
    NexusCard arrow() {
        mark.setBackground(null);
        mark.setLayoutParams(Nexus.at(28, 42, 0, 0, 0, 9, 0));
        title.setTextSize(14);
        note.setTextSize(11.5f);
        mark.setImageDrawable(new NexusIcon(icon, tint, 25));
        go = new ImageView(getContext());
        go.setScaleType(ImageView.ScaleType.CENTER);
        go.setImageDrawable(new NexusIcon("go", 0xFFD9DEFF, 14));
        GradientDrawable disc = new GradientDrawable();
        disc.setShape(GradientDrawable.OVAL);
        disc.setColor(0x66000000 | FxDraw.mix(FxDraw.VIOLET, FxDraw.TEAL, .4f));
        disc.setStroke(Nexus.dp(1), 0x66A99BFF);
        go.setBackground(disc);
        addView(go, Nexus.at(26, 26, 0, 6, 0, 0, 0));
        return this;
    }

    /** Dar kartta ok yerini yazıya bırakır. */
    @Override protected void onMeasure(int ws, int hs) {
        if (go != null) go.setVisibility(MeasureSpec.getSize(ws) < Nexus.dp(176) * Math.max(1, Access.text) ? GONE : VISIBLE);
        super.onMeasure(ws, hs);
    }

    /** Yer azsa yalnızca simge ve ad kalır. */
    void compact(boolean on) {
        if (on == (note.getVisibility() == GONE)) return;
        note.setVisibility(on ? GONE : VISIBLE);
        title.setTextSize(on ? 13.5f : 15);
        setMinimumHeight(Nexus.dp(on ? 50 : 68));
        setPadding(Nexus.dp(on ? 7 : 13), Nexus.dp(on ? 5 : 12), Nexus.dp(10), Nexus.dp(on ? 5 : 12));
    }

    /** Parmak ya da fare hangi köşedeyse kart oraya eğilir. */
    private void tilt(float x, float y, int action) {
        boolean rest = action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL || action == MotionEvent.ACTION_HOVER_EXIT;
        setCameraDistance(Nexus.dp(1400));
        animate().rotationY(rest ? 0 : (x / getWidth() - .5f) * 13).rotationX(rest ? 0 : (.5f - y / getHeight()) * 13)
                .scaleX(rest ? 1 : .985f).scaleY(rest ? 1 : .985f).setDuration(rest ? 420 : 90).setInterpolator(Nexus.EASE);
    }

    @Override public boolean onHoverEvent(MotionEvent e) {
        if (Fx.on(Fx.TILT) && !Access.still) tilt(e.getX(), e.getY(), e.getActionMasked());
        return super.onHoverEvent(e);
    }
}
