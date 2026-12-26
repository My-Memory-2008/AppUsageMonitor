package com.appmonitor;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.app.usage.UsageStats;
import android.app.usage.UsageStatsManager;
import android.content.Context;
import android.content.Intent;
import android.database.sqlite.SQLiteDatabase;
import android.os.Build;
import android.os.IBinder;
import androidx.core.app.NotificationCompat;
import java.util.List;

public class UsageMonitorService extends Service {

    public static boolean isRunning = false;
    private SQLiteDatabase db;
    private String lastApp = null;
    private Thread monitorThread;

    @Override
    public void onCreate() {
        super.onCreate();
        db = openOrCreateDatabase("app_usage.db", MODE_PRIVATE, null);
        db.execSQL("CREATE TABLE IF NOT EXISTS usage_logs (" +
                   "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                   "package_name TEXT, " +
                   "start_time REAL, " +
                   "end_time REAL, " +
                   "duration REAL)");
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        isRunning = true;
        startForeground();
        startMonitoring();
        return START_STICKY;
    }

    private void startForeground() {
        String channelId = "usage_monitor_channel";
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                channelId,
                "Usage Monitor",
                NotificationManager.IMPORTANCE_LOW
            );
            NotificationManager manager = getSystemService(NotificationManager.class);
            manager.createNotificationChannel(channel);
        }

        Notification notification = new NotificationCompat.Builder(this, channelId)
            .setContentTitle("App Usage Monitor")
            .setContentText("Monitoring app usage in background")
            .setSmallIcon(android.R.drawable.ic_menu_info_details)
            .build();

        startForeground(1, notification);
    }

    private void startMonitoring() {
        monitorThread = new Thread(new Runnable() {
            @Override
            public void run() {
                while (isRunning) {
                    try {
                        String currentApp = getTopApp();
                        if (currentApp != null && !currentApp.equals(lastApp)) {
                            logTransition(currentApp, lastApp);
                            lastApp = currentApp;
                        }
                        Thread.sleep(3000);
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                }
            }
        });
        monitorThread.start();
    }

    private String getTopApp() {
        UsageStatsManager usageStatsManager = (UsageStatsManager) getSystemService(Context.USAGE_STATS_SERVICE);
        long endTime = System.currentTimeMillis();
        long beginTime = endTime - 5000;
        
        List<UsageStats> usageStatsList = usageStatsManager.queryUsageStats(
            UsageStatsManager.INTERVAL_BEST, beginTime, endTime);
        
        String topApp = null;
        long maxTime = 0;
        
        for (UsageStats stat : usageStatsList) {
            long lastTime = stat.getLastTimeUsed();
            if (lastTime > maxTime) {
                maxTime = lastTime;
                topApp = stat.getPackageName();
            }
        }
        
        return topApp;
    }

    private void logTransition(String currentApp, String lastApp) {
        double now = System.currentTimeMillis() / 1000.0;
        
        if (lastApp != null) {
            db.execSQL("UPDATE usage_logs SET end_time = ?, duration = ? - start_time " +
                      "WHERE package_name = ? AND end_time IS NULL " +
                      "ORDER BY start_time DESC LIMIT 1",
                      new Object[]{now, now, lastApp});
        }
        
        if (currentApp != null) {
            db.execSQL("INSERT INTO usage_logs (package_name, start_time) VALUES (?, ?)",
                      new Object[]{currentApp, now});
        }
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        isRunning = false;
        if (monitorThread != null) {
            monitorThread.interrupt();
        }
        if (db != null) {
            db.close();
        }
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
