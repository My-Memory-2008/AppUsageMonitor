// package com.appmonitor;

// import android.app.AppOpsManager;
// import android.content.Context;
// import android.content.Intent;
// import android.database.Cursor;
// import android.database.sqlite.SQLiteDatabase;
// import android.os.Build;
// import android.os.Bundle;
// import android.provider.Settings;
// import android.view.View;
// import android.widget.Button;
// import android.widget.TextView;
// import android.widget.Toast;
// import androidx.appcompat.app.AppCompatActivity;
// import java.text.SimpleDateFormat;
// import java.util.Date;
// import java.util.Locale;

// public class MainActivity extends AppCompatActivity {
//     private TextView statusText;
//     private SQLiteDatabase db;

//     @Override
//     protected void onCreate(Bundle savedInstanceState) {
//         super.onCreate(savedInstanceState);
//         setContentView(R.layout.activity_main);

//         statusText = findViewById(R.id.statusText);
//         Button permButton = findViewById(R.id.permButton);
//         Button startButton = findViewById(R.id.startButton);
//         Button stopButton = findViewById(R.id.stopButton);
//         Button viewButton = findViewById(R.id.viewButton);

//         db = openOrCreateDatabase("app_usage.db", MODE_PRIVATE, null);
//         db.execSQL("CREATE TABLE IF NOT EXISTS usage_logs (" +
//                    "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
//                    "package_name TEXT, " +
//                    "start_time REAL, " +
//                    "end_time REAL, " +
//                    "duration REAL)");

//         permButton.setOnClickListener(v -> requestUsagePermission());
//         startButton.setOnClickListener(v -> startMonitoring());
//         stopButton.setOnClickListener(v -> stopMonitoring());
//         viewButton.setOnClickListener(v -> viewLogs());

//         updateStatus();
//     }

//     private void requestUsagePermission() {
//         Intent intent = new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS);
//         startActivity(intent);
//         Toast.makeText(this, "Enable 'App Usage Monitor' in the list", Toast.LENGTH_LONG).show();
//     }

//     private boolean hasUsagePermission() {
//         AppOpsManager appOps = (AppOpsManager) getSystemService(Context.APP_OPS_SERVICE);
//         int mode = appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, android.os.Process.myUid(), getPackageName());
//         return mode == AppOpsManager.MODE_ALLOWED;
//     }

//     private void startMonitoring() {
//         if (!hasUsagePermission()) {
//             Toast.makeText(this, "Please grant Usage Access permission first!", Toast.LENGTH_LONG).show();
//             return;
//         }
//         Intent serviceIntent = new Intent(this, UsageMonitorService.class);
//         if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
//             startForegroundService(serviceIntent);
//         } else {
//             startService(serviceIntent);
//         }
//         statusText.setText("Status: Running in Background");
//         Toast.makeText(this, "Monitoring started", Toast.LENGTH_SHORT).show();
//     }

//     private void stopMonitoring() {
//         Intent serviceIntent = new Intent(this, UsageMonitorService.class);
//         stopService(serviceIntent);
//         statusText.setText("Status: Stopped");
//         Toast.makeText(this, "Monitoring stopped", Toast.LENGTH_SHORT).show();
//     }

//     private void viewLogs() {
//         Cursor cursor = db.rawQuery("SELECT package_name, start_time, end_time, duration FROM usage_logs ORDER BY id DESC LIMIT 10", null);
//         StringBuilder logText = new StringBuilder("Recent Activity:\n\n");
        
//         if (cursor.moveToFirst()) {
//             SimpleDateFormat sdf = new SimpleDateFormat("HH:mm:ss", Locale.getDefault());
//             do {
//                 String pkg = cursor.getString(0);
//                 double startTime = cursor.getDouble(1);
//                 double endTime = cursor.getDouble(2);
//                 double duration = cursor.getDouble(3);
                
//                 String appName = pkg.substring(pkg.lastIndexOf('.') + 1);
//                 String startStr = sdf.format(new Date((long)(startTime * 1000)));
//                 String endStr = endTime > 0 ? sdf.format(new Date((long)(endTime * 1000))) : "Running";
//                 String durStr = duration > 0 ? String.format("%.1fs", duration) : "N/A";
                
//                 logText.append("[").append(appName).append("]\n");
//                 logText.append("Start: ").append(startStr).append(" | End: ").append(endStr);
//                 logText.append(" | Dur: ").append(durStr).append("\n\n");
//             } while (cursor.moveToNext());
//         } else {
//             logText.append("No logs recorded yet.\n\nStart monitoring first.");
//         }
//         cursor.close();
        
//         new android.app.AlertDialog.Builder(this)
//             .setTitle("Logs")
//             .setMessage(logText.toString())
//             .setPositiveButton("OK", null)
//             .show();
//     }

//     private void updateStatus() {
//         if (UsageMonitorService.isRunning) {
//             statusText.setText("Status: Running in Background");
//         } else {
//             statusText.setText("Status: Stopped");
//         }
//     }

//     @Override
//     protected void onResume() {
//         super.onResume();
//         updateStatus();
//     }

//     @Override
//     protected void onDestroy() {
//         super.onDestroy();
//         if (db != null) db.close();
//     }
// }























// package com.appmonitor;

// import android.app.AppOpsManager;
// import android.content.Context;
// import android.content.Intent;
// import android.database.Cursor;
// import android.database.sqlite.SQLiteDatabase;
// import android.graphics.Color;
// import android.graphics.Typeface;
// import android.graphics.drawable.GradientDrawable;
// import android.os.Build;
// import android.os.Bundle;
// import android.os.Handler;
// import android.os.Looper;
// import android.provider.Settings;
// import android.view.Gravity;
// import android.view.View;
// import android.view.ViewGroup;
// import android.widget.Button;
// import android.widget.LinearLayout;
// import android.widget.ScrollView;
// import android.widget.TextView;
// import android.widget.Toast;
// import androidx.appcompat.app.AppCompatActivity;
// import java.text.SimpleDateFormat;
// import java.util.Date;
// import java.util.Locale;

// public class MainActivity extends AppCompatActivity {
//     private TextView statusText;
//     private TextView logView;
//     private SQLiteDatabase db;
//     private Handler refreshHandler;
//     private Runnable refreshRunnable;

//     @Override
//     protected void onCreate(Bundle savedInstanceState) {
//         super.onCreate(savedInstanceState);

//         // Retro color palette
//         final int BG = Color.parseColor("#1a1410");
//         final int TEXT = Color.parseColor("#e8d5b7");
//         final int ACCENT = Color.parseColor("#d4a574");
//         final int RUNNING = Color.parseColor("#4caf50");
//         final int STOPPED = Color.parseColor("#f44336");
//         final int BUTTON_BG = Color.parseColor("#2a1f18");

//         Typeface mono = Typeface.MONOSPACE;

//         LinearLayout root = new LinearLayout(this);
//         root.setOrientation(LinearLayout.VERTICAL);
//         root.setBackgroundColor(BG);
//         root.setPadding(32, 48, 32, 32);

//         // Title
//         TextView title = new TextView(this);
//         title.setText("APP USAGE MONITOR");
//         title.setTextColor(ACCENT);
//         title.setTypeface(mono, Typeface.BOLD);
//         title.setTextSize(20);
//         title.setGravity(Gravity.CENTER);
//         title.setPadding(0, 0, 0, 24);
//         root.addView(title);

//         // Status card
//         statusText = new TextView(this);
//         statusText.setText("[ STATUS: STOPPED ]");
//         statusText.setTextColor(STOPPED);
//         statusText.setTypeface(mono, Typeface.BOLD);
//         statusText.setTextSize(16);
//         statusText.setGravity(Gravity.CENTER);
//         statusText.setPadding(0, 20, 0, 20);
//         statusText.setBackgroundColor(Color.parseColor("#2a1f18"));
//         statusText.setClipToOutline(true);
//         if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
//             GradientDrawable statusBg = new GradientDrawable();
//             statusBg.setColor(Color.parseColor("#2a1f18"));
//             statusBg.setCornerRadius(12);
//             statusText.setBackground(statusBg);
//         }
//         root.addView(statusText);

//         root.addView(spacer(16));

//         // Action buttons
//         Button permBtn = makeButton("▶ GRANT USAGE ACCESS", ACCENT, BUTTON_BG, mono);
//         Button startBtn = makeButton("▶ START MONITORING", RUNNING, BUTTON_BG, mono);
//         Button stopBtn = makeButton("■ STOP MONITORING", STOPPED, BUTTON_BG, mono);

//         permBtn.setOnClickListener(v -> requestUsagePermission());
//         startBtn.setOnClickListener(v -> startMonitoring());
//         stopBtn.setOnClickListener(v -> stopMonitoring());

//         root.addView(permBtn);
//         root.addView(spacer(12));
//         root.addView(startBtn);
//         root.addView(spacer(12));
//         root.addView(stopBtn);

//         root.addView(spacer(24));

//         // Log section header
//         TextView logHeader = new TextView(this);
//         logHeader.setText("─── RECENT ACTIVITY ───");
//         logHeader.setTextColor(ACCENT);
//         logHeader.setTypeface(mono, Typeface.BOLD);
//         logHeader.setTextSize(14);
//         logHeader.setGravity(Gravity.CENTER);
//         logHeader.setPadding(0, 0, 0, 12);
//         root.addView(logHeader);

//         // Scrollable log area
//         ScrollView scroll = new ScrollView(this);
//         scroll.setLayoutParams(new LinearLayout.LayoutParams(
//                 ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
//         if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
//             GradientDrawable logBg = new GradientDrawable();
//             logBg.setColor(Color.parseColor("#0f0a08"));
//             logBg.setCornerRadius(12);
//             scroll.setBackground(logBg);
//         }

//         logView = new TextView(this);
//         logView.setText("  Waiting for activity...\n");
//         logView.setTextColor(TEXT);
//         logView.setTypeface(mono);
//         logView.setTextSize(12);
//         logView.setPadding(16, 16, 16, 16);
//         scroll.addView(logView);
//         root.addView(scroll);

//         setContentView(root);

//         db = openOrCreateDatabase("app_usage.db", MODE_PRIVATE, null);
//         db.execSQL("CREATE TABLE IF NOT EXISTS usage_logs (" +
//                 "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
//                 "package_name TEXT, " +
//                 "app_name TEXT, " +
//                 "start_time REAL, " +
//                 "end_time REAL, " +
//                 "duration REAL)");
//         try { db.execSQL("ALTER TABLE usage_logs ADD COLUMN app_name TEXT"); } catch (Exception ignored) { }

//         // Auto-refresh logs every 3 seconds
//         refreshHandler = new Handler(Looper.getMainLooper());
//         refreshRunnable = new Runnable() {
//             @Override
//             public void run() {
//                 viewLogs();
//                 refreshHandler.postDelayed(this, 3000);
//             }
//         };
//         refreshHandler.postDelayed(refreshRunnable, 1000);

//         updateStatus();
//     }

//     private Button makeButton(String text, int textColor, int bgColor, Typeface font) {
//         Button b = new Button(this);
//         b.setText(text);
//         b.setTextColor(textColor);
//         b.setTypeface(font, Typeface.BOLD);
//         b.setTextSize(14);
//         b.setAllCaps(false);
//         b.setPadding(20, 24, 20, 24);
//         b.setGravity(Gravity.CENTER);
//         if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
//             GradientDrawable bg = new GradientDrawable();
//             bg.setColor(bgColor);
//             bg.setCornerRadius(12);
//             b.setBackground(bg);
//         }
//         return b;
//     }

//     private View spacer(int dp) {
//         View v = new View(this);
//         v.setLayoutParams(new LinearLayout.LayoutParams(
//                 ViewGroup.LayoutParams.MATCH_PARENT, dp));
//         return v;
//     }

//     private void requestUsagePermission() {
//         Intent intent = new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS);
//         startActivity(intent);
//         Toast.makeText(this, "Enable 'App Usage Monitor' in the list", Toast.LENGTH_LONG).show();
//     }

//     private boolean hasUsagePermission() {
//         AppOpsManager appOps = (AppOpsManager) getSystemService(Context.APP_OPS_SERVICE);
//         int mode = appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS,
//                 android.os.Process.myUid(), getPackageName());
//         return mode == AppOpsManager.MODE_ALLOWED;
//     }

//     private void startMonitoring() {
//         if (!hasUsagePermission()) {
//             Toast.makeText(this, "Grant Usage Access first!", Toast.LENGTH_LONG).show();
//             return;
//         }
//         Intent serviceIntent = new Intent(this, UsageMonitorService.class);
//         if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
//             startForegroundService(serviceIntent);
//         } else {
//             startService(serviceIntent);
//         }
//         updateStatus();
//         Toast.makeText(this, "Monitoring started", Toast.LENGTH_SHORT).show();
//     }

//     private void stopMonitoring() {
//         Intent serviceIntent = new Intent(this, UsageMonitorService.class);
//         stopService(serviceIntent);
//         updateStatus();
//         Toast.makeText(this, "Monitoring stopped", Toast.LENGTH_SHORT).show();
//     }

//     private void viewLogs() {
//         Cursor cursor = db.rawQuery(
//                 "SELECT app_name, package_name, start_time, end_time, duration FROM usage_logs ORDER BY id DESC LIMIT 15",
//                 null);
//         StringBuilder sb = new StringBuilder();
//         SimpleDateFormat sdf = new SimpleDateFormat("HH:mm:ss", Locale.getDefault());

//         if (cursor.moveToFirst()) {
//             int count = 0;
//             do {
//                 String appName = cursor.getString(0);
//                 String pkg = cursor.getString(1);
//                 double startTime = cursor.getDouble(2);
//                 double endTime = cursor.getDouble(3);
//                 double duration = cursor.getDouble(4);

//                 String displayName = (appName != null && !appName.isEmpty()) ? appName : pkg;

//                 String startStr = sdf.format(new Date((long)(startTime * 1000)));
//                 String endStr = endTime > 0 ? sdf.format(new Date((long)(endTime * 1000))) : "NOW";
//                 String durStr = duration > 0 ? String.format(Locale.getDefault(), "%.1fs", duration) : "—";

//                 sb.append(String.format(Locale.getDefault(),
//                         "  %-18s  %s → %s  (%s)\n",
//                         truncate(displayName, 18), startStr, endStr, durStr));
//                 count++;
//             } while (cursor.moveToNext());
//         } else {
//             sb.append("  Waiting for activity...\n");
//         }
//         cursor.close();
//         logView.setText(sb.toString());
//     }

//     private String truncate(String s, int max) {
//         if (s == null) return "";
//         return s.length() > max ? s.substring(0, max - 1) + "…" : s;
//     }

//     private void updateStatus() {
//         if (UsageMonitorService.isRunning) {
//             statusText.setText("[ STATUS: RUNNING ]");
//             statusText.setTextColor(Color.parseColor("#4caf50"));
//         } else {
//             statusText.setText("[ STATUS: STOPPED ]");
//             statusText.setTextColor(Color.parseColor("#f44336"));
//         }
//     }

//     @Override
//     protected void onResume() {
//         super.onResume();
//         updateStatus();
//     }

//     @Override
//     protected void onDestroy() {
//         super.onDestroy();
//         if (refreshHandler != null) {
//             refreshHandler.removeCallbacks(refreshRunnable);
//         }
//         if (db != null) db.close();
//     }
// }
























package com.appmonitor;

import android.app.AppOpsManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {
    private TextView statusText;
    private LinearLayout logContainer;
    private SQLiteDatabase db;
    private PackageManager pm;
    private Handler refreshHandler;
    private Runnable refreshRunnable;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        pm = getPackageManager();

        final int BG = Color.parseColor("#1a1410");
        final int TEXT = Color.parseColor("#e8d5b7");
        final int ACCENT = Color.parseColor("#d4a574");
        final int RUNNING = Color.parseColor("#4caf50");
        final int STOPPED = Color.parseColor("#f44336");
        final int BUTTON_BG = Color.parseColor("#2a1f18");

        Typeface mono = Typeface.MONOSPACE;

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);
        root.setPadding(32, 48, 32, 32);

        // Title
        TextView title = new TextView(this);
        title.setText("APP USAGE MONITOR");
        title.setTextColor(ACCENT);
        title.setTypeface(mono, Typeface.BOLD);
        title.setTextSize(20);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, 0, 0, 24);
        root.addView(title);

        // Status card
        statusText = new TextView(this);
        statusText.setText("[ STATUS: STOPPED ]");
        statusText.setTextColor(STOPPED);
        statusText.setTypeface(mono, Typeface.BOLD);
        statusText.setTextSize(16);
        statusText.setGravity(Gravity.CENTER);
        statusText.setPadding(0, 20, 0, 20);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            GradientDrawable statusBg = new GradientDrawable();
            statusBg.setColor(Color.parseColor("#2a1f18"));
            statusBg.setCornerRadius(12);
            statusText.setBackground(statusBg);
        }
        root.addView(statusText);

        root.addView(spacer(16));

        // Action buttons
        Button permBtn = makeButton("▶ GRANT USAGE ACCESS", ACCENT, BUTTON_BG, mono);
        Button startBtn = makeButton("▶ START MONITORING", RUNNING, BUTTON_BG, mono);
        Button stopBtn = makeButton("■ STOP MONITORING", STOPPED, BUTTON_BG, mono);

        permBtn.setOnClickListener(v -> requestUsagePermission());
        startBtn.setOnClickListener(v -> startMonitoring());
        stopBtn.setOnClickListener(v -> stopMonitoring());

        root.addView(permBtn);
        root.addView(spacer(12));
        root.addView(startBtn);
        root.addView(spacer(12));
        root.addView(stopBtn);

        root.addView(spacer(24));

        // Log header
        TextView logHeader = new TextView(this);
        logHeader.setText("─── RECENT ACTIVITY ───");
        logHeader.setTextColor(ACCENT);
        logHeader.setTypeface(mono, Typeface.BOLD);
        logHeader.setTextSize(14);
        logHeader.setGravity(Gravity.CENTER);
        logHeader.setPadding(0, 0, 0, 12);
        root.addView(logHeader);

        // Scrollable log area with rows
        ScrollView scroll = new ScrollView(this);
        scroll.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            GradientDrawable logBg = new GradientDrawable();
            logBg.setColor(Color.parseColor("#0f0a08"));
            logBg.setCornerRadius(12);
            scroll.setBackground(logBg);
        }

        logContainer = new LinearLayout(this);
        logContainer.setOrientation(LinearLayout.VERTICAL);
        logContainer.setPadding(16, 16, 16, 16);

        TextView emptyMsg = new TextView(this);
        emptyMsg.setText("  Waiting for activity...\n");
        emptyMsg.setTextColor(TEXT);
        emptyMsg.setTypeface(mono);
        emptyMsg.setTextSize(12);
        emptyMsg.setTag("empty");
        logContainer.addView(emptyMsg);

        scroll.addView(logContainer);
        root.addView(scroll);

        setContentView(root);

        db = openOrCreateDatabase("app_usage.db", MODE_PRIVATE, null);
        db.execSQL("CREATE TABLE IF NOT EXISTS usage_logs (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "package_name TEXT, " +
                "app_name TEXT, " +
                "start_time REAL, " +
                "end_time REAL, " +
                "duration REAL)");
        try { db.execSQL("ALTER TABLE usage_logs ADD COLUMN app_name TEXT"); } catch (Exception ignored) { }

        refreshHandler = new Handler(Looper.getMainLooper());
        refreshRunnable = new Runnable() {
            @Override
            public void run() {
                viewLogs();
                refreshHandler.postDelayed(this, 3000);
            }
        };
        refreshHandler.postDelayed(refreshRunnable, 1000);

        updateStatus();
    }

    private Button makeButton(String text, int textColor, int bgColor, Typeface font) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextColor(textColor);
        b.setTypeface(font, Typeface.BOLD);
        b.setTextSize(14);
        b.setAllCaps(false);
        b.setPadding(20, 24, 20, 24);
        b.setGravity(Gravity.CENTER);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(bgColor);
            bg.setCornerRadius(12);
            b.setBackground(bg);
        }
        return b;
    }

    private View spacer(int dp) {
        View v = new View(this);
        v.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp));
        return v;
    }

    private void requestUsagePermission() {
        Intent intent = new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS);
        startActivity(intent);
        Toast.makeText(this, "Enable 'App Usage Monitor' in the list", Toast.LENGTH_LONG).show();
    }

    private boolean hasUsagePermission() {
        AppOpsManager appOps = (AppOpsManager) getSystemService(Context.APP_OPS_SERVICE);
        int mode = appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS,
                android.os.Process.myUid(), getPackageName());
        return mode == AppOpsManager.MODE_ALLOWED;
    }

    private void startMonitoring() {
        if (!hasUsagePermission()) {
            Toast.makeText(this, "Grant Usage Access first!", Toast.LENGTH_LONG).show();
            return;
        }
        Intent serviceIntent = new Intent(this, UsageMonitorService.class);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(serviceIntent);
        } else {
            startService(serviceIntent);
        }
        updateStatus();
        Toast.makeText(this, "Monitoring started", Toast.LENGTH_SHORT).show();
    }

    private void stopMonitoring() {
        Intent serviceIntent = new Intent(this, UsageMonitorService.class);
        stopService(serviceIntent);
        updateStatus();
        Toast.makeText(this, "Monitoring stopped", Toast.LENGTH_SHORT).show();
    }

    private void viewLogs() {
        Cursor cursor = db.rawQuery(
                "SELECT app_name, package_name, start_time, end_time, duration FROM usage_logs ORDER BY id DESC LIMIT 15",
                null);
        logContainer.removeAllViews();

        SimpleDateFormat sdf = new SimpleDateFormat("HH:mm:ss", Locale.getDefault());

        if (cursor.moveToFirst()) {
            boolean first = true;
            do {
                String appName = cursor.getString(0);
                String pkg = cursor.getString(1);
                double startTime = cursor.getDouble(2);
                double endTime = cursor.getDouble(3);
                double duration = cursor.getDouble(4);

                String displayName = (appName != null && !appName.isEmpty()) ? appName : pkg;
                String startStr = sdf.format(new Date((long)(startTime * 1000)));
                String endStr = endTime > 0 ? sdf.format(new Date((long)(endTime * 1000))) : "NOW";
                String durStr = duration > 0 ? String.format(Locale.getDefault(), "%.1fs", duration) : "—";

                // Add spacing between rows
                if (!first) {
                    View divider = new View(this);
                    divider.setLayoutParams(new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT, 1));
                    divider.setBackgroundColor(Color.parseColor("#3a2a1e"));
                    logContainer.addView(divider);
                    logContainer.addView(spacer(8));
                }
                first = false;

                // Row container
                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(8, 4, 8, 4);

                // App icon
                ImageView icon = new ImageView(this);
                int iconSize = (int) (40 * getResources().getDisplayMetrics().density);
                LinearLayout.LayoutParams iconParams = new LinearLayout.LayoutParams(iconSize, iconSize);
                iconParams.setMargins(0, 0, 16, 0);
                icon.setLayoutParams(iconParams);
                icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
                try {
                    Drawable d = pm.getApplicationIcon(pkg);
                    icon.setImageDrawable(d);
                } catch (Exception e) {
                    icon.setBackgroundColor(Color.parseColor("#3a2a1e"));
                }
                row.addView(icon);

                // Text content
                LinearLayout textBlock = new LinearLayout(this);
                textBlock.setOrientation(LinearLayout.VERTICAL);
                textBlock.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));

                TextView nameView = new TextView(this);
                nameView.setText(displayName);
                nameView.setTextColor(Color.parseColor("#e8d5b7"));
                nameView.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
                nameView.setTextSize(13);

                TextView timeView = new TextView(this);
                timeView.setText(String.format(Locale.getDefault(), "%s → %s  (%s)", startStr, endStr, durStr));
                timeView.setTextColor(Color.parseColor("#a89070"));
                timeView.setTypeface(Typeface.MONOSPACE);
                timeView.setTextSize(11);

                textBlock.addView(nameView);
                textBlock.addView(spacer(4));
                textBlock.addView(timeView);
                row.addView(textBlock);

                logContainer.addView(row);
            } while (cursor.moveToNext());
        } else {
            TextView empty = new TextView(this);
            empty.setText("  Waiting for activity...\n");
            empty.setTextColor(Color.parseColor("#e8d5b7"));
            empty.setTypeface(Typeface.MONOSPACE);
            empty.setTextSize(12);
            logContainer.addView(empty);
        }
        cursor.close();
    }

    private View spacer(int dp) {
        View v = new View(this);
        v.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp));
        return v;
    }

    private void updateStatus() {
        if (UsageMonitorService.isRunning) {
            statusText.setText("[ STATUS: RUNNING ]");
            statusText.setTextColor(Color.parseColor("#4caf50"));
        } else {
            statusText.setText("[ STATUS: STOPPED ]");
            statusText.setTextColor(Color.parseColor("#f44336"));
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateStatus();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (refreshHandler != null) refreshHandler.removeCallbacks(refreshRunnable);
        if (db != null) db.close();
    }
}
