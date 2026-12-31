package io.github.thanhnhan2tn.wireddesktop;

import android.accessibilityservice.AccessibilityService;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Point;
import android.os.Build;
import android.view.Display;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;

final class DisplayCursor {
    private final WindowManager windows;
    private final WindowManager.LayoutParams layout;
    private final View view;
    private final Runnable applyMove = this::applyMove;
    private final Point size = new Point();
    private final int displayId;
    private float x;
    private float y;
    private boolean moveQueued;

    @SuppressWarnings("deprecation")
    DisplayCursor(AccessibilityService service, Display display) {
        displayId = display.getDisplayId();
        int type = WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY;
        // Android 11 associates the accessibility window token through createDisplayContext.
        Context context = Build.VERSION.SDK_INT >= 31
                ? service.createWindowContext(display, type, null)
                : service.createDisplayContext(display);
        windows = context.getSystemService(WindowManager.class);
        int pointerSize = Screen.dp(context, 24);
        layout = new WindowManager.LayoutParams(pointerSize, pointerSize, type,
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                        | WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                        | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT);
        layout.gravity = Gravity.TOP | Gravity.LEFT;
        layout.setFitInsetsTypes(0);
        layout.setTitle("Wired Desktop pointer");
        view = new PointerView(context);
        display.getRealSize(size);
        x = size.x * 0.5f;
        y = size.y * 0.5f;
        updatePosition();
        windows.addView(view, layout);
    }

    @SuppressWarnings("deprecation")
    void resize(Display display) {
        display.getRealSize(size);
        move(0, 0);
    }

    void move(float dx, float dy) {
        x = clampX(x + dx);
        y = clampY(y + dy);
        int inset = layout.width / 9;
        if (!moveQueued && (layout.x != Math.round(x) - inset || layout.y != Math.round(y) - inset)) {
            moveQueued = true;
            view.postOnAnimation(applyMove);
        }
    }

    private void applyMove() {
        moveQueued = false;
        int oldX = layout.x;
        int oldY = layout.y;
        updatePosition();
        if (view.isAttachedToWindow() && (oldX != layout.x || oldY != layout.y)) {
            windows.updateViewLayout(view, layout);
        }
    }

    private void updatePosition() {
        int inset = layout.width / 9;
        layout.x = Math.round(x) - inset;
        layout.y = Math.round(y) - inset;
    }

    float clampX(float value) { return Math.max(0, Math.min(value, size.x - 1)); }
    float clampY(float value) { return Math.max(0, Math.min(value, size.y - 1)); }
    float x() { return x; }
    float y() { return y; }
    int width() { return size.x; }
    int height() { return size.y; }
    int displayId() { return displayId; }

    void remove() {
        view.removeCallbacks(applyMove);
        moveQueued = false;
        if (view.isAttachedToWindow()) {
            windows.removeViewImmediate(view);
        }
    }

    private static final class PointerView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path arrow = new Path();

        PointerView(Context context) {
            super(context);
        }

        @Override
        protected void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
            float unit = width / 24f;
            arrow.rewind();
            arrow.moveTo(2.5f * unit, 2.5f * unit);
            arrow.lineTo(18 * unit, 13 * unit);
            arrow.lineTo(11.5f * unit, 14 * unit);
            arrow.lineTo(14.8f * unit, 20 * unit);
            arrow.lineTo(11 * unit, 22 * unit);
            arrow.lineTo(7.7f * unit, 15.8f * unit);
            arrow.lineTo(3 * unit, 20 * unit);
            arrow.close();
            paint.setStrokeWidth(2.5f * unit);
            paint.setStrokeJoin(Paint.Join.ROUND);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            paint.setStyle(Paint.Style.STROKE);
            paint.setColor(Color.BLACK);
            canvas.drawPath(arrow, paint);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(Color.WHITE);
            canvas.drawPath(arrow, paint);
        }
    }
}
