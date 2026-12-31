package io.github.thanhnhan2tn.wireddesktop;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import java.util.Calendar;

/** Lightweight analog clock that redraws once per minute. */
final class AnalogClockView extends View {
    private final Paint dialPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tickPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint hourPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint minutePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint centerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable tick = this::updateClock;
    private boolean lightMode;

    AnalogClockView(Context context) {
        super(context);
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setColor(0x88f2cb8d);
        tickPaint.setStrokeCap(Paint.Cap.ROUND);
        tickPaint.setColor(0xccd4d6cb);
        hourPaint.setStrokeCap(Paint.Cap.ROUND);
        hourPaint.setColor(0xfff8f0e3);
        minutePaint.setStrokeCap(Paint.Cap.ROUND);
        minutePaint.setColor(0xfff2cb8d);
        centerPaint.setColor(0xfff2cb8d);
    }

    void setLightMode(boolean enabled) {
        if (lightMode != enabled) {
            lightMode = enabled;
            updateDialShader(getWidth(), getHeight());
            invalidate();
        }
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        updateClock();
    }

    @Override
    protected void onDetachedFromWindow() {
        handler.removeCallbacks(tick);
        super.onDetachedFromWindow();
    }

    @Override
    protected void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
        updateDialShader(width, height);
    }

    private void updateDialShader(int width, int height) {
        float cx = width * 0.5f;
        float cy = height * 0.5f;
        float radius = Math.min(cx, cy);
        if (radius <= 0) {
            return;
        }
        if (lightMode) {
            dialPaint.setShader(null);
            dialPaint.setColor(0xff172627);
        } else {
            dialPaint.setShader(new RadialGradient(cx, cy, radius,
                    new int[]{0xe01c3133, 0xe60e181b},
                    new float[]{0f, 1f}, Shader.TileMode.CLAMP));
        }
    }

    private void updateClock() {
        invalidate();
        handler.removeCallbacks(tick);
        if (getVisibility() == VISIBLE) {
            long now = System.currentTimeMillis();
            long delay = 60_000L - (now % 60_000L) + 15L;
            handler.postDelayed(tick, delay);
        }
    }

    @Override
    public void setVisibility(int visibility) {
        super.setVisibility(visibility);
        handler.removeCallbacks(tick);
        if (visibility == VISIBLE && isAttachedToWindow()) {
            updateClock();
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float cx = getWidth() * 0.5f;
        float cy = getHeight() * 0.5f;
        float radius = Math.min(cx, cy) - 2f;
        if (radius <= 0) {
            return;
        }

        canvas.drawCircle(cx, cy, radius, dialPaint);
        borderPaint.setStrokeWidth(Math.max(1.5f, radius * 0.025f));
        canvas.drawCircle(cx, cy, radius - borderPaint.getStrokeWidth() * 0.5f, borderPaint);

        for (int i = 0; i < 12; i++) {
            double angle = Math.toRadians(i * 30 - 90);
            boolean major = (i % 3 == 0);
            float inner = radius * (major ? 0.74f : 0.84f);
            float outer = radius * 0.91f;
            tickPaint.setStrokeWidth(Math.max(1.5f, radius * (major ? 0.04f : 0.02f)));
            tickPaint.setColor(major ? 0xfff8f0e3 : 0x88d4d6cb);
            canvas.drawLine(
                    cx + (float) Math.cos(angle) * inner,
                    cy + (float) Math.sin(angle) * inner,
                    cx + (float) Math.cos(angle) * outer,
                    cy + (float) Math.sin(angle) * outer,
                    tickPaint);
        }

        Calendar cal = Calendar.getInstance();
        int hour = cal.get(Calendar.HOUR);
        int minute = cal.get(Calendar.MINUTE);

        double hourAngle = Math.toRadians((hour + minute / 60f) * 30f - 90f);
        double minuteAngle = Math.toRadians(minute * 6f - 90f);

        hourPaint.setStrokeWidth(Math.max(2f, radius * 0.065f));
        canvas.drawLine(cx, cy,
                cx + (float) Math.cos(hourAngle) * radius * 0.48f,
                cy + (float) Math.sin(hourAngle) * radius * 0.48f,
                hourPaint);

        minutePaint.setStrokeWidth(Math.max(1.5f, radius * 0.042f));
        canvas.drawLine(cx, cy,
                cx + (float) Math.cos(minuteAngle) * radius * 0.70f,
                cy + (float) Math.sin(minuteAngle) * radius * 0.70f,
                minutePaint);

        canvas.drawCircle(cx, cy, Math.max(3f, radius * 0.06f), centerPaint);
    }
}
