package io.github.thanhnhan2tn.wireddesktop;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.hardware.display.DisplayManager;
import android.os.Bundle;
import android.view.Display;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.ViewConfiguration;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public final class TouchpadActivity extends Activity implements DisplayManager.DisplayListener {
    private int displayId;
    private DisplayManager displays;
    private DesktopControlService control;
    private MouseConnection mouse;
    private TextView guide;
    private Button mouseButton;
    private FrameLayout pad;
    private float downX;
    private float downY;
    private float previousX;
    private float previousY;
    private float scrollX;
    private float scrollY;
    private boolean twoFingers;
    private boolean moved;
    private boolean ignore;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        displayId = getIntent().getIntExtra(WorkspaceActivity.EXTRA_DISPLAY_ID, Display.INVALID_DISPLAY);
        displays = getSystemService(DisplayManager.class);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        LinearLayout content = Screen.panel(this);
        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = Screen.text(this, R.string.open_touchpad, 26);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        title.setAccessibilityHeading(true);
        header.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
        mouseButton = new Button(this);
        mouseButton.setAllCaps(false);
        mouseButton.setText(R.string.connect_mouse);
        mouseButton.setOnClickListener(view -> connectMouse());
        header.addView(mouseButton);
        Button done = new Button(this);
        done.setAllCaps(false);
        done.setText(R.string.done);
        done.setOnClickListener(view -> finish());
        header.addView(done);
        content.addView(header);

        pad = new FrameLayout(this);
        pad.setFocusable(true);
        pad.setClickable(true);
        pad.setContentDescription(getString(R.string.open_touchpad));
        pad.setBackground(Screen.surface(this, 0xff1b3136, 0xff5b6b63, 24));
        pad.setOnClickListener(view -> {
            if (control != null) {
                control.click();
            }
        });
        pad.setOnTouchListener((view, event) -> handleTouch(event));
        guide = Screen.text(this, R.string.touchpad_gestures, 16);
        guide.setTextColor(Color.rgb(221, 232, 222));
        guide.setGravity(Gravity.CENTER);
        int inset = Screen.dp(this, 16);
        guide.setPadding(inset, inset, inset, inset);
        pad.addView(guide, new FrameLayout.LayoutParams(-1, -2, Gravity.CENTER));
        LinearLayout.LayoutParams padSize = new LinearLayout.LayoutParams(-1, 0, 1);
        padSize.topMargin = Screen.dp(this, 12);
        content.addView(pad, padSize);
        setContentView(content);
        mouse = new MouseConnection(this, this::mouseChanged);
    }

    @Override
    protected void onStart() {
        super.onStart();
        displays.registerDisplayListener(this, null);
        control = DesktopControlService.current();
        if (control == null || SecondaryDisplays.activityDisplayId(this) != Display.DEFAULT_DISPLAY
                || !control.beginTouchpad(displayId)) {
            Toast.makeText(this, R.string.touchpad_unavailable, Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        mouse.start();
    }

    @Override
    protected void onStop() {
        displays.unregisterDisplayListener(this);
        mouse.stop();
        if (control != null) {
            control.endTouchpad();
        }
        super.onStop();
    }

    private void connectMouse() {
        if (mouse.request()) {
            return;
        }
        Intent shizuku = getPackageManager().getLaunchIntentForPackage("moe.shizuku.privileged.api");
        if (shizuku != null) {
            startActivity(shizuku);
        } else {
            Toast.makeText(this, R.string.mouse_requires_shizuku, Toast.LENGTH_LONG).show();
        }
    }

    private void mouseChanged(IExternalMouse externalMouse) {
        if (control != null) {
            control.useMouse(externalMouse);
        }
        mouseButton.setVisibility(externalMouse == null ? android.view.View.VISIBLE : android.view.View.GONE);
        guide.setText(externalMouse == null ? R.string.touchpad_gestures : R.string.mouse_gestures);
    }

    @Override
    public void onDisplayAdded(int id) {}

    @Override
    public void onDisplayRemoved(int id) {
        if (id == displayId) {
            finish();
        }
    }

    @Override
    public void onDisplayChanged(int id) {
        if (id == displayId && !SecondaryDisplays.isAvailable(displays.getDisplay(id))) {
            finish();
        }
    }

    private boolean handleTouch(MotionEvent event) {
        if (control == null || pad.getWidth() == 0 || pad.getHeight() == 0) {
            return true;
        }
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                twoFingers = false;
                moved = false;
                ignore = false;
                setOrigin(event.getX(), event.getY());
                break;
            case MotionEvent.ACTION_POINTER_DOWN:
                if (event.getPointerCount() == 2 && !twoFingers) {
                    twoFingers = true;
                    setOrigin(midX(event), midY(event));
                } else {
                    ignore = true;
                }
                break;
            case MotionEvent.ACTION_MOVE:
                if (!ignore && (!twoFingers || event.getPointerCount() == 2)) {
                    updateGesture(twoFingers ? midX(event) : event.getX(),
                            twoFingers ? midY(event) : event.getY());
                }
                break;
            case MotionEvent.ACTION_UP:
                if (!ignore && !moved && event.getEventTime() - event.getDownTime() < 450) {
                    if (twoFingers) {
                        control.contextPress();
                    } else {
                        pad.performClick();
                    }
                }
                break;
            default:
                break;
        }
        return true;
    }

    private void setOrigin(float x, float y) {
        previousX = downX = x;
        previousY = downY = y;
        scrollX = scrollY = 0;
    }

    private void updateGesture(float x, float y) {
        int slop = ViewConfiguration.get(this).getScaledTouchSlop();
        moved |= Math.hypot(x - downX, y - downY) >= slop;
        if (!moved) {
            return;
        }
        float deltaX = (x - previousX) / pad.getWidth();
        float deltaY = (y - previousY) / pad.getHeight();
        if (twoFingers) {
            scrollX += deltaX;
            scrollY += deltaY;
            if (Math.hypot(scrollX, scrollY) >= 0.025 && control.scroll(scrollX, scrollY)) {
                scrollX = scrollY = 0;
            }
        } else {
            control.movePointer(deltaX * 1.2f, deltaY * 1.2f);
        }
        previousX = x;
        previousY = y;
    }

    private static float midX(MotionEvent event) { return (event.getX(0) + event.getX(1)) * 0.5f; }
    private static float midY(MotionEvent event) { return (event.getY(0) + event.getY(1)) * 0.5f; }
}
