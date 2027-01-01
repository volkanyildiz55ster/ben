package com.volkanyildiz.asistan;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import java.io.File;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Locale;

/** Cihazdaki SQLite veritabanı. Veriler telefondan dışarı çıkmaz. */
final class Db extends SQLiteOpenHelper {
    private static Db instance;
    private final File legacy;
    private final Context context;

    static synchronized Db get(Context c) {
        if (instance == null) instance = new Db(c.getApplicationContext());
        return instance;
    }

    private Db(Context c) {
        super(c, "nebula.db", null, 4);
        context = c;
        legacy = new File(c.getFilesDir(), "history.txt");
    }

    @Override public void onCreate(SQLiteDatabase db) {
        // zaman: milisaniye; kucuk: Türkçe küçük harfli kopya (SQLite İ/ı harflerini eşleştiremez)
        notes(db);
        reminders(db);
        db.execSQL("CREATE TABLE gecmis(_id INTEGER PRIMARY KEY AUTOINCREMENT, zaman INTEGER NOT NULL, metin TEXT NOT NULL, kucuk TEXT NOT NULL, sohbet INTEGER NOT NULL DEFAULT 0)");
    }

    @Override public void onUpgrade(SQLiteDatabase db, int from, int to) {
        if (from < 2) notes(db);
        if (from < 3) reminders(db);
        // sohbet: mesajın konuşması; eski kayıtlarda 0 kalır ve saatlerine göre gruplanır
        if (from < 4) db.execSQL("ALTER TABLE gecmis ADD COLUMN sohbet INTEGER NOT NULL DEFAULT 0");
    }

    private static void reminders(SQLiteDatabase db) {
        // gunler: haftalık tekrar maskesi, 0 ise bir kez
        db.execSQL("CREATE TABLE hatirlaticilar(_id INTEGER PRIMARY KEY AUTOINCREMENT, metin TEXT NOT NULL, zaman INTEGER NOT NULL, gunler INTEGER NOT NULL)");
    }

    private static void notes(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE notlar(_id INTEGER PRIMARY KEY AUTOINCREMENT, zaman INTEGER NOT NULL, metin TEXT NOT NULL)");
        db.execSQL("CREATE TABLE gorevler(_id INTEGER PRIMARY KEY AUTOINCREMENT, zaman INTEGER NOT NULL, metin TEXT NOT NULL, bitti INTEGER NOT NULL DEFAULT 0)");
    }

    /** Eskiden ayarlarda tutulan notları bir kez tabloya taşır. */
    private void importNotes(SQLiteDatabase db) {
        android.content.SharedPreferences p = context.getSharedPreferences("ayarlar", Context.MODE_PRIVATE);
        if (!p.contains("notes")) return;
        db.beginTransaction();
        try {
            for (String line : p.getString("notes", "").split("\n")) {
                String text = line.startsWith("• ") ? line.substring(2).trim() : line.trim();
                if (text.isEmpty()) continue;
                ContentValues v = new ContentValues();
                v.put("zaman", System.currentTimeMillis());
                v.put("metin", text);
                db.insertOrThrow("notlar", null, v);
            }
            db.setTransactionSuccessful();
        } finally { db.endTransaction(); }
        p.edit().remove("notes").apply();
    }

    private static String lower(String s) { return s.toLowerCase(new Locale("tr", "TR")); }

    /** Eski metin dosyasındaki geçmişi bir kez içeri aktarır; yalnızca aktarım tamamlanınca dosyayı siler. */
    synchronized SQLiteDatabase open() {
        SQLiteDatabase db = getWritableDatabase();
        importNotes(db);
        if (!legacy.exists()) return db;
        db.beginTransaction();
        try {
            SimpleDateFormat format = new SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.US);
            for (String[] e : History.entries(legacy)) {
                long time;
                try { time = format.parse(e[0]).getTime(); }
                catch (ParseException x) { time = legacy.lastModified(); }
                insert(db, time, e[1], 0);
            }
            db.setTransactionSuccessful();
        } catch (java.io.IOException x) {
            return db; // dosya okunamadı; sonraki açılışta yeniden denenir
        } finally { db.endTransaction(); }
        legacy.delete();
        return db;
    }

    private static long insert(SQLiteDatabase db, long time, String text, long talk) {
        ContentValues v = new ContentValues();
        v.put("zaman", time);
        v.put("metin", text);
        v.put("kucuk", lower(text));
        v.put("sohbet", talk);
        return db.insert("gecmis", null, v);
    }

    synchronized long addChat(String text, long talk) { return insert(open(), System.currentTimeMillis(), text, talk); }

    /** En yeni kayıt başta; aranan boşsa tümü. */
    synchronized Cursor chats(String query) {
        String select = "SELECT _id, strftime('%d.%m.%Y %H:%M', zaman/1000, 'unixepoch', 'localtime') AS tarih, metin FROM gecmis";
        SQLiteDatabase db = open();
        return query.isEmpty() ? db.rawQuery(select + " ORDER BY zaman DESC, _id DESC", null)
                : db.rawQuery(select + " WHERE instr(kucuk, ?) > 0 ORDER BY zaman DESC, _id DESC", new String[]{lower(query)});
    }

    synchronized void deleteChat(long id) { open().delete("gecmis", "_id=?", new String[]{String.valueOf(id)}); }

    /** Kenar çubuğundaki bir konuşma. */
    static final class Talk {
        /** Konuşma kimliği; eski kayıtlarda 0. */
        long id, time;
        String title;
        final java.util.ArrayList<Long> rows = new java.util.ArrayList<Long>();
        /** Konuşma bu mesajdan seçilebilir (HistoryActivity). */
        boolean has(long row) { return rows.contains(row); }
    }

    /** Konuşmalar, en son yazılan başta. Aranan boş değilse yalnızca içinde geçenler. */
    synchronized java.util.List<Talk> talks(String query) {
        Cursor c = open().rawQuery("SELECT _id, zaman, sohbet, substr(metin, 1, 200), instr(kucuk, ?) FROM gecmis ORDER BY zaman, _id", new String[]{lower(query)});
        int n = c.getCount();
        long[] ids = new long[n], times = new long[n], talks = new long[n];
        String[] texts = new String[n];
        boolean[] match = new boolean[n];
        for (int i = 0; c.moveToNext(); i++) {
            ids[i] = c.getLong(0);
            times[i] = c.getLong(1);
            talks[i] = c.getLong(2);
            texts[i] = c.getString(3);
            match[i] = query.isEmpty() || c.getInt(4) > 0;
        }
        c.close();
        int[] group = History.groups(times, talks);
        java.util.ArrayList<Talk> all = new java.util.ArrayList<Talk>(), out = new java.util.ArrayList<Talk>();
        java.util.HashSet<Talk> found = new java.util.HashSet<Talk>();
        for (int i = 0; i < n; i++) {
            while (all.size() <= group[i]) all.add(new Talk());
            Talk t = all.get(group[i]);
            t.rows.add(ids[i]);
            t.id = talks[i];
            t.time = times[i];
            if (t.title == null || !t.title.startsWith("Siz: ") && texts[i].startsWith("Siz: ")) t.title = texts[i];
            if (match[i]) found.add(t);
        }
        for (Talk t : all) {
            t.title = History.title(t.title);
            if (found.contains(t)) out.add(t);
        }
        java.util.Collections.sort(out, new java.util.Comparator<Talk>() {
            public int compare(Talk a, Talk b) { return a.time < b.time ? 1 : a.time > b.time ? -1 : 0; }
        });
        return out;
    }

    /** Konuşmanın mesajları, eskiden yeniye. */
    synchronized java.util.ArrayList<String> messages(Talk talk) {
        java.util.ArrayList<String> out = new java.util.ArrayList<String>();
        SQLiteDatabase db = open();
        for (long row : talk.rows) {
            Cursor c = db.rawQuery("SELECT metin FROM gecmis WHERE _id=?", new String[]{String.valueOf(row)});
            if (c.moveToFirst()) out.add(c.getString(0));
            c.close();
        }
        return out;
    }

    /** Eski bir konuşmaya devam edilince mesajları yeni kimlik altında toplanır. */
    synchronized void adopt(Talk talk, long id) {
        ContentValues v = new ContentValues();
        v.put("sohbet", id);
        SQLiteDatabase db = open();
        db.beginTransaction();
        try {
            for (long row : talk.rows) db.update("gecmis", v, "_id=?", new String[]{String.valueOf(row)});
            db.setTransactionSuccessful();
        } finally { db.endTransaction(); }
        talk.id = id;
    }

    synchronized void delete(Talk talk) {
        SQLiteDatabase db = open();
        db.beginTransaction();
        try {
            for (long row : talk.rows) db.delete("gecmis", "_id=?", new String[]{String.valueOf(row)});
            db.setTransactionSuccessful();
        } finally { db.endTransaction(); }
    }

    /** Seçilen mesajın ait olduğu konuşma; yoksa null. */
    synchronized Talk talkOf(long row) {
        for (Talk t : talks("")) if (t.has(row)) return t;
        return null;
    }

    synchronized void clearChats() { open().delete("gecmis", null, null); }
}
