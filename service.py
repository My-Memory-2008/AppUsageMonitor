import time
import sqlite3
import os
from jnius import autoclass, cast

def get_context():
    PythonService = autoclass('org.kivy.android.PythonService')
    return PythonService.mService

def get_db_path():
    context = get_context()
    return os.path.join(context.getFilesDir().getAbsolutePath(), 'app_usage.db')

def get_top_app():
    Context = autoclass('android.content.Context')
    UsageStatsManager = autoclass('android.app.usage.UsageStatsManager')
    System = autoclass('java.lang.System')
    
    context = get_context()
    usage_stats_manager = context.getSystemService(Context.USAGE_STATS_SERVICE)
    
    current_time = System.currentTimeMillis()
    begin_time = current_time - 5000  
    
    usage_stats_list = usage_stats_manager.queryUsageStats(
        UsageStatsManager.INTERVAL_BEST, begin_time, current_time
    )
    
    size = usage_stats_list.size()
    top_app = None
    max_time = 0
    
    for i in range(size):
        stat = usage_stats_list.get(i)
        last_time = stat.getLastTimeUsed()
        if last_time > max_time:
            max_time = last_time
            top_app = stat.getPackageName()
            
    return top_app

def init_db():
    conn = sqlite3.connect(get_db_path())
    c = conn.cursor()
    c.execute('''CREATE TABLE IF NOT EXISTS usage_logs
                 (id INTEGER PRIMARY KEY AUTOINCREMENT,
                  package_name TEXT,
                  start_time REAL,
                  end_time REAL,
                  duration REAL)''')
    conn.commit()
    conn.close()

def log_transition(current_app, last_app):
    if current_app == last_app:
        return
    
    conn = sqlite3.connect(get_db_path())
    c = conn.cursor()
    now = time.time()
    
    if last_app:
        c.execute('''UPDATE usage_logs SET end_time = ?, duration = ? - start_time 
                     WHERE package_name = ? AND end_time IS NULL 
                     ORDER BY start_time DESC LIMIT 1''', 
                  (now, now, last_app))
    
    if current_app:
        c.execute("INSERT INTO usage_logs (package_name, start_time) VALUES (?, ?)",
                  (current_app, now))
                  
    conn.commit()
    conn.close()

# --- Main Background Loop ---
last_app = None
init_db()

while True:
    try:
        current_app = get_top_app()
        if current_app != last_app:
            log_transition(current_app, last_app)
            last_app = current_app
    except Exception:
        pass  # Silently ignore transient errors to keep the service alive
    
    time.sleep(3) 
