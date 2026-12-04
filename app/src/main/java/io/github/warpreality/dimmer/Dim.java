package io.github.warpreality.dimmer;

import android.content.ComponentName;
import android.content.Context;
import android.content.SharedPreferences;
import android.service.quicksettings.TileService;

/** Shared state: on/off, strength and settings. Every change goes through {@link #apply}. */
public final class Dim {
    /** Hard upper limit of the "maximum strength" setting. */
    public static final int MAX_LIMIT = 95;
    public static final int MAX_MIN = 50;
    public static final int DEFAULT_MAX = 80;
    public static final int[] STEPS = {1, 2, 5, 10};
    public static final int TIMEOUT_MIN = 2;
    public static final int TIMEOUT_MAX = 10;

    private Dim() {}

    private static SharedPreferences sp(Context c) {
        return c.getApplicationContext().getSharedPreferences("dim", Context.MODE_PRIVATE);
    }

    public static boolean on(Context c) { return sp(c).getBoolean("on", false); }

    public static int max(Context c) {
        return clamp(sp(c).getInt("max", DEFAULT_MAX), MAX_MIN, MAX_LIMIT);
    }

    public static int level(Context c) { return clamp(sp(c).getInt("level", 40), 0, max(c)); }

    public static int step(Context c) { return sp(c).getInt("step", 5); }

    public static int popupTimeoutSec(Context c) {
        return clamp(sp(c).getInt("popup_timeout", 4), TIMEOUT_MIN, TIMEOUT_MAX);
    }

    public static void setOn(Context c, boolean v) {
        sp(c).edit().putBoolean("on", v).apply();
        apply(c);
    }

    public static void setLevel(Context c, int v) {
        sp(c).edit().putInt("level", clamp(v, 0, max(c))).apply();
        apply(c);
    }

    /** Buttons and tiles: move by one step (snapped to the step grid) and switch dimming on. */
    public static void step(Context c, int direction) {
        int s = step(c);
        int v = Math.round((level(c) + direction * s) / (float) s) * s;
        sp(c).edit().putBoolean("on", true).putInt("level", clamp(v, 0, max(c))).apply();
        apply(c);
    }

    public static void setMax(Context c, int v) {
        sp(c).edit().putInt("max", clamp(v, MAX_MIN, MAX_LIMIT)).apply();
        apply(c);
    }

    public static void setStep(Context c, int v) {
        sp(c).edit().putInt("step", v).apply();
        apply(c);
    }

    public static void setPopupTimeoutSec(Context c, int v) {
        sp(c).edit().putInt("popup_timeout", clamp(v, TIMEOUT_MIN, TIMEOUT_MAX)).apply();
    }

    /** Push the state to the overlay, the notification and the tiles. */
    public static void apply(Context c) {
        DimService s = DimService.instance;
        if (s != null) s.refresh();
        Context a = c.getApplicationContext();
        for (Class<?> k : new Class<?>[]{ToggleTile.class, DarkerTile.class, BrighterTile.class}) {
            try {
                TileService.requestListeningState(a, new ComponentName(a, k));
            } catch (RuntimeException ignored) {
                // the tile is not added to quick settings
            }
        }
    }

    static int clamp(int v, int lo, int hi) { return Math.max(lo, Math.min(hi, v)); }
}
