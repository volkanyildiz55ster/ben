package com.volkanyildiz.asistan;

import android.app.Activity;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** Sol menü: marka, yeni sohbet, arama ve son sohbetler, bölümler, model seçimi ve profil. Dar hâlinde yalnızca simgeler kalır. */
final class NexusSidebar extends LinearLayout {
    static final int NEW = 0, VOICE = 1, EXPLORE = 2, PERSONAS = 3, HISTORY = 4, SETTINGS = 5;
    private static final String[] NAMES = {"Yeni sohbet", "Sesli asistan", "Keşfet", "Asistanlar", "Sohbet geçmişi", "Ayarlar"};
    private static final String[] ICONS = {"plus", "mic", "compass", "users", "history", "gear"};
    private static final int SHOWN = 30;

    interface Menu {
        void pick(int item);
        void open(Db.Talk talk);
        void more(Db.Talk talk, View anchor);
        void model(String id);
        void models(View anchor);
        void profile(View anchor);
        void collapse();
        void secret();
    }

    private final Activity activity;
    private final Menu menu;
    private final LinearLayout list = Nexus.column(getContext()), talks = Nexus.column(getContext()), models = Nexus.column(getContext());
    private final View[] items = new View[NAMES.length];
    private final ArrayList<View> wide = new ArrayList<View>();
    private final LinearLayout head, profile;
    private final ImageView logo, avatar;
    private final TextView name, state;
    private final EditText search;
    private boolean rail;
    private int taps, loading;
    private long tapped;

    NexusSidebar(Activity a, final Menu menu) {
        super(a);
        activity = a;
        this.menu = menu;
        setOrientation(VERTICAL);
        setBackground(new NexusGlass(26, NexusGlass.PANEL));
        setPadding(Nexus.dp(12), Nexus.dp(12), Nexus.dp(12), Nexus.dp(12));
        setClickable(true);

        head = Nexus.row(a);
        logo = new ImageView(a);
        logo.setImageDrawable(new NexusMark(38, false));
        logo.setScaleType(ImageView.ScaleType.CENTER);
        logo.setContentDescription(Nexus.NAME);
        logo.setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                long now = System.currentTimeMillis();
                taps = now - tapped < 600 ? taps + 1 : 1;
                tapped = now;
                if (taps == 5) { taps = 0; menu.secret(); }
            }
        });
        head.addView(logo, Nexus.at(50, 48, 0, 0, 0, 6, 0));
        TextView brand = Nexus.text(a, Nexus.NAME, 20, Nexus.TEXT, 2);
        brand.setSingleLine(true);
        Nexus.shine(brand);
        head.addView(brand, Nexus.at(0, -2, 1, 0, 0, 0, 0));
        ImageView fold = Nexus.button(a, "panel", "Menüyü kapat", new OnClickListener() { public void onClick(View v) { menu.collapse(); } });
        fold.setBackground(new NexusGlass(14, NexusGlass.ROW));
        head.addView(fold, Nexus.at(44, 44, 0, 0, 0, 0, 0));
        wide.add(brand);
        wide.add(fold);
        addView(head, Nexus.at(-1, 52, 0, 0, 0, 0, 8));

        ScrollView scroll = new ScrollView(a);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setVerticalFadingEdgeEnabled(true);
        scroll.setFadingEdgeLength(Nexus.dp(20));
        scroll.addView(list);
        addView(scroll, Nexus.at(-1, 0, 1, 0, 0, 0, 0));

        for (int i = 0; i < NAMES.length; i++) items[i] = item(i);
        items[NEW].setBackground(new NexusGlass(18, NexusGlass.SOLID));
        list.addView(items[NEW], Nexus.at(-1, 50, 0, 0, 0, 0, 10));
        for (int i = 1; i < NAMES.length; i++) list.addView(items[i], Nexus.at(-1, 48, 0, 0, 1, 0, 1));

        search = new EditText(a);
        search.setHint("Sohbetlerde ara");
        search.setSingleLine(true);
        search.setTextSize(14);
        search.setTextColor(Nexus.TEXT);
        search.setHintTextColor(Nexus.dim());
        search.setTypeface(Nexus.font(a, 0));
        search.setImeOptions(EditorInfo.IME_ACTION_SEARCH | EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        search.setCompoundDrawablesWithIntrinsicBounds(new NexusIcon("search", 0xFFA9B4DA, 18), null, null, null);
        search.setCompoundDrawablePadding(Nexus.dp(10));
        search.setBackground(new NexusGlass(16, NexusGlass.BUTTON));
        search.setPadding(Nexus.dp(14), 0, Nexus.dp(12), 0);
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int x, int b, int c) { }
            public void onTextChanged(CharSequence s, int x, int b, int c) { }
            public void afterTextChanged(Editable s) { load(); }
        });
        list.addView(search, Nexus.at(-1, 46, 0, 0, 14, 0, 6));
        list.addView(talks);
        TextView title = Nexus.text(a, "Yapay zekâ modeli", 12.5f, Nexus.dim(), 1);
        title.setPadding(Nexus.dp(12), Nexus.dp(14), 0, Nexus.dp(6));
        list.addView(title);
        list.addView(models);
        wide.add(search);
        wide.add(talks);
        wide.add(title);
        wide.add(models);

        profile = Nexus.row(a);
        profile.setPadding(Nexus.dp(8), Nexus.dp(7), Nexus.dp(8), Nexus.dp(7));
        profile.setBackground(new NexusGlass(18, NexusGlass.CARD));
        profile.setClickable(true);
        profile.setFocusable(true);
        profile.setOnClickListener(new OnClickListener() { public void onClick(View v) { FxTouch.tick(v); menu.profile(v); } });
        avatar = new ImageView(a);
        profile.addView(avatar, Nexus.at(36, 36, 0, 0, 0, 10, 0));
        LinearLayout words = Nexus.column(a);
        name = Nexus.text(a, "", 15, Nexus.TEXT, 1);
        name.setSingleLine(true);
        name.setEllipsize(TextUtils.TruncateAt.END);
        state = Nexus.text(a, "", 12, Nexus.dim(), 0);
        state.setSingleLine(true);
        words.addView(name);
        words.addView(state);
        profile.addView(words, Nexus.at(0, -2, 1, 0, 0, 0, 0));
        ImageView mark = new ImageView(a);
        mark.setImageDrawable(new NexusIcon("more", 0xFFA9B4DA, 18));
        profile.addView(mark, Nexus.at(18, 18, 0, 6, 0, 4, 0));
        wide.add(words);
        wide.add(mark);
        addView(profile, Nexus.at(-1, -2, 0, 0, 8, 0, 0));
    }

    private LinearLayout line(String icon, int color, String label, OnClickListener l) {
        LinearLayout row = Nexus.row(activity);
        row.setPadding(Nexus.dp(14), 0, Nexus.dp(10), 0);
        row.setBackground(new NexusGlass(16, NexusGlass.ROW));
        row.setClickable(true);
        row.setFocusable(true);
        row.setContentDescription(label);
        row.setOnClickListener(l);
        final ImageView mark = new ImageView(activity);
        mark.setImageDrawable(new NexusIcon(icon, color, 20));
        row.addView(mark, Nexus.at(20, 20, 0, 0, 0, 14, 0));
        TextView t = Nexus.text(activity, label, 15, Nexus.TEXT, 0);
        t.setSingleLine(true);
        t.setEllipsize(TextUtils.TruncateAt.END);
        row.addView(t, Nexus.at(0, -2, 1, 0, 0, 0, 0));
        return row;
    }

    private View item(final int i) {
        final LinearLayout row = line(ICONS[i], i == NEW ? 0xFFFFFFFF : 0xFFB9C6F8, NAMES[i], null);
        row.setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                FxTouch.tick(v);
                View mark = row.getChildAt(0);
                if (!Access.still) { // simge kendi ekseninde kısa bir tur atar
                    mark.setRotation(0);
                    mark.animate().rotation(i == NEW ? 180 : 360).setDuration(520).setInterpolator(Nexus.EASE);
                }
                menu.pick(i);
            }
        });
        Nexus.extra(row, "setTooltipText", CharSequence.class, NAMES[i]);
        wide.add(row.getChildAt(1));
        return row;
    }

    /** Açık bölümün ışıklı göstergesi; -1 hiçbiri. */
    void active(int item) { for (int i = 1; i < items.length; i++) items[i].setSelected(i == item); }

    boolean rail() { return rail; }

    void rail(boolean on) {
        if (rail == on) return;
        rail = on;
        for (View v : wide) v.setVisibility(on ? GONE : VISIBLE);
        int side = Nexus.dp(on ? 9 : 12);
        setPadding(side, Nexus.dp(12), side, Nexus.dp(12));
        ((LayoutParams) logo.getLayoutParams()).rightMargin = Nexus.dp(on ? 0 : 6);
        ((LayoutParams) avatar.getLayoutParams()).rightMargin = Nexus.dp(on ? 0 : 10);
        head.setGravity(on ? Gravity.CENTER : Gravity.CENTER_VERTICAL);
        profile.setGravity(on ? Gravity.CENTER : Gravity.CENTER_VERTICAL);
        profile.setContentDescription(on ? "Kullanıcı menüsü" : null);
        for (View v : items) {
            LinearLayout row = (LinearLayout) v;
            row.setGravity(on ? Gravity.CENTER : Gravity.CENTER_VERTICAL);
            row.setPadding(Nexus.dp(on ? 0 : 14), 0, Nexus.dp(on ? 0 : 10), 0);
            ((LayoutParams) row.getChildAt(0).getLayoutParams()).rightMargin = Nexus.dp(on ? 0 : 14);
        }
        requestLayout();
    }

    void profile(String user, String note) {
        name.setText(user);
        state.setText(note);
        avatar.setImageDrawable(new NexusAvatar(user));
    }

    void models(List<String> ids, String chosen) {
        models.removeAllViews();
        for (final String id : ids) {
            LinearLayout row = line(id.contains("lite") ? "bolt" : id.contains("pro") ? "chip" : "spark", 0xFFB9C6F8, Gemini.label(id), new OnClickListener() {
                public void onClick(View v) { FxTouch.tick(v); menu.model(id); }
            });
            boolean on = id.equals(chosen);
            row.setSelected(on);
            if (on) {
                row.setContentDescription(Gemini.label(id) + ", seçili");
                View dot = new View(activity);
                android.graphics.drawable.GradientDrawable light = new android.graphics.drawable.GradientDrawable();
                light.setShape(android.graphics.drawable.GradientDrawable.OVAL);
                light.setColor(Nexus.GOOD);
                dot.setBackground(light);
                row.addView(dot, Nexus.at(8, 8, 0, 8, 0, 4, 0));
            }
            models.addView(row, Nexus.at(-1, 46, 0, 0, 1, 0, 1));
        }
        models.addView(line("more", 0xFF98A4D2, "Tüm modeller", new OnClickListener() {
            public void onClick(View v) { FxTouch.tick(v); menu.models(v); }
        }), Nexus.at(-1, 46, 0, 0, 1, 0, 1));
    }

    /** Son sohbetleri arka planda okur; aranan varsa içinde geçenleri gösterir. */
    void load() {
        final int mine = ++loading;
        final String query = search.getText().toString().trim();
        new Thread(new Runnable() {
            public void run() {
                List<Db.Talk> found;
                try { found = Db.get(activity).talks(query); }
                catch (RuntimeException e) { found = new ArrayList<Db.Talk>(); }
                final List<Db.Talk> result = found;
                activity.runOnUiThread(new Runnable() {
                    public void run() { if (mine == loading && !activity.isDestroyed()) show(result, query); }
                });
            }
        }).start();
    }

    private void show(List<Db.Talk> found, String query) {
        talks.removeAllViews();
        if (found.isEmpty()) {
            TextView t = Nexus.text(activity, query.isEmpty() ? "Sohbetleriniz burada birikir." : "\"" + query + "\" geçen sohbet yok.", 13, Nexus.dim(), 0);
            t.setPadding(Nexus.dp(12), Nexus.dp(8), Nexus.dp(8), Nexus.dp(8));
            talks.addView(t);
            return;
        }
        for (int i = 0; i < Math.min(SHOWN, found.size()); i++) {
            final Db.Talk talk = found.get(i);
            LinearLayout row = line("chat", 0xFF8E9BD0, talk.title, new OnClickListener() {
                public void onClick(View v) { FxTouch.tick(v); menu.open(talk); }
            });
            row.setSelected(talk.id != 0 && talk.id == ChatView.talk());
            row.setContentDescription(talk.title + ", " + when(talk.time));
            TextView title = (TextView) row.getChildAt(1);
            title.setTextSize(14);
            TextView time = Nexus.text(activity, when(talk.time), 11.5f, Nexus.dim(), 0);
            row.addView(time, Nexus.at(-2, -2, 0, 8, 0, 0, 0));
            ImageView more = Nexus.button(activity, "more", talk.title + " seçenekleri", new OnClickListener() {
                public void onClick(View v) { menu.more(talk, v); }
            });
            more.setImageDrawable(new NexusIcon("more", 0xFF98A4D2, 16));
            more.setBackground(new NexusGlass(12, NexusGlass.ROW));
            row.setPadding(Nexus.dp(12), 0, 0, 0);
            row.addView(more, Nexus.at(36, 44, 0, 0, 0, 0, 0));
            talks.addView(row, Nexus.at(-1, 44, 0, 0, 1, 0, 1));
        }
        if (found.size() > SHOWN) talks.addView(line("history", 0xFF98A4D2, "Tümünü göster (" + found.size() + ")", new OnClickListener() {
            public void onClick(View v) { menu.pick(HISTORY); }
        }), Nexus.at(-1, 44, 0, 0, 1, 0, 1));
    }

    static String when(long time) {
        Calendar now = Calendar.getInstance(), then = Calendar.getInstance();
        then.setTimeInMillis(time);
        Locale tr = new Locale("tr", "TR");
        if (now.get(Calendar.YEAR) == then.get(Calendar.YEAR)) {
            int days = now.get(Calendar.DAY_OF_YEAR) - then.get(Calendar.DAY_OF_YEAR);
            if (days == 0) return new SimpleDateFormat("HH:mm", tr).format(new Date(time));
            if (days == 1) return "dün";
            return new SimpleDateFormat("d MMM", tr).format(new Date(time));
        }
        return new SimpleDateFormat("dd.MM.yy", tr).format(new Date(time));
    }
}
