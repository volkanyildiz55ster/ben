package com.volkanyildiz.asistan;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.speech.SpeechRecognizer;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.*;
import java.util.ArrayList;
import java.util.List;

/** Ark başlatıcı ekranı: çekirdek, uygulama halkası, arama ve asistana bağlanan komut kutusu. */
public class LauncherActivity extends Activity {
    private static final int MIC = 1;

    private SharedPreferences prefs;
    private ArkCoreView core;
    private AppRingView ring;
    private AllAppsView all;
    private EditText input;
    private TextView wakeBar;
    private final Mic mic = new Mic();
    private final List<AppRepo.App> apps = new ArrayList<AppRepo.App>();
    private boolean resumed;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("ayarlar", MODE_PRIVATE);
        SwipeLayout page = new SwipeLayout(this);
        page.setPadding(dp(8), dp(8), dp(8), dp(8));
        page.listener = new SwipeLayout.Listener() {
            public void swiped(boolean left) {
                if (left) assistant();
                else drawer(true, false);
            }
        };
        // mikrofon arka planda açıkken ana ekranda da görünür; dokununca kapanır
        wakeBar = text("", 13, Color.WHITE);
        wakeBar.setPadding(dp(8), dp(7), dp(8), dp(7));
        wakeBar.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                prefs.edit().putBoolean("nebula", false).apply();
                WakeService.stop(LauncherActivity.this);
                wakeBar.setVisibility(View.GONE);
            }
        });
        page.addView(wakeBar);
        page.addView(text("Kurucu: Volkan Yıldız", 12, 0xFF8FA6D0));
        page.addView(text("NEBULA X", 20, 0xFF2CF5E0));
        FrameLayout stage = new FrameLayout(this);
        stage.setClipChildren(false);
        core = new ArkCoreView(this);
        core.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { listen(); }
        });
        stage.addView(core);
        ring = new AppRingView(this);
        ring.listener = new AppRingView.Listener() {
            public void open(AppRepo.App app) { launch(app); }
            public void choose() { LauncherActivity.this.choose(); }
            public void changed(List<AppRepo.App> order) { store(order); }
        };
        stage.addView(ring);
        page.addView(stage, new LinearLayout.LayoutParams(-1, 0, 1));
        LinearLayout buttons = new LinearLayout(this);
        buttons.addView(button("Halkayı seç", new View.OnClickListener() {
            public void onClick(View v) { choose(); }
        }), new LinearLayout.LayoutParams(0, -2, 1));
        buttons.addView(button("Ara", new View.OnClickListener() {
            public void onClick(View v) { drawer(true, true); }
        }), new LinearLayout.LayoutParams(0, -2, 1));
        buttons.addView(button("Asistan", new View.OnClickListener() {
            public void onClick(View v) { assistant(); }
        }), new LinearLayout.LayoutParams(0, -2, 1));
        page.addView(buttons);
        LinearLayout row = new LinearLayout(this);
        input = new EditText(this);
        input.setHint("Komutunuzu girin…");
        input.setSingleLine(true);
        input.setTextColor(Color.WHITE);
        input.setHintTextColor(0xFF8FA6D0);
        input.setImeOptions(EditorInfo.IME_ACTION_SEND);
        input.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            public boolean onEditorAction(TextView v, int id, KeyEvent e) {
                if (e != null && e.getAction() != KeyEvent.ACTION_DOWN) return true;
                String s = input.getText().toString().trim();
                if (!s.isEmpty()) {
                    input.setText("");
                    send(s, false);
                }
                return true;
            }
        });
        row.addView(input, new LinearLayout.LayoutParams(0, -2, 1));
        MicButton button = new MicButton(this);
        button.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { listen(); }
        });
        row.addView(button, new LinearLayout.LayoutParams(dp(64), dp(56)));
        page.addView(row);
        page.addView(text("●  ○  ○", 12, 0xFF8FA6D0));
        page.addView(text("sağa: uygulamalar · sola: asistan", 11, 0xFF62739A));

        FrameLayout root = new FrameLayout(this);
        root.addView(page);
        all = new AllAppsView(this);
        all.setVisibility(View.GONE);
        all.listener = new AllAppsView.Listener() {
            public void open(AppRepo.App app) { drawer(false, false); launch(app); }
            public void command(String name) { drawer(false, false); LauncherActivity.this.command(name); }
            public void close() { drawer(false, false); }
        };
        root.addView(all);
        setContentView(root);
        Insets.apply(this, 0xFF01020A);
        Morning.schedule(this);
        if (state == null) Updater.check(this, Updater.address(prefs), false);
    }

    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    private TextView text(String s, int size, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setGravity(Gravity.CENTER);
        return t;
    }

    private Button button(String s, View.OnClickListener l) {
        Button b = new Button(this);
        b.setText(s);
        b.setOnClickListener(l);
        return b;
    }

    @Override protected void onResume() {
        super.onResume();
        resumed = true;
        Access.read(this, prefs);
        core.run(!Access.still);
        Reminders.scheduleAll(this);
        WakeService.listener(new WakeService.Listener() {
            public void heard(String command) {
                if (!resumed || !hasWindowFocus()) return;
                if (command.isEmpty()) listen();
                else send(command, true);
            }
            public void changed() { updateWakeBar(); }
        });
        WakeService.hold("ark", false);
        if (prefs.getBoolean("nebula", false)) WakeService.start(this);
        else WakeService.stop(this);
        updateWakeBar();
        String woke = WakeService.take();
        if (woke != null) {
            if (woke.isEmpty()) listen();
            else send(woke, true);
        }
        refresh();
    }

    @Override protected void onPause() {
        resumed = false;
        core.run(false);
        ring.cancel();
        stopMic();
        WakeService.listener(null);
        super.onPause();
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        drawer(false, false); // ana ekran tuşu listeyi kapatır
    }

    @Override public void onBackPressed() {
        if (all.getVisibility() == View.VISIBLE) drawer(false, false);
        else if (!LauncherSetup.isDefault(this)) super.onBackPressed();
    }

    private void updateWakeBar() {
        int state = WakeService.state();
        boolean on = state == WakeService.LISTENING;
        wakeBar.setText(on ? "● HEY NEBULA DİNLİYOR · kapatmak için dokunun" : "HEY NEBULA BEKLEMEDE · kapatmak için dokunun");
        wakeBar.setBackgroundColor(on ? 0xFFB3203A : 0xFF4A4F6A);
        wakeBar.setVisibility(state == WakeService.OFF ? View.GONE : View.VISIBLE);
    }

    private void refresh() {
        new Thread(new Runnable() {
            public void run() {
                final List<AppRepo.App> found = AppRepo.load(LauncherActivity.this);
                runOnUiThread(new Runnable() {
                    public void run() {
                        if (isDestroyed() || found.isEmpty()) return;
                        boolean same = found.size() == apps.size();
                        for (int i = 0; same && i < found.size(); i++)
                            same = found.get(i).key.equals(apps.get(i).key) && found.get(i).icon == apps.get(i).icon;
                        if (same) return;
                        apps.clear();
                        apps.addAll(found);
                        all.set(apps);
                        fill();
                    }
                });
            }
        }).start();
    }

    private AppRepo.App find(String key) {
        for (AppRepo.App a : apps) if (a.key.equals(key)) return a;
        return null;
    }

    /** İlk açılışta telefon, mesaj, kamera, tarayıcı gibi temel uygulamalarla doldurulur. */
    private List<String> defaults() {
        List<String> out = new ArrayList<String>();
        Intent[] common = {new Intent(Intent.ACTION_DIAL), new Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")),
                new Intent(MediaStore.ACTION_IMAGE_CAPTURE), new Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com")),
                new Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0")), new Intent("android.settings.SETTINGS")};
        for (Intent i : common) {
            android.content.pm.ResolveInfo r = getPackageManager().resolveActivity(i, PackageManager.MATCH_DEFAULT_ONLY);
            if (r == null || r.activityInfo == null) continue;
            for (AppRepo.App a : apps)
                if (a.component.getPackageName().equals(r.activityInfo.packageName) && !out.contains(a.key)) {
                    out.add(a.key);
                    break;
                }
        }
        for (AppRepo.App a : apps) if (out.size() < RingStore.DEFAULT && !out.contains(a.key)) out.add(a.key);
        return out;
    }

    private void fill() {
        String stored = prefs.getString("halka", null);
        List<String> keys = stored == null ? defaults() : RingStore.parse(stored);
        if (stored == null) prefs.edit().putString("halka", RingStore.join(keys)).apply();
        List<AppRepo.App> list = new ArrayList<AppRepo.App>();
        for (String k : keys) {
            AppRepo.App a = find(k);
            if (a != null) list.add(a);
        }
        ring.set(list);
    }

    private void store(List<AppRepo.App> order) {
        List<String> keys = new ArrayList<String>();
        for (AppRepo.App a : order) keys.add(a.key);
        prefs.edit().putString("halka", RingStore.join(keys)).apply();
    }

    private void choose() {
        if (apps.isEmpty()) return;
        final List<String> old = RingStore.parse(prefs.getString("halka", ""));
        String[] names = new String[apps.size()];
        final boolean[] on = new boolean[apps.size()];
        for (int i = 0; i < names.length; i++) {
            names[i] = apps.get(i).label;
            on[i] = old.contains(apps.get(i).key);
        }
        new AlertDialog.Builder(this).setTitle("Halkadaki uygulamalar (en fazla " + RingStore.MAX + ")")
                .setMultiChoiceItems(names, on, new DialogInterface.OnMultiChoiceClickListener() {
                    public void onClick(DialogInterface d, int which, boolean checked) { on[which] = checked; }
                })
                .setPositiveButton("Kaydet", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        List<String> chosen = new ArrayList<String>();
                        for (int i = 0; i < on.length; i++) if (on[i]) chosen.add(apps.get(i).key);
                        if (chosen.size() > RingStore.MAX)
                            Toast.makeText(LauncherActivity.this, "İlk " + RingStore.MAX + " uygulama alındı.", Toast.LENGTH_LONG).show();
                        prefs.edit().putString("halka", RingStore.join(RingStore.merge(old, chosen))).apply();
                        fill();
                    }
                }).setNegativeButton("Vazgeç", null).show();
    }

    private void launch(AppRepo.App app) {
        if (!AppRepo.open(this, app)) Toast.makeText(this, app.label + " açılamadı.", Toast.LENGTH_SHORT).show();
    }

    private void drawer(boolean open, boolean keyboard) {
        if (open) {
            all.setVisibility(View.VISIBLE);
            all.shown(keyboard);
        } else {
            all.hidden();
            all.setVisibility(View.GONE);
        }
    }

    private void assistant() {
        stopMic();
        startActivity(new Intent(this, MainActivity.class));
        FxTransitions.back(this);
    }

    private void send(String command, boolean voice) {
        Bridge.command = command;
        Bridge.voice = voice;
        assistant();
    }

    private void command(String name) {
        if (name.equals("Günlük özet")) send("günlük özet", false);
        else if (name.equals("Haberler")) send("haberler", false);
        else if (name.equals("Döviz")) send("döviz", false);
        else if (name.equals("Hatırlatıcılar")) startActivity(new Intent(this, RemindersActivity.class));
        else if (name.equals("Ayarlar")) startActivity(new Intent(this, SettingsActivity.class));
        else {
            Bridge.tile = name.equals("Hava durumu") ? TileView.WEATHER : name.equals("Kamera") ? TileView.CAMERA
                    : name.equals("Modeller") ? TileView.MODELS : name.equals("Sohbet") ? TileView.TALK : TileView.NOTES;
            assistant();
        }
    }

    private void listen() {
        if (mic.listening()) { stopMic(); return; }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, MIC);
            return;
        }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) { assistant(); return; }
        WakeService.hold("ark", true);
        input.setHint("Dinliyorum…");
        try {
            mic.start(this, prefs.getBoolean("english", false) ? "en-US" : "tr-TR", new Mic.Callback() {
                public void level(float level) { core.level(level); }
                public void partial(String text) { input.setHint(text); }
                public void done(String text) {
                    stopMic();
                    send(text, true);
                }
                public void failed(String reason) {
                    stopMic();
                    Toast.makeText(LauncherActivity.this, reason, Toast.LENGTH_SHORT).show();
                }
            });
        } catch (RuntimeException e) { stopMic(); }
    }

    private void stopMic() {
        mic.cancel();
        WakeService.hold("ark", false);
        core.level(0);
        input.setHint("Komutunuzu girin…");
    }

    @Override public void onRequestPermissionsResult(int code, String[] names, int[] results) {
        if (code == MIC && results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED) listen();
    }
}
