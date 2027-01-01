package com.volkanyildiz.asistan;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;

/** Robot ortada; solda menü, üstte karşılama, sağda durum panelleri. Dar alanda yalnızca robot kalır. */
final class StageLayout extends ViewGroup {
    final CrystalView crystal;
    final HoloPanel[] panels;
    final SideMenu menu;

    StageLayout(Context c, SideMenu menu) {
        super(c);
        this.menu = menu;
        setClipChildren(false);
        HoloPanel.open = null; // ekran yeniden kurulunca eski panel başvurusu kalmasın
        crystal = new CrystalView(c);
        panels = ArmorPanels.all(c);
        addView(crystal);
        addView(menu);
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

    /** Solda menü, sağda panel sütunu, ortada selamlama ve robot. Yer azsa harita paneli gizlenir. */
    @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
        float w = r - l, h = b - t, d = getResources().getDisplayMetrics().density;
        float gap = 5 * d, edge = 8 * d;
        boolean room = h > 190 * d;
        place(crystal, 0, 0, w, h);
        for (HoloPanel p : panels) p.setVisibility(room ? VISIBLE : GONE);
        menu.setVisibility(room ? VISIBLE : GONE);
        ArmorScene scene = crystal.scene;
        scene.orb.setEmpty();
        if (!room) {
            HoloPanel.closeOpen();
            scene.room.set(0, 0, w, h);
            return;
        }
        float status = panels[1].units(), where = panels[2].units(), recent = panels[3].units();
        float most = Math.min(w * .335f, 300 * d), pw = Math.min(most, (h - 2 * gap) / (status + where + recent) * 100);
        boolean map = pw > 112 * d;
        if (!map) {
            pw = Math.min(most, (h - gap) / (status + recent) * 100);
            panels[2].setVisibility(GONE);
            if (HoloPanel.open == panels[2]) HoloPanel.closeOpen();
        }
        float u = pw / 100, x = w - edge - pw, used = u * (status + recent + (map ? where : 0));
        float space = Math.min(14 * d, (h - used) / (map ? 2 : 1)), y = 0;
        place(panels[1], x, y, pw, status * u);
        y += status * u + space;
        if (map) {
            place(panels[2], x, y, pw, where * u);
            y += where * u + space;
        }
        place(panels[3], x, y, pw, recent * u);

        float mw = Math.min(w * .262f, 150 * d) * (1 + (Access.text - 1) * .3f), full = 7 * 46 * d;
        float mh = h - Math.min(full, h - 104 * d) > 100 * d && h - 104 * d > 7 * 34 * d ? Math.min(full, h - 104 * d) : Math.min(full, h);
        place(menu, edge, 0, mw, mh);
        if (h - mh > 90 * d) scene.orb.set(edge, mh + 6 * d, edge + mw, h);
        float left = edge + mw + gap, right = x - gap, gw = Math.min(right - left, 200 * d);
        place(panels[0], (left + right - gw) / 2, 0, gw, panels[0].units() * gw / 100);
        scene.room.set(left, panels[0].units() * gw / 100 + 4 * d, right, h);
    }
}
