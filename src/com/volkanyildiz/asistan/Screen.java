package com.volkanyildiz.asistan;

import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Liste ekranlarının ortak iskeleti: 3B ikonlu başlık, kaydırılan içerik, kart ve düğme biçimleri. */
abstract class Screen extends Activity {
    SharedPreferences prefs;
    Theme theme;
    LinearLayout box;

    /** İçeriği baştan kurar. */
    abstract void fill();

    void build(Bundle state, String icon, String title) {
        prefs = getSharedPreferences("ayarlar", MODE_PRIVATE);
        theme = Theme.get(prefs.getInt("theme", 0));
        setTheme(theme.light ? android.R.style.Theme_Material_Light_NoActionBar : android.R.style.Theme_Material_NoActionBar);
        super.onCreate(state);
        FxDraw.fonts(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(dp(16), dp(12), dp(16), dp(8));
        ImageView image = new ImageView(this);
        image.setImageBitmap(IconView.load(this, icon));
        head.addView(image, new LinearLayout.LayoutParams(dp(40), dp(40)));
        TextView name = text(title, 22, theme.text, true);
        name.setPadding(dp(12), 0, 0, 0);
        head.addView(name);
        root.addView(head);
        box = column();
        box.setPadding(dp(16), 0, dp(16), dp(24));
        ScrollView scroll = new ScrollView(this);
        scroll.addView(box);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(root);
        Insets.apply(this, theme.background);
        fill();
    }

    void redraw() {
        box.removeAllViews();
        fill();
    }

    LinearLayout column() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    TextView text(String s, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setTypeface(bold ? FxDraw.SANS_BOLD : FxDraw.SANS);
        return t;
    }

    /** İkinci derecede bilgi için soluk metin rengi. */
    int dim() { return 0xB0000000 | theme.text & 0xFFFFFF; }

    /** Boşluklu, yuvarlak köşeli kart; box'a eklenir. */
    LinearLayout card() {
        LinearLayout l = column();
        l.setBackground(round(theme.card, 18));
        l.setPadding(dp(16), dp(14), dp(16), dp(14));
        LinearLayout.LayoutParams at = new LinearLayout.LayoutParams(-1, -2);
        at.topMargin = dp(10);
        box.addView(l, at);
        return l;
    }

    GradientDrawable round(int color, int radius) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(radius));
        return g;
    }

    TextView button(String s, boolean main, View.OnClickListener l) {
        TextView t = text(s, 15, main ? theme.light ? Color.WHITE : theme.background : theme.accent, true);
        t.setGravity(Gravity.CENTER);
        t.setMinHeight(dp(48));
        t.setPadding(dp(18), dp(6), dp(18), dp(6));
        GradientDrawable g = round(main ? theme.accent : 0, 24);
        if (!main) g.setStroke(dp(1), 0x66000000 | theme.accent & 0xFFFFFF);
        FxTouch.ripple(t, g, theme.accent & 0xFFFFFF);
        t.setOnClickListener(l);
        return t;
    }

    /** Düğmeleri yan yana, eşit genişlikte koyar. */
    void buttons(LinearLayout parent, TextView... list) {
        LinearLayout row = new LinearLayout(this);
        for (int i = 0; i < list.length; i++) {
            LinearLayout.LayoutParams at = new LinearLayout.LayoutParams(0, -1, 1);
            at.leftMargin = i == 0 ? 0 : dp(8);
            row.addView(list[i], at);
        }
        LinearLayout.LayoutParams at = new LinearLayout.LayoutParams(-1, -2);
        at.topMargin = dp(10);
        parent.addView(row, at);
    }

    EditText field(String hint, String value) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setText(value);
        e.setTextSize(16);
        e.setTypeface(FxDraw.SANS);
        e.setTextColor(theme.text);
        e.setHintTextColor(0x80000000 | theme.text & 0xFFFFFF);
        return e;
    }

    void askDelete(String question, final Runnable yes) {
        new android.app.AlertDialog.Builder(this).setMessage(question)
                .setPositiveButton("Sil", new android.content.DialogInterface.OnClickListener() {
                    public void onClick(android.content.DialogInterface d, int w) {
                        yes.run();
                        redraw();
                    }
                }).setNegativeButton("Vazgeç", null).show();
    }

    /** Android 13+ bildirim iznini yoksa ister. */
    void askNotifications() {
        if (android.os.Build.VERSION.SDK_INT >= 33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != android.content.pm.PackageManager.PERMISSION_GRANTED)
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 8);
    }

    void toast(String s) { android.widget.Toast.makeText(this, s, android.widget.Toast.LENGTH_LONG).show(); }

    int dp(float v) { return (int) (v * getResources().getDisplayMetrics().density); }

    @Override protected void onPostCreate(Bundle saved) {
        super.onPostCreate(saved);
        FxTransitions.arrive(this, saved);
    }

    @Override public void finish() {
        super.finish();
        FxTransitions.back(this);
    }
}
