[app]
title = App Usage Monitor
package.name = appmonitor
package.domain = org.test

source.dir = .
source.include_exts = py,png,jpg,kv,atlas
version = 1.0

requirements = python3,kivy,pyjnius,android

android.permissions = FOREGROUND_SERVICE,PACKAGE_USAGE_STATS,RECEIVE_BOOT_COMPLETED,WAKE_LOCK
android.services = MyService:service.py
android.accept_sdk_license = True

android.api = 33
android.minapi = 21
android.ndk = 27c
android.build_tools_version = 33.0.0

# CRITICAL: Point Buildozer to our locally patched, bug-free version of python-for-android
p4a.source_dir = /home/runner/python-for-android

orientation = portrait
fullscreen = 0
