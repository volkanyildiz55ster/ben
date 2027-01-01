package com.volkanyildiz.asistan;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.List;

/** Rutinler: adı söylenince sırayla çalışan komutlar. Her satır bir komuttur. */
public class RoutinesActivity extends Screen {
    private List<Daily.Routine> list;
    private int editing = -1;

    @Override protected void onCreate(Bundle state) {
        list = Daily.routines(getSharedPreferences("ayarlar", MODE_PRIVATE).getString("rutinler", ""));
        build(state, "rutin", "Rutinler");
    }

    void fill() {
        TextView note = text("Rutinin adını söyle, adımlar sırayla çalışsın.", 14, dim(), false);
        box.addView(note);
        for (int i = 0; i < list.size(); i++) if (i == editing) edit(i); else show(i);
        buttons(box, button("Yeni rutin", editing < 0, new View.OnClickListener() {
            public void onClick(View v) {
                if (editing >= 0) { toast("Önce açık rutini kaydet."); return; }
                list.add(new Daily.Routine(""));
                editing = list.size() - 1;
                redraw();
            }
        }));
    }

    private void show(final int i) {
        final Daily.Routine r = list.get(i);
        LinearLayout card = card();
        card.addView(text("\"" + r.name + "\"", 18, theme.text, true));
        StringBuilder s = new StringBuilder();
        for (String step : r.steps) s.append(s.length() == 0 ? "" : "\n").append("•  ").append(step);
        TextView steps = text(s.toString(), 15, dim(), false);
        steps.setPadding(0, dp(6), 0, 0);
        card.addView(steps);
        buttons(card, button("Çalıştır", true, new View.OnClickListener() {
            public void onClick(View v) {
                setResult(RESULT_OK, new Intent().putExtra("rutin", r.name));
                finish();
            }
        }), button("Düzenle", false, new View.OnClickListener() {
            public void onClick(View v) {
                if (editing >= 0) { toast("Önce açık rutini kaydet."); return; }
                editing = i;
                redraw();
            }
        }));
    }

    private void edit(final int i) {
        final Daily.Routine r = list.get(i);
        LinearLayout card = card();
        card.addView(text("Ne deyince çalışsın?", 14, dim(), false));
        final EditText name = field("Örnek: film zamanı", r.name);
        name.setSingleLine(true);
        card.addView(name);
        card.addView(text("Komutlar, her satıra bir tane", 14, dim(), false));
        StringBuilder s = new StringBuilder();
        for (String step : r.steps) s.append(s.length() == 0 ? "" : "\n").append(step);
        final EditText steps = field("salon ışığı kapat\nsöyle İyi seyirler", s.toString());
        steps.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        steps.setMinLines(3);
        steps.setGravity(android.view.Gravity.TOP);
        card.addView(steps);
        card.addView(text("Asistana söyleyebildiğin her komut olur. \"söyle\" ile başlayan satırı sesli okur. Başka ekran açan komutu en sona yaz.", 13, dim(), false));
        buttons(card, button("Kaydet", true, new View.OnClickListener() {
            public void onClick(View v) {
                Daily.Routine made = new Daily.Routine(name.getText().toString().trim());
                for (String line : steps.getText().toString().split("\n")) if (!line.trim().isEmpty() && made.steps.size() < Daily.MAX_STEPS) made.steps.add(line.trim());
                if (made.name.isEmpty() || made.steps.isEmpty()) { toast("Ad ve en az bir komut yaz."); return; }
                Daily.Routine same = Daily.routine(made.name, list);
                if (same != null && same != r) { toast("Bu adda bir rutin zaten var."); return; }
                list.set(i, made);
                store();
            }
        }), button("Sil", false, new View.OnClickListener() {
            public void onClick(View v) {
                if (r.name.isEmpty()) { list.remove(i); editing = -1; redraw(); return; }
                askDelete(r.name + " rutini silinsin mi?", new Runnable() {
                    public void run() { list.remove(i); store(); }
                });
            }
        }));
    }

    private void store() {
        prefs.edit().putString("rutinler", Daily.routines(list)).apply();
        editing = -1;
        redraw();
    }
}
