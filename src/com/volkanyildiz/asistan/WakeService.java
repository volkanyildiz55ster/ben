package com.volkanyildiz.asistan;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.media.AudioManager;
import android.os.BatteryManager;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.speech.SpeechRecognizer;
import java.util.HashSet;
import java.util.Set;

/**
 * "Hey Nebula" için bildirimli ön plan servisi. Android'in ses tanımasını arka arkaya çalıştırır.
 * Yalnızca uygulama görünürken başlatılır (Android mikrofon servisini arka planda başlatmaya izin vermez).
 */
public class WakeService extends Service {
    public static final int OFF = 0, LISTENING = 1, WAITING = 2;

    /** Ana ekran görünürken söz buraya iletilir. */
    public interface Listener {
        void heard(String command);
        void changed();
    }

    private static final int NOTE = 90, ALERT = 91;
    private static final String STOP = "com.volkanyildiz.asistan.WAKE_STOP";
    private static final Set<String> holds = new HashSet<String>();
    private static WakeService running;
    private static Listener listener;
    private static String pending;
    private static long pendingAt;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Mic mic = new Mic();
    private SharedPreferences prefs;
    private PowerManager.WakeLock lock;
    private int state = OFF;
    private long started;
    private BroadcastReceiver power;

    static int state() { return running == null ? OFF : running.state; }

    static void listener(Listener l) { listener = l; }

    /** Uygulama mikrofonu kendisi kullanırken servis bekler. */
    static void hold(String who, boolean on) {
        if (on) holds.add(who); else holds.remove(who);
        if (running != null) running.refresh(on ? 0 : 600);
    }

    /** Bildirimden açılınca bekleyen komut; yoksa null. Niyet (intent) ile taşınmaz, başka uygulama gönderemez. */
    static String take() {
        String out = System.currentTimeMillis() - pendingAt < 120000 ? pending : null;
        pending = null;
        return out;
    }

    /** Uygulama görünürken çağrılır. */
    static void start(Context c) {
        if (!c.getSharedPreferences("ayarlar", MODE_PRIVATE).getBoolean("nebula", false)) return;
        if (c.checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) return;
        try {
            // startForegroundService derleme kitaplığında yok
            Context.class.getMethod("startForegroundService", Intent.class).invoke(c, new Intent(c, WakeService.class));
        } catch (Exception e) { /* sistem şu an izin vermiyor */ }
    }

    static void stop(Context c) { c.stopService(new Intent(c, WakeService.class)); }

    @Override public IBinder onBind(Intent intent) { return null; }

    @Override public void onCreate() {
        super.onCreate();
        prefs = getSharedPreferences("ayarlar", MODE_PRIVATE);
        running = this;
        lock = ((PowerManager) getSystemService(POWER_SERVICE)).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "nebula:uyandirma");
        lock.setReferenceCounted(false);
        power = new BroadcastReceiver() {
            @Override public void onReceive(Context c, Intent i) { refresh(1000); }
        };
        IntentFilter filter = new IntentFilter(Intent.ACTION_POWER_CONNECTED);
        filter.addAction(Intent.ACTION_POWER_DISCONNECTED);
        registerReceiver(power, filter);
        // hemen kapatılsa bile Android ön plan bildirimi bekler
        try { startForeground(NOTE, note("Hazırlanıyor…")); }
        catch (RuntimeException e) { stopSelf(); }
    }

    @Override public int onStartCommand(Intent intent, int flags, int id) {
        if (intent != null && STOP.equals(intent.getAction())) {
            prefs.edit().putBoolean("nebula", false).apply();
            stopSelf();
            if (listener != null) listener.changed();
            return START_NOT_STICKY;
        }
        try { startForeground(NOTE, note("Hazırlanıyor…")); }
        catch (RuntimeException e) { stopSelf(); return START_NOT_STICKY; }
        refresh(600);
        return START_NOT_STICKY;
    }

    private final Runnable next = new Runnable() {
        public void run() { listen(); }
    };

    /** Takılan tanıyıcıyı yeniden başlatır. */
    private final Runnable watchdog = new Runnable() {
        public void run() { refresh(500); }
    };

    private void refresh(long delay) {
        handler.removeCallbacks(next);
        handler.removeCallbacks(watchdog);
        mic.cancel();
        handler.postDelayed(next, delay);
    }

    private boolean charging() {
        Intent b = registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        return b != null && b.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0;
    }

    private void listen() {
        if (running != this) return;
        String wait = null;
        boolean charging = charging();
        if (prefs.getBoolean("uyanSarj", true) && !charging) wait = "Şarj bekleniyor, mikrofon kapalı";
        else if (!holds.isEmpty()) wait = "Uygulama mikrofonu kullanırken bekliyor";
        else if (((AudioManager) getSystemService(AUDIO_SERVICE)).getMode() != AudioManager.MODE_NORMAL) wait = "Arama sırasında bekliyor";
        else if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED
                || !SpeechRecognizer.isRecognitionAvailable(this)) wait = "Ses tanıma veya mikrofon izni yok";
        // ekran kapalıyken yalnızca şarjdayken uyanık tutulur
        if (wait == null && charging) lock.acquire(10 * 60000L);
        else if (lock.isHeld()) lock.release();
        if (wait != null) {
            show(WAITING, wait);
            handler.postDelayed(next, 5000);
            return;
        }
        show(LISTENING, "🎤 \"Hey Nebula\" için mikrofon açık");
        started = System.currentTimeMillis();
        try {
            mic.start(this, "tr-TR", new Mic.Callback() {
                public void level(float level) { }
                public void partial(String text) { }
                public void done(String text) {
                    handler.removeCallbacks(watchdog);
                    handler.postDelayed(next, 500);
                    String command = Wake.command(text, getSharedPreferences("ayarlar", MODE_PRIVATE).getBoolean("tekYildiz", false));
                    if (command != null) wake(command);
                }
                public void failed(String reason) {
                    handler.removeCallbacks(watchdog);
                    // hemen düşen hata tekrarlanıyorsa pil için daha uzun beklenir
                    handler.postDelayed(next, System.currentTimeMillis() - started < 1500 ? 10000 : 1000);
                }
            });
            handler.postDelayed(watchdog, 20000);
        } catch (RuntimeException e) {
            mic.cancel();
            handler.postDelayed(next, 10000);
        }
    }

    private void wake(String command) {
        if (listener != null) { listener.heard(command); return; }
        // Android arka plandan ekran açtırmaz; kullanıcı bildirime dokunur
        pending = command;
        pendingAt = System.currentTimeMillis();
        Notification.Builder b = Morning.builder(this, "uyandi", "Hey Nebula duyuldu", 4);
        if (b == null) return;
        b.setSmallIcon(R.drawable.ic_star).setContentTitle("Sizi duydum")
                .setContentText(command.isEmpty() ? "Konuşmak için dokunun" : "\"" + command + "\" için dokunun")
                .setContentIntent(PendingIntent.getActivity(this, 3, new Intent(this, MainActivity.class)
                        .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP), PendingIntent.FLAG_IMMUTABLE))
                .setAutoCancel(true);
        ((NotificationManager) getSystemService(NOTIFICATION_SERVICE)).notify(ALERT, b.build());
    }

    private String shown;

    private void show(int s, String text) {
        boolean same = s == state && text.equals(shown);
        state = s;
        shown = text;
        if (same) return;
        ((NotificationManager) getSystemService(NOTIFICATION_SERVICE)).notify(NOTE, note(text));
        if (listener != null) listener.changed();
    }

    private Notification note(String text) {
        Notification.Builder b = Morning.builder(this, "uyandirma", "Hey Nebula dinleme", 2);
        if (b == null) b = new Notification.Builder(this);
        PendingIntent stop = PendingIntent.getService(this, 4, new Intent(this, WakeService.class).setAction(STOP),
                PendingIntent.FLAG_IMMUTABLE);
        return b.setSmallIcon(R.drawable.ic_star).setContentTitle("Hey Nebula").setContentText(text)
                .setContentIntent(PendingIntent.getActivity(this, 2, new Intent(this, MainActivity.class), PendingIntent.FLAG_IMMUTABLE))
                .setOngoing(true).setOnlyAlertOnce(true)
                .addAction(new Notification.Action.Builder(R.drawable.ic_star, "Kapat", stop).build()).build();
    }

    @Override public void onDestroy() {
        running = null;
        handler.removeCallbacksAndMessages(null);
        mic.cancel();
        if (lock.isHeld()) lock.release();
        unregisterReceiver(power);
        if (listener != null) listener.changed();
        super.onDestroy();
    }
}
