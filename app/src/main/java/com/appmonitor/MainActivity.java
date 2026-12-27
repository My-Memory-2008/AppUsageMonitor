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
import android.graphics.drawable.GradientDrawable;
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

        // Clean color palette
        final int BG = Color.parseColor("#0f0f0f");
        final int CARD_BG = Color.parseColor("#1a1a1a");
        final int TEXT = Color.parseColor("#e0e0e0");
        final int ACCENT = Color.parseColor("#ff9800");
        final int RUNNING = Color.parseColor("#00e676");
        final int STOPPED = Color.parseColor("#ff5252");
        final int BTN_START = Color.parseColor("#00c853");
        final int BTN_STOP = Color.parseColor("#d50000");
        final int BTN_PERM = Color.parseColor("#2979ff");
        final int BTN_VIEW = Color.parseColor("#ff9800");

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
        View statusCard = makeCard(CARD_BG, 24);
        statusText = new TextView(this);
        statusText.setText("[ STATUS: STOPPED ]");
        statusText.setTextColor(STOPPED);
        statusText.setTypeface(mono, Typeface.BOLD);
        statusText.setTextSize(16);
        statusText.setGravity(Gravity.CENTER);
        statusText.setPadding(0, 24, 0, 24);
        statusCard.addView(statusText);
        root.addView(statusCard);

        root.addView(spacer(20));

        // Permission button
        Button permBtn = makeCardButton("GRANT USAGE ACCESS", BTN_PERM, mono);
        permBtn.setOnClickListener(v -> requestUsagePermission());
        root.addView(permBtn);

        root.addView(spacer(12));

        // Start button
        Button startBtn = makeCardButton("START MONITORING", BTN_START, mono);
        startBtn.setOnClickListener(v -> startMonitoring());
        root.addView(startBtn);

        root.addView(spacer(12));

        // Stop button
        Button stopBtn = makeCardButton("STOP MONITORING", BTN_STOP, mono);
        stopBtn.setOnClickListener(v -> stopMonitoring());
        root.addView(stopBtn);

        root.addView(spacer(24));

        // Logs card
        View logCard = makeCard(CARD_BG, 24);
        logCard.setPadding(24, 24, 24, 24);

        TextView logHeader = new TextView(this);
        logHeader.setText("RECENT ACTIVITY");
        logHeader.setTextColor(ACCENT);
        logHeader.setTypeface(mono, Typeface.BOLD);
        logHeader.setTextSize(14);
        logHeader.setGravity(Gravity.CENTER);
        logHeader.setPadding(0, 0, 0, 16);
        logCard.addView(logHeader);

        ScrollView scroll = new ScrollView(this);
        scroll.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        logView = new TextView(this);
        logView.setText("Loading...");
        logView.setTextColor(TEXT);
        logView.setTypeface(mono);
        logView.setTextSize(12);
        logView.setLineSpacing(0, 1.3f);
        scroll.addView(logView);
        logCard.addView(scroll);

        root.addView(logCard);

        root.addView(spacer(16));

        // View logs button
        Button viewBtn = makeCardButton("REFRESH LOGS", BTN_VIEW, mono);
        viewBtn.setOnClickListener(v -> viewLogs());
        root.addView(viewBtn);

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
        viewLogs(); // Auto-load logs on start
    }

    private View makeCard(int bgColor, int padding) {
        View card = new View(this);
        card.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        card.setBackgroundColor(bgColor);
        card.setPadding(padding, padding, padding, padding);
        // Rounded corners
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(bgColor);
        bg.setCornerRadius(12);
        card.setBackground(bg);
        return card;
    }

    private Button makeCardButton(String text, int color, Typeface font) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextColor(Color.WHITE);
        b.setBackgroundColor(color);
        b.setTypeface(font, Typeface.BOLD);
        b.setTextSize(14);
        b.setAllCaps(true);
        b.setPadding(0, 20, 0, 20);
        b.setGravity(Gravity.CENTER);
        // Rounded corners
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(color);
        bg.setCornerRadius(8);
        b.setBackground(bg);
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
        statusText.setText("[ STATUS: RUNNING ]");
        statusText.setTextColor(Color.parseColor("#00e676"));
        Toast.makeText(this, "Monitoring started", Toast.LENGTH_SHORT).show();
    }

    private void stopMonitoring() {
        Intent serviceIntent = new Intent(this, UsageMonitorService.class);
        stopService(serviceIntent);
        statusText.setText("[ STATUS: STOPPED ]");
        statusText.setTextColor(Color.parseColor("#ff5252"));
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

                String displayName = (appName != null && !appName.isEmpty()) ? appName : pkg;

                String startStr = sdf.format(new Date((long)(startTime * 1000)));
                String endStr = endTime > 0 ? sdf.format(new Date((long)(endTime * 1000))) : "RUNNING";
                String durStr = duration > 0 ? String.format(Locale.getDefault(), "%.1fs", duration) : "—";

                sb.append(String.format(Locale.getDefault(),
                        "%-18s  %s → %s  (%s)\n",
                        truncate(displayName, 18), startStr, endStr, durStr));
                count++;
            } while (cursor.moveToNext());
            sb.insert(0, String.format(Locale.getDefault(), "%d entries:\n\n", count));
        } else {
            sb.append("No activity recorded yet.\n");
            sb.append("Start monitoring and open some apps.");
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
            statusText.setTextColor(Color.parseColor("#00e676"));
        } else {
            statusText.setText("[ STATUS: STOPPED ]");
            statusText.setTextColor(Color.parseColor("#ff5252"));
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateStatus();
        viewLogs(); // Auto-refresh logs when returning to app
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (db != null) db.close();
    }
}
