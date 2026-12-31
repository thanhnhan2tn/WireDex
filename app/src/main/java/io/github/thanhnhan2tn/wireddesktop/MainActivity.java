package io.github.thanhnhan2tn.wireddesktop;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.hardware.display.DisplayManager;
import android.os.Bundle;
import android.os.Build;
import android.provider.Settings;
import android.view.Display;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

public final class MainActivity extends Activity implements DisplayManager.DisplayListener {
    private final Runnable controlChanged = this::updateControls;
    private DisplayManager displays;
    private TextView status;
    private LinearLayout displayButtons;
    private MonitorSettings settings;
    private TextView automaticStatus;
    private Button accessibilityButton;
    private Button desktopSettings;
    private Button touchpad;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        displays = getSystemService(DisplayManager.class);
        settings = new MonitorSettings(this);
        LinearLayout panel = Screen.panel(this);
        ScrollView scroll = new ScrollView(this);
        scroll.addView(panel);
        setContentView(scroll);

        TextView title = Screen.text(this, R.string.app_name, 28);
        title.setAccessibilityHeading(true);
        panel.addView(title);
        panel.addView(Screen.text(this, R.string.setup_instructions, 16));

        status = Screen.text(this, R.string.no_display, 16);
        status.setPadding(0, Screen.dp(this, 20), 0, Screen.dp(this, 8));
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        panel.addView(status);

        displayButtons = new LinearLayout(this);
        displayButtons.setOrientation(LinearLayout.VERTICAL);
        panel.addView(displayButtons);

        touchpad = button(R.string.open_touchpad);
        touchpad.setOnClickListener(view -> {
            Display monitor = rememberedMonitor();
            if (monitor != null) {
                startActivity(new Intent(this, TouchpadActivity.class)
                        .putExtra(WorkspaceActivity.EXTRA_DISPLAY_ID, monitor.getDisplayId()));
            }
        });
        panel.addView(touchpad);

        Switch auto = new Switch(this);
        auto.setText(R.string.auto_open);
        auto.setMinHeight(Screen.dp(this, 54));
        auto.setChecked(settings.autoOpen());
        auto.setEnabled(!MonitorSettings.needsDockCompatibility());
        auto.setOnCheckedChangeListener((view, enabled) -> {
            settings.setAutoOpen(enabled);
            updateControls();
        });
        panel.addView(auto);
        automaticStatus = Screen.text(this, R.string.auto_pick_monitor, 14);
        panel.addView(automaticStatus);
        if (MonitorSettings.needsDockCompatibility()) {
            panel.addView(Screen.text(this, R.string.switch_dock_compatibility, 14));
        }

        Switch light = new Switch(this);
        light.setText(R.string.light_mode);
        light.setMinHeight(Screen.dp(this, 54));
        light.setChecked(settings.lightMode());
        light.setEnabled(!MonitorSettings.needsDockCompatibility());
        light.setOnCheckedChangeListener((view, enabled) -> settings.setLightMode(enabled));
        panel.addView(light);

        Switch clock = new Switch(this);
        clock.setText(R.string.analog_clock);
        clock.setMinHeight(Screen.dp(this, 54));
        clock.setChecked(settings.showAnalogClock());
        clock.setOnCheckedChangeListener((view, enabled) -> settings.setShowAnalogClock(enabled));
        panel.addView(clock);

        if (!MonitorSettings.needsDockCompatibility()) {
            Switch freeform = new Switch(this);
            freeform.setText(R.string.freeform_mode);
            freeform.setMinHeight(Screen.dp(this, 54));
            freeform.setChecked(settings.preferFreeform());
            freeform.setOnCheckedChangeListener((view, enabled) -> settings.setPreferFreeform(enabled));
            panel.addView(freeform);
        }

        Intent dockConfiguration = MonitorSettings.dockSettingsIntent(this);
        if (dockConfiguration != null) {
            Button dock = button(R.string.dock_settings);
            dock.setOnClickListener(view -> startActivity(dockConfiguration));
            panel.addView(dock);
        }

        accessibilityButton = button(R.string.enable_desktop_control);
        accessibilityButton.setOnClickListener(view ->
                startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        panel.addView(accessibilityButton);

        desktopSettings = button(R.string.desktop_mode_settings);
        desktopSettings.setOnClickListener(view ->
                startActivity(new Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)));
        panel.addView(desktopSettings);
    }

    @Override
    protected void onStart() {
        super.onStart();
        DesktopControlService.addConnectionListener(controlChanged);
        displays.registerDisplayListener(this, null);
        refreshDisplays();
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateControls();
    }

    @Override
    protected void onStop() {
        displays.unregisterDisplayListener(this);
        DesktopControlService.removeConnectionListener(controlChanged);
        super.onStop();
    }

    @Override
    public void onDisplayAdded(int displayId) {
        refreshDisplays();
    }

    @Override
    public void onDisplayRemoved(int displayId) {
        refreshDisplays();
    }

    @Override
    public void onDisplayChanged(int displayId) {
        refreshDisplays();
    }

    private void refreshDisplays() {
        displayButtons.removeAllViews();
        if (!getPackageManager().hasSystemFeature(
                PackageManager.FEATURE_ACTIVITIES_ON_SECONDARY_DISPLAYS)) {
            status.setText(R.string.no_secondary_activities);
            updateControls();
            return;
        }

        for (Display display : displays.getDisplays(DisplayManager.DISPLAY_CATEGORY_PRESENTATION)) {
            if (SecondaryDisplays.isAvailable(display)) {
                addDisplayButton(display);
            }
        }
        status.setText(displayButtons.getChildCount() == 0
                ? R.string.no_display : R.string.select_display);
        updateControls();
    }

    private Button button(int label) {
        Button button = new Button(this);
        button.setText(label);
        button.setAllCaps(false);
        return button;
    }

    private void updateControls() {
        boolean controlEnabled = DesktopControlService.current() != null;
        accessibilityButton.setVisibility(controlEnabled || MonitorSettings.needsDockCompatibility()
                ? View.GONE : View.VISIBLE);
        automaticStatus.setVisibility(settings.autoOpen() ? View.VISIBLE : View.GONE);
        if (settings.autoOpen()) {
            String monitorName = settings.monitorName();
            automaticStatus.setText(monitorName.isEmpty()
                    ? getString(R.string.auto_pick_monitor)
                    : getString(R.string.auto_remembered_monitor, monitorName));
        }
        desktopSettings.setVisibility(!MonitorSettings.needsDockCompatibility()
                && displayButtons.getChildCount() == 0
                && new Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)
                        .resolveActivity(getPackageManager()) != null ? View.VISIBLE : View.GONE);
        touchpad.setVisibility(!MonitorSettings.needsDockCompatibility()
                && Build.VERSION.SDK_INT >= 30 && controlEnabled
                && rememberedMonitor() != null
                && SecondaryDisplays.activityDisplayId(this) == Display.DEFAULT_DISPLAY
                ? View.VISIBLE : View.GONE);
    }

    private Display rememberedMonitor() {
        if (settings.monitorName().isEmpty()) {
            return null;
        }
        Display selected = null;
        for (Display display : displays.getDisplays(DisplayManager.DISPLAY_CATEGORY_PRESENTATION)) {
            if (SecondaryDisplays.isAvailable(display) && settings.matches(display)) {
                if (selected != null) {
                    return null;
                }
                selected = display;
            }
        }
        return selected;
    }

    private void addDisplayButton(Display display) {
        int displayId = display.getDisplayId();
        Display.Mode mode = display.getMode();
        Button button = new Button(this);
        button.setAllCaps(false);
        button.setText(getString(R.string.display_option, display.getName(), displayId,
                mode.getPhysicalWidth(), mode.getPhysicalHeight(), mode.getRefreshRate()));
        button.setOnClickListener(view -> openWorkspace(displayId));
        displayButtons.addView(button);
    }

    private void openWorkspace(int displayId) {
        Display display = displays.getDisplay(displayId);
        if (!SecondaryDisplays.isAvailable(display)) {
            refreshDisplays();
            status.setText(R.string.display_missing);
            return;
        }

        if (!SecondaryDisplays.openWorkspace(this, displayId)) {
            status.setText(R.string.workspace_blocked);
            return;
        }
        settings.remember(display);
        DesktopControlService control = DesktopControlService.current();
        if (control != null) {
            control.noteWorkspaceOpened(displayId);
        }
        updateControls();
    }
}
