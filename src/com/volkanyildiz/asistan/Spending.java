package com.volkanyildiz.asistan;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/** Harcama kayıtları; yalnızca telefonda durur. */
final class Spending {
    static final class Item {
        long id, when, cents;
        int kind;
        String note;
    }

    static void add(Context c, Daily.Spend s) {
        ContentValues v = new ContentValues();
        v.put("zaman", System.currentTimeMillis());
        v.put("kurus", s.cents);
        v.put("tur", s.kind);
        v.put("metin", s.note);
        Db.get(c).open().insertOrThrow("harcamalar", null, v);
    }

    static void delete(Context c, long id) { Db.get(c).open().delete("harcamalar", "_id=?", new String[]{String.valueOf(id)}); }

    /** back: kaç ay öncesi; 0 bu ay. Ayın ilk anı. */
    static long month(int back) {
        Calendar c = Calendar.getInstance();
        c.set(Calendar.DAY_OF_MONTH, 1);
        for (int f : new int[]{Calendar.HOUR_OF_DAY, Calendar.MINUTE, Calendar.SECOND, Calendar.MILLISECOND}) c.set(f, 0);
        c.add(Calendar.MONTH, -back);
        return c.getTimeInMillis();
    }

    /** En yeni başta. */
    static List<Item> between(Context c, long from, long to) {
        List<Item> out = new ArrayList<Item>();
        Cursor q = Db.get(c).open().rawQuery("SELECT _id, zaman, kurus, tur, metin FROM harcamalar WHERE zaman >= ? AND zaman < ? ORDER BY zaman DESC, _id DESC",
                new String[]{String.valueOf(from), String.valueOf(to)});
        while (q.moveToNext()) {
            Item i = new Item();
            i.id = q.getLong(0);
            i.when = q.getLong(1);
            i.cents = q.getLong(2);
            i.kind = Math.max(0, Math.min(Daily.KINDS.length - 1, q.getInt(3)));
            i.note = q.getString(4);
            out.add(i);
        }
        q.close();
        return out;
    }

    static long[] totals(List<Item> items) {
        long[] t = new long[Daily.KINDS.length];
        for (Item i : items) t[i.kind] += i.cents;
        return t;
    }
}
