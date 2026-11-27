package com.mqbcoding.stats;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.preference.PreferenceManager;
import android.util.Log;

import com.github.martoreto.aauto.vex.CarStatsClient;
import com.github.martoreto.aauto.vex.FieldSchema;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;
import java.util.zip.GZIPOutputStream;

public class CarStatsLogger implements CarStatsClient.Listener {
    private static final String TAG = "CarStatsLogger";

    private static final DateFormat LOG_FILENAME_DATE_FORMAT =
            new SimpleDateFormat("yyyyMMddHHmmss", Locale.US);
    private static final DateFormat JSON_DATE_FORMAT;

    private static final int AUTO_SYNC_TIMEOUT_MS = 60000;

    public static final String PREF_ENABLED = "statsLoggingActive";

    static {
        JSON_DATE_FORMAT = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSSSSS", Locale.US);
        JSON_DATE_FORMAT.setTimeZone(TimeZone.getTimeZone("UTC"));
    }

    private boolean mIsEnabled;
    private final Context mContext;
    private final String mPrefix;
    private final CarStatsClient mCarStatsClient;
    private GZIPOutputStream mLogStream;
    private Writer mLogWriter;
    private File mLogFile;
    private final Collection<Listener> mListeners = new ArrayList<>();
    private final Handler mHandler;
    private final Gson mGson = new Gson();
    private boolean schemaNeedsUpdate = true;

    public CarStatsLogger(Context context, CarStatsClient statsClient, Handler handler, String prefix) {
        super();
        mContext = context.getApplicationContext();
        mHandler = handler;
        mPrefix = prefix;
        mCarStatsClient = statsClient;

        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(mContext);
        sharedPreferences.registerOnSharedPreferenceChangeListener(mPreferencesListener);
        readPreferences(sharedPreferences);
    }

    public CarStatsLogger(Context context, CarStatsClient statsClient, Handler handler) {
        this(context, statsClient, handler, "car");
    }

    private void readPreferences(SharedPreferences preferences) {
        mIsEnabled = preferences.getBoolean(PREF_ENABLED, true);
    }

    @SuppressWarnings("FieldCanBeLocal")
    private final SharedPreferences.OnSharedPreferenceChangeListener mPreferencesListener = new SharedPreferences.OnSharedPreferenceChangeListener() {
        @Override
        public void onSharedPreferenceChanged(SharedPreferences sharedPreferences, String s) {
            readPreferences(sharedPreferences);
        }
    };

    public interface Listener {
        void onLogFileComplete(File logFile);
    }

    private void scheduleSyncTimeout() {
        mHandler.removeCallbacks(mSync);
        mHandler.postDelayed(mSync, AUTO_SYNC_TIMEOUT_MS);
    }

    private final Runnable mSync = new Runnable() {
        @Override
        public void run() {
            Log.d(TAG, "Auto-sync");
            close();
        }
    };

    @Override
    public void onNewMeasurements(String provider, Date date, Map<String, Object> values) {
        if (!mIsEnabled) {
            return;
        }
        try {
            createLogStream();
            if (mLogWriter != null) {
                Map<String, Object> o = new HashMap<>();
                o.put("timestamp", JSON_DATE_FORMAT.format(date));
                for (Map.Entry<String, Object> measurement : values.entrySet()) {
                    String key = makeJsonKey(measurement.getKey());
                    o.put(key, measurement.getValue());
                }
                mLogWriter.write(mGson.toJson(o));
                mLogWriter.write('\n');
                scheduleSyncTimeout();
            }
        } catch (Exception e) {
            Log.w(TAG, "Error saving measurements", e);
            close();
        }
    }

    public static String makeJsonKey(String key) {
        return key.replaceAll("[^a-zA-Z0-9.]", "_");
    }

    @Override
    public void onSchemaChanged() {
        schemaNeedsUpdate = true;
    }

    public static File getLogsDir(Context context) throws IOException {
        File logsDir = context.getExternalFilesDir("CarLogs");
        if (logsDir == null) {
            logsDir = new File(context.getFilesDir(), "CarLogs");
        }
        if (!logsDir.exists() && !logsDir.mkdirs()) {
            Log.e(TAG, "Failed to create CarLogs folder: " + logsDir.getAbsolutePath());
            throw new IOException("Failed to create CarLogs folder");
        }
        return logsDir;
    }

    public static File getSchemaFile(Context context) throws IOException {
        return new File(getLogsDir(context), "schema.json");
    }

    private synchronized void createLogStream() throws IOException {
        if (schemaNeedsUpdate) {
            updateSchema();
        }
        if (mLogWriter != null) {
            return;
        }
        String formattedDate = LOG_FILENAME_DATE_FORMAT.format(new Date());
        mLogFile = new File(getLogsDir(mContext), mPrefix + "-" + formattedDate + ".log.gz");
        mLogStream = new GZIPOutputStream(new FileOutputStream(mLogFile));
        mLogWriter = new OutputStreamWriter(mLogStream, StandardCharsets.UTF_8);
        Log.i(TAG, "Started log file: " + mLogFile.getAbsolutePath());
    }

    private void updateSchema() throws IOException {
        Log.d(TAG, "Updating schema...");
        Map<String, Object> schema = null;
        File schemaFile = getSchemaFile(mContext);
        Type type = new TypeToken<Map<String, Object>>() {}.getType();
        if (schemaFile.exists()) {
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(new FileInputStream(schemaFile), StandardCharsets.UTF_8))) {
                schema = mGson.fromJson(reader, type);
            }
        }
        if (schema == null) {
            schema = new HashMap<>();
        }
        for (Map.Entry<String, FieldSchema> e : mCarStatsClient.getSchema().entrySet()) {
            if (!schema.containsKey(e.getKey())) {
                Log.d(TAG, "  New schema key: " + e.getKey() + " " + mGson.toJson(e.getValue()));
            }
        }
        schema.putAll(mCarStatsClient.getSchema());
        try (Writer writer = new OutputStreamWriter(new FileOutputStream(schemaFile), StandardCharsets.UTF_8)) {
            writer.write(mGson.toJson(schema, type));
        }
        schemaNeedsUpdate = false;
    }

    public synchronized void close() {
        if (mLogWriter != null) {
            try {
                mLogWriter.flush();
                mLogWriter.close();
            } catch (Exception e) {
                Log.e(TAG, "Error closing log stream", e);
            }
            try {
                if (mLogStream != null) {
                    mLogStream.close();
                }
            } catch (IOException e) {
                Log.e(TAG, "Error closing log stream", e);
            }
            for (Listener listener : mListeners) {
                try {
                    listener.onLogFileComplete(mLogFile);
                } catch (Exception e) {
                    Log.e(TAG, "Error from listener", e);
                }
            }
            mLogWriter = null;
            mLogStream = null;
            mLogFile = null;
            mHandler.removeCallbacks(mSync);
        }
    }

    public void registerListener(Listener listener) {
        mListeners.add(listener);
    }
}
