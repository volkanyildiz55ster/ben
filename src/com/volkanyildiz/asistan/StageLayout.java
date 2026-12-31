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

    @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
        float w = r - l, h = b - t, pw = w * .285f, u = pw / 100;
        boolean room = h > w * .7f;
        place(crystal, 0, 0, w, h);
        for (HoloPanel p : panels) p.setVisibility(room ? VISIBLE : GONE);
        energy.setVisibility(room ? VISIBLE : GONE);
        if (!room) {
            HoloPanel.closeOpen();
            return;
        }
        place(panels[0], w * .02f, h * .02f, pw, panels[0].units() * u);
        place(panels[1], w * .695f, h * .01f, pw, panels[1].units() * u);
        place(panels[2], w * .015f, h - 84 * u, pw, panels[2].units() * u);
        place(panels[3], w * .7f, h - 80 * u, pw, panels[3].units() * u);
        place(energy, w * .315f, h - 32 * u, w * .37f, 28 * u);
    }
}
