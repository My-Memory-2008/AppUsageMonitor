[app]
title = App Usage Monitor
package.name = appmonitor
package.domain = org.test

source.dir = .
source.include_exts = py,png,jpg,kv,atlas
version = 1.2

requirements = python3,kivy,pyjnius,android

# CRITICAL: Use FULL Android permission paths, one per line
android.permissions = \
    android.permission.PACKAGE_USAGE_STATS, \
    android.permission.RECEIVE_BOOT_COMPLETED, \
    android.permission.WAKE_LOCK, \
    android.permission.FOREGROUND_SERVICE

# Service declaration for Android 12+
android.services = MyService:service.py:foreground

android.accept_sdk_license = True

android.api = 33
android.minapi = 21
android.ndk = 27c
android.build_tools_version = 33.0.0

p4a.source_dir = /home/runner/python-for-android

orientation = portrait
fullscreen = 0

log_level = 2
