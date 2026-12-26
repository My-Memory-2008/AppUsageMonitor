[app]
title = App Usage Monitor
package.name = appmonitor
package.domain = org.test

source.dir = .
source.include_exts = py,png,jpg,kv,atlas
version = 1.0

# Use standard python3. The master branch of p4a has the pip compatibility fixes.
requirements = python3,kivy,pyjnius,android

android.permissions = FOREGROUND_SERVICE,PACKAGE_USAGE_STATS,RECEIVE_BOOT_COMPLETED,WAKE_LOCK
android.services = MyService:service.py
android.accept_sdk_license = True

android.api = 33
android.minapi = 21
android.ndk = 27c
android.build_tools_version = 33.0.0

# CRITICAL: Use the master branch of python-for-android, which contains the fix for the new pip crash
p4a.branch = master

orientation = portrait
fullscreen = 0
