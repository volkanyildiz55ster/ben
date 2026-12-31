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
    private final RectF box = new RectF();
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
        box.set(3, 3, w - 3, h - 3);
        p.setStyle(Paint.Style.FILL);
        // Cam kart: üstte simge renginden hafif ışık, ince renkli çerçeve
        p.setColor(isPressed() ? tint | 0x88000000 : theme.card);
        c.drawRoundRect(box, u * .22f, u * .22f, p);
        p.setShader(new LinearGradient(0, 0, 0, h, tint | 0x55000000, tint, Shader.TileMode.CLAMP));
        c.drawRoundRect(box, u * .22f, u * .22f, p);
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(2);
        p.setColor(tint | 0xAA000000);
        c.drawRoundRect(box, u * .22f, u * .22f, p);
        float x = w / 2;
        icons.draw(c, kind, x, h * .39f, u * .22f, t);
        p.setStyle(Paint.Style.FILL);
        p.setColor(theme.text);
        p.setTextSize(u * .16f);
        p.setTextAlign(Paint.Align.CENTER);
        c.drawText(NAMES[kind], x, h * .9f, p);
        // Yalnızca ekranda görünen simgeler, saniyede 15 kare
        if (move && getGlobalVisibleRect(seen)) postInvalidateDelayed(66);
    }
}
