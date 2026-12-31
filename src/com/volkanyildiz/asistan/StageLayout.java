package com.volkanyildiz.asistan;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;

/** Kristali ortaya, panelleri köşelere, enerji çubuğunu alta yerleştirir; dar alanda panelleri gizler. */
final class StageLayout extends ViewGroup {
    final CrystalView crystal;
    final HoloPanel[] panels;
    final EnergyBar energy;

    StageLayout(Context c) {
        super(c);
        setClipChildren(false);
        HoloPanel.open = null; // ekran yeniden kurulunca eski panel başvurusu kalmasın
        crystal = new CrystalView(c);
        energy = new EnergyBar(c);
        panels = new HoloPanel[]{new StatusPanel(c), new NeuralPanel(c), new DataPanel(c), new LinkPanel(c)};
        addView(crystal);
        addView(energy);
        for (HoloPanel p : panels) addView(p);
    }

    void arrive(long start) {
        for (int i = 0; i < panels.length; i++) panels[i].arrive(start + i * 130);
    }

    @Override protected void onMeasure(int wm, int hm) {
        setMeasuredDimension(MeasureSpec.getSize(wm), MeasureSpec.getSize(hm));
    }

    private static void place(View v, float x, float y, float w, float h) {
        v.measure(MeasureSpec.makeMeasureSpec((int) w, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec((int) h, MeasureSpec.EXACTLY));
        v.layout((int) x, (int) y, (int) x + (int) w, (int) y + (int) h);
    }

    /** Dikeyde paneller köşelerde; yatay ekran ve geniş tablette kristalin iki yanında sütun olur. */
    @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
        float w = r - l, h = b - t, density = getResources().getDisplayMetrics().density;
        boolean tall = h > w * .7f, sides = !tall && h > 170 * density && w > h;
        place(crystal, 0, 0, w, h);
        for (HoloPanel p : panels) p.setVisibility(tall || sides ? VISIBLE : GONE);
        energy.setVisibility(tall || sides ? VISIBLE : GONE);
        if (tall) {
            float pw = Math.min(w * .285f, h * .55f) * (1 + (Access.text - 1) * .5f), u = pw / 100;
            place(panels[0], w * .02f, h * .02f, pw, panels[0].units() * u);
            place(panels[1], w - w * .02f - pw, h * .01f, pw, panels[1].units() * u);
            place(panels[2], w * .015f, h - 84 * u, pw, panels[2].units() * u);
            place(panels[3], w - w * .015f - pw, h - 80 * u, pw, panels[3].units() * u);
            // Büyük yazıda paneller genişlese de enerji çubuğu aralarında kalır
            float ex = Math.max(w * .315f, w * .015f + pw), ew = w - 2 * ex;
            place(energy, ex, h - ew * .25f, ew, ew * .22f);
        } else if (sides) {
            // Sütun yüksekliği 162 birim: iki panel ve aradaki boşluk
            float pw = Math.min(w * .24f, h / 1.66f), u = pw / 100;
            place(panels[0], w * .01f, h * .01f, pw, panels[0].units() * u);
            place(panels[2], w * .01f, h - 84 * u, pw, panels[2].units() * u);
            place(panels[1], w * .99f - pw, h * .01f, pw, panels[1].units() * u);
            place(panels[3], w * .99f - pw, h - 80 * u, pw, panels[3].units() * u);
            float ew = Math.min(w * .4f, w - 2.2f * pw);
            place(energy, (w - ew) / 2, h - ew * .17f, ew, ew * .17f);
        } else HoloPanel.closeOpen();
    }
}
