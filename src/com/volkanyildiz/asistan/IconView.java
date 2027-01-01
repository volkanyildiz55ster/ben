package com.volkanyildiz.asistan;

import android.content.Context;
import android.graphics.*;
import android.view.View;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;

/** 3B modellenmiş ikon düğmesi; görüntüler art/ikonlar/modelle.py ile üretilir. Adı verilirse altına yazılır. */
final class IconView extends View {
    private static final HashMap<String, Bitmap> cache = new HashMap<String, Bitmap>();
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final RectF box = new RectF();
    private final Bitmap icon;
    private final String label;
    private final float size, d;

    /** size: ikonun en büyük kenarı (dp). label boşsa yalnızca ikon görünür, ad ekran okuyucuya kalır. */
    IconView(Context c, String file, String name, boolean labelled, float size, View.OnClickListener action) {
        super(c);
        icon = load(c, file);
        label = labelled ? name : "";
        this.size = size;
        d = c.getResources().getDisplayMetrics().density;
        setContentDescription(name);
        setFocusable(true);
        setOnClickListener(action);
    }

    static Bitmap load(Context c, String file) {
        Bitmap b = cache.get(file);
        if (b != null) return b;
        try {
            InputStream in = c.getAssets().open("ikon/" + file + ".webp");
            try { b = BitmapFactory.decodeStream(in); } finally { in.close(); }
        } catch (IOException e) { throw new IllegalStateException("İkon yok: " + file, e); }
        cache.put(file, b);
        return b;
    }

    static void draw(Canvas c, Paint p, RectF box, Bitmap b, float x, float y, float half) {
        box.set(x - half, y - half, x + half, y + half);
        c.drawBitmap(b, null, box, p);
    }

    /** Açılışta ikon kendi ekseninde dönerek gelir. */
    void arrive(int order) {
        if (Access.still) return;
        setCameraDistance(3000 * d);
        setAlpha(0);
        setRotationY(-90);
        animate().alpha(1).rotationY(0).setStartDelay(order * 35).setDuration(320);
    }

    @Override protected void drawableStateChanged() { super.drawableStateChanged(); invalidate(); }

    @Override protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight(), text = label.isEmpty() ? 0 : 14 * d * Access.text, gap = text == 0 ? 0 : 10 * d;
        float half = Math.min(size * d, Math.min(w - 12 * d, h - text - gap - 6 * d)) / 2;
        float y = (h - text - gap) / 2;
        if (isPressed() || isSelected() || isFocused()) {
            p.setColor(0x3A000000 | FxDraw.TEAL);
            c.drawCircle(w / 2, y, Math.min(half * 1.55f, Math.min(w, h) / 2), p);
        }
        p.setColor(0xFFFFFFFF);
        draw(c, p, box, icon, w / 2, y, half);
        if (text == 0) return;
        p.setTypeface(FxDraw.SANS);
        p.setTextAlign(Paint.Align.CENTER);
        p.setColor(Hud.TEXT);
        p.setTextSize(text);
        float wide = p.measureText(label), room = w - 4 * d;
        if (wide > room) p.setTextSize(text * room / wide);
        c.drawText(label, w / 2, y + half + gap + text * .75f, p);
    }
}
