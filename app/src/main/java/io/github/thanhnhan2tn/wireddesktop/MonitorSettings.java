package io.github.thanhnhan2tn.wireddesktop;

import android.content.Context;
import android.content.SharedPreferences;
import android.hardware.display.DeviceProductInfo;
import android.os.Build;
import android.view.Display;
import java.util.Locale;

final class MonitorSettings {
    static final String LIGHT_MODE = "light_mode";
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

    static boolean needsDockCompatibility() {
        return Build.VERSION.SDK_INT <= 30 && isSwitch();
    }

    static boolean isSwitch() {
        String model = Build.MODEL.toLowerCase(Locale.ROOT);
        return "nintendo".equalsIgnoreCase(Build.MANUFACTURER)
                || model.equals("switch") || model.startsWith("switch ");
    }

    void setLightMode(boolean enabled) {
        preferences.edit().putBoolean(LIGHT_MODE, enabled).apply();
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
