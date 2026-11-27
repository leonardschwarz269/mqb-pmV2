package com.mqbcoding.stats;

import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.Bundle;
import android.preference.ListPreference;
import android.preference.Preference;
import android.preference.PreferenceFragment;
import android.preference.PreferenceManager;
import android.preference.SwitchPreference;
import android.util.Log;
import android.widget.ArrayAdapter;

import androidx.annotation.Nullable;

import com.github.martoreto.aauto.vex.CarStatsClient;

import java.io.IOException;

public class SettingsFragment extends PreferenceFragment {
    private static final String TAG = "PreferenceFragment";

    private static final Preference.OnPreferenceChangeListener sBindPreferenceSummaryToValueListener = new Preference.OnPreferenceChangeListener() {
        @Override
        public boolean onPreferenceChange(Preference preference, Object value) {
            Log.d(TAG, "Preference change: " + preference.getKey());
            String stringValue = value == null ? "" : value.toString();

            if (preference instanceof ListPreference) {
                ListPreference listPreference = (ListPreference) preference;
                int index = listPreference.findIndexOfValue(stringValue);
                preference.setSummary(index >= 0 ? listPreference.getEntries()[index] : null);
            } else if (preference instanceof TemperaturePreference) {
                return true;
            } else {
                preference.setSummary(stringValue);
            }
            return true;
        }
    };

    private static void bindPreferenceSummaryToValue(@Nullable Preference preference) {
        if (preference == null) return;
        preference.setOnPreferenceChangeListener(sBindPreferenceSummaryToValueListener);
        sBindPreferenceSummaryToValueListener.onPreferenceChange(preference,
                PreferenceManager
                        .getDefaultSharedPreferences(preference.getContext())
                        .getAll().get(preference.getKey()));
    }

    private final SharedPreferences.OnSharedPreferenceChangeListener sharedPrefChangeListener =
            new SharedPreferences.OnSharedPreferenceChangeListener() {
                @Override
                public void onSharedPreferenceChanged(SharedPreferences sharedPreferences, String key) {
                    if (SettingsActivity.PREF_LOCATION.equals(key)) {
                        Preference pref = findPreference(SettingsActivity.PREF_LOCATION);
                        if (pref instanceof SwitchPreference) {
                            ((SwitchPreference) pref).setChecked(
                                    sharedPreferences.getBoolean(SettingsActivity.PREF_LOCATION, false));
                        }
                    } else if ("demoModeActive".equals(key)) {
                        Preference pref = findPreference("demoModeActive");
                        if (pref instanceof SwitchPreference) {
                            ((SwitchPreference) pref).setChecked(
                                    sharedPreferences.getBoolean("demoModeActive", false));
                        }
                    }
                }
            };

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        addPreferencesFromResource(R.xml.settings);

        Preference mib3GuidePref = findPreference("mib3Guide");
        if (mib3GuidePref != null) {
            mib3GuidePref.setOnPreferenceClickListener(preference -> {
                new AlertDialog.Builder(getActivity())
                        .setTitle(R.string.mib3_guide_dialog_title)
                        .setMessage(R.string.mib3_guide_dialog_body)
                        .setPositiveButton(android.R.string.ok, null)
                        .show();
                return true;
            });
        }

        Preference notifPref = findPreference("openNotificationAccess");
        if (notifPref != null) {
            notifPref.setOnPreferenceClickListener(preference -> {
                if (getActivity() instanceof SettingsActivity) {
                    ((SettingsActivity) getActivity()).openNotificationAccess();
                }
                return true;
            });
        }

        Preference exportPref = findPreference("exportConfig");
        if (exportPref != null) {
            exportPref.setOnPreferenceClickListener(preference -> {
                if (getActivity() instanceof SettingsActivity) {
                    ((SettingsActivity) getActivity()).exportSettingsBackup();
                }
                return true;
            });
        }

        Preference importPref = findPreference("importConfig");
        if (importPref != null) {
            importPref.setOnPreferenceClickListener(preference -> {
                if (getActivity() instanceof SettingsActivity) {
                    ((SettingsActivity) getActivity()).importSettingsBackup();
                }
                return true;
            });
        }

        Preference locationPref = findPreference(SettingsActivity.PREF_LOCATION);
        if (locationPref != null) {
            locationPref.setOnPreferenceClickListener(preference -> {
                if (getActivity() instanceof SettingsActivity) {
                    ((SettingsActivity) getActivity()).checkLocationPermissions();
                }
                return true;
            });
        }

        Preference listProvidersPref = findPreference("listProviders");
        if (listProvidersPref != null) {
            listProvidersPref.setOnPreferenceClickListener(preference -> {
                AlertDialog.Builder builder = new AlertDialog.Builder(getActivity());
                builder.setTitle(R.string.pref_providers);
                ArrayAdapter<CharSequence> adapter = new ArrayAdapter<>(getActivity(),
                        android.R.layout.simple_list_item_1);
                PackageManager pm = getActivity().getPackageManager();
                for (ResolveInfo i : CarStatsClient.getProviderInfos(getActivity())) {
                    adapter.add(i.serviceInfo.loadLabel(pm));
                }
                builder.setAdapter(adapter, null);
                builder.setPositiveButton(android.R.string.ok, null);
                builder.show();
                return true;
            });
        }

        PreferenceManager.getDefaultSharedPreferences(getActivity())
                .registerOnSharedPreferenceChangeListener(sharedPrefChangeListener);
    }

    @Override
    public void onResume() {
        super.onResume();

        bindPreferenceSummaryToValue(findPreference("telemetrySource"));
        bindPreferenceSummaryToValue(findPreference("demoPreset"));
        bindPreferenceSummaryToValue(findPreference("selectedTheme"));
        bindPreferenceSummaryToValue(findPreference("selectedFont"));
        bindPreferenceSummaryToValue(findPreference("selectedBackground"));
        bindPreferenceSummaryToValue(findPreference("oilTempThreshold"));
        bindPreferenceSummaryToValue(findPreference("oilOverheatThreshold"));
        bindPreferenceSummaryToValue(findPreference("batteryLowThreshold"));
        bindPreferenceSummaryToValue(findPreference("fueltanksize"));
        bindPreferenceSummaryToValue(findPreference("performanceTitle1"));
        bindPreferenceSummaryToValue(findPreference("performanceTitle2"));
        bindPreferenceSummaryToValue(findPreference("performanceTitle3"));
        bindPreferenceSummaryToValue(findPreference("engineSpeedSoundUpToGear"));
        bindPreferenceSummaryToValue(findPreference("engineSpeedESInform"));
        bindPreferenceSummaryToValue(findPreference("engineSpeedESHint"));
        bindPreferenceSummaryToValue(findPreference("engineSpeedESWarn"));

        Preference statsLoggerPref = findPreference(CarStatsLogger.PREF_ENABLED);
        if (statsLoggerPref != null && getActivity() != null) {
            try {
                statsLoggerPref.setSummary(
                        getString(R.string.pref_stats_logging_summary, CarStatsLogger.getLogsDir(getActivity())));
                statsLoggerPref.setEnabled(true);
            } catch (IOException e) {
                statsLoggerPref.setSummary(
                        getString(R.string.pref_stats_logging_not_available, e.toString()));
                statsLoggerPref.setEnabled(false);
            }
        }
    }
}
