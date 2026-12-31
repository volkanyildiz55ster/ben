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
    private SceneView hud;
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
    private CoreView core3d;
    private Tilt parallax;
    private float touchX, touchY, moved;
    private static final int PHONE = 9;
    private final Mic wakeMic = new Mic();
    private final Handler handler = new Handler();
    private boolean listenRequested;
    private String pendingCommand;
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
        theme = Theme.get(prefs.getInt("theme", 0));
        setTheme(theme.light ? android.R.style.Theme_Material_Light_NoActionBar : android.R.style.Theme_Material_NoActionBar);
        super.onCreate(state);
        locator = new Locator(this);
        if (state == null) listenRequested = "com.volkanyildiz.asistan.LISTEN".equals(getIntent().getAction());
        Morning.schedule(this);
        stale = false;
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setFitsSystemWindows(true);
        int p = dp(16);
        root.setPadding(0, p, 0, 0);

        ShimmerText title = new ShimmerText(this);
        title.color = theme.glow;
        title.animated = prefs.getBoolean("fx", true);
        title.setText("Y I L D I Z");
        title.setTextSize(28);
        title.setTextColor(theme.glow);
        title.setGravity(Gravity.CENTER_HORIZONTAL);
        title.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        FrameLayout header = new FrameLayout(this);
        header.addView(title, new FrameLayout.LayoutParams(-1, -2));
        TextView gear = label("⚙", 28, theme.glow);
        gear.setContentDescription("Ayarlar");
        gear.setPadding(dp(14), 0, dp(14), 0);
        gear.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { settings(); }
        });
        header.addView(gear, new FrameLayout.LayoutParams(-2, -2, Gravity.RIGHT));
        root.addView(header);
        root.addView(label("Kurucu: Volkan Yıldız", 15, Color.LTGRAY));

        chat = new ChatView(this, theme);
        chat.animated = prefs.getBoolean("fx", true);
        if (ChatView.empty()) chat.add("Sistem hazır. Robota ya da mikrofona dokunup konuşun, yazın ya da kamerayla bir şey sorun. "
                + "Yapay zekâ için Ayarlar'dan Gemini API anahtarınızı girin. Komutları görmek için \"yardım\" deyin.");
        View robot = new View(this);
        robot.setContentDescription("Konuş");
        robot.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { if (!busy) listen(); }
        });
        robot.setOnTouchListener(new View.OnTouchListener() {
            public boolean onTouch(View v, MotionEvent e) {
                // Sürükleyince çekirdek döner; dokunma (sürüklemeden) mikrofonu açar
                int action = e.getActionMasked();
                if (action == MotionEvent.ACTION_DOWN) { touchX = e.getX(); touchY = e.getY(); moved = 0; }
                else if (core3d != null) {
                    float dx = e.getX() - touchX, dy = e.getY() - touchY;
                    touchX = e.getX();
                    touchY = e.getY();
                    if (action == MotionEvent.ACTION_MOVE) {
                        moved += Math.abs(dx) + Math.abs(dy);
                        core3d.drag(dx / v.getWidth() * 3, dy / v.getWidth() * 3, true);
                    } else {
                        core3d.drag(0, 0, false);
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
        root.addView(robot, new LinearLayout.LayoutParams(-1, 0, 6));
        root.addView(chat, new LinearLayout.LayoutParams(-1, 0, 4));

        input = new EditText(this);
        input.setHint("Komut yazın");
        input.setTextColor(theme.text);
        input.setHintTextColor(Color.GRAY);
        GradientDrawable pill = new GradientDrawable();
        pill.setCornerRadius(dp(26));
        pill.setColor(theme.panel);
        pill.setStroke(dp(1), (theme.accent & 0x00FFFFFF) | 0x88000000);
        input.setBackground(pill);
        input.setPadding(dp(18), dp(12), dp(18), dp(12));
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
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(10), dp(6), dp(8), dp(6));
        row.addView(input, new LinearLayout.LayoutParams(0, -2, 1));
        micButton = new MicButton(this, theme);
        micButton.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { if (!busy) listen(); }
        });
        row.addView(micButton, new LinearLayout.LayoutParams(dp(60), dp(60)));
        root.addView(row);

        LinearLayout tiles = new LinearLayout(this);
        int[] order = {TileView.CAMERA, 0, 1, 2, 3, 4, 5, 6, 7, 8};
        for (int i = 0; i < order.length; i++) {
            final int kind = order[i];
            TileView tile = new TileView(this, kind, theme);
            tile.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    if (prefs.getBoolean("fx", true)) v.animate().rotationXBy(360).setStartDelay(0).setDuration(450);
                    tile(kind);
                }
            });
            tile.setOnTouchListener(new View.OnTouchListener() {
                public boolean onTouch(View v, MotionEvent e) {
                    int a = e.getActionMasked();
                    float k = a == MotionEvent.ACTION_DOWN ? .9f : 1;
                    if (a != MotionEvent.ACTION_MOVE) v.animate().scaleX(k).scaleY(k).setStartDelay(0).setDuration(120);
                    return false;
                }
            });
            if (state == null && prefs.getBoolean("fx", true)) {
                tile.setAlpha(0);
                tile.setTranslationY(dp(60));
                tile.animate().alpha(1).translationY(0).setStartDelay(200 + i * 60).setDuration(350);
            }
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(76), dp(70));
            lp.setMargins(dp(3), dp(3), dp(3), dp(6));
            tiles.addView(tile, lp);
        }
        HorizontalScrollView strip = new HorizontalScrollView(this);
        strip.setHorizontalScrollBarEnabled(false);
        strip.addView(tiles);
        root.addView(strip);
        // Simge şeridi kavisli görünür: kenardakiler içe döner
        final HorizontalScrollView curved = strip;
        final LinearLayout icons = tiles;
        final Runnable curve = new Runnable() {
            public void run() {
                if (curved.getWidth() == 0) return;
                float middle = curved.getScrollX() + curved.getWidth() / 2f;
                for (int i = 0; i < icons.getChildCount(); i++) {
                    View t = icons.getChildAt(i);
                    float off = Math.max(-1, Math.min(1, (t.getLeft() + t.getWidth() / 2f - middle) / (curved.getWidth() / 2f)));
                    t.setRotationY(-42 * off);
                }
            }
        };
        strip.setOnScrollChangeListener(new View.OnScrollChangeListener() {
            public void onScrollChange(View v, int x, int y, int oldX, int oldY) { curve.run(); }
        });
        strip.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
            public void onLayoutChange(View v, int a, int b, int c, int d, int e, int f, int g, int h) { curve.run(); }
        });
        // Başlık ve sohbet açılışta 3 boyutlu olarak yerine döner; telefon eğilince de hafifçe döner
        if (state == null && prefs.getBoolean("fx", true)) {
            header.setRotationX(-90);
            header.animate().rotationX(0).setStartDelay(150).setDuration(700);
            chat.setRotationX(55);
            chat.setAlpha(0);
            chat.animate().rotationX(0).alpha(1).setStartDelay(350).setDuration(700);
        }
        final View heading = header;
        parallax = new Tilt(this, new Tilt.Listener() {
            public void tilt(float x, float y) {
                core3d.tilt(x, y);
                heading.setRotationY(x * 14);
                chat.setRotationY(x * 6);
            }
        });

        FrameLayout frame = new FrameLayout(this);
        frame.setBackgroundColor(0xFF020A14);
        hud = new SceneView(this);
        hud.accent = theme.glow & 0x00FFFFFF;
        core3d = new CoreView(this);
        hud.core3d = core3d;
        frame.addView(core3d);
        frame.addView(hud);
        frame.addView(root);
        setContentView(frame);
        Insets.apply(this, theme.background);
        if (state == null) Updater.check(this, Updater.address(prefs), false);
        tts = new TextToSpeech(this, this);
    }

    public void onInit(int status) {
        if (status != TextToSpeech.SUCCESS) return;
        ttsReady = Voices.apply(tts, prefs);
        tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
            public void onStart(String id) { setHud(SceneView.SPEAKING); }
            public void onError(String id) { setHud(SceneView.IDLE); }
            public void onDone(String id) {
                runOnUiThread(new Runnable() {
                    public void run() {
                        hud.setState(SceneView.IDLE);
                        if (resumed && byVoice && !busy && prefs.getBoolean("loop", false)) listen();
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
        core3d.onResume();
        handler.removeCallbacks(wakeTick);
        handler.postDelayed(wakeTick, 1500);
        if (listenRequested) {
            listenRequested = false;
            handler.postDelayed(new Runnable() { public void run() { if (resumed && !busy && !mic.listening()) listen(); } }, 600);
        }
        WidgetProvider.draw(this);
        // Ayarlar ekranında tema değiştiyse veya sohbet silindiyse ekranı yenile
        if (stale || Theme.get(prefs.getInt("theme", 0)) != theme) recreate();
        boolean fx = prefs.getBoolean("fx", true);
        resumed = true;
        hud.animated = fx;
        hud.hologram = prefs.getBoolean("hologram", true);
        core3d.setVisibility(hud.hologram ? View.VISIBLE : View.GONE);
        chat.animated = fx;
        if (fx) parallax.start(); else parallax.stop();
        hud.invalidate();
    }

    @Override protected void onPause() {
        resumed = false;
        if (mic.listening()) stopMic();
        handler.removeCallbacks(wakeTick);
        wakeMic.cancel();
        parallax.stop();
        core3d.onPause();
        super.onPause();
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

    private void ask(final String question, final Uri image) {
        final String key = prefs.getString("key", "");
        final String model = prefs.getString("model", Gemini.DEFAULT_MODEL);
        final ArrayList<String[]> turns = new ArrayList<String[]>(history);
        turns.add(new String[]{"user", question});
        busy = true;
        hud.setState(SceneView.THINKING);
        new Thread(new Runnable() {
            public void run() {
                String text = null, error = null;
                try {
                    text = Gemini.ask(Gemini.BASE, key, model, turns, image == null ? null : encode(image));
                } catch (Gemini.ApiException e) { error = e.getMessage(); }
                catch (Exception e) { error = Gemini.explain(e, key); }
                catch (OutOfMemoryError e) { error = "Görsel çok büyük."; }
                final String reply = text, problem = error;
                runOnUiThread(new Runnable() {
                    public void run() {
                        if (isDestroyed()) return;
                        busy = false;
                        hud.setState(SceneView.IDLE);
                        if (reply == null) { answer(problem); return; }
                        history.add(new String[]{"user", question});
                        history.add(new String[]{"model", reply});
                        while (history.size() > 12) history.remove(0);
                        if (english()) say(reply); else answer(reply);
                    }
                });
            }
        }).start();
    }

    private void locate(boolean andShare) {
        share = andShare;
        if (locator.busy()) return;
        if (!locator.allowed()) { locator.ask(); return; }
        hud.setState(SceneView.LOCATING);
        append("Konum aranıyor…");
        locator.get(new Locator.Callback() {
            public void found(Location l, boolean old) {
                hud.setState(SceneView.IDLE);
                MainActivity.this.found(l, old);
            }
            public void failed(String reason) {
                hud.setState(SceneView.IDLE);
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

    @Override public void onRequestPermissionsResult(int request, String[] permissions, int[] results) {
        if (request == PHONE && results.length > 0) {
            String command = pendingCommand;
            pendingCommand = null;
            if (results[0] != PackageManager.PERMISSION_GRANTED) answer("İzin verilmedi. Telefonun uygulama ayarlarından açabilirsiniz.");
            else if (command != null) withPermission(command, Brain.handle(command));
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
            case TileView.NOTES: if (!busy) { byVoice = false; run("notlarım"); } break;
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

    private void briefing() {
        StringBuilder s = new StringBuilder("Günaydın! Bugün " + new SimpleDateFormat("d MMMM EEEE", TR).format(new Date())
                + ", saat " + new SimpleDateFormat("HH:mm", TR).format(new Date()) + ". ");
        BatteryManager bm = (BatteryManager) getSystemService(BATTERY_SERVICE);
        s.append("Pil yüzde ").append(bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)).append(". ");
        String notes = prefs.getString("notes", "");
        if (!notes.isEmpty()) s.append("Notlarınız:\n").append(notes);
        final String start = s.toString();
        if (!prefs.contains("lat")) { answer(start + "Hava durumunu eklemek için Hava bölümünü bir kez açın."); return; }
        busy = true;
        hud.setState(SceneView.THINKING);
        new Thread(new Runnable() {
            public void run() {
                String text = "Hava durumu alınamadı.";
                try {
                    text = Weather.fetch(Double.parseDouble(prefs.getString("lat", "0")),
                            Double.parseDouble(prefs.getString("lon", "0")), prefs.getString("place", "")).summary(0);
                } catch (Exception e) { /* yukarıdaki ileti kullanılır */ }
                final String w = text;
                runOnUiThread(new Runnable() {
                    public void run() {
                        if (isDestroyed()) return;
                        busy = false;
                        hud.setState(SceneView.IDLE);
                        answer(start + "\n" + w);
                    }
                });
            }
        }).start();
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
        if (!prefs.getBoolean("sfx", true)) return;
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
        if (!SpeechRecognizer.isRecognitionAvailable(this)) { listenWithDialog(); return; }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, MIC);
            return;
        }
        beep();
        hud.setState(SceneView.LISTENING);
        micButton.set(true, 0);
        input.setHint("Dinliyorum…");
        try {
            mic.start(this, english() ? "en-US" : "tr-TR", new Mic.Callback() {
                public void level(float level) {
                    hud.level = level;
                    micButton.set(true, level);
                }
                public void partial(String text) { input.setHint(text); }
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
        hud.level = -1;
        hud.setState(SceneView.IDLE);
        micButton.set(false, 0);
        input.setHint("Komut yazın");
    }

    private void listenWithDialog() {
        Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, english() ? "en-US" : "tr-TR");
        try { beep(); startActivityForResult(i, VOICE); hud.setState(SceneView.LISTENING); }
        catch (Exception e) { answer("Bu telefonda ses tanıma bulunamadı. Google uygulamasını kontrol edin."); }
    }

    private void camera() {
        if (mic.listening()) stopMic();
        byVoice = false;
        if (tts != null) tts.stop();
        startActivityForResult(new Intent(this, CameraActivity.class), PHOTO);
    }

    @Override protected void onActivityResult(int request, int result, Intent data) {
        hud.setState(SceneView.IDLE);
        if (request == IMAGE && result == RESULT_OK && data != null && data.getData() != null) {
            String q = input.getText().toString().trim();
            if (q.isEmpty()) q = "Bu görselde ne var? Kısaca açıkla.";
            input.setText("");
            byVoice = false;
            append("Siz: [görsel] " + q);
            ask(q, data.getData());
            return;
        }
        if (request == PHOTO && result == RESULT_OK && data != null && data.getStringExtra("path") != null) {
            if (prefs.getString("key", "").isEmpty()) { answer("Fotoğraf sormak için Ayarlar'dan API anahtarınızı girin."); return; }
            if (busy) return;
            String q = input.getText().toString().trim();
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
        append("Siz: " + command);
        if (english()) { runEnglish(command); return; }
        Brain.Reply r = Brain.handle(command);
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
            case NOTE_ADD:
                prefs.edit().putString("notes", prefs.getString("notes", "") + "• " + r.text + "\n").apply();
                answer("Not alındı.");
                break;
            case NOTE_LIST:
                String notes = prefs.getString("notes", "");
                answer(notes.isEmpty() ? "Hiç notunuz yok." : "Notlarınız:\n" + notes);
                break;
            case NOTE_CLEAR:
                new AlertDialog.Builder(this).setMessage("Tüm notlar silinsin mi?")
                        .setPositiveButton("Sil", new DialogInterface.OnClickListener() {
                            public void onClick(DialogInterface d, int w) {
                                prefs.edit().remove("notes").apply();
                                answer("Notlar silindi.");
                            }
                        }).setNegativeButton("Vazgeç", null).show();
                break;
            case SIM: answer(r.text); simulate(r.hour); break;
            case UPDATE: Updater.check(this, Updater.address(prefs), true); break;
            case APP:
                if (openApp(r.text)) break;
                if (prefs.getString("key", "").isEmpty()) answer("Bu adda bir uygulama bulamadım.");
                else ask(command, null);
                break;
            case AI:
                if (!prefs.getString("key", "").isEmpty()) ask(r.text, null);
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
            case STOP: byVoice = false; if (tts != null) tts.stop(); hud.setState(SceneView.IDLE); break;
            case REPEAT: answer(lastAnswer.isEmpty() ? "Henüz bir yanıt vermedim." : lastAnswer); break;
            case MEDIA: media(r.hour); break;
            case BRIEF: briefing(); break;
            case HISTORY: startActivity(new Intent(this, HistoryActivity.class)); break;
            case AGENDA: case CALL_CONTACT: case MESSAGE: withPermission(command, r); break;
            case ADD_EVENT: addEvent(r); break;
            case REMIND:
                open(new Intent(AlarmClock.ACTION_SET_ALARM).putExtra(AlarmClock.EXTRA_HOUR, r.hour)
                        .putExtra(AlarmClock.EXTRA_MINUTES, r.minute).putExtra(AlarmClock.EXTRA_MESSAGE, r.text),
                        "Hatırlatma alarmı kuruluyor: " + r.text);
                break;
            default: answer(r.text);
        }
    }

    private Intent web(String url) { return new Intent(Intent.ACTION_VIEW, Uri.parse(url)); }

    private void open(Intent i, String message) {
        try { startActivity(i); answer(message); }
        catch (Exception e) { answer("Bunu açacak bir uygulama bulunamadı."); }
    }

    private boolean english() { return prefs.getBoolean("english", false); }

    private void wake() {
        if (!prefs.getBoolean("wake", false) || busy || mic.listening() || wakeMic.listening() || !hasWindowFocus()) return;
        if (tts != null && tts.isSpeaking()) return;
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) return;
        if (!SpeechRecognizer.isRecognitionAvailable(this)) return;
        try {
            wakeMic.start(this, "tr-TR", new Mic.Callback() {
                public void level(float level) { }
                public void partial(String text) { }
                public void failed(String reason) { }
                public void done(String text) {
                    String command = Wake.command(text);
                    if (command == null || !resumed || busy) return;
                    if (command.isEmpty()) listen();
                    else { beep(); byVoice = true; run(command); }
                }
            });
        } catch (RuntimeException e) { wakeMic.cancel(); }
    }

    private void withPermission(String command, Brain.Reply r) {
        String needed = r.type == Brain.Type.AGENDA ? Manifest.permission.READ_CALENDAR : Manifest.permission.READ_CONTACTS;
        if (checkSelfPermission(needed) != PackageManager.PERMISSION_GRANTED) {
            pendingCommand = command;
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
        Intent i = new Intent(Intent.ACTION_INSERT, CalendarContract.Events.CONTENT_URI).putExtra("title", r.text.substring(1));
        if (r.hour >= 0) {
            begin.set(Calendar.HOUR_OF_DAY, r.hour);
            begin.set(Calendar.MINUTE, r.minute);
            begin.set(Calendar.SECOND, 0);
            i.putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, begin.getTimeInMillis())
                    .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, begin.getTimeInMillis() + 3600000);
        }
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
        lastAnswer = s;
        append("Asistan: " + s);
        if (ttsReady && prefs.getBoolean("voice", true)) tts.speak(s, TextToSpeech.QUEUE_FLUSH, null, "reply");
    }

    private void append(String s) {
        chat.add(s);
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
        locator.cancel();
        mic.cancel();
        wakeMic.cancel();
        handler.removeCallbacks(wakeTick);
        if (tone != null) tone.release();
        if (tts != null) tts.shutdown();
        super.onDestroy();
    }
}
