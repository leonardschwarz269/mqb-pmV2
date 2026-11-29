package com.mqbcoding.stats;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.os.Binder;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.util.Log;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;

import com.github.martoreto.aauto.vex.CarStatsClient;

import java.io.File;

public class CarStatsService extends CarModeService {
    private static final String TAG = "CarStatsService";

    private static final int NOTIFICATION_ID = 1;
    public static final String NOTIFICATION_CHANNEL_ID = "car";

    private CarStatsClient mStatsClient;
    private CarStatsLogger mStatsLogger;
    private OilTempMonitor mOilTempMonitor;
    private EngineSpeedMonitor mEngineSpeedMonitor;
    private WheelStateMonitor mWheelStateMonitor;

    private final IBinder mBinder = new CarStatsBinder();

    @SuppressWarnings("unused")
    public class CarStatsBinder extends Binder {
        CarStatsClient getStatsClient() {
            return mStatsClient;
        }
        OilTempMonitor getOilTempMonitor() {
            return mOilTempMonitor;
        }
        WheelStateMonitor getWheelStateMonitor() {
            return mWheelStateMonitor;
        }
    }

    @Override
    public void onCreate() {
        super.onCreate();
        Log.d(TAG, "Service starting...");

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel mChannel = new NotificationChannel(NOTIFICATION_CHANNEL_ID,
                    getString(R.string.notification_channel_name),
                    NotificationManager.IMPORTANCE_LOW);
            mChannel.setDescription(getString(R.string.notification_channel_description));
            NotificationManager mNotificationManager =
                    (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            if (mNotificationManager != null) {
                mNotificationManager.createNotificationChannel(mChannel);
            }
        }

        mStatsClient = new CarStatsClient(this);

        mStatsLogger = new CarStatsLogger(this, mStatsClient, new Handler());
        mStatsLogger.registerListener(mStatsLoggerListener);
        mStatsClient.registerListener(mStatsLogger);

        mOilTempMonitor = new OilTempMonitor(this, new Handler());
        mStatsClient.registerListener(mOilTempMonitor);

        mEngineSpeedMonitor = new EngineSpeedMonitor(this, new Handler());
        mStatsClient.registerListener(mEngineSpeedMonitor);

        mWheelStateMonitor = new WheelStateMonitor(this, new Handler());
        mStatsClient.registerListener(mWheelStateMonitor);

        try {
            Log.i(TAG, "VEX providers visible: " + CarStatsClient.getProviderInfos(this).size());
            mStatsClient.start();
        } catch (Exception e) {
            Log.e(TAG, "Unable to start CarStatsClient", e);
        }
    }

    @Override
    protected int getNotificationId() {
        return NOTIFICATION_ID;
    }

    @Override
    protected Notification buildNotification() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationCompat.Builder notification = new NotificationCompat.Builder(this, NOTIFICATION_CHANNEL_ID)
                    .setContentTitle(getText(R.string.app_name))
                    .setContentText(getText(R.string.notification_service_text))
                    .setSmallIcon(R.drawable.ic_launcher);
            return notification.build();
        } else {
            return null;
        }
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return mBinder;
    }

    @Override
    public void onDestroy() {
        Log.d(TAG, "Service stopping.");

        if (mStatsLogger != null) {
            mStatsLogger.close();
            mStatsLogger = null;
        }
        if (mOilTempMonitor != null) {
            mOilTempMonitor.close();
            mOilTempMonitor = null;
        }
        if (mEngineSpeedMonitor != null) {
            mEngineSpeedMonitor.close();
            mEngineSpeedMonitor = null;
        }

        if (mStatsClient != null) {
            try {
                mStatsClient.stop();
            } catch (Exception e) {
                Log.w(TAG, "Unable to stop CarStatsClient", e);
            }
            mStatsClient = null;
        }

        super.onDestroy();
    }

    private final CarStatsLogger.Listener mStatsLoggerListener = new CarStatsLogger.Listener() {
        @Override
        public void onLogFileComplete(File logFile) {
            Log.d(TAG, "Telemetry log completed: " + (logFile != null ? logFile.getAbsolutePath() : "null"));
        }
    };
}
