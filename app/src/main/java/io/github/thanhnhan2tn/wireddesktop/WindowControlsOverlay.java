package io.github.thanhnhan2tn.wireddesktop;

import android.accessibilityservice.AccessibilityService;
import android.content.Context;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.drawable.StateListDrawable;
import android.os.Build;
import android.view.Display;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.ImageButton;
import android.widget.LinearLayout;

/**
 * Compact floating pill on the external monitor giving Back, Minimize (return to WireDex),
 * Multitasking (Recents), and Close controls using Accessibility global actions.
 */
final class WindowControlsOverlay {
    private final WindowManager windows;
    private final LinearLayout bar;
    private final int displayId;

    @SuppressWarnings("deprecation")
    WindowControlsOverlay(AccessibilityService service, Display display,
            Runnable onBack, Runnable onMinimize, Runnable onRecents, Runnable onClose) {
        displayId = display.getDisplayId();
        int type = WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY;
        Context context = Build.VERSION.SDK_INT >= 31
                ? service.createWindowContext(display, type, null)
                : service.createDisplayContext(display);
        windows = context.getSystemService(WindowManager.class);

        bar = new LinearLayout(context);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        int padH = Screen.dp(context, 6);
        int padV = Screen.dp(context, 4);
        bar.setPadding(padH, padV, padH, padV);
        bar.setBackground(Screen.surface(context, 0xd8142326, 0x70d4cab0, 22));

        bar.addView(controlButton(context, R.drawable.ic_back, R.string.window_back, onBack));
        bar.addView(controlButton(context, R.drawable.ic_minimize, R.string.window_minimize, onMinimize));
        bar.addView(controlButton(context, R.drawable.ic_recents, R.string.window_recents, onRecents));
        bar.addView(controlButton(context, R.drawable.ic_close, R.string.window_close, onClose));

        WindowManager.LayoutParams layout = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT);
        layout.gravity = Gravity.TOP | Gravity.END;
        layout.x = Screen.dp(context, 14);
        layout.y = Screen.dp(context, 14);
        layout.setTitle("WireDex window controls");
        windows.addView(bar, layout);
    }

    private ImageButton controlButton(Context context, int iconRes, int descRes, Runnable action) {
        ImageButton button = new ImageButton(context);
        button.setImageResource(iconRes);
        button.setContentDescription(context.getString(descRes));
        button.setColorFilter(0xfff8f0e3);
        int size = Screen.dp(context, 34);
        int inset = Screen.dp(context, 7);
        button.setPadding(inset, inset, inset, inset);
        StateListDrawable bg = new StateListDrawable();
        bg.addState(new int[]{android.R.attr.state_pressed},
                Screen.surface(context, 0x60f2cb8d, 0xfff2cb8d, 17));
        bg.addState(new int[]{android.R.attr.state_focused},
                Screen.surface(context, 0x35f2cb8d, Color.WHITE, 17));
        bg.addState(new int[]{}, Screen.surface(context, Color.TRANSPARENT, 0, 17));
        button.setBackground(bg);
        button.setOnClickListener(view -> action.run());
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(size, size);
        int margin = Screen.dp(context, 2);
        params.setMargins(margin, 0, margin, 0);
        button.setLayoutParams(params);
        return button;
    }

    int displayId() {
        return displayId;
    }

    void remove() {
        if (bar.isAttachedToWindow()) {
            windows.removeViewImmediate(bar);
        }
    }
}
