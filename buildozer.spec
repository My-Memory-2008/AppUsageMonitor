[app]
title = App Usage Monitor
package.name = appmonitor
package.domain = org.test

source.dir = .
source.include_exts = py,png,jpg,kv,atlas
version = 1.0

# ONLY ONE requirements line. pip==23.3.1 prevents the capture_logging crash.
requirements = python3,kivy,pyjnius,android,pip==23.3.1

android.permissions = FOREGROUND_SERVICE,PACKAGE_USAGE_STATS,RECEIVE_BOOT_COMPLETED,WAKE_LOCK

# No ":foreground" tag, which breaks the parser
android.services = MyService:service.py
android.accept_sdk_license = True

# Locks the SDK to stable versions, bypassing the broken 38.0.0rc2 auto-download
android.api = 33
android.minapi = 21
android.ndk = 27c
android.build_tools_version = 33.0.0

orientation = portrait
fullscreen = 0
