package com.volkanyildiz.asistan;

import android.Manifest;
import android.app.Activity;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

/** Tek seferlik konum alır; 20 saniyede gelmezse son bilinen konumu verir. */
public final class Locator {
    public interface Callback {
        void found(Location l, boolean old);
        void failed(String reason);
    }

    public static final int PERMISSION = 3;
    private final Activity activity;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private LocationListener listener;
    private Runnable timeout;

    public Locator(Activity a) { activity = a; }

    public boolean allowed() {
        return activity.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    public void ask() {
        activity.requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION}, PERMISSION);
    }

    public boolean busy() { return listener != null; }

    public void get(final Callback callback) {
        if (busy()) return;
        final LocationManager lm = (LocationManager) activity.getSystemService(Activity.LOCATION_SERVICE);
        listener = new LocationListener() {
            public void onLocationChanged(Location l) {
                if (listener == null) return;
                cancel();
                callback.found(l, false);
            }
            public void onStatusChanged(String p, int s, Bundle b) { }
            public void onProviderEnabled(String p) { }
            public void onProviderDisabled(String p) { }
        };
        boolean started = false;
        for (String provider : lm.getProviders(true)) {
            if (provider.equals(LocationManager.PASSIVE_PROVIDER)) continue;
            try {
                lm.requestSingleUpdate(provider, listener, Looper.getMainLooper());
                started = true;
            } catch (SecurityException e) { /* yalnızca yaklaşık izin: GPS kullanılamaz */ }
        }
        if (!started) {
            listener = null;
            callback.failed("Konum kapalı. Telefonun konum ayarını açıp tekrar deneyin.");
            return;
        }
        timeout = new Runnable() {
            public void run() {
                Location best = null;
                for (String provider : lm.getProviders(true)) {
                    try {
                        Location l = lm.getLastKnownLocation(provider);
                        if (l != null && (best == null || l.getTime() > best.getTime())) best = l;
                    } catch (SecurityException e) { /* izin yok */ }
                }
                cancel();
                if (best != null) callback.found(best, true);
                else callback.failed("Konum bulunamadı. Açık alanda tekrar deneyin.");
            }
        };
        handler.postDelayed(timeout, 20000);
    }

    public void cancel() {
        if (timeout != null) handler.removeCallbacks(timeout);
        if (listener != null) ((LocationManager) activity.getSystemService(Activity.LOCATION_SERVICE)).removeUpdates(listener);
        listener = null;
        timeout = null;
    }
}
