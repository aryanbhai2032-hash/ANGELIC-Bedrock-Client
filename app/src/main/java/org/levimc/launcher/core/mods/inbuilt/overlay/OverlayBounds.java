package org.levimc.launcher.core.mods.inbuilt.overlay;

import android.app.Activity;
import android.graphics.Insets;
import android.graphics.Rect;
import android.os.Build;
import android.util.DisplayMetrics;
import android.view.DisplayCutout;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.view.WindowMetrics;

final class OverlayBounds {
    static final class Position {
        final int x;
        final int y;

        Position(int x, int y) {
            this.x = x;
            this.y = y;
        }
    }

    private OverlayBounds() {
    }

    /**
     * Allows HUD controls to move freely across the full display area (0..parentWidth-width,
     * 0..parentHeight-height) without hidden status-bar, nav-bar, or cutout inset barriers.
     */
    static Position clampPosition(Activity activity, View view, int x, int y) {
        return clampPosition(activity, x, y, resolveViewWidth(view), resolveViewHeight(view));
    }

    static Position clampPosition(Activity activity, int x, int y, int width, int height) {
        int parentWidth = resolveParentWidth(activity);
        int parentHeight = resolveParentHeight(activity);
        return clampWithinBounds(x, y, width, height, parentWidth, parentHeight);
    }

    static Position clampWithinBounds(int x, int y, int width, int height, int parentWidth, int parentHeight) {
        int safeParentW = Math.max(1, parentWidth);
        int safeParentH = Math.max(1, parentHeight);
        int safeWidth = Math.max(1, width);
        int safeHeight = Math.max(1, height);
        int maxX = Math.max(0, safeParentW - safeWidth);
        int maxY = Math.max(0, safeParentH - safeHeight);
        return new Position(clamp(x, 0, maxX), clamp(y, 0, maxY));
    }

    /**
     * Safe-inset clamping retained for non-gameplay chrome (such as the HUD editor toolbar)
     * so controls stay clear of display cutouts when auto-positioned.
     */
    static Position clampSafePosition(Activity activity, View view, int x, int y) {
        int parentWidth = resolveParentWidth(activity);
        int parentHeight = resolveParentHeight(activity);
        Rect safe = resolveSafeInsets(activity);
        int safeWidth = Math.max(1, resolveViewWidth(view));
        int safeHeight = Math.max(1, resolveViewHeight(view));
        int minX = Math.max(0, safe.left);
        int minY = Math.max(0, safe.top);
        int maxX = Math.max(minX, parentWidth - safe.right - safeWidth);
        int maxY = Math.max(minY, parentHeight - safe.bottom - safeHeight);
        return new Position(clamp(x, minX, maxX), clamp(y, minY, maxY));
    }

    /**
     * Configures WindowManager.LayoutParams so Android allows the overlay window to draw
     * edge-to-edge across camera cutouts and hidden system bar regions.
     */
    static void allowEdgeToEdgeCutout(WindowManager.LayoutParams params) {
        if (params == null) return;
        params.flags |= WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            params.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS;
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            params.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        }
    }

    static Rect resolveSafeInsets(Activity activity) {
        Rect out = new Rect(0, 0, 0, 0);
        if (activity == null) return out;
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                WindowManager wm = activity.getWindowManager();
                if (wm != null) {
                    WindowMetrics metrics = wm.getCurrentWindowMetrics();
                    Insets insets = metrics.getWindowInsets().getInsets(
                            WindowInsets.Type.displayCutout() | WindowInsets.Type.systemBars());
                    out.set(insets.left, insets.top, insets.right, insets.bottom);
                    return out;
                }
            }
            if (activity.getWindow() != null && activity.getWindow().getDecorView() != null) {
                WindowInsets insets = activity.getWindow().getDecorView().getRootWindowInsets();
                if (insets != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    DisplayCutout cutout = insets.getDisplayCutout();
                    if (cutout != null) {
                        out.set(cutout.getSafeInsetLeft(), cutout.getSafeInsetTop(),
                                cutout.getSafeInsetRight(), cutout.getSafeInsetBottom());
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        return out;
    }

    static int resolveParentWidth(Activity activity) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && activity != null) {
            try {
                WindowManager wm = activity.getWindowManager();
                if (wm != null) {
                    return Math.max(1, wm.getCurrentWindowMetrics().getBounds().width());
                }
            } catch (Throwable ignored) {}
        }
        View view = resolveContentView(activity);
        if (view != null && view.getWidth() > 0) {
            return view.getWidth();
        }
        DisplayMetrics metrics = activity.getResources().getDisplayMetrics();
        return Math.max(1, metrics.widthPixels);
    }

    static int resolveParentHeight(Activity activity) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && activity != null) {
            try {
                WindowManager wm = activity.getWindowManager();
                if (wm != null) {
                    return Math.max(1, wm.getCurrentWindowMetrics().getBounds().height());
                }
            } catch (Throwable ignored) {}
        }
        View view = resolveContentView(activity);
        if (view != null && view.getHeight() > 0) {
            return view.getHeight();
        }
        DisplayMetrics metrics = activity.getResources().getDisplayMetrics();
        return Math.max(1, metrics.heightPixels);
    }

    private static int resolveViewWidth(View view) {
        if (view == null) return 1;
        ViewGroup.LayoutParams params = view.getLayoutParams();
        if (params != null && params.width > 0) return params.width;
        if (params != null && params.width == ViewGroup.LayoutParams.WRAP_CONTENT) {
            measureWrapContent(view);
            if (view.getMeasuredWidth() > 0) return view.getMeasuredWidth();
        }
        if (view.getWidth() > 0) return view.getWidth();
        if (view.getMeasuredWidth() <= 0) measureWrapContent(view);
        return Math.max(1, view.getMeasuredWidth());
    }

    private static int resolveViewHeight(View view) {
        if (view == null) return 1;
        ViewGroup.LayoutParams params = view.getLayoutParams();
        if (params != null && params.height > 0) return params.height;
        if (params != null && params.height == ViewGroup.LayoutParams.WRAP_CONTENT) {
            measureWrapContent(view);
            if (view.getMeasuredHeight() > 0) return view.getMeasuredHeight();
        }
        if (view.getHeight() > 0) return view.getHeight();
        if (view.getMeasuredHeight() <= 0) measureWrapContent(view);
        return Math.max(1, view.getMeasuredHeight());
    }

    private static void measureWrapContent(View view) {
        view.measure(
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        );
    }

    private static View resolveContentView(Activity activity) {
        if (activity == null) return null;
        View content = activity.findViewById(android.R.id.content);
        if (content != null) return content;
        return activity.getWindow() == null ? null : activity.getWindow().getDecorView();
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
