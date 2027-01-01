package com.volkanyildiz.asistan;

import android.graphics.*;

/** Mavi HUD çerçevesi ve çizgi simgeler: ana ekranın ortak görünümü. */
final class Hud {
    static final int HOME = 0, SCAN = 1, NEWS = 2, CHAT = 3, BELL = 4, NOTE = 5, GEAR = 6, APPS = 7, CAMERA = 8, HISTORY = 9, MORE = 10, PHONE = 11;
    static final int EDGE = 0x1E8CFF, CYAN = 0x3FD8FF, FILL = 0xD9061634, TEXT = 0xFFEAF6FF, SOFT = 0xFF9CC4EE;
    private static final RectF box = new RectF();

    static void frame(Canvas c, Paint p, float l, float t, float r, float b, float radius, int edge, float d, boolean strong) {
        box.set(l, t, r, b);
        p.setShader(null);
        p.setStyle(Paint.Style.FILL);
        p.setColor(strong ? 0xE60B3A86 : FILL);
        c.drawRoundRect(box, radius, radius, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(4 * d);
        p.setColor(0x33000000 | edge);
        c.drawRoundRect(box, radius, radius, p);
        p.setStrokeWidth(1.2f * d);
        p.setColor(0xFF000000 | edge);
        c.drawRoundRect(box, radius, radius, p);
        p.setStyle(Paint.Style.FILL);
    }

    /** s: simgenin yarı boyu. */
    static void icon(Canvas c, Paint p, int kind, float x, float y, float s, int argb) {
        p.setShader(null);
        p.setColor(argb);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(s * .17f);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
        Path path = new Path();
        switch (kind) {
            case HOME:
                path.moveTo(x - s, y); path.lineTo(x, y - s * .9f); path.lineTo(x + s, y);
                path.moveTo(x - s * .7f, y - s * .15f); path.lineTo(x - s * .7f, y + s * .85f);
                path.lineTo(x + s * .7f, y + s * .85f); path.lineTo(x + s * .7f, y - s * .15f);
                break;
            case SCAN:
                c.drawCircle(x - s * .18f, y - s * .18f, s * .65f, p);
                path.moveTo(x + s * .3f, y + s * .3f); path.lineTo(x + s * .9f, y + s * .9f);
                break;
            case NEWS:
                c.drawCircle(x, y, s * .9f, p);
                box.set(x - s * .42f, y - s * .9f, x + s * .42f, y + s * .9f);
                c.drawOval(box, p);
                path.moveTo(x - s * .9f, y); path.lineTo(x + s * .9f, y);
                break;
            case CHAT:
                box.set(x - s, y - s * .8f, x + s, y + s * .6f);
                c.drawRoundRect(box, s * .5f, s * .5f, p);
                path.moveTo(x - s * .45f, y + s * .6f); path.lineTo(x - s * .7f, y + s); path.lineTo(x, y + s * .6f);
                for (int i = -1; i <= 1; i++) c.drawPoint(x + i * s * .42f, y - s * .1f, p);
                break;
            case BELL:
                path.moveTo(x - s * .85f, y + s * .55f); path.lineTo(x - s * .6f, y + s * .25f); path.lineTo(x - s * .6f, y - s * .2f);
                box.set(x - s * .6f, y - s * .85f, x + s * .6f, y + s * .45f);
                path.arcTo(box, 180, 180);
                path.lineTo(x + s * .6f, y + s * .25f); path.lineTo(x + s * .85f, y + s * .55f); path.close();
                c.drawPoint(x, y + s * .9f, p);
                break;
            case NOTE:
                box.set(x - s * .7f, y - s * .95f, x + s * .7f, y + s * .95f);
                c.drawRoundRect(box, s * .15f, s * .15f, p);
                for (int i = -1; i <= 1; i++) { path.moveTo(x - s * .35f, y + i * s * .4f); path.lineTo(x + s * .35f, y + i * s * .4f); }
                break;
            case GEAR:
                c.drawCircle(x, y, s * .3f, p);
                c.drawCircle(x, y, s * .68f, p);
                for (int i = 0; i < 8; i++) {
                    float a = i * .785398f;
                    path.moveTo(x + FxDraw.cos(a) * s * .72f, y + FxDraw.sin(a) * s * .72f);
                    path.lineTo(x + FxDraw.cos(a) * s, y + FxDraw.sin(a) * s);
                }
                break;
            case PHONE:
                path.moveTo(x - s * .75f, y - s * .8f); path.lineTo(x - s * .35f, y - s * .85f); path.lineTo(x - s * .15f, y - s * .35f);
                path.lineTo(x - s * .4f, y - s * .12f);
                path.quadTo(x - s * .1f, y + s * .45f, x + s * .15f, y + s * .45f);
                path.lineTo(x + s * .4f, y + s * .18f); path.lineTo(x + s * .88f, y + s * .4f); path.lineTo(x + s * .8f, y + s * .8f);
                path.quadTo(x - s * .7f, y + s * .9f, x - s * .75f, y - s * .8f);
                break;
            case APPS:
                box.set(x - s * .55f, y - s, x + s * .55f, y + s);
                c.drawRoundRect(box, s * .2f, s * .2f, p);
                path.moveTo(x - s * .15f, y + s * .7f); path.lineTo(x + s * .15f, y + s * .7f);
                break;
            case CAMERA:
                box.set(x - s, y - s * .55f, x + s, y + s * .8f);
                c.drawRoundRect(box, s * .2f, s * .2f, p);
                c.drawCircle(x, y + s * .12f, s * .35f, p);
                path.moveTo(x - s * .4f, y - s * .55f); path.lineTo(x - s * .22f, y - s * .85f);
                path.lineTo(x + s * .22f, y - s * .85f); path.lineTo(x + s * .4f, y - s * .55f);
                break;
            case HISTORY:
                c.drawCircle(x, y, s * .85f, p);
                path.moveTo(x, y - s * .45f); path.lineTo(x, y); path.lineTo(x + s * .4f, y + s * .2f);
                break;
            default:
                for (int i = 0; i < 4; i++) {
                    float cx = x + (i % 2 == 0 ? -.5f : .5f) * s, cy = y + (i < 2 ? -.5f : .5f) * s;
                    box.set(cx - s * .34f, cy - s * .34f, cx + s * .34f, cy + s * .34f);
                    c.drawRoundRect(box, s * .1f, s * .1f, p);
                }
        }
        c.drawPath(path, p);
        p.setStyle(Paint.Style.FILL);
    }
}
