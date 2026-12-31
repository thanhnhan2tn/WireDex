package io.github.thanhnhan2tn.wireddesktop;

import android.app.Activity;
import android.content.Context;
import android.graphics.Insets;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.view.WindowInsets;
import android.widget.LinearLayout;
import android.widget.TextView;

final class Screen {
    private Screen() {}

    static int dp(Context context, int units) {
        return Math.round(units * context.getResources().getDisplayMetrics().density);
    }

    @SuppressWarnings("deprecation")
    static LinearLayout panel(Activity activity) {
        LinearLayout panel = new LinearLayout(activity);
        panel.setOrientation(LinearLayout.VERTICAL);
        int padding = dp(activity, 20);
        panel.setPadding(padding, padding, padding, padding);

        if (Build.VERSION.SDK_INT >= 30) {
            activity.getWindow().setDecorFitsSystemWindows(false);
            panel.setOnApplyWindowInsetsListener((view, windowInsets) -> {
                Insets insets = windowInsets.getInsets(WindowInsets.Type.systemBars()
                        | WindowInsets.Type.displayCutout() | WindowInsets.Type.ime());
                view.setPadding(padding + insets.left, padding + insets.top,
                        padding + insets.right, padding + insets.bottom);
                return WindowInsets.CONSUMED;
            });
        }
        return panel;
    }

    static TextView text(Context context, int resource, int size) {
        TextView view = new TextView(context);
        view.setText(resource);
        view.setTextSize(size);
        return view;
    }

    static GradientDrawable surface(Context context, int fill, int border, int radius) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(fill);
        shape.setCornerRadius(dp(context, radius));
        if (border != 0) {
            shape.setStroke(dp(context, 1), border);
        }
        return shape;
    }
}
