package com.volkanyildiz.asistan;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.BitmapDrawable;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Tüm uygulamalar ve Nebula X komutları; aramalı liste. */
final class AllAppsView extends LinearLayout {
    interface Listener {
        void open(AppRepo.App app);
        void command(String name);
        void close();
    }

    /** Listede görünen asistan komutları. */
    static final String[] COMMANDS = {"Günlük özet", "Hava durumu", "Haberler", "Döviz", "Kamera", "Modeller", "Sohbet",
            "Notlar", "Hatırlatıcılar", "Ayarlar"};
    private static final Locale TR = new Locale("tr", "TR");

    Listener listener;
    private final EditText search;
    private final List<AppRepo.App> apps = new ArrayList<AppRepo.App>();
    private final List<Object> shown = new ArrayList<Object>();
    private final BaseAdapter adapter;
    private final float density;

    AllAppsView(Context c) {
        super(c);
        density = c.getResources().getDisplayMetrics().density;
        setOrientation(VERTICAL);
        setBackgroundColor(0xF5030611);
        setClickable(true);
        LinearLayout top = new LinearLayout(c);
        search = new EditText(c);
        search.setHint("Uygulama veya komut ara");
        search.setSingleLine(true);
        search.setTextColor(Color.WHITE);
        search.setHintTextColor(0xFF8FA6D0);
        top.addView(search, new LayoutParams(0, -2, 1));
        Button close = new Button(c);
        close.setText("Kapat");
        close.setOnClickListener(new OnClickListener() {
            public void onClick(View v) { listener.close(); }
        });
        top.addView(close);
        addView(top);
        ListView list = new ListView(c);
        adapter = new BaseAdapter() {
            public int getCount() { return shown.size(); }
            public Object getItem(int i) { return shown.get(i); }
            public long getItemId(int i) { return i; }
            public View getView(int i, View old, ViewGroup parent) {
                TextView t = old == null ? row() : (TextView) old;
                Object item = shown.get(i);
                BitmapDrawable icon = null;
                if (item instanceof AppRepo.App) {
                    t.setText(((AppRepo.App) item).label);
                    icon = new BitmapDrawable(getResources(), ((AppRepo.App) item).icon);
                    icon.setBounds(0, 0, dp(40), dp(40));
                } else t.setText("✦  " + item);
                t.setTextColor(icon == null ? 0xFF2CF5E0 : Color.WHITE);
                t.setCompoundDrawables(icon, null, null, null);
                return t;
            }
        };
        list.setAdapter(adapter);
        list.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            public void onItemClick(AdapterView<?> a, View v, int i, long id) {
                Object item = shown.get(i);
                if (item instanceof AppRepo.App) listener.open((AppRepo.App) item);
                else listener.command((String) item);
            }
        });
        addView(list, new LayoutParams(-1, 0, 1));
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c2) { }
            public void onTextChanged(CharSequence s, int a, int b, int c2) { }
            public void afterTextChanged(Editable e) { filter(); }
        });
        filter();
    }

    private int dp(int v) { return Math.round(v * density); }

    private TextView row() {
        TextView t = new TextView(getContext());
        t.setTextSize(17);
        t.setGravity(Gravity.CENTER_VERTICAL);
        t.setMinHeight(dp(56));
        t.setPadding(dp(16), dp(6), dp(16), dp(6));
        t.setCompoundDrawablePadding(dp(14));
        return t;
    }

    void set(List<AppRepo.App> list) {
        apps.clear();
        apps.addAll(list);
        filter();
    }

    private void filter() {
        String q = search.getText().toString().trim().toLowerCase(TR);
        shown.clear();
        // komutlar aramada en üstte, aramasız listede en altta
        if (!q.isEmpty()) for (String s : COMMANDS) if (s.toLowerCase(TR).contains(q)) shown.add(s);
        for (AppRepo.App a : apps) if (a.label.toLowerCase(TR).contains(q)) shown.add(a);
        if (q.isEmpty()) for (String s : COMMANDS) shown.add(s);
        adapter.notifyDataSetChanged();
    }

    void shown(boolean keyboard) {
        search.setText("");
        InputMethodManager im = (InputMethodManager) getContext().getSystemService(Context.INPUT_METHOD_SERVICE);
        if (keyboard) {
            search.requestFocus();
            im.showSoftInput(search, 0);
        }
    }

    void hidden() {
        ((InputMethodManager) getContext().getSystemService(Context.INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(getWindowToken(), 0);
    }
}
