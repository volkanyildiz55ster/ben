package com.volkanyildiz.asistan;

import android.content.Context;
import android.graphics.*;
import android.view.View;

/** Özel çizilmiş simgeli kategori düğmesi. */
public class TileView extends View {
    public static final int WEATHER = 0, LOCATION = 1, SHARE = 2, SIM = 3, IMAGE = 4, VOICE = 5, THEME = 6, NOTES = 7, SETTINGS = 8, CAMERA = 9;
    public static final String[] NAMES = {"Hava", "Konum", "Paylaş", "Simülasyon", "Görsel", "Ses", "Tema", "Notlar", "Ayarlar", "Kamera"};
    private final int kind;
    private final Theme theme;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

    public TileView(Context c, int kind, Theme theme) {
        super(c);
        this.kind = kind;
        this.theme = theme;
        setClickable(true);
        setFocusable(true);
        setContentDescription(NAMES[kind]);
    }

    @Override protected void drawableStateChanged() {
        super.drawableStateChanged();
        invalidate();
    }

    @Override protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight(), u = Math.min(w, h * .9f);
        if (u <= 0) return;
        p.setStyle(Paint.Style.FILL);
        p.setColor(isPressed() ? (theme.accent & 0x00FFFFFF) | 0x66000000 : theme.card);
        c.drawRoundRect(new RectF(3, 3, w - 3, h - 3), u * .2f, u * .2f, p);
        float x = w / 2, y = h * .38f, r = u * .22f;
        p.setColor(theme.accent);
        p.setStrokeWidth(u * .05f);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStyle(Paint.Style.STROKE);
        Path path = new Path();
        switch (kind) {
            case WEATHER:
                c.drawCircle(x + r * .35f, y - r * .35f, r * .55f, p);
                p.setStyle(Paint.Style.FILL);
                c.drawCircle(x - r * .5f, y + r * .35f, r * .45f, p);
                c.drawCircle(x + r * .05f, y + r * .1f, r * .6f, p);
                c.drawCircle(x + r * .6f, y + r * .4f, r * .4f, p);
                c.drawRect(x - r * .5f, y + r * .35f, x + r * .6f, y + r * .8f, p);
                break;
            case LOCATION:
                path.moveTo(x, y + r * 1.1f);
                path.cubicTo(x - r * 1.5f, y - r * .4f, x - r * .5f, y - r * 1.2f, x, y - r * 1.2f);
                path.cubicTo(x + r * .5f, y - r * 1.2f, x + r * 1.5f, y - r * .4f, x, y + r * 1.1f);
                c.drawPath(path, p);
                c.drawCircle(x, y - r * .35f, r * .28f, p);
                break;
            case SHARE:
                c.drawLine(x - r * .7f, y, x + r * .7f, y - r * .7f, p);
                c.drawLine(x - r * .7f, y, x + r * .7f, y + r * .7f, p);
                p.setStyle(Paint.Style.FILL);
                c.drawCircle(x - r * .7f, y, r * .33f, p);
                c.drawCircle(x + r * .7f, y - r * .7f, r * .33f, p);
                c.drawCircle(x + r * .7f, y + r * .7f, r * .33f, p);
                break;
            case SIM:
                for (int i = 0; i < 3; i++) {
                    c.save();
                    c.rotate(i * 60, x, y);
                    c.drawOval(new RectF(x - r * 1.15f, y - r * .42f, x + r * 1.15f, y + r * .42f), p);
                    c.restore();
                }
                p.setStyle(Paint.Style.FILL);
                c.drawCircle(x, y, r * .22f, p);
                break;
            case IMAGE:
                c.drawRoundRect(new RectF(x - r * 1.1f, y - r * .9f, x + r * 1.1f, y + r * .9f), r * .2f, r * .2f, p);
                path.moveTo(x - r * .8f, y + r * .6f);
                path.lineTo(x - r * .2f, y - r * .1f);
                path.lineTo(x + r * .2f, y + r * .3f);
                path.lineTo(x + r * .5f, y);
                path.lineTo(x + r * .8f, y + r * .6f);
                c.drawPath(path, p);
                c.drawCircle(x + r * .45f, y - r * .4f, r * .16f, p);
                break;
            case VOICE:
                p.setStyle(Paint.Style.FILL);
                path.moveTo(x - r, y - r * .35f);
                path.lineTo(x - r * .55f, y - r * .35f);
                path.lineTo(x, y - r);
                path.lineTo(x, y + r);
                path.lineTo(x - r * .55f, y + r * .35f);
                path.lineTo(x - r, y + r * .35f);
                c.drawPath(path, p);
                p.setStyle(Paint.Style.STROKE);
                c.drawArc(new RectF(x - r * .45f, y - r * .5f, x + r * .55f, y + r * .5f), -55, 110, false, p);
                c.drawArc(new RectF(x - r * .7f, y - r, x + r * 1.1f, y + r), -55, 110, false, p);
                break;
            case THEME:
                c.drawCircle(x, y, r * 1.1f, p);
                p.setStyle(Paint.Style.FILL);
                for (int i = 0; i < 4; i++) {
                    p.setColor(Theme.ALL[i].glow);
                    c.drawCircle(x + (i % 2 == 0 ? -1 : 1) * r * .45f, y + (i < 2 ? -1 : 1) * r * .45f, r * .26f, p);
                }
                break;
            case NOTES:
                c.drawRoundRect(new RectF(x - r * .85f, y - r * 1.1f, x + r * .85f, y + r * 1.1f), r * .2f, r * .2f, p);
                for (int i = -1; i <= 1; i++) c.drawLine(x - r * .45f, y + i * r * .5f, x + r * .45f, y + i * r * .5f, p);
                break;
            case CAMERA:
                c.drawRoundRect(new RectF(x - r * 1.2f, y - r * .65f, x + r * 1.2f, y + r * .95f), r * .25f, r * .25f, p);
                c.drawLine(x - r * .5f, y - r * .95f, x + r * .5f, y - r * .95f, p);
                c.drawCircle(x, y + r * .15f, r * .48f, p);
                break;
            default:
                c.drawCircle(x, y, r * .72f, p);
                c.drawCircle(x, y, r * .25f, p);
                for (int i = 0; i < 8; i++) {
                    float cos = (float) Math.cos(i * Math.PI / 4), sin = (float) Math.sin(i * Math.PI / 4);
                    c.drawLine(x + cos * r * .8f, y + sin * r * .8f, x + cos * r * 1.15f, y + sin * r * 1.15f, p);
                }
        }
        p.setStyle(Paint.Style.FILL);
        p.setColor(theme.text);
        p.setTextSize(u * .16f);
        p.setTextAlign(Paint.Align.CENTER);
        c.drawText(NAMES[kind], x, h * .86f, p);
    }
}
