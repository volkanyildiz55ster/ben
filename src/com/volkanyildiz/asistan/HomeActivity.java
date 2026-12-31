package com.volkanyildiz.asistan;

import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.*;

/** Akıllı ev ayarları: sunucu adresi, erişim anahtarı ve cihaz listesi. Anahtar yalnızca cihazda saklanır. */
public class HomeActivity extends Activity {
    private SharedPreferences prefs;
    private Theme theme;
    private LinearLayout box;
    private EditText address, token, devices;
    private TextView result;

    @Override protected void onCreate(Bundle state) {
        prefs = getSharedPreferences("ayarlar", MODE_PRIVATE);
        theme = Theme.get(prefs.getInt("theme", 0));
        setTheme(theme.light ? android.R.style.Theme_Material_Light_NoActionBar : android.R.style.Theme_Material_NoActionBar);
        super.onCreate(state);
        box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(32, 32, 32, 32);
        label("Home Assistant", 22, theme.accent);
        address = field("Adres (ör. http://192.168.1.20:8123 veya https://...)", "evAdres",
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        token = field("Uzun ömürlü erişim anahtarı", "evAnahtar", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        label("Cihazlar: her satıra \"Ad = entity_id\"\nÖr. Salon ışığı = light.salon", 14, theme.text);
        devices = field("Salon ışığı = light.salon\nPriz = switch.priz", "evCihazlar",
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        devices.setMinLines(5);
        Button test = new Button(this);
        test.setText("Kaydet ve bağlantıyı dene");
        test.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { test(); }
        });
        box.addView(test);
        result = label("", 15, theme.text);
        label("Kapı, kilit, alarm, garaj gibi cihazlarda işlemden önce onayınız istenir.", 13, Color.GRAY);
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(theme.background);
        scroll.addView(box);
        setContentView(scroll);
        Insets.apply(this, theme.background);
    }

    private TextView label(String s, int size, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setPadding(0, 16, 0, 8);
        box.addView(t);
        return t;
    }

    private EditText field(String hint, String key, int type) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setInputType(type);
        e.setText(prefs.getString(key, ""));
        e.setTextColor(theme.text);
        e.setHintTextColor(Color.GRAY);
        box.addView(e);
        return e;
    }

    private void save() {
        prefs.edit().putString("evAdres", address.getText().toString().trim())
                .putString("evAnahtar", token.getText().toString().trim())
                .putString("evCihazlar", devices.getText().toString().trim()).apply();
    }

    private void test() {
        save();
        final String base = HomeApi.base(address.getText().toString());
        final String key = token.getText().toString().trim();
        if (base == null) { result.setText("Adres geçersiz. İnternet adresleri https:// olmalı; http:// yalnızca ev ağında."); return; }
        if (key.isEmpty()) { result.setText("Erişim anahtarını girin."); return; }
        final int count = HomeApi.devices(devices.getText().toString()).size();
        result.setText("Deneniyor…");
        new Thread(new Runnable() {
            public void run() {
                String text = "Bağlantı başarılı. Tanınan cihaz sayısı: " + count;
                try { HomeApi.send(base, key, "/api/", null); }
                catch (java.io.IOException e) { text = "Bağlanılamadı: " + e.getMessage(); }
                catch (RuntimeException e) { text = "Bağlanılamadı."; }
                final String done = text;
                runOnUiThread(new Runnable() {
                    public void run() { if (!isDestroyed()) result.setText(done); }
                });
            }
        }).start();
    }

    @Override protected void onPause() {
        save();
        super.onPause();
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
