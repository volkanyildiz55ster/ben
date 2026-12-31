package com.volkanyildiz.asistan;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;
import android.os.BatteryManager;
import android.view.View;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Ana ekranın tamamını kaplayan NEBULA X katmanı; yerleşimi üstündeki görünümlerden öğrenir. */
public class NebulaView extends View {
    public static final int IDLE = NebulaArt.IDLE, LISTENING = NebulaArt.LISTENING, THINKING = NebulaArt.THINKING,
            SPEAKING = NebulaArt.SPEAKING, LOCATING = NebulaArt.LOCATING;
    public boolean animated = true;
    /** Mikrofon ses seviyesi 0..1; -1 ise yapay dalga. */
    public float level = -1;
    private final NebulaArt art = new NebulaArt();
    private final SharedPreferences prefs;
    private final SimpleDateFormat time = new SimpleDateFormat("HH:mm", new Locale("tr", "TR"));
    private final float density;
    private View header, stage, row;
    private long last, checked;
    private float tiltX, tiltY, dragX, dragY, speed = 1;
    private boolean held;

    public NebulaView(Context c) {
        super(c);
        prefs = c.getSharedPreferences("ayarlar", Context.MODE_PRIVATE);
        density = c.getResources().getDisplayMetrics().density;
    }

    /** Başlık, çekirdek sahnesi ve komut satırının yerini veren görünümler. */
    void anchor(View header, View stage, View row) {
        this.header = header;
        this.stage = stage;
        this.row = row;
    }

    public void setState(int s) { art.state = s; invalidate(); }

    void persona(String name, int rgb, String founder) {
        art.persona = name;
        art.founder = founder;
        art.setAccent(rgb);
        invalidate();
    }

    void tilt(float x, float y) {
        tiltX = x;
        tiltY = y;
    }

    /** Parmakla sürükleme çekirdeği döndürür; bırakınca yavaşça geri döner. */
    void drag(float dx, float dy, boolean down) {
        held = down;
        dragX += dx;
        dragY = Math.max(-1f, Math.min(1f, dragY + dy));
        invalidate();
    }

    void burst(float x, float y) {
        art.burstX = x;
        art.burstY = y;
        art.burstAt = art.t;
        invalidate();
    }

    @Override protected void onSizeChanged(int w, int h, int oldW, int oldH) { art.resize(w, h, density); }

    /** Saat, pil ve ağ bilgisi saniyede bir değil, iki saniyede bir okunur. */
    private void readDevice() {
        art.clock = time.format(new Date());
        art.hasKey = !prefs.getString("key", "").isEmpty();
        BatteryManager bm = (BatteryManager) getContext().getSystemService(Context.BATTERY_SERVICE);
        art.battery = Math.max(0, Math.min(100, bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)));
        String link = "ÇEVRİMDIŞI";
        try {
            ConnectivityManager cm = (ConnectivityManager) getContext().getSystemService(Context.CONNECTIVITY_SERVICE);
            NetworkCapabilities n = cm.getNetworkCapabilities(cm.getActiveNetwork());
            if (n != null && n.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET))
                link = n.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ? "Wi-Fi BAĞLI"
                        : n.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ? "MOBİL VERİ" : "ÇEVRİMİÇİ";
        } catch (RuntimeException e) { /* ağ bilgisi okunamazsa çevrimdışı gösterilir */ }
        art.link = link;
        art.online = !link.equals("ÇEVRİMDIŞI");
    }

    @Override protected void onDraw(Canvas c) {
        if (getWidth() <= 0 || getHeight() <= 0) return;
        long now = System.nanoTime();
        float dt = last == 0 ? 0 : Math.min(.1f, (now - last) / 1e9f);
        last = now;
        if (now - checked > 2000000000L) {
            checked = now;
            readDevice();
        }
        int state = art.state;
        float voice = state == LISTENING ? (level >= 0 ? level : .4f) : state == SPEAKING
                ? .35f + .5f * (float) Math.abs(Math.sin(art.t * 8) * Math.cos(art.t * 3.1f)) : 0;
        // Durum geçişleri yumuşak: komut işlenirken parçacıklar hızlanır, yanıtta çekirdek parlar
        float ease = Math.min(1, dt * 6);
        art.loud += (Math.min(1, voice) - art.loud) * Math.min(1, dt * 12);
        art.energy += ((state == SPEAKING ? 1 : state == IDLE ? .2f : .6f) - art.energy) * ease;
        speed += ((state == THINKING ? 4.5f : state == LOCATING ? 2.5f : state == IDLE ? 1 : 1.8f) - speed) * ease;
        if (animated) {
            art.t = (art.t + dt) % 3600;
            art.phase = (art.phase + dt * speed) % 3600;
        }
        if (!held) {
            float back = (float) Math.exp(-dt * .9);
            dragX *= back;
            dragY *= back;
        }
        art.yaw = dragX + tiltX * .45f;
        art.pitch = -dragY + tiltY * .3f;
        art.lean = tiltX;

        art.space(c);
        if (header != null) art.header(c, header.getTop(), 48 * density);
        if (stage != null) art.stage(c, stage.getTop(), stage.getBottom());
        if (row != null && row.getVisibility() == VISIBLE && row.getHeight() > 0)
            art.commandFrame(c, row.getLeft() + 10 * density, row.getTop() + 3 * density,
                    row.getRight() - 10 * density, row.getBottom() - 3 * density);
        // Bekleme saniyede 30, etkin durumlar ve dokunuşlar ekran hızında çizilir
        if (animated) {
            if (state != IDLE || held || art.t - art.burstAt < .7f) postInvalidateOnAnimation();
            else postInvalidateDelayed(33);
        }
    }
}
