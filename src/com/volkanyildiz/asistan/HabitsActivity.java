package com.volkanyildiz.asistan;

import android.app.TimePickerDialog;
import android.os.Bundle;
import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TimePicker;
import java.util.List;

/** İlaç ve alışkanlık takibi: bugünün işaretleri, kaç gündür aksamadığı, ekleme ve silme. */
public class HabitsActivity extends Screen {
    @Override protected void onCreate(Bundle state) { build(state, "takip", "İlaç ve alışkanlık takibi"); }

    @Override protected void onRestart() {
        super.onRestart();
        redraw();
    }

    void fill() {
        List<Habits.Item> items = Habits.all(this);
        for (final Habits.Item i : items) {
            LinearLayout card = card();
            card.setOrientation(LinearLayout.HORIZONTAL);
            card.setGravity(android.view.Gravity.CENTER_VERTICAL);
            CheckBox check = new CheckBox(this);
            check.setChecked(i.today());
            check.setContentDescription(i.name + " bugün yapıldı");
            check.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    FxTouch.tick(v);
                    Habits.mark(HabitsActivity.this, i.id, ((CheckBox) v).isChecked());
                    redraw();
                }
            });
            card.addView(check, new LinearLayout.LayoutParams(dp(48), dp(48)));
            LinearLayout names = column();
            names.addView(text(i.name, 17, theme.text, true));
            int streak = Daily.streak(i.done, i.days, System.currentTimeMillis());
            names.addView(text(ReminderParser.describe(ReminderParser.next(System.currentTimeMillis(), i.minute / 60, i.minute % 60, i.days), i.days)
                    + (streak > 0 ? "\n" + streak + " gündür aksatmadın" : ""), 14, dim(), false));
            card.addView(names, new LinearLayout.LayoutParams(0, -2, 1));
            card.addView(button("Sil", false, new View.OnClickListener() {
                public void onClick(View v) {
                    askDelete(i.name + " takibi ve geçmişi silinsin mi?", new Runnable() {
                        public void run() { Habits.delete(HabitsActivity.this, i.id); }
                    });
                }
            }));
        }
        LinearLayout add = card();
        add.addView(text(items.isEmpty() ? "İlk takibini ekle" : "Yeni takip", 17, theme.text, true));
        final EditText name = field("Örnek: tansiyon ilacı", "");
        name.setSingleLine(true);
        add.addView(name);
        buttons(add, button("Saat seç ve ekle", true, new View.OnClickListener() {
            public void onClick(View v) {
                final String what = name.getText().toString().trim();
                if (what.isEmpty()) { toast("Önce neyi takip edeceğini yaz."); return; }
                new TimePickerDialog(HabitsActivity.this, new TimePickerDialog.OnTimeSetListener() {
                    public void onTimeSet(TimePicker p, int hour, int minute) {
                        Habits.add(HabitsActivity.this, what, hour * 60 + minute, 127);
                        askNotifications();
                        redraw();
                    }
                }, 9, 0, true).show();
            }
        }));
        android.widget.TextView note = text("Her gün seçtiğin saatte bildirimle sorar, işaretlemezsen yarım saat sonra bir kez daha sorar. \"İlacımı aldım\" demen de yeterli."
                + (Reminders.exact(this) ? "" : " Tam saatinde gelmesi için Hatırlatıcılar ekranından tam saat iznini aç."), 14, dim(), false);
        note.setPadding(0, dp(16), 0, 0);
        box.addView(note);
    }
}
