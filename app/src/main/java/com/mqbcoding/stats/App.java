package com.mqbcoding.stats;

import android.app.Application;
import android.preference.PreferenceManager;
import android.util.Log;

import java.io.File;
import java.io.FileWriter;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class App extends Application {
    private Thread.UncaughtExceptionHandler defaultExceptionHandler;

    @Override
    public void onCreate() {
        super.onCreate();
        PreferenceManager.setDefaultValues(this, R.xml.settings, false);

        defaultExceptionHandler = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler(new Thread.UncaughtExceptionHandler() {
            @Override
            public void uncaughtException(Thread t, Throwable e) {
                createCrashDump(t, e);
            }
        });
    }

    private void createCrashDump(Thread t, Throwable e) {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMddHH_mm_ss", Locale.US);
        File dir = getExternalFilesDir("CarLogs");
        if (dir != null) {
            if (!dir.exists()) {
                //noinspection ResultOfMethodCallIgnored
                dir.mkdirs();
            }
            File file = new File(dir, "crashlog_" + sdf.format(new Date()) + ".log");
            try (FileWriter writer = new FileWriter(file)) {
                writer.write("EXCEPTION OCCURRED ON " + Calendar.getInstance().getTime() + "!\n");
                writer.write(getStackTrace(e));
                writer.write("-----\n");
            } catch (Exception ex) {
                Log.e("App", "uncaughtException: " + ex.getLocalizedMessage());
            }
        }
        if (defaultExceptionHandler != null) {
            defaultExceptionHandler.uncaughtException(t, e);
        }
    }

    private static String getStackTrace(Throwable ex) {
        StringWriter sw = new StringWriter();
        ex.printStackTrace(new PrintWriter(sw));
        return sw.toString();
    }
}
