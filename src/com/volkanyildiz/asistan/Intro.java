package com.volkanyildiz.asistan;

import android.content.Context;
import android.graphics.*;
import android.view.View;
import android.view.ViewGroup;

/** Açılış: kristal çekirdek yaklaşarak belirir ve sistem yüklenir. Dokununca geçilir. */
final class Intro extends View {
    private static final long LENGTH = 2400;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final NebulaArt art = new NebulaArt();
    private final long start = System.nanoTime();
    private boolean done;

    Intro(Context c) {
        super(c);
        setClickable(true);
        setOnClickListener(new OnClickListener() {
            public void onClick(View v) { close(); }
        });
    }

    private void close() {
        if (done) return;
        done = true;
        animate().alpha(0).setDuration(300).withEndAction(new Runnable() {
            public void run() {
                if (getParent() != null) ((ViewGroup) getParent()).removeView(Intro.this);
            }
        });
    }

    @Override protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        art.resize(w, h, getResources().getDisplayMetrics().density);
    }

    @Override protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;
        float t = (System.nanoTime() - start) / 1e9f;
        art.t = t;
        art.phase = t * 3;
        art.energy = Math.min(1, t / 1.6f);
        float grow = Math.min(1, t / 1.1f);
        grow = 1 - (1 - grow) * (1 - grow) * (1 - grow);
        art.yaw = (1 - grow) * 4;
        art.space(c);
        c.save();
        c.scale(.3f + .7f * grow, .3f + .7f * grow, w / 2, h * .42f);
        art.stage(c, h * .18f, h * .18f + w * .69f); // panelsiz, yalnızca çekirdek
        c.restore();
        int alpha = (int) (255 * Math.max(0, Math.min(1, (t - .6f) / .6f)));
        p.setTextAlign(Paint.Align.CENTER);
        p.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        p.setLetterSpacing(.22f);
        p.setTextSize(w * .095f);
        p.setColor((alpha << 24) | NebulaArt.ICE);
        c.drawText("NEBULA X", w / 2, h * .7f, p);
        p.setLetterSpacing(.1f);
        p.setTypeface(Typeface.MONOSPACE);
        p.setTextSize(w * .029f);
        p.setColor((alpha << 24) | NebulaArt.TEAL);
        c.drawText("ARTIFICIAL INTELLIGENCE SYSTEM", w / 2, h * .745f, p);
        p.setColor((alpha << 24) | 0xAABBD8);
        c.drawText("Kurucu: Volkan Yıldız", w / 2, h * .785f, p);
        // Yükleme çizgisi
        p.setStrokeWidth(w * .008f);
        p.setColor(0x33FFFFFF);
        c.drawLine(w * .25f, h * .83f, w * .75f, h * .83f, p);
        p.setColor(0xFF000000 | NebulaArt.TEAL);
        c.drawLine(w * .25f, h * .83f, w * (.25f + .5f * Math.min(1, t * 1000 / LENGTH)), h * .83f, p);
        if (t * 1000 > LENGTH) close();
        postInvalidateOnAnimation();
    }
}
