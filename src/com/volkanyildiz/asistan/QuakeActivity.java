package com.volkanyildiz.asistan;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.os.Bundle;
import android.view.View;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;
import java.util.List;

/** Son depremler (AFAD) ve bildirim ayarı. */
public class QuakeActivity extends Screen {
    private static final int[] SIZES = {30, 35, 40, 45, 50}, RANGES = {100, 200, 400, 2000};
    List<Daily.Quake> list;
    String problem;

    @Override protected void onCreate(Bundle state) {
        build(state, "deprem", "Depremler");
        load();
    }

    private void load() {
        new Thread(new Runnable() {
            public void run() {
                List<Daily.Quake> got = null;
                String error = null;
                try { got = QuakeJob.fetch(prefs, 48, 2.5); }
                catch (Exception e) { error = "Liste alınamadı. İnternet bağlantısını kontrol et."; }
                final List<Daily.Quake> found = got;
                final String why = error;
                runOnUiThread(new Runnable() {
                    public void run() {
                        if (isDestroyed()) return;
                        list = found;
                        problem = why;
                        redraw();
                    }
                });
            }
        }).start();
    }

    void fill() {
        final boolean located = prefs.contains("lat");
        LinearLayout card = card();
        Switch on = new Switch(this);
        on.setText("Yeni depremi bildir");
        on.setTextSize(17);
        on.setTypeface(FxDraw.SANS_BOLD);
        on.setTextColor(theme.text);
        on.setMinHeight(dp(48));
        on.setChecked(prefs.getBoolean("deprem", false));
        on.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            public void onCheckedChanged(CompoundButton b, boolean yes) {
                prefs.edit().putBoolean("deprem", yes).putLong("depremSon", System.currentTimeMillis()).apply();
                if (yes) askNotifications();
                QuakeJob.schedule(QuakeActivity.this);
            }
        });
        card.addView(on);
        String range = RANGES[RANGES.length - 1] == QuakeJob.range(prefs) ? "Tüm Türkiye" : QuakeJob.range(prefs) + " km";
        TextView size = button("En az " + String.valueOf(QuakeJob.size(prefs)).replace('.', ','), false, new View.OnClickListener() {
            public void onClick(View v) {
                String[] names = new String[SIZES.length];
                for (int i = 0; i < names.length; i++) names[i] = SIZES[i] / 10 + "," + SIZES[i] % 10 + " ve üzeri";
                choose("En küçük büyüklük", names, SIZES, "depremBoy");
            }
        });
        TextView far = button(range, false, new View.OnClickListener() {
            public void onClick(View v) { choose("Ne kadar yakın?", new String[]{"100 km", "200 km", "400 km", "Tüm Türkiye"}, RANGES, "depremKm"); }
        });
        if (located) buttons(card, size, far); else buttons(card, size);
        TextView note = text("Bu bir erken uyarı değildir. Yaklaşık 15 dakikada bir kontrol eder, telefon uykudayken daha geç gelebilir."
                + (located ? " Yakınlık, Hava bölümünde son belirlenen yere göre hesaplanır." : " Yakınlığa göre süzmek için Hava bölümünü bir kez açıp konumunu belirle."), 13, dim(), false);
        note.setPadding(0, dp(12), 0, 0);
        card.addView(note);

        TextView head = text(problem != null ? problem : list == null ? "AFAD listesi alınıyor…" : list.isEmpty() ? "Son iki günde 2,5 ve üzeri deprem yok." : "Son iki gün, 2,5 ve üzeri", 14, dim(), false);
        head.setPadding(0, dp(18), 0, 0);
        box.addView(head);
        if (problem != null) buttons(box, button("Yeniden dene", true, new View.OnClickListener() {
            public void onClick(View v) { problem = null; redraw(); load(); }
        }));
        if (list == null) return;
        long now = System.currentTimeMillis();
        int shown = 0;
        for (final Daily.Quake q : list) {
            if (shown++ == 60) break;
            LinearLayout row = card();
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(android.view.Gravity.CENTER_VERTICAL);
            TextView big = text(String.format(new java.util.Locale("tr", "TR"), "%.1f", q.size), 24,
                    q.size >= 5 ? 0xFFFF5A5A : q.size >= 4 ? 0xFFFFB03A : theme.text, true);
            row.addView(big, new LinearLayout.LayoutParams(dp(60), -2));
            LinearLayout names = column();
            names.addView(text(q.place, 16, theme.text, false));
            String line = Daily.describe(q, now);
            names.addView(text(line.substring(line.lastIndexOf(", ") + 2) + (q.km >= 0 ? ", " + q.km + " km uzakta" : "") + ", derinlik " + Math.round(q.depth) + " km", 13, dim(), false));
            row.addView(names, new LinearLayout.LayoutParams(0, -2, 1));
            row.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    try { startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("https://www.google.com/maps/search/?api=1&query=" + q.lat + "," + q.lon))); }
                    catch (RuntimeException e) { toast("Haritayı açacak uygulama yok."); }
                }
            });
        }
    }

    private void choose(String title, String[] names, final int[] values, final String key) {
        new AlertDialog.Builder(this).setTitle(title).setItems(names, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int i) {
                prefs.edit().putInt(key, values[i]).apply();
                redraw();
            }
        }).show();
    }
}
