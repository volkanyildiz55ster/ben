package com.volkanyildiz.asistan;

import android.app.Notification;
import android.content.ComponentName;
import android.content.Context;
import android.content.SharedPreferences;
import android.provider.Settings;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Bildirim erişimi (isteğe bağlı). E-posta özeti açıksa yalnızca Gmail'in ekranda duran bildirimlerinden
 * gönderen ve konuyu okur.
 * Hiçbir şey saklamaz veya göndermez; posta kutusuna erişmez, mail gönderemez ve silemez.
 */
public class MailListener extends NotificationListenerService {
    private static final String GMAIL = "com.google.android.gm";
    private static final int LIMIT = 5;
    private static volatile MailListener connected;

    @Override public void onListenerConnected() { connected = this; }

    public void onListenerDisconnected() { connected = null; }

    @Override public void onDestroy() {
        connected = null;
        super.onDestroy();
    }

    static boolean enabled(Context c) {
        SharedPreferences p = c.getSharedPreferences("ayarlar", Context.MODE_PRIVATE);
        return p.getBoolean("eposta", false);
    }

    /** Kullanıcı telefon ayarlarından bildirim erişimi verdi mi? */
    static boolean allowed(Context c) {
        String list = Settings.Secure.getString(c.getContentResolver(), "enabled_notification_listeners");
        return list != null && list.contains(new ComponentName(c, MailListener.class).flattenToString());
    }

    /** Özet metni; her durumda ne olduğunu söyler. */
    static String summary(Context c) {
        if (!allowed(c)) return "E-posta özeti için bildirim erişimi verilmemiş.";
        MailListener service = connected;
        if (service == null) {
            try {
                NotificationListenerService.class.getMethod("requestRebind", ComponentName.class)
                        .invoke(null, new ComponentName(c, MailListener.class));
            } catch (Exception e) { /* sistem kendisi bağlar */ }
            return "E-postalar henüz okunamıyor; birazdan yeniden deneyin.";
        }
        Set<String> found = new LinkedHashSet<String>();
        try {
            for (StatusBarNotification n : service.getActiveNotifications()) {
                if (!GMAIL.equals(n.getPackageName())) continue;
                Notification note = n.getNotification();
                if ((note.flags & Notification.FLAG_GROUP_SUMMARY) != 0 || note.extras == null) continue;
                CharSequence from = note.extras.getCharSequence(Notification.EXTRA_TITLE);
                CharSequence subject = note.extras.getCharSequence(Notification.EXTRA_TEXT);
                if (from == null || subject == null) continue;
                // yalnızca konu satırı; ileti gövdesi alınmaz
                found.add("• " + from + ": " + subject.toString().split("\n", 2)[0]);
            }
        } catch (RuntimeException e) { return "E-postalar okunamadı."; }
        if (found.isEmpty()) return "Okunmamış Gmail bildirimi yok.";
        StringBuilder out = new StringBuilder("Okunmamış e-postalar (" + found.size() + "):");
        int i = 0;
        for (String line : found) {
            if (i++ == LIMIT) break;
            out.append('\n').append(line);
        }
        return out.toString();
    }
}
