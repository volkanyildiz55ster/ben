package com.volkanyildiz.asistan;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Path;
import android.graphics.drawable.Drawable;
import java.text.Collator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Yüklü uygulamalar ve yuvarlak simge önbelleği. */
final class AppRepo {
    static final class App {
        final String label, key;
        final ComponentName component;
        final Bitmap icon;
        App(String label, ComponentName component, Bitmap icon) {
            this.label = label;
            this.component = component;
            this.key = component.flattenToString();
            this.icon = icon;
        }
    }

    private static final Map<String, Bitmap> icons = new ConcurrentHashMap<String, Bitmap>();

    /** Arka plan iş parçacığında çağrılır. */
    static List<App> load(Context c) {
        PackageManager pm = c.getPackageManager();
        List<ResolveInfo> found = pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0);
        int size = Math.round(52 * c.getResources().getDisplayMetrics().density);
        List<App> out = new ArrayList<App>();
        for (ResolveInfo r : found) {
            if (r.activityInfo.packageName.equals(c.getPackageName())) continue;
            ComponentName name = new ComponentName(r.activityInfo.packageName, r.activityInfo.name);
            String key = name.flattenToString() + "@" + r.activityInfo.applicationInfo.sourceDir;
            Bitmap icon = icons.get(key);
            if (icon == null) {
                icon = round(r.loadIcon(pm), size);
                icons.put(key, icon);
            }
            out.add(new App(String.valueOf(r.loadLabel(pm)), name, icon));
        }
        final Collator order = Collator.getInstance(new Locale("tr", "TR"));
        Collections.sort(out, new Comparator<App>() {
            public int compare(App a, App b) { return order.compare(a.label, b.label); }
        });
        return out;
    }

    private static Bitmap round(Drawable d, int size) {
        Bitmap out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(out);
        Path clip = new Path();
        clip.addCircle(size / 2f, size / 2f, size / 2f, Path.Direction.CW);
        c.clipPath(clip);
        d.setBounds(0, 0, size, size);
        d.draw(c);
        return out;
    }

    static boolean open(Context c, App app) {
        try {
            c.startActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setComponent(app.component)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED));
            return true;
        } catch (RuntimeException e) { return false; }
    }
}
