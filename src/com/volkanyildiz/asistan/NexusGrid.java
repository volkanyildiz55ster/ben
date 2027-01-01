package com.volkanyildiz.asistan;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;

/** Genişliğe göre sütun sayısını seçen ızgara; bir satırdaki kartlar eş boydadır. */
final class NexusGrid extends ViewGroup {
    private final int min, gap, least, most;
    private int columns = 1;

    /** min: kartın en dar hâli (dp); least ve most: en az ve en çok sütun. */
    NexusGrid(Context c, int min, int gap, int least, int most) {
        super(c);
        this.min = Nexus.dp(min);
        this.gap = Nexus.dp(gap);
        this.least = least;
        this.most = most;
        Nexus.open(this);
    }

    private int cell(int width) { return (width - gap * (columns - 1)) / columns; }

    private int rowHeight(int row) {
        int h = 0;
        for (int i = row * columns; i < Math.min(getChildCount(), (row + 1) * columns); i++) h = Math.max(h, getChildAt(i).getMeasuredHeight());
        return h;
    }

    @Override protected void onMeasure(int ws, int hs) {
        int w = MeasureSpec.getSize(ws), n = getChildCount();
        columns = Math.max(least, Math.min(most, (w + gap) / (min + gap)));
        if (columns == 3 && n == 4) columns = 2; // dört kart 3+1 dizilmesin
        int size = MeasureSpec.makeMeasureSpec(cell(w), MeasureSpec.EXACTLY), total = 0;
        for (int i = 0; i < n; i++) getChildAt(i).measure(size, MeasureSpec.UNSPECIFIED);
        for (int row = 0; row * columns < n; row++) {
            int h = rowHeight(row);
            for (int i = row * columns; i < Math.min(n, (row + 1) * columns); i++)
                getChildAt(i).measure(size, MeasureSpec.makeMeasureSpec(h, MeasureSpec.EXACTLY));
            total += h + (row == 0 ? 0 : gap);
        }
        setMeasuredDimension(w, total);
    }

    @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
        int cell = cell(r - l), y = 0;
        for (int row = 0; row * columns < getChildCount(); row++) {
            for (int i = row * columns; i < Math.min(getChildCount(), (row + 1) * columns); i++) {
                View v = getChildAt(i);
                int x = (i - row * columns) * (cell + gap);
                v.layout(x, y, x + cell, y + v.getMeasuredHeight());
            }
            y += rowHeight(row) + gap;
        }
    }
}
