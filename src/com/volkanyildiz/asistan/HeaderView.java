package com.volkanyildiz.asistan;

import android.content.Context;
import android.graphics.*;
import android.view.View;

/** Üst başlık: NEBULA X, kurucu, saat, bağlantı ve sistem durumu. */
final class HeaderView extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint add = FxDraw.additive();
    private final float d;
    private LinearGradient shade;
    private String link = "", linkLabel = "";

    HeaderView(Context c) {
        super(c);
        d = c.getResources().getDisplayMetrics().density;
        setContentDescription("NEBULA X, Kurucu: Volkan Yıldız");
    }

    @Override protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        shade = new LinearGradient(0, 0, w * .55f, 0, new int[]{0xFF000000 | FxDraw.ICE, 0xFF000000 | FxDraw.TEAL,
                0xFF000000 | FxDraw.BLUE}, null, Shader.TileMode.CLAMP);
    }

    @Override protected void onDraw(Canvas c) {
        float w = getWidth(), x = 16 * d, right = w - 48 * d;
        p.setTextAlign(Paint.Align.LEFT);
        p.setTypeface(FxDraw.SANS_BOLD);
        p.setLetterSpacing(.14f);
        p.setTextSize(Math.min(27 * d, w * .07f));
        p.setColor(0xFFFFFFFF);
        p.setShader(shade);
        if (FxSkin.skin == FxSkin.RETRO) {
            float pixel = Math.min(3.4f * d, w * .5f / 47);
            FxRetro.text(c, p, "NEBULA X", x, 32 * d, pixel);
        } else c.drawText("NEBULA X", x, 32 * d, p);
        p.setShader(null);
        p.setTypeface(Typeface.MONOSPACE);
        p.setLetterSpacing(.06f);
        p.setTextSize(Math.min(9.5f * d, w * .025f));
        p.setColor(0xFF000000 | FxDraw.TEAL);
        c.drawText("ARTIFICIAL INTELLIGENCE SYSTEM", x, 47 * d, p);
        p.setColor(FxSkin.dim);
        c.drawText(FxState.founder, x, 61 * d, p);
        p.setLetterSpacing(0);
        p.setTextAlign(Paint.Align.RIGHT);
        p.setTypeface(FxDraw.MONO_BOLD);
        p.setTextSize(Math.min(15 * d, w * .04f));
        p.setColor(0xFF000000 | FxDraw.ICE);
        c.drawText(FxState.clock, right, 24 * d, p);
        p.setTextSize(Math.min(8.5f * d, w * .022f));
        p.setColor(FxState.online ? 0xFF4DFFA6 : 0xFFFF5C7A);
        if (!link.equals(FxState.link)) {
            link = FxState.link;
            linkLabel = link + " ●";
        }
        c.drawText(linkLabel, right, 39 * d, p);
        p.setColor(0xFF000000 | FxState.color());
        c.drawText(FxState.NAMES[FxState.state], right, 52 * d, p);
        if (FxState.wx >= 0) {
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xFF000000 | FxDraw.ICE);
            p.setTextSize(Math.min(10.5f * d, w * .028f));
            c.drawText(FxState.temperature, right, 66 * d, p);
            WeatherChip.draw(c, p, FxState.wx, FxState.day, right - p.measureText(FxState.temperature) - 11 * d, 62 * d, 7 * d);
        }
        float y = 71 * d;
        FxDraw.line(c, add, x, y, w - x, y, d, FxDraw.argb(90, FxDraw.BLUE));
        FxDraw.light(c, add, 0, x + FxDraw.frac(FxState.t * .16f) * (w - 2 * x), y, 22 * d, 3 * d, 230);
    }
}
