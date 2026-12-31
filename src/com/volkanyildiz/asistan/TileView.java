package com.volkanyildiz.asistan;

import android.content.Context;
import android.graphics.*;
import android.view.View;

/** Özel çizilmiş simgeli kategori düğmesi. */
public class TileView extends View {
    public static final int WEATHER = 0, LOCATION = 1, SHARE = 2, SIM = 3, IMAGE = 4, VOICE = 5, THEME = 6, NOTES = 7, SETTINGS = 8, CAMERA = 9,
            MONEY = 10, PRAYER = 11, NEWS = 12, SHOP = 13, TALK = 14, RECORD = 15, SCAN = 16, WALL = 17, MODELS = 18;
    public static final String[] NAMES = {"Hava", "Konum", "Paylaş", "Simülasyon", "Görsel", "Ses", "Tema", "Notlar", "Ayarlar", "Kamera",
            "Döviz", "Namaz", "Haber", "Liste", "Sohbet", "Kayıt", "Belge", "Duvar", "Modeller"};
    private final int kind;
    private final Theme theme;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path shape = new Path();
    private final Rect seen = new Rect();
    private final Icons icons = new Icons();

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
        boolean move = getContext().getSharedPreferences("ayarlar", Context.MODE_PRIVATE).getBoolean("fx", true);
        float t = move ? (System.nanoTime() / 1000000 % 3600000) / 1000f : 1.2f;
        int tint = Icons.tint(kind) & 0x00FFFFFF;
        // Köşeleri kesik cam tuş, üstte simge renginde ışık çizgisi
        float cut = u * .24f;
        shape.rewind();
        shape.moveTo(3 + cut, 3);
        shape.lineTo(w - 3, 3);
        shape.lineTo(w - 3, h - 3 - cut);
        shape.lineTo(w - 3 - cut, h - 3);
        shape.lineTo(3, h - 3);
        shape.lineTo(3, 3 + cut);
        shape.close();
        p.setStyle(Paint.Style.FILL);
        p.setColor(isPressed() ? tint | 0x88000000 : theme.card);
        c.drawPath(shape, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(2);
        p.setColor(0x66000000 | FxDraw.TEAL);
        c.drawPath(shape, p);
        p.setStrokeWidth(u * .035f);
        p.setColor(tint | 0xFF000000);
        c.drawLine(3 + cut, 4, w * .66f, 4, p);
        float x = w / 2;
        icons.draw(c, kind, x, h * .39f, u * .22f, t);
        p.setStyle(Paint.Style.FILL);
        p.setColor(theme.text);
        p.setTextSize(u * .16f * Math.min(1.2f, Access.text));
        p.setTextAlign(Paint.Align.CENTER);
        c.drawText(NAMES[kind], x, h * .9f, p);
        // Yalnızca ekranda görünen simgeler, saniyede 15 kare
        if (move && isSelected() && getGlobalVisibleRect(seen)) postInvalidateDelayed(33);
    }
}
