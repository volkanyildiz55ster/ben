package com.volkanyildiz.asistan;

import android.content.Context;
import android.graphics.*;
import android.view.View;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/** Gün şeridi: PZT…PAZ, bugün parlak ve büyük; altında tarih. */
final class DayStripView extends View {
    private static final String[] DAYS = {"PZT", "SAL", "ÇAR", "PER", "CUM", "CMT", "PAZ"};
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF box = new RectF();
    private final SimpleDateFormat format = new SimpleDateFormat("d MMMM yyyy, EEEE", new Locale("tr", "TR"));
    private ArkTheme theme = ArkTheme.ALL[2];
    private String date = "";
    private int today;

    DayStripView(Context c) {
        super(c);
        p.setTextAlign(Paint.Align.CENTER);
        refresh();
    }

    void theme(ArkTheme t) {
        theme = t;
        invalidate();
    }

    void refresh() {
        String now = format.format(new Date());
        if (now.equals(date)) return;
        date = now;
        today = (Calendar.getInstance().get(Calendar.DAY_OF_WEEK) + 5) % 7; // Pazartesi = 0
        setContentDescription(date);
        invalidate();
    }

    @Override protected void onMeasure(int w, int h) {
        float d = getResources().getDisplayMetrics().density;
        setMeasuredDimension(MeasureSpec.getSize(w), Math.round(54 * d * Access.text));
    }

    @Override protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight(), step = w / 7;
        for (int i = 0; i < 7; i++) {
            float x = step * i + step / 2;
            boolean now = i == today;
            if (now) {
                box.set(step * i + 3, 2, step * i + step - 3, h * .62f);
                p.setStyle(Paint.Style.FILL);
                p.setColor(theme.ring);
                p.setAlpha(60);
                c.drawRoundRect(box, 12, 12, p);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(2);
                p.setAlpha(255);
                c.drawRoundRect(box, 12, 12, p);
            }
            p.setStyle(Paint.Style.FILL);
            p.setColor(now ? theme.text : theme.dim);
            p.setTypeface(now ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
            p.setTextSize(Math.min(step * .42f, h * (now ? .32f : .22f)));
            c.drawText(DAYS[i], x, h * (now ? .43f : .4f), p);
        }
        p.setTypeface(Typeface.DEFAULT);
        p.setColor(theme.text);
        p.setTextSize(h * .24f);
        c.drawText(date, w / 2, h * .93f, p);
    }
}
