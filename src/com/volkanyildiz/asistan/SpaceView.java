package com.volkanyildiz.asistan;

import android.content.Context;
import android.graphics.*;
import android.view.View;

/** Derin uzay arka planı: renk geçişi, nebula, yıldız katmanları ve kayan yıldızlar. */
final class SpaceView extends View {
    private final FxNebula nebula = new FxNebula();
    private final FxStars stars = new FxStars();
    private final FxShootingStars shooting = new FxShootingStars();
    private final FxRainCity city = new FxRainCity();
    private final FxWeather weather = new FxWeather();
    private final FxAurora aurora = new FxAurora();
    private final FxMatrix matrix = new FxMatrix();
    private final FxWallpaper wallpaper;
    private final Paint paint = new Paint(), overlay = new Paint();
    private final float density;

    SpaceView(Context c) {
        super(c);
        density = c.getResources().getDisplayMetrics().density;
        wallpaper = new FxWallpaper(c);
    }

    @Override protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        paint.setShader(new LinearGradient(0, 0, 0, h, FxSkin.background,
                new float[]{0, .34f, .66f, 1}, Shader.TileMode.CLAMP));
        if (FxSkin.skin == FxSkin.CYBER) city.size(w, h);
    }

    @Override protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight(), t = FxState.t;
        boolean picture = wallpaper.draw(c, w, h);
        if (!picture) c.drawRect(0, 0, w, h, paint);
        int skin = FxSkin.skin;
        if (!picture && Fx.on(Fx.NEBULA) && (skin == FxSkin.SPACE || skin == FxSkin.CYBER || skin == FxSkin.ARMOR)) nebula.draw(c, w, h, t);
        // Günün saati: sabah açık mavi, akşam ve gece koyu mor
        if (!picture && skin == FxSkin.SPACE && Fx.on(Fx.DAYTIME)) c.drawColor(FxState.day ? 0x162F8CFF : 0x1E3A0A6E);
        aurora.draw(c, w, h, t);
        if (Fx.on(Fx.STARS)) {
            stars.draw(c, w, h, t, FxState.tiltX, FxState.tiltY, density);
            if (FxLevel.level > 0 && skin != FxSkin.MINIMAL) shooting.draw(c, w, h, t);
        }
        if (skin == FxSkin.CYBER && !picture) city.draw(c, w, h, t, density);
        if (Fx.on(Fx.WEATHER)) weather.draw(c, w, h, t, density);
        matrix.draw(c, w, h, t, density);
        if (skin == FxSkin.RETRO) FxRetro.scanlines(c, overlay, w, h, density);
        if (Access.contrast) c.drawColor(0xA0000000);
    }
}
