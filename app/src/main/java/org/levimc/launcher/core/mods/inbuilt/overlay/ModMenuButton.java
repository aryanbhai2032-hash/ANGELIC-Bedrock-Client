package org.levimc.launcher.core.mods.inbuilt.overlay;

import android.app.Activity;
import android.content.Context;
import android.graphics.PixelFormat;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageButton;

import org.levimc.launcher.R;
import org.levimc.launcher.core.mods.inbuilt.ExternalModBridge;
import org.levimc.launcher.core.mods.inbuilt.manager.InbuiltModManager;
import org.levimc.launcher.preloader.PreloaderInput;

public class ModMenuButton {

    private final Activity activity;
    private View buttonView;
    private final WindowManager windowManager;
    private WindowManager.LayoutParams wmParams;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean isShowing = false;
    private Runnable pendingShow;

    private float initialX, initialY, initialTouchX, initialTouchY;
    private boolean isDragging = false;
    private long touchDownTime = 0;
    private static final long TAP_TIMEOUT = 220;
    private static final float DRAG_THRESHOLD = 10f;

    public ModMenuButton(Activity activity) {
        this.activity = activity;
        this.windowManager = (WindowManager) activity.getSystemService(Context.WINDOW_SERVICE);
    }

    public void show(int fallbackX, int fallbackY) {
        if (isShowing || pendingShow != null) return;
        pendingShow = () -> {
            pendingShow = null;
            showInternal(fallbackX, fallbackY);
        };
        handler.postDelayed(pendingShow, 300);
    }

    public void showImmediate(int fallbackX, int fallbackY) {
        if (pendingShow != null) {
            handler.removeCallbacks(pendingShow);
            pendingShow = null;
        }
        if (isShowing) {
            applyStyle();
            applyRuntimeVisibility();
            return;
        }
        if (Looper.myLooper() == Looper.getMainLooper()) {
            showInternal(fallbackX, fallbackY);
        } else {
            handler.post(() -> showInternal(fallbackX, fallbackY));
        }
    }

    private int[] resolveInitialPosition(int fallbackX, int fallbackY, int buttonSizePx) {
        InbuiltModManager manager = InbuiltModManager.getInstance(activity);
        int screenW = currentScreenWidth();
        int screenH = currentScreenHeight();
        int maxX = Math.max(0, screenW - buttonSizePx);
        int maxY = Math.max(0, screenH - buttonSizePx);
        float xNorm = manager.getFloatingButtonXNorm();
        float yNorm = manager.getFloatingButtonYNorm();
        int px = xNorm >= 0f ? Math.round(xNorm * screenW) : fallbackX;
        int py = yNorm >= 0f ? Math.round(yNorm * screenH) : fallbackY;
        return new int[]{
            Math.max(0, Math.min(maxX, px)),
            Math.max(0, Math.min(maxY, py))
        };
    }

    private int currentScreenWidth() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R && windowManager != null) {
            return Math.max(1, windowManager.getCurrentWindowMetrics().getBounds().width());
        }
        return Math.max(1, activity.getResources().getDisplayMetrics().widthPixels);
    }

    private int currentScreenHeight() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R && windowManager != null) {
            return Math.max(1, windowManager.getCurrentWindowMetrics().getBounds().height());
        }
        return Math.max(1, activity.getResources().getDisplayMetrics().heightPixels);
    }

    private void showInternal(int fallbackX, int fallbackY) {
        if (isShowing || activity.isFinishing() || activity.isDestroyed()) return;

        try {
            buttonView = LayoutInflater.from(ModMenuTheme.wrap(activity)).inflate(R.layout.overlay_mod_menu_button, null);
            ImageButton btn = buttonView.findViewById(R.id.mod_menu_fab);

            float density = activity.getResources().getDisplayMetrics().density;
            int buttonSize = Math.round(InbuiltModManager.getInstance(activity).getFloatingButtonSizeDp() * density);
            int[] pos = resolveInitialPosition(fallbackX, fallbackY, buttonSize);

            wmParams = new WindowManager.LayoutParams(
                buttonSize,
                buttonSize,
                WindowManager.LayoutParams.TYPE_APPLICATION_PANEL,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                    | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                    | WindowManager.LayoutParams.FLAG_SPLIT_TOUCH,
                PixelFormat.TRANSLUCENT
            );
            wmParams.gravity = Gravity.TOP | Gravity.START;
            wmParams.x = pos[0];
            wmParams.y = pos[1];
            wmParams.token = activity.getWindow().getDecorView().getWindowToken();

            btn.setOnTouchListener(this::handleTouch);
            buttonView.setVisibility(View.GONE);
            windowManager.addView(buttonView, wmParams);
            isShowing = true;
            applyStyle();
            applyRuntimeVisibility();
        } catch (Exception e) {
            showFallback(fallbackX, fallbackY);
        }
    }

    private void showFallback(int fallbackX, int fallbackY) {
        if (isShowing) return;
        ViewGroup rootView = activity.findViewById(android.R.id.content);
        if (rootView == null) return;

        buttonView = LayoutInflater.from(ModMenuTheme.wrap(activity)).inflate(R.layout.overlay_mod_menu_button, null);
        ImageButton btn = buttonView.findViewById(R.id.mod_menu_fab);

        float density = activity.getResources().getDisplayMetrics().density;
        int buttonSize = Math.round(InbuiltModManager.getInstance(activity).getFloatingButtonSizeDp() * density);
        int[] pos = resolveInitialPosition(fallbackX, fallbackY, buttonSize);

        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(buttonSize, buttonSize);
        params.gravity = Gravity.TOP | Gravity.START;
        params.leftMargin = pos[0];
        params.topMargin = pos[1];

        btn.setOnTouchListener(this::handleTouchFallback);
        buttonView.setVisibility(View.GONE);
        rootView.addView(buttonView, params);
        isShowing = true;
        wmParams = null;
        applyStyle();
        applyRuntimeVisibility();
    }

    private void applyOpacity() {
        if (buttonView != null) {
            int opacity = InbuiltModManager.getInstance(activity).getModMenuButtonOpacity();
            buttonView.setAlpha(Math.max(0.2f, Math.min(1f, opacity / 100f)));
        }
    }

    private void applyRuntimeVisibility() {
        if (buttonView == null) return;
        InbuiltModManager manager = InbuiltModManager.getInstance(activity);
        boolean master = manager.isFloatingMasterEnabled();
        boolean manualHidden = manager.isFloatingManualHidden();
        boolean autoPause = manager.isFloatingAutoPauseVisibility() || manager.isPauseMenuOnly();
        boolean paused = PreloaderInput.isPauseMenuOpen()
                || (PreloaderInput.isShowingMenu() && !PreloaderInput.isHudScreenOpen());
        boolean visible = master
                && !manualHidden
                && !ExternalModBridge.isFloatingModMenuButtonHidden()
                && (!autoPause || paused);
        buttonView.setVisibility(visible ? View.VISIBLE : View.GONE);
        InbuiltOverlayManager overlayManager = InbuiltOverlayManager.getInstance();
        if (overlayManager != null) {
            overlayManager.refreshRuntimeVisibility();
        }
    }

    private void saveNormalizedPosition(int xPx, int yPx) {
        int w = currentScreenWidth();
        int h = currentScreenHeight();
        float xNorm = Math.max(0f, Math.min(0.95f, xPx / (float) w));
        float yNorm = Math.max(0f, Math.min(0.92f, yPx / (float) h));
        InbuiltModManager manager = InbuiltModManager.getInstance(activity);
        manager.setFloatingButtonNormalizedPos(xNorm, yNorm);
        manager.setOverlayPosition("mod_menu", xPx, yPx);
        com.angelic.core.AngelicSync.persistFloatingFromManager(activity);
    }

    private boolean handleTouch(View v, MotionEvent event) {
        if (wmParams == null || buttonView == null) return false;
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                initialX = wmParams.x;
                initialY = wmParams.y;
                initialTouchX = event.getRawX();
                initialTouchY = event.getRawY();
                isDragging = false;
                touchDownTime = SystemClock.uptimeMillis();
                return true;
            case MotionEvent.ACTION_MOVE:
                float dx = event.getRawX() - initialTouchX;
                float dy = event.getRawY() - initialTouchY;
                if (Math.abs(dx) > DRAG_THRESHOLD || Math.abs(dy) > DRAG_THRESHOLD) {
                    isDragging = true;
                }
                if (isDragging && windowManager != null) {
                    OverlayBounds.Position point = OverlayBounds.clampPosition(activity, buttonView,
                            (int) (initialX + dx), (int) (initialY + dy));
                    wmParams.x = point.x;
                    wmParams.y = point.y;
                    try { windowManager.updateViewLayout(buttonView, wmParams); } catch (RuntimeException ignored) {}
                }
                return true;
            case MotionEvent.ACTION_UP:
                long elapsed = SystemClock.uptimeMillis() - touchDownTime;
                if (isDragging) {
                    saveNormalizedPosition(wmParams.x, wmParams.y);
                } else if (elapsed < TAP_TIMEOUT) {
                    handler.post(this::onButtonClick);
                }
                isDragging = false;
                return true;
            case MotionEvent.ACTION_CANCEL:
                isDragging = false;
                return true;
        }
        return false;
    }

    private boolean handleTouchFallback(View v, MotionEvent event) {
        if (buttonView == null || !(buttonView.getLayoutParams() instanceof FrameLayout.LayoutParams)) return false;
        FrameLayout.LayoutParams params = (FrameLayout.LayoutParams) buttonView.getLayoutParams();
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                initialX = params.leftMargin;
                initialY = params.topMargin;
                initialTouchX = event.getRawX();
                initialTouchY = event.getRawY();
                isDragging = false;
                touchDownTime = SystemClock.uptimeMillis();
                return true;
            case MotionEvent.ACTION_MOVE:
                float dx = event.getRawX() - initialTouchX;
                float dy = event.getRawY() - initialTouchY;
                if (Math.abs(dx) > DRAG_THRESHOLD || Math.abs(dy) > DRAG_THRESHOLD) {
                    isDragging = true;
                }
                if (isDragging) {
                    OverlayBounds.Position point = OverlayBounds.clampPosition(activity, buttonView,
                            (int) (initialX + dx), (int) (initialY + dy));
                    params.leftMargin = point.x;
                    params.topMargin = point.y;
                    buttonView.setLayoutParams(params);
                }
                return true;
            case MotionEvent.ACTION_UP:
                long elapsed = SystemClock.uptimeMillis() - touchDownTime;
                if (isDragging) {
                    saveNormalizedPosition(params.leftMargin, params.topMargin);
                } else if (elapsed < TAP_TIMEOUT) {
                    handler.post(this::onButtonClick);
                }
                isDragging = false;
                return true;
            case MotionEvent.ACTION_CANCEL:
                isDragging = false;
                return true;
        }
        return false;
    }

    private void onButtonClick() {
        InbuiltOverlayManager overlayManager = InbuiltOverlayManager.getInstance();
        if (overlayManager != null) {
            overlayManager.toggleModMenuFromButton();
        }
    }

    public void hide() {
        if (pendingShow != null) {
            handler.removeCallbacks(pendingShow);
            pendingShow = null;
        }
        Runnable removeAction = () -> {
            if (buttonView == null) {
                isShowing = false;
                return;
            }
            View toRemove = buttonView;
            WindowManager.LayoutParams lp = wmParams;
            buttonView = null;
            wmParams = null;
            isShowing = false;
            try {
                if (lp != null && windowManager != null) {
                    windowManager.removeViewImmediate(toRemove);
                } else {
                    ViewGroup rootView = activity.findViewById(android.R.id.content);
                    if (rootView != null) {
                        rootView.removeView(toRemove);
                    }
                }
            } catch (Exception ignored) {}
        };
        if (Looper.myLooper() == Looper.getMainLooper()) {
            removeAction.run();
        } else {
            handler.post(removeAction);
        }
    }

    public void repositionForBounds() {
        if (!isShowing || buttonView == null) return;
        Runnable action = () -> {
            if (!isShowing || buttonView == null) return;
            InbuiltModManager manager = InbuiltModManager.getInstance(activity);
            float density = activity.getResources().getDisplayMetrics().density;
            int size = Math.round(manager.getFloatingButtonSizeDp() * density);
            int[] pos = resolveInitialPosition(0, 0, size);
            if (wmParams != null && windowManager != null) {
                wmParams.width = size;
                wmParams.height = size;
                wmParams.x = pos[0];
                wmParams.y = pos[1];
                try { windowManager.updateViewLayout(buttonView, wmParams); } catch (RuntimeException ignored) {}
            } else if (buttonView.getLayoutParams() instanceof FrameLayout.LayoutParams) {
                FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) buttonView.getLayoutParams();
                lp.width = size;
                lp.height = size;
                lp.leftMargin = pos[0];
                lp.topMargin = pos[1];
                buttonView.setLayoutParams(lp);
            }
        };
        if (Looper.myLooper() == Looper.getMainLooper()) action.run();
        else handler.post(action);
    }

    public void setVisibility(int visibility) {
        if (buttonView != null && buttonView.getVisibility() != visibility) {
            buttonView.setVisibility(visibility);
        }
    }

    public boolean isShowing() {
        return isShowing;
    }

    public void refreshOpacity() {
        applyStyle();
    }

    private void applyStyle() {
        if (buttonView == null) return;
        InbuiltModManager manager = InbuiltModManager.getInstance(activity);
        ModMenuPreferences prefs = new ModMenuPreferences(activity);
        ModMenuTheme theme = new ModMenuTheme(activity);
        int sizeDp = manager.getFloatingButtonSizeDp();
        int size = theme.dp(sizeDp);
        ImageButton button = buttonView.findViewById(R.id.mod_menu_fab);
        button.setBackgroundTintList(null);
        button.setImageResource(R.drawable.angelic_emblem);
        button.setImageTintList(null);
        button.clearColorFilter();

        android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
        float cornerDp = prefs.buttonShape() == 1 ? sizeDp / 2f : 14f;
        bg.setCornerRadius(theme.dp(cornerDp));
        if (prefs.buttonShape() == 2) {
            bg.setColor(0x330C0818);
            bg.setStroke(theme.dp(1f), 0x559B5CFF);
        } else {
            bg.setColor(0xE00C0818);
            bg.setStroke(theme.dp(1.6f), 0xD89B5CFF);
        }
        android.graphics.drawable.RippleDrawable ripple = new android.graphics.drawable.RippleDrawable(
                android.content.res.ColorStateList.valueOf(0x44C4B5FD),
                bg,
                theme.shape(android.graphics.Color.WHITE, cornerDp, false));
        button.setBackground(ripple);
        button.setPadding(size / 6, size / 6, size / 6, size / 6);
        button.setContentDescription(activity.getString(R.string.mod_menu_modules));
        button.setElevation(theme.dp(6));
        button.setTranslationZ(0f);
        button.setStateListAnimator(null);
        buttonView.setBackground(null);
        buttonView.setElevation(0f);
        buttonView.setTranslationZ(0f);
        if (wmParams != null) {
            if (wmParams.width != size || wmParams.height != size) {
                wmParams.width = size;
                wmParams.height = size;
                try { windowManager.updateViewLayout(buttonView, wmParams); } catch (RuntimeException ignored) {}
            }
        } else {
            ViewGroup.LayoutParams params = buttonView.getLayoutParams();
            if (params.width != size || params.height != size) {
                params.width = size;
                params.height = size;
                buttonView.setLayoutParams(params);
            }
        }
        applyOpacity();
        buttonView.post(() -> {
            if (buttonView == null) return;
            if (wmParams != null) {
                OverlayBounds.Position point = OverlayBounds.clampPosition(activity, buttonView, wmParams.x, wmParams.y);
                if (wmParams.x != point.x || wmParams.y != point.y) {
                    wmParams.x = point.x;
                    wmParams.y = point.y;
                    try { windowManager.updateViewLayout(buttonView, wmParams); } catch (RuntimeException ignored) {}
                }
            } else if (buttonView.getLayoutParams() instanceof FrameLayout.LayoutParams) {
                FrameLayout.LayoutParams params = (FrameLayout.LayoutParams) buttonView.getLayoutParams();
                OverlayBounds.Position point = OverlayBounds.clampPosition(activity, buttonView, params.leftMargin, params.topMargin);
                if (params.leftMargin != point.x || params.topMargin != point.y) {
                    params.leftMargin = point.x;
                    params.topMargin = point.y;
                    buttonView.setLayoutParams(params);
                }
            }
        });
    }
}
