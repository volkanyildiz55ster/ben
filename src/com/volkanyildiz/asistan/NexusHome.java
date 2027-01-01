package com.volkanyildiz.asistan;

import android.content.Context;
import android.graphics.*;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * Karşılama kartları: dört hızlı işlem; telefonda ve dik tablette altında sistem durumu, sesli asistan ve hesap satırı.
 * Sığmayan kısım kaydırılır. Bütün değerler gerçektir.
 */
final class NexusHome extends ScrollView {
    interface Menu {
        void status();
        void talk();
        void user(View anchor);
        void models(View anchor);
    }

    final NexusGrid grid;
    /** Kare saatine bağlanacak canlı parçalar. */
    final java.util.ArrayList<View> live = new java.util.ArrayList<View>();
    private final LinearLayout panels, account;
    private final TextView brain, speed, reply, ready, name, online, model;
    private final ImageView face;
    private final View voice;
    private boolean full = true;

    NexusHome(Context c, final Menu menu) {
        super(c);
        setVerticalScrollBarEnabled(false);
        setVerticalFadingEdgeEnabled(true);
        setFadingEdgeLength(Nexus.dp(22));
        setOverScrollMode(OVER_SCROLL_IF_CONTENT_SCROLLS);
        LinearLayout box = Nexus.open(Nexus.column(c));
        addView(box);
        grid = new NexusGrid(c, 168, 10, 2, 4);
        box.addView(grid, new LinearLayout.LayoutParams(-1, -2));

        panels = Nexus.open(new LinearLayout(c));
        // Büyük yazıda iki kart yan yana sığmaz, alt alta dizilir
        float scale = Math.max(1, c.getResources().getConfiguration().fontScale);
        boolean tall = scale > 1.25f;
        float high = 156 * scale;
        if (tall) panels.setOrientation(LinearLayout.VERTICAL);
        LinearLayout system = card(new OnClickListener() { public void onClick(View v) { FxTouch.tick(v); menu.status(); } });
        system.addView(title("pulse", 0xFF35E6A2, "Sistem durumu"), Nexus.at(-1, -2, 0, 0, 0, 0, 5));
        brain = row(system, "API bağlantısı");
        speed = row(system, "Performans");
        reply = row(system, "Yanıt süresi");
        NexusInfo.Graph graph = new NexusInfo.Graph(c, true);
        live.add(graph);
        system.addView(graph, Nexus.at(-1, 0, 1, 0, 6, 0, 0));
        panels.addView(system, tall ? Nexus.at(-1, high, 0, 0, 0, 0, 10) : Nexus.at(0, high, 1, 0, 0, 5, 0));

        LinearLayout talk = card(new OnClickListener() { public void onClick(View v) { FxTouch.tick(v); menu.talk(); } });
        talk.setBackground(new NexusGlass(20, NexusGlass.VIVID));
        talk.setGravity(Gravity.CENTER_HORIZONTAL);
        talk.addView(title("mic", 0xFFC79BFF, "Sesli asistan"), Nexus.at(-1, -2, 0, 0, 0, 0, 0));
        voice = new Voice(c);
        live.add(voice);
        talk.addView(voice, Nexus.at(-1, 0, 1, -6, 0, -6, 2));
        ready = Nexus.text(c, "", 12, Nexus.TEXT, 1);
        ready.setPadding(Nexus.dp(10), Nexus.dp(3), Nexus.dp(11), Nexus.dp(3));
        ready.setBackground(new NexusGlass(12, NexusGlass.BUTTON));
        ready.setCompoundDrawablePadding(Nexus.dp(6));
        ready.setSingleLine(true);
        ready.setAccessibilityLiveRegion(ACCESSIBILITY_LIVE_REGION_POLITE);
        talk.addView(ready, Nexus.at(-2, -2, 0, 0, 0, 0, 0));
        talk.setContentDescription("Sesli asistan. Konuşarak etkileşime geçin.");
        panels.addView(talk, tall ? Nexus.at(-1, high, 0, 0, 0, 0, 0) : Nexus.at(0, high, 1, 5, 0, 0, 0));
        box.addView(panels, Nexus.at(-1, -2, 0, 0, 10, 0, 0));

        float row = 56 * scale;
        account = Nexus.row(c);
        account.setBackground(new NexusGlass(20, NexusGlass.CARD));
        LinearLayout who = Nexus.row(c);
        who.setPadding(Nexus.dp(12), Nexus.dp(8), Nexus.dp(8), Nexus.dp(8));
        who.setBackground(new NexusGlass(20, NexusGlass.ROW));
        who.setClickable(true);
        who.setFocusable(true);
        who.setOnClickListener(new OnClickListener() { public void onClick(View v) { FxTouch.tick(v); menu.user(v); } });
        face = new ImageView(c);
        who.addView(face, Nexus.at(38, 38, 0, 0, 0, 11, 0));
        LinearLayout words = Nexus.column(c);
        name = Nexus.text(c, "", 14.5f, Nexus.TEXT, 1);
        name.setSingleLine(true);
        name.setEllipsize(android.text.TextUtils.TruncateAt.END);
        online = Nexus.text(c, "", 12, Nexus.dim(), 0);
        online.setCompoundDrawablePadding(Nexus.dp(6));
        words.addView(name);
        words.addView(online, Nexus.at(-2, -2, 0, 0, 1, 0, 0));
        who.addView(words, Nexus.at(0, -2, 1, 0, 0, 0, 0));
        account.addView(who, Nexus.at(0, row, 1, 0, 0, 0, 0));
        View split = new View(c);
        split.setBackgroundColor(0x33A9B4FF);
        account.addView(split, Nexus.at(1, 28, 0, 0, 0, 0, 0));
        model = Nexus.text(c, "", 13.5f, Nexus.TEXT, 1);
        model.setGravity(Gravity.CENTER);
        model.setSingleLine(true);
        model.setEllipsize(android.text.TextUtils.TruncateAt.END);
        model.setPadding(Nexus.dp(10), 0, Nexus.dp(10), 0);
        model.setCompoundDrawablesWithIntrinsicBounds(null, null, new NexusIcon("right", 0xFFB6C2F2, 18), null);
        model.setCompoundDrawablePadding(Nexus.dp(4));
        model.setBackground(new NexusGlass(20, NexusGlass.ROW));
        model.setClickable(true);
        model.setFocusable(true);
        model.setOnClickListener(new OnClickListener() { public void onClick(View v) { FxTouch.tick(v); menu.models(v); } });
        account.addView(model, Nexus.at(0, row, .92f, 0, 0, 0, 0));
        box.addView(account, Nexus.at(-1, row, 0, 0, 10, 0, 0));
    }

    /** Kaydırılan kartlar mesaj alanının altına taşmasın. */
    @Override protected void dispatchDraw(Canvas c) {
        c.save();
        c.clipRect(-Nexus.dp(12), getScrollY(), getWidth() + Nexus.dp(12), getScrollY() + getHeight());
        super.dispatchDraw(c);
        c.restore();
    }

    /** Geniş ekranda bu bilgiler sağ panelde olduğundan yalnızca hızlı işlemler kalır. */
    void full(boolean on) {
        full = on;
        panels.setVisibility(on ? VISIBLE : GONE);
        account.setVisibility(on ? VISIBLE : GONE);
    }

    boolean full() { return full; }

    private LinearLayout card(OnClickListener l) {
        LinearLayout card = Nexus.column(getContext());
        card.setBackground(new NexusGlass(20, NexusGlass.CARD));
        card.setPadding(Nexus.dp(13), Nexus.dp(11), Nexus.dp(13), Nexus.dp(10));
        card.setClickable(true);
        card.setFocusable(true);
        card.setOnClickListener(l);
        return card;
    }

    private View title(String icon, int color, String text) {
        LinearLayout row = Nexus.row(getContext());
        ImageView mark = new ImageView(getContext());
        mark.setScaleType(ImageView.ScaleType.CENTER);
        mark.setImageDrawable(new NexusIcon(icon, color, 15));
        android.graphics.drawable.GradientDrawable disc = new android.graphics.drawable.GradientDrawable();
        disc.setShape(android.graphics.drawable.GradientDrawable.OVAL);
        disc.setColor(0x38000000 | (color & 0xFFFFFF));
        mark.setBackground(disc);
        row.addView(mark, Nexus.at(24, 24, 0, 0, 0, 8, 0));
        TextView t = Nexus.text(getContext(), text, 14, Nexus.TEXT, 1);
        row.addView(t, Nexus.at(0, -2, 1, 0, 0, 0, 0));
        return row;
    }

    private TextView row(LinearLayout card, String label) {
        LinearLayout row = Nexus.row(getContext());
        TextView l = Nexus.text(getContext(), label, 12.5f, Nexus.dim(), 0);
        l.setSingleLine(true);
        l.setEllipsize(android.text.TextUtils.TruncateAt.END);
        row.addView(l, Nexus.at(0, -2, 1, 0, 0, 4, 0));
        TextView value = Nexus.text(getContext(), "", 12.5f, Nexus.TEXT, 1);
        value.setSingleLine(true);
        row.addView(value);
        card.addView(row, Nexus.at(-1, -2, 0, 0, 3, 0, 0));
        return value;
    }

    private static void set(TextView v, String s) { if (!s.contentEquals(v.getText())) v.setText(s); }

    private static void dot(TextView v, int color) {
        Object old = v.getTag();
        if (old != null && (Integer) old == color) return;
        v.setTag(color);
        android.graphics.drawable.GradientDrawable d = new android.graphics.drawable.GradientDrawable();
        d.setShape(android.graphics.drawable.GradientDrawable.OVAL);
        d.setColor(color);
        d.setSize(Nexus.dp(7), Nexus.dp(7));
        v.setCompoundDrawablesWithIntrinsicBounds(d, null, null, null);
    }

    void update(String label, int tone, String modelName) {
        boolean good = FxState.online && FxState.hasKey;
        set(brain, !FxState.online ? "Çevrimdışı" : FxState.hasKey ? "Aktif" : "Anahtar yok");
        brain.setTextColor(good ? Nexus.GOOD : Nexus.WARN);
        set(speed, FxState.fps < 0 ? "Efekt kapalı" : FxState.fps < 1 ? "Ölçülüyor" : Math.round(FxState.fps) + " fps");
        set(reply, FxState.lastReplyMs == 0 ? "Henüz yok" : String.format(new java.util.Locale("tr", "TR"), "%.1f sn", FxState.lastReplyMs / 1000f));
        set(ready, label);
        dot(ready, tone);
        set(online, FxState.online ? "Çevrimiçi" : "Çevrimdışı");
        dot(online, FxState.online ? Nexus.GOOD : Nexus.WARN);
        set(model, modelName);
        model.setContentDescription("Model: " + modelName + ". Değiştirmek için dokunun.");
    }

    void user(String s) {
        name.setText(s.isEmpty() ? "Misafir" : s);
        face.setImageDrawable(new NexusAvatar(s));
    }

    /** Ortada mikrofon, iki yanda ses çubukları. Beklerken sakin, dinlerken ve konuşurken gerçek ses gücündedir. */
    private static final class Voice extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final NexusIcon mic = new NexusIcon("mic", 0xFFFFFFFF, 24);
        private Shader disc;

        Voice(Context c) { super(c); }

        @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
            disc = new LinearGradient(w / 2f - h / 2f, 0, w / 2f + h / 2f, h, 0xFF000000 | FxDraw.mix(FxDraw.VIOLET, 0x12082E, .25f),
                    0xFF000000 | FxDraw.mix(FxDraw.BLUE, 0x12082E, .35f), Shader.TileMode.CLAMP);
        }

        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight(), x = w / 2, y = h / 2, d = Nexus.dp(1), r = Math.min(h * .33f, w * .2f), t = FxState.t;
            if (r <= 0) return;
            float loud = FxState.loud * Math.max(FxState.listen, FxState.speak);
            int tone = FxDraw.mix(FxDraw.FUCHSIA, FxState.color() & 0xFFFFFF, Math.max(FxState.listen, FxState.speak));
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setShader(null);
            float step = 4.6f * d, from = r * 1.62f;
            p.setStrokeWidth(1.8f * d);
            for (int i = 0; from + i * step < x - 2 * d; i++) {
                float far = i * step / Math.max(1, x - from);
                float wave = Math.abs(FxDraw.sin(i * 1.7f + t * 1.3f) * FxDraw.cos(i * .63f - t * .8f));
                float tall = (2 + h * .5f * wave * (.34f + .66f * loud)) * (1 - .72f * far);
                p.setColor(FxDraw.argb(230 * (1 - .8f * far), FxDraw.mix(tone, FxDraw.BLUE, far * .6f)));
                for (int s = -1; s <= 1; s += 2) c.drawLine(x + s * (from + i * step), y - tall / 2, x + s * (from + i * step), y + tall / 2, p);
            }
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xFFFFFFFF);
            p.setShader(disc);
            c.drawCircle(x, y, r, p);
            p.setShader(null);
            p.setStyle(Paint.Style.STROKE);
            for (int i = 0; i < 3; i++) {
                float ring = r * (1 + i * .2f + .1f * loud) * (1 + .015f * FxDraw.sin(t * 1.6f + i));
                p.setStrokeWidth((i == 0 ? 2 : 1) * d);
                p.setColor(FxDraw.argb(230 - i * 80, i == 1 ? FxDraw.TEAL : tone));
                if (i == 0) c.drawCircle(x, y, ring, p);
                else for (int k = 0; k < 3; k++) c.drawArc(x - ring, y - ring, x + ring, y + ring, k * 120 + FxState.phase * (i == 1 ? 24 : -17) % 360, 84, false, p);
            }
            int s = (int) (r * .58f);
            mic.setBounds((int) x - s, (int) y - s, (int) x + s, (int) y + s);
            mic.draw(c);
        }
    }
}
