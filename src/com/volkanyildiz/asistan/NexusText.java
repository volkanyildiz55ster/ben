package com.volkanyildiz.asistan;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.Layout;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextPaint;
import android.text.method.LinkMovementMethod;
import android.text.style.*;
import android.view.Gravity;
import android.view.View;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;

/** Markdown bloklarını görünümlere çevirir: başlık, liste, alıntı, tablo ve renkli kod bloğu. */
final class NexusText {
    private static final int INK = 0xFFE8ECFF;
    private static final int[] CODE = {0, 0xFFB49CFF, 0xFF7FE3C4, 0xFF7C88B4, 0xFFFFC38A, 0xFF7CC4FF};

    /** Bölümleri kutuya ekler; yazma efekti için sırayla döner. */
    static ArrayList<View> fill(LinearLayout box, String source) {
        ArrayList<View> out = new ArrayList<View>();
        for (Markdown.Block b : Markdown.parse(source)) {
            View v = b.kind == Markdown.CODE ? code(box.getContext(), b) : b.kind == Markdown.TABLE ? table(box.getContext(), b)
                    : b.kind == Markdown.RULE ? rule(box.getContext()) : paragraph(box.getContext(), b);
            boolean list = b.kind == Markdown.BULLET || b.kind == Markdown.NUMBER;
            box.addView(v, Nexus.at(b.kind == Markdown.CODE || b.kind == Markdown.RULE ? -1 : -2, b.kind == Markdown.RULE ? 1 : -2, 0, 0,
                    box.getChildCount() == 0 ? 0 : b.kind == Markdown.HEAD ? 14 : list ? 5 : 9, 0, b.kind == Markdown.CODE || b.kind == Markdown.TABLE ? 4 : 0));
            out.add(v);
        }
        return out;
    }

    private static View rule(Context c) {
        View v = new View(c);
        v.setBackgroundColor(0x33A9B4FF);
        return v;
    }

    private static TextView paragraph(Context c, Markdown.Block b) {
        float[] heads = {15.5f, 21, 19, 17, 16, 15.5f, 15.5f};
        boolean head = b.kind == Markdown.HEAD;
        TextView t = Nexus.text(c, "", heads[head ? b.level : 0], head ? 0xFFFFFFFF : INK, head ? 2 : 0);
        t.setLineSpacing(0, 1.28f);
        SpannableString s = format(c, b.text);
        int indent = Nexus.dp(20), end = s.length();
        if (b.kind == Markdown.BULLET) {
            s.setSpan(new Mark("", b.level * indent, indent), 0, end, Spanned.SPAN_INCLUSIVE_EXCLUSIVE);
        } else if (b.kind == Markdown.NUMBER) {
            s.setSpan(new Mark(b.label + ".", b.level * indent, Nexus.dp(b.label.length() > 1 ? 32 : 24)), 0, end, Spanned.SPAN_INCLUSIVE_EXCLUSIVE);
        } else if (b.kind == Markdown.QUOTE) {
            t.setTextColor(0xFFBFC8EE);
            GradientDrawable bar = new GradientDrawable();
            bar.setColor(0x1A8FA2FF);
            bar.setCornerRadius(Nexus.dp(10));
            t.setBackground(bar);
            t.setPadding(Nexus.dp(14), Nexus.dp(9), Nexus.dp(14), Nexus.dp(9));
        }
        t.setText(s);
        t.setTextIsSelectable(true);
        if (s.getSpans(0, end, URLSpan.class).length > 0) t.setMovementMethod(LinkMovementMethod.getInstance());
        t.setLinkTextColor(0xFF8DB8FF);
        return t;
    }

    static SpannableString format(Context c, String source) {
        List<Markdown.Span> spans = new ArrayList<Markdown.Span>();
        SpannableString s = new SpannableString(Markdown.inline(source, spans));
        for (Markdown.Span x : spans) {
            if (x.from >= x.to) continue;
            Object what = x.kind == Markdown.BOLD ? new Face(Nexus.font(c, 2), 0xFFFFFFFF) : x.kind == Markdown.ITALIC ? new StyleSpan(Typeface.ITALIC)
                    : x.kind == Markdown.MONO ? new Face(Typeface.MONOSPACE, 0xFFC9BCFF) : x.kind == Markdown.STRIKE ? new StrikethroughSpan() : new URLSpan(x.url);
            s.setSpan(what, x.from, x.to, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            if (x.kind == Markdown.MONO) s.setSpan(new BackgroundColorSpan(0x338C7BFF), x.from, x.to, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        return s;
    }

    private static View code(Context c, final Markdown.Block b) {
        final LinearLayout box = Nexus.column(c);
        GradientDrawable back = new GradientDrawable();
        back.setColor(0xF2040716);
        back.setCornerRadius(Nexus.dp(14));
        back.setStroke(Nexus.dp(1), 0x40839AFF);
        box.setBackground(back);
        LinearLayout head = Nexus.row(c);
        head.setPadding(Nexus.dp(14), 0, Nexus.dp(4), 0);
        head.addView(Nexus.text(c, b.label.isEmpty() ? "Kod" : b.label, 12.5f, 0xFF9AA6D6, 1), Nexus.at(0, -2, 1, 0, 0, 0, 0));
        final TextView copy = Nexus.text(c, "Kopyala", 12.5f, 0xFFC9D2FA, 1);
        copy.setGravity(Gravity.CENTER_VERTICAL);
        copy.setCompoundDrawablesWithIntrinsicBounds(new NexusIcon("copy", 0xFFC9D2FA, 15), null, null, null);
        copy.setCompoundDrawablePadding(Nexus.dp(6));
        copy.setPadding(Nexus.dp(12), 0, Nexus.dp(12), 0);
        copy.setBackground(new NexusGlass(12, NexusGlass.ROW));
        copy.setContentDescription("Kodu kopyala");
        copy.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                copy(v.getContext(), b.text);
                copy.setText("Kopyalandı");
                copy.postDelayed(new Runnable() { public void run() { copy.setText("Kopyala"); } }, 1600);
            }
        });
        head.addView(copy, Nexus.at(-2, 44, 0, 0, 0, 0, 0));
        box.addView(head, Nexus.at(-1, 44, 0, 0, 0, 0, 0));
        SpannableString s = new SpannableString(b.text);
        for (Markdown.Span x : Markdown.tokens(b.text, b.label))
            s.setSpan(new ForegroundColorSpan(CODE[x.kind]), x.from, x.to, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        TextView t = new TextView(c);
        t.setTypeface(Typeface.MONOSPACE);
        t.setTextSize(13);
        t.setTextColor(0xFFDDE4FF);
        t.setLineSpacing(0, 1.25f);
        t.setHorizontallyScrolling(true);
        t.setText(s);
        t.setTextIsSelectable(true);
        t.setPadding(Nexus.dp(14), Nexus.dp(2), Nexus.dp(14), Nexus.dp(14));
        HorizontalScrollView scroll = new HorizontalScrollView(c);
        scroll.setHorizontalScrollBarEnabled(false);
        scroll.addView(t);
        box.addView(scroll);
        return box;
    }

    private static View table(Context c, Markdown.Block b) {
        android.widget.TableLayout table = new android.widget.TableLayout(c);
        String[] rows = b.text.split("\n");
        for (int i = 0; i < rows.length; i++) {
            android.widget.TableRow row = new android.widget.TableRow(c);
            if (i == 0) row.setBackgroundColor(0x2A7F8DFF);
            else if (i % 2 == 0) row.setBackgroundColor(0x10FFFFFF);
            for (String cell : Markdown.cells(rows[i])) {
                TextView t = Nexus.text(c, "", 14, i == 0 ? 0xFFFFFFFF : INK, i == 0 ? 1 : 0);
                t.setText(format(c, cell));
                t.setPadding(Nexus.dp(12), Nexus.dp(8), Nexus.dp(12), Nexus.dp(8));
                t.setMaxWidth(Nexus.dp(240));
                row.addView(t);
            }
            table.addView(row);
        }
        GradientDrawable back = new GradientDrawable();
        back.setColor(0xB0060A1E);
        back.setCornerRadius(Nexus.dp(12));
        back.setStroke(Nexus.dp(1), 0x33839AFF);
        table.setBackground(back);
        table.setClipToOutline(true);
        HorizontalScrollView scroll = new HorizontalScrollView(c);
        scroll.setHorizontalScrollBarEnabled(false);
        scroll.addView(table);
        return scroll;
    }

    static void copy(Context c, String text) {
        ((android.content.ClipboardManager) c.getSystemService(Context.CLIPBOARD_SERVICE)).setPrimaryClip(android.content.ClipData.newPlainText("metin", text));
    }

    /** Belirli bir yazı tipi ve renk (TypefaceSpan'ın bu hâli API 28 ister). */
    private static final class Face extends MetricAffectingSpan {
        private final Typeface face;
        private final int color;
        Face(Typeface face, int color) { this.face = face; this.color = color; }
        @Override public void updateMeasureState(TextPaint p) {
            p.setTypeface(face);
            if (face == Typeface.MONOSPACE) p.setTextSize(p.getTextSize() * .9f);
        }
        @Override public void updateDrawState(TextPaint p) { updateMeasureState(p); p.setColor(color); }
    }

    /** Liste işareti: ışıklı nokta ya da numara. */
    private static final class Mark implements LeadingMarginSpan {
        private final String label;
        private final int from, width;
        Mark(String label, int from, int width) { this.label = label; this.from = from; this.width = width; }
        public int getLeadingMargin(boolean first) { return from + width; }
        public void drawLeadingMargin(Canvas c, Paint p, int x, int dir, int top, int baseline, int bottom, CharSequence text, int start, int end, boolean first, Layout layout) {
            if (!first || start != 0) return;
            int color = p.getColor();
            Paint.Style style = p.getStyle();
            p.setColor(0xFF8FA6FF);
            p.setStyle(Paint.Style.FILL);
            if (label.isEmpty()) c.drawCircle(x + from + width * .32f, baseline - p.getTextSize() * .34f, p.getTextSize() * .16f, p);
            else c.drawText(label, x + from, baseline, p);
            p.setColor(color);
            p.setStyle(style);
        }
    }
}
