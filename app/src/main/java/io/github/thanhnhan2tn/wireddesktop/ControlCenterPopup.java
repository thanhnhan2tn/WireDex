package io.github.thanhnhan2tn.wireddesktop;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.StateListDrawable;
import android.media.AudioManager;
import android.os.Build;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

/** Modern Quick Settings / Control Center panel backed solely by public Android APIs. */
final class ControlCenterPopup {
    private static final int IVORY = 0xfff8f0e3;
    private static final int MUTED = 0xffb8c0b8;
    private static final int AMBER = 0xfff2cb8d;
    private static final int OUTLINE = 0x55d4cab0;

    private final Activity activity;
    private final MonitorSettings settings;
    private final AudioManager audio;
    private final int displayId;
    private final float scale;
    private final boolean lightMode;
    private final Runnable onClockToggled;
    private final Runnable onExit;
    private final Runnable onDismiss;
    private final LinearLayout card;

    private ImageView muteIcon;
    private SeekBar volumeBar;
    private View clockTileBg;
    private View freeformTileBg;

    ControlCenterPopup(Activity activity, MonitorSettings settings, int displayId,
            float scale, boolean lightMode, Runnable onClockToggled,
            Runnable onExit, Runnable onDismiss) {
        this.activity = activity;
        this.settings = settings;
        this.audio = activity.getSystemService(AudioManager.class);
        this.displayId = displayId;
        this.scale = scale;
        this.lightMode = lightMode;
        this.onClockToggled = onClockToggled;
        this.onExit = onExit;
        this.onDismiss = onDismiss;

        card = new LinearLayout(activity);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setClickable(true);
        int pad = dp(16);
        card.setPadding(pad, pad, pad, dp(12));
        applyBackground();
        buildContent();
    }

    View view() {
        return card;
    }

    void refresh() {
        int max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
        int current = audio.getStreamVolume(AudioManager.STREAM_MUSIC);
        volumeBar.setMax(max);
        volumeBar.setProgress(current);
        updateMuteIcon(current);
        updateToggleTile(clockTileBg, settings.showAnalogClock());
        if (freeformTileBg != null) {
            updateToggleTile(freeformTileBg, settings.preferFreeform());
        }
    }

    private void applyBackground() {
        card.setBackground(Screen.surface(activity,
                lightMode ? 0xff162426 : 0xec152528, OUTLINE, 22));
    }

    private void buildContent() {
        // Row 1: Wi-Fi and Bluetooth pill cards
        LinearLayout topRow = new LinearLayout(activity);
        topRow.setOrientation(LinearLayout.HORIZONTAL);
        topRow.addView(pillCard(R.drawable.ic_wifi, R.string.wifi_label,
                () -> openSettingsPanel(Build.VERSION.SDK_INT >= 29
                        ? new Intent(Settings.Panel.ACTION_WIFI)
                        : new Intent(Settings.ACTION_WIFI_SETTINGS))),
                weightParam(0, dp(5)));
        topRow.addView(pillCard(R.drawable.ic_bluetooth, R.string.bluetooth_label,
                () -> openSettingsPanel(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS))),
                weightParam(dp(5), 0));
        card.addView(topRow);

        // Row 2: Quick toggles grid
        LinearLayout gridRow = new LinearLayout(activity);
        gridRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams gridParams = new LinearLayout.LayoutParams(-1, -2);
        gridParams.topMargin = dp(14);
        card.addView(gridRow, gridParams);

        clockTileBg = addCircleTile(gridRow, R.drawable.ic_clock, R.string.analog_clock, () -> {
            settings.setShowAnalogClock(!settings.showAnalogClock());
            updateToggleTile(clockTileBg, settings.showAnalogClock());
            onClockToggled.run();
        });

        if (!MonitorSettings.needsDockCompatibility()) {
            freeformTileBg = addCircleTile(gridRow, R.drawable.ic_window, R.string.freeform_mode, () -> {
                settings.setPreferFreeform(!settings.preferFreeform());
                updateToggleTile(freeformTileBg, settings.preferFreeform());
            });
        }

        Intent dockIntent = MonitorSettings.dockSettingsIntent(activity);
        addCircleTile(gridRow, R.drawable.ic_display,
                dockIntent != null ? R.string.dock_settings : R.string.rotate_label, () -> {
                    Intent target = dockIntent != null
                            ? new Intent(dockIntent).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_MULTIPLE_TASK)
                            : new Intent(Settings.ACTION_DISPLAY_SETTINGS);
                    openSettingsPanel(target);
                });

        addCircleTile(gridRow, R.drawable.ic_settings, R.string.android_settings,
                () -> openSettingsPanel(new Intent(Settings.ACTION_SETTINGS)));

        // Row 3: Live media volume slider
        LinearLayout volumeRow = new LinearLayout(activity);
        volumeRow.setOrientation(LinearLayout.HORIZONTAL);
        volumeRow.setGravity(Gravity.CENTER_VERTICAL);
        volumeRow.setBackground(Screen.surface(activity, 0xff223537, OUTLINE, 24));
        volumeRow.setPadding(dp(12), dp(8), dp(14), dp(8));
        LinearLayout.LayoutParams volParams = new LinearLayout.LayoutParams(-1, -2);
        volParams.topMargin = dp(14);
        card.addView(volumeRow, volParams);

        muteIcon = new ImageView(activity);
        muteIcon.setContentDescription(activity.getString(R.string.mute_label));
        int iconSize = dp(22);
        muteIcon.setOnClickListener(view -> {
            int cur = audio.getStreamVolume(AudioManager.STREAM_MUSIC);
            if (cur > 0) {
                audio.adjustStreamVolume(AudioManager.STREAM_MUSIC,
                        AudioManager.ADJUST_MUTE, 0);
            } else {
                audio.adjustStreamVolume(AudioManager.STREAM_MUSIC,
                        AudioManager.ADJUST_UNMUTE, 0);
            }
            int updated = audio.getStreamVolume(AudioManager.STREAM_MUSIC);
            volumeBar.setProgress(updated);
            updateMuteIcon(updated);
        });
        volumeRow.addView(muteIcon, new LinearLayout.LayoutParams(iconSize, iconSize));

        volumeBar = new SeekBar(activity);
        volumeBar.setMax(audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC));
        volumeBar.setProgress(audio.getStreamVolume(AudioManager.STREAM_MUSIC));
        volumeBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser) {
                    audio.setStreamVolume(AudioManager.STREAM_MUSIC, progress, 0);
                    updateMuteIcon(progress);
                }
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });
        LinearLayout.LayoutParams barParams = new LinearLayout.LayoutParams(0, -2, 1f);
        barParams.leftMargin = dp(8);
        volumeRow.addView(volumeBar, barParams);

        // Row 4: Exit desktop pill
        LinearLayout exitPill = new LinearLayout(activity);
        exitPill.setOrientation(LinearLayout.HORIZONTAL);
        exitPill.setGravity(Gravity.CENTER);
        exitPill.setPadding(dp(12), dp(10), dp(12), dp(10));
        StateListDrawable exitBg = new StateListDrawable();
        exitBg.addState(new int[]{android.R.attr.state_pressed},
                Screen.surface(activity, 0x60f2cb8d, AMBER, 16));
        exitBg.addState(new int[]{android.R.attr.state_focused},
                Screen.surface(activity, 0x35f2cb8d, Color.WHITE, 16));
        exitBg.addState(new int[]{}, Screen.surface(activity, 0xff223537, OUTLINE, 16));
        exitPill.setBackground(exitBg);
        exitPill.setClickable(true);
        exitPill.setFocusable(true);
        exitPill.setOnClickListener(view -> {
            onDismiss.run();
            onExit.run();
        });
        ImageView exitIcon = new ImageView(activity);
        exitIcon.setImageResource(R.drawable.ic_power);
        exitIcon.setColorFilter(IVORY);
        exitPill.addView(exitIcon, new LinearLayout.LayoutParams(dp(18), dp(18)));
        TextView exitLabel = new TextView(activity);
        exitLabel.setText(R.string.close_workspace);
        exitLabel.setTextColor(IVORY);
        exitLabel.setTextSize(13 * scale);
        exitLabel.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        exitLabel.setPadding(dp(8), 0, 0, 0);
        exitPill.addView(exitLabel);
        LinearLayout.LayoutParams exitParams = new LinearLayout.LayoutParams(-1, -2);
        exitParams.topMargin = dp(12);
        card.addView(exitPill, exitParams);

        // Footer disclaimer
        TextView note = new TextView(activity);
        note.setText(R.string.controls_restricted);
        note.setTextColor(MUTED);
        note.setTextSize(11 * scale);
        note.setGravity(Gravity.CENTER);
        note.setPadding(0, dp(10), 0, 0);
        card.addView(note);

        refresh();
    }

    private LinearLayout pillCard(int iconRes, int labelRes, Runnable action) {
        LinearLayout pill = new LinearLayout(activity);
        pill.setOrientation(LinearLayout.HORIZONTAL);
        pill.setGravity(Gravity.CENTER_VERTICAL);
        pill.setPadding(dp(12), dp(11), dp(12), dp(11));
        StateListDrawable bg = new StateListDrawable();
        bg.addState(new int[]{android.R.attr.state_pressed},
                Screen.surface(activity, 0x45f2cb8d, AMBER, 20));
        bg.addState(new int[]{android.R.attr.state_focused},
                Screen.surface(activity, 0x28f2cb8d, Color.WHITE, 20));
        bg.addState(new int[]{}, Screen.surface(activity, 0xff223537, OUTLINE, 20));
        pill.setBackground(bg);
        pill.setClickable(true);
        pill.setFocusable(true);
        pill.setOnClickListener(view -> action.run());

        ImageView icon = new ImageView(activity);
        icon.setImageResource(iconRes);
        icon.setColorFilter(IVORY);
        pill.addView(icon, new LinearLayout.LayoutParams(dp(20), dp(20)));

        TextView label = new TextView(activity);
        label.setText(labelRes);
        label.setTextColor(IVORY);
        label.setTextSize(13 * scale);
        label.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        label.setPadding(dp(10), 0, 0, 0);
        pill.addView(label);
        return pill;
    }

    private View addCircleTile(LinearLayout row, int iconRes, int labelRes, Runnable action) {
        LinearLayout col = new LinearLayout(activity);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        col.setClickable(true);
        col.setFocusable(true);
        col.setOnClickListener(view -> action.run());

        ImageView circle = new ImageView(activity);
        int size = dp(44);
        int inset = dp(11);
        circle.setPadding(inset, inset, inset, inset);
        circle.setImageResource(iconRes);
        circle.setColorFilter(IVORY);
        circle.setBackground(Screen.surface(activity, 0xff223537, OUTLINE, 22));
        col.addView(circle, new LinearLayout.LayoutParams(size, size));

        TextView label = new TextView(activity);
        label.setText(labelRes);
        label.setTextColor(MUTED);
        label.setTextSize(11 * scale);
        label.setGravity(Gravity.CENTER);
        label.setMaxLines(2);
        label.setPadding(dp(2), dp(5), dp(2), 0);
        col.addView(label);

        row.addView(col, new LinearLayout.LayoutParams(0, -2, 1f));
        return circle;
    }

    private void updateToggleTile(View circle, boolean active) {
        ImageView icon = (ImageView) circle;
        if (active) {
            icon.setBackground(Screen.surface(activity, AMBER, 0, 22));
            icon.setColorFilter(0xff231e14);
        } else {
            icon.setBackground(Screen.surface(activity, 0xff223537, OUTLINE, 22));
            icon.setColorFilter(IVORY);
        }
    }

    private void updateMuteIcon(int volume) {
        muteIcon.setImageResource(volume <= 0 ? R.drawable.ic_volume_off : R.drawable.ic_volume);
        muteIcon.setColorFilter(volume <= 0 ? AMBER : IVORY);
    }

    private void openSettingsPanel(Intent intent) {
        onDismiss.run();
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        if (!SecondaryDisplays.startFullscreen(activity, displayId, intent)) {
            try {
                activity.startActivity(intent);
            } catch (RuntimeException error) {
                Toast.makeText(activity, R.string.dock_settings_unavailable, Toast.LENGTH_LONG).show();
            }
        }
    }

    private LinearLayout.LayoutParams weightParam(int leftMargin, int rightMargin) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, -2, 1f);
        params.leftMargin = leftMargin;
        params.rightMargin = rightMargin;
        return params;
    }

    private int dp(int units) {
        return Screen.dp(activity, Math.round(units * scale));
    }
}
