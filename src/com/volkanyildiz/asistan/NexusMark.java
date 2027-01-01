package com.volkanyildiz.asistan;

import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.Drawable;

/** Marka işareti: maviden mora akan ışıklı sonsuzluk. ring açıkken yapay zekâ mesajlarındaki küçük küredir. */
final class NexusMark extends Drawable {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = NexusIcon.infinity();
    private final boolean ring;
    private final int size;
    private Shader ink, ball;

    NexusMark(int size, boolean ring) {
        this.size = size;
        this.ring = ring;
        p.setStrokeJoin(Paint.Join.ROUND);
        p.setStrokeCap(Paint.Cap.ROUND);
    }

    @Override public void draw(Canvas c) {
        Rect b = getBounds();
        float r = Math.min(b.width(), b.height()) / 2f;
        if (ink == null) {
            ink = new LinearGradient(-1, -.4f, 1, .4f, new int[]{0xFF3CCBFF, 0xFF000000 | FxDraw.TEAL, 0xFF000000 | FxDraw.VIOLET, 0xFFC77DFF}, null, Shader.TileMode.CLAMP);
            ball = new RadialGradient(0, 0, 1, new int[]{0xFF0B1038, 0xFF10164E, 0xFF000000 | FxDraw.mix(FxDraw.VIOLET, FxDraw.TEAL, .4f)}, new float[]{0, .68f, 1}, Shader.TileMode.CLAMP);
        }
        c.save();
        c.translate(b.exactCenterX(), b.exactCenterY());
        c.scale(r, r);
        if (ring) {
            p.setStyle(Paint.Style.FILL);
            p.setShader(ball);
            p.setAlpha(255);
            c.drawCircle(0, 0, 1, p);
            c.scale(.58f, .58f);
        } else c.scale(.9f, .9f);
        p.setStyle(Paint.Style.STROKE);
        p.setShader(ink);
        p.setStrokeWidth(.34f);
        p.setAlpha(60);
        c.drawPath(path, p);
        p.setStrokeWidth(.19f);
        p.setAlpha(255);
        c.drawPath(path, p);
        p.setShader(null);
        c.restore();
    }

    @Override public int getIntrinsicWidth() { return Nexus.dp(size); }
    @Override public int getIntrinsicHeight() { return Nexus.dp(size); }
    @Override public void setAlpha(int a) { }
    @Override public void setColorFilter(ColorFilter f) { }
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
}
