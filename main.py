import time
import sqlite3
import os
from kivy.app import App
from kivy.uix.boxlayout import BoxLayout
from kivy.uix.button import Button
from kivy.uix.label import Label
from kivy.uix.popup import Popup
from jnius import autoclass, cast

Context = autoclass('android.content.Context')
Intent = autoclass('android.content.Intent')
Settings = autoclass('android.provider.Settings')
PythonActivity = autoclass('org.kivy.android.PythonActivity')

def get_context():
    return PythonActivity.mActivity

class UsageMonitorApp(App):
    def build(self):
        layout = BoxLayout(orientation='vertical', padding=20, spacing=20)
        
        self.status_label = Label(text="Status: Stopped", font_size=20, color=(1, 0, 0, 1))
        
        perm_btn = Button(text="1. Grant Usage Access Permission", size_hint_y=0.2)
        perm_btn.bind(on_press=self.request_permission)
        
        start_btn = Button(text="2. Start Monitoring", size_hint_y=0.2, background_color=(0.2, 0.8, 0.2, 1))
        start_btn.bind(on_press=self.start_service)
        
        stop_btn = Button(text="3. Stop Monitoring", size_hint_y=0.2, background_color=(0.8, 0.2, 0.2, 1))
        stop_btn.bind(on_press=self.stop_service)
        
        view_btn = Button(text="4. View Recent Logs", size_hint_y=0.2)
        view_btn.bind(on_press=self.view_logs)
        
        layout.add_widget(self.status_label)
        layout.add_widget(perm_btn)
        layout.add_widget(start_btn)
        layout.add_widget(stop_btn)
        layout.add_widget(view_btn)
        
        return layout

    def request_permission(self):
        try:
            context = get_context()
            intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
            context.startActivity(intent)
        except Exception as e:
            self.show_popup("Error", f"Failed to open settings: {e}")

    def start_service(self):
        try:
            import android
            # CORRECT syntax for python-for-android: requires title, description, and arg
            android.start_service(title='App Usage Monitor', description='Monitoring app usage', arg='')
            self.status_label.text = "Status: Running in Background"
            self.status_label.color = (0, 1, 0, 1)
        except Exception as e:
            self.show_popup("Error", f"Failed to start service: {e}")

    def stop_service(self):
        try:
            import android
            android.stop_service()
            self.status_label.text = "Status: Stopped"
            self.status_label.color = (1, 0, 0, 1)
        except Exception as e:
            self.show_popup("Error", f"Failed to stop service: {e}")

    def view_logs(self):
        try:
            context = get_context()
            db_path = os.path.join(context.getFilesDir().getAbsolutePath(), 'app_usage.db')
            
            if not os.path.exists(db_path):
                self.show_popup("No Data", "No logs recorded yet.")
                return
                
            conn = sqlite3.connect(db_path)
            c = conn.cursor()
            c.execute("SELECT package_name, start_time, end_time, duration FROM usage_logs ORDER BY id DESC LIMIT 5")
            rows = c.fetchall()
            conn.close()
            
            if not rows:
                self.show_popup("No Data", "No logs recorded yet.")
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
            self.show_popup("Error", f"Failed to read logs: {e}")

    def show_popup(self, title, text):
        popup = Popup(title=title, content=Label(text=text, halign='left', valign='top'), 
                      size_hint=(0.9, 0.8))
        popup.open()

if __name__ == '__main__':
    UsageMonitorApp().run()
