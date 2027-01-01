package com.volkanyildiz.asistan;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** İlaç ve alışkanlık takibi: saatinde sorar, "Yaptım" denince işaretler, yapılmadıysa yarım saat sonra bir kez daha sorar. */
public class Habits extends BroadcastReceiver {
    private static final String ASK = "com.volkanyildiz.asistan.TAKIP_SOR", AGAIN = "com.volkanyildiz.asistan.TAKIP_TEKRAR",
            DONE = "com.volkanyildiz.asistan.TAKIP_YAPILDI";

    static final class Item {
        long id;
        String name;
        /** Gün içindeki dakika ve haftalık gün maskesi (bit 0 = Pazar). */
        int minute, days;
        Set<Integer> done = new HashSet<Integer>();

        boolean today() { return done.contains(Daily.day(System.currentTimeMillis())); }
        String clock() { return String.format(java.util.Locale.US, "%02d:%02d", minute / 60, minute % 60); }
    }

    static synchronized void add(Context c, String name, int minute, int days) {
        ContentValues v = new ContentValues();
        v.put("metin", name);
        v.put("dakika", minute);
        v.put("gunler", days);
        Item i = new Item();
        i.id = Db.get(c).open().insertOrThrow("takip", null, v);
        i.minute = minute;
        i.days = days;
        set(c, i);
    }

    static synchronized List<Item> all(Context c) {
        List<Item> out = new ArrayList<Item>();
        Cursor q = Db.get(c).open().rawQuery("SELECT _id, metin, dakika, gunler FROM takip ORDER BY dakika, _id", null);
        while (q.moveToNext()) {
            Item i = new Item();
            i.id = q.getLong(0);
            i.name = q.getString(1);
            i.minute = q.getInt(2);
            i.days = q.getInt(3);
            out.add(i);
        }
        q.close();
        for (Item i : out) {
            q = Db.get(c).open().rawQuery("SELECT gun FROM takip_gun WHERE takip=?", new String[]{String.valueOf(i.id)});
            while (q.moveToNext()) i.done.add(q.getInt(0));
            q.close();
        }
        return out;
    }

    static void mark(Context c, long id, boolean done) { mark(c, id, Daily.day(System.currentTimeMillis()), done); }

    /** day: bildirimin sorduğu gün; gece yarısından sonra işaretlense de o güne yazılır. */
    private static synchronized void mark(Context c, long id, int day, boolean done) {
        String[] key = {String.valueOf(id), String.valueOf(day)};
        Db.get(c).open().delete("takip_gun", "takip=? AND gun=?", key);
        if (!done) return;
        ContentValues v = new ContentValues();
        v.put("takip", id);
        v.put("gun", day);
        Db.get(c).open().insertOrThrow("takip_gun", null, v);
        ((NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE)).cancel(number(id));
        alarms(c).cancel(pending(c, AGAIN, id, 0));
    }

    static synchronized void delete(Context c, long id) {
        alarms(c).cancel(pending(c, ASK, id, 0));
        alarms(c).cancel(pending(c, AGAIN, id, 0));
        ((NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE)).cancel(number(id));
        Db.get(c).open().delete("takip_gun", "takip=?", new String[]{String.valueOf(id)});
        Db.get(c).open().delete("takip", "_id=?", new String[]{String.valueOf(id)});
    }

    /** Telefon açılınca, saat değişince ve uygulama açılınca yeniden kurulur. */
    static void scheduleAll(Context c) { for (Item i : all(c)) set(c, i); }

    private static int number(long id) { return 200000 + (int) id; }

    private static AlarmManager alarms(Context c) { return (AlarmManager) c.getSystemService(Context.ALARM_SERVICE); }

    private static PendingIntent pending(Context c, String action, long id, int day) {
        return PendingIntent.getBroadcast(c, 0, new Intent(c, Habits.class).setAction(action).setData(Uri.parse("yildiz://takip/" + id)).putExtra("gun", day),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private static void set(Context c, Item i) {
        at(c, ReminderParser.next(System.currentTimeMillis(), i.minute / 60, i.minute % 60, i.days), pending(c, ASK, i.id, 0));
    }

    private static void at(Context c, long when, PendingIntent p) {
        try {
            if (Reminders.exact(c)) { alarms(c).setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, when, p); return; }
        } catch (SecurityException e) { /* izin yeni kaldırıldı; yaklaşık kurulur */ }
        alarms(c).setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, when, p);
    }

    @Override public void onReceive(Context c, Intent intent) {
        if (intent.getData() == null) return;
        long id;
        try { id = Long.parseLong(intent.getData().getLastPathSegment()); }
        catch (NumberFormatException e) { return; }
        Item due = null;
        for (Item i : all(c)) if (i.id == id) due = i;
        if (due == null) return;
        int day = intent.getIntExtra("gun", 0);
        if (day == 0) day = Daily.day(System.currentTimeMillis());
        boolean done = due.done.contains(day);
        if (DONE.equals(intent.getAction())) { mark(c, id, day, true); return; }
        boolean again = AGAIN.equals(intent.getAction());
        if (!again) {
            set(c, due);
            if (!done) at(c, System.currentTimeMillis() + 30 * 60000, pending(c, AGAIN, id, day));
        }
        if (done) return;
        Notification.Builder b = Morning.builder(c, "takip", "İlaç ve alışkanlık takibi", 4);
        if (b == null) return;
        PendingIntent open = PendingIntent.getActivity(c, 3, new Intent(c, HabitsActivity.class), PendingIntent.FLAG_IMMUTABLE);
        b.setSmallIcon(R.drawable.ic_star).setContentTitle(due.name).setContentText(again ? "Henüz işaretlemedin. Yaptın mı?" : "Zamanı geldi. Yaptın mı?")
                .setContentIntent(open).setAutoCancel(true)
                .addAction(new Notification.Action.Builder(null, "Yaptım", pending(c, DONE, id, day)).build());
        ((NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE)).notify(number(id), b.build());
    }
}
