package com.volkanyildiz.asistan;

import android.content.ContentUris;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.CalendarContract;
import android.provider.ContactsContract;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Takvim ve rehber okuma (izin gerekir). */
final class Phone {
    /** day: 0 bugün, 1 yarın. */
    static String agenda(Context c, int day) {
        Calendar start = Calendar.getInstance();
        start.add(Calendar.DAY_OF_MONTH, day);
        start.set(Calendar.HOUR_OF_DAY, 0);
        start.set(Calendar.MINUTE, 0);
        start.set(Calendar.SECOND, 0);
        start.set(Calendar.MILLISECOND, 0);
        Calendar end = (Calendar) start.clone();
        end.add(Calendar.DAY_OF_MONTH, 1);
        Uri.Builder uri = CalendarContract.Instances.CONTENT_URI.buildUpon();
        ContentUris.appendId(uri, start.getTimeInMillis());
        ContentUris.appendId(uri, end.getTimeInMillis() - 1);
        Cursor q = c.getContentResolver().query(uri.build(), new String[]{"title", "begin", "allDay", "startDay", "endDay"},
                null, null, "begin ASC");
        StringBuilder out = new StringBuilder();
        String name = day == 0 ? "Bugün" : "Yarın";
        if (q != null) {
            int julian = android.text.format.Time.getJulianDay(start.getTimeInMillis(),
                    start.getTimeZone().getOffset(start.getTimeInMillis()) / 1000);
            try {
                while (q.moveToNext()) {
                    boolean all = q.getInt(2) == 1;
                    // Tüm gün etkinlikleri UTC tutulur; komşu güne taşanları ele
                    if (all && (q.getInt(3) > julian || q.getInt(4) < julian)) continue;
                    out.append('\n').append(all ? "Tüm gün" : new SimpleDateFormat("HH:mm", Voices.TR).format(new Date(q.getLong(1))))
                            .append("  ").append(q.getString(0) == null ? "(başlıksız)" : q.getString(0));
                }
            } finally { q.close(); }
        }
        return out.length() == 0 ? name + " takviminizde etkinlik yok." : name + " programınız:" + out;
    }

    /** Ada uyan kişiler: {ad, numara}. */
    static List<String[]> contacts(Context c, String name) {
        Uri uri = Uri.withAppendedPath(ContactsContract.CommonDataKinds.Phone.CONTENT_FILTER_URI, Uri.encode(name));
        Cursor q = c.getContentResolver().query(uri, new String[]{ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER}, null, null, null);
        Map<String, String[]> found = new LinkedHashMap<String, String[]>();
        if (q != null) {
            try {
                while (q.moveToNext() && found.size() < 8) {
                    String number = q.getString(1);
                    if (number != null) found.put(number.replaceAll("[^0-9+]", ""), new String[]{q.getString(0), number});
                }
            } finally { q.close(); }
        }
        return new ArrayList<String[]>(found.values());
    }
}
