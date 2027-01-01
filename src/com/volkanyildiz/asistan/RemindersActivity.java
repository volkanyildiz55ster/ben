package com.volkanyildiz.asistan;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.*;
import java.util.List;

/** Kurulan hatırlatıcılar; dokunarak iptal edilir. */
public class RemindersActivity extends Activity {
    private Theme theme;
    private LinearLayout rows;

    @Override protected void onCreate(Bundle state) {
        theme = Theme.get(getSharedPreferences("ayarlar", MODE_PRIVATE).getInt("theme", 0));
        setTheme(Nexus.style(theme));
        super.onCreate(state);
        rows = new LinearLayout(this);
        rows.setOrientation(LinearLayout.VERTICAL);
        Nexus.init(this);
        rows.setPadding(Nexus.dp(14), Nexus.dp(10), Nexus.dp(14), Nexus.dp(20));
        ScrollView scroll = new ScrollView(this);
        scroll.addView(rows);
        setContentView(scroll);
        Insets.apply(this, theme);
    }

    @Override protected void onResume() {
        super.onResume();
        Reminders.scheduleAll(this);
        draw();
    }

    private TextView text(String s, int size, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setLineSpacing(0, 1.2f);
        t.setBackground(Nexus.card(theme, 16));
        t.setPadding(Nexus.dp(15), Nexus.dp(12), Nexus.dp(15), Nexus.dp(12));
        rows.addView(t, Nexus.at(-1, -2, 0, 0, 0, 0, 8));
        return t;
    }

    private void draw() {
        rows.removeAllViews();
        rows.addView(Nexus.header(this, "Hatırlatıcılar"));
        if (!Reminders.notifications(this)) warn("Bildirimler kapalı: hatırlatmalar görünmez. Açmak için dokunun.",
                new Intent("android.settings.APP_NOTIFICATION_SETTINGS").putExtra("android.provider.extra.APP_PACKAGE", getPackageName()));
        if (!Reminders.exact(this)) warn("Tam saat izni yok: hatırlatmalar gecikebilir. İzin vermek için dokunun.", exactSettings(this));
        List<Reminders.Item> items = Reminders.all(this);
        if (items.isEmpty()) text("Kurulu hatırlatıcı yok. Sohbete \"Yarın 9'da su içmeyi hatırlat\" yazarak kurabilirsiniz.", 15, Nexus.faint(theme));
        for (final Reminders.Item i : items) {
            TextView row = text(i.text + "\n" + ReminderParser.describe(i.when, i.days) + "\nİptal için dokunun", 16, theme.text);
            row.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    new AlertDialog.Builder(RemindersActivity.this).setMessage("\"" + i.text + "\" iptal edilsin mi?")
                            .setPositiveButton("İptal et", new DialogInterface.OnClickListener() {
                                public void onClick(DialogInterface d, int w) {
                                    Reminders.cancel(RemindersActivity.this, i.id);
                                    draw();
                                }
                            }).setNegativeButton("Vazgeç", null).show();
                }
            });
        }
    }

    static Intent exactSettings(Activity a) {
        return new Intent("android.settings.REQUEST_SCHEDULE_EXACT_ALARM", Uri.parse("package:" + a.getPackageName()));
    }

    private void warn(String s, final Intent open) {
        text(s, 15, theme.light ? 0xFF8A5200 : 0xFFFFC46B).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                try { startActivity(open); }
                catch (Exception e) { Toast.makeText(RemindersActivity.this, "Ayar açılamadı.", Toast.LENGTH_SHORT).show(); }
            }
        });
    }

    @Override protected void onPostCreate(Bundle saved) {
        super.onPostCreate(saved);
        FxTransitions.arrive(this, saved);
    }

    @Override public void finish() {
        super.finish();
        FxTransitions.back(this);
    }
}
