package com.volkanyildiz.asistan;

import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.*;
import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Locale;

public class WeatherActivity extends Activity implements TextToSpeech.OnInitListener {
    private SharedPreferences prefs;
    private Theme theme;
    private Locator locator;
    private TextToSpeech tts;
    private boolean ttsReady, spoken, fx;
    private LinearLayout content;
    private TextView status;
    private final Button[] tabs = new Button[4];
    private Weather data;
    private int tab, request;

    @Override protected void onCreate(Bundle state) {
        prefs = getSharedPreferences("ayarlar", MODE_PRIVATE);
        theme = Theme.get(prefs.getInt("theme", 0));
        setTheme(theme.light ? android.R.style.Theme_Material_Light_NoActionBar : android.R.style.Theme_Material_NoActionBar);
        super.onCreate(state);
        fx = prefs.getBoolean("fx", true);
        locator = new Locator(this);
        tab = state != null ? state.getInt("tab") : getIntent().getIntExtra("tab", 0);
        spoken = state != null;

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(theme.background);
        root.setFitsSystemWindows(true);
        int p = dp(12);
        root.setPadding(p, p, p, p);

        LinearLayout top = new LinearLayout(this);
        final EditText city = new EditText(this);
        city.setHint("Şehir ara");
        city.setSingleLine(true);
        city.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        city.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            public boolean onEditorAction(TextView v, int id, KeyEvent e) {
                if (e != null && e.getAction() != KeyEvent.ACTION_DOWN) return true;
                String s = city.getText().toString().trim();
                if (!s.isEmpty()) { spoken = false; search(s); }
                return true;
            }
        });
        top.addView(city, new LinearLayout.LayoutParams(0, -2, 1));
        Button here = new Button(this);
        here.setText("📍 Konumum");
        here.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                spoken = false;
                if (locator.allowed()) locate(); else locator.ask();
            }
        });
        top.addView(here);
        root.addView(top);

        LinearLayout bar = new LinearLayout(this);
        String[] names = {"Şimdi", "Saatlik", "Günlük", "Detay"};
        for (int i = 0; i < 4; i++) {
            final int n = i;
            tabs[i] = new Button(this);
            tabs[i].setText(names[i]);
            tabs[i].setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { tab = n; render(); }
            });
            bar.addView(tabs[i], new LinearLayout.LayoutParams(0, -2, 1));
        }
        root.addView(bar);

        status = label("Yükleniyor…", 14, theme.text);
        root.addView(status);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        ScrollView scroll = new ScrollView(this);
        scroll.addView(content);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        TextView credit = label("Hava verisi: Open-Meteo.com (CC BY 4.0)", 11, theme.text);
        credit.setAlpha(.6f);
        root.addView(credit);
        setContentView(root);
        Insets.apply(this, theme.background);

        tts = new TextToSpeech(this, this);
        String wanted = getIntent().getStringExtra("city");
        if (state != null && prefs.contains("lat")) saved();
        else if (wanted != null && !wanted.isEmpty()) search(wanted);
        else if (locator.allowed()) locate();
        else if (prefs.contains("lat")) saved();
        else locator.ask();
    }

    public void onInit(int result) {
        if (result != TextToSpeech.SUCCESS) return;
        ttsReady = Voices.apply(tts, prefs);
        speak();
    }

    private void speak() {
        if (spoken || !ttsReady || data == null || !prefs.getBoolean("voice", true)) return;
        spoken = true;
        tts.speak(data.summary(tab), TextToSpeech.QUEUE_FLUSH, null, "weather");
    }

    private void saved() {
        load(prefs.getString("lat", "0"), prefs.getString("lon", "0"), prefs.getString("place", "Kayıtlı yer"));
    }

    private void load(final String lat, final String lon, final String place) {
        final int id = ++request;
        status.setText("Hava durumu alınıyor…");
        new Thread(new Runnable() {
            public void run() {
                Weather w = null;
                try { w = Weather.fetch(Double.parseDouble(lat), Double.parseDouble(lon), place); }
                catch (Exception e) { /* aşağıda bildirilir */ }
                done(id, w, lat, lon, "Hava durumu alınamadı. İnterneti kontrol edin.");
            }
        }).start();
    }

    private void search(final String name) {
        locator.cancel();
        final int id = ++request;
        status.setText(name + " aranıyor…");
        new Thread(new Runnable() {
            public void run() {
                Weather w = null;
                String lat = null, lon = null, problem = "Hava durumu alınamadı. İnterneti kontrol edin.";
                try {
                    String[] found = Weather.find(name);
                    if (found == null) problem = "\"" + name + "\" adında bir yer bulunamadı.";
                    else {
                        lat = found[1];
                        lon = found[2];
                        w = Weather.fetch(Double.parseDouble(lat), Double.parseDouble(lon), found[0]);
                    }
                } catch (Exception e) { /* aşağıda bildirilir */ }
                done(id, w, lat, lon, problem);
            }
        }).start();
    }

    private void done(final int id, final Weather w, final String lat, final String lon, final String problem) {
        runOnUiThread(new Runnable() {
            public void run() {
                if (isDestroyed() || id != request) return;
                if (w == null) { status.setText(problem); return; }
                data = w;
                WidgetProvider.store(WeatherActivity.this, w);
                prefs.edit().putString("lat", lat).putString("lon", lon).putString("place", w.place).apply();
                render();
                speak();
            }
        });
    }

    private void locate() {
        status.setText("Konum aranıyor…");
        ++request;
        locator.get(new Locator.Callback() {
            public void found(final Location l, boolean old) {
                final int id = ++request;
                new Thread(new Runnable() {
                    public void run() {
                        String place = "Konumunuz";
                        try {
                            List<Address> a = new Geocoder(WeatherActivity.this, Voices.TR).getFromLocation(l.getLatitude(), l.getLongitude(), 1);
                            if (a != null && !a.isEmpty()) {
                                String n = a.get(0).getSubAdminArea() != null ? a.get(0).getSubAdminArea() : a.get(0).getAdminArea();
                                if (n != null) place = n;
                            }
                        } catch (Exception e) { /* yer adı olmadan devam */ }
                        final String name = place;
                        runOnUiThread(new Runnable() {
                            public void run() {
                                if (!isDestroyed() && id == request)
                                    load(String.valueOf(l.getLatitude()), String.valueOf(l.getLongitude()), name);
                            }
                        });
                    }
                }).start();
            }
            public void failed(String reason) {
                if (prefs.contains("lat")) saved();
                else status.setText(reason);
            }
        });
    }

    @Override public void onRequestPermissionsResult(int code, String[] permissions, int[] results) {
        if (code != Locator.PERMISSION || results.length == 0) return;
        if (locator.allowed()) locate();
        else if (prefs.contains("lat")) saved();
        else status.setText("Konum izni yok. Yukarıdan şehir arayın.");
    }

    private void render() {
        for (int i = 0; i < 4; i++) tabs[i].setTextColor(i == tab ? theme.accent : theme.text);
        content.removeAllViews();
        if (data == null) return;
        status.setText(data.place);
        if (tab == 0) {
            content.addView(new WeatherArt(this, data.code, data.day, true, fx), new LinearLayout.LayoutParams(-1, dp(230)));
            TextView t = label(Math.round(data.temp) + "°", 72, theme.accent);
            t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
            content.addView(t);
            content.addView(label(Weather.describe(data.code) + " · hissedilen " + Math.round(data.feels) + "°", 18, theme.text));
            content.addView(label(data.advice(), 15, theme.accent));
        } else if (tab == 1) {
            for (int i = 0; i < data.hTime.length; i++) {
                int hour = 12;
                try { hour = Integer.parseInt(data.hTime[i].substring(0, 2)); } catch (RuntimeException e) { /* gündüz say */ }
                row(data.hCode[i], hour >= 7 && hour < 19, data.hTime[i], Math.round(data.hTemp[i]) + "°", "💧%" + data.hRain[i]);
            }
        } else if (tab == 2) {
            for (int i = 0; i < data.dDate.length; i++) {
                String day = data.dDate[i];
                try { day = new SimpleDateFormat("EEEE", Voices.TR).format(new SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(day)); }
                catch (java.text.ParseException e) { /* tarih olduğu gibi yazılır */ }
                row(data.dCode[i], true, i == 0 ? "Bugün" : day,
                        Math.round(data.dMax[i]) + "° / " + Math.round(data.dMin[i]) + "°", "💧%" + data.dRain[i]);
            }
        } else {
            for (int i = 0; i < 4; i += 2) {
                LinearLayout line = new LinearLayout(this);
                for (int j = i; j < i + 2; j++) {
                    GaugeView g = new GaugeView(this, j, data, theme);
                    g.setBackground(card());
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(180), 1);
                    lp.setMargins(dp(4), dp(4), dp(4), dp(4));
                    line.addView(g, lp);
                }
                content.addView(line);
            }
        }
        content.setAlpha(0);
        content.animate().alpha(1).setDuration(350);
    }

    private GradientDrawable card() {
        GradientDrawable d = new GradientDrawable();
        d.setColor(theme.card);
        d.setCornerRadius(dp(16));
        return d;
    }

    private void row(int code, boolean day, String when, String temp, String rain) {
        LinearLayout line = new LinearLayout(this);
        line.setGravity(Gravity.CENTER_VERTICAL);
        line.setBackground(card());
        line.setPadding(dp(12), dp(6), dp(12), dp(6));
        TextView a = label(when, 16, theme.text);
        a.setGravity(Gravity.LEFT);
        line.addView(a, new LinearLayout.LayoutParams(0, -2, 1));
        line.addView(new WeatherArt(this, code, day, false, false), new LinearLayout.LayoutParams(dp(48), dp(48)));
        line.addView(label(temp, 16, theme.accent), new LinearLayout.LayoutParams(dp(92), -2));
        line.addView(label(rain, 13, theme.text), new LinearLayout.LayoutParams(dp(64), -2));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, dp(4), 0, 0);
        content.addView(line, lp);
    }

    private TextView label(String s, int size, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setGravity(Gravity.CENTER_HORIZONTAL);
        return t;
    }

    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }

    @Override protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putInt("tab", tab);
    }

    @Override protected void onDestroy() {
        locator.cancel();
        if (tts != null) tts.shutdown();
        super.onDestroy();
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
