package io.github.thanhnhan2tn.wireddesktop;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.hardware.display.DisplayManager;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.LruCache;
import android.view.Display;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.inputmethod.InputMethodManager;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.GridView;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.TextClock;
import android.widget.TextView;
import android.widget.Toast;
import java.lang.ref.WeakReference;
import java.text.Collator;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class WorkspaceActivity extends Activity implements DisplayManager.DisplayListener {
    static final String EXTRA_DISPLAY_ID = "display_id";
    private static final int AMBER = 0xfff2cb8d;
    private static final int IVORY = 0xfff8f0e3;
    private static final int MUTED = 0xffd4d6cb;
    private static final int OUTLINE = 0x58d4cab0;
    private static final int TAB_ALL = 0;
    private static final int TAB_PINNED = 1;
    private static final int TAB_RECENT = 2;

    private final List<AppEntry> apps = new ArrayList<>();
    private final List<String> recentApps = new ArrayList<>();
    private final Set<String> pins = new HashSet<>();
    private final ExecutorService assets = Executors.newSingleThreadExecutor();
    private final LruCache<String, Bitmap> icons = new LruCache<String, Bitmap>(2 * 1024 * 1024) {
        @Override
        protected int sizeOf(String key, Bitmap bitmap) {
            return bitmap.getByteCount();
        }
    };
    private final Map<AppEntry, List<WeakReference<ImageView>>> pendingIcons = new HashMap<>();
    private final Runnable pendingFilter = this::filterApps;
    private final SharedPreferences.OnSharedPreferenceChangeListener profileChanged =
            (preferences, key) -> {
                if (MonitorSettings.LIGHT_MODE.equals(key)) {
                    applyDisplayProfile();
                } else if (MonitorSettings.ANALOG_CLOCK.equals(key)) {
                    updateClockVisibility();
                }
            };
    private final BroadcastReceiver packageChanged = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            loadApps();
        }
    };
    private final BroadcastReceiver batteryChanged = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            updateBattery(intent);
        }
    };

    private DisplayManager displays;
    private SharedPreferences preferences;
    private MonitorSettings monitorSettings;
    private FrameLayout root;
    private ImageView wallpaper;
    private View shading;
    private LinearLayout searchPill;
    private AnalogClockView analogClock;
    private GridLayout desktopGrid;
    private LinearLayout drawer;
    private FrameLayout taskbar;
    private LinearLayout recentTray;
    private GridView grid;
    private Button tabAll;
    private Button tabPinned;
    private Button tabRecent;
    private EditText search;
    private TextView empty;
    private TextView batteryText;
    private ControlCenterPopup controlCenter;
    private ArrayAdapter<AppEntry> adapter;

    private int activeTab = TAB_ALL;
    private boolean lightMode;
    private boolean catalogReady;
    private boolean controlCenterVisible;
    private float interfaceScale;
    private int wideDrawerColumns;
    private int wideDrawerMaxHeight;
    private int catalogRequest;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        displays = getSystemService(DisplayManager.class);
        displays.registerDisplayListener(this, null);
        if (!checkPlacement()) {
            return;
        }
        preferences = getSharedPreferences("workspace", Context.MODE_PRIVATE);
        monitorSettings = new MonitorSettings(this);
        lightMode = monitorSettings.lightMode();
        interfaceScale = Math.max(1f, Math.min(1.5f,
                getResources().getConfiguration().screenWidthDp / 1600f));
        pins.addAll(preferences.getStringSet("pins", new HashSet<>()));
        for (String key : preferences.getString("recent_apps", "").split("\n")) {
            if (!key.isEmpty()) {
                recentApps.add(key);
            }
        }
        if (state != null) {
            activeTab = state.getInt("activeTab", TAB_ALL);
        }

        root = new FrameLayout(this);
        wallpaper = new ImageView(this);
        wallpaper.setScaleType(ImageView.ScaleType.CENTER_CROP);
        wallpaper.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        root.addView(wallpaper, new FrameLayout.LayoutParams(-1, -1));
        shading = new View(this);
        shading.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0x70081114, 0x18081114, 0x80081114}));
        root.addView(shading, new FrameLayout.LayoutParams(-1, -1));

        LinearLayout panel = Screen.panel(this);
        panel.setFocusableInTouchMode(true);
        root.addView(panel, new FrameLayout.LayoutParams(-1, -1));
        setContentView(root);
        getWindow().setBackgroundDrawable(null);

        FrameLayout body = new FrameLayout(this);
        body.setOnClickListener(view -> {
            if (controlCenterVisible) {
                setControlCenterVisible(false);
            } else if (drawer.getVisibility() == View.VISIBLE) {
                setDrawerVisible(false, false);
            }
        });
        panel.addView(body, new LinearLayout.LayoutParams(-1, 0, 1));

        addSearchPill(body);
        addAnalogClock(body);
        addDesktopIcons(body);
        addDrawer(body, state);
        addControlCenter(body);
        panel.addView(createTaskbar());

        applyDisplayProfile();
        updateClockVisibility();
        monitorSettings.addListener(profileChanged);

        IntentFilter pkgFilter = new IntentFilter(Intent.ACTION_PACKAGE_ADDED);
        pkgFilter.addAction(Intent.ACTION_PACKAGE_REMOVED);
        pkgFilter.addAction(Intent.ACTION_PACKAGE_CHANGED);
        pkgFilter.addDataScheme("package");
        IntentFilter batFilter = new IntentFilter(Intent.ACTION_BATTERY_CHANGED);
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(packageChanged, pkgFilter, Context.RECEIVER_NOT_EXPORTED);
            Intent sticky = registerReceiver(batteryChanged, batFilter, Context.RECEIVER_NOT_EXPORTED);
            updateBattery(sticky);
        } else {
            registerReceiver(packageChanged, pkgFilter);
            Intent sticky = registerReceiver(batteryChanged, batFilter);
            updateBattery(sticky);
        }

        if (Build.VERSION.SDK_INT >= 33) {
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                    android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT, this::back);
        }
        setDrawerVisible(state != null && state.getBoolean("drawer"), false);
        panel.requestFocus();
        enterImmersive();
        loadApps();
    }

    private void applyDisplayProfile() {
        lightMode = monitorSettings.lightMode();
        wallpaper.setVisibility(lightMode ? View.GONE : View.VISIBLE);
        shading.setVisibility(lightMode ? View.GONE : View.VISIBLE);
        if (lightMode) {
            root.setBackgroundColor(0xff102023);
            wallpaper.setImageDrawable(null);
        } else if (wallpaper.getDrawable() == null) {
            wallpaper.setImageResource(R.drawable.desktop_wallpaper);
        }
        analogClock.setLightMode(lightMode);
        searchPill.setBackground(Screen.surface(this, lightMode ? 0xff1a2c2f : 0xc01a2c2f,
                OUTLINE, 22));
        drawer.setBackground(Screen.surface(this, lightMode ? 0xff162426 : 0xec152528,
                OUTLINE, 24));
        taskbar.setBackground(Screen.surface(this, lightMode ? 0xff142224 : 0xdc142224,
                OUTLINE, 22));
    }

    private void updateClockVisibility() {
        if (analogClock != null) {
            analogClock.setVisibility(monitorSettings.showAnalogClock()
                    ? View.VISIBLE : View.GONE);
        }
    }

    private void updateBattery(Intent intent) {
        if (intent == null || batteryText == null) {
            return;
        }
        int level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
        int scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
        if (level >= 0 && scale > 0) {
            int pct = Math.round(level * 100f / scale);
            batteryText.setText(getString(R.string.battery_percent, pct));
            batteryText.setVisibility(View.VISIBLE);
        } else {
            batteryText.setVisibility(View.GONE);
        }
    }

    @SuppressWarnings("deprecation")
    private void enterImmersive() {
        if (MonitorSettings.needsDockCompatibility()) {
            return;
        }
        if (Build.VERSION.SDK_INT >= 30) {
            WindowInsetsController controls = getWindow().getInsetsController();
            if (controls != null) {
                controls.setSystemBarsBehavior(
                        WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
                controls.hide(WindowInsets.Type.systemBars());
            }
        } else {
            getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
        }
    }

    private void addSearchPill(FrameLayout body) {
        searchPill = new LinearLayout(this);
        searchPill.setOrientation(LinearLayout.HORIZONTAL);
        searchPill.setGravity(Gravity.CENTER_VERTICAL);
        searchPill.setPadding(dp(14), dp(9), dp(18), dp(9));
        searchPill.setClickable(true);
        searchPill.setFocusable(true);
        searchPill.setOnClickListener(view -> {
            setControlCenterVisible(false);
            activeTab = TAB_ALL;
            updateTabs();
            setDrawerVisible(true, true);
        });

        ImageView icon = new ImageView(this);
        icon.setImageResource(R.drawable.ic_search);
        searchPill.addView(icon, new LinearLayout.LayoutParams(dp(18), dp(18)));

        TextView hint = new TextView(this);
        hint.setText(R.string.search_apps);
        hint.setTextColor(MUTED);
        hint.setTextSize(14 * interfaceScale);
        hint.setPadding(dp(10), 0, 0, 0);
        searchPill.addView(hint);

        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                dp(260), -2, Gravity.TOP | Gravity.START);
        body.addView(searchPill, params);
    }

    private void addAnalogClock(FrameLayout body) {
        analogClock = new AnalogClockView(this);
        int size = dp(136);
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                size, size, Gravity.TOP | Gravity.END);
        params.topMargin = dp(4);
        params.rightMargin = dp(4);
        body.addView(analogClock, params);
    }

    private void addDesktopIcons(FrameLayout body) {
        desktopGrid = new GridLayout(this);
        desktopGrid.setColumnCount(2);
        desktopGrid.setOrientation(GridLayout.VERTICAL);
        desktopGrid.setRowCount(5);
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                -2, -2, Gravity.TOP | Gravity.START);
        params.topMargin = dp(64);
        body.addView(desktopGrid, params);
    }

    private void addDrawer(FrameLayout body, Bundle state) {
        drawer = new LinearLayout(this);
        drawer.setClickable(true);
        drawer.setOrientation(LinearLayout.VERTICAL);
        drawer.setPadding(dp(18), dp(16), dp(18), dp(16));
        Configuration config = getResources().getConfiguration();
        boolean wide = config.screenWidthDp >= 1400 && config.screenHeightDp >= 620;
        int width = wide ? Screen.dp(this, Math.round(config.screenWidthDp * 0.54f))
                : dp(contentWidth(860));
        if (wide) {
            wideDrawerMaxHeight = Screen.dp(this, Math.round(config.screenHeightDp * 0.62f));
            int available = width - dp(36);
            wideDrawerColumns = Math.max(1, (available + dp(6)) / (dp(102) + dp(6)));
        }
        int height = wide ? Math.min(wideDrawerMaxHeight, dp(340)) : -1;
        FrameLayout.LayoutParams drawerSize = new FrameLayout.LayoutParams(
                width, height, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        drawerSize.bottomMargin = dp(12);
        body.addView(drawer, drawerSize);

        // Search bar at top of drawer
        search = new EditText(this);
        search.setSingleLine(true);
        search.setTextColor(IVORY);
        search.setHintTextColor(MUTED);
        search.setHint(R.string.search_apps);
        search.setTextSize(15 * interfaceScale);
        search.setMinHeight(dp(44));
        search.setPadding(dp(16), 0, dp(16), 0);
        search.setBackground(Screen.surface(this, 0xff223537, OUTLINE, 22));
        search.setInputType(android.text.InputType.TYPE_CLASS_TEXT
                | android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        if (state != null) {
            search.setText(state.getString("search", ""));
        }
        drawer.addView(search, new LinearLayout.LayoutParams(-1, -2));

        // Segmented tabs: All | Pinned | Recent
        LinearLayout tabs = new LinearLayout(this);
        tabs.setOrientation(LinearLayout.HORIZONTAL);
        tabs.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams tabsParams = new LinearLayout.LayoutParams(-1, -2);
        tabsParams.topMargin = dp(12);
        tabsParams.bottomMargin = dp(10);
        tabAll = tabButton(R.string.tab_all, TAB_ALL);
        tabPinned = tabButton(R.string.tab_pinned, TAB_PINNED);
        tabRecent = tabButton(R.string.tab_recent, TAB_RECENT);
        tabs.addView(tabAll, tabLayoutParam(0));
        tabs.addView(tabPinned, tabLayoutParam(dp(6)));
        tabs.addView(tabRecent, tabLayoutParam(dp(6)));
        drawer.addView(tabs, tabsParams);

        grid = new GridView(this);
        grid.setNumColumns(wide ? wideDrawerColumns : GridView.AUTO_FIT);
        grid.setColumnWidth(dp(102));
        grid.setHorizontalSpacing(dp(6));
        grid.setVerticalSpacing(dp(6));
        grid.setStretchMode(GridView.STRETCH_COLUMN_WIDTH);
        grid.setDrawSelectorOnTop(true);
        StateListDrawable selection = new StateListDrawable();
        selection.addState(new int[]{android.R.attr.state_pressed},
                Screen.surface(this, 0x4df2cb8d, AMBER, 14));
        selection.addState(new int[]{android.R.attr.state_focused},
                Screen.surface(this, 0x24f2cb8d, AMBER, 14));
        selection.addState(new int[]{}, Screen.surface(this, Color.TRANSPARENT, 0, 14));
        grid.setSelector(selection);
        grid.setScrollbarFadingEnabled(false);

        FrameLayout results = new FrameLayout(this);
        drawer.addView(results, new LinearLayout.LayoutParams(-1, 0, 1));
        results.addView(grid, new FrameLayout.LayoutParams(-1, -1));
        empty = Screen.text(this, R.string.apps_empty, Math.round(15 * interfaceScale));
        empty.setTextColor(MUTED);
        empty.setGravity(Gravity.CENTER);
        empty.setPadding(dp(4), dp(14), dp(4), dp(10));
        results.addView(empty, new FrameLayout.LayoutParams(-1, -2, Gravity.CENTER));
        grid.setEmptyView(empty);

        adapter = new ArrayAdapter<AppEntry>(this, 0) {
            @Override
            public View getView(int position, View recycled, ViewGroup parent) {
                AppTile tile = recycled instanceof AppTile ? (AppTile) recycled : new AppTile(false);
                tile.bind(getItem(position));
                tile.setFocusable(false);
                return tile;
            }
        };
        grid.setAdapter(adapter);
        grid.setOnItemClickListener((parent, view, position, id) -> openApp(adapter.getItem(position)));
        grid.setOnItemLongClickListener((parent, view, position, id) -> {
            showPinMenu(view, adapter.getItem(position));
            return true;
        });
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                search.removeCallbacks(pendingFilter);
                search.postDelayed(pendingFilter, 65);
            }
            @Override public void afterTextChanged(Editable text) {}
        });
        updateTabs();
    }

    private void addControlCenter(FrameLayout body) {
        controlCenter = new ControlCenterPopup(this, monitorSettings, targetDisplayId(),
                interfaceScale, lightMode,
                this::updateClockVisibility,
                this::finishAndRemoveTask,
                () -> setControlCenterVisible(false));
        controlCenter.view().setVisibility(View.GONE);
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                dp(320), -2, Gravity.BOTTOM | Gravity.END);
        params.bottomMargin = dp(12);
        body.addView(controlCenter.view(), params);
    }

    private FrameLayout createTaskbar() {
        taskbar = new FrameLayout(this);
        taskbar.setPadding(dp(10), dp(6), dp(12), dp(6));
        LinearLayout.LayoutParams barParams = new LinearLayout.LayoutParams(-1, -2);
        barParams.topMargin = dp(10);
        taskbar.setLayoutParams(barParams);

        // Left: App drawer grid icon + Power/Exit icon
        LinearLayout left = new LinearLayout(this);
        left.setOrientation(LinearLayout.HORIZONTAL);
        left.setGravity(Gravity.CENTER_VERTICAL);
        ImageButton appsBtn = dockIconButton(R.drawable.ic_apps, R.string.apps_on_monitor, true,
                () -> {
                    setControlCenterVisible(false);
                    boolean show = drawer.getVisibility() != View.VISIBLE;
                    setDrawerVisible(show, false);
                });
        left.addView(appsBtn);
        ImageButton exitBtn = dockIconButton(R.drawable.ic_power, R.string.close_workspace, false,
                this::finishAndRemoveTask);
        left.addView(exitBtn);
        taskbar.addView(left, new FrameLayout.LayoutParams(
                -2, -2, Gravity.START | Gravity.CENTER_VERTICAL));

        // Center: Recent apps icon row
        recentTray = new LinearLayout(this);
        recentTray.setOrientation(LinearLayout.HORIZONTAL);
        recentTray.setGravity(Gravity.CENTER_VERTICAL);
        taskbar.addView(recentTray, new FrameLayout.LayoutParams(
                -2, -2, Gravity.CENTER));

        // Right: System Tray (Battery % + Control Center + Clock/Date)
        LinearLayout right = new LinearLayout(this);
        right.setOrientation(LinearLayout.HORIZONTAL);
        right.setGravity(Gravity.CENTER_VERTICAL);

        batteryText = new TextView(this);
        batteryText.setTextColor(IVORY);
        batteryText.setTextSize(12 * interfaceScale);
        batteryText.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        batteryText.setPadding(dp(10), dp(5), dp(10), dp(5));
        batteryText.setBackground(Screen.surface(this, 0x30f2cb8d, OUTLINE, 12));
        batteryText.setVisibility(View.GONE);
        LinearLayout.LayoutParams batParams = new LinearLayout.LayoutParams(-2, -2);
        batParams.rightMargin = dp(6);
        right.addView(batteryText, batParams);

        ImageButton ccBtn = dockIconButton(R.drawable.ic_settings, R.string.control_center, false,
                () -> {
                    setDrawerVisible(false, false);
                    setControlCenterVisible(!controlCenterVisible);
                });
        right.addView(ccBtn);

        LinearLayout clockStack = new LinearLayout(this);
        clockStack.setOrientation(LinearLayout.VERTICAL);
        clockStack.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        clockStack.setPadding(dp(8), dp(2), dp(4), dp(2));
        clockStack.setClickable(true);
        clockStack.setOnClickListener(view -> {
            setDrawerVisible(false, false);
            setControlCenterVisible(!controlCenterVisible);
        });
        TextClock time = new TextClock(this);
        time.setFormat12Hour("h:mm a");
        time.setFormat24Hour("HH:mm");
        time.setTextColor(IVORY);
        time.setTextSize(13 * interfaceScale);
        time.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        clockStack.addView(time);
        TextClock date = new TextClock(this);
        date.setFormat12Hour("EEE, MMM d");
        date.setFormat24Hour("EEE, MMM d");
        date.setTextColor(MUTED);
        date.setTextSize(10 * interfaceScale);
        clockStack.addView(date);
        clockStack.setVisibility(getResources().getConfiguration().screenWidthDp >= 560
                ? View.VISIBLE : View.GONE);
        right.addView(clockStack);

        taskbar.addView(right, new FrameLayout.LayoutParams(
                -2, -2, Gravity.END | Gravity.CENTER_VERTICAL));
        return taskbar;
    }

    private ImageButton dockIconButton(int iconRes, int descRes, boolean accent, Runnable action) {
        ImageButton button = new ImageButton(this);
        button.setImageResource(iconRes);
        button.setContentDescription(getString(descRes));
        button.setColorFilter(accent ? 0xff241f15 : IVORY);
        int size = dp(38);
        int inset = dp(9);
        button.setPadding(inset, inset, inset, inset);
        StateListDrawable bg = new StateListDrawable();
        bg.addState(new int[]{android.R.attr.state_pressed},
                Screen.surface(this, accent ? 0xffe3b978 : 0x55f2cb8d, AMBER, 13));
        bg.addState(new int[]{android.R.attr.state_focused},
                Screen.surface(this, accent ? 0xfff7daac : 0x35f2cb8d, Color.WHITE, 13));
        bg.addState(new int[]{},
                Screen.surface(this, accent ? AMBER : 0xff223537, accent ? 0 : OUTLINE, 13));
        button.setBackground(bg);
        button.setOnClickListener(view -> action.run());
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(size, size);
        params.rightMargin = dp(6);
        button.setLayoutParams(params);
        return button;
    }

    private Button tabButton(int labelRes, int tabId) {
        Button button = new Button(this);
        button.setAllCaps(false);
        button.setText(labelRes);
        button.setTextSize(13 * interfaceScale);
        button.setStateListAnimator(null);
        button.setMinHeight(dp(36));
        button.setMinimumHeight(dp(36));
        button.setPadding(dp(16), 0, dp(16), 0);
        button.setOnClickListener(view -> {
            activeTab = tabId;
            updateTabs();
        });
        return button;
    }

    private LinearLayout.LayoutParams tabLayoutParam(int leftMargin) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-2, -2);
        params.leftMargin = leftMargin;
        return params;
    }

    private void updateTabs() {
        styleTab(tabAll, activeTab == TAB_ALL);
        styleTab(tabPinned, activeTab == TAB_PINNED);
        styleTab(tabRecent, activeTab == TAB_RECENT);
        filterApps();
    }

    private void styleTab(Button button, boolean selected) {
        button.setTextColor(selected ? 0xff241f15 : IVORY);
        button.setBackground(Screen.surface(this,
                selected ? AMBER : 0xff223537, selected ? 0 : OUTLINE, 18));
    }

    private void setControlCenterVisible(boolean show) {
        controlCenterVisible = show;
        if (show) {
            controlCenter.refresh();
            controlCenter.view().setVisibility(View.VISIBLE);
        } else {
            controlCenter.view().setVisibility(View.GONE);
        }
    }

    private void setDrawerVisible(boolean show, boolean focusSearch) {
        boolean searchHadFocus = search.hasFocus();
        boolean drawerHadFocus = drawer.hasFocus();
        drawer.setVisibility(show ? View.VISIBLE : View.INVISIBLE);
        if (show && focusSearch) {
            search.requestFocus();
        } else if (!show && drawerHadFocus && searchHadFocus) {
            getSystemService(InputMethodManager.class)
                    .hideSoftInputFromWindow(search.getWindowToken(), 0);
        }
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (event.getAction() == KeyEvent.ACTION_DOWN && drawer != null) {
            if (event.getKeyCode() == KeyEvent.KEYCODE_F && event.isCtrlPressed()) {
                setControlCenterVisible(false);
                activeTab = TAB_ALL;
                updateTabs();
                setDrawerVisible(true, true);
                return true;
            }
            if (event.getKeyCode() == KeyEvent.KEYCODE_ESCAPE) {
                if (controlCenterVisible) {
                    setControlCenterVisible(false);
                    return true;
                }
                if (drawer.getVisibility() == View.VISIBLE) {
                    setDrawerVisible(false, false);
                    return true;
                }
            }
        }
        return super.dispatchKeyEvent(event);
    }

    @Override
    public void onBackPressed() {
        back();
    }

    private void back() {
        if (controlCenterVisible) {
            setControlCenterVisible(false);
        } else if (drawer != null && drawer.getVisibility() == View.VISIBLE) {
            setDrawerVisible(false, false);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (adapter != null && checkPlacement()) {
            DesktopControlService control = DesktopControlService.current();
            if (control != null) {
                control.noteWorkspaceOpened(targetDisplayId());
                control.hideWindowControls();
            }
            refreshRecentTray();
        }
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus && monitorSettings != null) {
            enterImmersive();
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        if (search != null) {
            state.putString("search", search.getText().toString());
            state.putBoolean("drawer", drawer.getVisibility() == View.VISIBLE);
            state.putInt("activeTab", activeTab);
        }
    }

    @Override
    protected void onDestroy() {
        displays.unregisterDisplayListener(this);
        if (monitorSettings != null) {
            monitorSettings.removeListener(profileChanged);
            unregisterReceiver(packageChanged);
            unregisterReceiver(batteryChanged);
            search.removeCallbacks(pendingFilter);
        }
        assets.shutdownNow();
        pendingIcons.clear();
        icons.evictAll();
        super.onDestroy();
    }

    @Override public void onDisplayAdded(int displayId) {}

    @Override
    public void onDisplayRemoved(int displayId) {
        if (displayId == targetDisplayId()) {
            finishAndRemoveTask();
        }
    }

    @Override
    public void onDisplayChanged(int displayId) {
        if (displayId == targetDisplayId()) {
            checkPlacement();
        }
    }

    private int targetDisplayId() {
        return getIntent().getIntExtra(EXTRA_DISPLAY_ID, Display.INVALID_DISPLAY);
    }

    private boolean checkPlacement() {
        int target = targetDisplayId();
        if (target == Display.INVALID_DISPLAY
                || !SecondaryDisplays.isAvailable(displays.getDisplay(target))) {
            finishAndRemoveTask();
            return false;
        }
        if (SecondaryDisplays.activityDisplayId(this) != target) {
            Toast.makeText(this, R.string.wrong_display, Toast.LENGTH_LONG).show();
            finishAndRemoveTask();
            return false;
        }
        return true;
    }

    private void loadApps() {
        int request = ++catalogRequest;
        assets.execute(() -> {
            PackageManager packages = getPackageManager();
            Intent launcherIntent = new Intent(Intent.ACTION_MAIN)
                    .addCategory(Intent.CATEGORY_LAUNCHER);
            List<AppEntry> entries = new ArrayList<>();
            for (ResolveInfo result : packages.queryIntentActivities(launcherIntent, 0)) {
                if (result.activityInfo.exported
                        && !getPackageName().equals(result.activityInfo.packageName)) {
                    entries.add(new AppEntry(result, result.loadLabel(packages).toString()));
                }
            }
            entries.sort(Comparator.comparing(entry -> entry.label, Collator.getInstance()));
            runOnUiThread(() -> {
                if (request == catalogRequest && !isDestroyed()) {
                    acceptCatalog(entries);
                }
            });
        });
    }

    private void acceptCatalog(List<AppEntry> entries) {
        apps.clear();
        apps.addAll(entries);
        icons.evictAll();
        catalogReady = true;
        if (!preferences.contains("pins") && !apps.isEmpty()) {
            for (AppEntry app : apps) {
                String name = app.resolveInfo.activityInfo.packageName;
                if (name.equals("com.android.settings") || name.endsWith(".documentsui")
                        || name.endsWith(".deskclock") || name.endsWith(".browser")
                        || name.equals("org.lineageos.jelly") || name.equals("com.android.chrome")) {
                    pins.add(app.key);
                }
            }
            for (AppEntry app : apps) {
                if (pins.size() >= 6) {
                    break;
                }
                pins.add(app.key);
            }
            storePins();
        }
        refreshDesktopIcons();
        refreshRecentTray();
        filterApps();
    }

    private void refreshDesktopIcons() {
        desktopGrid.removeAllViews();
        int count = 0;
        for (AppEntry app : apps) {
            if (pins.contains(app.key)) {
                AppTile tile = new AppTile(true);
                tile.bind(app);
                GridLayout.LayoutParams params = new GridLayout.LayoutParams();
                params.width = dp(92);
                params.height = GridLayout.LayoutParams.WRAP_CONTENT;
                params.rightMargin = dp(8);
                params.bottomMargin = dp(8);
                desktopGrid.addView(tile, params);
                if (++count >= 10) {
                    break;
                }
            }
        }
    }

    private void refreshRecentTray() {
        if (recentTray == null) {
            return;
        }
        recentTray.removeAllViews();
        int shown = 0;
        for (String key : recentApps) {
            AppEntry app = findAppByKey(key);
            if (app == null) {
                continue;
            }
            ImageView icon = new ImageView(this);
            icon.setContentDescription(app.label);
            int size = dp(34);
            int pad = dp(3);
            icon.setPadding(pad, pad, pad, pad);
            StateListDrawable bg = new StateListDrawable();
            bg.addState(new int[]{android.R.attr.state_pressed},
                    Screen.surface(this, 0x50f2cb8d, AMBER, 10));
            bg.addState(new int[]{android.R.attr.state_focused},
                    Screen.surface(this, 0x30f2cb8d, Color.WHITE, 10));
            bg.addState(new int[]{}, Screen.surface(this, Color.TRANSPARENT, 0, 10));
            icon.setBackground(bg);
            icon.setOnClickListener(view -> openApp(app));
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(size, size);
            params.leftMargin = dp(4);
            params.rightMargin = dp(4);
            recentTray.addView(icon, params);
            loadIconInto(app, icon);
            if (++shown >= 6) {
                break;
            }
        }
    }

    private AppEntry findAppByKey(String key) {
        for (AppEntry app : apps) {
            if (app.key.equals(key)) {
                return app;
            }
        }
        return null;
    }

    private void showPinMenu(View anchor, AppEntry app) {
        PopupMenu menu = new PopupMenu(this, anchor);
        menu.getMenu().add(pins.contains(app.key) ? R.string.unpin_app : R.string.pin_app);
        menu.setOnMenuItemClickListener(item -> {
            if (!pins.remove(app.key)) {
                pins.add(app.key);
            }
            storePins();
            refreshDesktopIcons();
            filterApps();
            return true;
        });
        menu.show();
    }

    private void storePins() {
        preferences.edit().putStringSet("pins", new HashSet<>(pins)).apply();
    }

    private void filterApps() {
        search.removeCallbacks(pendingFilter);
        String query = search.getText().toString().trim().toLowerCase(Locale.ROOT);
        adapter.setNotifyOnChange(false);
        adapter.clear();
        List<AppEntry> matches = new ArrayList<>();
        for (AppEntry app : apps) {
            boolean included = activeTab == TAB_ALL
                    || (activeTab == TAB_PINNED && pins.contains(app.key))
                    || (activeTab == TAB_RECENT && recentApps.contains(app.key));
            if (included && app.searchLabel.contains(query)) {
                matches.add(app);
            }
        }
        if (activeTab == TAB_RECENT) {
            matches.sort(Comparator.comparingInt(app -> recentApps.indexOf(app.key)));
        }
        adapter.addAll(matches);
        if (wideDrawerColumns > 0) {
            int rows = Math.max(2, (matches.size() + wideDrawerColumns - 1) / wideDrawerColumns);
            int height = Math.min(wideDrawerMaxHeight, dp(138 + 92 * rows));
            ViewGroup.LayoutParams size = drawer.getLayoutParams();
            if (size.height != height) {
                size.height = height;
                drawer.setLayoutParams(size);
            }
        }
        empty.setText(!catalogReady ? R.string.loading_apps
                : !query.isEmpty() ? R.string.no_search_results
                : activeTab == TAB_RECENT ? R.string.recent_empty
                : activeTab == TAB_PINNED ? R.string.pinned_empty : R.string.apps_empty);
        adapter.notifyDataSetChanged();
    }

    private void openApp(AppEntry app) {
        if (!checkPlacement()) {
            return;
        }
        ComponentName component = new ComponentName(app.resolveInfo.activityInfo.packageName,
                app.resolveInfo.activityInfo.name);
        if (SecondaryDisplays.openApp(this, targetDisplayId(), component,
                lightMode, monitorSettings.preferFreeform())) {
            recentApps.remove(app.key);
            recentApps.add(0, app.key);
            if (recentApps.size() > 12) {
                recentApps.remove(recentApps.size() - 1);
            }
            preferences.edit().putString("recent_apps", TextUtils.join("\n", recentApps)).apply();
            refreshRecentTray();
            setDrawerVisible(false, false);
            setControlCenterVisible(false);
            DesktopControlService control = DesktopControlService.current();
            if (control != null) {
                control.showWindowControls(targetDisplayId());
            }
        } else {
            Toast.makeText(this, getString(R.string.app_launch_failed, app.label),
                    Toast.LENGTH_LONG).show();
        }
    }

    private int contentWidth(int maximum) {
        int available = getResources().getConfiguration().screenWidthDp - 40;
        return Math.min(maximum, Math.max(1, (int) (available / interfaceScale)));
    }

    private int dp(int units) {
        return Screen.dp(this, Math.round(units * interfaceScale));
    }

    private void loadIconInto(AppEntry app, ImageView targetView) {
        Bitmap cached = icons.get(app.key);
        if (cached != null) {
            targetView.setImageBitmap(cached);
            return;
        }
        targetView.setTag(app.key);
        targetView.setImageResource(android.R.drawable.sym_def_app_icon);
        List<WeakReference<ImageView>> waiting = pendingIcons.get(app);
        if (waiting != null) {
            waiting.add(new WeakReference<>(targetView));
            return;
        }
        waiting = new ArrayList<>();
        waiting.add(new WeakReference<>(targetView));
        pendingIcons.put(app, waiting);
        int iconSize = Math.min(96, dp(48));
        assets.execute(() -> {
            Bitmap result = renderIcon(app, iconSize);
            runOnUiThread(() -> {
                List<WeakReference<ImageView>> ready = pendingIcons.remove(app);
                if (ready == null || result == null || !apps.contains(app) || isDestroyed()) {
                    return;
                }
                icons.put(app.key, result);
                for (WeakReference<ImageView> reference : ready) {
                    ImageView target = reference.get();
                    if (target != null && app.key.equals(target.getTag())) {
                        target.setImageBitmap(result);
                    }
                }
            });
        });
    }

    private Bitmap renderIcon(AppEntry app, int size) {
        try {
            Drawable icon = app.resolveInfo.loadIcon(getPackageManager()).mutate();
            Bitmap bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
            icon.setBounds(0, 0, size, size);
            icon.draw(new Canvas(bitmap));
            return bitmap;
        } catch (RuntimeException packageChanged) {
            return null;
        }
    }

    private static final class AppEntry {
        private final ResolveInfo resolveInfo;
        private final String label;
        private final String searchLabel;
        private final String key;

        AppEntry(ResolveInfo resolveInfo, String label) {
            this.resolveInfo = resolveInfo;
            this.label = label;
            this.searchLabel = label.toLowerCase(Locale.ROOT);
            this.key = resolveInfo.activityInfo.packageName + "/" + resolveInfo.activityInfo.name;
        }
    }

    private final class AppTile extends LinearLayout {
        private final ImageView icon;
        private final TextView label;

        AppTile(boolean desktopStyle) {
            super(WorkspaceActivity.this);
            setOrientation(VERTICAL);
            setGravity(Gravity.CENTER);
            int padding = dp(desktopStyle ? 8 : 6);
            setPadding(padding, padding, padding, padding);
            setMinimumHeight(dp(desktopStyle ? 84 : 87));

            if (desktopStyle) {
                StateListDrawable bg = new StateListDrawable();
                bg.addState(new int[]{android.R.attr.state_pressed},
                        Screen.surface(getContext(), 0x45f2cb8d, AMBER, 14));
                bg.addState(new int[]{android.R.attr.state_focused},
                        Screen.surface(getContext(), 0x25f2cb8d, Color.WHITE, 14));
                bg.addState(new int[]{}, Screen.surface(getContext(), Color.TRANSPARENT, 0, 14));
                setBackground(bg);
            }

            icon = new ImageView(getContext());
            icon.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
            int iconSize = dp(desktopStyle ? 42 : 40);
            addView(icon, new LayoutParams(iconSize, iconSize));

            label = new TextView(getContext());
            label.setGravity(Gravity.CENTER);
            label.setTextColor(IVORY);
            label.setTextSize(12 * interfaceScale);
            label.setMaxLines(2);
            label.setEllipsize(TextUtils.TruncateAt.END);
            label.setPadding(0, dp(4), 0, 0);
            if (desktopStyle && !lightMode) {
                label.setShadowLayer(4f, 0f, 1.5f, 0xcc000000);
            }
            addView(label, new LayoutParams(-1, -2));
        }

        void bind(AppEntry app) {
            label.setText(app.label);
            loadIconInto(app, icon);
            setOnClickListener(view -> openApp(app));
            setOnLongClickListener(view -> {
                showPinMenu(view, app);
                return true;
            });
            setOnContextClickListener(view -> {
                showPinMenu(view, app);
                return true;
            });
        }
    }
}
