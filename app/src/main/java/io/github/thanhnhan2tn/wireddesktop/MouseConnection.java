package io.github.thanhnhan2tn.wireddesktop;

import android.content.ComponentName;
import android.content.Context;
import android.content.ServiceConnection;
import android.content.pm.PackageManager;
import android.os.IBinder;
import android.os.RemoteException;
import java.util.function.Consumer;
import rikka.shizuku.Shizuku;

final class MouseConnection implements ServiceConnection {
    private static final int PERMISSION_REQUEST = 27;
    private final Shizuku.UserServiceArgs args;
    private final Consumer<IExternalMouse> changed;
    private final Shizuku.OnBinderReceivedListener received = this::bindIfAuthorized;
    private final Shizuku.OnBinderDeadListener dead = this::clear;
    private final Shizuku.OnRequestPermissionResultListener permission = (request, result) -> {
        if (request == PERMISSION_REQUEST && result == PackageManager.PERMISSION_GRANTED) {
            bindIfAuthorized();
        }
    };
    private boolean started;
    private boolean bound;

    MouseConnection(Context context, Consumer<IExternalMouse> changed) {
        this.changed = changed;
        args = new Shizuku.UserServiceArgs(new ComponentName(context, ExternalMouseService.class))
                .processNameSuffix("desktop_mouse")
                .daemon(false)
                .version(2);
    }

    void start() {
        started = true;
        Shizuku.addBinderDeadListener(dead);
        Shizuku.addRequestPermissionResultListener(permission);
        Shizuku.addBinderReceivedListenerSticky(received);
    }

    void stop() {
        started = false;
        Shizuku.removeBinderReceivedListener(received);
        Shizuku.removeBinderDeadListener(dead);
        Shizuku.removeRequestPermissionResultListener(permission);
        if (bound && Shizuku.pingBinder()) {
            try {
                Shizuku.unbindUserService(args, this, true);
            } catch (IllegalStateException | SecurityException ignored) {
                // The server may disconnect between ping and unbind.
            }
        }
        clear();
    }

    boolean request() {
        if (!Shizuku.pingBinder() || Shizuku.isPreV11()) {
            return false;
        }
        try {
            if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
                bindIfAuthorized();
            } else {
                Shizuku.requestPermission(PERMISSION_REQUEST);
            }
            return true;
        } catch (IllegalStateException | SecurityException error) {
            return false;
        }
    }

    private void bindIfAuthorized() {
        if (!started || bound || !Shizuku.pingBinder() || Shizuku.isPreV11()) {
            return;
        }
        try {
            if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
                Shizuku.bindUserService(args, this);
                bound = true;
            }
        } catch (IllegalStateException | SecurityException error) {
            clear();
        }
    }

    private void clear() {
        bound = false;
        changed.accept(null);
    }

    @Override
    public void onServiceConnected(ComponentName name, IBinder binder) {
        if (started) {
            IExternalMouse service = IExternalMouse.Stub.asInterface(binder);
            try {
                changed.accept(service.isReady() ? service : null);
            } catch (RemoteException error) {
                changed.accept(null);
            }
        }
    }

    @Override
    public void onServiceDisconnected(ComponentName name) {
        clear();
    }
}
