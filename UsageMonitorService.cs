using Android.App;
using Android.App.Usage;
using Android.Content;
using Android.Content.PM;
using Android.OS;
using System.Timers;

namespace OfflineAppTracker
{
    [Service(Exported = false, ForegroundServiceType = ForegroundService.TypeDataSync)]
    public class UsageMonitorService : Service
    {
        private System.Timers.Timer? _timer;
        private long _lastCheckedTime;
        private string _logFilePath = string.Empty;

        public override void OnCreate()
        {
            base.OnCreate();
            _lastCheckedTime = DateTimeOffset.UtcNow.ToUnixTimeMilliseconds();
            _logFilePath = Path.Combine(FilesDir!.AbsolutePath, "usage_logs.csv");

            if (!File.Exists(_logFilePath))
            {
                File.WriteAllText(_logFilePath, "package_name,event_type,timestamp\n");
            }

            StartForegroundNotification();

            _timer = new System.Timers.Timer(5000);
            _timer.Elapsed += (s, e) => CheckAppEvents();
            _timer.Start();
        }

        private void CheckAppEvents()
        {
            var usm = (UsageStatsManager?)GetSystemService(UsageStatsService);
            if (usm == null) return;

            long currentTime = DateTimeOffset.UtcNow.ToUnixTimeMilliseconds();
            var usageEvents = usm.QueryEvents(_lastCheckedTime, currentTime);
            var ev = new UsageEvents.Event();

            while (usageEvents != null && usageEvents.HasNextEvent)
            {
                usageEvents.GetNextEvent(ev);
                string? type = ev.EventType switch
                {
                    UsageEventType.ActivityResumed => "OPENED",
                    UsageEventType.ActivityPaused => "CLOSED",
                    _ => null
                };

                if (type != null)
                {
                    File.AppendAllText(_logFilePath, $"{ev.PackageName},{type},{ev.TimeStamp}\n");
                }
            }
            _lastCheckedTime = currentTime;
        }

        private void StartForegroundNotification()
        {
            string channelId = "usage_monitor_channel";
            if (Build.VERSION.SdkInt >= BuildVersionCodes.O)
            {
                var channel = new NotificationChannel(channelId, "Background Usage Monitor", NotificationImportance.Low);
                var manager = (NotificationManager?)GetSystemService(NotificationService);
                manager?.CreateNotificationChannel(channel);
            }

            var notification = new Notification.Builder(this, channelId)
                .SetContentTitle("Offline Tracker Active")
                .SetContentText("Recording app open/close timings locally")
                .SetSmallIcon(Android.Resource.Drawable.IcMenuRecentHistory)
                .Build();

            StartForeground(1, notification);
        }

        public override void OnDestroy()
        {
            _timer?.Stop();
            _timer?.Dispose();
            base.OnDestroy();
        }

        public override IBinder? OnBind(Intent? intent) => null;
    }
}
