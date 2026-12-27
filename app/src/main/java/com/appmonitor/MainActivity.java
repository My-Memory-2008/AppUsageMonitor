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




















package com.appmonitor;

import android.app.AppOpsManager;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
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
    private TextView logView;
    private SQLiteDatabase db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Retro color palette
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
        root.setPadding(40, 60, 40, 40);

        // Title bar
        TextView title = new TextView(this);
        title.setText("╔══════════════════════════╗\n║   APP USAGE MONITOR v1.2   ║\n╚══════════════════════════╝");
        title.setTextColor(ACCENT);
        title.setTypeface(mono, Typeface.BOLD);
        title.setTextSize(16);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, 0, 0, 30);
        root.addView(title);

        // Status
        statusText = new TextView(this);
        statusText.setText("[ STATUS: STOPPED ]");
        statusText.setTextColor(STOPPED);
        statusText.setTypeface(mono, Typeface.BOLD);
        statusText.setTextSize(18);
        statusText.setGravity(Gravity.CENTER);
        statusText.setPadding(0, 0, 0, 40);
        root.addView(statusText);

        // Divider
        root.addView(makeDivider(ACCENT));

        // Buttons
        Button permBtn = makeButton("▶ GRANT USAGE ACCESS", ACCENT, BUTTON_BG, mono);
        Button startBtn = makeButton("▶ START MONITORING", Color.parseColor("#4caf50"), BUTTON_BG, mono);
        Button stopBtn = makeButton("■ STOP MONITORING", Color.parseColor("#f44336"), BUTTON_BG, mono);
        Button viewBtn = makeButton("▤ VIEW RECENT LOGS", ACCENT, BUTTON_BG, mono);

        permBtn.setOnClickListener(v -> requestUsagePermission());
        startBtn.setOnClickListener(v -> startMonitoring());
        stopBtn.setOnClickListener(v -> stopMonitoring());
        viewBtn.setOnClickListener(v -> viewLogs());

        root.addView(permBtn);
        root.addView(spacer(20));
        root.addView(startBtn);
        root.addView(spacer(20));
        root.addView(stopBtn);
        root.addView(spacer(30));
        root.addView(makeDivider(ACCENT));

        // Logs header
        TextView logHeader = new TextView(this);
        logHeader.setText("─── RECENT ACTIVITY LOG ───");
        logHeader.setTextColor(ACCENT);
        logHeader.setTypeface(mono, Typeface.BOLD);
        logHeader.setTextSize(14);
        logHeader.setGravity(Gravity.CENTER);
        logHeader.setPadding(0, 20, 0, 10);
        root.addView(logHeader);

        // Scrollable log area
        ScrollView scroll = new ScrollView(this);
        scroll.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        logView = new TextView(this);
        logView.setText("  (tap VIEW RECENT LOGS to refresh)\n");
        logView.setTextColor(TEXT);
        logView.setTypeface(mono);
        logView.setTextSize(13);
        logView.setPadding(10, 10, 10, 10);
        scroll.addView(logView);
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

        updateStatus();
    }

    private Button makeButton(String text, int textColor, int bgColor, Typeface font) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextColor(textColor);
        b.setBackgroundColor(bgColor);
        b.setTypeface(font, Typeface.BOLD);
        b.setTextSize(14);
        b.setAllCaps(false);
        b.setPadding(20, 25, 20, 25);
        // Retro bordered look via outline (API 21+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            b.setOutlineProvider(null);
        }
        return b;
    }

    private View makeDivider(int color) {
        View v = new View(this);
        v.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 2));
        v.setBackgroundColor(color);
        v.setAlpha(0.5f);
        return v;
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
        statusText.setText("[ STATUS: RUNNING ]");
        statusText.setTextColor(Color.parseColor("#4caf50"));
        Toast.makeText(this, "Monitoring started", Toast.LENGTH_SHORT).show();
    }

    private void stopMonitoring() {
        Intent serviceIntent = new Intent(this, UsageMonitorService.class);
        stopService(serviceIntent);
        statusText.setText("[ STATUS: STOPPED ]");
        statusText.setTextColor(Color.parseColor("#f44336"));
        Toast.makeText(this, "Monitoring stopped", Toast.LENGTH_SHORT).show();
    }

    private void viewLogs() {
        Cursor cursor = db.rawQuery(
                "SELECT app_name, package_name, start_time, end_time, duration FROM usage_logs ORDER BY id DESC LIMIT 15",
                null);
        StringBuilder sb = new StringBuilder();
        SimpleDateFormat sdf = new SimpleDateFormat("HH:mm:ss", Locale.getDefault());

        if (cursor.moveToFirst()) {
            int count = 0;
            do {
                String appName = cursor.getString(0);
                String pkg = cursor.getString(1);
                double startTime = cursor.getDouble(2);
                double endTime = cursor.getDouble(3);
                double duration = cursor.getDouble(4);

                // Fallback: if app_name is null (old rows), show package
                String displayName = (appName != null && !appName.isEmpty()) ? appName : pkg;

                String startStr = sdf.format(new Date((long)(startTime * 1000)));
                String endStr = endTime > 0 ? sdf.format(new Date((long)(endTime * 1000))) : "RUNNING";
                String durStr = duration > 0 ? String.format(Locale.getDefault(), "%.1fs", duration) : "—";

                sb.append(String.format(Locale.getDefault(),
                        "  %-20s  %s → %s  (%s)\n",
                        truncate(displayName, 20), startStr, endStr, durStr));
                count++;
            } while (cursor.moveToNext());
            sb.insert(0, String.format("  %d entries recorded:\n\n", count));
        } else {
            sb.append("  (no activity recorded yet)\n");
            sb.append("  Start monitoring and open some apps.\n");
        }
        cursor.close();
        logView.setText(sb.toString());
    }

    private String truncate(String s, int max) {
        if (s == null) return "";
        return s.length() > max ? s.substring(0, max - 1) + "…" : s;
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
        if (db != null) db.close();
    }
}
