package io.github.thanhnhan2tn.wireddesktop;

import android.os.Build;
import android.os.SystemClock;
import android.util.Log;
import android.view.Display;
import android.view.InputDevice;
import android.view.InputEvent;
import android.view.MotionEvent;
import java.lang.reflect.Method;

/** The optional Shizuku user service runs with the input permission of the local ADB shell. */
public final class ExternalMouseService extends IExternalMouse.Stub {
    private static final String TAG = "WiredDesktopMouse";
    private Object inputManager;
    private Method injectInput;
    private Method setDisplay;
    private Method setButton;
    private boolean unavailable;

    @Override
    public synchronized boolean rightClick(int displayId, float x, float y) {
        if (!supports(displayId, x, y)) {
            return false;
        }
        int button = MotionEvent.BUTTON_SECONDARY;
        long down = SystemClock.uptimeMillis();
        boolean pressed = send(displayId, x, y, down, MotionEvent.ACTION_DOWN,
                button, 0, 0, 0);
        if (!pressed) {
            return false;
        }
        send(displayId, x, y, down, MotionEvent.ACTION_BUTTON_PRESS, button, button, 0, 0);
        send(displayId, x, y, down, MotionEvent.ACTION_BUTTON_RELEASE, 0, button, 0, 0);
        send(displayId, x, y, down, MotionEvent.ACTION_UP, 0, 0, 0, 0);
        return true;
    }

    @Override
    public synchronized boolean scroll(int displayId, float x, float y, float horizontal,
            float vertical) {
        return supports(displayId, x, y) && Float.isFinite(horizontal) && Float.isFinite(vertical)
                && send(displayId, x, y, SystemClock.uptimeMillis(), MotionEvent.ACTION_SCROLL,
                        0, 0, horizontal, vertical);
    }

    private boolean supports(int displayId, float x, float y) {
        return displayId > Display.DEFAULT_DISPLAY && Float.isFinite(x) && Float.isFinite(y)
                && x >= 0 && y >= 0 && isReady();
    }

    @Override
    public synchronized boolean isReady() {
        if (unavailable) {
            return false;
        }
        if (injectInput != null) {
            return true;
        }
        try {
            String managerName = Build.VERSION.SDK_INT >= 34
                    ? "android.hardware.input.InputManagerGlobal" : "android.hardware.input.InputManager";
            Class<?> manager = Class.forName(managerName);
            inputManager = manager.getMethod("getInstance").invoke(null);
            injectInput = manager.getMethod("injectInputEvent", InputEvent.class, int.class);
            setDisplay = MotionEvent.class.getMethod("setDisplayId", int.class);
            setButton = MotionEvent.class.getMethod("setActionButton", int.class);
            return true;
        } catch (ReflectiveOperationException | RuntimeException error) {
            unavailable = true;
            Log.w(TAG, "The ROM does not expose mouse input to the Shizuku user service", error);
            return false;
        }
    }

    private boolean send(int displayId, float x, float y, long down, int action, int buttons,
            int changedButton, float horizontal, float vertical) {
        MotionEvent.PointerProperties pointer = new MotionEvent.PointerProperties();
        pointer.id = 0;
        pointer.toolType = MotionEvent.TOOL_TYPE_MOUSE;
        MotionEvent.PointerCoords coordinates = new MotionEvent.PointerCoords();
        coordinates.x = x;
        coordinates.y = y;
        coordinates.pressure = buttons == 0 ? 0 : 1;
        coordinates.setAxisValue(MotionEvent.AXIS_HSCROLL, horizontal);
        coordinates.setAxisValue(MotionEvent.AXIS_VSCROLL, vertical);
        MotionEvent event = MotionEvent.obtain(down, SystemClock.uptimeMillis(), action, 1,
                new MotionEvent.PointerProperties[]{pointer},
                new MotionEvent.PointerCoords[]{coordinates},
                0, buttons, 1, 1, 0, 0, InputDevice.SOURCE_MOUSE, 0);
        try {
            setDisplay.invoke(event, displayId);
            if (changedButton != 0) {
                setButton.invoke(event, changedButton);
            }
            return Boolean.TRUE.equals(injectInput.invoke(inputManager, event, 0));
        } catch (ReflectiveOperationException | RuntimeException error) {
            Log.w(TAG, "The ROM rejected the mouse event", error);
            return false;
        } finally {
            event.recycle();
        }
    }

    @Override
    public void destroy() {
        System.exit(0);
    }
}
