package com.volkanyildiz.asistan;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import java.util.ArrayList;
import java.util.List;

/** Notlar ve yapılacaklar; yalnızca cihazdaki veritabanında durur. */
final class Notes {
    static final String NOTES = "notlar", TODOS = "gorevler";

    static final class Item {
        long id, time;
        String text;
        boolean done;
    }

    static boolean enabled(Context c) {
        return c.getSharedPreferences("ayarlar", Context.MODE_PRIVATE).getBoolean("notlar", true);
    }

    static void add(Context c, String table, String text) {
        if (text.trim().isEmpty()) return;
        ContentValues v = new ContentValues();
        v.put("zaman", System.currentTimeMillis());
        v.put("metin", text.trim());
        Db.get(c).open().insert(table, null, v);
    }

    /** Eskiden yeniye; yapılacaklarda bitmemişler önde. */
    static List<Item> all(Context c, String table) {
        boolean todos = TODOS.equals(table);
        List<Item> out = new ArrayList<Item>();
        Cursor q = Db.get(c).open().rawQuery("SELECT _id, zaman, metin" + (todos ? ", bitti" : "") + " FROM " + table
                + " ORDER BY " + (todos ? "bitti, " : "") + "_id", null);
        while (q.moveToNext()) {
            Item i = new Item();
            i.id = q.getLong(0);
            i.time = q.getLong(1);
            i.text = q.getString(2);
            i.done = todos && q.getInt(3) == 1;
            out.add(i);
        }
        q.close();
        return out;
    }

    static void done(Context c, long id, boolean done) {
        ContentValues v = new ContentValues();
        v.put("bitti", done ? 1 : 0);
        Db.get(c).open().update(TODOS, v, "_id=?", new String[]{String.valueOf(id)});
    }

    static void delete(Context c, String table, long id) {
        Db.get(c).open().delete(table, "_id=?", new String[]{String.valueOf(id)});
    }

    /** Silineni eski sırasına geri koyar. */
    static void restore(Context c, String table, Item i) {
        ContentValues v = new ContentValues();
        v.put("_id", i.id);
        v.put("zaman", i.time);
        v.put("metin", i.text);
        if (TODOS.equals(table)) v.put("bitti", i.done ? 1 : 0);
        Db.get(c).open().insert(table, null, v);
    }

    static void clear(Context c, String table) {
        Db.get(c).open().delete(table, null, null);
    }

    /** "• metin" satırları; yapılacaklarda yalnızca bitmemişler. Boşsa "". */
    static String text(Context c, String table) {
        StringBuilder b = new StringBuilder();
        for (Item i : all(c, table)) if (!i.done) b.append("• ").append(i.text).append('\n');
        return b.toString();
    }
}
