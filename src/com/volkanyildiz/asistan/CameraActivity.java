package com.volkanyildiz.asistan;

import android.Manifest;
import android.app.Activity;
import android.content.ContentValues;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.hardware.Camera;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.Gravity;
import android.view.TextureView;
import android.view.View;
import android.widget.*;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.util.List;

/** Uygulama içi kamera. Fotoğraf yalnızca "Yapay zekâya sor" denirse gönderilir. */
@SuppressWarnings("deprecation")
public class CameraActivity extends Activity implements TextureView.SurfaceTextureListener {
    private Camera camera;
    private TextureView view;
    private ImageView still;
    private LinearLayout live, review;
    private Theme theme;
    private Bitmap photo;
    private int facing = Camera.CameraInfo.CAMERA_FACING_BACK;
    private boolean flash, taking, resumed;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        Nexus.init(this);
        theme = Theme.get(getSharedPreferences("ayarlar", MODE_PRIVATE).getInt("theme", 0));
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);
        view = new TextureView(this);
        view.setSurfaceTextureListener(this);
        root.addView(view);
        still = new ImageView(this);
        still.setScaleType(ImageView.ScaleType.FIT_CENTER);
        still.setVisibility(View.GONE);
        root.addView(still);
        root.addView(new Frame());

        live = bar();
        button(live, "Flaş", new View.OnClickListener() {
            public void onClick(View v) {
                flash = !flash;
                if (!applyFlash()) { flash = false; toast("Bu kamerada flaş yok."); }
                ((Button) v).setText(flash ? "Flaş açık" : "Flaş");
            }
        });
        button(live, "Çek", new View.OnClickListener() {
            public void onClick(View v) { take(); }
        });
        button(live, "Çevir", new View.OnClickListener() {
            public void onClick(View v) {
                if (taking || Camera.getNumberOfCameras() < 2) return;
                facing = 1 - facing;
                close();
                open();
            }
        });
        root.addView(live, bottom());

        review = bar();
        review.setVisibility(View.GONE);
        button(review, "Tekrar", new View.OnClickListener() {
            public void onClick(View v) { retake(); }
        });
        if (Build.VERSION.SDK_INT >= 29) button(review, "Kaydet", new View.OnClickListener() {
            public void onClick(View v) { save(); }
        });
        button(review, "Yapay zekâya sor", new View.OnClickListener() {
            public void onClick(View v) { send(false); }
        });
        button(review, "Türkçeye çevir", new View.OnClickListener() {
            public void onClick(View v) { send(true); }
        });
        button(review, "Metni çıkar", new View.OnClickListener() {
            public void onClick(View v) { ocr = true; send(false); }
        });
        android.widget.TextView note = new android.widget.TextView(this);
        note.setText("Sor, çevir ve metni çıkar: fotoğraf Google Gemini'ye gönderilir. Kaydet: yalnızca telefonda kalır.");
        note.setTextColor(0xFFFFFFFF);
        note.setBackgroundColor(0xAA000000);
        note.setTextSize(13);
        note.setPadding(24, 12, 24, 12);
        review.addView(note, 0, new LinearLayout.LayoutParams(-1, -2));
        root.addView(review, bottom());
        setContentView(root);

        if (checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED)
            requestPermissions(new String[]{Manifest.permission.CAMERA}, 5);
    }

    /** Köşe işaretleri ve hareketli tarama çizgisi. */
    private class Frame extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Frame() { super(CameraActivity.this); }
        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight(), m = w * .08f, l = w * .12f, top = h * .14f, bottom = h * .78f;
            p.setColor(theme.glow);
            p.setStrokeWidth(w * .008f);
            for (int i = 0; i < 4; i++) {
                float x = i % 2 == 0 ? m : w - m, y = i < 2 ? top : bottom;
                c.drawLine(x, y, x + (i % 2 == 0 ? l : -l), y, p);
                c.drawLine(x, y, x, y + (i < 2 ? l : -l), p);
            }
            if (photo != null) return;
            float k = (System.nanoTime() / 1000000 % 2600) / 2600f;
            float y = top + (bottom - top) * (k < .5f ? k * 2 : 2 - k * 2);
            p.setColor((theme.glow & 0x00FFFFFF) | 0x99000000);
            c.drawLine(m, y, w - m, y, p);
            postInvalidateDelayed(32);
        }
    }

    private LinearLayout bar() {
        LinearLayout b = new LinearLayout(this);
        b.setGravity(Gravity.CENTER);
        b.setPadding(16, 16, 16, 48);
        b.setBackgroundColor(0xB8060A22);
        // Alt gezinme çubuğunun altında kalmasın
        b.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            public android.view.WindowInsets onApplyWindowInsets(View v, android.view.WindowInsets i) {
                v.setPadding(16, 16, 16, 48 + i.getSystemWindowInsetBottom());
                return i;
            }
        });
        return b;
    }

    private FrameLayout.LayoutParams bottom() { return new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM); }

    private void button(LinearLayout bar, String text, View.OnClickListener l) {
        Button b = new Button(this);
        b.setText(text);
        b.setOnClickListener(l);
        b.setPadding(Nexus.dp(6), 0, Nexus.dp(6), 0);
        b.setTextSize(13.5f);
        b.setBackgroundResource(R.drawable.nx_button);
        bar.addView(b, Nexus.at(0, -1, 1, 3, 0, 3, 0));
    }

    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_LONG).show(); }

    private void open() {
        if (camera != null || !resumed || photo != null || !view.isAvailable()) return;
        if (checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) return;
        try {
            Camera.CameraInfo info = new Camera.CameraInfo();
            int id = 0;
            for (int i = 0; i < Camera.getNumberOfCameras(); i++) {
                Camera.getCameraInfo(i, info);
                if (info.facing == facing) { id = i; break; }
            }
            Camera.getCameraInfo(id, info);
            facing = info.facing;
            camera = Camera.open(id);
            camera.setDisplayOrientation(info.facing == Camera.CameraInfo.CAMERA_FACING_FRONT
                    ? (360 - info.orientation) % 360 : info.orientation);
            Camera.Parameters params = camera.getParameters();
            List<String> focus = params.getSupportedFocusModes();
            if (focus != null && focus.contains(Camera.Parameters.FOCUS_MODE_CONTINUOUS_PICTURE))
                params.setFocusMode(Camera.Parameters.FOCUS_MODE_CONTINUOUS_PICTURE);
            camera.setParameters(params);
            applyFlash();
            fit();
            camera.setPreviewTexture(view.getSurfaceTexture());
            camera.startPreview();
        } catch (Exception e) {
            close();
            toast("Kamera açılamadı.");
        }
    }

    /** Görüntüyü esnetmeden ekranı dolduracak biçimde kırpar. */
    private void fit() {
        Camera.Size size = camera.getParameters().getPreviewSize();
        float vw = view.getWidth(), vh = view.getHeight();
        if (vw <= 0 || vh <= 0 || size == null) return;
        float image = size.height / (float) size.width, screen = vw / vh;
        Matrix m = new Matrix();
        m.setScale(image > screen ? image / screen : 1, image > screen ? 1 : screen / image, vw / 2, vh / 2);
        view.setTransform(m);
    }

    private boolean applyFlash() {
        if (camera == null) return false;
        try {
            Camera.Parameters params = camera.getParameters();
            List<String> modes = params.getSupportedFlashModes();
            String mode = flash ? Camera.Parameters.FLASH_MODE_ON : Camera.Parameters.FLASH_MODE_OFF;
            if (modes == null || !modes.contains(mode)) return !flash;
            params.setFlashMode(mode);
            camera.setParameters(params);
            return true;
        } catch (RuntimeException e) { return false; }
    }

    private void take() {
        if (camera == null || taking) return;
        taking = true;
        try {
            camera.takePicture(null, null, new Camera.PictureCallback() {
                public void onPictureTaken(byte[] data, Camera c) { taken(data); }
            });
        } catch (RuntimeException e) {
            taking = false;
            toast("Fotoğraf çekilemedi.");
        }
    }

    private void taken(byte[] data) {
        taking = false;
        try {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            BitmapFactory.decodeByteArray(data, 0, data.length, o);
            o.inSampleSize = 1;
            while (Math.max(o.outWidth, o.outHeight) / o.inSampleSize > 2000) o.inSampleSize *= 2;
            o.inJustDecodeBounds = false;
            Bitmap raw = BitmapFactory.decodeByteArray(data, 0, data.length, o);
            Camera.CameraInfo info = new Camera.CameraInfo();
            for (int i = 0; i < Camera.getNumberOfCameras(); i++) {
                Camera.getCameraInfo(i, info);
                if (info.facing == facing) break;
            }
            Matrix m = new Matrix();
            m.setRotate(info.orientation);
            photo = Bitmap.createBitmap(raw, 0, 0, raw.getWidth(), raw.getHeight(), m, true);
        } catch (Throwable e) {
            toast("Fotoğraf işlenemedi.");
            retake();
            return;
        }
        close();
        still.setImageBitmap(photo);
        still.setVisibility(View.VISIBLE);
        still.setAlpha(0f);
        still.setScaleX(1.08f);
        still.setScaleY(1.08f);
        still.animate().alpha(1).scaleX(1).scaleY(1).setDuration(300);
        live.setVisibility(View.GONE);
        review.setVisibility(View.VISIBLE);
    }

    private void retake() {
        photo = null;
        still.setVisibility(View.GONE);
        review.setVisibility(View.GONE);
        live.setVisibility(View.VISIBLE);
        ((View) still.getParent()).invalidate();
        for (int i = 0; i < ((FrameLayout) still.getParent()).getChildCount(); i++)
            ((FrameLayout) still.getParent()).getChildAt(i).invalidate();
        close();
        open();
    }

    private void save() {
        if (photo == null) return;
        try {
            ContentValues v = new ContentValues();
            v.put(MediaStore.MediaColumns.DISPLAY_NAME, "yildiz_" + System.currentTimeMillis() + ".jpg");
            v.put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg");
            v.put("relative_path", "Pictures/YildizAsistan");
            Uri uri = getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v);
            OutputStream out = getContentResolver().openOutputStream(uri);
            try { photo.compress(Bitmap.CompressFormat.JPEG, 92, out); } finally { out.close(); }
            toast("Galeriye kaydedildi.");
        } catch (Exception e) { toast("Kaydedilemedi."); }
    }

    private boolean ocr;

    private void send(boolean translate) {
        if (photo == null) return;
        try {
            File file = new File(getCacheDir(), "foto.jpg");
            FileOutputStream out = new FileOutputStream(file);
            try { photo.compress(Bitmap.CompressFormat.JPEG, 90, out); } finally { out.close(); }
            setResult(RESULT_OK, new Intent().putExtra("path", file.getAbsolutePath()).putExtra("translate", translate).putExtra("ocr", ocr));
            finish();
        } catch (Exception e) { toast("Fotoğraf hazırlanamadı."); }
    }

    private void close() {
        if (camera != null) {
            camera.stopPreview();
            camera.release();
            camera = null;
        }
        taking = false;
    }

    @Override protected void onResume() {
        super.onResume();
        WakeService.hold("kamera", true);
        resumed = true;
        open();
    }

    @Override protected void onPause() {
        resumed = false;
        close();
        WakeService.hold("kamera", false);
        super.onPause();
    }

    @Override public void onRequestPermissionsResult(int code, String[] permissions, int[] results) {
        if (checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) open();
        else { toast("Kamera izni verilmedi."); finish(); }
    }

    public void onSurfaceTextureAvailable(SurfaceTexture s, int w, int h) { open(); }
    public void onSurfaceTextureSizeChanged(SurfaceTexture s, int w, int h) { if (camera != null) fit(); }
    public boolean onSurfaceTextureDestroyed(SurfaceTexture s) { close(); return true; }
    public void onSurfaceTextureUpdated(SurfaceTexture s) { }

    @Override protected void onPostCreate(android.os.Bundle saved) {
        super.onPostCreate(saved);
        FxTransitions.arrive(this, saved);
    }

    @Override public void finish() {
        super.finish();
        FxTransitions.back(this);
    }
}
