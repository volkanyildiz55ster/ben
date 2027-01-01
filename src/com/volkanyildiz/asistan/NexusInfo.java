package com.volkanyildiz.asistan;

import android.content.Context;
import android.graphics.*;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Sağ bilgi paneli: gerçek bağlantı, yapay zekâ, pil ve ses durumu; grafik asistanın o anki etkinliğini çizer. */
final class NexusInfo extends ScrollView {
    interface Menu {
        void models(View anchor);
        void personas();
        void settings();
        void weather();
        void talk();
        void close();
    }

    private final TextView link, brain, reply, power, clock, sky, model, persona, voice, voiceNote, summary;
    private final View skyRow;
    private final Graph graph;
    final MicButton mic;
    final ImageView close;

    NexusInfo(Context c, final Menu menu) {
        super(c);
        setVerticalScrollBarEnabled(false);
        LinearLayout box = Nexus.column(c);
        addView(box);

        LinearLayout status = card(box, 0);
        LinearLayout head = Nexus.row(c);
        TextView title = Nexus.text(c, "Sistem durumu", 16, Nexus.TEXT, 1);
        head.addView(title, Nexus.at(0, -2, 1, 0, 0, 0, 0));
        close = Nexus.button(c, "close", "Bilgi panelini kapat", new OnClickListener() { public void onClick(View v) { menu.close(); } });
        close.setBackground(new NexusGlass(14, NexusGlass.ROW));
        head.addView(close, Nexus.at(44, 44, 0, 0, -8, -8, -8));
        status.addView(head, Nexus.at(-1, -2, 0, 0, 0, 0, 2));
        summary = Nexus.text(c, "", 13, Nexus.GOOD, 1);
        status.addView(summary, Nexus.at(-1, -2, 0, 0, 0, 0, 6));
        graph = new Graph(c, false);
        live.add(graph);
        status.addView(graph, Nexus.at(-1, 62, 0, 0, 2, 0, 8));
        link = row(status, "wifi", "Bağlantı", null);
        brain = row(status, "chip", "Yapay zekâ", new OnClickListener() { public void onClick(View v) { menu.settings(); } });
        reply = row(status, "timer", "Son yanıt süresi", null);
        power = row(status, "battery", "Pil", null);
        clock = row(status, "sun", "Saat", null);
        sky = row(status, "cloud", "Hava", new OnClickListener() { public void onClick(View v) { menu.weather(); } });
        skyRow = (View) sky.getParent();

        LinearLayout active = card(box, 12);
        active.addView(Nexus.text(c, "Aktif model", 16, Nexus.TEXT, 1), Nexus.at(-1, -2, 0, 0, 0, 0, 6));
        model = row(active, "spark", "Model", new OnClickListener() { public void onClick(View v) { menu.models(v); } });
        persona = row(active, "users", "Asistan", new OnClickListener() { public void onClick(View v) { menu.personas(); } });

        LinearLayout talk = card(box, 12);
        talk.addView(Nexus.text(c, "Sesli asistan", 16, Nexus.TEXT, 1));
        mic = new MicButton(c, true);
        mic.setContentDescription("Sesli sohbeti başlat");
        mic.setOnClickListener(new OnClickListener() { public void onClick(View v) { FxTouch.tick(v); menu.talk(); } });
        LinearLayout.LayoutParams middle = Nexus.at(112, 112, 0, 0, 4, 0, 0);
        middle.gravity = Gravity.CENTER_HORIZONTAL;
        talk.addView(mic, middle);
        live.add(mic);
        voice = Nexus.text(c, "", 15, Nexus.TEXT, 1);
        voice.setGravity(Gravity.CENTER);
        talk.addView(voice, Nexus.at(-1, -2, 0, 0, 0, 0, 0));
        voiceNote = Nexus.text(c, "", 12.5f, Nexus.dim(), 0);
        voiceNote.setGravity(Gravity.CENTER);
        talk.addView(voiceNote, Nexus.at(-1, -2, 0, 0, 2, 0, 2));
    }

    /** Kare saatine bağlanacak canlı parçalar. */
    final java.util.ArrayList<View> live = new java.util.ArrayList<View>();

    private LinearLayout card(LinearLayout box, int top) {
        LinearLayout card = new LinearLayout(getContext()) {
            private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            private final Path edge = new Path(), rim = new Path();
            private final FxNeonFrame neon = new FxNeonFrame();
            @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
                edge.rewind();
                edge.addRoundRect(0, 0, w, h, Nexus.dp(22), Nexus.dp(22), Path.Direction.CW);
                float d = Nexus.dp(100) / 100f;
                rim.rewind();
                rim.addRoundRect(1, 1, w / d - 1, h / d - 1, 21, 21, Path.Direction.CW);
            }
            /** Holografik tarama: arada bir yukarıdan aşağı geçen ışık çizgisi. */
            @Override protected void dispatchDraw(Canvas c) {
                super.dispatchDraw(c);
                // Asistan çalışırken kartın kenarında ışık dolaşır
                if (FxState.state != FxState.IDLE && !Access.still && getTop() > 0) {
                    float d = Nexus.dp(100) / 100f;
                    c.save();
                    c.scale(d, d);
                    p.setShader(null);
                    neon.draw(c, p, rim, FxState.color() & 0xFFFFFF);
                    c.restore();
                    p.setStyle(Paint.Style.FILL);
                    p.setColor(0xFFFFFFFF);
                }
                float k = FxDraw.frac((FxState.t + getTop() * .01f) / 9) * 6;
                if (!Fx.on(Fx.SCAN) || Access.still || FxLevel.level == 0 || k > 1) return;
                c.save();
                c.clipPath(edge);
                float y = getHeight() * k, tall = Nexus.dp(34);
                p.setShader(new LinearGradient(0, y - tall, 0, y, FxDraw.TEAL, 0x3A000000 | FxDraw.TEAL, Shader.TileMode.CLAMP));
                c.drawRect(0, y - tall, getWidth(), y, p);
                c.restore();
            }
        };
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(new NexusGlass(22, NexusGlass.PANEL));
        card.setPadding(Nexus.dp(16), Nexus.dp(14), Nexus.dp(16), Nexus.dp(14));
        box.addView(card, Nexus.at(-1, -2, 0, 0, top, 0, 0));
        live.add(card);
        return card;
    }

    void dense(boolean on) { for (View v : live) if (v.getBackground() instanceof NexusGlass) NexusGlass.dense(v, on); }

    private TextView row(LinearLayout card, String icon, String label, OnClickListener l) {
        LinearLayout row = Nexus.row(getContext());
        row.setMinimumHeight(Nexus.dp(l == null ? 34 : 44));
        ImageView mark = new ImageView(getContext());
        mark.setImageDrawable(new NexusIcon(icon, 0xFF9DB0FF, 17));
        row.addView(mark, Nexus.at(17, 17, 0, 0, 0, 10, 0));
        row.addView(Nexus.text(getContext(), label, 13.5f, Nexus.dim(), 0));
        TextView value = Nexus.text(getContext(), "", 13.5f, Nexus.TEXT, 1);
        value.setGravity(Gravity.RIGHT);
        value.setMaxLines(2);
        row.addView(value, Nexus.at(0, -2, 1, 10, 0, 0, 0));
        if (l != null) {
            row.setBackground(new NexusGlass(12, NexusGlass.ROW));
            row.setClickable(true);
            row.setFocusable(true);
            row.setOnClickListener(l);
            row.setPadding(Nexus.dp(8), 0, Nexus.dp(8), 0);
            ImageView go = new ImageView(getContext());
            go.setImageDrawable(new NexusIcon("right", 0xFF98A4D2, 14));
            row.addView(go, Nexus.at(14, 14, 0, 4, 0, 0, 0));
        }
        card.addView(row, Nexus.at(-1, -2, 0, l == null ? 0 : -8, 0, l == null ? 0 : -8, 0));
        return value;
    }

    private static void set(TextView v, String s) { if (!s.contentEquals(v.getText())) v.setText(s); }

    /** Bilgileri tazeler; yalnızca değişen yazı yeniden ölçülür. */
    void update(String modelName, String personaName, boolean mayListen, String temperature) {
        set(link, FxState.link);
        link.setTextColor(FxState.online ? Nexus.GOOD : Nexus.BAD);
        set(brain, FxState.hasKey ? "Anahtar kayıtlı" : "Anahtar gerekli");
        brain.setTextColor(FxState.hasKey ? Nexus.GOOD : Nexus.WARN);
        set(reply, FxState.lastReplyMs == 0 ? "Henüz yok" : String.format(new java.util.Locale("tr", "TR"), "%.1f sn", FxState.lastReplyMs / 1000f));
        set(power, "%" + FxState.battery);
        power.setTextColor(FxState.battery <= 15 ? Nexus.WARN : Nexus.TEXT);
        String now = new java.text.SimpleDateFormat("HH:mm, d MMMM", new java.util.Locale("tr", "TR")).format(new java.util.Date());
        if (!now.contentEquals(clock.getText())) {
            clock.setText(now);
            if (Fx.on(Fx.CLOCK) && !Access.still && isShown()) { // dakika değişince kayarak yenilenir
                clock.setAlpha(0);
                clock.setTranslationY(Nexus.dp(9));
                clock.animate().alpha(1).translationY(0).setDuration(360).setInterpolator(Nexus.EASE);
            }
        }
        skyRow.setVisibility(temperature == null ? GONE : VISIBLE);
        if (temperature != null) set(sky, temperature);
        boolean good = FxState.online && FxState.hasKey && FxState.alarm < .25f;
        set(summary, !FxState.online ? "Çevrimdışı: yalnızca telefondaki komutlar çalışır" : !FxState.hasKey ? "Yapay zekâ için anahtar gerekiyor"
                : FxState.alarm >= .25f ? "Son işlem tamamlanamadı" : "Her şey hazır");
        summary.setTextColor(good ? Nexus.GOOD : FxState.online && FxState.alarm < .25f ? Nexus.WARN : Nexus.BAD);
        set(model, modelName);
        set(persona, personaName);
        boolean on = FxState.state == FxState.LISTENING;
        set(voice, FxState.label());
        set(voiceNote, !mayListen ? "İlk kullanımda mikrofon izni istenir" : on ? "Sizi duyuyorum" : "Konuşmaya başlamak için dokunun");
        mic.set(on, FxState.loud);
    }

    /** Son saniyelerde asistanın ne kadar çalıştığı: düşünme, dinleme ve konuşma gücü. */
    static final class Graph extends View {
        private static final int N = 64;
        private final float[] past = new float[N];
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path(), area = new Path();
        private Shader under, stroke;
        private float last;
        private int at;
        private final boolean green;

        /** green: ana ekrandaki küçük, yeşil hâli. */
        Graph(Context c, boolean green) {
            super(c);
            this.green = green;
            setContentDescription("Asistan etkinliği grafiği");
            p.setStrokeJoin(Paint.Join.ROUND);
        }

        @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
            under = new LinearGradient(0, 0, 0, h, green ? 0x502EE6A0 : 0x55000000 | FxDraw.TEAL, green ? 0x2EE6A0 : FxDraw.TEAL, Shader.TileMode.CLAMP);
            stroke = new LinearGradient(0, 0, w, 0, green ? 0xB02EE6A0 : 0x66000000 | FxDraw.VIOLET, 0xFF2EE6A0, Shader.TileMode.CLAMP);
        }

        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight(), t = FxState.t;
            if (t - last > .09f || t < last) {
                last = t;
                float work = Math.max(FxState.loud, Math.max(FxState.think * (.45f + .25f * FxDraw.sin(t * 7)), Math.max(FxState.listen * .2f, FxState.alarm * .9f)));
                past[at] = .1f + .035f * FxDraw.sin(t * 2.1f) + .8f * Math.max(0, work);
                at = (at + 1) % N;
            }
            p.setStyle(Paint.Style.STROKE);
            p.setShader(null);
            p.setStrokeWidth(1);
            p.setColor(0x1AA9B4FF);
            for (int i = 1; i < 4; i++) c.drawLine(0, h * i / 4, w, h * i / 4, p);
            path.rewind();
            float px = 0, py = 0;
            for (int i = 0; i < N; i++) {
                float x = w * i / (N - 1f), y = h * (.94f - .86f * Math.min(1, past[(at + i) % N]));
                if (i == 0) path.moveTo(x, y); else path.quadTo(px, py, (px + x) / 2, (py + y) / 2);
                px = x;
                py = y;
            }
            path.lineTo(px, py);
            area.set(path);
            area.lineTo(w, h);
            area.lineTo(0, h);
            area.close();
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xFFFFFFFF);
            p.setShader(under);
            c.drawPath(area, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(Nexus.dp(2));
            p.setShader(stroke);
            c.drawPath(path, p);
            p.setShader(null);
            p.setStyle(Paint.Style.FILL);
            p.setColor(Nexus.GOOD);
            c.drawCircle(w - Nexus.dp(3), py, Nexus.dp(3), p);
        }
    }
}
