package com.volkanyildiz.asistan;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.ArrayList;

/**
 * Sohbet akışı. Kullanıcı mesajı sağda ışıklı balon, yanıt solda biçimli metin ve kod bloklarıyla cam kart olur.
 * Satırlar "Siz: " ya da "Asistan: " ile başlar; diğerleri bilgi notudur.
 */
public class ChatView extends ScrollView {
    /** Yanıtın altındaki düğmeler. */
    interface Tools {
        void speak(String text);
        void share(String text);
        void again();
    }

    private static final ArrayList<String> lines = new ArrayList<String>();
    private static final ArrayList<Long> rows = new ArrayList<Long>();
    /** Süren konuşmanın kimliği; ilk mesajda verilir. */
    private static long talk;
    private static final int MAX = 60;
    private final LinearLayout box;
    private final Tools tools;
    private View waiting, again;
    private boolean follow = true, askAgain;
    public boolean animated = true;
    /** Son mesajdan uzaklaşınca ya da dönünce çağrılır. */
    Runnable scrolled;

    ChatView(Context c, Tools tools) {
        super(c);
        this.tools = tools;
        box = Nexus.open(Nexus.column(c));
        box.setPadding(Nexus.dp(12), Nexus.dp(14), Nexus.dp(12), Nexus.dp(18));
        addView(box, new LayoutParams(-1, -2));
        setVerticalFadingEdgeEnabled(true);
        setFadingEdgeLength(Nexus.dp(22));
        setVerticalScrollBarEnabled(false);
        setFillViewport(true);
        setOverScrollMode(OVER_SCROLL_NEVER);
        rebuild();
    }

    static void reset() {
        lines.clear();
        rows.clear();
        talk = 0;
    }

    static long talk() { return talk; }
    static boolean empty() { return lines.isEmpty(); }

    /** Kayıtlı bir konuşmayı ekrana alır; yeni mesajlar onun devamı olur. */
    static void open(Db.Talk chosen, ArrayList<String> messages) {
        reset();
        talk = chosen.id;
        for (int i = Math.max(0, messages.size() - MAX); i < messages.size(); i++) {
            lines.add(messages.get(i));
            rows.add(chosen.rows.get(i));
        }
    }

    /** Yapay zekâya önceki konuşma olarak verilecek {user|model, metin} çiftleri. */
    static ArrayList<String[]> turns() {
        ArrayList<String[]> out = new ArrayList<String[]>();
        for (int i = 1; i < lines.size(); i++)
            if (lines.get(i - 1).startsWith("Siz: ") && lines.get(i).startsWith("Asistan: ")) {
                out.add(new String[]{"user", lines.get(i - 1).substring(5)});
                out.add(new String[]{"model", lines.get(i).substring(9)});
            }
        while (out.size() > 30) out.remove(0);
        return out;
    }

    void rebuild() {
        FxTypewriter.finish();
        box.removeAllViews();
        waiting = again = null;
        askAgain = false;
        for (String s : lines) bubble(s, false);
        end(true);
    }

    /** Yanıt beklerken küçük küre ve akan noktalar (ya da iskelet) görünür. */
    void waiting(boolean on, boolean skeleton) {
        if (on == (waiting != null)) return;
        if (on) {
            LinearLayout row = Nexus.row(getContext());
            row.addView(avatar(), Nexus.at(30, 30, 0, 0, 0, 12, 0));
            row.addView(skeleton ? new FxSkeleton(getContext()) : new Dots(getContext()), Nexus.at(skeleton ? 260 : 56, skeleton ? 54 : 30, 0, 0, 0, 0, 0));
            row.setContentDescription("Yanıt hazırlanıyor");
            waiting = row;
            box.addView(row, Nexus.at(-1, -2, 0, 0, 10, 0, 6));
            end(false);
        } else {
            box.removeView(waiting);
            waiting = null;
        }
    }

    public void add(String line) {
        waiting(false, false);
        retry(false);
        lines.add(line);
        long row = 0;
        if (talk == 0) talk = System.currentTimeMillis();
        if (getContext().getSharedPreferences("ayarlar", Context.MODE_PRIVATE).getBoolean("gecmis", true))
            row = Db.get(getContext()).addChat(line, talk);
        rows.add(row);
        if (lines.size() > MAX) {
            lines.remove(0);
            rows.remove(0);
            if (box.getChildCount() > 0) box.removeViewAt(0);
        }
        bubble(line, animated && !Access.still);
        end(line.startsWith("Siz: "));
    }

    /** Yeniden oluşturulan yanıt eskisinin yerini alır. */
    void dropAnswer() {
        int i = lines.size() - 1;
        if (i < 0 || !lines.get(i).startsWith("Asistan: ")) return;
        FxTypewriter.finish();
        lines.remove(i);
        long row = rows.remove(i);
        if (row > 0) Db.get(getContext()).deleteChat(row);
        waiting(false, false);
        box.removeViewAt(box.getChildCount() - 1);
        again = null;
        askAgain = false;
    }

    /** Son yanıt yapay zekâdan geldiyse altında "Yeniden oluştur" görünür. */
    void retry(boolean on) {
        askAgain = on;
        if (again != null) again.setVisibility(on ? VISIBLE : GONE);
    }

    boolean atEnd() { return follow; }

    @Override protected void onScrollChanged(int x, int y, int oldX, int oldY) {
        super.onScrollChanged(x, y, oldX, oldY);
        boolean now = box.getHeight() - y - getHeight() < Nexus.dp(90);
        if (now == follow) return;
        follow = now;
        if (scrolled != null) scrolled.run();
    }

    /** Kullanıcı eski mesajları okurken ekran aşağı çekilmez; force son mesaja götürür. */
    void end(boolean force) {
        if (!force && !follow) return;
        post(new Runnable() {
            public void run() {
                int y = Math.max(0, box.getHeight() - getHeight());
                if (animated && !Access.still) smoothScrollTo(0, y); else scrollTo(0, y);
            }
        });
    }

    /** Sohbet kendi alanında kalır; baloncuk başlığın üstüne taşmaz. */
    @Override public void draw(Canvas c) {
        c.save();
        c.clipRect(getScrollX(), getScrollY(), getScrollX() + getWidth(), getScrollY() + getHeight());
        super.draw(c);
        c.restore();
    }

    private ImageView avatar() {
        ImageView v = new ImageView(getContext());
        v.setImageDrawable(new NexusMark(30, true));
        v.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        return v;
    }

    private void bubble(String line, boolean animate) {
        boolean mine = line.startsWith("Siz: "), bot = line.startsWith("Asistan: ");
        final String text = mine ? line.substring(5) : bot ? line.substring(9) : line;
        View whole;
        ArrayList<View> parts = new ArrayList<View>();
        if (mine) whole = mine(text);
        else if (bot) whole = bot(text, parts);
        else whole = note(text);
        if (!animate) return;
        whole.setAlpha(0);
        whole.setTranslationY(Nexus.dp(18));
        if (mine) { whole.setScaleX(.94f); whole.setScaleY(.94f); }
        whole.animate().alpha(1).translationY(0).scaleX(1).scaleY(1).setDuration(300).setInterpolator(Nexus.EASE);
        if (bot) FxTypewriter.type(parts, new Runnable() { public void run() { end(false); } });
    }

    private View mine(String text) {
        TextView t = Nexus.text(getContext(), text, 15.5f, 0xFFFFFFFF, 0);
        t.setLineSpacing(0, 1.22f);
        t.setTextIsSelectable(true);
        t.setPadding(Nexus.dp(16), Nexus.dp(11), Nexus.dp(16), Nexus.dp(11));
        t.setBackground(new NexusGlass(20, NexusGlass.SOLID));
        LinearLayout.LayoutParams p = Nexus.at(-2, -2, 0, 48, 12, 0, 4);
        p.gravity = Gravity.RIGHT;
        box.addView(t, p);
        return t;
    }

    private View note(String text) {
        TextView t = Nexus.text(getContext(), text, 13, Nexus.dim(), 0);
        t.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams p = Nexus.at(-2, -2, 0, 24, 10, 24, 6);
        p.gravity = Gravity.CENTER_HORIZONTAL;
        box.addView(t, p);
        return t;
    }

    private View bot(final String text, ArrayList<View> parts) {
        LinearLayout row = Nexus.open(new LinearLayout(getContext()));
        boolean narrow = getResources().getConfiguration().screenWidthDp < 380;
        if (!narrow) row.addView(avatar(), Nexus.at(30, 30, 0, 0, 2, 10, 0));
        LinearLayout column = Nexus.column(getContext());
        LinearLayout card = Nexus.column(getContext());
        card.setBackground(new NexusGlass(20, NexusGlass.CARD));
        card.setPadding(Nexus.dp(16), Nexus.dp(13), Nexus.dp(16), Nexus.dp(13));
        parts.addAll(NexusText.fill(card, text));
        column.addView(card, Nexus.at(-2, -2, 0, 0, 0, 0, 0));
        LinearLayout bar = Nexus.row(getContext());
        tool(bar, "copy", "Kopyala", new OnClickListener() {
            public void onClick(final View v) {
                NexusText.copy(getContext(), text);
                ((ImageView) v).setImageDrawable(new NexusIcon("check", Nexus.GOOD, 17));
                v.announceForAccessibility("Kopyalandı");
                v.postDelayed(new Runnable() {
                    public void run() { ((ImageView) v).setImageDrawable(new NexusIcon("copy", 0xFF97A3D0, 17)); }
                }, 1500);
            }
        });
        tool(bar, "sound", "Sesli oku", new OnClickListener() { public void onClick(View v) { tools.speak(text); } });
        tool(bar, "share", "Paylaş", new OnClickListener() { public void onClick(View v) { tools.share(text); } });
        again = tool(bar, "refresh", "Yeniden oluştur", new OnClickListener() { public void onClick(View v) { tools.again(); } });
        again.setVisibility(askAgain ? VISIBLE : GONE);
        column.addView(bar, Nexus.at(-2, 44, 0, 2, 0, 0, 0));
        row.addView(column, Nexus.at(0, -2, 1, 0, 0, narrow ? 0 : 12, 0));
        box.addView(row, Nexus.at(-1, -2, 0, 0, 10, 0, 0));
        return row;
    }

    private View tool(LinearLayout bar, String icon, String label, OnClickListener l) {
        ImageView v = Nexus.button(getContext(), icon, label, l);
        v.setImageDrawable(new NexusIcon(icon, 0xFF97A3D0, 17));
        v.setBackground(new NexusGlass(14, NexusGlass.ROW));
        bar.addView(v, Nexus.at(42, 44, 0, 0, 0, 0, 0));
        return v;
    }

    /** Sırayla parlayan üç ışık noktası. */
    private static final class Dots extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Dots(Context c) { super(c); }
        @Override protected void onDraw(Canvas c) {
            float t = (System.nanoTime() / 1000000 % 1000000) / 1000f, y = getHeight() / 2f;
            for (int i = 0; i < 3; i++) {
                float k = Access.still ? .6f : .5f + .5f * FxDraw.sin(t * 5 - i * .9f);
                p.setColor(FxDraw.argb(110 + 145 * k, FxDraw.mix(FxDraw.TEAL, FxDraw.VIOLET, i / 2f)));
                c.drawCircle(Nexus.dp(9 + i * 15), y - Nexus.dp(3) * k, Nexus.dp(3) + Nexus.dp(1.4f) * k, p);
            }
            if (!Access.still) postInvalidateOnAnimation();
        }
    }
}
