package com.volkanyildiz.asistan;

import android.content.Context;
import android.graphics.*;
import java.util.ArrayList;

/** Son etkinlik: bu oturumda söylediğiniz son komutlar. */
final class ActivityCard extends HoloPanel {
    ActivityCard(Context c) { super(c, "SON ETKİNLİK", Hud.EDGE, 0, 0); }

    float units() { return 70; }

    private static String[] last() {
        ArrayList<String> out = new ArrayList<String>();
        ArrayList<String> lines = ChatView.lines();
        for (int i = lines.size() - 1; i >= 0 && out.size() < 4; i--)
            if (lines.get(i).startsWith("Siz: ")) out.add(lines.get(i).substring(5).replace('\n', ' '));
        return out.toArray(new String[0]);
    }

    private static String cut(String s, int n) { return s.length() <= n ? s : s.substring(0, n - 1) + "…"; }

    void body(Canvas c) {
        String[] said = last();
        if (said.length == 0) text(c, "Henüz komut yok", 9, 36, 8, Hud.SOFT, false);
        for (int i = 0; i < said.length && i < 3; i++) {
            p.setColor(0xFF000000 | Hud.CYAN);
            c.drawCircle(10, 30 + i * 14 - 2.6f, 2.4f, p);
            text(c, cut(said[i], 19), 16, 30 + i * 14, 7.8f, Hud.TEXT, false);
        }
    }

    String[][] detail() {
        String[] said = last();
        String[][] rows = new String[Math.max(1, said.length)][];
        rows[0] = new String[]{"Komut", "Henüz yok"};
        for (int i = 0; i < said.length; i++) rows[i] = new String[]{(i + 1) + ". komut", cut(said[i], 16)};
        return rows;
    }
}
