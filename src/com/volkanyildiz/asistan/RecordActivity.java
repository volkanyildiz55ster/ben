package com.volkanyildiz.asistan;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.media.MediaRecorder;
import android.os.Bundle;
import android.os.Handler;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.*;
import java.io.File;

/** En fazla 10 dakikalık ses kaydı alır; kullanıcı isterse özetlenmek üzere ana ekrana döner. */
public class RecordActivity extends Activity {
    private static final int LIMIT = 600000;
    private MediaRecorder recorder;
    private boolean recorded;
    private File file;
    private long started;
    private TextView clock;
    private Button toggle, send;
    private final Handler handler = new Handler();
    private final Runnable tick = new Runnable() {
        public void run() {
            if (recorder == null) return;
            long s = (SystemClock.elapsedRealtime() - started) / 1000;
            clock.setText(String.format(java.util.Locale.US, "● %02d:%02d", s / 60, s % 60));
            if (s * 1000 >= LIMIT) stop(); else handler.postDelayed(this, 500);
        }
    };

    @Override protected void onCreate(Bundle state) {
        Theme theme = Theme.get(getSharedPreferences("ayarlar", MODE_PRIVATE).getInt("theme", 0));
        setTheme(Nexus.style(theme));
        super.onCreate(state);
        file = new File(getCacheDir(), "kayit.aac");
        file.delete();
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.addView(Nexus.header(this, "Kayıt özeti"));
        root.setPadding(Nexus.dp(14), Nexus.dp(10), Nexus.dp(14), Nexus.dp(20));
        root.addView(new View(this), new LinearLayout.LayoutParams(1, 0, 1));
        TextView info = new TextView(this);
        info.setText("Kayda başlamadan önce konuşanlardan izin alın.\n\"Özetle\" derseniz ses, Google Gemini'ye gönderilir.\nEn fazla 10 dakika.");
        info.setTextColor(theme.text);
        info.setGravity(Gravity.CENTER);
        info.setTextSize(15);
        info.setLineSpacing(0, 1.25f);
        info.setBackground(Nexus.card(theme, 20));
        info.setPadding(Nexus.dp(18), Nexus.dp(16), Nexus.dp(18), Nexus.dp(16));
        root.addView(info, new LinearLayout.LayoutParams(-1, -2));
        clock = new TextView(this);
        clock.setText("00:00");
        clock.setTextSize(64);
        clock.setTypeface(Nexus.font(this, 1));
        clock.setPadding(0, Nexus.dp(34), 0, Nexus.dp(34));
        clock.setTextColor(theme.glow);
        clock.setGravity(Gravity.CENTER);
        root.addView(clock);
        toggle = new Button(this);
        toggle.setText("Kaydı başlat");
        toggle.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { if (recorder == null) start(); else stop(); }
        });
        root.addView(toggle, new LinearLayout.LayoutParams(-1, -2));
        send = new Button(this);
        send.setText("Özetle");
        send.setEnabled(false);
        send.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                setResult(RESULT_OK, new Intent().putExtra("path", file.getAbsolutePath()));
                finish();
            }
        });
        root.addView(send, Nexus.at(-1, -2, 0, 0, 10, 0, 0));
        root.addView(new View(this), new LinearLayout.LayoutParams(1, 0, 1));
        setContentView(root);
        Insets.apply(this, theme);
    }

    private void start() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, 1);
            return;
        }
        try {
            recorder = new MediaRecorder();
            recorder.setAudioSource(MediaRecorder.AudioSource.MIC);
            recorder.setOutputFormat(MediaRecorder.OutputFormat.AAC_ADTS);
            recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
            recorder.setAudioSamplingRate(16000);
            recorder.setAudioEncodingBitRate(32000);
            recorder.setOutputFile(file.getAbsolutePath());
            recorder.prepare();
            recorder.start();
        } catch (Exception e) {
            release();
            Toast.makeText(this, "Kayıt başlatılamadı.", Toast.LENGTH_LONG).show();
            return;
        }
        started = SystemClock.elapsedRealtime();
        recorded = false;
        send.setEnabled(false);
        toggle.setText("Durdur");
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        handler.post(tick);
    }

    private void stop() {
        if (recorder == null) return;
        try { recorder.stop(); recorded = true; }
        catch (RuntimeException e) { file.delete(); }
        release();
        handler.removeCallbacks(tick);
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        toggle.setText("Yeniden kaydet");
        send.setEnabled(recorded && file.length() > 0);
    }

    private void release() {
        if (recorder != null) recorder.release();
        recorder = null;
    }

    @Override public void onRequestPermissionsResult(int code, String[] permissions, int[] results) {
        if (results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED) start();
        else Toast.makeText(this, "Mikrofon izni verilmedi.", Toast.LENGTH_LONG).show();
    }

    @Override protected void onResume() {
        super.onResume();
        WakeService.hold("kayit", true);
    }

    @Override protected void onPause() {
        stop();
        WakeService.hold("kayit", false);
        super.onPause();
    }

    @Override protected void onPostCreate(android.os.Bundle saved) {
        super.onPostCreate(saved);
        FxTransitions.arrive(this, saved);
    }

    @Override public void finish() {
        super.finish();
        FxTransitions.back(this);
    }
}
