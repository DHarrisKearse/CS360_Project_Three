package com.mobile2app.stockroom;

import android.Manifest;
import android.os.Bundle;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.provider.Settings;
import android.widget.EditText;
import android.widget.Switch;
import android.widget.TextView;

/** Permission denial disables only SMS; the rest of the warehouse workflow remains usable. */
public class SmsPermissionActivity extends BaseActivity {
    private static final int REQUEST_SMS = 201;
    private boolean denied;
    @Override public void onCreate(Bundle state) {
        super.onCreate(state); if (!requireLogin()) return;
        setContentView(R.layout.activity_sms_permission);
        if (state != null) denied = state.getBoolean("denied");
        findViewById(R.id.back).setOnClickListener(v -> finish());
        findViewById(R.id.continue_inventory).setOnClickListener(v -> finish());
        findViewById(R.id.allow_sms).setOnClickListener(v -> {
            if (checkSelfPermission(Manifest.permission.SEND_SMS) != PackageManager.PERMISSION_GRANTED) requestPermissions(new String[]{Manifest.permission.SEND_SMS}, REQUEST_SMS);
            else updatePermissionState();
        });
        findViewById(R.id.open_settings).setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName()))));
        findViewById(R.id.save_sms).setOnClickListener(v -> saveSettings());
        if (state == null) work(() -> app().database().settings(userId()), settings -> {
            ((EditText)findViewById(R.id.recipient_phone)).setText(settings.phone);
            ((Switch)findViewById(R.id.enable_alerts)).setChecked(settings.enabled && allowed());
        });
    }
    @Override protected void onResume() { super.onResume(); if (findViewById(R.id.permission_status) != null) updatePermissionState(); }
    @Override public void onSaveInstanceState(Bundle state) { state.putBoolean("denied", denied); super.onSaveInstanceState(state); }
    @Override public void onRequestPermissionsResult(int code, String[] permissions, int[] grants) {
        super.onRequestPermissionsResult(code, permissions, grants);
        if (code == REQUEST_SMS) { denied = grants.length == 0 || grants[0] != PackageManager.PERMISSION_GRANTED; updatePermissionState(); }
    }
    private boolean allowed() { return checkSelfPermission(Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED; }
    private void updatePermissionState() {
        boolean capable = getPackageManager().hasSystemFeature(PackageManager.FEATURE_TELEPHONY);
        boolean granted = capable && allowed();
        ((TextView)findViewById(R.id.permission_status)).setText(!capable ? R.string.no_telephony : granted ? R.string.permission_granted : denied ? R.string.permission_denied : R.string.permission_not_granted);
        ((TextView)findViewById(R.id.permission_detail)).setText(!capable ? R.string.no_telephony_detail : granted ? R.string.permission_allowed_detail : R.string.permission_off_detail);
        findViewById(R.id.allow_sms).setEnabled(capable && !granted);
        Switch toggle = findViewById(R.id.enable_alerts); toggle.setEnabled(granted); if (!granted) toggle.setChecked(false);
    }
    private void saveSettings() {
        String phone = ((EditText)findViewById(R.id.recipient_phone)).getText().toString();
        boolean enabled = allowed() && ((Switch)findViewById(R.id.enable_alerts)).isChecked();
        long account = userId(); findViewById(R.id.save_sms).setEnabled(false);
        work(() -> { app().database().saveSettings(account, phone, enabled); return true; }, success -> {
            findViewById(R.id.save_sms).setEnabled(true); message(enabled ? "SMS settings saved. Zero-stock alerts are enabled." : "Settings saved. SMS alerts are off.");
        });
    }
    @Override protected void onWorkError(Exception error) { findViewById(R.id.save_sms).setEnabled(true); super.onWorkError(error); }
}
