package io.github.warpreality.dimmer;

import android.accessibilityservice.AccessibilityService;
import android.annotation.SuppressLint;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.Icon;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

/**
 * Accessibility service that owns the dark layer.
 *
 * <p>TYPE_ACCESSIBILITY_OVERLAY is a trusted window: it covers the status bar, the notification
 * shade and the navigation bar, touches pass through it, and the 80 % opacity limit for
 * untrusted overlays (Android 12+) does not apply. The service never reads window content.
 */
public class DimService extends AccessibilityService {
    /** The running service, or null. Cleared in teardown(), so it does not outlive the service. */
    @SuppressLint("StaticFieldLeak")
    static DimService instance;

    private static final String CHANNEL = "controls";
    private static final int NOTIFICATION_ID = 1;

    private WindowManager wm;
    private NotificationManager nm;
    private final Handler handler = new Handler(Looper.getMainLooper());

    private View dimView;
    private WindowManager.LayoutParams dimLp;

    private LinearLayout popup;
    private WindowManager.LayoutParams popupLp;
    private SeekBar popupBar;
    private TextView popupLabel;
    private Button popupToggle;
    private boolean tracking;
    private final Runnable hidePopup = this::hidePopup;

    @Override
    protected void onServiceConnected() {
        instance = this;
        wm = getSystemService(WindowManager.class);
        nm = getSystemService(NotificationManager.class);
        NotificationChannel ch = new NotificationChannel(
                CHANNEL, getString(R.string.notif_channel), NotificationManager.IMPORTANCE_LOW);
        ch.setShowBadge(false);
        nm.createNotificationChannel(ch);
        refresh();
        Dim.apply(this); // tiles
    }

    @Override public void onAccessibilityEvent(AccessibilityEvent e) {}

    @Override public void onInterrupt() {}

    @Override
    public boolean onUnbind(Intent intent) {
        teardown();
        return super.onUnbind(intent);
    }

    @Override
    public void onDestroy() {
        teardown();
        super.onDestroy();
    }

    private void teardown() {
        if (instance != this) return;
        hidePopup();
        removeDim();
        if (nm != null) nm.cancel(NOTIFICATION_ID);
        instance = null;
        Dim.apply(this);
    }

    @Override
    public void onConfigurationChanged(Configuration c) {
        super.onConfigurationChanged(c);
        if (dimView != null) {
            sizeDim();
            wm.updateViewLayout(dimView, dimLp);
        }
        if (popup != null) {
            sizePopup();
            wm.updateViewLayout(popup, popupLp);
        }
    }

    /** Apply the current state from {@link Dim}. */
    void refresh() {
        boolean on = Dim.on(this);
        int level = Dim.level(this);
        if (on && level > 0) showDim(level); else removeDim();
        updatePopup();
        postNotification(on, level);
    }

    // ---------- dark layer ----------

    private void showDim(int level) {
        int color = Color.argb(Math.round(level * 2.55f), 0, 0, 0);
        if (dimView != null) {
            dimView.setBackgroundColor(color);
            return;
        }
        dimView = new View(this);
        dimView.setBackgroundColor(color);
        dimLp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                        | WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                        | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT);
        dimLp.gravity = Gravity.TOP | Gravity.START;
        dimLp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS;
        dimLp.setFitInsetsTypes(0);
        dimLp.setTitle("Dimmer");
        sizeDim();
        wm.addView(dimView, dimLp);
        // a new window goes on top: lift the slider back above the layer
        if (popup != null) {
            wm.removeView(popup);
            wm.addView(popup, popupLp);
        }
    }

    /** A square larger than the screen in any rotation, so nothing is left uncovered. */
    private void sizeDim() {
        Rect b = wm.getMaximumWindowMetrics().getBounds();
        int pad = dp(100);
        int side = Math.max(b.width(), b.height()) + 2 * pad;
        dimLp.width = side;
        dimLp.height = side;
        dimLp.x = -pad;
        dimLp.y = -pad;
    }

    private void removeDim() {
        if (dimView == null) return;
        try {
            wm.removeView(dimView);
        } catch (RuntimeException ignored) {
        }
        dimView = null;
    }

    // ---------- floating slider ----------

    private int dp(float v) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics()));
    }

    void showPopup() {
        if (popup == null) buildPopup();
        updatePopup();
        scheduleHide();
    }

    @SuppressLint("ClickableViewAccessibility") // only ACTION_OUTSIDE is handled, there is no click
    private void buildPopup() {
        popup = new LinearLayout(this);
        popup.setOrientation(LinearLayout.VERTICAL);
        popup.setPadding(dp(16), dp(12), dp(16), dp(12));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xF0202124);
        bg.setCornerRadius(dp(24));
        popup.setBackground(bg);

        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        popupLabel = new TextView(this);
        popupLabel.setTextColor(Color.WHITE);
        popupLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        top.addView(popupLabel, new LinearLayout.LayoutParams(0, -2, 1f));
        popupToggle = new Button(this);
        popupToggle.setAllCaps(false);
        popupToggle.setOnClickListener(v -> {
            touch();
            Dim.setOn(this, !Dim.on(this));
        });
        top.addView(popupToggle, new LinearLayout.LayoutParams(-2, -2));
        popup.addView(top);

        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        Button brighter = new Button(this);
        brighter.setText("−");
        brighter.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22);
        brighter.setOnClickListener(v -> {
            touch();
            Dim.step(this, -1);
        });
        Button darker = new Button(this);
        darker.setText("+");
        darker.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22);
        darker.setOnClickListener(v -> {
            touch();
            Dim.step(this, 1);
        });
        popupBar = new SeekBar(this);
        popupBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar s, int v, boolean fromUser) {
                if (!fromUser) return;
                if (!Dim.on(DimService.this)) Dim.setOn(DimService.this, true);
                Dim.setLevel(DimService.this, v);
            }

            @Override
            public void onStartTrackingTouch(SeekBar s) {
                tracking = true;
                handler.removeCallbacks(hidePopup);
            }

            @Override
            public void onStopTrackingTouch(SeekBar s) {
                tracking = false;
                scheduleHide();
            }
        });
        row.addView(brighter, new LinearLayout.LayoutParams(dp(56), dp(56)));
        row.addView(popupBar, new LinearLayout.LayoutParams(0, dp(56), 1f));
        row.addView(darker, new LinearLayout.LayoutParams(dp(56), dp(56)));
        popup.addView(row);

        popup.setOnTouchListener((v, e) -> {
            if (e.getAction() == MotionEvent.ACTION_OUTSIDE) {
                hidePopup();
                return true;
            }
            return false;
        });

        popupLp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT);
        popupLp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        popupLp.setTitle("DimmerSlider");
        sizePopup();
        wm.addView(popup, popupLp);
    }

    private void sizePopup() {
        Rect b = wm.getCurrentWindowMetrics().getBounds();
        popupLp.width = Math.min(Math.round(b.width() * 0.9f), dp(560));
        popupLp.height = WindowManager.LayoutParams.WRAP_CONTENT;
        popupLp.y = dp(96);
    }

    private void touch() { scheduleHide(); }

    private void scheduleHide() {
        handler.removeCallbacks(hidePopup);
        if (!tracking) handler.postDelayed(hidePopup, Dim.popupTimeoutSec(this) * 1000L);
    }

    private void updatePopup() {
        if (popup == null) return;
        boolean on = Dim.on(this);
        int level = Dim.level(this);
        popupLabel.setText(getString(on ? R.string.popup_title_on : R.string.popup_title_off, level));
        popupToggle.setText(on ? R.string.action_off : R.string.action_on);
        popupBar.setMax(Dim.max(this));
        if (!tracking) popupBar.setProgress(level);
    }

    void hidePopup() {
        handler.removeCallbacks(hidePopup);
        tracking = false;
        if (popup == null) return;
        try {
            wm.removeView(popup);
        } catch (RuntimeException ignored) {
        }
        popup = null;
    }

    // ---------- notification ----------

    private PendingIntent broadcast(String action, int code) {
        Intent i = new Intent(this, Receiver.class).setAction(action);
        return PendingIntent.getBroadcast(this, code, i,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    private Notification.Action action(int icon, CharSequence title, String action, int code) {
        return new Notification.Action.Builder(
                Icon.createWithResource(this, icon), title, broadcast(action, code)).build();
    }

    private void postNotification(boolean on, int level) {
        if (nm == null) return;
        int step = Dim.step(this);
        Notification n = new Notification.Builder(this, CHANNEL)
                .setSmallIcon(R.drawable.ic_moon)
                .setContentTitle(on ? getString(R.string.notif_title_on, level) : getString(R.string.notif_title_off))
                .setContentText(getString(R.string.notif_text))
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setShowWhen(false)
                .setCategory(Notification.CATEGORY_SERVICE)
                .setContentIntent(broadcast(Receiver.POPUP, 1))
                // Android 14 lets the user swipe ongoing notifications away: put it back
                .setDeleteIntent(broadcast(Receiver.REPOST, 5))
                .addAction(action(R.drawable.ic_brighter, getString(R.string.action_brighter, step), Receiver.BRIGHTER, 2))
                .addAction(action(R.drawable.ic_darker, getString(R.string.action_darker, step), Receiver.DARKER, 3))
                .addAction(action(R.drawable.ic_power, getString(on ? R.string.action_off : R.string.action_on), Receiver.TOGGLE, 4))
                .build();
        try {
            nm.notify(NOTIFICATION_ID, n);
        } catch (SecurityException ignored) {
            // notifications are not allowed: the tiles and the app still work
        }
    }
}
