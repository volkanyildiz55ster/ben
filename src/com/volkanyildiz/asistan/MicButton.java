package com.volkanyildiz.asistan;

import android.content.Context;
import android.graphics.*;
import android.view.View;

/** Mikrofon düğmesi: dinlerken nabız gibi atar ve çevresine ses dalgası halkaları yayar. */
public class MicButton extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF box = new RectF();
    private LinearGradient calm, hot;
    private boolean active;
    private float level;

    public MicButton(Context c) {
        super(c);
        setClickable(true);
        setFocusable(true);
        setContentDescription("Mikrofon");
    }

    public void set(boolean active, float level) {
        this.active = active;
        this.level = level;
        invalidate();
    }

    @Override protected void drawableStateChanged() {
        super.drawableStateChanged();
        invalidate();
    }

    @Override protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        calm = new LinearGradient(0, 0, w, h, 0xFF000000 | FxDraw.TEAL, 0xFF000000 | FxDraw.VIOLET, Shader.TileMode.CLAMP);
        hot = new LinearGradient(0, 0, w, h, 0xFF000000 | FxDraw.FUCHSIA, 0xFFFF8A4D, Shader.TileMode.CLAMP);
    }

    private void hexagon(float x, float y, float r) {
        path.rewind();
        for (int i = 0; i < 6; i++) {
            double a = i * Math.PI / 3;
            float px = x + (float) Math.cos(a) * r, py = y + (float) Math.sin(a) * r;
            if (i == 0) path.moveTo(px, py); else path.lineTo(px, py);
        }
        path.close();
    }

    /** Robot teması: iç içe halkalar içinde yuvarlak mikrofon. */
    private void armor(Canvas c, float x, float y, float u) {
        int tone = active ? FxSkin.listen : FxDraw.TEAL;
        float beat = active ? 1 + .05f * FxDraw.sin(FxState.t * 9) + .08f * level : 1, b = u * (isPressed() ? .66f : .7f) * beat;
        p.setShader(null);
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFF03102A);
        c.drawCircle(x, y, u * .95f, p);
        p.setColor((active ? 0x66000000 : 0x50000000) | (active ? FxSkin.listen : FxDraw.BLUE));
        c.drawCircle(x, y, b, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.BUTT);
        p.setStrokeWidth(u * .05f);
        p.setColor(0xFF000000 | tone);
        c.drawCircle(x, y, b, p);
        box.set(x - u * .88f, y - u * .88f, x + u * .88f, y + u * .88f);
        p.setStrokeWidth(u * .07f);
        p.setColor(0xC0000000 | (active ? FxSkin.listen : FxDraw.BLUE));
        for (int i = 0; i < 4; i++) c.drawArc(box, FxState.phase * 24 % 360 + i * 90, 66, false, p);
        if (active) for (int i = 0; i < 2; i++) {
            float k = (FxState.t * 1.1f + i / 2f) % 1;
            p.setColor(((int) (200 * (1 - k)) << 24) | tone);
            c.drawCircle(x, y, b + (u * .97f - b) * k, p);
        }
        icon.draw(c, p, TileView.VOICE, x, y, b * .52f, 0xFF000000 | FxDraw.mix(tone, 0xFFFFFF, .45f));
    }

    private final LineIcons icon = new LineIcons();

    @Override protected void onDraw(Canvas c) {
        float x = getWidth() / 2f, y = getHeight() / 2f, u = Math.min(x, y);
        if (u <= 0) return;
        if (FxSkin.skin == FxSkin.ARMOR) { armor(c, x, y, u); return; }
        float beat = active ? 1 + .08f * (float) Math.sin(FxState.t * 9) + .1f * level : 1;
        float b = u * (isPressed() ? .55f : .6f) * beat;
        p.setStyle(Paint.Style.STROKE);
        if (active)
            for (int i = 0; i < 3; i++) {
                float k = (FxState.t * 1.1f + i / 3f) % 1;
                p.setStrokeWidth(u * .05f);
                p.setColor(((int) (220 * (1 - k)) << 24) | FxDraw.FUCHSIA);
                c.drawCircle(x, y, u * (.6f + .38f * k + .02f * level), p);
            }
        else {
            p.setStrokeWidth(u * .035f);
            p.setColor(0x77000000 | FxDraw.TEAL);
            hexagon(x, y, b * 1.22f);
            c.drawPath(path, p);
        }
        hexagon(x, y, b);
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFFFFFFFF);
        p.setShader(active ? hot : calm);
        c.drawPath(path, p);
        p.setShader(null);
        p.setColor(0xFF050B22);
        box.set(x - b * .19f, y - b * .5f, x + b * .19f, y + b * .12f);
        c.drawRoundRect(box, b * .19f, b * .19f, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(b * .1f);
        p.setStrokeCap(Paint.Cap.ROUND);
        box.set(x - b * .36f, y - b * .37f, x + b * .36f, y + b * .29f);
        c.drawArc(box, 0, 180, false, p);
        c.drawLine(x, y + b * .29f, x, y + b * .5f, p);
    }
}
