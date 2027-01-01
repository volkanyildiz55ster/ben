package com.volkanyildiz.asistan;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import java.util.Calendar;

/** Her gün seçilen saatte günlük özet bildirimi. Açılışta yeniden kurulur. */
public class Morning extends BroadcastReceiver {
    static final String SHOW = "com.volkanyildiz.asistan.MORNING";

    public static void schedule(Context c) {
        SharedPreferences p = c.getSharedPreferences("ayarlar", Context.MODE_PRIVATE);
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        PendingIntent pi = PendingIntent.getBroadcast(c, 1, new Intent(c, Morning.class).setAction(SHOW),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        am.cancel(pi);
        if (!p.getBoolean("notify", false)) return;
        Calendar when = Calendar.getInstance();
        when.set(Calendar.HOUR_OF_DAY, p.getInt("notifyHour", 8));
        when.set(Calendar.MINUTE, p.getInt("notifyMinute", 0));
        when.set(Calendar.SECOND, 0);
        if (when.getTimeInMillis() <= System.currentTimeMillis() + 60000) when.add(Calendar.DAY_OF_MONTH, 1);
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, when.getTimeInMillis(), pi);
    }

    @Override public void onReceive(final Context context, Intent intent) {
        schedule(context);
        if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())
                && context.getSharedPreferences("ayarlar", Context.MODE_PRIVATE).getBoolean("nebula", false))
            show(context, "uyandirma_bilgi", "Hey Yıldız bilgisi", 92, "Hey Yıldız duraklatıldı",
                    "Telefon yeniden başladı. Dinlemeyi açmak için uygulamaya dokunun.");
        if (!SHOW.equals(intent.getAction())) {
            Reminders.scheduleAll(context);
            Habits.scheduleAll(context);
            Focus.arm(context);
            QuakeJob.schedule(context);
        }
        if (!SHOW.equals(intent.getAction())) context.sendBroadcast(new Intent(context, Prayer.class).setAction(Prayer.REFRESH));
        if (!SHOW.equals(intent.getAction())) return;
        final PendingResult pending = goAsync();
        new Thread(new Runnable() {
            public void run() {
                try {
                    String weather = WidgetProvider.refresh(context);
                    // Telefon yeni uyandıysa bildirim dinleyicisinin bağlanması için kısa süre tanınır
                    if (MailListener.enabled(context)) try { Thread.sleep(1500); } catch (InterruptedException e) { /* beklemeden devam */ }
                    String notes = Notes.enabled(context) ? Notes.text(context, Notes.NOTES) : "";
                    show(context, "morning", "Günlük özet", 1, "Günaydın!", (weather.isEmpty() ? "Güne hazır mısınız?" : weather) + (notes.isEmpty() ? "" : "\nNotlar:\n" + notes) + Summary.extras(context));
                } finally { pending.finish(); }
            }
        }).start();
    }

    /** Kanalı kurulmuş bildirim hazırlayıcısı; kurulamazsa null. */
    static Notification.Builder builder(Context c, String id, String name, int importance) {
        Notification.Builder b = new Notification.Builder(c);
        if (Build.VERSION.SDK_INT >= 26) {
            // NotificationChannel derleme kitaplığında yok, bu yüzden yansıma kullanılır
            try {
                Class<?> type = Class.forName("android.app.NotificationChannel");
                Object channel = type.getConstructor(String.class, CharSequence.class, int.class).newInstance(id, name, importance);
                NotificationManager.class.getMethod("createNotificationChannel", type)
                        .invoke(c.getSystemService(Context.NOTIFICATION_SERVICE), channel);
                Notification.Builder.class.getMethod("setChannelId", String.class).invoke(b, id);
            } catch (Exception e) { return null; }
        }
        return b;
    }

    static void show(Context c, String id, String name, int number, String title, String text) {
        show(c, id, name, number, title, text, 3);
    }

    static void show(Context c, String id, String name, int number, String title, String text, int importance) {
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        Notification.Builder b = builder(c, id, name, importance);
        if (b == null) return;
        PendingIntent open = PendingIntent.getActivity(c, 2, new Intent(c, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
        b.setSmallIcon(R.drawable.ic_star).setContentTitle(title).setContentText(text)
                .setStyle(new Notification.BigTextStyle().bigText(text)).setContentIntent(open).setAutoCancel(true);
        nm.notify(number, b.build());
    }
}
