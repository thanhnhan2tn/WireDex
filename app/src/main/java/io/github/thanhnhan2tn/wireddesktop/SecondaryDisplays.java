package io.github.thanhnhan2tn.wireddesktop;

import android.app.Activity;
import android.app.ActivityManager;
import android.app.ActivityOptions;
import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.hardware.display.DisplayManager;
import android.os.Build;
import android.os.Bundle;
import android.view.Display;

final class SecondaryDisplays {
    // AOSP ActivityOptions encodes windowing mode hints with this bundle key.
    private static final String LAUNCH_WINDOWING_MODE = "android.activity.windowingMode";
    private static final int FULLSCREEN = 1;
    private static final int FREEFORM = 5;

    private SecondaryDisplays() {}

    static boolean isAvailable(Display display) {
        return display != null && display.isValid()
                && display.getDisplayId() != Display.DEFAULT_DISPLAY
                && (display.getFlags() & Display.FLAG_PRESENTATION) != 0
                && (display.getFlags() & Display.FLAG_PRIVATE) == 0;
    }

    @SuppressWarnings("deprecation")
    static int activityDisplayId(Activity activity) {
        Display display = Build.VERSION.SDK_INT >= 30
                ? activity.getDisplay() : activity.getWindowManager().getDefaultDisplay();
        return display == null ? Display.INVALID_DISPLAY : display.getDisplayId();
    }

    static boolean openWorkspace(Context caller, int displayId) {
        Intent intent = new Intent(caller, WorkspaceActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                .putExtra(WorkspaceActivity.EXTRA_DISPLAY_ID, displayId);
        return startWithMode(caller, displayId, intent, FULLSCREEN);
    }

    static boolean openApp(Activity workspace, int displayId, ComponentName component,
            boolean reduceMotion, boolean preferFreeform) {
        if (activityDisplayId(workspace) != displayId || displayId == Display.DEFAULT_DISPLAY) {
            return false;
        }
        Intent intent = new Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_LAUNCHER)
                .setComponent(component)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        if (Build.VERSION.SDK_INT <= 30) {
            // Legacy desktop mode can otherwise bring forward a matching task on display 0.
            intent.addFlags(Intent.FLAG_ACTIVITY_MULTIPLE_TASK);
        }
        if (reduceMotion) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION);
        }
        int mode = preferFreeform && !MonitorSettings.needsDockCompatibility()
                ? FREEFORM : FULLSCREEN;
        return startWithMode(workspace, displayId, intent, mode);
    }

    static boolean startFullscreen(Context caller, int displayId, Intent intent) {
        return startWithMode(caller, displayId, intent, FULLSCREEN);
    }

    private static boolean startWithMode(Context caller, int displayId, Intent intent,
            int windowingMode) {
        DisplayManager displays = caller.getSystemService(DisplayManager.class);
        if (!isAvailable(displays.getDisplay(displayId))) {
            return false;
        }

        try {
            ActivityManager activities = caller.getSystemService(ActivityManager.class);
            if (!activities.isActivityStartAllowedOnDisplay(caller, displayId, intent)) {
                return false;
            }
            Bundle options = ActivityOptions.makeBasic().setLaunchDisplayId(displayId).toBundle();
            options.putInt(LAUNCH_WINDOWING_MODE, windowingMode);
            caller.startActivity(intent, options);
            return true;
        } catch (ActivityNotFoundException | IllegalArgumentException | SecurityException error) {
            return false;
        }
    }
}
