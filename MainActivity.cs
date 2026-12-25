using Android.App;
using Android.Content;
using Android.OS;
using Android.Provider;
using Android.Widget;

namespace OfflineAppTracker
{
    [Activity(Label = "Offline App Tracker", MainLauncher = true)]
    public class MainActivity : Activity
    {
        protected override void OnCreate(Bundle? savedInstanceState)
        {
            base.OnCreate(savedInstanceState);
            SetContentView(Resource.Layout.activity_main);

            var statusText = FindViewById<TextView>(Resource.Id.reportTextView)!;
            var refreshBtn = FindViewById<Button>(Resource.Id.refreshButton)!;

            CheckAndStartTracking();

            refreshBtn.Click += (s, e) =>
            {
                CheckAndStartTracking();
                string csvPath = Path.Combine(FilesDir!.AbsolutePath, "usage_logs.csv");
                statusText.Text = AnalyzeUsageLogs(csvPath);
            };
        }

        protected override void OnResume()
        {
            base.OnResume();
            CheckAndStartTracking();
        }

        private void CheckAndStartTracking()
        {
            if (!HasUsageStatsPermission())
            {
                Toast.MakeText(this, "Enable Usage Access for Offline App Tracker", ToastLength.Long)?.Show();
                StartActivity(new Intent(Settings.ActionUsageAccessSettings));
            }
            else
            {
                var intent = new Intent(this, typeof(UsageMonitorService));
                if (Build.VERSION.SdkInt >= BuildVersionCodes.O)
                    StartForegroundService(intent);
                else
                    StartService(intent);
            }
        }

        private bool HasUsageStatsPermission()
        {
            var appOps = (AppOpsManager?)GetSystemService(AppOpsService);
            var mode = appOps?.UnsafeCheckOpNoThrow(
                AppOpsManager.OpstrGetUsageStats,
                Process.MyUid(),
                PackageName!
            );
            return mode == AppOpsManagerMode.Allowed;
        }

        private string AnalyzeUsageLogs(string csvPath)
        {
            if (!File.Exists(csvPath)) return "No usage data recorded yet.";

            var lines = File.ReadAllLines(csvPath).Skip(1).ToList();
            if (lines.Count == 0) return "Log file is empty. Open and close a few apps first.";

            var openEvents = new Dictionary<string, DateTime>();
            var sessions = new List<string>();
            var istZone = TimeZoneInfo.FindSystemTimeZoneById("Asia/Kolkata");

            foreach (var line in lines)
            {
                var parts = line.Split(',');
                if (parts.Length < 3) continue;

                string pkg = parts[0];
                string eventType = parts[1];
                if (!long.TryParse(parts[2], out long ms)) continue;

                var utcTime = DateTimeOffset.FromUnixTimeMilliseconds(ms).UtcDateTime;
                var localTime = TimeZoneInfo.ConvertTimeFromUtc(utcTime, istZone);

                if (eventType == "OPENED")
                {
                    openEvents[pkg] = localTime;
                }
                else if (eventType == "CLOSED" && openEvents.TryGetValue(pkg, out var startTime))
                {
                    openEvents.Remove(pkg);
                    double duration = (localTime - startTime).TotalSeconds;
                    if (duration >= 1.0)
                    {
                        string shortName = pkg.Split('.').Last();
                        sessions.Add(
                            $"App: {shortName} ({pkg})\n" +
                            $"Opened: {startTime:hh:mm:ss tt}\n" +
                            $"Closed: {localTime:hh:mm:ss tt}\n" +
                            $"Duration: {Math.Round(duration, 1)} sec\n" +
                            new string('-', 34)
                        );
                    }
                }
            }

            if (sessions.Count == 0) return "No completed app sessions yet.";
            sessions.Reverse();
            return string.Join("\n", sessions.Take(25));
        }
    }
}
