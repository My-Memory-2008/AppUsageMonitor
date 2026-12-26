import sys
import traceback

# Global exception handler to catch ALL crashes
def global_exception_handler(exc_type, exc_value, exc_traceback):
    error_msg = "".join(traceback.format_exception(exc_type, exc_value, exc_traceback))
    print(f"CRITICAL ERROR: {error_msg}", file=sys.stderr)
    # Try to show popup if Kivy is running
    try:
        from kivy.uix.popup import Popup
        from kivy.uix.label import Label
        popup = Popup(title="App Error", 
                     content=Label(text=str(exc_value), halign='left', valign='top'),
                     size_hint=(0.9, 0.8))
        popup.open()
    except:
        pass

sys.excepthook = global_exception_handler

import time
import sqlite3
import os

from kivy.app import App
from kivy.uix.boxlayout import BoxLayout
from kivy.uix.button import Button
from kivy.uix.label import Label
from kivy.uix.popup import Popup

class UsageMonitorApp(App):
    def build(self):
        layout = BoxLayout(orientation='vertical', padding=20, spacing=20)
        
        self.status_label = Label(text="Status: Stopped\n\nTap buttons below", 
                                 font_size=18, color=(1, 0, 0, 1))
        
        perm_btn = Button(text="1. Grant Usage Access Permission", size_hint_y=0.2)
        perm_btn.bind(on_press=self.request_permission)
        
        start_btn = Button(text="2. Start Monitoring", size_hint_y=0.2, 
                          background_color=(0.2, 0.8, 0.2, 1))
        start_btn.bind(on_press=self.start_service)
        
        stop_btn = Button(text="3. Stop Monitoring", size_hint_y=0.2, 
                         background_color=(0.8, 0.2, 0.2, 1))
        stop_btn.bind(on_press=self.stop_service)
        
        view_btn = Button(text="4. View Recent Logs", size_hint_y=0.2)
        view_btn.bind(on_press=self.view_logs)
        
        layout.add_widget(self.status_label)
        layout.add_widget(perm_btn)
        layout.add_widget(start_btn)
        layout.add_widget(stop_btn)
        layout.add_widget(view_btn)
        
        return layout

    def show_popup(self, title, text):
        content = Label(text=str(text), halign='left', valign='top', 
                       text_size=(400, None))
        popup = Popup(title=title, content=content, size_hint=(0.9, 0.8))
        popup.open()

    def request_permission(self):
        try:
            from jnius import autoclass
            Intent = autoclass('android.content.Intent')
            Settings = autoclass('android.provider.Settings')
            PythonActivity = autoclass('org.kivy.android.PythonActivity')
            context = PythonActivity.mActivity
            intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            self.status_label.text = "Status: Permission screen opened\n\nEnable for this app"
        except Exception as e:
            self.show_popup("Permission Error", f"{type(e).__name__}: {str(e)}")

    def start_service(self):
        try:
            from android import start_service
            start_service('App Usage Monitor', 'Monitoring app usage', '')
            self.status_label.text = "Status: Running in Background\n\nService started"
            self.status_label.color = (0, 1, 0, 1)
        except Exception as e:
            self.show_popup("Start Service Error", f"{type(e).__name__}: {str(e)}")

    def stop_service(self):
        try:
            from android import stop_service
            stop_service()
            self.status_label.text = "Status: Stopped\n\nService stopped"
            self.status_label.color = (1, 0, 0, 1)
        except Exception as e:
            self.show_popup("Stop Service Error", f"{type(e).__name__}: {str(e)}")

    def view_logs(self):
        try:
            from jnius import autoclass
            PythonActivity = autoclass('org.kivy.android.PythonActivity')
            context = PythonActivity.mActivity
            db_path = os.path.join(context.getFilesDir().getAbsolutePath(), 'app_usage.db')
            
            if not os.path.exists(db_path):
                self.show_popup("No Data", "No logs recorded yet.\n\nStart monitoring first.")
                return
                
            conn = sqlite3.connect(db_path)
            c = conn.cursor()
            c.execute("SELECT package_name, start_time, end_time, duration FROM usage_logs ORDER BY id DESC LIMIT 5")
            rows = c.fetchall()
            conn.close()
            
            if not rows:
                self.show_popup("No Data", "No logs recorded yet.\n\nStart monitoring first.")
                return
                
            text = "Recent Activity:\n\n"
            for row in rows:
                pkg, start, end, dur = row
                start_str = time.strftime('%H:%M:%S', time.localtime(start))
                end_str = time.strftime('%H:%M:%S', time.localtime(end)) if end else "Running"
                dur_str = f"{dur:.1f}s" if dur else "N/A"
                app_name = pkg.split('.')[-1] 
                text += f"[{app_name}]\nStart: {start_str} | End: {end_str} | Dur: {dur_str}\n\n"
                
            self.show_popup("Logs", text)
        except Exception as e:
            self.show_popup("View Logs Error", f"{type(e).__name__}: {str(e)}")

if __name__ == '__main__':
    try:
        UsageMonitorApp().run()
    except Exception as e:
        print(f"FATAL: {e}", file=sys.stderr)
        raise
