package com.volkanyildiz.asistan;

import android.content.Context;
import android.graphics.*;
import android.view.View;
import android.view.ViewGroup;

/** Açılış (2 sn, dokununca geçilir): parçacıklar "NEXUS AI" yazısında toplanır, sonra panel çizgileri çizilir. */
final class BootView extends View {
    private static final float LENGTH = 2f;
    private static final int MAX = 900;
    private final float[] from = new float[MAX * 2], to = new float[MAX * 2], now = new float[MAX * 2];
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path(), piece = new Path();
    private final PathMeasure measure = new PathMeasure();
    private long start;
    private int count;
    private boolean done;

    private final Runnable after;

    BootView(Context c, Runnable after) {
        super(c);
        this.after = after;
        setClickable(true);
        setOnClickListener(new OnClickListener() {
            public void onClick(View v) { close(); }
        });
    }

    void close() {
        if (done) return;
        done = true;
        after.run();
        animate().alpha(0).setDuration(200).withEndAction(new Runnable() {
            public void run() {
                if (getParent() != null) ((ViewGroup) getParent()).removeView(BootView.this);
            }
        });
    }

    /** Yazıyı bir kez görünmez bitmap'e çizip dolu noktaları parçacık hedefi yapar. */
    @Override protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        if (w <= 0 || h <= 0) return;
        int bh = w / 4;
        Bitmap b = Bitmap.createBitmap(w, bh, Bitmap.Config.ARGB_8888);
        Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
        text.setTypeface(Nexus.font(getContext(), 2));
        text.setTextAlign(Paint.Align.CENTER);
        text.setColor(0xFFFFFFFF);
        text.setTextSize(Math.min(w * .15f, Nexus.dp(90)));
        new Canvas(b).drawText("NEXUS AI", w / 2f, bh * .7f, text);
        int[] px = new int[w * bh];
        b.getPixels(px, 0, w, 0, 0, w, bh);
        int gap = Math.max(3, w / (FxLevel.level == 0 ? 110 : 170)), filled = 0;
        for (int y = 0; y < bh; y += gap)
            for (int x = 0; x < w; x += gap) if ((px[y * w + x] >>> 24) > 128) filled++;
        int skip = filled / MAX + 1, seen = 0;
        count = 0;
        for (int y = 0; y < bh; y += gap)
            for (int x = 0; x < w; x += gap)
                if ((px[y * w + x] >>> 24) > 128 && seen++ % skip == 0 && count < MAX) {
                    to[count * 2] = x;
                    to[count * 2 + 1] = h * .42f - bh / 2f + y;
                    from[count * 2] = FxDraw.frac(count * .618034f) * w;
                    from[count * 2 + 1] = FxDraw.frac(count * .754877f) * h;
                    count++;
                }
        b.recycle();
        // Ana ekranın panel çerçeveleri
        float pw = w * .285f;
        path.rewind();
        panel(w * .03f, h * .14f, pw, pw * .7f);
        panel(w * .685f, h * .14f, pw, pw * .8f);
        panel(w * .03f, h * .55f, pw, pw * .8f);
        panel(w * .685f, h * .55f, pw, pw * .78f);
        path.moveTo(w * .03f, h * .09f);
        path.lineTo(w * .97f, h * .09f);
        path.moveTo(w * .05f, h * .8f);
        path.lineTo(w * .95f, h * .8f);
    }

    private void panel(float x, float y, float w, float h) {
        path.moveTo(x, y);
        path.lineTo(x + w * .8f, y);
        path.lineTo(x + w, y + h * .2f);
        path.lineTo(x + w, y + h);
        path.lineTo(x, y + h);
        path.close();
    }

    @Override protected void onDraw(Canvas c) {
        if (start == 0) start = System.nanoTime();
        float t = (System.nanoTime() - start) / 1e9f, w = getWidth();
        c.drawColor(FxSkin.background[0]);
        float k = Math.min(1, t / 1.1f);
        k = 1 - (1 - k) * (1 - k) * (1 - k);
        for (int i = 0; i < count * 2; i++) now[i] = from[i] + (to[i] - from[i]) * k;
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(Math.max(3, w / 190f));
        p.setColor(0xFF000000 | FxDraw.TEAL);
        c.drawPoints(now, 0, count * 2, p);
        // Panel çizgileri sırayla çizilir
        float draw = Math.max(0, Math.min(1, (t - 1f) / .9f));
        if (draw > 0) {
            p.setStrokeWidth(w * .004f);
            p.setColor(0xFF000000 | FxDraw.VIOLET);
            measure.setPath(path, false);
            int n = 0;
            do {
                float local = Math.max(0, Math.min(1, draw * 2.2f - n++ * .2f));
                piece.rewind();
                measure.getSegment(0, measure.getLength() * local, piece, true);
                c.drawPath(piece, p);
            } while (measure.nextContour());
        }
        p.setStyle(Paint.Style.FILL);
        p.setTextAlign(Paint.Align.CENTER);
        p.setTypeface(Nexus.font(getContext(), 0));
        p.setTextSize(Nexus.dp(13));
        p.setColor(FxDraw.argb(255 * Math.max(0, Math.min(1, (t - .8f) / .4f)), FxDraw.ICE));
        c.drawText("Kurucu: Volkan Yıldız", w / 2, getHeight() * .52f, p);
        if (Fx.on(Fx.BOOT)) { // yalnızca görsel; kimlik doğrulama değildir
            float y = getHeight() * (.36f + .15f * FxDraw.frac(t * 1.2f));
            p.setColor(FxDraw.argb(200, FxDraw.TEAL));
            c.drawRect(w * .12f, y, w * .88f, y + Math.max(2, w / 250f), p);
            p.setColor(FxDraw.argb(50, FxDraw.TEAL));
            c.drawRect(w * .12f, y - w * .03f, w * .88f, y, p);
        }
        if (t >= LENGTH - .2f) close(); // solma ile birlikte en fazla 2 sn
        if (!done) postInvalidateOnAnimation();
    }
}
