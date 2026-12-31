package com.volkanyildiz.asistan;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;

/** İsteğe bağlı ana ekran desteği: açılmadıkça telefon Nebula X'i ana ekran olarak önermez. */
final class LauncherSetup {
    static void set(Activity a, boolean on) {
        a.getPackageManager().setComponentEnabledSetting(new ComponentName(a, a.getPackageName() + ".AnaEkran"),
                on ? PackageManager.COMPONENT_ENABLED_STATE_ENABLED : PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                PackageManager.DONT_KILL_APP);
        try { a.startActivity(new Intent("android.settings.HOME_SETTINGS")); }
        catch (RuntimeException e) { /* bazı telefonlarda bu ekran yok; kullanıcı ayarlardan seçer */ }
    }

    static boolean isDefault(Activity a) {
        ResolveInfo r = a.getPackageManager().resolveActivity(
                new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), PackageManager.MATCH_DEFAULT_ONLY);
        return r != null && r.activityInfo != null && a.getPackageName().equals(r.activityInfo.packageName);
    }
}
