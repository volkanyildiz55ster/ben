package com.volkanyildiz.asistan;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.view.MotionEvent;
import java.util.List;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Typeface;
import android.speech.tts.UtteranceProgressListener;
import android.text.InputType;
import android.util.Base64;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.os.BatteryManager;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.Manifest;
import android.graphics.drawable.GradientDrawable;
import android.speech.SpeechRecognizer;
import java.io.File;
import android.os.Handler;
import android.provider.CalendarContract;
import java.util.Calendar;
import android.provider.MediaStore;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.os.BatteryManager;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;
import android.provider.AlarmClock;
import android.speech.RecognizerIntent;
import android.speech.tts.TextToSpeech;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.*;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends Activity implements TextToSpeech.OnInitListener {
    private static final int VOICE = 1;
    private static final Locale TR = new Locale("tr", "TR");
    private TextToSpeech tts;
    private boolean ttsReady;
    private static final int MIC = 4, PHOTO = 6;
    private ChatView chat;
    private MicButton voiceMic;
    private final Mic mic = new Mic();
    private EditText input;
    private OrbView hud;
    private SpaceView space;
    private NexusShell shell;
    private NexusStage stage;
    private NexusSidebar side;
    private NexusInfo info;
    private NexusComposer composer;
    private TextView greet, status, caption, modelPill;
    private android.widget.ImageView userButton;
    private RateCard rateCard;
    private FxOverlay overlay;
    private FxSound sound;
    private String skinKey;
    private long weatherAsked;
    private BootView boot;
    private final FxClock clock = new FxClock();
    private final SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm", TR);
    private final Runnable deviceTick = new Runnable() {
        public void run() {
            if (!resumed) return;
            readDevice();
            handler.postDelayed(this, 2000);
        }
    };
    private static final int IMAGE = 2;
    private static final ArrayList<String[]> history = new ArrayList<String[]>();
    private boolean busy, resumed, byVoice;
    private SharedPreferences prefs;
    private Locator locator;
    private Theme theme;
    private ToneGenerator tone;
    private String lastAnswer = "";
    private boolean share;
    private static boolean stale;
    private Tilt parallax;
    private static final int PHONE = 9;
    private static final int SOUND = 11;
    private boolean talking, copyNext;
    private boolean exploring;
    /** İptal edilen ya da eskiyen yanıtlar numarasından tanınır ve gösterilmez. */
    private int job;
    /** Son yapay zekâ sorusu; "Yeniden oluştur" bunu bir kez daha sorar. */
    private String lastAsk;
    private boolean retrying;
    /** Geçmiş ekranında seçilen konuşmanın bir mesajı; dönünce açılır. */
    static long openRow;
    private int persona = -1;
    private boolean plainNext, listNext;
    /** Soru sorulan hatırlatma isteği; yanıt kısa süre içinde beklenir. */
    private String pendingReminder;
    private long askedReminder;
    /** Onay bekleyen güvenlik cihazı işlemi. */
    private HomeApi.Command pendingHome;
    private final ArrayList<String> chain = new ArrayList<String>();
    /** Yapay zekânın seçtiği, onay bekleyen işlem; ekrandaki düğmeyle ya da sesle onaylanır. */
    private Runnable pendingAction;
    private AlertDialog actionDialog;
    private long askedAction;
    private TextView wakeBar;
    private long askedHome;
    private LinearLayout chips;
    private final Mic wakeMic = new Mic();
    private final Handler handler = new Handler();
    private boolean listenRequested;
    private Brain.Reply pendingPermission;
    private final Runnable wakeTick = new Runnable() {
        public void run() {
            if (!resumed) return;
            wake();
            handler.postDelayed(this, 1500);
        }
    };

    @Override protected void onCreate(Bundle state) {
        prefs = getSharedPreferences("ayarlar", MODE_PRIVATE);
        // 13. sürümün yeni görünümü bir kez varsayılan yapılır; kullanıcı sonra değiştirebilir
        if (!prefs.getBoolean("look13", false)) prefs.edit().putInt("theme", 5).putBoolean("look13", true).apply();
        // 22. sürümün bilim kurgu görünümü için mavi hologram teması bir kez seçilir
        if (!prefs.getBoolean("look22", false)) prefs.edit().putInt("theme", 1).putBoolean("look22", true).apply();
        // 48. sürümün NEXUS görünümü bir kez varsayılan yapılır; eski temalar listede durur
        if (!prefs.getBoolean("look48", false)) prefs.edit().putInt("theme", Theme.NEXUS).putInt("skin", 0).putInt("accent", 0).putBoolean("look48", true).apply();
        theme = Theme.get(prefs.getInt("theme", 0));
        setTheme(R.style.Nexus); // ana ekran her temada koyudur
        super.onCreate(state);
        locator = new Locator(this);
        if (state == null) listenRequested = "com.volkanyildiz.asistan.LISTEN".equals(getIntent().getAction());
        Morning.schedule(this);
        stale = false;
        FxState.state = FxState.IDLE;
        FxState.level = -1;
        FxState.alarm = 0;
        Nexus.init(this);
        Access.read(this, prefs);
        FxLevel.set(Access.still ? 0 : prefs.getInt("fxLevel", 1));
        FxPrefs.read(prefs);
        skinKey = FxSkin.key(prefs) + Access.key(this, prefs) + prefs.getBoolean("robot", true);
        FxSkin.apply(prefs);
        build();
        parallax = new Tilt(this, new Tilt.Listener() {
            public void tilt(float x, float y) {
                int turn = getWindowManager().getDefaultDisplay().getRotation();
                FxState.tiltX = turn == android.view.Surface.ROTATION_90 ? -y : turn == android.view.Surface.ROTATION_270 ? y
                        : turn == android.view.Surface.ROTATION_180 ? -x : x;
                FxState.tiltY = turn == android.view.Surface.ROTATION_90 ? x : turn == android.view.Surface.ROTATION_270 ? -x
                        : turn == android.view.Surface.ROTATION_180 ? -y : y;
            }
        });

        FrameLayout frame = new FrameLayout(this);
        space = new SpaceView(this);
        frame.addView(space);
        frame.addView(shell);
        clock.add(space);
        clock.add(hud);
        clock.add(composer);
        clock.add(composer.mic);
        clock.add(voiceMic);
        for (View v : info.live) clock.add(v);
        for (View v : stage.cards.live) clock.add(v);
        if (state == null && prefs.getBoolean("fx", true) && !listenRequested && !Access.still) {
            boot = new BootView(this, new Runnable() {
                public void run() { arrive(); }
            });
            frame.addView(boot);
        }
        overlay = new FxOverlay(this);
        frame.addView(overlay, boot == null || boot.getParent() == null ? frame.getChildCount() : frame.indexOfChild(boot));
        sound = new FxSound(this, prefs);
        if (state == null) sound.start();
        screen = frame;
        hud.changed = new Runnable() { public void run() { stateChanged(); } };
        setContentView(frame);
        // Ana ekran her temada koyu: durum çubuğu simgeleri açık renk kalır
        getWindow().getDecorView().setSystemUiVisibility(0);
        getWindow().setStatusBarColor(FxSkin.background[0]);
        getWindow().setNavigationBarColor(FxSkin.background[3]);
        Prayer.syncLater(this);
        Insets.main(this, FxSkin.background[0]);
        if (state == null) Updater.check(this, Updater.address(prefs), false);
        tts = new TextToSpeech(this, this);
    }

    /** Kabuk: solda menü, ortada küre ve sohbet, sağda bilgi. */
    private void build() {
        side = new NexusSidebar(this, new NexusSidebar.Menu() {
            public void pick(int item) {
                if (shell.kind() != NexusShell.DESK) shell.side(false);
                if (item == NexusSidebar.NEW) newChat();
                else if (item == NexusSidebar.VOICE) { if (!busy) talk(!talking); }
                else if (item == NexusSidebar.EXPLORE) explore(!exploring);
                else if (item == NexusSidebar.PERSONAS) MainActivity.this.models();
                else if (item == NexusSidebar.HISTORY) startActivity(new Intent(MainActivity.this, HistoryActivity.class));
                else settings();
            }
            public void open(Db.Talk talk) { openTalk(talk); }
            public void more(Db.Talk talk, View anchor) { talkMenu(talk, anchor); }
            public void model(String id) { chooseModel(id); }
            public void models(View anchor) { allModels(anchor); }
            public void profile(View anchor) { userMenu(anchor); }
            public void collapse() { shell.side(false); }
            public void secret() { overlay.fireworks(); }
        });
        info = new NexusInfo(this, new NexusInfo.Menu() {
            public void models(View anchor) { modelMenu(anchor); }
            public void personas() { MainActivity.this.models(); }
            public void settings() { MainActivity.this.settings(); }
            public void weather() { MainActivity.this.weather("", 0); }
            public void talk() { if (!busy) { shell.closeDrawers(); MainActivity.this.talk(!talking); } }
            public void close() { shell.info(false); }
        });
        stage = new NexusStage(this);
        if (prefs.getBoolean("robot", true)) stage.orb.scene = RobotScene.load(this);
        hud = stage.orb;
        hud.setContentDescription("Konuş");
        hud.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { if (!busy) listen(); }
        });
        stage.top = topBar();
        wakeBar = Nexus.text(this, "", 13, 0xFFFFFFFF, 1);
        wakeBar.setGravity(Gravity.CENTER);
        wakeBar.setMinHeight(dp(40));
        wakeBar.setVisibility(View.GONE);
        wakeBar.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                prefs.edit().putBoolean("nebula", false).putBoolean("wake", false).apply();
                WakeService.stop(MainActivity.this);
                wakeMic.cancel();
                updateWakeBar();
            }
        });
        stage.alerts = wakeBar;
        rateCard = new RateCard(this);
        rateCard.setMinimumHeight((int) (dp(58) * Access.text));
        stage.rates = rateCard;

        greet = Nexus.text(this, "", 30, Nexus.TEXT, 2);
        greet.setLineSpacing(0, 1.12f);
        stage.greet = greet;
        status = Nexus.text(this, FxState.label(), 14, Nexus.TEXT, 1);
        status.setPadding(dp(14), dp(8), dp(16), dp(8));
        status.setBackground(new NexusGlass(18, NexusGlass.BUTTON));
        status.setCompoundDrawablePadding(dp(9));
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        stage.status = status;
        caption = Nexus.text(this, "", 19, Nexus.TEXT, 0);
        caption.setGravity(Gravity.CENTER_HORIZONTAL);
        caption.setLineSpacing(0, 1.25f);
        caption.setMaxLines(7);
        caption.setEllipsize(android.text.TextUtils.TruncateAt.END);
        stage.caption = caption;
        stage.cards = cards();

        chips = new LinearLayout(this);
        chips.setPadding(dp(14), 0, dp(14), 0);
        chips.setGravity(Gravity.CENTER);
        HorizontalScrollView strip = new HorizontalScrollView(this);
        strip.setHorizontalScrollBarEnabled(false);
        strip.setFillViewport(true);
        strip.setHorizontalFadingEdgeEnabled(true);
        strip.setFadingEdgeLength(dp(18));
        strip.addView(chips);
        stage.chips = strip;

        chat = new ChatView(this, new ChatView.Tools() {
            public void speak(String text) { readAloud(text); }
            public void share(String text) { shareAnswer(text); }
            public void again() { askAgain(); }
        });
        chat.animated = prefs.getBoolean("fx", true);
        stage.chat = chat;
        final View down = Nexus.button(this, "bottom", "Son mesaja git", new View.OnClickListener() {
            public void onClick(View v) { chat.end(true); }
        });
        down.setBackground(new NexusGlass(22, NexusGlass.SHEET));
        down.setVisibility(View.GONE);
        stage.down = down;
        chat.scrolled = new Runnable() {
            public void run() { Nexus.fade(down, !chat.atEnd() && stage.mode() == NexusStage.CHAT, 180); }
        };
        stage.explore = new NexusExplore(this, new NexusExplore.Pick() {
            public void pick(String id) { tool(id); }
        }, new View.OnClickListener() {
            public void onClick(View v) { explore(false); }
        });

        composer = new NexusComposer(this, new NexusComposer.Actions() {
            public void send(String text) {
                if (busy) return;
                input.setText("");
                byVoice = false;
                MainActivity.this.run(text);
            }
            public void cancel() { cancelJob(); }
            public void silence() { byVoice = false; hush(); hud.setState(FxState.IDLE); }
        });
        input = composer.input;
        composer.tool("image", "Görsel sor", new View.OnClickListener() { public void onClick(View v) { FxTouch.tick(v); pickImage(); } });
        composer.tool("camera", "Kamera", new View.OnClickListener() { public void onClick(View v) { FxTouch.tick(v); camera(); } });
        composer.tool("more", "Diğer araçlar", new View.OnClickListener() { public void onClick(View v) { FxTouch.tick(v); toolMenu(v); } });
        composer.model.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { FxTouch.tick(v); modelMenu(v); } });
        composer.mic.setOnLongClickListener(new View.OnLongClickListener() {
            public boolean onLongClick(View v) {
                if (busy || talking) return true;
                FxOrbitMenu.show(screen, new FxOrbitMenu.Pick() {
                    public void pick(String command) {
                        byVoice = false;
                        if (command.equals("ayarlar")) settings(); else MainActivity.this.run(command);
                    }
                });
                return true;
            }
        });
        View.OnClickListener hear = new View.OnClickListener() {
            public void onClick(View v) { spark(v); FxSound.key(); if (!busy) listen(); }
        };
        composer.mic.setOnClickListener(hear);
        stage.composer = composer;

        voiceMic = new MicButton(this, true);
        voiceMic.setOnClickListener(hear);
        LinearLayout bar = Nexus.open(Nexus.row(this));
        Button past = button("Geçmiş", new View.OnClickListener() {
            public void onClick(View v) { startActivity(new Intent(MainActivity.this, HistoryActivity.class)); }
        });
        Button finish = button("Bitir", new View.OnClickListener() {
            public void onClick(View v) { talk(false); }
        });
        bar.addView(past, Nexus.at(0, 50, 1, 0, 0, 0, 0));
        bar.addView(voiceMic, Nexus.at(96, 96, 0, 14, 0, 14, 0));
        bar.addView(finish, Nexus.at(0, 50, 1, 0, 0, 0, 0));
        stage.voiceBar = bar;
        stage.build();
        shell = new NexusShell(this, side, stage, info);
        shell.changed = new Runnable() {
            public void run() {
                if (shell.kind() == NexusShell.DESK)
                    prefs.edit().putBoolean("menuAcik", shell.sideShown()).putBoolean("bilgiAcik", shell.infoShown()).apply();
            }
        };
        fit(getResources().getConfiguration());
        shell.start(dp(getResources().getConfiguration().screenWidthDp), prefs.getBoolean("menuAcik", true), prefs.getBoolean("bilgiAcik", true));
        showUser();
        showModel();
        stateChanged();
        showMode();
    }

    private View topBar() {
        LinearLayout bar = Nexus.row(this);
        bar.setPadding(dp(10), 0, dp(10), 0);
        bar.addView(Nexus.button(this, "menu", "Menü", new View.OnClickListener() {
            public void onClick(View v) { FxTouch.tick(v); shell.side(!shell.sideShown()); }
        }), Nexus.at(44, 44, 0, 0, 0, 8, 0));
        modelPill = Nexus.text(this, "", 15, Nexus.TEXT, 1);
        modelPill.setMaxLines(2);
        modelPill.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 15 * Math.min(1.2f, Access.text)); // başlık yüksekliği sabittir
        modelPill.setEllipsize(android.text.TextUtils.TruncateAt.END);
        modelPill.setGravity(Gravity.CENTER_VERTICAL);
        modelPill.setPadding(dp(8), 0, dp(10), 0);
        modelPill.setCompoundDrawablePadding(dp(8));
        modelPill.setCompoundDrawablesWithIntrinsicBounds(new NexusMark(34, false), null, new NexusIcon("down", 0xFFB6C2F2, 18), null);
        modelPill.setBackground(new NexusGlass(22, NexusGlass.ROW));
        modelPill.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { FxTouch.tick(v); modelMenu(v); }
        });
        LinearLayout middle = Nexus.row(this);
        middle.addView(modelPill, Nexus.at(-2, 48, 0, 0, 0, 0, 0));
        bar.addView(middle, Nexus.at(0, -2, 1, 0, 0, 0, 0));
        bar.addView(Nexus.button(this, "panel", "Bilgi paneli", new View.OnClickListener() {
            public void onClick(View v) { FxTouch.tick(v); shell.info(!shell.infoShown()); }
        }), Nexus.at(44, 44, 0, 8, 0, 8, 0));
        userButton = Nexus.button(this, "user", "Kullanıcı menüsü", new View.OnClickListener() {
            public void onClick(View v) { FxTouch.tick(v); userMenu(v); }
        });
        bar.addView(userButton, Nexus.at(44, 44, 0, 0, 0, 0, 0));
        return bar;
    }

    /** Karşılamadaki dört hızlı işlem; hepsi uygulamada gerçekten olan özelliklerdir. */
    private NexusHome cards() {
        NexusHome home = new NexusHome(this, new NexusHome.Menu() {
            public void status() { shell.info(true); }
            public void talk() { if (!busy) MainActivity.this.talk(!talking); }
            public void user(View anchor) { userMenu(anchor); }
            public void models(View anchor) { modelMenu(anchor); }
        });
        String[][] items = {{"bolt", "Hızlı Yanıt", "Sorunuza anında cevap alın", "fill:"},
                {"code", "Kod Yardımı", "Programlama desteği alın", "fill:Şu işi yapan kodu yaz: "},
                {"bulb", "Fikir Üretme", "Yaratıcı fikirler keşfedin", "fill:Şunun için yaratıcı fikirler üret: "},
                {"bars", "Analiz Yapma", "Konuyu araştırın, özetletin", "fill:Şu konuyu araştır, analiz et ve özetle: "}};
        int[] tints = {0x38C8FF, 0x2FE3D0, 0xFFC94D, 0x4FA8FF};
        for (int i = 0; i < items.length; i++) {
            final String action = items[i][3];
            home.grid.addView(new NexusCard(this, items[i][0], tints[i], items[i][1], items[i][2], new View.OnClickListener() {
                public void onClick(View v) {
                    FxTouch.tick(v);
                    spark(v);
                    act(action);
                }
            }).arrow());
        }
        return home;
    }

    /** Ekran boyuna göre değişen küçük ayrıntılar. */
    private void fit(android.content.res.Configuration c) {
        boolean wide = NexusStage.wide(c.screenWidthDp, c.screenHeightDp, 1);
        stage.full(!wide);
        greet.setGravity(wide ? Gravity.LEFT : Gravity.CENTER_HORIZONTAL);
        composer.model.setVisibility(c.screenWidthDp >= 560 ? View.VISIBLE : View.GONE);
    }

    /** Açılıştan sonra selam ve kartlar bir kez sırayla yerine gelir. */
    private void arrive() {
        if (Access.still || stage.mode() != NexusStage.WELCOME) return;
        NexusGrid grid = stage.cards.grid;
        View[] all = {greet, status, grid.getChildAt(0), grid.getChildAt(1), grid.getChildAt(2), grid.getChildAt(3)};
        for (int i = 0; i < all.length; i++) {
            all[i].setAlpha(0);
            all[i].setTranslationY(dp(26));
            all[i].animate().alpha(1).translationY(0).setStartDelay(60 + i * 70).setDuration(480).setInterpolator(Nexus.EASE);
        }
    }

    private void showMode() {
        int mode = talking ? NexusStage.VOICE : exploring ? NexusStage.EXPLORE : busy || !ChatView.empty() ? NexusStage.CHAT : NexusStage.WELCOME;
        stage.mode(mode);
        side.active(talking ? NexusSidebar.VOICE : exploring ? NexusSidebar.EXPLORE : -1);
    }

    /** Asistanın durumu değişince onu gösteren her parça birlikte güncellenir. */
    private void stateChanged() {
        boolean fx = prefs.getBoolean("fx", true);
        if (!fx) FxState.settle();
        chat.waiting(FxState.state == FxState.THINKING, Fx.on(Fx.SKELETON) && fx);
        composer.state(FxState.state);
        boolean on = FxState.state == FxState.LISTENING;
        composer.mic.set(on, 0);
        voiceMic.set(on, 0);
        showStatus();
    }

    private int shownTone;

    private void showStatus() {
        String label = FxState.label();
        int tone = label.equals("Bir sorun oluştu") ? Nexus.BAD : FxState.state == FxState.IDLE ? Nexus.GOOD : 0xFF000000 | FxState.color();
        if (!label.contentEquals(status.getText())) status.setText(label);
        if (tone != shownTone) {
            shownTone = tone;
            GradientDrawable dot = new GradientDrawable();
            dot.setShape(GradientDrawable.OVAL);
            dot.setColor(tone);
            dot.setSize(dp(9), dp(9));
            status.setCompoundDrawablesWithIntrinsicBounds(dot, null, null, null);
        }
        stage.cards.update(label, tone, Gemini.label(model()));
        hud.setContentDescription(label + ". Konuşmak için dokunun.");
        info.update(Gemini.label(model()), Persona.get(persona).name,
                checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED,
                FxState.wx < 0 ? null : FxState.tempValue + "°, " + Weather.describe(prefs.getInt("wxCode", 0)).toLowerCase(TR));
    }

    private String user() { return prefs.getString("ad", "Volkan").trim(); }

    private void showUser() {
        String name = user();
        android.text.SpannableString s = new android.text.SpannableString("Merhaba" + (name.isEmpty() ? "" : " " + name) + "! 👋\nSize nasıl yardımcı olabilirim?");
        int line = s.toString().indexOf('\n');
        s.setSpan(new android.text.style.RelativeSizeSpan(.62f), line, s.length(), 0);
        s.setSpan(new android.text.style.ForegroundColorSpan(0xFFB9A8FF), line, s.length(), 0);
        if (!name.isEmpty()) s.setSpan(new android.text.style.ForegroundColorSpan(0xFFBBAEFF), 8, 9 + name.length() + 1, 0);
        greet.setText(s);
        side.profile(name.isEmpty() ? "Misafir" : name, prefs.getString("key", "").isEmpty() ? "Yapay zekâ anahtarı yok" : "Yapay zekâ bağlı");
        stage.cards.user(name);
        userButton.setImageDrawable(new NexusAvatar(name));
    }

    private String model() { return prefs.getString("model", Gemini.DEFAULT_MODEL); }

    private void showModel() {
        String id = model(), label = Gemini.label(id);
        android.text.SpannableString brand = new android.text.SpannableString(Nexus.NAME + "\n" + label);
        brand.setSpan(new android.text.style.RelativeSizeSpan(.78f), Nexus.NAME.length(), brand.length(), 0);
        brand.setSpan(new android.text.style.ForegroundColorSpan(Nexus.dim()), Nexus.NAME.length(), brand.length(), 0);
        modelPill.setText(brand);
        modelPill.setContentDescription("Model: " + label + ". Değiştirmek için dokunun.");
        composer.model.setText(label);
        composer.model.setContentDescription("Model: " + label);
        ArrayList<String> ids = new ArrayList<String>(java.util.Arrays.asList(Gemini.DEFAULT_MODEL, Gemini.FALLBACK_MODEL));
        if (!ids.contains(id)) ids.add(0, id);
        side.models(ids, id);
    }

    private void chooseModel(String id) {
        if (!id.equals(model())) {
            prefs.edit().putString("model", id).apply();
            showModel();
            showStatus();
            Toast.makeText(this, Gemini.label(id) + " seçildi", Toast.LENGTH_SHORT).show();
        }
        shell.closeDrawers();
    }

    private void modelMenu(final View anchor) {
        NexusMenu menu = new NexusMenu(this, "Yapay zekâ modeli");
        ArrayList<String> ids = new ArrayList<String>(java.util.Arrays.asList(Gemini.DEFAULT_MODEL, Gemini.FALLBACK_MODEL));
        if (!ids.contains(model())) ids.add(model());
        for (final String id : ids)
            menu.add(id.contains("lite") ? "bolt" : "spark", Gemini.label(id), id.equals(Gemini.DEFAULT_MODEL) ? "Dengeli, güncel sürüm"
                    : id.equals(Gemini.FALLBACK_MODEL) ? "Daha hafif ve hızlı" : id, id.equals(model()), new Runnable() {
                public void run() { chooseModel(id); }
            });
        menu.add("more", "Tüm modeller", "Anahtarınızla kullanılabilenler", false, new Runnable() { public void run() { allModels(anchor); } });
        menu.add("users", "Asistan: " + Persona.get(persona).name, "Kişilik ve uzmanlık seç", false, new Runnable() { public void run() { models(); } });
        menu.show(anchor);
    }

    /** Google'dan alınan güncel liste; yalnızca sohbet edebilen modeller. */
    private void allModels(final View anchor) {
        final String key = prefs.getString("key", "");
        if (key.isEmpty()) { Toast.makeText(this, "Model listesi için önce Ayarlar'dan API anahtarını girin.", Toast.LENGTH_LONG).show(); return; }
        Toast.makeText(this, "Modeller alınıyor…", Toast.LENGTH_SHORT).show();
        new Thread(new Runnable() {
            public void run() {
                List<String> found = null;
                String error = "Kullanılabilir model bulunamadı.";
                try { found = Gemini.models(Gemini.BASE, key); }
                catch (Gemini.ApiException e) { error = e.getMessage(); }
                catch (Exception e) { error = Gemini.explain(e, key); }
                final List<String> ids = found;
                final String problem = error;
                runOnUiThread(new Runnable() {
                    public void run() {
                        if (isDestroyed() || !resumed) return;
                        if (ids == null || ids.isEmpty()) { Toast.makeText(MainActivity.this, problem, Toast.LENGTH_LONG).show(); return; }
                        NexusMenu menu = new NexusMenu(MainActivity.this, "Tüm modeller");
                        for (final String id : ids) menu.add(id.contains("lite") ? "bolt" : id.contains("pro") ? "chip" : "spark", Gemini.label(id), id,
                                id.equals(model()), new Runnable() { public void run() { chooseModel(id); } });
                        menu.show(anchor.isShown() ? anchor : modelPill);
                    }
                });
            }
        }).start();
    }

    private void userMenu(View anchor) {
        new NexusMenu(this, user().isEmpty() ? "Misafir" : user())
                .add("edit", "Adımı değiştir", null, false, new Runnable() { public void run() { rename(); } })
                .add("users", "Asistan: " + Persona.get(persona).name, "Kişilik ve uzmanlık seç", false, new Runnable() { public void run() { models(); } })
                .add("sound", "Ses ayarları", "Hız, ton ve ses", false, new Runnable() { public void run() { voiceSettings(); } })
                .add("palette", "Temalar", null, false, new Runnable() { public void run() { themes(); } })
                .add("history", "Sohbet geçmişi", null, false, new Runnable() { public void run() { startActivity(new Intent(MainActivity.this, HistoryActivity.class)); } })
                .add("gear", "Ayarlar", null, false, new Runnable() { public void run() { settings(); } })
                .show(anchor);
    }

    private void rename() {
        LinearLayout box = form();
        final EditText name = field(box, "Adınız", user());
        name.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(24)});
        dialog("Size nasıl sesleneyim?", null, box, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) {
                prefs.edit().putString("ad", name.getText().toString().trim()).apply();
                showUser();
            }
        });
    }

    private void toolMenu(View anchor) {
        new NexusMenu(this, null)
                .add("scan", "Belge tara", "Yazıyı metne çevir", false, new Runnable() { public void run() { scan(); } })
                .add("wave", "Ses kaydı", "Kaydet ve özetlet", false, new Runnable() { public void run() { record(); } })
                .add("translate", "Çeviri", "İki dilli konuşma", false, new Runnable() { public void run() { translator(""); } })
                .add("compass", "Keşfet", "Bütün araçlar", false, new Runnable() { public void run() { explore(true); } })
                .show(anchor);
    }

    private void explore(boolean on) {
        if (on && talking) talk(false);
        exploring = on;
        if (on) hideKeyboard();
        showMode();
    }

    private void hideKeyboard() {
        ((android.view.inputmethod.InputMethodManager) getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(input.getWindowToken(), 0);
        input.clearFocus();
    }

    /** Keşfet kutuları. Sonucu sohbete yazanlar sohbet görünümüne döner. */
    private void tool(String id) {
        if (id.equals("kamera")) camera();
        else if (id.equals("gorsel")) pickImage();
        else if (id.equals("belge")) scan();
        else if (id.equals("kayit")) record();
        else if (id.equals("ceviri")) translator("");
        else if (id.equals("ses")) voiceSettings();
        else if (id.equals("ozet")) { if (!busy) { byVoice = false; run("günlük özet"); } }
        else if (id.equals("hava")) tile(TileView.WEATHER);
        else if (id.equals("haber")) tile(TileView.NEWS);
        else if (id.equals("doviz")) tile(TileView.MONEY);
        else if (id.equals("namaz")) tile(TileView.PRAYER);
        else if (id.equals("konum")) tile(TileView.LOCATION);
        else if (id.equals("konumPaylas")) tile(TileView.SHARE);
        else if (id.equals("hatirlatici")) startActivity(new Intent(this, RemindersActivity.class));
        else if (id.equals("notlar")) tile(TileView.NOTES);
        else if (id.equals("alisveris")) tile(TileView.SHOP);
        else if (id.equals("telefon")) dial();
        else if (id.equals("ev")) startActivity(new Intent(this, HomeActivity.class));
        else if (id.equals("asistanlar")) models();
        else if (id.equals("tema")) themes();
        else if (id.equals("duvar")) wallpaper();
        else if (id.equals("simulasyon")) simulate(0);
    }

    /** Ekranı boşaltıp yeni konuşma başlatır; eskisi geçmişte kalır. */
    private void newChat() {
        if (busy) cancelJob();
        if (talking) talk(false);
        if (mic.listening()) stopMic();
        closeConfirm();
        hush();
        pendingReminder = null;
        pendingHome = null;
        chain.clear();
        history.clear();
        lastAsk = null;
        byVoice = false;
        exploring = false;
        FxState.alarm = 0;
        ChatView.reset();
        chat.rebuild();
        input.setText("");
        hud.setState(FxState.IDLE);
        showMode();
        side.load();
    }

    /** Kayıtlı konuşmayı açar; yapay zekâ kaldığı yerden sürdürür. */
    private void openTalk(final Db.Talk talk) {
        if (shell.kind() != NexusShell.DESK) shell.side(false);
        if (talk.id != 0 && talk.id == ChatView.talk() && !ChatView.empty()) { if (talking) talk(false); explore(false); return; }
        new Thread(new Runnable() {
            public void run() {
                final ArrayList<String> messages = Db.get(MainActivity.this).messages(talk);
                if (talk.id == 0) Db.get(MainActivity.this).adopt(talk, System.currentTimeMillis());
                runOnUiThread(new Runnable() {
                    public void run() {
                        if (isDestroyed() || messages.isEmpty()) return;
                        newChat();
                        ChatView.open(talk, messages);
                        history.addAll(ChatView.turns());
                        chat.rebuild();
                        showMode();
                        side.load();
                    }
                });
            }
        }).start();
    }

    private void talkMenu(final Db.Talk talk, View anchor) {
        new NexusMenu(this, talk.title)
                .add("chat", "Aç ve devam et", null, false, new Runnable() { public void run() { openTalk(talk); } })
                .add("trash", "Sohbeti sil", null, false, new Runnable() {
                    public void run() {
                        new AlertDialog.Builder(MainActivity.this).setTitle("Sohbet silinsin mi?").setMessage(talk.title)
                                .setPositiveButton("Sil", new DialogInterface.OnClickListener() {
                                    public void onClick(DialogInterface d, int w) {
                                        Db.get(MainActivity.this).delete(talk);
                                        if (talk.id != 0 && talk.id == ChatView.talk()) newChat(); else side.load();
                                    }
                                }).setNegativeButton("Vazgeç", null).show();
                    }
                }).show(anchor);
    }

    private void cancelJob() {
        if (!busy) return;
        job++;
        busy = false;
        retrying = false;
        byVoice = false;
        hud.setState(FxState.IDLE);
        append("Yanıt iptal edildi.");
    }

    /** Konuşmayı susturur. */
    private void hush() {
        if (tts != null) tts.stop();
        VoiceLevel.stop();
    }

    private void readAloud(String text) {
        if (!ttsReady) { Toast.makeText(this, "Konuşma motoru hazır değil.", Toast.LENGTH_SHORT).show(); return; }
        byVoice = false;
        tts.setLanguage(english() ? Locale.US : TR);
        if (!english()) Voices.apply(tts, prefs);
        voiceOfPersona();
        speakNaturally(text);
    }

    private void shareAnswer(String text) {
        try { startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), "Yanıtı paylaş")); }
        catch (Exception e) { answer("Paylaşacak bir uygulama bulunamadı."); }
    }

    private void askAgain() {
        if (busy || lastAsk == null) return;
        byVoice = false;
        hush();
        retrying = true;
        askOrAct(lastAsk);
    }

    public void onInit(int status) {
        if (status != TextToSpeech.SUCCESS) return;
        ttsReady = Voices.apply(tts, prefs);
        tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
            public void onStart(String id) {
                VoiceLevel.play(id, System.nanoTime() / 1000000);
                setHud(FxState.SPEAKING);
            }
            // API 24+: motorun ürettiği ses; küre konuşmanın gerçek gücüyle dalgalanır
            public void onBeginSynthesis(String id, int rate, int format, int channels) { VoiceLevel.begin(id, rate, format, channels); }
            public void onAudioAvailable(String id, byte[] audio) { VoiceLevel.add(id, audio); }
            public void onStop(String id, boolean interrupted) {
                runOnUiThread(new Runnable() {
                    public void run() { if (FxState.state == FxState.SPEAKING && !tts.isSpeaking()) hud.setState(FxState.IDLE); }
                });
            }
            // API 26+: motor her kelimeyi bildirir, küre ona göre dalgalanır
            public void onRangeStart(String id, int start, int end, int frame) { FxState.wordAt = FxState.t; }
            public void onError(String id) { setHud(FxState.IDLE); }
            public void onDone(String id) {
                if (!"reply".equals(id) && !"test".equals(id)) return;
                runOnUiThread(new Runnable() {
                    public void run() {
                        hud.setState(FxState.IDLE);
                        if (resumed && !busy && (talking || byVoice && (prefs.getBoolean("loop", false) || pendingHome != null || pendingAction != null)) && !mic.listening()) listen();
                    }
                });
            }
        });
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        if ("com.volkanyildiz.asistan.LISTEN".equals(intent.getAction())) listenRequested = true;
    }

    @Override protected void onResume() {
        super.onResume();
        Reminders.scheduleAll(this);
        handler.removeCallbacks(wakeTick);
        handler.postDelayed(wakeTick, 1500);
        WakeService.listener(new WakeService.Listener() {
            public void heard(String command) {
                if (!resumed || busy || mic.listening() || !hasWindowFocus()) return;
                if (command.isEmpty()) listen();
                else { beep(); byVoice = true; run(command); }
            }
            public void changed() { updateWakeBar(); }
        });
        WakeService.hold("ana", false);
        if (prefs.getBoolean("nebula", false)) WakeService.start(this);
        else WakeService.stop(this);
        final String woke = WakeService.take();
        if (woke != null) {
            if (woke.isEmpty()) listenRequested = true;
            else handler.postDelayed(new Runnable() {
                public void run() { if (resumed && !busy) { byVoice = true; MainActivity.this.run(woke); } }
            }, 600);
        }
        updateWakeBar();
        if (listenRequested) {
            listenRequested = false;
            handler.postDelayed(new Runnable() { public void run() { if (resumed && !busy && !mic.listening()) listen(); } }, 600);
        }
        WidgetProvider.draw(this);
        // Ayarlar ekranında tema değiştiyse veya sohbet silindiyse ekranı yenile
        boolean renew = stale || Theme.get(prefs.getInt("theme", 0)) != theme || !(FxSkin.key(prefs) + Access.key(this, prefs) + prefs.getBoolean("robot", true)).equals(skinKey);
        if (renew) recreate();
        refreshWeather();
        boolean fx = prefs.getBoolean("fx", true);
        resumed = true;
        applyPersona();
        chat.animated = fx;
        FxLevel.set(Access.still ? 0 : prefs.getInt("fxLevel", 1));
        if (fx && !Access.still) parallax.start(); else parallax.stop();
        if (fx) clock.start(); else clock.stop();
        overlay.enabled = fx && !Access.still;
        sound.resume();
        showUser();
        showModel();
        showMode();
        side.load();
        if (openRow != 0 && !renew) openRow(); // yenileniyorsa yeni ekran açar
        handler.removeCallbacks(deviceTick);
        handler.post(deviceTick);
        hud.invalidate();
    }

    @Override protected void onPause() {
        resumed = false;
        if (mic.listening()) stopMic();
        handler.removeCallbacks(wakeTick);
        wakeMic.cancel();
        WakeService.listener(null);
        WakeService.hold("ana", false);
        parallax.stop();
        clock.stop();
        handler.removeCallbacks(deviceTick);
        sound.pause();
        FxOrbitMenu.close();
        overlay.clear();
        rateCard.stop();
        NexusMenu.close();
        FxTypewriter.finish();
        if (boot != null) boot.close();
        super.onPause();
    }

    /** Saat, pil ve ağ bilgisini okur; efektler FxState üzerinden kullanır. */
    private void readDevice() {
        FxState.clock = timeFormat.format(new Date());
        FxState.hasKey = !prefs.getString("key", "").isEmpty();
        BatteryManager bm = (BatteryManager) getSystemService(BATTERY_SERVICE);
        FxState.battery = Math.max(0, Math.min(100, bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)));
        String link = "Çevrimdışı";
        try {
            ConnectivityManager cm = (ConnectivityManager) getSystemService(CONNECTIVITY_SERVICE);
            NetworkCapabilities n = cm.getNetworkCapabilities(cm.getActiveNetwork());
            if (n != null && n.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET))
                link = n.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ? "Wi-Fi bağlı"
                        : n.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ? "Mobil veri" : "Çevrimiçi";
        } catch (RuntimeException e) { /* ağ bilgisi okunamazsa çevrimdışı gösterilir */ }
        FxState.link = link;
        FxSound.sync(); // sessize alınınca ambiyans durur
        boolean known = System.currentTimeMillis() - prefs.getLong("wxTime", 0) < 3 * 3600000L && prefs.contains("wxCode");
        int wx = known ? Weather.category(prefs.getInt("wxCode", 0)) : -1;
        if (wx >= 0) {
            FxState.tempValue = prefs.getInt("wxTemp", 0);
            FxState.tempBefore = prefs.getInt("wxBefore", FxState.tempValue);
        }
        FxState.wx = wx;
        int hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY);
        FxState.day = hour >= 7 && hour < 19;
        FxState.online = !link.equals("Çevrimdışı");
        showStatus();
        // Efektler kapalıyken kare saati çalışmaz; sahne burada yenilenir
        if (!prefs.getBoolean("fx", true)) {
            FxState.settle();
            space.invalidate();
            hud.invalidate();
        }
    }

    @Override public void onConfigurationChanged(android.content.res.Configuration config) {
        super.onConfigurationChanged(config);
        if (shell == null) return;
        NexusMenu.close();
        fit(config);
        stage.requestLayout();
    }

    /** Dokunuş efektleri ve işaretçi ışığı; olay olduğu gibi devam eder. */
    @Override public boolean dispatchTouchEvent(MotionEvent e) {
        if (overlay != null && (e.getActionMasked() == MotionEvent.ACTION_DOWN || e.getActionMasked() == MotionEvent.ACTION_MOVE)) {
            int[] at = new int[2];
            overlay.getLocationOnScreen(at);
            float x = e.getRawX() - at[0], y = e.getRawY() - at[1];
            if (e.getActionMasked() == MotionEvent.ACTION_DOWN) overlay.touch(x, y); else overlay.dust(x, y);
            point(x, y);
        }
        return super.dispatchTouchEvent(e);
    }

    /** Fare ya da kalem gezerken arka plandaki ışık onu izler. */
    @Override public boolean dispatchGenericMotionEvent(MotionEvent e) {
        if (overlay != null && e.getActionMasked() == MotionEvent.ACTION_HOVER_MOVE) point(e.getX(), e.getY());
        return super.dispatchGenericMotionEvent(e);
    }

    private static void point(float x, float y) {
        FxState.pointerX = x;
        FxState.pointerY = y;
        FxState.pointer = 1;
    }

    private void openRow() {
        final long row = openRow;
        openRow = 0;
        new Thread(new Runnable() {
            public void run() {
                final Db.Talk found = Db.get(MainActivity.this).talkOf(row);
                runOnUiThread(new Runnable() { public void run() { if (found != null && !isDestroyed()) openTalk(found); } });
            }
        }).start();
    }

    /** Telefonun arama ekranını açar; aramayı kullanıcı başlatır. */
    private void dial() {
        try { startActivity(new Intent(Intent.ACTION_DIAL)); }
        catch (RuntimeException e) { Toast.makeText(this, "Bu cihazda arama uygulaması yok.", Toast.LENGTH_SHORT).show(); }
    }

    private FrameLayout screen;

    /** Ana butonun üstünde elektrik arkı. */
    private void spark(View v) {
        int[] a = new int[2], b = new int[2];
        v.getLocationOnScreen(a);
        overlay.getLocationOnScreen(b);
        overlay.arc(a[0] - b[0] + v.getWidth() / 2f, a[1] - b[1] + v.getHeight() / 2f);
    }

    /** Uygulama iletisi başarı ya da hata bildiriyorsa kısa parlama; hatada hafif sarsıntı. */
    private void outcome(String said) {
        int kind = Fx.outcome(said);
        if (kind < 0) FxState.fail();
        if (kind == 0 || !prefs.getBoolean("fx", true)) return;
        overlay.result(kind > 0);
        if (kind < 0 && Fx.on(Fx.RESULT) && FxLevel.level > 0 && !Access.still)
            android.animation.ObjectAnimator.ofFloat(stage, "translationX", 0, dp(9), -dp(9), dp(6), -dp(6), 0).setDuration(320).start();
    }

    /** Arka plan efekti için hava bilgisi eskiyse (30 dk) kayıtlı konumdan yeniler. */
    private void refreshWeather() {
        long now = System.currentTimeMillis();
        if (!prefs.contains("lat") || now - prefs.getLong("wxTime", 0) < 30 * 60000L || now - weatherAsked < 60000) return;
        weatherAsked = now;
        final android.content.Context app = getApplicationContext();
        new Thread(new Runnable() {
            public void run() { WidgetProvider.refresh(app); }
        }).start();
    }

    @Override public void startActivityForResult(Intent intent, int code, Bundle options) {
        super.startActivityForResult(intent, code, options);
        // Uygulamanın kendi ekranları yana kayarak açılır
        if (intent.getComponent() != null && getPackageName().equals(intent.getComponent().getPackageName())) FxTransitions.forward(this);
    }

    private void setHud(final int state) {
        runOnUiThread(new Runnable() { public void run() { hud.setState(state); } });
    }

    private void pickImage() {
        if (busy) return;
        if (prefs.getString("key", "").isEmpty()) { answer("Görsel sormak için Ayarlar'dan API anahtarınızı girin."); return; }
        try { startActivityForResult(new Intent(Intent.ACTION_GET_CONTENT).setType("image/*"), IMAGE); }
        catch (Exception e) { answer("Görsel seçici bulunamadı."); }
    }

    private String encode(Uri uri) throws Exception {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        InputStream in = getContentResolver().openInputStream(uri);
        try { BitmapFactory.decodeStream(in, null, o); } finally { in.close(); }
        o.inSampleSize = 1;
        while (Math.max(o.outWidth, o.outHeight) / o.inSampleSize > 1600) o.inSampleSize *= 2;
        o.inJustDecodeBounds = false;
        in = getContentResolver().openInputStream(uri);
        Bitmap bmp;
        try { bmp = BitmapFactory.decodeStream(in, null, o); } finally { in.close(); }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        bmp.compress(Bitmap.CompressFormat.JPEG, 85, out);
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP);
    }

    private void ask(String question, Uri image) { ask(question, image, "image/jpeg"); }

    private String bytes(Uri uri) throws Exception {
        InputStream in = getContentResolver().openInputStream(uri);
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[65536];
            for (int n; (n = in.read(buf)) > 0;) out.write(buf, 0, n);
            return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP);
        } finally { in.close(); }
    }

    private void ask(String question, Uri image, String mime) { ask(question, image, mime, false); }

    /** Serbest cümle: yapay zekâ yanıt verebilir ya da uygulamanın eylemlerinden birini seçebilir. */
    private void askOrAct(String command) {
        ask(command, null, "image/jpeg", prefs.getBoolean("serbest", true) && persona != Persona.WRITER && persona != Persona.TRANSLATOR);
    }

    private void ask(final String question, final Uri image, final String mime, final boolean actions) {
        final boolean toList = listNext, plain = plainNext || listNext || mime.startsWith("audio");
        final boolean copy = copyNext || persona == Persona.WRITER && !plain;
        final boolean translated = persona == Persona.TRANSLATOR && !plain;
        final String role = plain ? "" : Persona.role(persona, prefs.getString("langName", "İngilizce"));
        final boolean chatty = !plain && persona != Persona.TRANSLATOR && persona != Persona.WRITER;
        final boolean aloud = byVoice || talking;
        final boolean rich = !aloud && !plain && persona != Persona.WRITER && persona != Persona.TRANSLATOR;
        final boolean again = retrying;
        final int mine = ++job;
        retrying = false;
        copyNext = false;
        plainNext = false;
        listNext = false;
        final String key = prefs.getString("key", "");
        final String model = prefs.getString("model", Gemini.DEFAULT_MODEL);
        final ArrayList<String[]> turns = new ArrayList<String[]>(history);
        if (again && turns.size() > 1) { turns.remove(turns.size() - 1); turns.remove(turns.size() - 1); }
        turns.add(new String[]{"user", question});
        final boolean home = prefs.getBoolean("ev", true) && !HomeApi.devices(prefs.getString("evCihazlar", "")).isEmpty();
        final boolean pc = !prefs.getString("pcAdres", "").trim().isEmpty();
        busy = true;
        showMode();
        hud.setState(FxState.THINKING);
        final long asked = System.currentTimeMillis();
        new Thread(new Runnable() {
            public void run() {
                String text = null, error = null;
                Gemini.Answer decision = null;
                try {
                    Gemini.role = role;
                    Gemini.chatty = chatty;
                    Gemini.spoken = aloud;
                    Gemini.rich = rich;
                    if (actions) {
                        long now = System.currentTimeMillis();
                        decision = Gemini.decide(Gemini.BASE, key, model, turns, Actions.tools(home, pc), Actions.instruction(now));
                        text = decision.text;
                    } else text = Gemini.ask(Gemini.BASE, key, model, turns,
                            image == null ? null : mime.startsWith("audio") ? bytes(image) : encode(image), mime);
                } catch (Gemini.ApiException e) { error = e.getMessage(); }
                catch (Exception e) { error = Gemini.explain(e, key); }
                catch (OutOfMemoryError e) { error = "Görsel çok büyük."; }
                final String reply = text, problem = error;
                final Gemini.Answer chosen = decision;
                runOnUiThread(new Runnable() {
                    public void run() {
                        if (isDestroyed() || mine != job) return;
                        busy = false;
                        hud.setState(FxState.IDLE);
                        if (chosen != null && chosen.action != null) { act(question, chosen); return; }
                        if (reply == null) { FxState.fail(); answer(problem); showStatus(); return; }
                        if (again) {
                            chat.dropAnswer();
                            if (history.size() > 1) { history.remove(history.size() - 1); history.remove(history.size() - 1); }
                        }
                        FxState.lastReplyMs = System.currentTimeMillis() - asked;
                        FxState.replies++;
                        hud.answered();
                        if (toList) {
                            String shopping = prefs.getString("shopping", "");
                            List<String> found = Persona.ingredients(reply);
                            for (String s : found) shopping = Info.add(shopping, s);
                            prefs.edit().putString("shopping", shopping).apply();
                            answer(found.size() + " malzeme alışveriş listesine eklendi.");
                            return;
                        }
                        history.add(new String[]{"user", question});
                        history.add(new String[]{"model", reply});
                        while (history.size() > 30) history.remove(0);
                        if (translated) speakIn(reply, prefs.getString("langCode", "en"));
                        else if (english()) say(reply); else answer(reply);
                        if (copy) {
                            ((android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE))
                                    .setPrimaryClip(android.content.ClipData.newPlainText("metin", reply));
                            append("Metin panoya kopyalandı.");
                        } else if (image == null) {
                            lastAsk = question;
                            chat.retry(true);
                        }
                    }
                });
            }
        }).start();
    }

    private void locate(boolean andShare) {
        share = andShare;
        if (locator.busy()) return;
        if (!locator.allowed()) { locator.ask(); return; }
        hud.setState(FxState.LOCATING);
        append("Konum aranıyor…");
        locator.get(new Locator.Callback() {
            public void found(Location l, boolean old) {
                hud.setState(FxState.IDLE);
                MainActivity.this.found(l, old);
            }
            public void failed(String reason) {
                hud.setState(FxState.IDLE);
                answer(reason);
            }
        });
    }

    private void found(final Location l, final boolean old) {
        new Thread(new Runnable() {
            public void run() {
                String address = null;
                try {
                    List<Address> list = new Geocoder(MainActivity.this, TR).getFromLocation(l.getLatitude(), l.getLongitude(), 1);
                    if (list != null && !list.isEmpty()) address = list.get(0).getAddressLine(0);
                } catch (Exception e) { /* adres servisi yoksa koordinat gösterilir */ }
                final String result = address;
                runOnUiThread(new Runnable() {
                    public void run() { if (!isDestroyed()) showLocation(l, result, old); }
                });
            }
        }).start();
    }

    private void showLocation(Location l, String address, boolean old) {
        final String point = String.format(Locale.US, "%.5f,%.5f", l.getLatitude(), l.getLongitude());
        final String link = "https://www.google.com/maps/search/?api=1&query=" + point;
        String where = address != null ? address : point;
        String note = (old ? "Son bilinen konumunuz" : "Konumunuz") + ": " + where;
        answer(note);
        append("Koordinat: " + point + " (±" + Math.round(l.getAccuracy()) + " m)");
        final String message = note + "\n" + link;
        if (share) {
            share = false;
            shareText(message);
            return;
        }
        if (!resumed) return;
        new AlertDialog.Builder(this).setTitle("Konum").setMessage(where)
                .setPositiveButton("Haritada aç", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) { open(web(link), "Harita açılıyor."); }
                })
                .setNeutralButton("Paylaş", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) { shareText(message); }
                })
                .setNegativeButton("Kapat", null).show();
    }

    private void shareText(String text) {
        Intent send = new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text);
        try { startActivity(Intent.createChooser(send, "Konumu paylaş")); }
        catch (Exception e) { answer("Paylaşacak bir uygulama bulunamadı."); }
    }

    private static final int NOTIFY = 61;

    @Override public void onRequestPermissionsResult(int request, String[] permissions, int[] results) {
        if (request == BRIEF_CALENDAR) {
            brief(); // izin verilmese de özetin kalanı okunur
            return;
        }
        if (request == NOTIFY) {
            if (results.length > 0 && results[0] != PackageManager.PERMISSION_GRANTED)
                answer("Bildirim izni verilmedi; hatırlatma zamanı geldiğinde bildirim göremezsiniz.");
            else exactPermission();
            return;
        }
        if (request == PHONE && results.length > 0) {
            Brain.Reply waiting = pendingPermission;
            pendingPermission = null;
            if (results[0] != PackageManager.PERMISSION_GRANTED) answer("İzin verilmedi. Telefonun uygulama ayarlarından açabilirsiniz.");
            else if (waiting != null) withPermission(waiting);
            return;
        }
        if (request == MIC && results.length > 0) {
            if (results[0] == PackageManager.PERMISSION_GRANTED) listen();
            else answer("Mikrofon izni verilmedi. İzni telefonun uygulama ayarlarından açabilirsiniz.");
            return;
        }
        if (request != Locator.PERMISSION || results.length == 0) return;
        if (locator.allowed()) locate(share);
        else answer("Konum izni verilmedi. İzni telefonun uygulama ayarlarından açabilirsiniz.");
    }

    private boolean openApp(String name) {
        PackageManager pm = getPackageManager();
        Intent main = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        for (ResolveInfo info : pm.queryIntentActivities(main, 0)) {
            if (info.loadLabel(pm).toString().toLowerCase(TR).equals(name)) {
                Intent launch = pm.getLaunchIntentForPackage(info.activityInfo.packageName);
                if (launch == null) continue;
                open(launch, name + " açılıyor.");
                return true;
            }
        }
        return false;
    }

    private void simulate(int mode) {
        startActivity(new Intent(this, SimActivity.class).putExtra("mode", mode));
    }

    private void weather(String city, int tab) {
        startActivity(new Intent(this, WeatherActivity.class).putExtra("city", city).putExtra("tab", tab));
    }

    private void tile(int kind) {
        switch (kind) {
            case TileView.WEATHER: weather("", 0); break;
            case TileView.LOCATION: locate(false); break;
            case TileView.SHARE: locate(true); break;
            case TileView.SIM: simulate(0); break;
            case TileView.IMAGE: pickImage(); break;
            case TileView.CAMERA: camera(); break;
            case TileView.VOICE: voiceSettings(); break;
            case TileView.THEME: themes(); break;
            case TileView.NOTES:
                if (Notes.enabled(this)) startActivity(new Intent(this, NotesActivity.class));
                else answer("Notlar özelliği ayarlardan kapalı.");
                break;
            case TileView.MONEY: if (!busy) { byVoice = false; run("döviz"); } break;
            case TileView.PRAYER: if (!busy) { byVoice = false; run("namaz vakitleri"); } break;
            case TileView.NEWS: if (!busy) { byVoice = false; run("haberler"); } break;
            case TileView.SHOP: startActivity(new Intent(this, ShoppingActivity.class)); break;
            case TileView.TALK: talk(true); break;
            case TileView.MODELS: models(); break;
            case TileView.RECORD: record(); break;
            case TileView.SCAN: scan(); break;
            case TileView.WALL: wallpaper(); break;
            default: settings();
        }
    }

    private Button button(String text, View.OnClickListener l) {
        Button b = new Button(this);
        b.setText(text);
        b.setOnClickListener(l);
        return b;
    }

    private LinearLayout form() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(8), dp(20), 0);
        return box;
    }

    private void dialog(String title, String message, View view, DialogInterface.OnClickListener save) {
        ScrollView sv = new ScrollView(this);
        sv.addView(view);
        new AlertDialog.Builder(this).setTitle(title).setMessage(message).setView(sv)
                .setPositiveButton("Kaydet", save).setNegativeButton("Vazgeç", null).show();
    }

    private CheckBox check(LinearLayout box, String text, String key, boolean fallback) {
        CheckBox c = new CheckBox(this);
        c.setText(text);
        c.setChecked(prefs.getBoolean(key, fallback));
        box.addView(c);
        return c;
    }

    private EditText field(LinearLayout box, String hint, String value) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setSingleLine(true);
        e.setText(value);
        box.addView(e);
        return e;
    }

    private SeekBar slider(LinearLayout box, String name, float value) {
        TextView t = new TextView(this);
        t.setText(name);
        box.addView(t);
        SeekBar s = new SeekBar(this);
        s.setMax(15);
        s.setProgress(Math.round((value - .5f) * 10));
        box.addView(s);
        return s;
    }

    private void voiceSettings() {
        LinearLayout box = form();
        final CheckBox voice = check(box, "Sesli yanıt", "voice", true);
        final CheckBox loop = check(box, "Sürekli sohbet (yanıttan sonra tekrar dinle)", "loop", false);
        final CheckBox sfx = check(box, "Dinleme bip sesi", "sfx", true);
        final SeekBar rate = slider(box, "Konuşma hızı", prefs.getFloat("rate", 1f));
        final SeekBar pitch = slider(box, "Ses tonu", prefs.getFloat("pitch", 1f));
        final List<String> names = ttsReady ? Voices.turkish(tts) : new ArrayList<String>();
        List<String> shown = new ArrayList<String>();
        shown.add("Varsayılan ses");
        for (int i = 0; i < names.size(); i++) shown.add("Türkçe ses " + (i + 1));
        final Spinner spinner = new Spinner(this);
        spinner.setAdapter(new ArrayAdapter<String>(this, android.R.layout.simple_spinner_dropdown_item, shown));
        spinner.setSelection(names.indexOf(prefs.getString("voiceName", "")) + 1);
        box.addView(spinner);
        final Runnable store = new Runnable() {
            public void run() {
                int i = spinner.getSelectedItemPosition();
                prefs.edit().putFloat("rate", .5f + rate.getProgress() * .1f)
                        .putFloat("pitch", .5f + pitch.getProgress() * .1f)
                        .putString("voiceName", i > 0 ? names.get(i - 1) : "").apply();
                if (ttsReady) Voices.apply(tts, prefs);
            }
        };
        box.addView(button("Sesi dene", new View.OnClickListener() {
            public void onClick(View v) {
                float r = prefs.getFloat("rate", 1f), p = prefs.getFloat("pitch", 1f);
                String n = prefs.getString("voiceName", "");
                store.run();
                byVoice = false;
                if (ttsReady) tts.speak("Merhaba, ben Yıldız.", TextToSpeech.QUEUE_FLUSH, null, "test");
                prefs.edit().putFloat("rate", r).putFloat("pitch", p).putString("voiceName", n).apply();
            }
        }));
        dialog("Ses ayarları", null, box, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) {
                prefs.edit().putBoolean("voice", voice.isChecked()).putBoolean("loop", loop.isChecked())
                        .putBoolean("sfx", sfx.isChecked()).apply();
                store.run();
                if (!voice.isChecked() && tts != null) tts.stop();
            }
        });
    }

    private void themes() {
        startActivity(new Intent(this, ThemeActivity.class));
    }

    private void setThemeIndex(int i) {
        prefs.edit().putInt("theme", i).apply();
        recreate();
    }

    private void settings() {
        if (mic.listening()) stopMic();
        startActivity(new Intent(this, SettingsActivity.class));
    }

    static void clearChat() {
        history.clear();
        ChatView.reset();
        stale = true;
    }

    private static final int BRIEF_CALENDAR = 62;

    private void briefing() {
        // Takvim izni yalnızca özet istendiğinde sorulur
        if (!Google.connected(this) && Summary.calendar(this) && !Summary.canReadCalendar(this)) {
            requestPermissions(new String[]{Manifest.permission.READ_CALENDAR}, BRIEF_CALENDAR);
            return;
        }
        brief();
    }

    private void brief() {
        StringBuilder s = new StringBuilder("Günaydın! Bugün " + new SimpleDateFormat("d MMMM EEEE", TR).format(new Date())
                + ", saat " + new SimpleDateFormat("HH:mm", TR).format(new Date()) + ". ");
        BatteryManager bm = (BatteryManager) getSystemService(BATTERY_SERVICE);
        s.append("Pil yüzde ").append(bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)).append(". ");
        String notes = Notes.enabled(this) ? Notes.text(this, Notes.NOTES) : "";
        if (!notes.isEmpty()) s.append("Notlarınız:\n").append(notes);
        final String start = s.toString();
        busy = true;
        final int mine = ++job;
        hud.setState(FxState.THINKING);
        new Thread(new Runnable() {
            public void run() {
                final String extras = Summary.extras(MainActivity.this); // Google açıksa ağ kullanır
                String text = prefs.contains("lat") ? "Hava durumu alınamadı." : "Hava durumunu eklemek için Hava bölümünü bir kez açın.";
                if (prefs.contains("lat")) try {
                    text = Weather.fetch(Double.parseDouble(prefs.getString("lat", "0")),
                            Double.parseDouble(prefs.getString("lon", "0")), prefs.getString("place", "")).summary(0);
                } catch (Exception e) { /* yukarıdaki ileti kullanılır */ }
                final String w = text;
                runOnUiThread(new Runnable() {
                    public void run() {
                        if (isDestroyed() || mine != job) return;
                        busy = false;
                        hud.setState(FxState.IDLE);
                        answer(start + extras + "\n" + w);
                    }
                });
            }
        }).start();
    }

    private interface Job { String run() throws Exception; }

    /** Ağ işini arka planda yapar, sonucu yanıt olarak yazar. */
    private void fetch(final Job job) {
        if (busy) return;
        busy = true;
        final int mine = ++this.job;
        hud.setState(FxState.THINKING);
        new Thread(new Runnable() {
            public void run() {
                String text;
                try { text = job.run(); }
                catch (Exception e) { text = "Bilgi alınamadı. İnternet bağlantısını kontrol edin.\n[" + e.getClass().getSimpleName() + ": " + e.getMessage() + "]"; }
                final String done = text;
                runOnUiThread(new Runnable() {
                    public void run() {
                        if (isDestroyed() || mine != MainActivity.this.job) return;
                        busy = false;
                        hud.setState(FxState.IDLE);
                        answer(done);
                    }
                });
            }
        }).start();
    }

    private void money(String request) {
        final String[] part = request.split(" ");
        fetch(new Job() {
            public String run() throws Exception {
                String json;
                try { json = Net.get(Info.RATES_URL); }
                catch (java.io.IOException e) { json = Net.get(Info.RATES_BACKUP); }
                final String text = Info.rates(json, part[0], Math.max(0.01, Double.parseDouble(part[1])));
                runOnUiThread(new Runnable() {
                    public void run() {
                        if (!isDestroyed()) {
                            rateCard.show(Info.rateLines(text), prefs, resumed && prefs.getBoolean("fx", true) && Fx.on(Fx.COUNTER));
                            FxBubble.show(screen, "💱 Döviz bilgisi güncellendi");
                        }
                    }
                });
                return text;
            }
        });
    }

    private void prayers() {
        if (!prefs.contains("lat")) { answer("Namaz vakitleri için önce Hava bölümünü bir kez açıp konumunuzu belirleyin."); return; }
        fetch(new Job() {
            public String run() throws Exception {
                Calendar now = Calendar.getInstance();
                return Info.prayerText(Prayer.today(MainActivity.this),
                        now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE), prefs.getString("place", ""))
                        + "\nKaynak: AlAdhan (Diyanet yöntemi). Resmî takvimden birkaç dakika farklı olabilir.";
            }
        });
    }

    private void news() {
        fetch(new Job() {
            public String run() throws Exception {
                List<String> heads = Info.headlines(Net.get(Info.NEWS_URL), 5);
                if (heads.isEmpty()) return "Haber başlığı bulunamadı.";
                runOnUiThread(new Runnable() {
                    public void run() { if (!isDestroyed()) FxBubble.show(screen, "📰 Yeni haber başlıkları geldi"); }
                });
                StringBuilder s = new StringBuilder("Son dakika (TRT Haber):\n");
                for (int i = 0; i < heads.size(); i++) s.append(i + 1).append(". ").append(heads.get(i)).append('\n');
                return s.toString().trim();
            }
        });
    }

    private void record() {
        if (busy) return;
        if (prefs.getString("key", "").isEmpty()) { answer("Kayıt özeti için Ayarlar'dan API anahtarınızı girin."); return; }
        if (mic.listening()) stopMic();
        wakeMic.cancel();
        if (tts != null) tts.stop();
        byVoice = false;
        startActivityForResult(new Intent(this, RecordActivity.class), SOUND);
    }

    private void scan() {
        camera();
        Toast.makeText(this, "Belgeyi çekin, sonra \"Metni çıkar\"a basın.", Toast.LENGTH_LONG).show();
    }

    private void wallpaper() {
        byVoice = false;
        try {
            startActivity(new Intent("android.service.wallpaper.CHANGE_LIVE_WALLPAPER").putExtra(
                    "android.service.wallpaper.extra.LIVE_WALLPAPER_COMPONENT",
                    new android.content.ComponentName(this, LiveWallpaper.class)));
        } catch (Exception e) {
            try { startActivity(new Intent("android.service.wallpaper.LIVE_WALLPAPER_CHOOSER")); }
            catch (Exception other) { answer("Bu telefon canlı duvar kâğıdını desteklemiyor."); }
        }
    }

    /** Kesintisiz sohbet: yalnızca çekirdek ve konuşma görünür, her yanıttan sonra yeniden dinler. */
    private void talk(boolean on) {
        if (on && !talking) caption.setText(prefs.getString("key", "").isEmpty() ? "Serbest sohbet için Ayarlar'dan API anahtarı girin. Komutlar anahtarsız da çalışır." : "");
        talking = on;
        if (on) {
            exploring = false;
            hideKeyboard();
            getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            showMode();
            if (!busy && !mic.listening()) listen();
        } else {
            getWindow().clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            if (mic.listening()) stopMic();
            hush();
            byVoice = false;
            if (!busy) hud.setState(FxState.IDLE);
            showMode();
            chat.end(true);
        }
    }

    @Override public void onBackPressed() {
        if (FxOrbitMenu.close() || NexusMenu.close() || shell.closeDrawers()) return;
        if (talking) talk(false);
        else if (exploring) explore(false);
        else super.onBackPressed();
    }

    private void media(int action) {
        int[] keys = {KeyEvent.KEYCODE_MEDIA_PAUSE, KeyEvent.KEYCODE_MEDIA_PLAY, KeyEvent.KEYCODE_MEDIA_NEXT, KeyEvent.KEYCODE_MEDIA_PREVIOUS};
        AudioManager am = (AudioManager) getSystemService(AUDIO_SERVICE);
        am.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, keys[action]));
        am.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, keys[action]));
        byVoice = false;
        append("Asistan: Müzik komutu gönderildi.");
    }

    private void beep() {
        if (!prefs.getBoolean("sfx", true) || sound != null && !sound.allowed()) return;
        try {
            if (tone == null) tone = new ToneGenerator(AudioManager.STREAM_MUSIC, 45);
            tone.startTone(ToneGenerator.TONE_PROP_BEEP, 90);
        } catch (RuntimeException e) { /* ses aygıtı meşgul */ }
    }

    private void torch(boolean on) {
        try {
            CameraManager cm = (CameraManager) getSystemService(CAMERA_SERVICE);
            for (String id : cm.getCameraIdList()) {
                if (Boolean.TRUE.equals(cm.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE))) {
                    cm.setTorchMode(id, on);
                    answer(on ? "Fener açıldı." : "Fener kapatıldı.");
                    return;
                }
            }
            answer("Bu telefonda fener yok.");
        } catch (Exception e) { answer("Fener şu anda kullanılamıyor."); }
    }

    private void listen() {
        if (mic.listening()) { byVoice = false; stopMic(); return; }
        wakeMic.cancel();
        if (tts != null) tts.stop();
        WakeService.hold("ana", true);
        if (!SpeechRecognizer.isRecognitionAvailable(this)) { listenWithDialog(); return; }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, MIC);
            return;
        }
        beep();
        hud.setState(FxState.LISTENING);
        if (exploring) explore(false);
        input.setHint("Dinliyorum…");
        if (talking) caption.setText("");
        try {
            mic.start(this, english() ? "en-US" : "tr-TR", new Mic.Callback() {
                public void level(float level) {
                    FxState.level = level;
                    composer.mic.set(true, level);
                    voiceMic.set(true, level);
                }
                public void partial(String text) { input.setHint(text); if (talking) caption.setText(text); }
                public void done(String text) {
                    stopMic();
                    if (!busy) { byVoice = true; run(text); }
                }
                public void failed(String reason) {
                    stopMic();
                    byVoice = false;
                    append(reason);
                }
            });
        } catch (RuntimeException e) {
            stopMic();
            listenWithDialog();
        }
    }

    private void stopMic() {
        mic.cancel();
        WakeService.hold("ana", false);
        FxState.level = -1;
        hud.setState(FxState.IDLE);
        input.setHint("Mesajınızı yazın…");
    }

    private void listenWithDialog() {
        Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, english() ? "en-US" : "tr-TR");
        try { beep(); startActivityForResult(i, VOICE); hud.setState(FxState.LISTENING); }
        catch (Exception e) { answer("Bu telefonda ses tanıma bulunamadı. Google uygulamasını kontrol edin."); }
    }

    private void camera() {
        if (mic.listening()) stopMic();
        byVoice = false;
        if (tts != null) tts.stop();
        startActivityForResult(new Intent(this, CameraActivity.class), PHOTO);
    }

    @Override protected void onActivityResult(int request, int result, Intent data) {
        hud.setState(FxState.IDLE);
        if (request == IMAGE && result == RESULT_OK && data != null && data.getData() != null) {
            String q = input.getText().toString().trim();
            if (q.isEmpty()) q = "Bu görselde ne var? Kısaca açıkla.";
            input.setText("");
            byVoice = false;
            append("Siz: [görsel] " + q);
            ask(q, data.getData());
            return;
        }
        if (request == SOUND && result == RESULT_OK && data != null && data.getStringExtra("path") != null) {
            if (busy) return;
            append("Siz: 🎙 Ses kaydını özetle");
            ask("Bu ses kaydını Türkçe özetle: ana konular, alınan kararlar ve yapılacaklar. Konuşma duyulmuyorsa bunu söyle; uydurma.",
                    Uri.fromFile(new File(data.getStringExtra("path"))), "audio/aac");
            return;
        }
        if (request == PHOTO && result == RESULT_OK && data != null && data.getStringExtra("path") != null) {
            if (prefs.getString("key", "").isEmpty()) { answer("Fotoğraf sormak için Ayarlar'dan API anahtarınızı girin."); return; }
            if (busy) return;
            String q = input.getText().toString().trim();
            copyNext = data.getBooleanExtra("ocr", false);
            plainNext = copyNext || data.getBooleanExtra("translate", false);
            if (copyNext) q = "Bu fotoğraftaki tüm yazıyı olduğu gibi çıkar. Yalnızca metni yaz, açıklama ekleme. Yazı yoksa 'Yazı bulunamadı' de.";
            if (data.getBooleanExtra("translate", false))
                q = "Bu fotoğraftaki tüm yazıları Türkçeye çevir. Yazı yoksa bunu söyle.";
            if (q.isEmpty()) q = "Bu fotoğrafta ne var? Kısaca açıkla.";
            input.setText("");
            append("Siz: 📷 " + q);
            ask(q, Uri.fromFile(new File(data.getStringExtra("path"))));
            return;
        }
        if (request != VOICE || result != RESULT_OK || data == null) return;
        ArrayList<String> words = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
        if (words != null && !words.isEmpty() && !busy) { byVoice = true; run(words.get(0)); }
    }

    private void run(String command) {
        exploring = false;
        hush();
        append("Siz: " + command);
        overlay.wave();
        if (english()) { runEnglish(command); return; }
        if (persona == Persona.TITAN) { // zincir komut: "… ve sonra …"
            String[] parts = command.split("(?iu)\\s+ve sonra\\s+");
            if (parts.length > 1) {
                chain.clear();
                for (int i = 1; i < parts.length && i < 4; i++) chain.add(parts[i]);
                command = parts[0];
                handler.removeCallbacks(chainStep);
                handler.postDelayed(chainStep, 1200);
            }
        }
        if (pendingHome != null) {
            HomeApi.Command waiting = pendingHome;
            pendingHome = null;
            if (System.currentTimeMillis() - askedHome < 30000) {
                if (HomeApi.confirmed(command)) home(waiting);
                else answer("Onaylanmadı, işlem yapılmadı.");
                return;
            }
        }
        if (pendingAction != null) {
            Runnable waiting = pendingAction;
            closeConfirm();
            if (System.currentTimeMillis() - askedAction < 30000) {
                if (HomeApi.confirmed(command)) waiting.run();
                else answer("Onaylanmadı, işlem yapılmadı.");
                return;
            }
        }
        if (pendingReminder != null) {
            String first = pendingReminder;
            pendingReminder = null;
            if (System.currentTimeMillis() - askedReminder < 120000 && ReminderParser.isAnswer(command)) {
                remind(first + " " + command);
                return;
            }
        }
        Brain.Reply r = Brain.handle(command);
        // Çevirmen modelinde söylenen her şey çevrilir; yalnızca model değiştirme ve durdurma komutları çalışır
        if (persona == Persona.TRANSLATOR && r.type != Brain.Type.PERSONA && r.type != Brain.Type.STOP
                && r.type != Brain.Type.REPEAT && r.type != Brain.Type.TALK && r.type != Brain.Type.TRANSLATE) {
            if (prefs.getString("key", "").isEmpty()) answer("Çeviri için Ayarlar'dan API anahtarınızı girin.");
            else ask(command, null);
            return;
        }
        final PcLink.Command pc = PcLink.match(command);
        if (pc != null) { computer(pc); return; }
        if (prefs.getBoolean("ev", true)) {
            HomeApi.Command device = HomeApi.match(command, HomeApi.devices(prefs.getString("evCihazlar", "")));
            if (device != null) { device(device); return; }
        }
        // Sabit kalıp isteği anladı ama saati ya da süreyi okuyamadı
        if (r.unclear && !prefs.getString("key", "").isEmpty() && prefs.getBoolean("serbest", true)
                && persona != Persona.WRITER) { askOrAct(command); return; }
        if (r.type == Brain.Type.APP && !prefs.getString("key", "").isEmpty()) {
            if (!openApp(r.text)) askOrAct(command);
            return;
        }
        // Anahtar varsa sohbeti yapay zekâ sürdürür; yoksa hazır karşılık
        if (r.type == Brain.Type.SMALLTALK && !prefs.getString("key", "").isEmpty()) { askOrAct(command); return; }
        perform(r);
    }

    private void computer(final PcLink.Command pc) {
        new Thread(new Runnable() {
            public void run() {
                final String said = PcLink.send(prefs.getString("pcAdres", ""), 8756, prefs.getString("pcKod", ""), pc);
                runOnUiThread(new Runnable() { public void run() { answer(said); } });
            }
        }).start();
    }

    /** Kilit, alarm gibi güvenlik cihazlarında önce onay ister. */
    private void device(HomeApi.Command device) {
        if (!device.security) { home(device); return; }
        pendingHome = device;
        askedHome = System.currentTimeMillis();
        answer(device.device.name + (device.on ? " açılacak." : " kapatılacak.") + " Onaylıyorsanız \"onaylıyorum\" deyin.");
    }

    /** Yapay zekânın seçtiği eylemi denetler, gerekiyorsa onaylatır ve çalıştırır. Sonuç Gemini'ye gönderilmez. */
    private void act(String command, Gemini.Answer chosen) {
        final Actions.Call call = Actions.resolve(chosen.action, chosen.args, System.currentTimeMillis());
        if (!resumed) { append("Asistan: Ekrandan ayrıldığınız için işlem yapılmadı."); return; }
        if (chosen.others > 0) append("Tek seferde bir işlem yapabiliyorum; diğerlerini ayrıca söyleyin.");
        if (call.problem != null) { answer(call.problem); return; }
        if (call.pc != null) { computer(call.pc); return; }
        if (call.home != null) {
            HomeApi.Command device = HomeApi.match(call.home, HomeApi.devices(prefs.getString("evCihazlar", "")));
            if (device == null) answer("Bu cihazı akıllı ev listenizde bulamadım.");
            else device(device);
            return;
        }
        if (call.reminder != null) {
            if (!Reminders.enabled(this)) answer("Hatırlatıcılar ayarlardan kapalı.");
            else if (call.reminder.question != null) question(command, call.reminder.question);
            else confirmReminder(call.reminder);
            return;
        }
        if (call.confirm == null) { performChosen(call); return; }
        confirm(call.confirm, "Onayla", new Runnable() { public void run() { performChosen(call); } });
    }

    private void performChosen(Actions.Call call) {
        Brain.Reply r = call.reply;
        if (r.type == Brain.Type.ADD_EVENT) insertEvent(r.text, call.when);
        else if (r.type == Brain.Type.NOTE_CLEAR && Notes.enabled(this)) clearNotes();
        else if (r.type == Brain.Type.SHOP_CLEAR) clearShopping();
        else if (r.type == Brain.Type.SHOP_ADD) {
            String shopping = prefs.getString("shopping", "");
            for (String item : r.text.split(",")) shopping = Info.add(shopping, item);
            prefs.edit().putString("shopping", shopping).apply();
            answer(r.text + " listeye eklendi.");
        } else perform(r);
    }

    /** İşlem, düğmeye basılınca ya da 30 saniye içinde "onaylıyorum" denince çalışır. */
    private void confirm(String question, String button, final Runnable action) {
        closeConfirm();
        pendingAction = action;
        askedAction = System.currentTimeMillis();
        actionDialog = new AlertDialog.Builder(this).setMessage(question)
                .setPositiveButton(button, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        if (pendingAction != action) return;
                        closeConfirm();
                        if (mic.listening()) stopMic();
                        action.run();
                    }
                })
                .setNegativeButton("Vazgeç", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) { d.cancel(); }
                })
                .setOnCancelListener(new DialogInterface.OnCancelListener() {
                    public void onCancel(DialogInterface d) {
                        if (pendingAction != action) return;
                        closeConfirm();
                        if (mic.listening()) stopMic();
                        append("Asistan: Vazgeçildi, işlem yapılmadı.");
                    }
                }).show();
        answer(question + " Onaylıyorsanız \"onaylıyorum\" deyin.");
    }

    private void closeConfirm() {
        AlertDialog open = actionDialog;
        pendingAction = null;
        actionDialog = null;
        if (open != null) open.dismiss();
    }

    private void clearNotes() {
        Notes.clear(this, Notes.NOTES);
        answer("Notlar silindi.");
    }

    private void clearShopping() {
        prefs.edit().remove("shopping").apply();
        answer("Liste temizlendi.");
    }

    private void perform(Brain.Reply r) {
        switch (r.type) {
            case TIME: answer("Saat " + new SimpleDateFormat("HH:mm", TR).format(new Date())); break;
            case DATE: answer("Bugün " + new SimpleDateFormat("d MMMM yyyy, EEEE", TR).format(new Date())); break;
            case ALARM:
                open(new Intent(AlarmClock.ACTION_SET_ALARM)
                        .putExtra(AlarmClock.EXTRA_HOUR, r.hour)
                        .putExtra(AlarmClock.EXTRA_MINUTES, r.minute), r.text);
                break;
            case YOUTUBE:
                open(web(r.text.isEmpty() ? "https://www.youtube.com"
                        : "https://www.youtube.com/results?search_query=" + Uri.encode(r.text)), "YouTube açılıyor.");
                break;
            case MAPS:
                open(web("https://www.google.com/maps/search/?api=1&query=" + Uri.encode(r.text)), "Harita açılıyor.");
                break;
            case SEARCH:
                open(web("https://www.google.com/search?q=" + Uri.encode(r.text)), "İnternette arıyorum.");
                break;
            case TIMER:
                open(new Intent(AlarmClock.ACTION_SET_TIMER).putExtra(AlarmClock.EXTRA_LENGTH, r.hour), r.text);
                break;
            case TORCH_ON: torch(true); break;
            case TORCH_OFF: torch(false); break;
            case DIAL: open(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(r.text))), "Numara hazır."); break;
            case CAMERA: camera(); break;
            case BATTERY:
                BatteryManager bm = (BatteryManager) getSystemService(BATTERY_SERVICE);
                answer("Pil yüzde " + bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY));
                break;
            case NOTE_ADD: case NOTE_LIST: case NOTE_CLEAR: case NOTE_OPEN: case TODO_ADD: case TODO_LIST:
                notes(r);
                break;
            case SIM: answer(r.text); simulate(r.hour); break;
            case UPDATE: Updater.check(this, Updater.address(prefs), true); break;
            case APP:
                if (!openApp(r.text)) answer("Bu adda bir uygulama bulamadım.");
                break;
            case AI:
                if (!prefs.getString("key", "").isEmpty()) askOrAct(r.text);
                else open(web("https://www.google.com/search?q=" + Uri.encode(r.text)), "Anahtar girilmediği için internette arıyorum.");
                break;
            case LOCATION: locate(r.hour == 1); break;
            case WEATHER: append("Asistan: Hava durumu açılıyor."); byVoice = false; weather(r.text, r.hour); break;
            case THEME: if (r.hour < 0) themes(); else setThemeIndex(r.hour); break;
            case VOLUME:
                AudioManager am = (AudioManager) getSystemService(AUDIO_SERVICE);
                am.adjustStreamVolume(AudioManager.STREAM_MUSIC,
                        r.hour > 0 ? AudioManager.ADJUST_RAISE : AudioManager.ADJUST_LOWER, AudioManager.FLAG_SHOW_UI);
                answer(r.hour > 0 ? "Ses açıldı." : "Ses kısıldı.");
                break;
            case RATE:
                prefs.edit().putFloat("rate", Math.max(.5f, Math.min(2f, prefs.getFloat("rate", 1f) + r.hour * .2f))).apply();
                if (ttsReady) Voices.apply(tts, prefs);
                answer("Konuşma hızı ayarlandı.");
                break;
            case STOP: byVoice = false; if (tts != null) tts.stop(); hud.setState(FxState.IDLE); break;
            case REPEAT: answer(lastAnswer.isEmpty() ? "Henüz bir yanıt vermedim." : lastAnswer); break;
            case MEDIA: media(r.hour); break;
            case MONEY: money(r.text); break;
            case PRAYER: prayers(); break;
            case NEWS: news(); break;
            case SHOP_ADD:
                prefs.edit().putString("shopping", Info.add(prefs.getString("shopping", ""), r.text)).apply();
                answer(r.text + " listeye eklendi.");
                break;
            case SHOP_LIST:
                String list = Info.readable(prefs.getString("shopping", ""));
                answer(list.isEmpty() ? "Alışveriş listeniz boş." : "Alınacaklar:\n" + list);
                startActivity(new Intent(this, ShoppingActivity.class));
                break;
            case SHOP_CLEAR:
                new AlertDialog.Builder(this).setMessage("Alışveriş listesi silinsin mi?")
                        .setPositiveButton("Sil", new DialogInterface.OnClickListener() {
                            public void onClick(DialogInterface d, int w) {
                                clearShopping();
                            }
                        }).setNegativeButton("Vazgeç", null).show();
                break;
            case TALK: talk(true); break;
            case PERSONA:
                if (r.hour < 0) { models(); break; }
                prefs.edit().putInt("persona", r.hour).apply();
                applyPersona();
                answer(Persona.get(r.hour).name + " modeli hazır.");
                if (PersonaArt.style(r.hour) > 0) startActivity(new Intent(this, PersonaIntroActivity.class));
                break;
            case REPORT: answer(report()); break;
            case RECORD: record(); break;
            case SCAN: scan(); break;
            case WALLPAPER: wallpaper(); break;
            case BRIEF: briefing(); break;
            case TRANSLATE: translator(r.text); break;
            case MAIL:
                if (Google.connected(this)) { google(-1); break; }
                answer(MailListener.enabled(this) ? MailListener.summary(this) : "E-posta özeti kapalı. Ayarlar'dan açabilirsiniz.");
                break;
            case HISTORY: startActivity(new Intent(this, HistoryActivity.class)); break;
            case AGENDA:
                if (Google.connected(this)) google(r.hour);
                else withPermission(r);
                break;
            case CALL_CONTACT: case MESSAGE: withPermission(r); break;
            case ADD_EVENT: addEvent(r); break;
            case REMIND: remind(r.text); break;
            case REMIND_LIST: reminderList(); break;
            default: answer(r.text);
        }
    }

    /** day < 0: e-posta; değilse o günün takvimi. */
    private void google(final int day) {
        new Thread(new Runnable() {
            public void run() {
                final String said = day < 0 ? Google.mail(MainActivity.this) : Google.agenda(MainActivity.this, day);
                runOnUiThread(new Runnable() { public void run() { answer(said); } });
            }
        }).start();
    }

    private void notes(Brain.Reply r) {
        if (!Notes.enabled(this)) { answer("Notlar özelliği ayarlardan kapalı."); return; }
        switch (r.type) {
            case NOTE_ADD: Notes.add(this, Notes.NOTES, r.text); answer("Not alındı."); break;
            case TODO_ADD: Notes.add(this, Notes.TODOS, r.text); answer(r.text + " yapılacaklara eklendi."); break;
            case NOTE_LIST:
                String notes = Notes.text(this, Notes.NOTES);
                answer(notes.isEmpty() ? "Hiç notunuz yok." : "Notlarınız:\n" + notes);
                break;
            case TODO_LIST:
                String todos = Notes.text(this, Notes.TODOS);
                answer(todos.isEmpty() ? "Yapılacak bir şeyiniz yok." : "Yapılacaklar:\n" + todos);
                break;
            case NOTE_OPEN: startActivity(new Intent(this, NotesActivity.class)); break;
            default:
                new AlertDialog.Builder(this).setMessage("Tüm notlar silinsin mi?")
                        .setPositiveButton("Sil", new DialogInterface.OnClickListener() {
                            public void onClick(DialogInterface d, int w) {
                                clearNotes();
                            }
                        }).setNegativeButton("Vazgeç", null).show();
        }
    }

    private void home(final HomeApi.Command command) {
        final String base = HomeApi.base(prefs.getString("evAdres", ""));
        final String token = prefs.getString("evAnahtar", "");
        if (base == null || token.isEmpty()) { answer("Ayarlar'daki Akıllı ev bölümünden adresi ve erişim anahtarını girin."); return; }
        fetch(new Job() {
            public String run() {
                try {
                    HomeApi.send(base, token, "/api/services/" + command.domain + "/" + command.service,
                            "{\"entity_id\":\"" + command.device.entity + "\"}");
                } catch (java.io.IOException e) { return command.device.name + " için komut gönderilemedi: " + e.getMessage(); }
                return "Komut gönderildi: " + command.device.name + (command.on ? " aç." : " kapat.");
            }
        });
    }

    private void translator(String language) {
        if (!prefs.getBoolean("ceviri", true)) { answer("Çeviri modu ayarlardan kapalı."); return; }
        if (mic.listening()) stopMic();
        wakeMic.cancel();
        if (tts != null) tts.stop();
        byVoice = false;
        if (!language.isEmpty() && Translation.index(language) < 0)
            Toast.makeText(this, "Bu dil listede yok; ekrandan seçebilirsiniz.", Toast.LENGTH_LONG).show();
        startActivity(new Intent(this, TranslateActivity.class).putExtra("dil", language));
    }

    private void reminderList() {
        if (!Reminders.enabled(this)) { answer("Hatırlatıcılar ayarlardan kapalı."); return; }
        StringBuilder b = new StringBuilder();
        for (Reminders.Item i : Reminders.all(this)) b.append("• ").append(i.text).append(": ").append(ReminderParser.describe(i.when, i.days)).append('\n');
        answer(b.length() == 0 ? "Kurulu hatırlatıcınız yok." : "Hatırlatıcılarınız:\n" + b);
        startActivity(new Intent(this, RemindersActivity.class));
    }

    private void remind(String command) {
        if (!Reminders.enabled(this)) { answer("Hatırlatıcılar ayarlardan kapalı."); return; }
        ReminderParser.Result r = ReminderParser.parse(command, System.currentTimeMillis());
        if (r == null) { remindWithAi(command); return; }
        if (r.question != null) { question(command, r.question); return; }
        setReminder(r);
    }

    private void question(String command, String text) {
        pendingReminder = command;
        askedReminder = System.currentTimeMillis();
        answer(text);
    }

    /** Cihazda çözülemeyen tarih için yalnızca bu cümle Gemini'ye gönderilir; sonuç onaylatılır. */
    private void remindWithAi(final String command) {
        final String key = prefs.getString("key", "");
        final String model = prefs.getString("model", Gemini.DEFAULT_MODEL);
        if (key.isEmpty()) { answer("Bu tarihi anlayamadım. Örnek: yarın saat 9'da hatırlat."); return; }
        if (busy) return;
        busy = true;
        final int mine = ++job;
        hud.setState(FxState.THINKING);
        new Thread(new Runnable() {
            public void run() {
                ReminderParser.Result found = null;
                String error = null;
                try {
                    Gemini.role = "";
                    Gemini.chatty = false;
                    Gemini.spoken = false;
                    Gemini.rich = false;
                    ArrayList<String[]> turns = new ArrayList<String[]>();
                    turns.add(new String[]{"user", ReminderParser.prompt(command, System.currentTimeMillis())});
                    found = ReminderParser.fromAi(Gemini.ask(Gemini.BASE, key, model, turns, null), System.currentTimeMillis());
                } catch (Gemini.ApiException e) { error = e.getMessage(); }
                catch (Exception e) { error = Gemini.explain(e, key); }
                final ReminderParser.Result r = found;
                final String problem = error;
                runOnUiThread(new Runnable() {
                    public void run() {
                        if (isDestroyed() || mine != job) return;
                        busy = false;
                        hud.setState(FxState.IDLE);
                        if (r == null) answer(problem);
                        else if (r.question != null) question(command, r.question);
                        else confirmReminder(r);
                    }
                });
            }
        }).start();
    }

    /** Zamanı yapay zekâ çözdüyse yanlış kurulmasın diye önce gösterilir. */
    private void confirmReminder(final ReminderParser.Result r) {
        confirm(r.text + ": " + ReminderParser.describe(r.when, r.days) + ". Kurayım mı?", "Kur",
                new Runnable() { public void run() { setReminder(r); } });
    }

    private void setReminder(ReminderParser.Result r) {
        Reminders.add(this, r.text, r.when, r.days);
        answer("Tamam. " + ReminderParser.describe(r.when, r.days) + " için hatırlatıcı kurdum: " + r.text);
        // İzinler yalnızca ilk hatırlatıcı kurulurken istenir
        if (android.os.Build.VERSION.SDK_INT >= 33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED)
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, NOTIFY);
        else exactPermission();
    }

    private void exactPermission() {
        if (Reminders.exact(this)) return;
        new AlertDialog.Builder(this).setTitle("Tam saat izni")
                .setMessage("Hatırlatmanın tam saatinde gelmesi için \"Alarmlar ve hatırlatıcılar\" iznini açın. İzin vermezseniz birkaç dakika gecikebilir.")
                .setPositiveButton("Ayarı aç", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        try { startActivity(RemindersActivity.exactSettings(MainActivity.this)); }
                        catch (Exception e) { answer("Ayar açılamadı."); }
                    }
                }).setNegativeButton("Şimdi değil", null).show();
    }

    private Intent web(String url) { return new Intent(Intent.ACTION_VIEW, Uri.parse(url)); }

    private void open(Intent i, String message) {
        try { startActivity(i); answer(message); }
        catch (Exception e) { answer("Bunu açacak bir uygulama bulunamadı."); }
    }

    private boolean english() { return prefs.getBoolean("english", false); }

    /** Mikrofon arka planda veya sürekli açıkken ekranda görünür; dokununca kapanır. */
    /** Zincirin sıradaki komutu, öncekinin yanıtı bitince çalışır; onay sorulursa zincir durur. */
    private final Runnable chainStep = new Runnable() {
        public void run() {
            if (!resumed || pendingHome != null || pendingAction != null || pendingReminder != null) { chain.clear(); return; }
            if (chain.isEmpty()) return;
            if (busy || tts != null && tts.isSpeaking()) { handler.postDelayed(this, 500); return; }
            MainActivity.this.run(chain.remove(0));
            if (!chain.isEmpty()) handler.postDelayed(this, 1200);
        }
    };

    /** Cihazdaki bilgilerden rapor; hiçbir yere gönderilmez. */
    private String report() {
        StringBuilder out = new StringBuilder("Durum raporu · " + new SimpleDateFormat("d MMMM, HH:mm", TR).format(new Date()));
        BatteryManager bm = (BatteryManager) getSystemService(BATTERY_SERVICE);
        out.append("\nPil: yüzde ").append(bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY));
        if (System.currentTimeMillis() - prefs.getLong("wxTime", 0) < 3 * 3600000L && prefs.contains("wxCode"))
            out.append("\nHava: ").append(prefs.getString("place", "")).append(' ').append(prefs.getInt("wxTemp", 0))
                    .append(" derece, ").append(Weather.describe(prefs.getInt("wxCode", 0)));
        if (Reminders.enabled(this)) out.append("\nHatırlatıcı sayısı: ").append(Reminders.all(this).size());
        if (Notes.enabled(this)) {
            int open = 0;
            for (Notes.Item i : Notes.all(this, Notes.TODOS)) if (!i.done) open++;
            out.append("\nBekleyen iş: ").append(open);
        }
        return out.toString();
    }

    private void updateWakeBar() {
        if (wakeBar == null) return;
        int state = WakeService.state();
        boolean inApp = prefs.getBoolean("wake", false)
                && checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED;
        wakeBar.setText(state == WakeService.LISTENING ? "Hey Yıldız dinliyor. Kapatmak için dokunun."
                : inApp ? "Mikrofon açık (Hey Yıldız). Kapatmak için dokunun."
                : "Hey Yıldız beklemede. Kapatmak için dokunun.");
        wakeBar.setBackgroundColor(state == WakeService.LISTENING || inApp ? 0xFFB3203A : 0xFF4A4F6A);
        wakeBar.setVisibility(state != WakeService.OFF || inApp ? View.VISIBLE : View.GONE);
    }

    private void wake() {
        if (WakeService.state() == WakeService.LISTENING || !prefs.getBoolean("wake", false) || busy || mic.listening() || wakeMic.listening() || !hasWindowFocus()) return;
        if (tts != null && tts.isSpeaking()) return;
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) return;
        if (!SpeechRecognizer.isRecognitionAvailable(this)) return;
        try {
            wakeMic.start(this, "tr-TR", new Mic.Callback() {
                public void level(float level) { }
                public void partial(String text) { }
                public void failed(String reason) { }
                public void done(String text) {
                    String command = Wake.command(text, prefs.getBoolean("tekYildiz", false));
                    if (command == null || !resumed || busy) return;
                    if (command.isEmpty()) listen();
                    else { beep(); byVoice = true; run(command); }
                }
            });
        } catch (RuntimeException e) { wakeMic.cancel(); }
    }

    private void withPermission(Brain.Reply r) {
        String needed = r.type == Brain.Type.AGENDA ? Manifest.permission.READ_CALENDAR : Manifest.permission.READ_CONTACTS;
        if (checkSelfPermission(needed) != PackageManager.PERMISSION_GRANTED) {
            pendingPermission = r;
            requestPermissions(new String[]{needed}, PHONE);
            return;
        }
        try {
            if (r.type == Brain.Type.AGENDA) { answer(Phone.agenda(this, r.hour)); return; }
            final boolean message = r.type == Brain.Type.MESSAGE;
            String[] parts = r.text.split("\n", 2);
            final String body = message && parts.length > 1 ? parts[1] : "";
            final List<String[]> found = Phone.contacts(this, parts[0]);
            if (found.isEmpty()) { answer("Rehberde \"" + parts[0] + "\" bulunamadı."); return; }
            if (found.size() == 1) { contact(found.get(0), message, body); return; }
            String[] names = new String[found.size()];
            for (int i = 0; i < names.length; i++) names[i] = found.get(i)[0] + "\n" + found.get(i)[1];
            new AlertDialog.Builder(this).setTitle("Hangisi?").setItems(names, new DialogInterface.OnClickListener() {
                public void onClick(DialogInterface d, int w) { contact(found.get(w), message, body); }
            }).show();
        } catch (RuntimeException e) { answer("Bilgiler okunamadı."); }
    }

    /** Arama ve mesajı kullanıcı kendisi onaylar. */
    private void contact(String[] person, boolean message, String body) {
        if (message) open(new Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:" + Uri.encode(person[1]))).putExtra("sms_body", body),
                person[0] + " için mesaj taslağı hazır. Göndermek size kalmış.");
        else open(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(person[1]))), person[0] + " numarası hazır.");
    }

    private void addEvent(Brain.Reply r) {
        Calendar begin = Calendar.getInstance();
        if (r.text.startsWith("1")) begin.add(Calendar.DAY_OF_MONTH, 1);
        begin.set(Calendar.HOUR_OF_DAY, Math.max(0, r.hour));
        begin.set(Calendar.MINUTE, r.minute);
        begin.set(Calendar.SECOND, 0);
        insertEvent(r.text.substring(1), r.hour < 0 ? -1 : begin.getTimeInMillis());
    }

    /** begin < 0: zaman takvimde seçilir. */
    private void insertEvent(String title, long begin) {
        Intent i = new Intent(Intent.ACTION_INSERT, CalendarContract.Events.CONTENT_URI).putExtra("title", title);
        if (begin >= 0) i.putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, begin)
                .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, begin + 3600000);
        open(i, "Etkinlik hazır. Takvimde kaydedin.");
    }

    private void runEnglish(String command) {
        BatteryManager bm = (BatteryManager) getSystemService(BATTERY_SERVICE);
        switch (English.match(command)) {
            case TIME: say("It is " + new SimpleDateFormat("h:mm a", Locale.US).format(new Date())); break;
            case DATE: say("Today is " + new SimpleDateFormat("EEEE, MMMM d, yyyy", Locale.US).format(new Date())); break;
            case BATTERY: say("Battery is at " + bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) + " percent."); break;
            case TORCH_ON: torch(true); break;
            case TORCH_OFF: torch(false); break;
            case CAMERA: camera(); break;
            case WEATHER: weather("", 0); break;
            case LOCATION: locate(false); break;
            case STOP: byVoice = false; if (tts != null) tts.stop(); break;
            case HELP: say("I can tell the time, date and battery level, control the flashlight, open the camera, weather and location, and chat using AI."); break;
            default:
                if (prefs.getString("key", "").isEmpty()) say("Please add your Gemini API key in Settings.");
                else ask(command, null);
        }
    }

    private void say(String s) { reply(s, true); }

    private void answer(String s) { reply(s, false); }

    private void reply(String s, boolean inEnglish) {
        if (ttsReady) tts.setLanguage(inEnglish ? Locale.US : TR);
        if (ttsReady && !inEnglish) Voices.apply(tts, prefs);
        if (ttsReady) voiceOfPersona();
        lastAnswer = s;
        if (!inEnglish) outcome(s);
        append("Asistan: " + s);
        if (ttsReady && (talking || prefs.getBoolean("voice", true))) speakNaturally(s);
    }

    /** Cümle cümle okur: araya kısa duraksama koyar, tonu hafifçe değiştirir. */
    private void speakNaturally(String s) {
        VoiceLevel.stop();
        List<String> parts = Speech.sentences(Markdown.speakable(s));
        float pitch = prefs.getFloat("pitch", 1f) * Persona.get(persona).pitch;
        for (int i = 0; i < parts.size(); i++) {
            String part = parts.get(i);
            tts.setPitch(pitch * Speech.tone(part, i));
            // Yalnızca son parça "reply" kimliği taşır; yeniden dinleme ona göre başlar
            boolean last = i == parts.size() - 1;
            tts.speak(part, i == 0 ? TextToSpeech.QUEUE_FLUSH : TextToSpeech.QUEUE_ADD, null, last ? "reply" : "part" + i);
            if (!last) tts.playSilentUtterance(Speech.pause(part), TextToSpeech.QUEUE_ADD, "pause");
        }
        tts.setPitch(pitch);
    }

    private void voiceOfPersona() {
        Persona m = Persona.get(persona);
        tts.setPitch(prefs.getFloat("pitch", 1f) * m.pitch);
        tts.setSpeechRate(prefs.getFloat("rate", 1f) * m.rate);
    }

    /** Çeviriyi hedef dilin sesiyle okur. */
    private void speakIn(String s, String code) {
        lastAnswer = s;
        append("Asistan: " + s);
        if (!ttsReady || !(talking || prefs.getBoolean("voice", true))) return;
        if (tts.setLanguage(new Locale(code)) < 0) { append("Bu dilin sesi telefonda yüklü değil."); return; }
        voiceOfPersona();
        tts.speak(s, TextToSpeech.QUEUE_FLUSH, null, "reply");
    }

    private void models() { startActivity(new Intent(this, PersonaActivity.class)); }

    /** Seçili modelin rengini, adını ve hızlı düğmelerini uygular. */
    private void applyPersona() {
        int chosen = prefs.getInt("persona", 0);
        final Persona m = Persona.get(chosen);
        if (persona >= 0 && persona != chosen) history.clear(); // modeller birbirinin konuşmasını sürdürmez
        persona = chosen;
        int color = m.color == 0 ? 0xFF000000 | FxDraw.TEAL : m.color;
        FxState.persona = m.name.toUpperCase(TR);
        FxState.accent = color & 0x00FFFFFF;
        FxState.founder = "Kurucu: Volkan Yıldız" + (chosen == 0 ? "" : "  •  " + m.name);
        chips.removeAllViews();
        for (int i = 0; i < m.actions.length; i++) {
            final String action = m.actions[i][1];
            boolean selected = action.startsWith("lang:") && action.endsWith("|" + prefs.getString("langCode", "en"));
            TextView chip = Nexus.text(this, m.actions[i][0], 13.5f, 0xFFE2E8FF, 1);
            chip.setGravity(Gravity.CENTER);
            chip.setPadding(dp(15), 0, dp(15), 0);
            chip.setBackground(new NexusGlass(19, NexusGlass.BUTTON));
            chip.setSelected(selected);
            chip.setClickable(true);
            FxLiquid.attach(chip);
            chip.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { FxTouch.tick(v); act(action); }
            });
            chips.addView(chip, Nexus.at(-2, 40, 0, 4, 2, 4, 2));
        }
        showStatus();
        hud.invalidate();
    }

    private void act(String action) {
        if (busy) return;
        byVoice = false;
        String value = action.substring(action.indexOf(':') + 1);
        if (action.startsWith("cmd:")) run(value);
        else if (action.startsWith("fill:")) {
            explore(false);
            input.setText(value);
            input.setSelection(input.length());
            input.requestFocus();
            ((android.view.inputmethod.InputMethodManager) getSystemService(INPUT_METHOD_SERVICE)).showSoftInput(input, 0);
        } else if (action.startsWith("lang:")) {
            String[] lang = value.split("\\|");
            prefs.edit().putString("langName", lang[0]).putString("langCode", lang[1]).apply();
            applyPersona();
            append("Çeviri dili: " + lang[0]);
        } else if (prefs.getString("key", "").isEmpty()) answer("Bu özellik için Ayarlar'dan API anahtarınızı girin.");
        else if (action.equals("shop")) {
            if (history.isEmpty()) { answer("Önce bir tarif isteyin."); return; }
            append("Siz: Malzemeleri listeye ekle");
            listNext = true;
            ask("Az önceki tarifin malzemelerini, her satırda bir malzeme olacak şekilde yaz. Başka hiçbir şey yazma.", null);
        } else {
            append("Siz: " + value);
            ask(value, null);
        }
    }

    private void append(String s) {
        boolean fresh = ChatView.empty();
        chat.add(s);
        if (talking) caption.setText(Markdown.speakable(s.replaceFirst("^(Siz|Asistan): ", "")));
        showMode();
        if (fresh) side.load();
    }

    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }

    @Override protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
    }

    @Override protected void onDestroy() {
        closeConfirm();
        if (sound != null) sound.release();
        locator.cancel();
        mic.cancel();
        wakeMic.cancel();
        handler.removeCallbacks(wakeTick);
        if (tone != null) tone.release();
        if (tts != null) tts.shutdown();
        super.onDestroy();
    }
}
