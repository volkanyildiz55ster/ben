package com.volkanyildiz.asistan;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.ArrayList;

/** Kayarak gelen sohbet balonları; asistan yanıtları harf harf yazılır. */
public class ChatView extends ScrollView {
    private static final ArrayList<String> lines = new ArrayList<String>();
    private final LinearLayout box;
    private final Theme theme;
    public boolean animated = true;

    public ChatView(Context c, Theme theme) {
        super(c);
        this.theme = theme;
        box = new LinearLayout(c);
        box.setOrientation(LinearLayout.VERTICAL);
        addView(box);
        setVerticalFadingEdgeEnabled(true);
        setFadingEdgeLength(dp(24));
        for (String s : lines) bubble(s, false);
        toEnd();
    }

    static void reset() { lines.clear(); }

    public static boolean empty() { return lines.isEmpty(); }

    private View skeleton;

    void waiting(boolean on) {
        if (on == (skeleton != null)) return;
        if (on) {
            skeleton = new FxSkeleton(getContext());
            box.addView(skeleton);
            toEnd();
        } else {
            box.removeView(skeleton);
            skeleton = null;
        }
    }

    public void add(String line) {
        waiting(false);
        lines.add(line);
        if (getContext().getSharedPreferences("ayarlar", Context.MODE_PRIVATE).getBoolean("gecmis", true))
            Db.get(getContext()).addChat(line);
        if (lines.size() > 60) {
            lines.remove(0);
            box.removeViewAt(0);
        }
        bubble(line, animated);
        toEnd();
    }

    public void clear() {
        lines.clear();
        box.removeAllViews();
        skeleton = null;
    }

    /** Üst düzen çocukları kırpmadığı için kaydırılan balonlar başlığın üstüne taşıyordu; sohbet kendi alanında kalır. */
    @Override public void draw(Canvas c) {
        c.save();
        c.clipRect(getScrollX(), getScrollY(), getScrollX() + getWidth(), getScrollY() + getHeight());
        super.draw(c);
        if (FxSkin.skin == FxSkin.ARMOR && box.getChildCount() == 0) hello(c);
        c.restore();
    }

    private final android.graphics.Paint ink = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);

    /** Robot temasında sohbet boşken karşılama satırı ve ses dalgası. */
    private void hello(Canvas c) {
        float d = getResources().getDisplayMetrics().density, h = Math.min(getHeight() - 8 * d, 64 * d), w = getWidth();
        float top = (getHeight() - h) / 2, mid = top + h / 2, l = 8 * d, x = l + 16 * d;
        if (h < 34 * d) return;
        ink.setStyle(android.graphics.Paint.Style.FILL);
        ink.setColor(FxSkin.bar);
        c.drawRoundRect(l, top, w - l, top + h, 12 * d, 12 * d, ink);
        ink.setStyle(android.graphics.Paint.Style.STROKE);
        ink.setStrokeWidth(d);
        ink.setColor(0xB0000000 | FxDraw.BLUE);
        c.drawRoundRect(l, top, w - l, top + h, 12 * d, 12 * d, ink);
        ink.setStrokeCap(android.graphics.Paint.Cap.ROUND);
        ink.setStrokeWidth(3 * d);
        for (int i = 0; i < 9; i++) {
            float tall = h * (.06f + .26f * FxDraw.sin((i + 1) * .314f) * (.45f + .55f * Math.abs(FxDraw.sin(i * 1.9f))));
            ink.setColor(0xFF000000 | FxDraw.mix(0xC45CFF, FxDraw.TEAL, i / 8f));
            c.drawLine(x + i * 6 * d, mid - tall, x + i * 6 * d, mid + tall, ink);
        }
        ink.setStyle(android.graphics.Paint.Style.FILL);
        ink.setTypeface(FxDraw.SANS_BOLD);
        ink.setTextSize(15 * d * Access.text);
        ink.setColor(0xFFF4FAFF);
        c.drawText("Merhaba,", x + 66 * d, mid - 4 * d, ink);
        ink.setTypeface(android.graphics.Typeface.DEFAULT);
        ink.setTextSize(13 * d * Access.text);
        ink.setColor(FxSkin.dim);
        c.drawText("Nasıl yardımcı olabilirim?", x + 66 * d, mid + 15 * d * Access.text, ink);
    }

    private void toEnd() {
        post(new Runnable() { public void run() { fullScroll(View.FOCUS_DOWN); } });
    }

    private void bubble(String line, boolean animate) {
        boolean mine = line.startsWith("Siz: "), bot = line.startsWith("Asistan: ");
        final String text = mine ? line.substring(5) : bot ? line.substring(9) : line;
        final TextView t = new TextView(getContext());
        t.setTextSize(15);
        t.setTextColor(mine ? (theme.light ? Color.WHITE : 0xFF06121C) : theme.text);
        t.setPadding(dp(14), dp(8), dp(14), dp(8));
        t.setTextIsSelectable(true);
        GradientDrawable d = new GradientDrawable();
        float r = dp(18), s = dp(4);
        d.setCornerRadii(mine ? new float[]{r, r, r, r, s, s, r, r} : new float[]{r, r, r, r, r, r, s, s});
        d.setColor(mine ? theme.accent : (theme.card & 0x00FFFFFF) | 0xE6000000); // yazı arkadaki efektlerden ayrışsın
        if (!mine) d.setStroke(1, (theme.accent & 0x00FFFFFF) | 0x66000000);
        t.setBackground(d);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.gravity = mine ? Gravity.RIGHT : Gravity.LEFT;
        lp.setMargins(dp(mine ? 56 : 10), dp(4), dp(mine ? 10 : 40), dp(2));
        box.addView(t, lp);
        t.setText(text);
        if (!animate) return;
        t.setAlpha(0);
        t.setTranslationY(dp(24));
        t.animate().alpha(1).translationY(0).setDuration(280);
        if (!bot) return;
        FxTypewriter.type(t, text, new Runnable() { public void run() { toEnd(); } });
    }

    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }
}
