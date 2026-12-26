package com.appmonitor;

import android.app.AppOpsManager;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private TextView statusText;
    private SQLiteDatabase db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        statusText = findViewById(R.id.statusText);
        Button permButton = findViewById(R.id.permButton);
        Button startButton = findViewById(R.id.startButton);
        Button stopButton = findViewById(R.id.stopButton);
        Button viewButton = findViewById(R.id.viewButton);

        db = openOrCreateDatabase("app_usage.db", MODE_PRIVATE, null);
        db.execSQL("CREATE TABLE IF NOT EXISTS usage_logs (" +
                   "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                   "package_name TEXT, " +
                   "start_time REAL, " +
                   "end_time REAL, " +
                   "duration REAL)");

        permButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                requestUsagePermission();
            }
        });

        startButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startMonitoring();
            }
        });

        stopButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                stopMonitoring();
            }
        });

        viewButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                viewLogs();
            }
        });

        updateStatus();
    }

    private void requestUsagePermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            Intent intent = new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS);
            startActivity(intent);
            Toast.makeText(this, "Enable 'App Usage Monitor' in the list", Toast.LENGTH_LONG).show();
        }
    }

    private boolean hasUsagePermission() {
        AppOpsManager appOps = (AppOpsManager) getSystemService(Context.APP_OPS_SERVICE);
        int mode = appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, 
                                         android.os.Process.myUid(), 
                                         getPackageName());
        return mode == AppOpsManager.MODE_ALLOWED;
    }

    private void startMonitoring() {
        if (!hasUsagePermission()) {
            Toast.makeText(this, "Please grant Usage Access permission first!", Toast.LENGTH_LONG).show();
            return;
        }

        Intent serviceIntent = new Intent(this, UsageMonitorService.class);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(serviceIntent);
        } else {
            startService(serviceIntent);
        }
        
        statusText.setText("Status: Running in Background");
        Toast.makeText(this, "Monitoring started", Toast.LENGTH_SHORT).show();
    }

    private void stopMonitoring() {
        Intent serviceIntent = new Intent(this, UsageMonitorService.class);
        stopService(serviceIntent);
        
        statusText.setText("Status: Stopped");
        Toast.makeText(this, "Monitoring stopped", Toast.LENGTH_SHORT).show();
    }

    private void viewLogs() {
        Cursor cursor = db.rawQuery("SELECT package_name, start_time, end_time, duration FROM usage_logs ORDER BY id DESC LIMIT 10", null);
        
        StringBuilder logText = new StringBuilder("Recent Activity:\n\n");
        
        if (cursor.moveToFirst()) {
            SimpleDateFormat sdf = new SimpleDateFormat("HH:mm:ss", Locale.getDefault());
            do {
                String pkg = cursor.getString(0);
                double startTime = cursor.getDouble(1);
                double endTime = cursor.getDouble(2);
                double duration = cursor.getDouble(3);
                
                String appName = pkg.substring(pkg.lastIndexOf('.') + 1);
                String startStr = sdf.format(new Date((long)(startTime * 1000)));
                String endStr = endTime > 0 ? sdf.format(new Date((long)(endTime * 1000))) : "Running";
                String durStr = duration > 0 ? String.format("%.1fs", duration) : "N/A";
                
                logText.append("[").append(appName).append("]\n");
                logText.append("Start: ").append(startStr).append(" | End: ").append(endStr);
                logText.append(" | Dur: ").append(durStr).append("\n\n");
            } while (cursor.moveToNext());
        } else {
            logText.append("No logs recorded yet.\n\nStart monitoring first.");
        }
        
        cursor.close();
        
        android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(this);
        builder.setTitle("Logs")
               .setMessage(logText.toString())
               .setPositiveButton("OK", null)
               .show();
    }

    private void updateStatus() {
        Intent serviceIntent = new Intent(this, UsageMonitorService.class);
        boolean isRunning = UsageMonitorService.isRunning;
        
        if (isRunning) {
            statusText.setText("Status: Running in Background");
        } else {
            statusText.setText("Status: Stopped");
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
        if (db != null) {
            db.close();
        }
    }
}
