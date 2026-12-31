package io.github.thanhnhan2tn.wireddesktop;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ActivityInfo;
import android.content.pm.ResolveInfo;
import android.hardware.display.DeviceProductInfo;
import android.os.Build;
import android.view.Display;
import java.util.Locale;

final class MonitorSettings {
    static final String LIGHT_MODE = "light_mode";
    static final String ANALOG_CLOCK = "analog_clock";
    static final String PREFER_FREEFORM = "prefer_freeform";
    private final SharedPreferences preferences;

    MonitorSettings(Context context) {
        preferences = context.getSharedPreferences("monitor", Context.MODE_PRIVATE);
    }

    boolean autoOpen() {
        return !needsDockCompatibility() && preferences.getBoolean("auto_open", false);
    }

    void setAutoOpen(boolean enabled) {
        preferences.edit().putBoolean("auto_open", enabled).apply();
    }

    boolean lightMode() {
        return needsDockCompatibility() || preferences.getBoolean(LIGHT_MODE, isSwitch());
    }

    void setLightMode(boolean enabled) {
        preferences.edit().putBoolean(LIGHT_MODE, enabled).apply();
    }

    boolean showAnalogClock() {
        return preferences.getBoolean(ANALOG_CLOCK, true);
    }

    void setShowAnalogClock(boolean enabled) {
        preferences.edit().putBoolean(ANALOG_CLOCK, enabled).apply();
    }

    boolean preferFreeform() {
        return !needsDockCompatibility() && preferences.getBoolean(PREFER_FREEFORM, false);
    }

    void setPreferFreeform(boolean enabled) {
        preferences.edit().putBoolean(PREFER_FREEFORM, enabled).apply();
    }

    static boolean needsDockCompatibility() {
        return Build.VERSION.SDK_INT <= 30 && isSwitch();
    }

    static boolean isSwitch() {
        String model = Build.MODEL.toLowerCase(Locale.ROOT);
        return "nintendo".equalsIgnoreCase(Build.MANUFACTURER)
                || model.equals("switch") || model.startsWith("switch ");
    }

    static Intent dockSettingsIntent(Context context) {
        if (!isSwitch()) {
            return null;
        }
        String settingsPackage = "org.lineageos.settings.device";
        Intent display = new Intent().setClassName(settingsPackage,
                settingsPackage + ".DisplaySettingsActivity");
        ResolveInfo resolved = context.getPackageManager().resolveActivity(display, 0);
        ActivityInfo activity = resolved == null ? null : resolved.activityInfo;
        if (activity != null && activity.exported && activity.permission == null) {
            return display;
        }
        return context.getPackageManager().getLaunchIntentForPackage(settingsPackage);
    }

    void addListener(SharedPreferences.OnSharedPreferenceChangeListener listener) {
        preferences.registerOnSharedPreferenceChangeListener(listener);
    }

    void removeListener(SharedPreferences.OnSharedPreferenceChangeListener listener) {
        preferences.unregisterOnSharedPreferenceChangeListener(listener);
    }

    String monitorName() {
        return preferences.getString("monitor_name", "");
    }

    void remember(Display display) {
        preferences.edit()
                .putString("monitor_name", display.getName())
                .putString("monitor_identity", identity(display))
                .apply();
    }

    boolean matches(Display display) {
        return identity(display).equals(preferences.getString("monitor_identity", ""));
    }

    private static String identity(Display display) {
        if (Build.VERSION.SDK_INT >= 31) {
            DeviceProductInfo product = display.getDeviceProductInfo();
            if (product != null) {
                return display.getName() + "|" + product.getManufacturerPnpId()
                        + "|" + product.getProductId();
            }
        }
        return display.getName();
    }
}
