package io.github.warpreality.dimmer;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

/** Settings screen, built in code to keep the app free of dependencies. */
public class MainActivity extends Activity {
    private LinearLayout serviceCard;
    private LinearLayout notifCard;
    private Switch dimSwitch;
    private TextView strengthLabel;
    private SeekBar strengthBar;
    private TextView maxLabel;
    private SeekBar maxBar;
    private TextView stepLabel;
    private RadioGroup stepGroup;
    private TextView timeoutLabel;
    private SeekBar timeoutBar;
    private boolean binding;

    private int dp(float v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics()));
    }

    @SuppressLint("InlinedApi") // the notification card is only shown on Android 13+
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(24), dp(24), dp(24), dp(24));

        // --- service is off ---
        serviceCard = card(root);
        serviceCard.addView(title(R.string.service_off_title));
        serviceCard.addView(text(getString(R.string.service_off_text)));
        Button open = new Button(this);
        open.setText(R.string.open_accessibility);
        open.setOnClickListener(v -> openAccessibility());
        serviceCard.addView(open);

        // --- notifications are not allowed ---
        notifCard = card(root);
        notifCard.addView(text(getString(R.string.notif_permission_hint)));
        Button allow = new Button(this);
        allow.setText(R.string.allow_notifications);
        allow.setOnClickListener(v -> requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1));
        notifCard.addView(allow);

        // --- dimming ---
        root.addView(section(R.string.section_dimming));
        dimSwitch = new Switch(this);
        dimSwitch.setText(R.string.switch_dimming);
        dimSwitch.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        dimSwitch.setPadding(0, dp(8), 0, dp(8));
        dimSwitch.setOnCheckedChangeListener((v, checked) -> {
            if (!binding) Dim.setOn(this, checked);
        });
        root.addView(dimSwitch);
        strengthLabel = text("");
        root.addView(strengthLabel);
        strengthBar = seek(root, (v) -> {
            Dim.setLevel(this, v);
            strengthLabel.setText(getString(R.string.strength, v));
        });
        Button show = new Button(this);
        show.setText(R.string.show_slider);
        show.setOnClickListener(v -> {
            if (DimService.instance != null) DimService.instance.showPopup();
        });
        root.addView(show);

        // --- settings ---
        root.addView(section(R.string.section_settings));
        maxLabel = text("");
        root.addView(maxLabel);
        maxBar = seek(root, (v) -> {
            int max = v + Dim.MAX_MIN;
            Dim.setMax(this, max);
            maxLabel.setText(getString(R.string.max_level, max));
            strengthBar.setMax(max);
        });
        maxBar.setMax(Dim.MAX_LIMIT - Dim.MAX_MIN);
        TextView maxHint = text(getString(R.string.max_level_hint));
        maxHint.setAlpha(0.7f);
        root.addView(maxHint);

        stepLabel = text("");
        stepLabel.setPadding(0, dp(16), 0, 0);
        root.addView(stepLabel);
        stepGroup = new RadioGroup(this);
        stepGroup.setOrientation(RadioGroup.HORIZONTAL);
        for (int s : Dim.STEPS) {
            RadioButton r = new RadioButton(this);
            r.setId(s);
            r.setText(getString(R.string.percent, s));
            r.setPadding(0, 0, dp(16), 0);
            stepGroup.addView(r);
        }
        stepGroup.setOnCheckedChangeListener((g, id) -> {
            if (binding) return;
            Dim.setStep(this, id);
            stepLabel.setText(getString(R.string.step, id));
        });
        root.addView(stepGroup);

        timeoutLabel = text("");
        timeoutLabel.setPadding(0, dp(16), 0, 0);
        root.addView(timeoutLabel);
        timeoutBar = seek(root, (v) -> {
            int sec = v + Dim.TIMEOUT_MIN;
            Dim.setPopupTimeoutSec(this, sec);
            timeoutLabel.setText(getString(R.string.popup_timeout, sec));
        });
        timeoutBar.setMax(Dim.TIMEOUT_MAX - Dim.TIMEOUT_MIN);

        // --- tiles and about ---
        root.addView(section(R.string.section_tiles));
        root.addView(text(getString(R.string.tiles_hint)));
        TextView about = text(getString(R.string.about, versionName()));
        about.setAlpha(0.6f);
        about.setPadding(0, dp(32), 0, 0);
        root.addView(about);

        ScrollView sv = new ScrollView(this);
        sv.addView(root);
        setContentView(sv);
    }

    @Override
    protected void onResume() {
        super.onResume();
        bind();
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] perms, int[] results) {
        bind();
        Dim.apply(this);
    }

    private void bind() {
        binding = true;
        boolean ready = DimService.instance != null;
        serviceCard.setVisibility(ready ? View.GONE : View.VISIBLE);
        boolean notifAllowed = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU
                || checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED;
        notifCard.setVisibility(notifAllowed ? View.GONE : View.VISIBLE);

        int max = Dim.max(this);
        int level = Dim.level(this);
        dimSwitch.setChecked(Dim.on(this));
        dimSwitch.setEnabled(ready);
        strengthBar.setMax(max);
        strengthBar.setProgress(level);
        strengthLabel.setText(getString(R.string.strength, level));
        maxBar.setProgress(max - Dim.MAX_MIN);
        maxLabel.setText(getString(R.string.max_level, max));
        stepGroup.check(Dim.step(this));
        stepLabel.setText(getString(R.string.step, Dim.step(this)));
        int sec = Dim.popupTimeoutSec(this);
        timeoutBar.setProgress(sec - Dim.TIMEOUT_MIN);
        timeoutLabel.setText(getString(R.string.popup_timeout, sec));
        binding = false;
    }

    /** Opens this service's page in accessibility settings, or the general list as a fallback. */
    private void openAccessibility() {
        String component = new ComponentName(this, DimService.class).flattenToString();
        Intent details = new Intent("android.settings.ACCESSIBILITY_DETAILS_SETTINGS")
                .putExtra(Intent.EXTRA_COMPONENT_NAME, component);
        try {
            startActivity(details);
        } catch (ActivityNotFoundException | SecurityException e) {
            startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
        }
    }

    private String versionName() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (PackageManager.NameNotFoundException e) {
            return "";
        }
    }

    // ---------- small view helpers ----------

    private interface OnValue { void set(int v); }

    private SeekBar seek(ViewGroup parent, OnValue onValue) {
        SeekBar s = new SeekBar(this);
        s.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar bar, int v, boolean fromUser) {
                if (fromUser && !binding) onValue.set(v);
            }

            @Override public void onStartTrackingTouch(SeekBar bar) {}

            @Override public void onStopTrackingTouch(SeekBar bar) {}
        });
        parent.addView(s, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(48)));
        return s;
    }

    private TextView text(String s) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        return t;
    }

    private TextView title(int res) {
        TextView t = text(getString(res));
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setPadding(0, 0, 0, dp(8));
        return t;
    }

    private TextView section(int res) {
        TextView t = title(res);
        t.setPadding(0, dp(24), 0, dp(4));
        t.setTextColor(0xFF6366F1);
        return t;
    }

    private LinearLayout card(ViewGroup parent) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(dp(16), dp(16), dp(16), dp(12));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0x226366F1);
        bg.setCornerRadius(dp(16));
        c.setBackground(bg);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, -2);
        lp.bottomMargin = dp(16);
        parent.addView(c, lp);
        return c;
    }
}
