// package com.appmonitor;

// import android.app.Notification;
// import android.app.NotificationChannel;
// import android.app.NotificationManager;
// import android.app.Service;
// import android.app.usage.UsageStats;
// import android.app.usage.UsageStatsManager;
// import android.content.ContentValues;
// import android.content.Context;
// import android.content.Intent;
// import android.database.sqlite.SQLiteDatabase;
// import android.os.Build;
// import android.os.IBinder;
// import androidx.core.app.NotificationCompat;
// import java.util.List;

// public class UsageMonitorService extends Service {
//     public static boolean isRunning = false;
//     private SQLiteDatabase db;
//     private String lastApp = null;
//     private long openRowId = -1;   // id of the currently-open usage row
//     private Thread monitorThread;

//     @Override
//     public void onCreate() {
//         super.onCreate();
//         db = openOrCreateDatabase("app_usage.db", MODE_PRIVATE, null);
//         db.execSQL("CREATE TABLE IF NOT EXISTS usage_logs (" +
//                 "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
//                 "package_name TEXT, " +
//                 "start_time REAL, " +
//                 "end_time REAL, " +
//                 "duration REAL)");
//     }

//     @Override
//     public int onStartCommand(Intent intent, int flags, int startId) {
//         isRunning = true;
//         lastApp = null;
//         openRowId = -1;
//         // Close any dangling open rows left from a previous session (no LIMIT = valid on Android)
//         try {
//             double now = System.currentTimeMillis() / 1000.0;
//             db.execSQL("UPDATE usage_logs SET end_time = ?, duration = ? - start_time WHERE end_time IS NULL",
//                     new Object[]{now, now});
//         } catch (Exception ignored) { }
//         startForeground();
//         startMonitoring();
//         return START_STICKY;
//     }

//     private void startForeground() {
//         String channelId = "usage_monitor_channel";
//         if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
//             NotificationChannel channel = new NotificationChannel(
//                     channelId, "Usage Monitor", NotificationManager.IMPORTANCE_LOW);
//             getSystemService(NotificationManager.class).createNotificationChannel(channel);
//         }
//         Notification notification = new NotificationCompat.Builder(this, channelId)
//                 .setContentTitle("App Usage Monitor")
//                 .setContentText("Monitoring app usage in background")
//                 .setSmallIcon(android.R.drawable.ic_menu_info_details)
//                 .build();
//         startForeground(1, notification);
//     }

//     private void startMonitoring() {
//         monitorThread = new Thread(() -> {
//             while (isRunning) {
//                 try {
//                     String currentApp = getTopApp();
//                     if (currentApp != null && !currentApp.equals(lastApp)) {
//                         logTransition(currentApp);
//                         lastApp = currentApp;   // always advance, even if a write failed
//                     }
//                     Thread.sleep(3000);
//                 } catch (Exception e) {
//                     e.printStackTrace();
//                 }
//             }
//         });
//         monitorThread.start();
//     }

//     private String getTopApp() {
//         UsageStatsManager u = (UsageStatsManager) getSystemService(Context.USAGE_STATS_SERVICE);
//         long end = System.currentTimeMillis();
//         long begin = end - 10000;   // 10s window for more reliable detection
//         List<UsageStats> list = u.queryUsageStats(UsageStatsManager.INTERVAL_BEST, begin, end);
//         String top = null;
//         long max = 0;
//         for (UsageStats s : list) {
//             if (s.getLastTimeUsed() > max) {
//                 max = s.getLastTimeUsed();
//                 top = s.getPackageName();
//             }
//         }
//         return top;
//     }

//     private void logTransition(String currentApp) {
//         double now = System.currentTimeMillis() / 1000.0;
//         // 1) Close the previously-open row by its id (plain WHERE id = ? is fully supported)
//         if (openRowId != -1) {
//             try {
//                 db.execSQL("UPDATE usage_logs SET end_time = ?, duration = ? - start_time WHERE id = ?",
//                         new Object[]{now, now, openRowId});
//             } catch (Exception e) { e.printStackTrace(); }
//         }
//         // 2) Open a new row for the current app and remember its id
//         try {
//             ContentValues cv = new ContentValues();
//             cv.put("package_name", currentApp);
//             cv.put("start_time", now);
//             openRowId = db.insert("usage_logs", null, cv);
//         } catch (Exception e) { e.printStackTrace(); }
//     }

//     @Override
//     public void onDestroy() {
//         super.onDestroy();
//         isRunning = false;
//         if (monitorThread != null) monitorThread.interrupt();
//         if (db != null) db.close();
//     }

//     @Override
//     public IBinder onBind(Intent intent) { return null; }
// }


























// package com.appmonitor;

// import android.app.Notification;
// import android.app.NotificationChannel;
// import android.app.NotificationManager;
// import android.app.Service;
// import android.app.usage.UsageStats;
// import android.app.usage.UsageStatsManager;
// import android.content.ContentValues;
// import android.content.Context;
// import android.content.Intent;
// import android.content.pm.ApplicationInfo;
// import android.content.pm.PackageManager;
// import android.database.sqlite.SQLiteDatabase;
// import android.os.Build;
// import android.os.IBinder;
// import androidx.core.app.NotificationCompat;
// import java.util.HashMap;
// import java.util.List;
// import java.util.Map;

// public class UsageMonitorService extends Service {
//     public static boolean isRunning = false;
//     private SQLiteDatabase db;
//     private String lastApp = null;
//     private long openRowId = -1;
//     private Thread monitorThread;
//     private PackageManager pm;
//     private Map<String, String> nameCache = new HashMap<>();

//     @Override
//     public void onCreate() {
//         super.onCreate();
//         pm = getPackageManager();
//         db = openOrCreateDatabase("app_usage.db", MODE_PRIVATE, null);
//         db.execSQL("CREATE TABLE IF NOT EXISTS usage_logs (" +
//                 "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
//                 "package_name TEXT, " +
//                 "app_name TEXT, " +
//                 "start_time REAL, " +
//                 "end_time REAL, " +
//                 "duration REAL)");
//         // Migrate older databases that don't have app_name column yet
//         try {
//             db.execSQL("ALTER TABLE usage_logs ADD COLUMN app_name TEXT");
//         } catch (Exception ignored) { }
//     }

//     @Override
//     public int onStartCommand(Intent intent, int flags, int startId) {
//         isRunning = true;
//         lastApp = null;
//         openRowId = -1;
//         nameCache.clear();
//         // Close any dangling open rows from a previous session
//         try {
//             double now = System.currentTimeMillis() / 1000.0;
//             db.execSQL("UPDATE usage_logs SET end_time = ?, duration = ? - start_time WHERE end_time IS NULL",
//                     new Object[]{now, now});
//         } catch (Exception ignored) { }
//         startForeground();
//         startMonitoring();
//         return START_STICKY;
//     }

//     private void startForeground() {
//         String channelId = "usage_monitor_channel";
//         if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
//             NotificationChannel channel = new NotificationChannel(
//                     channelId, "Usage Monitor", NotificationManager.IMPORTANCE_LOW);
//             getSystemService(NotificationManager.class).createNotificationChannel(channel);
//         }
//         Notification notification = new NotificationCompat.Builder(this, channelId)
//                 .setContentTitle("App Usage Monitor")
//                 .setContentText("Monitoring app usage in background")
//                 .setSmallIcon(android.R.drawable.ic_menu_info_details)
//                 .build();
//         startForeground(1, notification);
//     }

//     private void startMonitoring() {
//         monitorThread = new Thread(() -> {
//             while (isRunning) {
//                 try {
//                     String currentApp = getTopApp();
//                     if (currentApp != null && !currentApp.equals(lastApp)) {
//                         logTransition(currentApp);
//                         lastApp = currentApp;
//                     }
//                     Thread.sleep(3000);
//                 } catch (Exception e) {
//                     e.printStackTrace();
//                 }
//             }
//         });
//         monitorThread.start();
//     }

//     private String getTopApp() {
//         UsageStatsManager u = (UsageStatsManager) getSystemService(Context.USAGE_STATS_SERVICE);
//         long end = System.currentTimeMillis();
//         long begin = end - 10000;
//         List<UsageStats> list = u.queryUsageStats(UsageStatsManager.INTERVAL_BEST, begin, end);
//         String top = null;
//         long max = 0;
//         for (UsageStats s : list) {
//             if (s.getLastTimeUsed() > max) {
//                 max = s.getLastTimeUsed();
//                 top = s.getPackageName();
//             }
//         }
//         return top;
//     }

//     private String getAppName(String packageName) {
//         if (nameCache.containsKey(packageName)) return nameCache.get(packageName);
//         try {
//             ApplicationInfo ai = pm.getApplicationInfo(packageName, 0);
//             String label = (String) pm.getApplicationLabel(ai);
//             nameCache.put(packageName, label);
//             return label;
//         } catch (Exception e) {
//             nameCache.put(packageName, packageName);
//             return packageName;
//         }
//     }

//     private void logTransition(String currentApp) {
//         double now = System.currentTimeMillis() / 1000.0;
//         if (openRowId != -1) {
//             try {
//                 db.execSQL("UPDATE usage_logs SET end_time = ?, duration = ? - start_time WHERE id = ?",
//                         new Object[]{now, now, openRowId});
//             } catch (Exception e) { e.printStackTrace(); }
//         }
//         try {
//             ContentValues cv = new ContentValues();
//             cv.put("package_name", currentApp);
//             cv.put("app_name", getAppName(currentApp));
//             cv.put("start_time", now);
//             openRowId = db.insert("usage_logs", null, cv);
//         } catch (Exception e) { e.printStackTrace(); }
//     }

//     @Override
//     public void onDestroy() {
//         super.onDestroy();
//         isRunning = false;
//         if (monitorThread != null) monitorThread.interrupt();
//         if (db != null) db.close();
//     }

//     @Override
//     public IBinder onBind(Intent intent) { return null; }
// }


















// package com.appmonitor;

// import android.app.Notification;
// import android.app.NotificationChannel;
// import android.app.NotificationManager;
// import android.app.Service;
// import android.app.usage.UsageStats;
// import android.app.usage.UsageStatsManager;
// import android.content.ContentValues;
// import android.content.Context;
// import android.content.Intent;
// import android.content.pm.ApplicationInfo;
// import android.content.pm.PackageManager;
// import android.content.pm.ResolveInfo;
// import android.database.sqlite.SQLiteDatabase;
// import android.os.Build;
// import android.os.IBinder;
// import androidx.core.app.NotificationCompat;
// import java.util.HashMap;
// import java.util.List;
// import java.util.Map;

// public class UsageMonitorService extends Service {
//     public static boolean isRunning = false;
//     private SQLiteDatabase db;
//     private String lastApp = null;
//     private long openRowId = -1;
//     private Thread monitorThread;
//     private PackageManager pm;
//     private Map<String, String> nameCache = new HashMap<>();

//     @Override
//     public void onCreate() {
//         super.onCreate();
//         pm = getPackageManager();
//         db = openOrCreateDatabase("app_usage.db", MODE_PRIVATE, null);
//         db.execSQL("CREATE TABLE IF NOT EXISTS usage_logs (" +
//                 "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
//                 "package_name TEXT, " +
//                 "app_name TEXT, " +
//                 "start_time REAL, " +
//                 "end_time REAL, " +
//                 "duration REAL)");
//         try {
//             db.execSQL("ALTER TABLE usage_logs ADD COLUMN app_name TEXT");
//         } catch (Exception ignored) { }
//     }

//     @Override
//     public int onStartCommand(Intent intent, int flags, int startId) {
//         isRunning = true;
//         lastApp = null;
//         openRowId = -1;
//         nameCache.clear();
//         try {
//             double now = System.currentTimeMillis() / 1000.0;
//             db.execSQL("UPDATE usage_logs SET end_time = ?, duration = ? - start_time WHERE end_time IS NULL",
//                     new Object[]{now, now});
//         } catch (Exception ignored) { }
//         startForeground();
//         startMonitoring();
//         return START_STICKY;
//     }

//     private void startForeground() {
//         String channelId = "usage_monitor_channel";
//         if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
//             NotificationChannel channel = new NotificationChannel(
//                     channelId, "Usage Monitor", NotificationManager.IMPORTANCE_LOW);
//             getSystemService(NotificationManager.class).createNotificationChannel(channel);
//         }
//         Notification notification = new NotificationCompat.Builder(this, channelId)
//                 .setContentTitle("App Usage Monitor")
//                 .setContentText("Monitoring app usage in background")
//                 .setSmallIcon(android.R.drawable.ic_menu_info_details)
//                 .build();
//         startForeground(1, notification);
//     }

//     private void startMonitoring() {
//         monitorThread = new Thread(() -> {
//             while (isRunning) {
//                 try {
//                     String currentApp = getTopApp();
//                     if (currentApp != null && !currentApp.equals(lastApp)) {
//                         logTransition(currentApp);
//                         lastApp = currentApp;
//                     }
//                     Thread.sleep(3000);
//                 } catch (Exception e) {
//                     e.printStackTrace();
//                 }
//             }
//         });
//         monitorThread.start();
//     }

//     private String getTopApp() {
//         UsageStatsManager u = (UsageStatsManager) getSystemService(Context.USAGE_STATS_SERVICE);
//         long end = System.currentTimeMillis();
//         long begin = end - 10000;
//         List<UsageStats> list = u.queryUsageStats(UsageStatsManager.INTERVAL_BEST, begin, end);
//         String top = null;
//         long max = 0;
//         for (UsageStats s : list) {
//             if (s.getLastTimeUsed() > max) {
//                 max = s.getLastTimeUsed();
//                 top = s.getPackageName();
//             }
//         }
//         return top;
//     }

//     private String getAppName(String packageName) {
//         if (nameCache.containsKey(packageName)) return nameCache.get(packageName);
        
//         String name = null;
        
//         // Method 1: Try getApplicationLabel
//         try {
//             ApplicationInfo ai = pm.getApplicationInfo(packageName, 0);
//             CharSequence label = pm.getApplicationLabel(ai);
//             if (label != null && !label.toString().isEmpty()) {
//                 name = label.toString();
//             }
//         } catch (Exception e) { }
        
//         // Method 2: Try launcher activity label
//         if (name == null || name.equals(packageName)) {
//             try {
//                 Intent launchIntent = pm.getLaunchIntentForPackage(packageName);
//                 if (launchIntent != null) {
//                     List<ResolveInfo> resolveInfoList = pm.queryIntentActivities(launchIntent, 0);
//                     if (!resolveInfoList.isEmpty()) {
//                         CharSequence label = resolveInfoList.get(0).loadLabel(pm);
//                         if (label != null && !label.toString().isEmpty()) {
//                             name = label.toString();
//                         }
//                     }
//                 }
//             } catch (Exception e) { }
//         }
        
//         // Method 3: Clean up package name as last resort
//         if (name == null || name.equals(packageName)) {
//             name = packageName;
//             if (name.startsWith("com.")) name = name.substring(4);
//             if (name.startsWith("org.")) name = name.substring(4);
//             // Capitalize first letter of each word
//             StringBuilder sb = new StringBuilder();
//             for (String part : name.split("[._]")) {
//                 if (sb.length() > 0) sb.append(" ");
//                 if (!part.isEmpty()) {
//                     sb.append(Character.toUpperCase(part.charAt(0)));
//                     sb.append(part.substring(1));
//                 }
//             }
//             name = sb.toString();
//         }
        
//         nameCache.put(packageName, name);
//         return name;
//     }

//     private void logTransition(String currentApp) {
//         double now = System.currentTimeMillis() / 1000.0;
//         if (openRowId != -1) {
//             try {
//                 db.execSQL("UPDATE usage_logs SET end_time = ?, duration = ? - start_time WHERE id = ?",
//                         new Object[]{now, now, openRowId});
//             } catch (Exception e) { e.printStackTrace(); }
//         }
//         try {
//             ContentValues cv = new ContentValues();
//             cv.put("package_name", currentApp);
//             cv.put("app_name", getAppName(currentApp));
//             cv.put("start_time", now);
//             openRowId = db.insert("usage_logs", null, cv);
//         } catch (Exception e) { e.printStackTrace(); }
//     }

//     @Override
//     public void onDestroy() {
//         super.onDestroy();
//         isRunning = false;
//         if (monitorThread != null) monitorThread.interrupt();
//         if (db != null) db.close();
//     }

//     @Override
//     public IBinder onBind(Intent intent) { return null; }
// }
























package com.appmonitor;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.app.usage.UsageStats;
import android.app.usage.UsageStatsManager;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.database.sqlite.SQLiteDatabase;
import android.os.Build;
import android.os.IBinder;
import androidx.core.app.NotificationCompat;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class UsageMonitorService extends Service {
    public static boolean isRunning = false;
    private SQLiteDatabase db;
    private String lastApp = null;
    private long openRowId = -1;
    private Thread monitorThread;
    private PackageManager pm;
    private Map<String, String> nameCache = new HashMap<>();

    @Override
    public void onCreate() {
        super.onCreate();
        pm = getPackageManager();
        db = openOrCreateDatabase("app_usage.db", MODE_PRIVATE, null);
        db.execSQL("CREATE TABLE IF NOT EXISTS usage_logs (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "package_name TEXT, " +
                "app_name TEXT, " +
                "start_time REAL, " +
                "end_time REAL, " +
                "duration REAL)");
        try { db.execSQL("ALTER TABLE usage_logs ADD COLUMN app_name TEXT"); } catch (Exception ignored) { }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        isRunning = true;
        lastApp = null;
        openRowId = -1;
        nameCache.clear();
        try {
            double now = System.currentTimeMillis() / 1000.0;
            db.execSQL("UPDATE usage_logs SET end_time = ?, duration = ? - start_time WHERE end_time IS NULL",
                    new Object[]{now, now});
        } catch (Exception ignored) { }
        startForeground();
        startMonitoring();
        return START_STICKY;
    }

    private void startForeground() {
        String channelId = "usage_monitor_channel";
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    channelId, "Usage Monitor", NotificationManager.IMPORTANCE_LOW);
            getSystemService(NotificationManager.class).createNotificationChannel(channel);
        }
        Notification notification = new NotificationCompat.Builder(this, channelId)
                .setContentTitle("App Usage Monitor")
                .setContentText("Monitoring app usage in background")
                .setSmallIcon(android.R.drawable.ic_menu_info_details)
                .build();
        startForeground(1, notification);
    }

    private void startMonitoring() {
        monitorThread = new Thread(() -> {
            while (isRunning) {
                try {
                    String currentApp = getTopApp();
                    if (currentApp != null && !currentApp.equals(lastApp)) {
                        logTransition(currentApp);
                        lastApp = currentApp;
                    }
                    Thread.sleep(3000);
                } catch (Exception e) { e.printStackTrace(); }
            }
        });
        monitorThread.start();
    }

    private String getTopApp() {
        UsageStatsManager u = (UsageStatsManager) getSystemService(Context.USAGE_STATS_SERVICE);
        long end = System.currentTimeMillis();
        long begin = end - 10000;
        List<UsageStats> list = u.queryUsageStats(UsageStatsManager.INTERVAL_BEST, begin, end);
        String top = null;
        long max = 0;
        for (UsageStats s : list) {
            if (s.getLastTimeUsed() > max) {
                max = s.getLastTimeUsed();
                top = s.getPackageName();
            }
        }
        return top;
    }

    // NEW: prefers the launcher activity label (closest to home-screen name)
    private String getAppName(String packageName) {
        if (nameCache.containsKey(packageName)) return nameCache.get(packageName);
        String name = null;

        // 1) Launch activity label (what the launcher shows when opening)
        try {
            Intent launch = pm.getLaunchIntentForPackage(packageName);
            if (launch != null) {
                ResolveInfo ri = pm.resolveActivity(launch, 0);
                if (ri != null && ri.loadLabel(pm) != null) {
                    String l = ri.loadLabel(pm).toString();
                    if (!l.isEmpty()) name = l;
                }
            }
        } catch (Exception ignored) { }

        // 2) Application label
        if (name == null) {
            try {
                ApplicationInfo ai = pm.getApplicationInfo(packageName, 0);
                CharSequence label = pm.getApplicationLabel(ai);
                if (label != null && !label.toString().isEmpty()) name = label.toString();
            } catch (Exception ignored) { }
        }

        // 3) Formatted package name fallback
        if (name == null || name.equals(packageName)) {
            name = formatPackageName(packageName);
        }

        nameCache.put(packageName, name);
        return name;
    }

    private String formatPackageName(String pkg) {
        if (pkg == null) return "Unknown";
        String n = pkg;
        if (n.startsWith("com.")) n = n.substring(4);
        else if (n.startsWith("org.")) n = n.substring(4);
        else if (n.startsWith("net.")) n = n.substring(4);
        StringBuilder sb = new StringBuilder();
        for (String p : n.split("[._]")) {
            if (!p.isEmpty()) {
                sb.append(Character.toUpperCase(p.charAt(0)));
                sb.append(p.substring(1).toLowerCase());
                sb.append(" ");
            }
        }
        return sb.toString().trim();
    }

    private void logTransition(String currentApp) {
        double now = System.currentTimeMillis() / 1000.0;
        if (openRowId != -1) {
            try {
                db.execSQL("UPDATE usage_logs SET end_time = ?, duration = ? - start_time WHERE id = ?",
                        new Object[]{now, now, openRowId});
            } catch (Exception e) { e.printStackTrace(); }
        }
        try {
            ContentValues cv = new ContentValues();
            cv.put("package_name", currentApp);
            cv.put("app_name", getAppName(currentApp));
            cv.put("start_time", now);
            openRowId = db.insert("usage_logs", null, cv);
        } catch (Exception e) { e.printStackTrace(); }
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        isRunning = false;
        if (monitorThread != null) monitorThread.interrupt();
        if (db != null) db.close();
    }

    @Override
    public IBinder onBind(Intent intent) { return null; }
}

