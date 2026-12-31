package com.volkanyildiz.asistan;

import android.content.Intent;
import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Asistan modeli seçme ekranı: her modelin kartında özellikleri yazar. */
public class PersonaActivity extends Activity {
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        final SharedPreferences prefs = getSharedPreferences("ayarlar", MODE_PRIVATE);
        Theme theme = Theme.get(prefs.getInt("theme", 0));
        float d = getResources().getDisplayMetrics().density;
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding((int) (14 * d), (int) (14 * d), (int) (14 * d), (int) (14 * d));
        TextView title = new TextView(this);
        title.setText("Asistan modelleri");
        title.setTextSize(22);
        title.setTextColor(theme.accent);
        list.addView(title);
        int chosen = prefs.getInt("persona", 0);
        for (int i = 0; i < Persona.ALL.length; i++) {
            final int n = i;
            Persona m = Persona.ALL[i];
            int color = m.color == 0 ? theme.accent : m.color;
            StringBuilder features = new StringBuilder();
            for (String[] a : m.actions) features.append(features.length() == 0 ? "" : " · ").append(a[0]);
            TextView card = new TextView(this);
            card.setText(m.icon + "  " + m.name + (i == chosen ? "  ✓" : "") + "\n" + m.about + "\n" + features);
            card.setTextSize(15);
            card.setTextColor(theme.text);
            card.setTypeface(Typeface.DEFAULT, i == chosen ? Typeface.BOLD : Typeface.NORMAL);
            card.setPadding((int) (16 * d), (int) (14 * d), (int) (16 * d), (int) (14 * d));
            GradientDrawable shape = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                    new int[]{(color & 0x00FFFFFF) | 0x55000000, theme.card});
            shape.setCornerRadius(18 * d);
            shape.setStroke((int) ((i == chosen ? 3 : 1) * d), color);
            card.setBackground(shape);
            card.setClickable(true);
            card.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    prefs.edit().putInt("persona", n).apply();
                    if (PersonaArt.style(n) > 0) startActivity(new Intent(PersonaActivity.this, PersonaIntroActivity.class));
                    finish();
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.topMargin = (int) (10 * d);
            list.addView(card, lp);
            // Kartlar 3 boyutlu dönerek gelir
            if (state == null && prefs.getBoolean("fx", true)) {
                card.setRotationX(-70);
                card.setAlpha(0);
                card.animate().rotationX(0).alpha(1).setStartDelay(60 * i).setDuration(350);
            }
        }
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(theme.background);
        scroll.addView(list);
        setContentView(scroll);
        Insets.apply(this, theme.background);
    }

    @Override protected void onPostCreate(android.os.Bundle saved) {
        super.onPostCreate(saved);
        FxTransitions.arrive(this, saved);
    }

    @Override public void finish() {
        super.finish();
        FxTransitions.back(this);
    }
}
