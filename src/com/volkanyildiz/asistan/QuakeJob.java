package com.volkanyildiz.asistan;

import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;
import android.content.SharedPreferences;
import java.util.List;

/** Açıksa yaklaşık 15 dakikada bir AFAD listesine bakar, yeni ve yakın depremi bildirir. Erken uyarı değildir. */
public class QuakeJob extends JobService {
    private static final int ID = 4801;

    private static SharedPreferences prefs(Context c) { return c.getSharedPreferences("ayarlar", Context.MODE_PRIVATE); }

    static double size(SharedPreferences p) { return p.getInt("depremBoy", 40) / 10.0; }
    static int range(SharedPreferences p) { return p.getInt("depremKm", 200); }

    /** Ayara göre işi kurar ya da kaldırır; kuruluysa süresini sıfırlamaz. */
    static void schedule(Context c) {
        JobScheduler js = (JobScheduler) c.getSystemService(Context.JOB_SCHEDULER_SERVICE);
        if (!prefs(c).getBoolean("deprem", false)) { js.cancel(ID); return; }
        for (JobInfo j : js.getAllPendingJobs()) if (j.getId() == ID) return;
        js.schedule(new JobInfo.Builder(ID, new ComponentName(c, QuakeJob.class)).setPeriodic(15 * 60000L)
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setPersisted(true).build());
    }

    /** Kayıtlı konum; yoksa null. */
    static double[] here(SharedPreferences p) {
        if (!p.contains("lat")) return null;
        return new double[]{Double.parseDouble(p.getString("lat", "0")), Double.parseDouble(p.getString("lon", "0"))};
    }

    /** Ağ kullanır. */
    static List<Daily.Quake> fetch(SharedPreferences p, int hours, double min) throws Exception {
        return Daily.quakes(Net.get(Daily.quakeUrl(System.currentTimeMillis(), hours, min)), here(p));
    }

    @Override public boolean onStartJob(final JobParameters params) {
        new Thread(new Runnable() {
            public void run() {
                try { check(getApplicationContext()); }
                catch (Exception e) { /* sonraki turda yeniden denenir */ }
                jobFinished(params, false);
            }
        }).start();
        return true;
    }

    @Override public boolean onStopJob(JobParameters params) { return false; }

    static void check(Context c) throws Exception {
        SharedPreferences p = prefs(c);
        if (p.getBoolean("deprem", false)) tell(c, Daily.near(fetch(p, 6, size(p)), range(p), size(p)), System.currentTimeMillis());
    }

    /** list: sınırlara uyan depremler, en yeni başta. */
    static void tell(Context c, List<Daily.Quake> list, long now) {
        SharedPreferences p = prefs(c);
        long seen = p.getLong("depremSon", now - 3600000L);
        // Geç eklenen kayıt kaçmasın diye bildirilenler kimlikle tutulur
        String told = p.getString("depremKimlik", ",");
        StringBuilder ids = new StringBuilder(",");
        int shown = 0;
        for (Daily.Quake q : list) {
            ids.append(q.id).append(',');
            if (told.contains("," + q.id + ",") || q.time < Math.max(seen, now - 3 * 3600000L) || shown == 3) continue;
            shown++;
            Morning.show(c, "deprem", "Deprem bildirimi", 300000 + (q.id.hashCode() & 0xFFFF), "Deprem: " + q.place, Daily.describe(q, now) + ". Kaynak: AFAD", 4);
        }
        p.edit().putString("depremKimlik", ids.toString()).apply();
    }
}
