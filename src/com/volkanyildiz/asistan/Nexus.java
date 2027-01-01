package com.volkanyildiz.asistan;

import android.content.Context;
import android.content.res.Configuration;
import android.graphics.LinearGradient;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** NEXUS AI tasarım dili: yazı tipleri, renkler, ölçüler ve ortak görünüm parçaları. */
final class Nexus {
    static final String NAME = "NEXUS AI";
    static final int TEXT = 0xFFF3F5FF, GOOD = 0xFF35E6A2, WARN = 0xFFFFC46B, BAD = 0xFFFF6B8A;
    private static final Typeface[] FONTS = new Typeface[3];
    private static float density = 1;

    static void init(Context c) { density = c.getResources().getDisplayMetrics().density; }

    static int dp(float v) { return Math.round(v * density); }

    /** İkincil yazı rengi; yüksek kontrastta beyazlaşır. */
    static int dim() { return FxSkin.dim; }
    static int primary() { return 0xFF000000 | FxDraw.TEAL; }
    static int violet() { return 0xFF000000 | FxDraw.VIOLET; }

    /** weight: 0 normal, 1 orta, 2 yarı kalın. */
    static Typeface font(Context c, int weight) {
        if (FONTS[weight] == null) {
            try {
                FONTS[weight] = (Typeface) android.content.res.Resources.class.getMethod("getFont", int.class).invoke(c.getResources(),
                        new int[]{R.font.rubik_regular, R.font.rubik_medium, R.font.rubik_semibold}[weight]);
            } catch (Exception e) { FONTS[weight] = weight == 0 ? Typeface.SANS_SERIF : FxDraw.SANS_BOLD; }
        }
        return FONTS[weight];
    }

    static TextView text(Context c, String s, float size, int color, int weight) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setTypeface(font(c, weight));
        return t;
    }

    /** Derleme SDK'sından (23) yeni görünüm özelliklerini, telefonda varsa çağırır. */
    static void extra(View v, String method, Class<?> type, Object value) {
        try { View.class.getMethod(method, type).invoke(v, value); }
        catch (Exception e) { /* eski Android sürümünde bu özellik yok */ }
    }

    /** Başlıklardaki beyazdan açık mora ışık geçişi; genişlik yazıya göredir. */
    static void shine(TextView t) {
        float w = Math.max(1, t.getPaint().measureText(t.getText().toString()));
        t.getPaint().setShader(new LinearGradient(0, 0, w, 0, new int[]{0xFFFFFFFF, 0xFFE9EAFF, 0xFFB9B4FF}, null, Shader.TileMode.CLAMP));
    }

    /** Dokunmaya uygun (en az 44 dp) yuvarlak simge düğmesi. */
    static ImageView button(Context c, String icon, String label, View.OnClickListener l) {
        ImageView v = new ImageView(c);
        v.setImageDrawable(new NexusIcon(icon, 0xFFC9D2FA, 20));
        v.setScaleType(ImageView.ScaleType.CENTER);
        v.setContentDescription(label);
        v.setBackground(new NexusGlass(22, NexusGlass.BUTTON));
        v.setClickable(true);
        v.setFocusable(true);
        v.setOnClickListener(l);
        extra(v, "setTooltipText", CharSequence.class, label);
        FxLiquid.attach(v);
        return v;
    }

    static LinearLayout row(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    static LinearLayout column(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    static LinearLayout.LayoutParams at(float w, float h, float weight, float l, float t, float r, float b) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w < 0 ? (int) w : dp(w), h < 0 ? (int) h : dp(h), weight);
        p.setMargins(dp(l), dp(t), dp(r), dp(b));
        return p;
    }

    /** Alt ekranların başlığı: geri düğmesi ve ekran adı. */
    static View header(final android.app.Activity a, String title) {
        init(a);
        LinearLayout row = row(a);
        ImageView back = button(a, "back", "Geri", new View.OnClickListener() {
            public void onClick(View v) { a.finish(); }
        });
        boolean light = light(a);
        if (light) {
            back.setImageDrawable(new NexusIcon("back", 0xFF10202B, 20));
            back.setBackground(card(theme(a), 22));
        }
        row.addView(back, at(44, 44, 0, 0, 0, 12, 0));
        TextView t = text(a, title, 24, light ? 0xFF10202B : TEXT, 2);
        if (!light) shine(t);
        extra(t, "setAccessibilityHeading", boolean.class, true);
        row.addView(t, at(0, -2, 1, 0, 0, 0, 0));
        row.setPadding(0, dp(2), 0, dp(12));
        return row;
    }

    private static Theme theme(Context c) { return Theme.get(c.getSharedPreferences("ayarlar", Context.MODE_PRIVATE).getInt("theme", 0)); }

    private static boolean light(Context c) { return theme(c).light; }

    /** Ayarlarda seçili temanın Android stili. */
    static int style(Theme t) {
        if (t.light) return R.style.Nexus_Acik;
        int[] all = {R.style.Nexus_Yesil, R.style.Nexus_Buz, R.style.Nexus_Mor, R.style.Nexus_Altin, 0, R.style.Nexus_Kizil};
        for (int i = 0; i < all.length; i++) if (Theme.ALL[i] == t) return all[i];
        return R.style.Nexus;
    }

    /** Alt ekranların kartı; her temada o temanın rengindedir. */
    static android.graphics.drawable.Drawable card(Theme t, float radius) {
        int base = t.card & 0xFFFFFF;
        android.graphics.drawable.GradientDrawable d = new android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.TL_BR, t.light ? new int[]{0xFFFFFFFF, 0xFFFFFFFF}
                : new int[]{0xD8000000 | FxDraw.mix(base, t.glow, .13f), 0xC8000000 | base, 0xD0000000 | FxDraw.mix(base, t.accent, .07f)});
        d.setCornerRadius(dp(radius));
        d.setStroke(dp(1), (t.light ? 0x2A000000 : 0x42000000) | (t.accent & 0xFFFFFF));
        return d;
    }

    /** Kartların arasındaki ikincil yazı. */
    static int faint(Theme t) { return t.light ? 0xFF55646F : 0xFF000000 | FxDraw.mix(t.text, t.background, .36f); }

    /** Silme gibi geri alınamayan işlerin düğmesi. */
    static void danger(android.widget.Button b, Theme t) {
        android.graphics.drawable.GradientDrawable d = new android.graphics.drawable.GradientDrawable();
        d.setColor(0x24FF5B7A);
        d.setStroke(dp(1), 0x80FF6B8A);
        d.setCornerRadius(dp(14));
        b.setBackground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x55FF6B8A), d, null));
        b.setTextColor(t.light ? 0xFFB3203F : 0xFFFFB3C2);
        b.setAllCaps(false);
    }

    static int width(Configuration c) { return c.screenWidthDp; }

    /** Bir görünümü solarak gösterir ya da gizler; hareketler kapalıysa hemen değişir. */
    static void fade(final View v, final boolean show, long time) {
        if (show == (v.getTag(R.id.nx_shown) == null ? v.getVisibility() == View.VISIBLE : (Boolean) v.getTag(R.id.nx_shown))) return;
        v.setTag(R.id.nx_shown, show);
        v.animate().cancel();
        if (Access.still || time == 0) {
            v.setAlpha(1);
            v.setTranslationY(0);
            v.setVisibility(show ? View.VISIBLE : View.GONE);
            return;
        }
        if (show) {
            v.setAlpha(0);
            v.setTranslationY(dp(14));
            v.setVisibility(View.VISIBLE);
            v.animate().alpha(1).translationY(0).setStartDelay(0).setDuration(time).setInterpolator(EASE).withEndAction(null);
        } else v.animate().alpha(0).translationY(-dp(10)).setStartDelay(0).setDuration(time * 2 / 3).setInterpolator(EASE).withEndAction(new Runnable() {
            public void run() {
                v.setVisibility(View.GONE);
                v.setTranslationY(0);
                v.setAlpha(1);
            }
        });
    }

    static final android.view.animation.Interpolator EASE = new android.view.animation.PathInterpolator(.2f, .8f, .2f, 1);

    /** Çocukların kırpılmasını kapatır; parlamalar kesilmesin. */
    static <T extends ViewGroup> T open(T group) {
        group.setClipChildren(false);
        group.setClipToPadding(false);
        return group;
    }
}
