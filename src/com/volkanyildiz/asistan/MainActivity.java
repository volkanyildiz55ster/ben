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
    private MicButton micButton;
    private final Mic mic = new Mic();
    private EditText input;
    private SphereView hud;
    private SpaceView space;
    private StageLayout stage;
    private HeaderView header;
    private FxCommandRing commandRow;
    private RateCard rateCard;
    private FxOverlay overlay;
    private FxSound sound;
    private LinearLayout screenRoot, leftColumn, rightColumn;
    private View topBar, chipBar;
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
    private float touchX, touchY, moved;
    private static final int PHONE = 9;
    private static final int SOUND = 11;
    private boolean talking, copyNext;
    private View talkBar;
    private View[] talkHidden;
    private int persona = -1;
    private boolean plainNext, listNext;
    /** Soru sorulan hatırlatma isteği; yanıt kısa süre içinde beklenir. */
    private String pendingReminder;
    private long askedReminder;
    /** Onay bekleyen güvenlik cihazı işlemi. */
    private HomeApi.Command pendingHome;
    private final ArrayList<String> chain = new ArrayList<String>();
    /** Rutin çalışırken doğru; adım olarak yeniden rutin başlatılamaz. */
    private boolean inRoutine, fromChain;
    private static final int ROUTINE = 71;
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
        // 48. sürümün ses küresi görünümü bir kez seçilir; kullanıcı Ayarlar'dan değiştirebilir
        if (!prefs.getBoolean("lookKure", false)) prefs.edit().putInt("skin", FxSkin.ORB).putBoolean("lookKure", true).apply();
        theme = Theme.get(prefs.getInt("theme", 0));
        setTheme(theme.light ? android.R.style.Theme_Material_Light_NoActionBar : android.R.style.Theme_Material_NoActionBar);
        super.onCreate(state);
        locator = new Locator(this);
        if (state == null) listenRequested = "com.volkanyildiz.asistan.LISTEN".equals(getIntent().getAction());
        Morning.schedule(this);
        Habits.scheduleAll(this);
        Focus.arm(this);
        QuakeJob.schedule(this);
        stale = false;
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);

        FxState.state = FxState.IDLE;
        FxState.level = -1;
        Access.read(this, prefs);
        FxLevel.set(Access.still ? 0 : prefs.getInt("fxLevel", 1));
        FxPrefs.read(prefs);
        skinKey = FxSkin.key(prefs) + Access.key(this, prefs);
        FxPrefs.read(prefs);
        FxSkin.apply(prefs);
        FxDraw.fonts(this);
        final int accent = 0xFF000000 | FxDraw.TEAL;
        FrameLayout top = new FrameLayout(this);
        header = new HeaderView(this);
        top.addView(header, new FrameLayout.LayoutParams(-1, -1));
        gear = new IconView(this, "ayarlar", "Ayarlar", false, 24, new View.OnClickListener() {
            public void onClick(View v) { FxTouch.tick(v); settings(); }
        });
        gear.setVisibility(View.GONE);
        FrameLayout.LayoutParams gearAt = new FrameLayout.LayoutParams(dp(48), dp(48), Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        gearAt.rightMargin = dp(6);
        top.addView(gear, gearAt);
        root.addView(top, new LinearLayout.LayoutParams(-1, dp(72)));

        chips = new LinearLayout(this);
        chips.setPadding(dp(8), dp(2), dp(8), dp(4));
        HorizontalScrollView chipStrip = new HorizontalScrollView(this);
        chipStrip.setHorizontalScrollBarEnabled(false);
        chipStrip.addView(chips);

        wakeBar = label("", 13, 0xFFFFFFFF);
        wakeBar.setGravity(Gravity.CENTER);
        wakeBar.setTypeface(FxDraw.SANS);
        wakeBar.setMinHeight(dp(40));
        wakeBar.setPadding(dp(18), dp(6), dp(18), dp(6));
        wakeBar.setVisibility(View.GONE);
        wakeBar.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                prefs.edit().putBoolean("nebula", false).putBoolean("wake", false).apply();
                WakeService.stop(MainActivity.this);
                wakeMic.cancel();
                updateWakeBar();
            }
        });

        chat = new ChatView(this, FxSkin.theme());
        chat.animated = prefs.getBoolean("fx", true);
        stage = new StageLayout(this);
        hud = stage.core;
        final View core = hud;
        core.setContentDescription("Konuş");
        core.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { if (!busy) listen(); }
        });
        core.setOnTouchListener(new View.OnTouchListener() {
            public boolean onTouch(View v, MotionEvent e) {
                // Sürükleyince küre döner; dokunma (sürüklemeden) mikrofonu açar
                int action = e.getActionMasked();
                if (action == MotionEvent.ACTION_DOWN) { touchX = e.getX(); touchY = e.getY(); moved = 0; }
                else {
                    float dx = e.getX() - touchX, dy = e.getY() - touchY;
                    touchX = e.getX();
                    touchY = e.getY();
                    if (action == MotionEvent.ACTION_MOVE) {
                        moved += Math.abs(dx) + Math.abs(dy);
                        hud.drag(dx / v.getWidth() * 3, dy / v.getWidth() * 3, true);
                    } else {
                        hud.drag(0, 0, false);
                        if (moved > dp(12)) { v.setPressed(false); return true; }
                    }
                }
                if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
                    int[] a = new int[2], b = new int[2];
                    v.getLocationInWindow(a);
                    hud.getLocationInWindow(b);
                    hud.burst(e.getX() + a[0] - b[0], e.getY() + a[1] - b[1]);
                }
                return false;
            }
        });
        caption = new CaptionView(this);
        talkArea = new FrameLayout(this);
        talkArea.addView(chat, new FrameLayout.LayoutParams(-1, -1));
        talkArea.addView(caption, new FrameLayout.LayoutParams(-1, -1));
        wave = new WaveView(this);

        input = new EditText(this);
        input.setHint("Komutunuzu girin…");
        input.setTypeface(FxDraw.SANS);
        input.setTextColor(0xFFEAF6FF);
        input.setHintTextColor(FxSkin.dim);
        input.setTextSize(16);
        input.setBackground(null); // cam çerçeveyi FxCommandRing çizer
        input.setPadding(dp(16), dp(12), dp(8), dp(12));
        input.setSingleLine(true);
        input.setImeOptions(EditorInfo.IME_ACTION_SEND);
        input.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            public boolean onEditorAction(TextView v, int id, KeyEvent e) {
                if (e != null && e.getAction() != KeyEvent.ACTION_DOWN) return true;
                String s = input.getText().toString().trim();
                if (!s.isEmpty() && !busy) { input.setText(""); byVoice = false; run(s); }
                return true;
            }
        });
        FxCommandRing row = new FxCommandRing(this);
        commandRow = row;
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(18), dp(2), dp(18), dp(2));
        row.addView(input, new LinearLayout.LayoutParams(0, -2, 1));
        micButton = new MicButton(this);
        FxLiquid.attach(micButton);
        micButton.setOnLongClickListener(new View.OnLongClickListener() {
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
        micButton.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                spark(v); FxSound.key(); if (!busy) listen(); }
        });

        menu = new MenuView(this, chipStrip, new MenuView.Pick() {
            public void open(String item) { feature(item); }
            public void category(int index) { stage.cards(index == MenuView.INFO); }
        });
        menu.setVisibility(View.GONE);

        dock = new LinearLayout(this);
        dock.setPadding(dp(14), 0, dp(14), 0);
        keyButton = new IconView(this, "klavye", "Yazarak komut ver", false, 30, new View.OnClickListener() {
            public void onClick(View v) { FxTouch.tick(v); keyboard(commandRow.getVisibility() != View.VISIBLE); }
        });
        menuButton = new IconView(this, "menu", "Menü", false, 27, new View.OnClickListener() {
            public void onClick(View v) { FxTouch.tick(v); drawer(menu.getVisibility() != View.VISIBLE); }
        });
        dock.addView(keyButton, new LinearLayout.LayoutParams(0, -1, 1));
        dock.addView(micButton, new LinearLayout.LayoutParams(0, -1, 1.1f));
        dock.addView(menuButton, new LinearLayout.LayoutParams(0, -1, 1));
        row.setVisibility(View.GONE);
        Button finish = button("Sohbeti bitir", new View.OnClickListener() {
            public void onClick(View v) { talk(false); }
        });
        Button past = button("Geçmişte ara", new View.OnClickListener() {
            public void onClick(View v) { startActivity(new Intent(MainActivity.this, HistoryActivity.class)); }
        });
        LinearLayout bar = new LinearLayout(this);
        bar.addView(past, new LinearLayout.LayoutParams(0, -2, 1));
        bar.addView(finish, new LinearLayout.LayoutParams(0, -2, 1));
        for (Button b : new Button[]{past, finish}) {
            GradientDrawable pill = new GradientDrawable();
            pill.setCornerRadius(dp(24));
            pill.setColor(FxSkin.bar);
            FxTouch.ripple(b, pill, FxDraw.TEAL);
            b.setAllCaps(false);
            b.setTypeface(FxDraw.SANS);
            b.setTextSize(16);
            b.setTextColor(Hud.TEXT);
            ((LinearLayout.LayoutParams) b.getLayoutParams()).setMargins(dp(8), dp(4), dp(8), dp(12));
        }
        bar.setVisibility(View.GONE);
        root.addView(bar);
        talkBar = bar;
        talkHidden = new View[]{dock};
        rateCard = new RateCard(this);
        screenRoot = root;
        topBar = top;
        chipBar = chipStrip;
        leftColumn = new LinearLayout(this);
        leftColumn.setOrientation(LinearLayout.VERTICAL);
        leftColumn.setClipChildren(false);
        rightColumn = new LinearLayout(this);
        rightColumn.setOrientation(LinearLayout.VERTICAL);
        arrange(getResources().getConfiguration());
        HoloPanel.scrim = null;
        if (state == null && prefs.getBoolean("fx", true)) {
            chat.setAlpha(0);
            chat.animate().alpha(1).setStartDelay(350).setDuration(700);
        }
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
        frame.setBackgroundColor(0xFF01020A);
        space = new SpaceView(this);
        frame.addView(space);
        root.setClipChildren(false);
        frame.addView(root);
        clock.add(space);
        clock.add(header);
        clock.add(hud);
        clock.add(wave);
        for (HoloPanel panel : stage.panels) clock.add(panel);
        clock.add(commandRow);
        clock.add(micButton);
        if (state == null && prefs.getBoolean("fx", true) && !listenRequested && !Access.still) {
            boot = new BootView(this, new Runnable() {
                public void run() { stage.arrive(); }
            });
            frame.addView(boot);
        }
        overlay = new FxOverlay(this);
        frame.addView(overlay, boot == null || boot.getParent() == null ? frame.getChildCount() : frame.indexOfChild(boot));
        header.secret = new Runnable() {
            public void run() { overlay.fireworks(); }
        };
        sound = new FxSound(this, prefs);
        if (state == null) sound.start();
        screen = frame;
        hud.changed = new Runnable() {
            public void run() {
                chat.waiting(FxState.state == FxState.THINKING && Fx.on(Fx.SKELETON) && prefs.getBoolean("fx", true));
                wave.invalidate();
                caption();
            }
        };
        setContentView(frame);
        HoloPanel.scrim = new FxScrim(new View[]{space, topBar, hud, talkArea, commandRow, menu, dock, talkBar, rateCard},
                stage.panels, getResources().getDisplayMetrics().density);
        // Ana ekran her temada koyu: durum çubuğu simgeleri açık renk kalır
        getWindow().getDecorView().setSystemUiVisibility(0);
        getWindow().setStatusBarColor(0xFF01020A);
        getWindow().setNavigationBarColor(0xFF01020A);
        Prayer.syncLater(this);
        Insets.apply(this, 0xFF01020A);
        if (state == null) Updater.check(this, Updater.address(prefs), false);
        tts = new TextToSpeech(this, this);
    }

    public void onInit(int status) {
        if (status != TextToSpeech.SUCCESS) return;
        ttsReady = Voices.apply(tts, prefs);
        tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
            public void onStart(String id) { setHud(FxState.SPEAKING); }
            // API 26+: motor her kelimeyi bildirir, kristal ona göre dalgalanır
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
        if (stale || Theme.get(prefs.getInt("theme", 0)) != theme || !(FxSkin.key(prefs) + Access.key(this, prefs)).equals(skinKey)) recreate();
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
        handler.removeCallbacks(deviceTick);
        handler.post(deviceTick);
        caption();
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
        HoloPanel.closeOpen();
        HoloPanel.scrim.set(null, false, false);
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
        String link = "ÇEVRİMDIŞI";
        try {
            ConnectivityManager cm = (ConnectivityManager) getSystemService(CONNECTIVITY_SERVICE);
            NetworkCapabilities n = cm.getNetworkCapabilities(cm.getActiveNetwork());
            if (n != null && n.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET))
                link = n.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ? "Wi-Fi BAĞLI"
                        : n.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ? "MOBİL VERİ" : "ÇEVRİMİÇİ";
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
        FxState.online = !link.equals("ÇEVRİMDIŞI");
        // Efektler kapalıyken saat çalışmaz; bilgiler burada yenilenir
        if (!prefs.getBoolean("fx", true)) {
            space.invalidate();
            header.invalidate();
            hud.invalidate();
            wave.invalidate();
            for (HoloPanel panel : stage.panels) panel.invalidate();
        }
    }

    /** Dikeyde her şey alt alta; yatay ekranda solda başlık ve küre, sağda sohbet, menü ve düğmeler. */
    private void arrange(android.content.res.Configuration config) {
        boolean wide = config.screenWidthDp > config.screenHeightDp;
        screenRoot.removeAllViews();
        leftColumn.removeAllViews();
        rightColumn.removeAllViews();
        screenRoot.setOrientation(wide ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
        LinearLayout upper = wide ? leftColumn : screenRoot, lower = wide ? rightColumn : screenRoot;
        upper.addView(topBar, new LinearLayout.LayoutParams(-1, (int) (dp(70) * Access.text)));
        LinearLayout.LayoutParams bar = new LinearLayout.LayoutParams(-2, -2);
        bar.gravity = Gravity.CENTER_HORIZONTAL;
        upper.addView(wakeBar, bar);
        upper.addView(stage, new LinearLayout.LayoutParams(-1, 0, wide ? 1 : 58));
        lower.addView(rateCard, new LinearLayout.LayoutParams(-1, (int) (dp(58) * Access.text)));
        lower.addView(talkArea, new LinearLayout.LayoutParams(-1, 0, wide ? 1 : 42));
        lower.addView(wave, new LinearLayout.LayoutParams(-1, dp(wide ? 28 : 40)));
        lower.addView(menu, wide ? new LinearLayout.LayoutParams(-1, 0, 1) : new LinearLayout.LayoutParams(-1, -2));
        lower.addView(commandRow, new LinearLayout.LayoutParams(-1, -2));
        lower.addView(talkBar, new LinearLayout.LayoutParams(-1, -2));
        lower.addView(dock, new LinearLayout.LayoutParams(-1, dp(wide ? 84 : 104)));
        if (wide) {
            screenRoot.addView(leftColumn, new LinearLayout.LayoutParams(0, -1, 55));
            screenRoot.addView(rightColumn, new LinearLayout.LayoutParams(0, -1, 45));
        }
    }

    @Override public void onConfigurationChanged(android.content.res.Configuration config) {
        super.onConfigurationChanged(config);
        if (screenRoot == null) return;
        HoloPanel.closeOpen();
        arrange(config);
    }

    /** Panel büyükken dışına dokunmak yalnızca paneli kapatır. */
    @Override public boolean dispatchTouchEvent(MotionEvent e) {
        HoloPanel panel = HoloPanel.open;
        if (panel != null && e.getActionMasked() == MotionEvent.ACTION_DOWN) {
            int[] at = new int[2];
            panel.getLocationOnScreen(at);
            float x = e.getRawX() - at[0], y = e.getRawY() - at[1];
            if (x < 0 || y < 0 || x > panel.getWidth() * panel.getScaleX() || y > panel.getHeight() * panel.getScaleY()) {
                HoloPanel.closeOpen();
                swallow = true;
            }
        }
        if (swallow) {
            if (e.getActionMasked() == MotionEvent.ACTION_UP || e.getActionMasked() == MotionEvent.ACTION_CANCEL) swallow = false;
            return true;
        }
        if (overlay != null && e.getActionMasked() == MotionEvent.ACTION_DOWN) {
            int[] at = new int[2];
            overlay.getLocationOnScreen(at);
            overlay.touch(e.getRawX() - at[0], e.getRawY() - at[1]);
        }
        if (overlay != null && e.getActionMasked() == MotionEvent.ACTION_MOVE) {
            int[] at = new int[2];
            overlay.getLocationOnScreen(at);
            overlay.dust(e.getRawX() - at[0], e.getRawY() - at[1]);
        }
        return super.dispatchTouchEvent(e);
    }

    private boolean swallow;
    private LinearLayout dock;
    private MenuView menu;
    private View menuButton, keyButton, gear;
    private FrameLayout talkArea;
    private CaptionView caption;
    private WaveView wave;

    /** Telefonun arama ekranını açar; aramayı kullanıcı başlatır. */
    private void dial() {
        try { startActivity(new Intent(Intent.ACTION_DIAL)); }
        catch (RuntimeException e) { android.widget.Toast.makeText(this, "Bu cihazda arama uygulaması yok.", android.widget.Toast.LENGTH_SHORT).show(); }
    }

    /** Menüyü kategorilerden başlayarak açar ya da kapatır. */
    private void drawer(boolean show) {
        menu.setVisibility(show ? View.VISIBLE : View.GONE);
        talkArea.setVisibility(show ? View.GONE : View.VISIBLE);
        wave.setVisibility(show ? View.GONE : View.VISIBLE);
        if (show) menu.show(-1); else stage.cards(false);
        // Kurucu yazısı ve ayarlar yalnızca menü açıkken görünür
        gear.setVisibility(show ? View.VISIBLE : View.GONE);
        header.full(show);
        menuButton.setSelected(show);
    }

    /** Komut satırını ve klavyeyi açar ya da kapatır. */
    private void keyboard(boolean show) {
        android.view.inputmethod.InputMethodManager ime = (android.view.inputmethod.InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        commandRow.setVisibility(show ? View.VISIBLE : View.GONE);
        keyButton.setSelected(show);
        if (!show) { ime.hideSoftInputFromWindow(input.getWindowToken(), 0); return; }
        drawer(false);
        input.requestFocus();
        ime.showSoftInput(input, 0);
    }

    /** Dinlerken söylenenler, sohbet boşken karşılama, diğer durumlarda sohbet görünür. */
    private void caption() {
        boolean hearing = FxState.state == FxState.LISTENING;
        if (hearing && menu.getVisibility() == View.VISIBLE) drawer(false);
        if (hearing) caption.listening(); else caption.rest();
        boolean show = hearing || ChatView.empty() && FxState.state == FxState.IDLE;
        caption.setVisibility(show ? View.VISIBLE : View.GONE);
        chat.setVisibility(show ? View.INVISIBLE : View.VISIBLE);
    }
    private android.widget.FrameLayout screen;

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
        if (kind == 0 || !prefs.getBoolean("fx", true)) return;
        overlay.result(kind > 0);
        if (kind < 0 && Fx.on(Fx.RESULT) && FxLevel.level > 0 && !Access.still)
            android.animation.ObjectAnimator.ofFloat(screenRoot, "translationX", 0, dp(9), -dp(9), dp(6), -dp(6), 0).setDuration(320).start();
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

    /** Açık panel varsa geri tuşu önce onu kapatır. */
    private boolean closePanel() { return HoloPanel.closeOpen(); }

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
        copyNext = false;
        plainNext = false;
        listNext = false;
        final String key = prefs.getString("key", "");
        final String model = prefs.getString("model", Gemini.DEFAULT_MODEL);
        final ArrayList<String[]> turns = new ArrayList<String[]>(history);
        turns.add(new String[]{"user", question});
        final boolean home = prefs.getBoolean("ev", true) && !HomeApi.devices(prefs.getString("evCihazlar", "")).isEmpty();
        final boolean pc = !prefs.getString("pcAdres", "").trim().isEmpty();
        busy = true;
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
                        if (isDestroyed()) return;
                        busy = false;
                        hud.setState(FxState.IDLE);
                        if (chosen != null && chosen.action != null) { act(question, chosen); return; }
                        if (reply == null) { answer(problem); return; }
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

    private void feature(String item) {
        switch (item) {
            case "sohbet": if (!busy) talk(true); break;
            case "telefon": dial(); break;
            case "ceviri": translator(""); break;
            case "konum_paylas": locate(true); break;
            case "ozet": command("günlük özet"); break;
            case "hava": weather("", 0); break;
            case "haber": command("haberler"); break;
            case "doviz": command("döviz"); break;
            case "namaz": command("namaz vakitleri"); break;
            case "deprem": startActivity(new Intent(this, QuakeActivity.class)); break;
            case "takip": startActivity(new Intent(this, HabitsActivity.class)); break;
            case "harcama": startActivity(new Intent(this, SpendingActivity.class)); break;
            case "odak": focus(0); break;
            case "eczane": pharmacy(); break;
            case "rutin": startActivityForResult(new Intent(this, RoutinesActivity.class), ROUTINE); break;
            case "hatirlatici": startActivity(new Intent(this, RemindersActivity.class)); break;
            case "notlar":
                if (Notes.enabled(this)) startActivity(new Intent(this, NotesActivity.class));
                else answer("Notlar özelliği ayarlardan kapalı.");
                break;
            case "liste": startActivity(new Intent(this, ShoppingActivity.class)); break;
            case "kayit": record(); break;
            case "gecmis": startActivity(new Intent(this, HistoryActivity.class)); break;
            case "kamera": camera(); break;
            case "belge": scan(); break;
            case "gorsel": pickImage(); break;
            case "duvar": wallpaper(); break;
            case "akilli_ev": startActivity(new Intent(this, HomeActivity.class)); break;
            case "konum": locate(false); break;
            case "simulasyon": simulate(0); break;
            case "modeller": models(); break;
            case "ses": voiceSettings(); break;
            case "tema": themes(); break;
            case "ayarlar": settings(); break;
            default: throw new IllegalArgumentException(item);
        }
    }

    private void command(String command) {
        if (busy) return;
        byVoice = false;
        run(command);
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
                if (ttsReady) tts.speak("Merhaba, ben Yıldız Asistan.", TextToSpeech.QUEUE_FLUSH, null, "test");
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
                        if (isDestroyed()) return;
                        busy = false;
                        hud.setState(FxState.IDLE);
                        answer(start + extras + "\n" + w);
                    }
                });
            }
        }).start();
    }

    /** Uzaktaki işlemler bitmeden sıradaki adıma geçilmez; adımlar chainStep ile ilerler. */
    private void routine(Daily.Routine r) {
        chain.clear();
        chain.addAll(r.steps);
        inRoutine = true;
        handler.removeCallbacks(chainStep);
        handler.post(chainStep);
    }

    private void spend(String said) {
        Daily.Spend s = Daily.spend(said);
        if (s == null) { answer("Tutarı anlayamadım. Örnek: markete 450 lira verdim."); return; }
        Spending.add(this, s);
        long sum = 0;
        for (long t : Spending.totals(Spending.between(this, Spending.month(0), Long.MAX_VALUE))) sum += t;
        answer(Daily.money(s.cents) + " " + Daily.KINDS[s.kind] + " harcaması kaydedildi. Bu ay toplam " + Daily.money(sum) + ".");
    }

    /** span: 0 bu ay, 1 bugün, 2 geçen ay. */
    private void spendings(int span) {
        long from = Spending.month(span == 2 ? 1 : 0), to = span == 2 ? Spending.month(0) : Long.MAX_VALUE;
        if (span == 1) {
            Calendar c = Calendar.getInstance();
            for (int f : new int[]{Calendar.HOUR_OF_DAY, Calendar.MINUTE, Calendar.SECOND, Calendar.MILLISECOND}) c.set(f, 0);
            from = c.getTimeInMillis();
        }
        answer(Daily.spendText(Spending.totals(Spending.between(this, from, to)), span == 1 ? "Bugün" : span == 2 ? "Geçen ay" : "Bu ay"));
    }

    private void habit(Brain.Reply r) {
        String name = r.text;
        int minute = r.hour * 60 + r.minute, days = 127;
        if (r.hour < 0) { // sesli komut: "her gün 9'da tansiyon ilacını takip et"
            ReminderParser.Result p = ReminderParser.parse(r.text.replaceAll("(?iu)\\s*takip et\\S*", ""), System.currentTimeMillis());
            if (p == null || p.question != null || p.days == 0) { answer("Saatini de söyleyin. Örnek: her gün 9'da tansiyon ilacını takip et."); return; }
            Calendar c = Calendar.getInstance();
            c.setTimeInMillis(p.when);
            minute = c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE);
            days = p.days;
            name = Daily.habitName(p.text);
        }
        Habits.add(this, name, minute, days);
        answer("Tamam, " + ReminderParser.describe(ReminderParser.next(System.currentTimeMillis(), minute / 60, minute % 60, days), days) + " soracağım: " + name);
        if (android.os.Build.VERSION.SDK_INT >= 33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED)
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, NOTIFY);
        else exactPermission();
    }

    /** Takipte olmayan bir şey söylendiyse sıradan sohbet sayılır. */
    private void habitDone(Brain.Reply r) {
        List<Habits.Item> items = Habits.all(this);
        ArrayList<String> names = new ArrayList<String>();
        for (Habits.Item i : items) names.add(i.name);
        int at = Daily.match(r.text, names);
        if (at == -2) { answer("Hangi ilaç? Adıyla söyleyin, örneğin tansiyon ilacımı aldım."); return; }
        if (at < 0) {
            if (r.text.toLowerCase(TR).matches(".*(ilaç|ilac|vitamin).*")) answer("Bu, takip listenizde yok. Örnek: her gün 9'da tansiyon ilacını takip et.");
            else perform(new Brain.Reply(Brain.Type.AI, r.text, 0, 0));
            return;
        }
        Habits.Item i = items.get(at);
        Habits.mark(this, i.id, true);
        i.done.add(Daily.day(System.currentTimeMillis()));
        int streak = Daily.streak(i.done, i.days, System.currentTimeMillis());
        answer(i.name + " işaretlendi." + (streak > 1 ? " " + streak + " gündür aksatmadınız." : ""));
    }

    private void quakes() {
        fetch(new Job() {
            public String run() throws Exception {
                long now = System.currentTimeMillis();
                boolean located = prefs.contains("lat");
                List<Daily.Quake> all = QuakeJob.fetch(prefs, 24, 2.5), list = Daily.near(all, 200, 2.5);
                if (located && list.isEmpty()) {
                    list = Daily.near(all, 20000, 3.5);
                    if (list.isEmpty()) return "Son 24 saatte yakınınızda 2,5 ve üzeri, Türkiye'de 3,5 ve üzeri deprem kaydı yok. Kaynak: AFAD.";
                }
                if (list.isEmpty()) return "Son 24 saatte 2,5 ve üzeri deprem kaydı yok. Kaynak: AFAD.";
                StringBuilder s = new StringBuilder("Son 24 saat:\n");
                for (int i = 0; i < Math.min(4, list.size()); i++) s.append(Daily.describe(list.get(i), now)).append('\n');
                return s.append("Kaynak: AFAD.").toString();
            }
        });
    }

    /** Anahtarsız açık bir nöbetçi eczane servisi yok; resmî liste ya da harita açılır. */
    private void pharmacy() {
        new AlertDialog.Builder(this).setTitle("Nöbetçi eczane").setItems(new String[]{"Resmî liste (e-Devlet)", "Haritada yakınımdakiler"}, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int i) {
                if (i == 0) open(web("https://www.turkiye.gov.tr/saglik-titck-nobetci-eczane-sorgulama"), "Resmî nöbetçi eczane sayfası açılıyor. İlinizi seçin.");
                else open(web("https://www.google.com/maps/search/?api=1&query=" + Uri.encode("nöbetçi eczane")), "Harita açılıyor. Gitmeden önce arayıp açık olduğunu sorun.");
            }
        }).setNegativeButton("Vazgeç", null).show();
    }

    /** minutes 0 ise 25 dakika; sayaç çalışıyorsa durdurmayı sorar. */
    private void focus(int minutes) {
        if (Focus.running()) {
            new AlertDialog.Builder(this).setMessage((Focus.rest ? "Mola sürüyor, kalan " : "Odak sayacı çalışıyor, kalan ") + Focus.left() + ".")
                    .setPositiveButton("Durdur", new DialogInterface.OnClickListener() {
                        public void onClick(DialogInterface d, int w) { stopFocus(); }
                    }).setNegativeButton("Devam et", null).show();
            return;
        }
        if (minutes > 180) { answer("En çok 180 dakika olabilir."); return; }
        int n = minutes > 0 ? minutes : Focus.WORK;
        Focus.begin(this, n, false);
        answer(n + " dakikalık odak süresi başladı. Bitince " + Focus.REST + " dakika mola vereceğiz.");
        if (android.os.Build.VERSION.SDK_INT >= 33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED)
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, NOTIFY);
    }

    private void stopFocus() {
        boolean on = Focus.running();
        Focus.stop(this);
        answer(on ? "Odak sayacı durduruldu." : "Çalışan bir odak sayacı yok.");
    }

    private interface Job { String run() throws Exception; }

    /** Ağ işini arka planda yapar, sonucu yanıt olarak yazar. */
    private void fetch(final Job job) {
        if (busy) return;
        busy = true;
        hud.setState(FxState.THINKING);
        new Thread(new Runnable() {
            public void run() {
                String text;
                try { text = job.run(); }
                catch (Exception e) { text = "Bilgi alınamadı. İnternet bağlantısını kontrol edin.\n[" + e.getClass().getSimpleName() + ": " + e.getMessage() + "]"; }
                final String done = text;
                runOnUiThread(new Runnable() {
                    public void run() {
                        if (isDestroyed()) return;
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

    /** Kesintisiz sohbet: yalnızca küre ve konuşma görünür, her yanıttan sonra yeniden dinler. */
    private void talk(boolean on) {
        drawer(false);
        keyboard(false);
        if (on && prefs.getString("key", "").isEmpty()) answer("Not: serbest sohbet için Ayarlar'dan API anahtarı girin.");
        talking = on;
        for (View v : talkHidden) v.setVisibility(on ? View.GONE : View.VISIBLE);
        talkBar.setVisibility(on ? View.VISIBLE : View.GONE);
        if (on) {
            getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            if (!busy && !mic.listening()) listen();
        } else {
            getWindow().clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            if (mic.listening()) stopMic();
            if (tts != null) tts.stop();
            byVoice = false;
            hud.setState(FxState.IDLE);
        }
    }

    @Override public void onBackPressed() {
        if (FxOrbitMenu.close() || closePanel()) return;
        if (menu.getVisibility() == View.VISIBLE) { if (!menu.back()) drawer(false); return; }
        if (commandRow.getVisibility() == View.VISIBLE) { keyboard(false); return; }
        if (talking) talk(false);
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
        micButton.set(true, 0);
        input.setHint("Dinliyorum…");
        try {
            mic.start(this, english() ? "en-US" : "tr-TR", new Mic.Callback() {
                public void level(float level) {
                    FxState.level = level;
                    micButton.set(true, level);
                }
                public void partial(String text) { input.setHint(text); caption.partial(text); }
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
        micButton.set(false, 0);
        input.setHint("Komutunuzu girin…");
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
        if (request == ROUTINE) {
            Daily.Routine r = result == RESULT_OK && data != null ? Daily.routine(data.getStringExtra("rutin"), Daily.routines(prefs.getString("rutinler", ""))) : null;
            if (r != null) routine(r);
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
        if (inRoutine && !fromChain) { chain.clear(); inRoutine = false; } // yeni komut rutini keser
        if (inRoutine && command.matches("(?iu)söyle[\\s:,]+.+")) { answer(command.replaceFirst("(?iu)^söyle[\\s:,]+", "")); return; }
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
        if (!inRoutine && persona != Persona.TRANSLATOR) {
            Daily.Routine routine = Daily.routine(command, Daily.routines(prefs.getString("rutinler", "")));
            if (routine != null) { routine(routine); return; }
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
            case STOP: chain.clear(); inRoutine = false; byVoice = false; if (tts != null) tts.stop(); hud.setState(FxState.IDLE); break;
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
            case SPEND: spend(r.text); break;
            case SPEND_LIST: spendings(r.hour); break;
            case HABIT_ADD: habit(r); break;
            case HABIT_DONE: habitDone(r); break;
            case HABIT_LIST: startActivity(new Intent(this, HabitsActivity.class)); break;
            case QUAKE: quakes(); break;
            case PHARMACY: pharmacy(); break;
            case FOCUS: focus(r.hour); break;
            case FOCUS_STOP: stopFocus(); break;
            case ROUTINE:
                Daily.Routine named = inRoutine ? null : Daily.routine(r.text, Daily.routines(prefs.getString("rutinler", "")));
                if (named != null) routine(named);
                else startActivityForResult(new Intent(this, RoutinesActivity.class), ROUTINE);
                break;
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
        hud.setState(FxState.THINKING);
        new Thread(new Runnable() {
            public void run() {
                ReminderParser.Result found = null;
                String error = null;
                try {
                    Gemini.role = "";
                    Gemini.chatty = false;
                    Gemini.spoken = false;
                    ArrayList<String[]> turns = new ArrayList<String[]>();
                    turns.add(new String[]{"user", ReminderParser.prompt(command, System.currentTimeMillis())});
                    found = ReminderParser.fromAi(Gemini.ask(Gemini.BASE, key, model, turns, null), System.currentTimeMillis());
                } catch (Gemini.ApiException e) { error = e.getMessage(); }
                catch (Exception e) { error = Gemini.explain(e, key); }
                final ReminderParser.Result r = found;
                final String problem = error;
                runOnUiThread(new Runnable() {
                    public void run() {
                        if (isDestroyed()) return;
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

    /** Zincirin sıradaki komutu, öncekinin yanıtı bitince çalışır; onay sorulursa zincir durur. */
    private final Runnable chainStep = new Runnable() {
        public void run() {
            if (!resumed || pendingHome != null || pendingAction != null || pendingReminder != null) { chain.clear(); inRoutine = false; return; }
            if (chain.isEmpty()) { inRoutine = false; return; }
            if (busy || tts != null && tts.isSpeaking()) { handler.postDelayed(this, 500); return; }
            fromChain = true;
            try { MainActivity.this.run(chain.remove(0)); } finally { fromChain = false; }
            if (chain.isEmpty()) inRoutine = false; else handler.postDelayed(this, 1200);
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

    /** Mikrofon arka planda veya sürekli açıkken ekranda görünür; dokununca kapanır. */
    private void updateWakeBar() {
        if (wakeBar == null) return;
        int state = WakeService.state();
        boolean inApp = prefs.getBoolean("wake", false)
                && checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED;
        wakeBar.setText(state == WakeService.LISTENING ? "●  Hey Yıldız dinliyor, kapatmak için dokun"
                : inApp ? "●  Mikrofon açık (Hey Yıldız), kapatmak için dokun"
                : "Hey Yıldız beklemede, kapatmak için dokun");
        GradientDrawable pill = new GradientDrawable();
        pill.setCornerRadius(dp(20));
        pill.setColor(state == WakeService.LISTENING || inApp ? 0xFFB3203A : 0xFF4A4F6A);
        wakeBar.setBackground(pill);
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
        List<String> parts = Speech.sentences(s);
        float pitch = prefs.getFloat("pitch", 1f) * Persona.get(persona).pitch;
        for (int i = 0; i < parts.size(); i++) {
            String part = parts.get(i);
            tts.setPitch(pitch * Speech.tone(part, i));
            // Yalnızca son parça "reply" kimliği taşır; yeniden dinleme ona göre başlar
            boolean last = i == parts.size() - 1;
            tts.speak(part, i == 0 ? TextToSpeech.QUEUE_FLUSH : TextToSpeech.QUEUE_ADD, null, last ? "reply" : "part");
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
        chipBar.setVisibility(chosen == 0 ? View.GONE : View.VISIBLE); // Yıldız'ın kısayolları Bilgi kategorisinde
        for (int i = 0; i < m.actions.length; i++) {
            final String action = m.actions[i][1];
            boolean selected = action.startsWith("lang:") && action.endsWith("|" + prefs.getString("langCode", "en"));
            TextView chip = label(m.actions[i][0], 13, selected ? 0xFF06121C : 0xFFDDEBFF);
            chip.setPadding(dp(14), dp(8), dp(14), dp(8));
            GradientDrawable shape = new GradientDrawable();
            shape.setCornerRadius(dp(18));
            shape.setColor(selected ? color : (color & 0x00FFFFFF) | 0x22000000);
            shape.setStroke(dp(1), (color & 0x00FFFFFF) | 0xAA000000);
            FxTouch.ripple(chip, shape, color);
            chip.setClickable(true);
            FxLiquid.attach(chip);
            chip.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { FxTouch.tick(v); act(action); }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            lp.setMargins(dp(3), 0, dp(3), 0);
            chips.addView(chip, lp);
        }
        hud.invalidate();
    }

    private void act(String action) {
        if (busy) return;
        byVoice = false;
        String value = action.substring(action.indexOf(':') + 1);
        if (action.startsWith("cmd:")) run(value);
        else if (action.startsWith("fill:")) {
            keyboard(true);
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
        chat.add(s);
        if (menu.getVisibility() == View.VISIBLE) drawer(false); // yanıt menünün arkasında kalmasın
        caption();
    }

    private TextView label(String s, int size, int color) {
        TextView t = new TextView(this);
        t.setText(s); t.setTextSize(size); t.setTextColor(color);
        t.setGravity(Gravity.CENTER_HORIZONTAL);
        return t;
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
