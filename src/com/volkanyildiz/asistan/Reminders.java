package com.volkanyildiz.asistan;

import android.app.AlarmManager;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.media.AudioManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/** Hatırlatıcıları saklar, AlarmManager ile kurar; zamanı gelince bildirir ve sesli okur. */
public class Reminders extends BroadcastReceiver {
    private static final String FIRE = "com.volkanyildiz.asistan.HATIRLAT";

    static final class Item {
        long id, when;
        int days;
        String text;
    }

    private static SharedPreferences prefs(Context c) { return c.getSharedPreferences("ayarlar", Context.MODE_PRIVATE); }

    static boolean enabled(Context c) { return prefs(c).getBoolean("hatirlat", true); }

    static synchronized void add(Context c, String text, long when, int days) {
        ContentValues v = new ContentValues();
        v.put("metin", text);
        v.put("zaman", when);
        v.put("gunler", days);
        Item i = new Item();
        i.id = Db.get(c).open().insert("hatirlaticilar", null, v);
        i.when = when;
        set(c, i);
    }

    /** En yakın zaman başta. */
    static synchronized List<Item> all(Context c) {
        List<Item> out = new ArrayList<Item>();
        Cursor q = Db.get(c).open().rawQuery("SELECT _id, metin, zaman, gunler FROM hatirlaticilar ORDER BY zaman", null);
        while (q.moveToNext()) {
            Item i = new Item();
            i.id = q.getLong(0);
            i.text = q.getString(1);
            i.when = q.getLong(2);
            i.days = q.getInt(3);
            out.add(i);
        }
        q.close();
        return out;
    }

    static synchronized void cancel(Context c, long id) {
        ((AlarmManager) c.getSystemService(Context.ALARM_SERVICE)).cancel(pending(c, id));
        Db.get(c).open().delete("hatirlaticilar", "_id=?", new String[]{String.valueOf(id)});
    }

    /** Telefon açılınca, saat değişince ve uygulama açılınca hepsi yeniden kurulur. */
    static synchronized void scheduleAll(Context c) {
        boolean on = enabled(c);
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        for (Item i : all(c)) {
            if (on) set(c, i);
            else am.cancel(pending(c, i.id));
        }
    }

    private static PendingIntent pending(Context c, long id) {
        Intent i = new Intent(c, Reminders.class).setAction(FIRE).setData(Uri.parse("nebula://hatirlatici/" + id));
        return PendingIntent.getBroadcast(c, 0, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    /** Android 12+ tam saatli alarm için kullanıcı izni gerekir. */
    static boolean exact(Context c) {
        if (Build.VERSION.SDK_INT < 31) return true;
        try {
            return (Boolean) AlarmManager.class.getMethod("canScheduleExactAlarms").invoke(c.getSystemService(Context.ALARM_SERVICE));
        } catch (Exception e) { return false; }
    }

    static boolean notifications(Context c) {
        try {
            return (Boolean) NotificationManager.class.getMethod("areNotificationsEnabled").invoke(c.getSystemService(Context.NOTIFICATION_SERVICE));
        } catch (Exception e) { return true; }
    }

    private static void set(Context c, Item i) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        try {
            if (exact(c)) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, i.when, pending(c, i.id));
            else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, i.when, pending(c, i.id));
        } catch (SecurityException e) { am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, i.when, pending(c, i.id)); }
    }

    @Override public void onReceive(Context context, Intent intent) {
        if (!FIRE.equals(intent.getAction()) || intent.getData() == null) {
            Habits.scheduleAll(context);
            scheduleAll(context); // izin verildi veya saat değişti
            return;
        }
        if (!enabled(context)) return;
        long id;
        try { id = Long.parseLong(intent.getData().getLastPathSegment()); }
        catch (NumberFormatException e) { return; }
        Item due = null;
        synchronized (Reminders.class) {
            long now = System.currentTimeMillis();
            for (Item i : all(context)) if (i.id == id && i.when <= now + 60000) due = i;
            if (due == null) return;
            if (due.days == 0) cancel(context, id);
            else {
                Calendar at = Calendar.getInstance();
                at.setTimeInMillis(due.when);
                Item next = new Item();
                next.id = id;
                next.when = ReminderParser.next(Math.max(now, due.when), at.get(Calendar.HOUR_OF_DAY), at.get(Calendar.MINUTE), due.days);
                ContentValues v = new ContentValues();
                v.put("zaman", next.when);
                Db.get(context).open().update("hatirlaticilar", v, "_id=?", new String[]{String.valueOf(id)});
                set(context, next);
            }
        }
        boolean late = System.currentTimeMillis() - due.when > 10 * 60000;
        String title = late ? "Gecikmiş hatırlatma (" + ReminderParser.describe(due.when, 0) + ")" : "Hatırlatma";
        Morning.show(context, "reminders", "Hatırlatıcılar", 1000 + (int) id, title, due.text, 4);
        AudioManager audio = (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);
        if (prefs(context).getBoolean("hatirlatSes", true) && audio.getRingerMode() == AudioManager.RINGER_MODE_NORMAL)
            speak(context.getApplicationContext(), "Hatırlatma: " + due.text);
    }

    /** Alıcı kapanmadan konuşabilmek için en çok 9 saniye bekler. */
    private void speak(final Context c, final String text) {
        final PendingResult pending = goAsync();
        final Handler handler = new Handler(Looper.getMainLooper());
        final TextToSpeech[] tts = new TextToSpeech[1];
        final boolean[] done = {false};
        final Runnable finish = new Runnable() {
            public void run() {
                if (done[0]) return;
                done[0] = true;
                if (tts[0] != null) tts[0].shutdown();
                pending.finish();
            }
        };
        handler.postDelayed(finish, 9000);
        tts[0] = new TextToSpeech(c, new TextToSpeech.OnInitListener() {
            public void onInit(int status) {
                if (done[0]) return;
                if (status != TextToSpeech.SUCCESS) { handler.post(finish); return; }
                Voices.apply(tts[0], prefs(c));
                tts[0].setOnUtteranceProgressListener(new UtteranceProgressListener() {
                    public void onStart(String id) { }
                    public void onDone(String id) { handler.post(finish); }
                    public void onError(String id) { handler.post(finish); }
                });
                Bundle stream = new Bundle();
                stream.putInt(TextToSpeech.Engine.KEY_PARAM_STREAM, AudioManager.STREAM_NOTIFICATION);
                tts[0].speak(text, TextToSpeech.QUEUE_FLUSH, stream, "hatirlat");
            }
        });
    }
}
