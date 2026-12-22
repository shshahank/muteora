package com.sklp.muteora;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

public class MainActivity extends Activity {
    private static final int TXT = 0xFFECECEC, SUB = 0xFF9E9E9E, CARD = 0xFF1E1E1E, BTN = 0xFF2A2A2A;
    private static final int OK = 0xFF66BB6A, BAD = 0xFFEF5350;

    private float d;
    private SharedPreferences prefs;
    private TextView access;
    private Button pauseBehavior;

    private int dp(int v) { return Math.round(v * d); }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        d = getResources().getDisplayMetrics().density;
        prefs = getSharedPreferences(Muter.PREFS, MODE_PRIVATE);
        if (prefs.getBoolean(MuteoraListener.KEY_NOTIF, true)) askNotificationPermission();

        LinearLayout outer = new LinearLayout(this);
        outer.setOrientation(LinearLayout.VERTICAL);
        outer.setBackgroundColor(0xFF121212);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        col.setPadding(dp(20), dp(28), dp(20), dp(12));
        scroll.addView(col, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        ImageView icon = new ImageView(this);
        icon.setImageResource(R.drawable.ic_block_fg);
        icon.setContentDescription("Muteora");
        col.addView(icon, new LinearLayout.LayoutParams(dp(96), dp(96)));

        col.addView(text("Muteora", 26, TXT, true), lp(4));
        col.addView(text("Mutes Spotify ads automatically", 14, SUB, false), lp(2));

        access = text("", 15, BAD, true);
        access.setGravity(Gravity.CENTER);
        access.setPadding(dp(16), dp(14), dp(16), dp(14));
        access.setBackground(rounded(CARD, 14));
        col.addView(access, lp(24));

        TextView steps = text("1. Turn on Notification access for Muteora.\n"
                + "2. That's it - ads are muted and the sound returns when the music does.\n\n"
                + "If the switch is greyed out (Android 13+): Settings > Apps > Muteora > "
                + "three-dot menu > Allow restricted settings.\n\n"
                + "If it stops working after a while, allow auto-start and set battery to Unrestricted.",
                13, SUB, false);
        col.addView(steps, lp(16));

        Switch sw = new Switch(this);
        sw.setText("Show status notification");
        sw.setTextColor(TXT);
        sw.setTextSize(15);
        sw.setChecked(prefs.getBoolean(MuteoraListener.KEY_NOTIF, true));
        sw.setPadding(dp(4), dp(8), dp(4), dp(8));
        sw.setOnCheckedChangeListener((v, on) -> {
            prefs.edit().putBoolean(MuteoraListener.KEY_NOTIF, on).apply();
            if (on) askNotificationPermission();
        });
        col.addView(sw, lp(16));

        pauseBehavior = button("", v -> chooseAdPauseBehavior());
        updatePauseBehaviorButton();
        col.addView(pauseBehavior, lp(10));

        Switch diagnostics = new Switch(this);
        diagnostics.setText("Enable diagnostic logging");
        diagnostics.setTextColor(TXT);
        diagnostics.setTextSize(15);
        diagnostics.setChecked(DebugLog.isEnabled(this));
        diagnostics.setPadding(dp(4), dp(8), dp(4), dp(8));
        diagnostics.setOnCheckedChangeListener((v, on) ->
                prefs.edit().putBoolean(DebugLog.KEY_ENABLED, on).apply());
        col.addView(diagnostics, lp(8));
        col.addView(button("View / export / clear diagnostic logs", v -> showDiagnostics()), lp(4));

        col.addView(button("Notification access", v -> openAccessSettings()), lp(12));
        col.addView(button("Battery settings", v -> openBatterySettings()), lp(10));

        TextView footer = text("Made by SKLP", 11, SUB, false);
        footer.setGravity(Gravity.CENTER);
        footer.setPadding(0, dp(8), 0, dp(14));

        outer.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        outer.addView(footer, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        setContentView(outer);
    }

    @Override
    protected void onResume() {
        super.onResume();
        boolean on = isListenerEnabled();
        access.setText(on ? "\u25CF Active - notification access is ON"
                          : "\u25CF Inactive - turn on notification access");
        access.setTextColor(on ? OK : BAD);
    }

    private boolean isListenerEnabled() {
        String flat = Settings.Secure.getString(getContentResolver(), "enabled_notification_listeners");
        return flat != null && flat.contains(getPackageName());
    }

    private void askNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
        }
    }

    private void openAccessSettings() {
        try {
            startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
        } catch (ActivityNotFoundException e) {
            openAppDetails();
        }
    }

    private void openBatterySettings() {
        try {
            startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));
        } catch (ActivityNotFoundException e) {
            openAppDetails();
        }
    }

    private void openAppDetails() {
        startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:" + getPackageName())));
    }

    private void showDiagnostics() {
        TextView content = text("Loading logs…", 12, TXT, false);
        content.setTextIsSelectable(true);
        content.setPadding(dp(12), dp(10), dp(12), dp(10));
        ScrollView scroll = new ScrollView(this);
        scroll.addView(content);
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Diagnostic logs")
                .setView(scroll)
                .setPositiveButton("Copy", null)
                .setNeutralButton("Share", null)
                .setNegativeButton("Clear", null)
                .create();
        dialog.setOnShowListener(ignored -> {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
                String logs = content.getText().toString();
                ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE))
                        .setPrimaryClip(ClipData.newPlainText("Muteora diagnostic logs", logs));
            });
            dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v -> {
                String logs = content.getText().toString();
                Intent share = new Intent(Intent.ACTION_SEND);
                share.setType("text/plain");
                share.putExtra(Intent.EXTRA_SUBJECT, "Muteora diagnostic logs");
                share.putExtra(Intent.EXTRA_TEXT, logs);
                startActivity(Intent.createChooser(share, "Export diagnostic logs"));
            });
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setOnClickListener(v ->
                    new AlertDialog.Builder(this)
                            .setMessage("Clear all collected diagnostic logs?")
                            .setNegativeButton("Cancel", null)
                            .setPositiveButton("Clear", (d, which) -> {
                                DebugLog.clear(this, () -> content.setText("No logs collected."));
                            }).show());
        });
        dialog.show();
        DebugLog.read(this, logs -> content.setText(logs.isEmpty() ? "No logs collected." : logs));
    }

    private void chooseAdPauseBehavior() {
        String[] options = {
                "Restore audio when advertisement pauses",
                "Keep global media muted"
        };
        boolean restore = prefs.getBoolean(MuteoraListener.KEY_RESTORE_AUDIO_ON_AD_PAUSE,
                MuteoraListener.DEFAULT_RESTORE_AUDIO_ON_AD_PAUSE);
        new AlertDialog.Builder(this)
                .setTitle("Advertisement paused behaviour")
                .setSingleChoiceItems(options, restore ? 0 : 1, (dialog, which) -> {
                    prefs.edit().putBoolean(MuteoraListener.KEY_RESTORE_AUDIO_ON_AD_PAUSE, which == 0).apply();
                    updatePauseBehaviorButton();
                    dialog.dismiss();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void updatePauseBehaviorButton() {
        boolean restore = prefs.getBoolean(MuteoraListener.KEY_RESTORE_AUDIO_ON_AD_PAUSE,
                MuteoraListener.DEFAULT_RESTORE_AUDIO_ON_AD_PAUSE);
        pauseBehavior.setText("Advertisement paused behaviour\n"
                + (restore ? "Restore audio when paused" : "Keep global media muted"));
    }

    private TextView text(String s, float sp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        if (bold) t.setTypeface(t.getTypeface(), android.graphics.Typeface.BOLD);
        return t;
    }

    private LinearLayout.LayoutParams lp(int topDp) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        p.topMargin = dp(topDp);
        return p;
    }

    private GradientDrawable rounded(int color, int radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(radiusDp));
        return g;
    }

    private Button button(String label, View.OnClickListener l) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextColor(TXT);
        b.setStateListAnimator(null);
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33FFFFFF), rounded(BTN, 12), null));
        b.setOnClickListener(l);
        return b;
    }
}
