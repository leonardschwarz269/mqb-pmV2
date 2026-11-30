package com.mqbcoding.stats;

import android.Manifest;
import android.content.ComponentName;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.preference.PreferenceManager;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.Log;
import android.widget.Button;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.github.martoreto.aauto.vex.CarStatsClient;
import com.mqbcoding.stats.telemetry.ConfigBackupManager;
import com.mqbcoding.stats.telemetry.DemoTelemetryProvider;
import com.mqbcoding.stats.telemetry.TelemetrySource;
import com.mqbcoding.stats.ui.CoolwalkPreviewActivity;
import com.mqbcoding.stats.ui.DashboardPreviewView;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public class SettingsActivity extends AppCompatActivity {
    private static final String TAG = "SettingsActivity";
    private static final int REQUEST_PERMISSIONS = 0;
    private static final int REQUEST_LOCATION_PERMISSION = 5;

    public static final String PREF_LOCATION = "useGoogleGeocoding";
    public static final String PREF_NOTIF_PROMPT_SHOWN = "pref_notif_prompt_shown";

    private DashboardPreviewView mPreviewView;
    private Button mBtnPreviewDemo;
    private Button mBtnPreviewAlarm;
    private final DemoTelemetryProvider mDemoProvider = new DemoTelemetryProvider();
    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private boolean mDemoTicking = false;
    private boolean mAlarmTestActive = false;
    private boolean mVexPermissionsRequested;

    private final ActivityResultLauncher<String> mExportLauncher = registerForActivityResult(
            new ActivityResultContracts.CreateDocument("application/json"),
            this::handleExportUri
    );

    private final ActivityResultLauncher<String[]> mImportLauncher = registerForActivityResult(
            new ActivityResultContracts.OpenDocument(),
            this::handleImportUri
    );

    private final Runnable mDemoTick = new Runnable() {
        @Override
        public void run() {
            if (!mDemoTicking || mPreviewView == null) return;
            mDemoProvider.setOverheatSimulation(mAlarmTestActive);
            mPreviewView.updateFromMeasurements(mDemoProvider.advance(0.25));
            mHandler.postDelayed(this, 250L);
        }
    };

    private final SharedPreferences.OnSharedPreferenceChangeListener mPreviewPrefListener =
            (sharedPreferences, key) -> syncPreviewFromPreferences();

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);
        Toolbar toolbar = findViewById(R.id.toolbar);
        if (toolbar != null) {
            setSupportActionBar(toolbar);
        }

        mPreviewView = findViewById(R.id.settingsDashboardPreview);
        mBtnPreviewDemo = findViewById(R.id.btnPreviewDemo);
        mBtnPreviewAlarm = findViewById(R.id.btnPreviewAlarm);
        Button btnOpenCoolwalk = findViewById(R.id.btnOpenCoolwalk);

        if (mPreviewView != null) {
            mPreviewView.setCompactMode(true);
        }

        if (mBtnPreviewDemo != null) {
            mBtnPreviewDemo.setOnClickListener(v -> {
                SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(this);
                boolean next = !prefs.getBoolean("demoModeActive", false);
                prefs.edit().putBoolean("demoModeActive", next).apply();
                syncPreviewFromPreferences();
            });
        }

        if (mBtnPreviewAlarm != null) {
            mBtnPreviewAlarm.setOnClickListener(v -> {
                mAlarmTestActive = !mAlarmTestActive;
                SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(this);
                prefs.edit().putBoolean("demoOverheatActive", mAlarmTestActive).apply();
                syncPreviewFromPreferences();
            });
        }

        if (btnOpenCoolwalk != null) {
            btnOpenCoolwalk.setOnClickListener(v ->
                    startActivity(new Intent(this, CoolwalkPreviewActivity.class)));
        }

        syncPreviewFromPreferences();
        showNotificationServiceConfirmDialogIfNeeded();
    }

    private void syncPreviewFromPreferences() {
        if (mPreviewView == null) return;
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(this);

        String theme = prefs.getString("selectedTheme", "VW R Digital");
        mPreviewView.setThemeName(theme != null ? theme : "VW R Digital");

        TelemetrySource src = TelemetrySource.fromPref(prefs.getString("telemetrySource", "auto"));
        boolean demoEnabled = prefs.getBoolean("demoModeActive", false) || src == TelemetrySource.DEMO;
        mAlarmTestActive = prefs.getBoolean("demoOverheatActive", mAlarmTestActive);
        mDemoProvider.setPreset(DemoTelemetryProvider.DrivingPreset.fromPref(prefs.getString("demoPreset", "sport")));
        mDemoProvider.setOverheatSimulation(mAlarmTestActive);

        if (demoEnabled) {
            mPreviewView.setSourceLabel(getString(R.string.source_badge_demo));
        } else if (src == TelemetrySource.TORQUE) {
            mPreviewView.setSourceLabel(getString(R.string.source_badge_torque));
        } else {
            mPreviewView.setSourceLabel(getString(R.string.source_badge_exlap));
        }

        float oilThresh = 120f;
        float batThresh = 11.8f;
        try {
            oilThresh = Float.parseFloat(prefs.getString("oilOverheatThreshold", "120"));
        } catch (NumberFormatException ignored) { }
        try {
            batThresh = Float.parseFloat(prefs.getString("batteryLowThreshold", "11.8"));
        } catch (NumberFormatException ignored) { }
        boolean alarmEnabled = prefs.getBoolean("oilOverheatAlarmActive", true)
                || prefs.getBoolean("batteryLowAlarmActive", true);
        mPreviewView.setThresholds(oilThresh, batThresh, alarmEnabled);
        mPreviewView.updateFromMeasurements(mDemoProvider.advance(0.0));

        if (mBtnPreviewDemo != null) {
            mBtnPreviewDemo.setAlpha(demoEnabled ? 1.0f : 0.72f);
        }
        if (mBtnPreviewAlarm != null) {
            mBtnPreviewAlarm.setAlpha(mAlarmTestActive ? 1.0f : 0.75f);
        }

        if (demoEnabled && !mDemoTicking) {
            mDemoTicking = true;
            mDemoProvider.start();
            mHandler.post(mDemoTick);
        } else if (!demoEnabled && mDemoTicking) {
            mDemoTicking = false;
            mDemoProvider.stop();
            mHandler.removeCallbacks(mDemoTick);
        }
    }

    public void exportSettingsBackup() {
        mExportLauncher.launch("mqb-monitor-settings.json");
    }

    public void importSettingsBackup() {
        mImportLauncher.launch(new String[]{"application/json", "text/plain", "*/*"});
    }

    private void handleExportUri(Uri uri) {
        if (uri == null) return;
        try (OutputStream out = getContentResolver().openOutputStream(uri)) {
            if (out != null) {
                SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(this);
                String json = ConfigBackupManager.exportToJson(prefs);
                out.write(json.getBytes(StandardCharsets.UTF_8));
                Toast.makeText(this, R.string.backup_export_ok, Toast.LENGTH_SHORT).show();
            }
        } catch (Exception e) {
            Toast.makeText(this, getString(R.string.backup_export_failed, e.getMessage()), Toast.LENGTH_LONG).show();
        }
    }

    private void handleImportUri(Uri uri) {
        if (uri == null) return;
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(getContentResolver().openInputStream(uri), StandardCharsets.UTF_8))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line).append('\n');
            }
            SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(this);
            int restored = ConfigBackupManager.importFromJson(sb.toString(), prefs);
            syncPreviewFromPreferences();
            Toast.makeText(this, getString(R.string.backup_import_ok, restored), Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(this, getString(R.string.backup_import_failed, e.getMessage()), Toast.LENGTH_LONG).show();
        }
    }

    public void openNotificationAccess() {
        startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
    }

    private boolean isNotificationServiceEnabled() {
        String pkgName = getPackageName();
        final String flat = Settings.Secure.getString(getContentResolver(),
                "enabled_notification_listeners");
        if (!TextUtils.isEmpty(flat)) {
            final String[] names = flat.split(":");
            for (String name : names) {
                final ComponentName cn = ComponentName.unflattenFromString(name);
                if (cn != null && TextUtils.equals(pkgName, cn.getPackageName())) {
                    return true;
                }
            }
        }
        return false;
    }

    private void showNotificationServiceConfirmDialogIfNeeded() {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(this);
        if (!isNotificationServiceEnabled() && !prefs.getBoolean(PREF_NOTIF_PROMPT_SHOWN, false)) {
            prefs.edit().putBoolean(PREF_NOTIF_PROMPT_SHOWN, true).apply();
            new AlertDialog.Builder(this)
                    .setMessage(R.string.notification_access_dialog_message)
                    .setTitle(R.string.notification_access_dialog_title)
                    .setIconAttribute(android.R.attr.alertDialogIcon)
                    .setCancelable(true)
                    .setPositiveButton(android.R.string.ok, new DialogInterface.OnClickListener() {
                        public void onClick(DialogInterface dialog, int id) {
                            openNotificationAccess();
                        }
                    })
                    .setNegativeButton(android.R.string.cancel, null)
                    .create().show();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        PreferenceManager.getDefaultSharedPreferences(this)
                .registerOnSharedPreferenceChangeListener(mPreviewPrefListener);
        syncPreviewFromPreferences();

        List<String> permissionsToRequest = new ArrayList<>();
        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.Q) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE)
                    != PackageManager.PERMISSION_GRANTED) {
                permissionsToRequest.add(Manifest.permission.WRITE_EXTERNAL_STORAGE);
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                permissionsToRequest.add(Manifest.permission.POST_NOTIFICATIONS);
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT)
                    != PackageManager.PERMISSION_GRANTED) {
                permissionsToRequest.add(Manifest.permission.BLUETOOTH_CONNECT);
            }
        }

        // CAR_VENDOR_EXTENSION — не обычное runtime-разрешение: его выдаёт Android Auto.
        // Его запрашивает провайдер через CarStatsClient. Раньше permission лежал в
        // этом batch, а return пропускал вызов провайдера на Android 13.
        requestVexProviderPermissions();

        if (!permissionsToRequest.isEmpty()) {
            ActivityCompat.requestPermissions(this,
                    permissionsToRequest.toArray(new String[0]),
                    REQUEST_PERMISSIONS);
            return;
        }
        checkLocationPermissions();
    }

    private void requestVexProviderPermissions() {
        if (mVexPermissionsRequested) {
            return;
        }
        try {
            // Провайдера ещё нет — нечего запрашивать и нечего фиксировать флагом.
            if (CarStatsClient.getProviderInfos(this).isEmpty()) {
                return;
            }
            CarStatsClient.requestPermissions(this);
            mVexPermissionsRequested = true;
        } catch (Exception e) {
            Log.w(TAG, "Unable to request VEX provider permissions", e);
        }
    }

    @Override
    protected void onPause() {
        mDemoTicking = false;
        mDemoProvider.stop();
        mHandler.removeCallbacks(mDemoTick);
        PreferenceManager.getDefaultSharedPreferences(this)
                .unregisterOnSharedPreferenceChangeListener(mPreviewPrefListener);
        super.onPause();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_PERMISSIONS) {
            // Локацию запросит onResume после обработки результата, чтобы не держать два диалога одновременно.
            return;
        }
        if (requestCode == REQUEST_LOCATION_PERMISSION) {
            if (grantResults.length == 1 && grantResults[0] != PackageManager.PERMISSION_GRANTED) {
                Toast.makeText(getApplicationContext(),
                        R.string.location_permission_denied_toast, Toast.LENGTH_LONG).show();
                SharedPreferences settings = PreferenceManager.getDefaultSharedPreferences(this);
                settings.edit().putBoolean(PREF_LOCATION, false).apply();
            }
        }
    }

    void checkLocationPermissions() {
        SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(this);
        if (preferences.getBoolean(PREF_LOCATION, false)) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                    != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this,
                        new String[]{Manifest.permission.ACCESS_FINE_LOCATION},
                        REQUEST_LOCATION_PERMISSION);
            }
        }
    }
}
