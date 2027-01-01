package com.volkanyildiz.asistan;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;

/** Ortada çekirdek, dört köşede ona bağlanan bilgi kartları. */
final class StageLayout extends ViewGroup {
    final CoreView core;
    /** Sol üst, sağ üst, sol alt, sağ alt. */
    final HoloPanel[] panels;

    StageLayout(Context c) {
        super(c);
        setClipChildren(false);
        HoloPanel.open = null; // ekran yeniden kurulunca eski panel başvurusu kalmasın
        core = new CoreView(c);
        panels = new HoloPanel[]{new SystemCard(c), new SkyCard(c), new ActivityCard(c), new TodayCard(c)};
        addView(core);
        for (HoloPanel p : panels) addView(p);
    }

    void arrive(long start) {
        core.arrive();
        for (int i = 0; i < panels.length; i++) panels[i].arrive(start + 350 + i * 110, i % 2 == 0 ? -1 : 1);
    }

    @Override protected void onMeasure(int wm, int hm) {
        setMeasuredDimension(MeasureSpec.getSize(wm), MeasureSpec.getSize(hm));
    }

    private static void place(View v, float x, float y, float w, float h) {
        v.measure(MeasureSpec.makeMeasureSpec((int) w, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec((int) h, MeasureSpec.EXACTLY));
        v.layout((int) x, (int) y, (int) x + (int) w, (int) y + (int) h);
    }

    @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
        float w = r - l, h = b - t, d = getResources().getDisplayMetrics().density;
        float cx = w / 2, cy = h / 2, radius = Math.min(w * .47f, h / 2 - 8 * d);
        boolean room = h > 220 * d;
        place(core, 0, 0, w, h);
        for (HoloPanel p : panels) p.setVisibility(room ? VISIBLE : GONE);
        if (!room) {
            HoloPanel.closeOpen();
            core.place(cx, cy, radius, new float[0]);
            return;
        }
        // Kısa ekranda yalnızca üst kartlar kalır, çekirdek altta büyür; diğerlerinde dört köşe dolar
        int shown = h < 300 * d ? 2 : 4;
        for (int i = shown; i < 4; i++) {
            if (HoloPanel.open == panels[i]) HoloPanel.closeOpen();
            panels[i].setVisibility(GONE);
        }
        float pad = 8 * d, gap = 10 * d;
        float tall = shown == 2 ? panels[0].units() : Math.max(panels[0].units() + panels[2].units(), panels[1].units() + panels[3].units());
        float pw = Math.min(Math.min(w * .335f, 200 * d), (h - 2 * pad - gap) * 100 / tall);
        float[] x = new float[shown], y = new float[shown]; // kartların çekirdeğe bakan köşeleri
        for (int i = 0; i < shown; i++) {
            boolean left = i % 2 == 0, top = i < 2;
            float ph = panels[i].units() * pw / 100, px = left ? pad : w - pad - pw, py = top ? pad : h - pad - ph;
            place(panels[i], px, py, pw, ph);
            x[i] = left ? px + pw : px;
            y[i] = top ? py + ph : py;
        }
        // Köşelere değmeyen en büyük yarıçap
        for (; radius > 30 * d; radius -= d) {
            if (shown == 2) cy = h - 8 * d - radius;
            float near = Float.MAX_VALUE;
            for (int i = 0; i < shown; i++) near = Math.min(near, (float) Math.hypot(x[i] - cx, y[i] - cy));
            if (near - 12 * d >= radius) break;
        }
        float[] leads = new float[shown * 4];
        for (int i = 0; i < shown; i++) {
            float dx = x[i] - cx, dy = y[i] - cy, k = (radius + 4 * d) / (float) Math.hypot(dx, dy);
            leads[i * 4] = x[i];
            leads[i * 4 + 1] = y[i];
            leads[i * 4 + 2] = cx + dx * k;
            leads[i * 4 + 3] = cy + dy * k;
        }
        core.place(cx, cy, radius, leads);
    }
}
