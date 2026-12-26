[app]
title = App Usage Monitor
package.name = appmonitor
package.domain = org.test

source.dir = .
source.include_exts = py,png,jpg,kv,atlas
version = 1.1

requirements = python3,kivy,pyjnius,android

# CRITICAL: Removed FOREGROUND_SERVICE to prevent Android 14/15 crashes.
# Added WAKE_LOCK to help keep the background service alive on OPPO.
android.permissions = PACKAGE_USAGE_STATS,RECEIVE_BOOT_COMPLETED,WAKE_LOCK

# CRITICAL: Standard background service. No ':foreground' tag.
android.services = MyService:service.py
android.accept_sdk_license = True

android.api = 33
android.minapi = 21
android.ndk = 27c
android.build_tools_version = 33.0.0

p4a.source_dir = /home/runner/python-for-android

orientation = portrait
fullscreen = 0
