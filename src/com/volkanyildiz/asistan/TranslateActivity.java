package com.volkanyildiz.asistan;

import android.Manifest;
import android.app.Activity;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.speech.SpeechRecognizer;
import android.speech.tts.TextToSpeech;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import java.util.ArrayList;
import java.util.Locale;

/** İki yönlü çeviri: solda Türkçe, sağda seçilen dil. Hangi taraf konuşacaksa onun düğmesine basılır. */
public class TranslateActivity extends Activity implements TextToSpeech.OnInitListener {
    private static final int MIC = 1;
    private final Mic mic = new Mic();
    private SharedPreferences prefs;
    private Theme theme;
    private TextToSpeech tts;
    private boolean ttsReady, busy, shown;
    private int language, side; // side: 0 Türkçe konuşuluyor, 1 yabancı dil
    private final TextView[] names = new TextView[2], texts = new TextView[2];
    private final Button[] buttons = new Button[2];
    private TextView status;

    @Override protected void onCreate(Bundle state) {
        prefs = getSharedPreferences("ayarlar", MODE_PRIVATE);
        theme = Theme.get(prefs.getInt("theme", 0));
        setTheme(Nexus.style(theme));
        super.onCreate(state);
        getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        language = Translation.index(getIntent().getStringExtra("dil") == null ? "" : getIntent().getStringExtra("dil"));
        if (language < 0) language = Math.max(0, Math.min(Translation.NAMES.length - 1, prefs.getInt("ceviriDil", 0)));

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(14), dp(10), dp(14), dp(12));
        root.addView(Nexus.header(this, "Çeviri"));
        Spinner pick = new Spinner(this);
        ArrayAdapter<String> list = new ArrayAdapter<String>(this, android.R.layout.simple_spinner_item, Translation.NAMES);
        list.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        pick.setAdapter(list);
        pick.setSelection(language);
        pick.setContentDescription("Çevrilecek dil");
        pick.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            public void onItemSelected(AdapterView<?> parent, View v, int position, long id) {
                if (position != language) { stop(); texts[1].setText(""); }
                language = position;
                prefs.edit().putInt("ceviriDil", position).apply();
                label();
            }
            public void onNothingSelected(AdapterView<?> parent) { }
        });
        root.addView(pick);
        status = new TextView(this);
        status.setTextSize(15);
        status.setGravity(Gravity.CENTER);
        status.setPadding(0, dp(8), 0, dp(8));
        root.addView(status);
        LinearLayout columns = new LinearLayout(this);
        for (int i = 0; i < 2; i++) {
            final int n = i;
            LinearLayout column = new LinearLayout(this);
            column.setOrientation(LinearLayout.VERTICAL);
            column.setBackground(Nexus.card(theme, 20));
            column.setPadding(dp(12), dp(12), dp(12), dp(12));
            names[i] = new TextView(this);
            names[i].setTextSize(16);
            names[i].setTypeface(Nexus.font(this, 1));
            names[i].setTextColor(theme.accent);
            names[i].setGravity(Gravity.CENTER);
            column.addView(names[i]);
            texts[i] = new TextView(this);
            texts[i].setTextSize(24);
            texts[i].setTextColor(theme.text);
            texts[i].setTextIsSelectable(true);
            ScrollView scroll = new ScrollView(this);
            scroll.addView(texts[i]);
            column.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
            buttons[i] = new Button(this);
            buttons[i].setMinHeight(dp(64));
            buttons[i].setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    if (mic.listening()) { boolean same = side == n; stop(); if (same) return; }
                    side = n;
                    listen();
                }
            });
            column.addView(buttons[i]);
            columns.addView(column, Nexus.at(0, -1, 1, i == 0 ? 0 : 10, 0, 0, 0));
        }
        root.addView(columns, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(root);
        Insets.apply(this, theme);
        label();
        idle("Konuşacak tarafın düğmesine basın.");
        tts = new TextToSpeech(this, this);
    }

    @Override public void onInit(int status) { ttsReady = status == TextToSpeech.SUCCESS; }

    private void label() {
        names[0].setText("Türkçe");
        names[1].setText(Translation.NAMES[language]);
        if (!mic.listening()) {
            buttons[0].setText("Konuş");
            buttons[1].setText("Konuş");
        }
    }

    private void idle(String message) {
        status.setTextColor(theme.text);
        status.setText(message);
        label();
    }

    private void listen() {
        if (busy) return;
        if (prefs.getString("key", "").isEmpty()) { idle("Çeviri için Ayarlar'dan API anahtarınızı girin."); return; }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) { idle("Bu telefonda ses tanıma yok."); return; }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, MIC);
            return;
        }
        if (tts != null) tts.stop();
        final int from = side;
        try {
            mic.start(this, from == 0 ? "tr-TR" : Translation.TAGS[language], new Mic.Callback() {
                public void level(float level) { }
                public void partial(String text) { texts[from].setText(text); }
                public void failed(String reason) { idle(reason); }
                public void done(String text) {
                    texts[from].setText(text);
                    translate(text, from);
                }
            });
        } catch (RuntimeException e) {
            mic.cancel();
            idle("Ses tanıma başlatılamadı.");
            return;
        }
        status.setTextColor(theme.light ? 0xFF00695C : 0xFF35DEFF);
        status.setText("Dinliyorum: " + (from == 0 ? "Türkçe" : Translation.NAMES[language]));
        buttons[from].setText("Durdur");
    }

    private void stop() {
        mic.cancel();
        if (tts != null) tts.stop();
        idle("Durduruldu.");
    }

    private void translate(final String text, final int from) {
        final int to = 1 - from;
        final String key = prefs.getString("key", "");
        final String model = prefs.getString("model", Gemini.DEFAULT_MODEL);
        final String foreign = Translation.NAMES[language];
        final String tag = Translation.TAGS[language];
        busy = true;
        texts[to].setText("…");
        idle("Çevriliyor…");
        new Thread(new Runnable() {
            public void run() {
                String result = null, error = null;
                try {
                    Gemini.role = "";
                    Gemini.chatty = false;
                    Gemini.spoken = false;
                    Gemini.rich = false;
                    ArrayList<String[]> turns = new ArrayList<String[]>();
                    turns.add(new String[]{"user", Translation.prompt(text, from == 0 ? "Türkçe" : foreign, from == 0 ? foreign : "Türkçe")});
                    result = Gemini.ask(Gemini.BASE, key, model, turns, null).trim();
                } catch (Gemini.ApiException e) { error = e.getMessage(); }
                catch (Exception e) { error = Gemini.explain(e, key); }
                final String done = result, problem = error;
                runOnUiThread(new Runnable() {
                    public void run() {
                        if (isDestroyed()) return;
                        busy = false;
                        if (done == null) { texts[to].setText(""); idle(problem); return; }
                        texts[to].setText(done);
                        idle("Konuşacak tarafın düğmesine basın.");
                        if (prefs.getBoolean("gecmis", true))
                            Db.get(TranslateActivity.this).addChat("Çeviri (" + (from == 0 ? "Türkçe → " + foreign : foreign + " → Türkçe") + "): " + text + "\n" + done, 0);
                        say(done, to == 0 ? "tr-TR" : tag);
                    }
                });
            }
        }).start();
    }

    private void say(String text, String tag) {
        if (!ttsReady || !shown) return;
        if (tts.setLanguage(Locale.forLanguageTag(tag)) < TextToSpeech.LANG_AVAILABLE) {
            Toast.makeText(this, "Bu dilin okuma sesi telefonda yüklü değil.", Toast.LENGTH_LONG).show();
            return;
        }
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "ceviri");
    }

    @Override public void onRequestPermissionsResult(int request, String[] permissions, int[] results) {
        if (request != MIC || results.length == 0) return;
        if (results[0] == PackageManager.PERMISSION_GRANTED) listen();
        else idle("Mikrofon izni verilmedi.");
    }

    @Override protected void onResume() {
        super.onResume();
        WakeService.hold("ceviri", true);
        shown = true;
    }

    /** Ekrandan çıkınca mikrofon ve ses hemen kapanır. */
    @Override protected void onPause() {
        shown = false;
        if (mic.listening()) stop();
        else if (tts != null) tts.stop();
        WakeService.hold("ceviri", false);
        super.onPause();
    }

    @Override protected void onDestroy() {
        mic.cancel();
        if (tts != null) tts.shutdown();
        super.onDestroy();
    }

    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }

    @Override protected void onPostCreate(Bundle saved) {
        super.onPostCreate(saved);
        FxTransitions.arrive(this, saved);
    }

    @Override public void finish() {
        super.finish();
        FxTransitions.back(this);
    }
}
