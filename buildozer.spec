[app]
title = App Usage Monitor
package.name = appmonitor
package.domain = org.test

source.dir = .
source.include_exts = py,png,jpg,kv,atlas
version = 1.0

requirements = python3,kivy,pyjnius,android

# Permissions for background running and usage stats
android.permissions = FOREGROUND_SERVICE,PACKAGE_USAGE_STATS,RECEIVE_BOOT_COMPLETED,WAKE_LOCK

# Define the background service as a Foreground Service
android.services = MyService:./service.py:foreground

# Accept Android SDK licenses automatically during build
android.accept_sdk_license = True

# --- CRITICAL FIX: Explicitly lock API, NDK, and BUILD TOOLS versions ---
android.api = 33
android.minapi = 21
android.ndk = 27c
android.build_tools_version = 33.0.0
# ------------------------------------------------------------------------

orientation = portrait
fullscreen = 0
