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
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.hardware.display.DisplayManager;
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
import android.widget.GridView;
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
    private static final int OUTLINE = 0x60d4cab0;

    private final List<AppEntry> apps = new ArrayList<>();
    private final Set<String> pins = new HashSet<>();
    private final ExecutorService assets = Executors.newSingleThreadExecutor();
    private final LruCache<String, Bitmap> icons = new LruCache<String, Bitmap>(1024 * 1024) {
        @Override
        protected int sizeOf(String key, Bitmap bitmap) {
            return bitmap.getByteCount();
        }
    };
    private final Map<AppEntry, List<WeakReference<AppTile>>> pendingIcons = new HashMap<>();
    private final Runnable pendingFilter = this::filterApps;
    private final SharedPreferences.OnSharedPreferenceChangeListener profileChanged =
            (preferences, key) -> {
                if (MonitorSettings.LIGHT_MODE.equals(key)) {
                    applyDisplayProfile();
                }
            };
    private final BroadcastReceiver packageChanged = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            loadApps();
        }
    };
    private DisplayManager displays;
    private SharedPreferences preferences;
    private MonitorSettings monitorSettings;
    private FrameLayout root;
    private ImageView wallpaper;
    private View shading;
    private LinearLayout homeShelf;
    private LinearLayout homePins;
    private LinearLayout drawer;
    private Button appsButton;
    private Button filterButton;
    private EditText search;
    private TextView empty;
    private TextView monitor;
    private ArrayAdapter<AppEntry> adapter;
    private boolean pinnedOnly;
    private boolean lightMode;
    private boolean catalogReady;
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
        pins.addAll(preferences.getStringSet("pins", new HashSet<>()));

        root = new FrameLayout(this);
        wallpaper = new ImageView(this);
        wallpaper.setScaleType(ImageView.ScaleType.CENTER_CROP);
        wallpaper.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        root.addView(wallpaper, new FrameLayout.LayoutParams(-1, -1));
        shading = new View(this);
        shading.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0x99091317, 0x20091317, 0xb0091317}));
        root.addView(shading, new FrameLayout.LayoutParams(-1, -1));

        LinearLayout panel = Screen.panel(this);
        panel.setFocusableInTouchMode(true);
        root.addView(panel, new FrameLayout.LayoutParams(-1, -1));
        setContentView(root);
        getWindow().setBackgroundDrawable(null);
        panel.addView(createHeader());

        FrameLayout body = new FrameLayout(this);
        LinearLayout.LayoutParams bodySize = new LinearLayout.LayoutParams(-1, 0, 1);
        bodySize.topMargin = dp(16);
        bodySize.bottomMargin = dp(12);
        panel.addView(body, bodySize);
        addPinnedArea(body);
        addDrawer(body, state);
        panel.addView(createDock());
        applyDisplayProfile();
        monitorSettings.addListener(profileChanged);
        IntentFilter changes = new IntentFilter(Intent.ACTION_PACKAGE_ADDED);
        changes.addAction(Intent.ACTION_PACKAGE_REMOVED);
        changes.addAction(Intent.ACTION_PACKAGE_CHANGED);
        changes.addDataScheme("package");
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(packageChanged, changes, Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(packageChanged, changes);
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
            root.setBackgroundColor(0xff102326);
            wallpaper.setImageDrawable(null);
        } else if (wallpaper.getDrawable() == null) {
            wallpaper.setImageResource(R.drawable.desktop_wallpaper);
        }
        homeShelf.setBackground(Screen.surface(this, lightMode ? 0xff1a2c2c : 0xc41a2c2c,
                OUTLINE, 17));
        drawer.setBackground(Screen.surface(this, lightMode ? 0xff172627 : 0xf2172627,
                OUTLINE, 22));
    }

    @SuppressWarnings("deprecation")
    private void enterImmersive() {
        if (MonitorSettings.needsDockCompatibility()) {
            return;
        }
        if (Build.VERSION.SDK_INT >= 30) {
            WindowInsetsController controls = getWindow().getInsetsController();
            if (controls != null) {
                controls.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
                controls.hide(WindowInsets.Type.systemBars());
            }
        } else {
            getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
        }
    }

    private LinearLayout createHeader() {
        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout identity = new LinearLayout(this);
        identity.setOrientation(LinearLayout.VERTICAL);
        TextView title = Screen.text(this, R.string.app_name, 27);
        title.setTextColor(IVORY);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        title.setAccessibilityHeading(true);
        identity.addView(title);
        monitor = new TextView(this);
        monitor.setTextColor(MUTED);
        monitor.setTextSize(13);
        monitor.setMaxLines(1);
        monitor.setEllipsize(TextUtils.TruncateAt.END);
        identity.addView(monitor);
        updateMonitorLabel();
        header.addView(identity, new LinearLayout.LayoutParams(0, -2, 1));

        LinearLayout time = new LinearLayout(this);
        time.setOrientation(LinearLayout.VERTICAL);
        time.setGravity(Gravity.END);
        TextClock clock = new TextClock(this);
        clock.setTextColor(IVORY);
        clock.setTextSize(27);
        clock.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
        time.addView(clock);
        TextClock date = new TextClock(this);
        String format = android.text.format.DateFormat.getBestDateTimePattern(
                Locale.getDefault(), "EEE MMM d");
        date.setFormat12Hour(format);
        date.setFormat24Hour(format);
        date.setTextSize(13);
        date.setTextColor(MUTED);
        time.addView(date);
        header.addView(time);
        appsButton = action(R.string.all_apps, true);
        appsButton.setContentDescription(getString(R.string.apps_on_monitor));
        appsButton.setOnClickListener(view -> setDrawerVisible(drawer.getVisibility() != View.VISIBLE, false));
        LinearLayout.LayoutParams appsSize = new LinearLayout.LayoutParams(-2, -2);
        appsSize.setMarginStart(dp(14));
        header.addView(appsButton, appsSize);
        return header;
    }

    private void updateMonitorLabel() {
        Display display = displays.getDisplay(targetDisplayId());
        if (display != null) {
            Display.Mode mode = display.getMode();
            monitor.setText(getString(R.string.display_status, display.getName(),
                    mode.getPhysicalWidth(), mode.getPhysicalHeight(), mode.getRefreshRate()));
        }
    }

    private void addPinnedArea(FrameLayout body) {
        LinearLayout shelf = new LinearLayout(this);
        homeShelf = shelf;
        shelf.setOrientation(LinearLayout.VERTICAL);
        shelf.setPadding(dp(14), dp(10), dp(14), dp(12));
        FrameLayout.LayoutParams shelfSize = new FrameLayout.LayoutParams(
                dp(contentWidth(462)), -2, Gravity.TOP | Gravity.START);
        shelfSize.topMargin = dp(9);
        body.addView(shelf, shelfSize);

        TextView label = Screen.text(this, R.string.pinned_apps, 14);
        label.setTextColor(AMBER);
        label.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        shelf.addView(label);
        homePins = new LinearLayout(this);
        homePins.setPadding(0, dp(5), 0, 0);
        shelf.addView(homePins);
    }

    private void addDrawer(FrameLayout body, Bundle state) {
        drawer = new LinearLayout(this);
        drawer.setOrientation(LinearLayout.VERTICAL);
        drawer.setPadding(dp(15), dp(13), dp(15), dp(13));
        FrameLayout.LayoutParams drawerSize = new FrameLayout.LayoutParams(
                dp(contentWidth(940)), -1, Gravity.END | Gravity.BOTTOM);
        body.addView(drawer, drawerSize);

        LinearLayout heading = new LinearLayout(this);
        heading.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = Screen.text(this, R.string.all_apps, 24);
        title.setTextColor(IVORY);
        title.setAccessibilityHeading(true);
        heading.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
        filterButton = action(R.string.show_pinned_only, false);
        filterButton.setOnClickListener(view -> {
            pinnedOnly = !pinnedOnly;
            updateFilter();
        });
        heading.addView(filterButton);
        drawer.addView(heading);

        search = new EditText(this);
        search.setSingleLine(true);
        search.setTextColor(IVORY);
        search.setHintTextColor(MUTED);
        search.setHint(R.string.search_apps);
        search.setTextSize(16);
        search.setMinHeight(dp(46));
        search.setPadding(dp(14), 0, dp(14), 0);
        search.setBackground(Screen.surface(this, 0xff243b3a, OUTLINE, 12));
        search.setInputType(android.text.InputType.TYPE_CLASS_TEXT
                | android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        if (state != null) {
            search.setText(state.getString("search", ""));
            pinnedOnly = state.getBoolean("pinnedOnly");
        }
        LinearLayout.LayoutParams searchSize = new LinearLayout.LayoutParams(-1, -2);
        searchSize.topMargin = dp(8);
        searchSize.bottomMargin = dp(10);
        drawer.addView(search, searchSize);

        GridView grid = new GridView(this);
        grid.setNumColumns(GridView.AUTO_FIT);
        grid.setColumnWidth(dp(104));
        grid.setHorizontalSpacing(dp(5));
        grid.setVerticalSpacing(dp(5));
        grid.setStretchMode(GridView.STRETCH_COLUMN_WIDTH);
        grid.setDrawSelectorOnTop(true);
        StateListDrawable selection = new StateListDrawable();
        selection.addState(new int[]{android.R.attr.state_pressed},
                Screen.surface(this, 0x4df2cb8d, AMBER, 13));
        selection.addState(new int[]{android.R.attr.state_focused},
                Screen.surface(this, 0x24f2cb8d, AMBER, 13));
        selection.addState(new int[]{}, Screen.surface(this, Color.TRANSPARENT, 0, 13));
        grid.setSelector(selection);
        drawer.addView(grid, new LinearLayout.LayoutParams(-1, 0, 1));
        empty = Screen.text(this, R.string.apps_empty, 16);
        empty.setTextColor(MUTED);
        empty.setPadding(dp(4), dp(14), dp(4), dp(10));
        drawer.addView(empty);
        grid.setEmptyView(empty);

        adapter = new ArrayAdapter<AppEntry>(this, 0) {
            @Override
            public View getView(int position, View recycled, ViewGroup parent) {
                AppTile tile = recycled instanceof AppTile ? (AppTile) recycled : new AppTile();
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
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                search.removeCallbacks(pendingFilter);
                search.postDelayed(pendingFilter, 65);
            }
            @Override
            public void afterTextChanged(Editable text) {}
        });
        updateFilter();
    }

    private LinearLayout createDock() {
        LinearLayout dock = new LinearLayout(this);
        dock.setGravity(Gravity.CENTER_VERTICAL);
        Button close = action(R.string.close_workspace, false);
        close.setOnClickListener(view -> finishAndRemoveTask());
        dock.addView(close);
        return dock;
    }

    private Button action(int label, boolean accent) {
        Button button = new Button(this);
        button.setAllCaps(false);
        button.setText(label);
        button.setTextColor(accent ? 0xff272217 : IVORY);
        button.setPadding(dp(12), 0, dp(12), 0);
        button.setMinHeight(dp(44));
        button.setMinimumHeight(dp(44));
        button.setMinWidth(dp(48));
        button.setMinimumWidth(dp(48));
        StateListDrawable states = new StateListDrawable();
        states.addState(new int[]{android.R.attr.state_pressed},
                Screen.surface(this, accent ? 0xffe3b978 : 0xff455750, AMBER, 11));
        states.addState(new int[]{android.R.attr.state_focused},
                Screen.surface(this, accent ? 0xfff7daac : 0xff2d443f, Color.WHITE, 11));
        states.addState(new int[]{},
                Screen.surface(this, accent ? AMBER : 0xe4213431, accent ? 0 : OUTLINE, 11));
        button.setBackground(states);
        return button;
    }

    private void setDrawerVisible(boolean show, boolean focusSearch) {
        drawer.setVisibility(show ? View.VISIBLE : View.INVISIBLE);
        homeShelf.setVisibility(show ? View.INVISIBLE : View.VISIBLE);
        if (show && focusSearch) {
            search.requestFocus();
        } else if (!show) {
            getSystemService(InputMethodManager.class).hideSoftInputFromWindow(search.getWindowToken(), 0);
            appsButton.requestFocus();
        }
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (event.getAction() == KeyEvent.ACTION_DOWN && drawer != null) {
            if (event.getKeyCode() == KeyEvent.KEYCODE_F && event.isCtrlPressed()) {
                setDrawerVisible(true, true);
                return true;
            }
            if (event.getKeyCode() == KeyEvent.KEYCODE_ESCAPE && drawer.getVisibility() == View.VISIBLE) {
                setDrawerVisible(false, false);
                return true;
            }
        }
        return super.dispatchKeyEvent(event);
    }

    @Override
    public void onBackPressed() {
        back();
    }

    private void back() {
        if (drawer != null && drawer.getVisibility() == View.VISIBLE) {
            setDrawerVisible(false, false);
        } else {
            finishAndRemoveTask();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (adapter != null && checkPlacement()) {
            DesktopControlService control = DesktopControlService.current();
            if (control != null) {
                control.noteWorkspaceOpened(targetDisplayId());
            }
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
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if (monitor != null) {
            updateMonitorLabel();
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        if (search != null) {
            state.putString("search", search.getText().toString());
            state.putBoolean("drawer", drawer.getVisibility() == View.VISIBLE);
            state.putBoolean("pinnedOnly", pinnedOnly);
        }
    }

    @Override
    protected void onDestroy() {
        displays.unregisterDisplayListener(this);
        if (monitorSettings != null) {
            monitorSettings.removeListener(profileChanged);
            unregisterReceiver(packageChanged);
            search.removeCallbacks(pendingFilter);
        }
        assets.shutdownNow();
        pendingIcons.clear();
        icons.evictAll();
        super.onDestroy();
    }

    @Override
    public void onDisplayAdded(int displayId) {}

    @Override
    public void onDisplayRemoved(int displayId) {
        if (displayId == targetDisplayId()) {
            finishAndRemoveTask();
        }
    }

    @Override
    public void onDisplayChanged(int displayId) {
        if (displayId == targetDisplayId() && checkPlacement() && monitor != null) {
            updateMonitorLabel();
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
            Intent launcherIntent = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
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
                if (pins.size() >= 4) {
                    break;
                }
                pins.add(app.key);
            }
            storePins();
        }
        refreshPinnedArea();
        filterApps();
    }

    private void refreshPinnedArea() {
        homePins.removeAllViews();
        int capacity = Math.max(1, contentWidth(462) / 88);
        for (AppEntry app : apps) {
            if (pins.contains(app.key)) {
                AppTile tile = new AppTile();
                tile.bind(app);
                homePins.addView(tile, new LinearLayout.LayoutParams(0, -2, 1));
                if (--capacity == 0) {
                    break;
                }
            }
        }
        if (homePins.getChildCount() == 0) {
            TextView noPins = Screen.text(this, R.string.pinned_empty, 15);
            noPins.setTextColor(MUTED);
            homePins.addView(noPins);
        }
    }

    private void showPinMenu(View anchor, AppEntry app) {
        PopupMenu menu = new PopupMenu(this, anchor);
        menu.getMenu().add(pins.contains(app.key) ? R.string.unpin_app : R.string.pin_app);
        menu.setOnMenuItemClickListener(item -> {
            if (!pins.remove(app.key)) {
                pins.add(app.key);
            }
            storePins();
            refreshPinnedArea();
            filterApps();
            return true;
        });
        menu.show();
    }

    private void storePins() {
        preferences.edit().putStringSet("pins", new HashSet<>(pins)).apply();
    }

    private void updateFilter() {
        filterButton.setText(pinnedOnly ? R.string.show_all_apps : R.string.show_pinned_only);
        filterApps();
    }

    private void filterApps() {
        search.removeCallbacks(pendingFilter);
        String query = search.getText().toString().trim().toLowerCase(Locale.ROOT);
        adapter.setNotifyOnChange(false);
        adapter.clear();
        for (AppEntry app : apps) {
            if ((!pinnedOnly || pins.contains(app.key))
                    && app.searchLabel.contains(query)) {
                adapter.add(app);
            }
        }
        empty.setText(!catalogReady ? R.string.loading_apps
                : !query.isEmpty() ? R.string.no_search_results
                : pinnedOnly ? R.string.pinned_empty : R.string.apps_empty);
        adapter.notifyDataSetChanged();
    }

    private void openApp(AppEntry app) {
        if (!checkPlacement()) {
            return;
        }
        ComponentName component = new ComponentName(app.resolveInfo.activityInfo.packageName,
                app.resolveInfo.activityInfo.name);
        if (SecondaryDisplays.openApp(this, targetDisplayId(), component, lightMode)) {
            setDrawerVisible(false, false);
        } else {
            Toast.makeText(this, getString(R.string.app_launch_failed, app.label), Toast.LENGTH_LONG).show();
        }
    }

    private int contentWidth(int maximum) {
        return Math.min(maximum, Math.max(112, getResources().getConfiguration().screenWidthDp - 40));
    }

    private int dp(int units) {
        return Screen.dp(this, units);
    }

    private void loadIcon(AppEntry app, AppTile tile) {
        Bitmap cached = icons.get(app.key);
        if (cached != null) {
            tile.icon.setImageBitmap(cached);
            return;
        }

        tile.icon.setImageResource(android.R.drawable.sym_def_app_icon);
        List<WeakReference<AppTile>> waiting = pendingIcons.get(app);
        if (waiting != null) {
            waiting.add(new WeakReference<>(tile));
            return;
        }
        waiting = new ArrayList<>();
        waiting.add(new WeakReference<>(tile));
        pendingIcons.put(app, waiting);
        int iconSize = Math.min(96, dp(48));
        assets.execute(() -> {
            Bitmap result = renderIcon(app, iconSize);
            runOnUiThread(() -> {
                List<WeakReference<AppTile>> ready = pendingIcons.remove(app);
                if (ready == null || result == null || !apps.contains(app) || isDestroyed()) {
                    return;
                }
                icons.put(app.key, result);
                for (WeakReference<AppTile> reference : ready) {
                    AppTile target = reference.get();
                    if (target != null && target.boundApp == app) {
                        target.icon.setImageBitmap(result);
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
        private AppEntry boundApp;

        AppTile() {
            super(WorkspaceActivity.this);
            setOrientation(VERTICAL);
            setGravity(Gravity.CENTER);
            int padding = dp(6);
            setPadding(padding, padding, padding, padding);
            setMinimumHeight(dp(87));

            icon = new ImageView(getContext());
            icon.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
            int iconSize = dp(39);
            addView(icon, new LayoutParams(iconSize, iconSize));
            label = new TextView(getContext());
            label.setGravity(Gravity.CENTER);
            label.setTextColor(IVORY);
            label.setTextSize(13);
            label.setMaxLines(2);
            label.setEllipsize(TextUtils.TruncateAt.END);
            label.setPadding(0, dp(4), 0, 0);
            addView(label, new LayoutParams(-1, -2));
        }

        void bind(AppEntry app) {
            boundApp = app;
            label.setText(app.label);
            loadIcon(app, this);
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
