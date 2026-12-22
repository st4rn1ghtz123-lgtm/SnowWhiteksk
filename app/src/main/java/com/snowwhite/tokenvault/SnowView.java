package com.snowwhite.tokenvault;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

import java.util.Random;

public class SnowView extends View {

    private static class Flake {
        float x, y, r, speed, drift, phase;
    }

    private final Flake[] flakes = new Flake[60];
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Random rnd = new Random();
    private long lastTick = 0;

    public SnowView(Context context) {
        super(context);
        init();
    }

    public SnowView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        paint.setColor(Color.argb(190, 255, 255, 255));
        paint.setStyle(Paint.Style.FILL);
        for (int i = 0; i < flakes.length; i++) {
            Flake f = new Flake();
            f.r = 2f + rnd.nextFloat() * 5f;
            f.speed = 20f + rnd.nextFloat() * 55f;
            f.drift = 8f + rnd.nextFloat() * 24f;
            f.phase = rnd.nextFloat() * 6.28f;
            f.x = rnd.nextFloat() * 1080f;
            f.y = rnd.nextFloat() * 1920f;
            flakes[i] = f;
        }
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        if (w > 0 && h > 0) {
            for (Flake f : flakes) {
                f.x = rnd.nextFloat() * w;
                f.y = rnd.nextFloat() * h;
            }
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        long now = System.currentTimeMillis();
        float dt = lastTick == 0 ? 0.016f : Math.min(0.05f, (now - lastTick) / 1000f);
        lastTick = now;

        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;

        for (Flake f : flakes) {
            f.y += f.speed * dt;
            f.x += (float) Math.sin(f.phase + now * 0.001f) * f.drift * dt;
            if (f.y > h + 10) {
                f.y = -10;
                f.x = rnd.nextFloat() * w;
            }
            if (f.x < -10) f.x = w + 10;
            if (f.x > w + 10) f.x = -10;
            paint.setAlpha((int) (110 + f.r * 18));
            canvas.drawCircle(f.x, f.y, f.r, paint);
        }

        postInvalidateOnAnimation();
    }
}
