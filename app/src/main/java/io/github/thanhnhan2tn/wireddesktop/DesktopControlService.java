package io.github.thanhnhan2tn.wireddesktop;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.app.KeyguardManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.graphics.Path;
import android.hardware.display.DisplayManager;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.Display;
import android.view.ViewConfiguration;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import java.util.ArrayList;
import java.util.List;

public final class DesktopControlService extends AccessibilityService
        implements DisplayManager.DisplayListener {
    private static DesktopControlService connected;
    private static final List<Runnable> connectionListeners = new ArrayList<>();

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable autoLaunch = this::openRememberedMonitor;
    private final BroadcastReceiver onUnlock = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            scheduleAutoLaunch();
        }
    };
    private DisplayManager displays;
    private MonitorSettings settings;
    private DisplayCursor cursor;
    private WindowControlsOverlay windowControls;
    private int openedDisplayId = Display.INVALID_DISPLAY;
    private long previousScroll;

    static DesktopControlService current() {
        return connected;
    }

    static void addConnectionListener(Runnable listener) {
        connectionListeners.add(listener);
    }

    static void removeConnectionListener(Runnable listener) {
        connectionListeners.remove(listener);
    }

    private static void notifyConnectionChanged() {
        for (Runnable listener : new ArrayList<>(connectionListeners)) {
            listener.run();
        }
    }

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        if (connected == this) {
            return;
        }
        connected = this;
        displays = getSystemService(DisplayManager.class);
        settings = new MonitorSettings(this);
        displays.registerDisplayListener(this, handler);
        registerReceiver(onUnlock, new IntentFilter(Intent.ACTION_USER_PRESENT));
        notifyConnectionChanged();
        scheduleAutoLaunch();
    }

    @Override
    public void onDestroy() {
        if (connected == this) {
            connected = null;
            displays.unregisterDisplayListener(this);
            unregisterReceiver(onUnlock);
            notifyConnectionChanged();
        }
        handler.removeCallbacks(autoLaunch);
        endTouchpad();
        hideWindowControls();
        super.onDestroy();
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {}

    @Override
    public void onInterrupt() {
        endTouchpad();
    }

    @Override
    public void onDisplayAdded(int displayId) {
        scheduleAutoLaunch();
    }

    @Override
    public void onDisplayRemoved(int displayId) {
        if (openedDisplayId == displayId) {
            openedDisplayId = Display.INVALID_DISPLAY;
        }
        if (cursor != null && cursor.displayId() == displayId) {
            endTouchpad();
        }
        if (windowControls != null && windowControls.displayId() == displayId) {
            hideWindowControls();
        }
        scheduleAutoLaunch();
    }

    @Override
    public void onDisplayChanged(int displayId) {
        if (cursor != null && cursor.displayId() == displayId) {
            Display display = displays.getDisplay(displayId);
            if (SecondaryDisplays.isAvailable(display)) {
                cursor.resize(display);
            } else {
                endTouchpad();
            }
        }
        if (displayId != Display.DEFAULT_DISPLAY) {
            scheduleAutoLaunch();
        }
    }

    void noteWorkspaceOpened(int displayId) {
        openedDisplayId = displayId;
    }

    private void scheduleAutoLaunch() {
        handler.removeCallbacks(autoLaunch);
        handler.postDelayed(autoLaunch, 500);
    }

    private void openRememberedMonitor() {
        if (!settings.autoOpen() || settings.monitorName().isEmpty()
                || getSystemService(KeyguardManager.class).isKeyguardLocked()
                || !getPackageManager().hasSystemFeature(
                        PackageManager.FEATURE_ACTIVITIES_ON_SECONDARY_DISPLAYS)) {
            return;
        }
        Display match = null;
        for (Display display : displays.getDisplays(DisplayManager.DISPLAY_CATEGORY_PRESENTATION)) {
            if (SecondaryDisplays.isAvailable(display) && settings.matches(display)) {
                if (match != null) {
                    return;
                }
                match = display;
            }
        }
        if (match != null && match.getState() == Display.STATE_ON
                && match.getDisplayId() != openedDisplayId
                && SecondaryDisplays.openWorkspace(this, match.getDisplayId())) {
            noteWorkspaceOpened(match.getDisplayId());
        }
    }

    boolean beginTouchpad(int displayId) {
        // The Nintendo Android 11 graphics composer can crash while presenting a cursor.
        if (MonitorSettings.needsDockCompatibility()) {
            return false;
        }
        if (cursor != null && cursor.displayId() == displayId) {
            return true;
        }
        endTouchpad();
        Display display = displays.getDisplay(displayId);
        if (Build.VERSION.SDK_INT < 30 || !SecondaryDisplays.isAvailable(display)) {
            return false;
        }
        try {
            cursor = new DisplayCursor(this, display);
            return true;
        } catch (WindowManager.BadTokenException | WindowManager.InvalidDisplayException
                | IllegalStateException | SecurityException error) {
            return false;
        }
    }

    void showWindowControls(int displayId) {
        // Avoid accessibility overlays on Switch Android 10/11 due to graphics driver crashes.
        if (MonitorSettings.needsDockCompatibility()) {
            return;
        }
        if (windowControls != null && windowControls.displayId() == displayId) {
            return;
        }
        hideWindowControls();
        Display display = displays.getDisplay(displayId);
        if (!SecondaryDisplays.isAvailable(display)) {
            return;
        }
        try {
            windowControls = new WindowControlsOverlay(this, display,
                    () -> performGlobalAction(GLOBAL_ACTION_BACK),
                    () -> {
                        hideWindowControls();
                        SecondaryDisplays.openWorkspace(this, displayId);
                    },
                    () -> performGlobalAction(GLOBAL_ACTION_RECENTS),
                    () -> {
                        performGlobalAction(GLOBAL_ACTION_BACK);
                        hideWindowControls();
                        SecondaryDisplays.openWorkspace(this, displayId);
                    });
        } catch (WindowManager.BadTokenException | WindowManager.InvalidDisplayException
                | IllegalStateException | SecurityException ignored) {
            windowControls = null;
        }
    }

    void hideWindowControls() {
        if (windowControls != null) {
            windowControls.remove();
            windowControls = null;
        }
    }

    void endTouchpad() {
        if (cursor != null) {
            cursor.remove();
            cursor = null;
        }
    }

    void movePointer(float horizontalFraction, float verticalFraction) {
        if (cursor != null) {
            cursor.move(horizontalFraction * cursor.width(), verticalFraction * cursor.height());
        }
    }

    void click() {
        if (cursor != null) {
            sendSwipe(cursor.x(), cursor.y(), cursor.x(), cursor.y(), 55);
        }
    }

    void contextPress() {
        if (cursor != null) {
            sendSwipe(cursor.x(), cursor.y(), cursor.x(), cursor.y(),
                    ViewConfiguration.getLongPressTimeout() + 120L);
        }
    }

    boolean scroll(float horizontalFraction, float verticalFraction) {
        if (cursor == null) {
            return false;
        }
        long now = SystemClock.uptimeMillis();
        if (now - previousScroll < 110) {
            return false;
        }
        float dx = horizontalFraction * cursor.width() * 2.7f;
        float dy = verticalFraction * cursor.height() * 2.7f;
        float startX = cursor.clampX(cursor.x() - dx * 0.5f);
        float startY = cursor.clampY(cursor.y() - dy * 0.5f);
        boolean sent = sendSwipe(startX, startY, cursor.clampX(startX + dx),
                cursor.clampY(startY + dy), 95);
        if (sent) {
            previousScroll = now;
        }
        return sent;
    }

    private boolean sendSwipe(float startX, float startY, float endX, float endY, long duration) {
        if (Build.VERSION.SDK_INT < 30 || cursor == null
                || !SecondaryDisplays.isAvailable(displays.getDisplay(cursor.displayId()))) {
            return false;
        }
        Path path = new Path();
        path.moveTo(startX, startY);
        if (startX != endX || startY != endY) {
            path.lineTo(endX, endY);
        }
        GestureDescription gesture = new GestureDescription.Builder()
                .setDisplayId(cursor.displayId())
                .addStroke(new GestureDescription.StrokeDescription(path, 0, duration))
                .build();
        return dispatchGesture(gesture, null, handler);
    }
}
