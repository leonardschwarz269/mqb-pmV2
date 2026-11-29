package com.mqbcoding.stats;

import android.app.Notification;
import android.app.Service;
import android.app.UiModeManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ServiceInfo;
import android.content.res.Configuration;
import android.os.Build;
import android.util.Log;

import androidx.annotation.CallSuper;
import androidx.core.content.ContextCompat;

public abstract class CarModeService extends Service {

    private static final String TAG = "CarModeService";

    private boolean mForegroundStarted;

    @Override
    @CallSuper
    public void onCreate() {
        super.onCreate();
        IntentFilter intentFilter = new IntentFilter();
        intentFilter.addAction(UiModeManager.ACTION_EXIT_CAR_MODE);
        ContextCompat.registerReceiver(this, mBroadcastReceiver, intentFilter, ContextCompat.RECEIVER_NOT_EXPORTED);
    }

    @Override
    public void onDestroy() {
        try {
            unregisterReceiver(mBroadcastReceiver);
        } catch (IllegalArgumentException ignored) {
        }
        super.onDestroy();
    }

    @Override
    public void onTimeout(int startId, int fgsType) {
        stopSelf(startId);
    }

    @Override
    @CallSuper
    public int onStartCommand(Intent intent, int flags, int startId) {
        // FGS должен быть объявлен до stopSelf(): на Android 12+ вызов
        // startForegroundService без timely startForeground приводит к крашу.
        if (!mForegroundStarted) {
            try {
                Notification notification = buildNotification();
                if (notification != null) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        startForeground(getNotificationId(), notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC);
                    } else {
                        startForeground(getNotificationId(), notification);
                    }
                }
                mForegroundStarted = true;
            } catch (Exception e) {
                Log.e(TAG, "Unable to start foreground service", e);
                mForegroundStarted = false;
                return START_NOT_STICKY;
            }
        }

        UiModeManager uiModeManager = (UiModeManager) getSystemService(Context.UI_MODE_SERVICE);
        if (uiModeManager != null && uiModeManager.getCurrentModeType() != Configuration.UI_MODE_TYPE_CAR) {
            stopSelf(startId);
        }

        return START_STICKY;
    }

    private final BroadcastReceiver mBroadcastReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (UiModeManager.ACTION_EXIT_CAR_MODE.equals(intent.getAction())) {
                stopSelf();
            }
        }
    };

    protected abstract int getNotificationId();
    protected abstract Notification buildNotification();
}
