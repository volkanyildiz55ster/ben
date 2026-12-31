package com.volkanyildiz.asistan;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;

/** Günlük özete eklenen takvim ve e-posta bölümleri. */
final class Summary {
    static boolean calendar(Context c) {
        return c.getSharedPreferences("ayarlar", Context.MODE_PRIVATE).getBoolean("ozetTakvim", true);
    }

    static boolean canReadCalendar(Context c) {
        return c.checkSelfPermission(Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED;
    }

    /** Açık ve izinli bölümler; hiçbiri yoksa "". */
    static String extras(Context c) {
        StringBuilder b = new StringBuilder();
        if (Google.connected(c)) { // ağ kullanır; yalnızca arka plandan çağrılır
            if (calendar(c)) b.append('\n').append(Google.agenda(c, 0));
            return b.append('\n').append(Google.mail(c)).toString();
        }
        if (calendar(c) && canReadCalendar(c)) {
            try { b.append('\n').append(Phone.agenda(c, 0)); }
            catch (RuntimeException e) { b.append("\nTakvim okunamadı."); }
        }
        if (MailListener.enabled(c)) b.append('\n').append(MailListener.summary(c));
        return b.toString();
    }
}
