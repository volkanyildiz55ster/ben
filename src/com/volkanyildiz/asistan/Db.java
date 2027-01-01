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
        daily(db);
        db.execSQL("CREATE TABLE gecmis(_id INTEGER PRIMARY KEY AUTOINCREMENT, zaman INTEGER NOT NULL, metin TEXT NOT NULL, kucuk TEXT NOT NULL)");
    }

    @Override public void onUpgrade(SQLiteDatabase db, int from, int to) {
        if (from < 2) notes(db);
        if (from < 3) reminders(db);
        if (from < 4) daily(db);
    }

    private static void daily(SQLiteDatabase db) {
        // dakika: gün içindeki dakika; gun: 20270101 biçiminde yerel gün
        db.execSQL("CREATE TABLE harcamalar(_id INTEGER PRIMARY KEY AUTOINCREMENT, zaman INTEGER NOT NULL, kurus INTEGER NOT NULL, tur INTEGER NOT NULL, metin TEXT NOT NULL)");
        db.execSQL("CREATE TABLE takip(_id INTEGER PRIMARY KEY AUTOINCREMENT, metin TEXT NOT NULL, dakika INTEGER NOT NULL, gunler INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE takip_gun(takip INTEGER NOT NULL, gun INTEGER NOT NULL, PRIMARY KEY(takip, gun))");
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
                insert(db, time, e[1]);
            }
            db.setTransactionSuccessful();
        } catch (java.io.IOException x) {
            return db; // dosya okunamadı; sonraki açılışta yeniden denenir
        } finally { db.endTransaction(); }
        legacy.delete();
        return db;
    }

    private static void insert(SQLiteDatabase db, long time, String text) {
        ContentValues v = new ContentValues();
        v.put("zaman", time);
        v.put("metin", text);
        v.put("kucuk", lower(text));
        db.insert("gecmis", null, v);
    }

    synchronized void addChat(String text) { insert(open(), System.currentTimeMillis(), text); }

    /** En yeni kayıt başta; aranan boşsa tümü. */
    synchronized Cursor chats(String query) {
        String select = "SELECT _id, strftime('%d.%m.%Y %H:%M', zaman/1000, 'unixepoch', 'localtime') AS tarih, metin FROM gecmis";
        SQLiteDatabase db = open();
        return query.isEmpty() ? db.rawQuery(select + " ORDER BY zaman DESC, _id DESC", null)
                : db.rawQuery(select + " WHERE instr(kucuk, ?) > 0 ORDER BY zaman DESC, _id DESC", new String[]{lower(query)});
    }

    synchronized void deleteChat(long id) { open().delete("gecmis", "_id=?", new String[]{String.valueOf(id)}); }

    /** Seçilen mesajın ait olduğu konuşmayı (arada uzun boşluk olmayan mesajları) siler. */
    synchronized void deleteConversation(long id) {
        SQLiteDatabase db = open();
        Cursor c = db.rawQuery("SELECT _id, zaman FROM gecmis ORDER BY zaman, _id", null);
        long[] ids = new long[c.getCount()], times = new long[c.getCount()];
        int at = -1;
        for (int i = 0; c.moveToNext(); i++) {
            ids[i] = c.getLong(0);
            times[i] = c.getLong(1);
            if (ids[i] == id) at = i;
        }
        c.close();
        if (at < 0) return;
        int[] range = History.conversation(times, at);
        db.beginTransaction();
        try {
            for (int i = range[0]; i <= range[1]; i++) db.delete("gecmis", "_id=?", new String[]{String.valueOf(ids[i])});
            db.setTransactionSuccessful();
        } finally { db.endTransaction(); }
    }

    synchronized void clearChats() { open().delete("gecmis", null, null); }
}
