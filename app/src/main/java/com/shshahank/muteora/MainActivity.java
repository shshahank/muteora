package com.shshahank.muteora;

import android.Manifest;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.RippleDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

public class MainActivity extends Activity {
    private static final int STATUS_RADIUS_DP = 22;
    private static final int COUNTER_RADIUS_DP = 18;
    private static final int GROUP_RADIUS_DP = 22;
    private static final int ROW_RADIUS_DP = 12;
    private int BG;
    private int SURFACE;
    private int ROW_SURFACE;
    private int PRIMARY;
    private int SECONDARY;
    private int GREEN;
    private int RED;

    private float density;
    private SharedPreferences prefs;
    private TextView accessState;
    private TextView spotifyState;
    private TextView adCount;
    private TextView statusIndicator;
    private LinearLayout statusCard;
    private boolean receiverRegistered;

    private final BroadcastReceiver stateReceiver = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) {
            refreshDashboard(false);
        }
    };

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        density = getResources().getDisplayMetrics().density;
        BG = getColor(R.color.bg);
        SURFACE = getColor(R.color.surface);
        ROW_SURFACE = getColor(R.color.surface_row);
        PRIMARY = getColor(R.color.primary_text);
        SECONDARY = getColor(R.color.secondary_text);
        GREEN = getColor(R.color.active_status);
        RED = getColor(R.color.inactive_status);
        prefs = getSharedPreferences(Muter.PREFS, MODE_PRIVATE);
        if (prefs.getBoolean(MuteoraListener.KEY_NOTIF, true)) requestNotificationPermission();
        buildDashboard();
    }

    @android.annotation.SuppressLint("UnspecifiedRegisterReceiverFlag")
    @Override protected void onResume() {
        super.onResume();
        IntentFilter filter = new IntentFilter(MuteoraListener.ACTION_STATE);
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(stateReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(stateReceiver, filter);
        }
        receiverRegistered = true;
        refreshDashboard(true);
    }

    @Override protected void onPause() {
        if (receiverRegistered) {
            unregisterReceiver(stateReceiver);
            receiverRegistered = false;
        }
        super.onPause();
    }

    private void buildDashboard() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(BG);

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(20), dp(30), dp(20), dp(32));
        scroll.addView(page, new ScrollView.LayoutParams(-1, -2));
        setContentView(scroll);

        TextView title = text("Muteora", 38, PRIMARY, true);
        page.addView(title);
        page.addView(text(getString(R.string.dashboard_caption), 14, SECONDARY, false), marginTop(4));

        buildStatusCard(page);
        buildCounterCard(page);
        buildSettingsCard(page);
    }

    private void buildStatusCard(LinearLayout page) {
        LinearLayout card = card(STATUS_RADIUS_DP);
        statusCard = card;
        card.setPadding(dp(24), dp(22), dp(24), dp(24));
        card.setBackground(interactiveBackground(SURFACE, STATUS_RADIUS_DP));
        card.setClickable(true);
        card.setFocusable(true);
        card.setContentDescription(getString(R.string.notification_access_status_description,
                getString(R.string.inactive)));
        card.setOnClickListener(view -> openNotificationAccessSettings());

        LinearLayout label = row();
        statusIndicator = text("•", 12, RED, true);
        label.addView(statusIndicator, new LinearLayout.LayoutParams(-2, -2));
        TextView accessLabel = text(getString(R.string.notification_access_label), 12, SECONDARY, true);
        LinearLayout.LayoutParams labelParams = new LinearLayout.LayoutParams(-2, -2);
        labelParams.leftMargin = dp(10);
        label.addView(accessLabel, labelParams);
        card.addView(label);

        accessState = text(getString(R.string.inactive), 42, PRIMARY, true);
        accessState.setLineSpacing(0, 0.92f);
        card.addView(accessState, marginTop(18));

        spotifyState = text(getString(R.string.checking_spotify), 15, SECONDARY, false);
        card.addView(spotifyState, marginTop(8));

        TextView detection = text(getString(R.string.ad_detection), 12, SECONDARY, true);
        card.addView(detection, marginTop(22));
        page.addView(card, marginTop(24));
    }

    private void buildCounterCard(LinearLayout page) {
        LinearLayout card = card(COUNTER_RADIUS_DP);
        card.setPadding(dp(22), dp(18), dp(22), dp(18));
        card.addView(text(getString(R.string.ads_muted), 12, SECONDARY, true));
        adCount = text("0", 34, PRIMARY, true);
        card.addView(adCount, marginTop(8));
        card.addView(text(getString(R.string.successful_ad_episodes), 13, SECONDARY, false), marginTop(2));
        page.addView(card, marginTop(12));
    }

    private void buildSettingsCard(LinearLayout page) {
        LinearLayout card = card(GROUP_RADIUS_DP);
        card.setPadding(dp(20), dp(18), dp(20), dp(10));
        card.addView(text(getString(R.string.settings), 18, PRIMARY, true));

        LinearLayout visibilityRow = row();
        LinearLayout visibilityText = new LinearLayout(this);
        visibilityText.setOrientation(LinearLayout.VERTICAL);
        visibilityText.addView(text(getString(R.string.notification_visibility), 15, PRIMARY, true));
        visibilityText.addView(text(getString(R.string.notification_visibility_description), 12, SECONDARY, false), marginTop(3));
        visibilityRow.addView(visibilityText, new LinearLayout.LayoutParams(0, -2, 1));

        Switch notificationSwitch = new Switch(this);
        notificationSwitch.setContentDescription(getString(R.string.notification_visibility));
        notificationSwitch.setChecked(prefs.getBoolean(MuteoraListener.KEY_NOTIF, true));
        notificationSwitch.setOnCheckedChangeListener((CompoundButton button, boolean shown) -> {
            prefs.edit().putBoolean(MuteoraListener.KEY_NOTIF, shown).apply();
            if (shown) requestNotificationPermission();
            MuteoraListener.refreshNotification(this, MuteoraListener.hasListenerAccess(this));
        });
        visibilityRow.addView(notificationSwitch, new LinearLayout.LayoutParams(dp(56), dp(48)));
        card.addView(visibilityRow, rowParams(12));

        addSettingRow(card, getString(R.string.notification_access), getString(R.string.notification_access_settings_summary),
                () -> openSettings(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
        addSettingRow(card, getString(R.string.battery_settings), getString(R.string.battery_settings_summary),
                () -> openSettings(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));
        page.addView(card, marginTop(16));
    }

    private void addSettingRow(LinearLayout parent, String label, String detail, Runnable action) {
        LinearLayout item = row();
        item.setMinimumHeight(dp(64));
        item.setFocusable(true);
        item.setClickable(true);
        item.setBackground(interactiveBackground(ROW_SURFACE, ROW_RADIUS_DP));
        item.setPadding(dp(14), dp(10), dp(14), dp(10));

        LinearLayout copy = new LinearLayout(this);
        copy.setOrientation(LinearLayout.VERTICAL);
        copy.addView(text(label, 14, PRIMARY, true));
        copy.addView(text(detail, 12, SECONDARY, false), marginTop(3));
        item.addView(copy, new LinearLayout.LayoutParams(0, -2, 1));
        TextView arrow = text("›", 22, SECONDARY, false);
        item.addView(arrow, new LinearLayout.LayoutParams(dp(22), -2));
        item.setOnClickListener(view -> action.run());
        parent.addView(item, rowParams(8));
    }

    private void refreshDashboard(boolean refreshNotification) {
        if (accessState == null) return;
        boolean accessGranted = MuteoraListener.hasListenerAccess(this);
        accessState.setText(getString(accessGranted ? R.string.active : R.string.inactive));
        int statusColor = accessGranted ? GREEN : RED;
        accessState.setTextColor(statusColor);
        statusIndicator.setTextColor(statusColor);
        statusCard.setContentDescription(getString(R.string.notification_access_status_description,
                getString(accessGranted ? R.string.active : R.string.inactive)));
        spotifyState.setText(accessGranted
                ? conciseSpotifyStatus(prefs.getString(MuteoraListener.KEY_STATUS, ""))
                : getString(R.string.notification_access_required));
        adCount.setText(String.valueOf(prefs.getInt(MuteoraListener.KEY_ADS_MUTED, 0)));
        if (refreshNotification) MuteoraListener.refreshNotification(this, accessGranted);
    }

    private String conciseSpotifyStatus(String status) {
        if (status == null || status.isEmpty()) return getString(R.string.checking_spotify);
        if (status.contains("Advertisement")) return getString(R.string.spotify_advertisement);
        if (status.contains("Playing music")) return getString(R.string.spotify_playing);
        if (status.contains("Not connected") || status.contains("Waiting for playback")) {
            return getString(R.string.spotify_waiting);
        }
        return getString(R.string.checking_spotify);
    }

    private void requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
        }
    }

    private void openSettings(String action) {
        try {
            startActivity(new Intent(action));
        } catch (ActivityNotFoundException e) {
            startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:" + getPackageName())));
        }
    }

    private void openNotificationAccessSettings() {
        Intent intent = new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS);
        if (Build.VERSION.SDK_INT >= 30) {
            intent.setAction(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS);
            intent.putExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME,
                    new ComponentName(this, MuteoraListener.class).flattenToString());
        }
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException e) {
            openSettings(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS);
        }
    }

    private LinearLayout card(int radius) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(rounded(SURFACE, radius));
        return card;
    }

    private LinearLayout row() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        return row;
    }

    private TextView text(String value, float size, int color, boolean strong) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setLetterSpacing(strong ? -0.035f : -0.02f);
        view.setTypeface(Typeface.create(strong ? "sans-serif-medium" : "sans-serif", Typeface.NORMAL));
        return view;
    }

    private GradientDrawable rounded(int color, int radiusDp) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radiusDp));
        return drawable;
    }

    private RippleDrawable interactiveBackground(int color, int radiusDp) {
        int rippleColor = 0x26FFFFFF;
        return new RippleDrawable(ColorStateList.valueOf(rippleColor),
                new SquircleDrawable(color, dp(radiusDp)),
                new SquircleDrawable(Color.WHITE, dp(radiusDp)));
    }

    private LinearLayout.LayoutParams marginTop(int topDp) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.topMargin = dp(topDp);
        return params;
    }

    private LinearLayout.LayoutParams rowParams(int topDp) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.topMargin = dp(topDp);
        return params;
    }

    private int dp(int value) {
        return Math.round(value * density);
    }

    private static final class SquircleDrawable extends Drawable {
        private static final float CURVE_INSET = 0.45f;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private final float cornerRadius;
        private int color;

        SquircleDrawable(int color, float cornerRadius) {
            this.color = color;
            this.cornerRadius = cornerRadius;
            paint.setStyle(Paint.Style.FILL);
        }

        @Override protected void onBoundsChange(Rect bounds) {
            float width = bounds.width();
            float height = bounds.height();
            float radius = Math.min(cornerRadius, Math.min(width, height) / 2f);
            float curve = radius * CURVE_INSET;
            float left = bounds.left;
            float top = bounds.top;
            float right = bounds.right;
            float bottom = bounds.bottom;

            path.reset();
            path.moveTo(left + radius, top);
            path.lineTo(right - radius, top);
            path.cubicTo(right - radius + curve, top, right, top + radius - curve,
                    right, top + radius);
            path.lineTo(right, bottom - radius);
            path.cubicTo(right, bottom - radius + curve, right - radius + curve, bottom,
                    right - radius, bottom);
            path.lineTo(left + radius, bottom);
            path.cubicTo(left + radius - curve, bottom, left, bottom - radius + curve,
                    left, bottom - radius);
            path.lineTo(left, top + radius);
            path.cubicTo(left, top + radius - curve, left + radius - curve, top,
                    left + radius, top);
            path.close();
        }

        @Override public void draw(Canvas canvas) {
            paint.setColor(color);
            canvas.drawPath(path, paint);
        }

        @Override public void setAlpha(int alpha) {
            paint.setAlpha(alpha);
            invalidateSelf();
        }

        @Override public void setColorFilter(ColorFilter colorFilter) {
            paint.setColorFilter(colorFilter);
            invalidateSelf();
        }

        @Override public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }
}
