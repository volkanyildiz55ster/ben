package com.volkanyildiz.asistan;

import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** Harcamalar: aylık toplam, türlere göre çubuklar ve kayıt listesi. */
public class SpendingActivity extends Screen {
    private int back;

    @Override protected void onCreate(Bundle state) { build(state, "harcama", "Harcamalar"); }

    void fill() {
        final EditText field = field("markete 450 lira", "");
        field.setSingleLine(true);
        field.setImeOptions(EditorInfo.IME_ACTION_DONE);
        field.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            public boolean onEditorAction(TextView v, int id, android.view.KeyEvent e) {
                if (e != null && e.getAction() != android.view.KeyEvent.ACTION_DOWN) return true;
                add(field.getText().toString());
                return true;
            }
        });
        box.addView(field);
        buttons(box, button("Ekle", true, new View.OnClickListener() {
            public void onClick(View v) { add(field.getText().toString()); }
        }));

        long from = Spending.month(back);
        List<Spending.Item> items = Spending.between(this, from, Spending.month(back - 1));
        long[] totals = Spending.totals(items);
        long sum = 0, most = 1;
        for (long t : totals) { sum += t; most = Math.max(most, t); }

        LinearLayout card = card();
        card.addView(text(new SimpleDateFormat("LLLL yyyy", new Locale("tr", "TR")).format(new Date(from)), 14, dim(), false));
        card.addView(text(Daily.money(sum), 32, theme.text, true));
        boolean[] used = new boolean[totals.length];
        for (int n = 0; n < totals.length; n++) { // büyükten küçüğe
            int top = -1;
            for (int i = 0; i < totals.length; i++) if (!used[i] && totals[i] > 0 && (top < 0 || totals[i] > totals[top])) top = i;
            if (top < 0) break;
            used[top] = true;
            bar(card, Daily.KINDS[top], totals[top], totals[top] / (float) most);
        }
        TextView older = button("Önceki ay", false, new View.OnClickListener() {
            public void onClick(View v) { back++; redraw(); }
        });
        TextView newer = button("Sonraki ay", false, new View.OnClickListener() {
            public void onClick(View v) { back--; redraw(); }
        });
        if (back == 0) buttons(card, older); else buttons(card, older, newer);

        if (items.isEmpty()) box.addView(hint("Bu ay kayıt yok. Sesle de ekleyebilirsin: \"Markete 450 lira verdim.\""));
        else box.addView(hint("Silmek için kayda dokun."));
        for (final Spending.Item i : items) {
            LinearLayout row = card();
            row.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout names = column();
            names.addView(text(i.note, 16, theme.text, false));
            names.addView(text(Daily.KINDS[i.kind] + ", " + new SimpleDateFormat("d MMMM HH:mm", new Locale("tr", "TR")).format(new Date(i.when)), 13, dim(), false));
            row.addView(names, new LinearLayout.LayoutParams(0, -2, 1));
            row.addView(text(Daily.money(i.cents), 16, theme.text, true));
            row.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    askDelete(i.note + ", " + Daily.money(i.cents) + " silinsin mi?", new Runnable() {
                        public void run() { Spending.delete(SpendingActivity.this, i.id); }
                    });
                }
            });
        }
    }

    private TextView hint(String s) {
        TextView t = text(s, 14, dim(), false);
        t.setPadding(0, dp(16), 0, 0);
        return t;
    }

    private void bar(LinearLayout parent, String name, long cents, float part) {
        LinearLayout line = new LinearLayout(this);
        line.setPadding(0, dp(12), 0, dp(5));
        line.addView(text(name, 14, theme.text, false), new LinearLayout.LayoutParams(0, -2, 1));
        line.addView(text(Daily.money(cents), 14, theme.text, false));
        parent.addView(line);
        LinearLayout track = new LinearLayout(this);
        track.setBackground(round(0x22000000 | theme.text & 0xFFFFFF, 4));
        View fill = new View(this);
        fill.setBackground(round(theme.accent, 4));
        track.addView(fill, new LinearLayout.LayoutParams(0, -1, part));
        track.addView(new FrameLayout(this), new LinearLayout.LayoutParams(0, -1, 1 - part));
        parent.addView(track, new LinearLayout.LayoutParams(-1, dp(8)));
    }

    private void add(String said) {
        if (said.trim().isEmpty()) return;
        Daily.Spend s = Daily.spend(said);
        if (s == null) s = Daily.spend(said + " lira"); // "market 450"
        if (s == null) { toast("Tutarı da yaz. Örnek: markete 450 lira"); return; }
        Spending.add(this, s);
        back = 0;
        redraw();
    }
}
