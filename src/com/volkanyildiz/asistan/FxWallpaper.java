package com.volkanyildiz.asistan;

import android.content.Context;
import android.graphics.*;
import android.media.ExifInterface;
import android.net.Uri;
import java.io.*;

/** Kullanıcının seçtiği arka plan resmi: küçültülüp uygulama klasörüne kaydedilir, efektler üstünde çalışır. */
final class FxWallpaper {
    private final Paint p = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final RectF box = new RectF();
    private final Bitmap picture;

    FxWallpaper(Context c) {
        picture = FxSkin.image ? BitmapFactory.decodeFile(file(c).getPath()) : null;
    }

    static File file(Context c) { return new File(c.getFilesDir(), "arka.jpg"); }

    /** Ekranı dolduracak şekilde kırpar ve yazılar okunsun diye karartır. */
    boolean draw(Canvas c, float w, float h) {
        if (picture == null) return false;
        float scale = Math.max(w / picture.getWidth(), h / picture.getHeight());
        float pw = picture.getWidth() * scale, ph = picture.getHeight() * scale;
        box.set((w - pw) / 2, (h - ph) / 2, (w + pw) / 2, (h + ph) / 2);
        c.drawBitmap(picture, null, box, p);
        c.drawColor(0x8C000000);
        return true;
    }

    /** Arka plan iş parçacığında çağrılır. */
    static void save(Context c, Uri source) throws IOException {
        File temp = new File(c.getCacheDir(), "secilen");
        try (InputStream in = c.getContentResolver().openInputStream(source); OutputStream out = new FileOutputStream(temp)) {
            if (in == null) throw new IOException("Resim açılamadı");
            byte[] buffer = new byte[65536];
            long total = 0;
            for (int n; (n = in.read(buffer)) > 0; ) {
                if ((total += n) > 40L << 20) throw new IOException("Resim çok büyük");
                out.write(buffer, 0, n);
            }
        }
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(temp.getPath(), o);
        if (o.outWidth <= 0) throw new IOException("Bu dosya resim değil");
        o.inSampleSize = 1;
        while (Math.max(o.outWidth, o.outHeight) / o.inSampleSize > 2000) o.inSampleSize *= 2;
        o.inJustDecodeBounds = false;
        Bitmap b = BitmapFactory.decodeFile(temp.getPath(), o);
        if (b == null) throw new IOException("Resim okunamadı");
        int turn = new ExifInterface(temp.getPath()).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1);
        int degrees = turn == 6 ? 90 : turn == 3 ? 180 : turn == 8 ? 270 : 0;
        if (degrees != 0) {
            Matrix m = new Matrix();
            m.postRotate(degrees);
            b = Bitmap.createBitmap(b, 0, 0, b.getWidth(), b.getHeight(), m, true);
        }
        try (OutputStream out = new FileOutputStream(file(c))) { b.compress(Bitmap.CompressFormat.JPEG, 88, out); }
        temp.delete();
    }
}
