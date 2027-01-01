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
    private TextView wakeBar, founder, title, dots;
    private DayStripView days;
    private InfoPanelView info;
    private ArkBackground background;
    private SwipeLayout page;
    private LinearLayout column, buttons, row;
    private FrameLayout stage;
    private int themeShown = -1;
    private long weatherAsked;
    private ArkEffects effects;
    private Tilt tilt;
    private FxSound sound;
    private android.animation.ValueAnimator intro;
    private View skip;
    private boolean introPending, launching;
    private int ticks;
    private final android.os.Handler handler = new android.os.Handler();
    private final Mic mic = new Mic();
    private final List<AppRepo.App> apps = new ArrayList<AppRepo.App>();
    private boolean resumed;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("ayarlar", MODE_PRIVATE);
        page = new SwipeLayout(this);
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
        founder = text("Kurucu: Volkan Yıldız", 12, 0xFF8FA6D0);
        title = text("YILDIZ ASİSTAN", 18, 0xFF2CF5E0);
        title.setLetterSpacing(.3f);
        days = new DayStripView(this);
        info = new InfoPanelView(this);
        info.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (info.onWeather()) startActivity(new Intent(LauncherActivity.this, WeatherActivity.class));
            }
        });
        stage = new FrameLayout(this);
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
        effects = new ArkEffects(this);
        stage.addView(effects);
        buttons = new LinearLayout(this);
        buttons.addView(button("Halkayı seç", new View.OnClickListener() {
            public void onClick(View v) { choose(); }
        }), new LinearLayout.LayoutParams(0, -2, 1));
        buttons.addView(button("Ara", new View.OnClickListener() {
            public void onClick(View v) { drawer(true, true); }
        }), new LinearLayout.LayoutParams(0, -2, 1));
        buttons.addView(button("Asistan", new View.OnClickListener() {
            public void onClick(View v) { assistant(); }
        }), new LinearLayout.LayoutParams(0, -2, 1));
        row = new LinearLayout(this);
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
        dots = text("●  ○  ○", 12, 0xFF8FA6D0);
        dots.setContentDescription("Sağa kaydırınca uygulamalar, sola kaydırınca asistan");
        column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        arrange();

        FrameLayout root = new FrameLayout(this);
        background = new ArkBackground(this);
        root.addView(background);
        root.addView(page);
        all = new AllAppsView(this);
        all.setVisibility(View.GONE);
        all.listener = new AllAppsView.Listener() {
            public void open(AppRepo.App app) { drawer(false, false); launch(app); }
            public void command(String name) { drawer(false, false); LauncherActivity.this.command(name); }
            public void close() { drawer(false, false); }
        };
        root.addView(all);
        sound = new FxSound(this, prefs);
        tilt = new Tilt(this, new Tilt.Listener() {
            public void tilt(float x, float y) { parallax(x, y); }
        });
        Access.read(this, prefs);
        introPending = state == null && !Access.still && prefs.getBoolean("fx", true);
        if (introPending) {
            core.intro(0);
            ring.spread(0);
            skip = new View(this); // dokununca açılış atlanır
            skip.setContentDescription("Açılışı atla");
            skip.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    if (intro == null) begin();
                    intro.end();
                }
            });
            root.addView(skip);
            sound.start();
        }
        setContentView(root);
        Insets.apply(this, 0xFF01020A);
        Morning.schedule(this);
        if (state == null) Updater.check(this, Updater.address(prefs), false);
    }

    /** Dikeyde tek sütun; yatayda solda bilgiler ve komut, sağda çekirdek ve halka. */
    private void arrange() {
        boolean wide = getResources().getConfiguration().orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE;
        for (View v : new View[]{wakeBar, founder, days, info, title, stage, buttons, row, dots, column})
            if (v.getParent() != null) ((android.view.ViewGroup) v.getParent()).removeView(v);
        title.setVisibility(wide ? View.GONE : View.VISIBLE);
        dots.setVisibility(wide ? View.GONE : View.VISIBLE);
        page.setOrientation(wide ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
        LinearLayout top = wide ? column : page;
        top.addView(wakeBar);
        top.addView(founder);
        top.addView(days);
        LinearLayout.LayoutParams panel = new LinearLayout.LayoutParams(-1, -2);
        panel.gravity = Gravity.CENTER_HORIZONTAL;
        panel.topMargin = dp(4);
        top.addView(info, panel);
        top.addView(title);
        if (wide) column.addView(new View(this), new LinearLayout.LayoutParams(1, 0, 1));
        else page.addView(stage, new LinearLayout.LayoutParams(-1, 0, 1));
        top.addView(buttons);
        top.addView(row);
        top.addView(dots);
        if (wide) {
            page.addView(column, new LinearLayout.LayoutParams(0, -1, 1));
            page.addView(stage, new LinearLayout.LayoutParams(0, -1, 1));
        }
    }

    @Override public void onConfigurationChanged(android.content.res.Configuration c) {
        super.onConfigurationChanged(c);
        Access.read(this, prefs);
        arrange();
    }

    private void applyTheme() {
        int i = ArkTheme.index(prefs.getInt("arkTema", 2));
        if (i == themeShown) return;
        themeShown = i;
        ArkTheme t = ArkTheme.ALL[i];
        background.theme(i);
        days.theme(t);
        info.theme(t);
        core.theme(t);
        ring.theme(t);
        effects.theme(t);
        founder.setTextColor(t.dim);
        title.setTextColor(t.ring);
        dots.setTextColor(t.dim);
        input.setTextColor(t.text);
        input.setHintTextColor(t.dim);
        float d = getResources().getDisplayMetrics().density;
        input.setBackground(t.frame(d, false));
        input.setPadding(dp(14), dp(10), dp(14), dp(10));
        for (int n = 0; n < buttons.getChildCount(); n++) {
            Button b = (Button) buttons.getChildAt(n);
            b.setTextColor(t.text);
            b.setBackground(t.frame(d, false));
            LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) b.getLayoutParams();
            lp.setMargins(dp(3), dp(3), dp(3), dp(3));
            b.setLayoutParams(lp);
        }
    }

    private final Runnable tick = new Runnable() {
        public void run() {
            if (!resumed) return;
            if (ticks++ % 15 == 0) {
                days.refresh();
                info.read(prefs);
                weather();
            } else info.tick();
            handler.postDelayed(this, 1000 - System.currentTimeMillis() % 1000);
        }
    };

    private void weather() {
        long now = System.currentTimeMillis();
        if (!prefs.contains("lat") || now - prefs.getLong("wxTime", 0) < 30 * 60000L || now - weatherAsked < 60000) return;
        weatherAsked = now;
        final android.content.Context app = getApplicationContext();
        new Thread(new Runnable() {
            public void run() { WidgetProvider.refresh(app); }
        }).start();
    }

    /** Açılış: 1,4 saniyede halkalar çizilir, simgeler yerlerine fırlar. */
    private void begin() {
        if (!introPending || intro != null) return;
        intro = android.animation.ValueAnimator.ofFloat(0, 1);
        intro.setDuration(1400);
        intro.setInterpolator(new android.view.animation.LinearInterpolator());
        intro.addUpdateListener(new android.animation.ValueAnimator.AnimatorUpdateListener() {
            public void onAnimationUpdate(android.animation.ValueAnimator a) {
                float t = (Float) a.getAnimatedValue();
                core.intro(t);
                float u = Math.max(0, (t - .3f) / .7f) - 1;
                ring.spread(1 + u * u * (2.6f * u + 1.6f)); // hedefi biraz aşıp geri gelir
            }
        });
        intro.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(android.animation.Animator a) {
                introPending = false;
                core.intro(1);
                ring.spread(1);
                if (skip != null) skip.setVisibility(View.GONE);
            }
        });
        intro.start();
    }

    /** 0 Düşük, 1 Orta, 2 Yüksek; animasyonlar kapalıysa Düşük. */
    private int strength() {
        return Access.still || !prefs.getBoolean("fx", true) ? 0 : prefs.getInt("fxLevel", 1);
    }

    private void parallax(float x, float y) {
        float d = getResources().getDisplayMetrics().density;
        background.setTranslationX(-x * 12 * d);
        background.setTranslationY(y * 12 * d);
        stage.setTranslationX(x * 6 * d);
        stage.setTranslationY(-y * 6 * d);
        info.setTranslationX(x * 3 * d);
        days.setTranslationX(x * 2 * d);
    }

    private void pulse() {
        ring.pulse(MailListener.waiting(this), resumed && !Access.still && prefs.getBoolean("fx", true));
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
        core.run(!Access.still && prefs.getBoolean("fx", true));
        applyTheme();
        int chosen = prefs.getInt("persona", 0);
        Persona model = Persona.get(chosen);
        core.persona(PersonaArt.style(chosen), model.color);
        title.setText(PersonaArt.style(chosen) > 0 ? "YILDIZ ASİSTAN · " + model.name.toUpperCase(new java.util.Locale("tr", "TR")) : "YILDIZ ASİSTAN");
        title.setTextColor(PersonaArt.style(chosen) > 0 ? model.color : ArkTheme.ALL[themeShown].ring);
        launching = false;
        int strength = strength();
        core.strength(strength);
        info.effects(strength > 0);
        background.setScaleX(1.07f); // eğilince kenar görünmesin
        background.setScaleY(1.07f);
        if (strength > 0) tilt.start(); else tilt.stop();
        sound.resume();
        MailListener.changed = new Runnable() {
            public void run() { pulse(); }
        };
        pulse();
        if (introPending) handler.postDelayed(new Runnable() {
            public void run() { if (resumed) begin(); } // uygulama listesi gecikirse
        }, 700);
        ticks = 0;
        handler.removeCallbacks(tick);
        handler.post(tick);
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
        handler.removeCallbacksAndMessages(null);
        if (intro != null) intro.end();
        tilt.stop();
        sound.pause();
        MailListener.changed = null;
        ring.rest();
        effects.clear();
        for (AppRepo.App a : apps) ring.highlight(a, false, null);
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
        wakeBar.setText(on ? "● HEY YILDIZ DİNLİYOR · kapatmak için dokunun" : "HEY YILDIZ BEKLEMEDE · kapatmak için dokunun");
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
        if (introPending && intro == null) {
            ring.spread(0);
            if (resumed) begin();
        }
        pulse();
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

    /** Simge parlar, çekirdekten ışık hattı çizilir, sonra uygulama açılır. */
    private void launch(final AppRepo.App app) {
        if (launching) return;
        FxSound.key();
        float[] at = new float[2];
        if (strength() == 0 || all.getVisibility() == View.VISIBLE || !ring.highlight(app, true, at)) {
            start(app);
            return;
        }
        launching = true;
        effects.beam(stage.getWidth() / 2f, stage.getHeight() / 2f, at[0], at[1]);
        handler.postDelayed(new Runnable() {
            public void run() {
                launching = false;
                effects.clear();
                ring.highlight(app, false, null);
                start(app);
            }
        }, ArkEffects.BEAM);
    }

    private void start(AppRepo.App app) {
        if (!AppRepo.open(this, app)) Toast.makeText(this, app.label + " açılamadı.", Toast.LENGTH_SHORT).show();
    }

    @Override protected void onDestroy() {
        sound.release();
        super.onDestroy();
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
                    : name.equals("Sohbet") ? TileView.TALK : TileView.NOTES;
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
