# DPI

A minimal Android display switcher based on the display-management approach used by [Scalara](https://github.com/OhMyDitzzy/Scalara).

## Features
- Reads the physical (unforced) display resolution and density through Android's hidden `IWindowManager` API.
- Keeps the Native profile read-only: it cannot be edited or deleted.
- Stores one Custom profile (width, height, DPI) in app settings.
- One large center button switches between Native and Custom immediately.
- Permission can be granted either directly through ADB or through Shizuku.
- Includes recovery commands in the in-app help.

## Permission setup

**ADB (one-time grant):**
```sh
adb shell pm grant app.dpi.switcher android.permission.WRITE_SECURE_SETTINGS
```
Then reopen DPI.

**Shizuku:**
1. Install and start [Shizuku](https://shizuku.rikka.app/).
2. On Android 11+, Shizuku can be started using Wireless debugging; a computer with ADB can also be used.
3. In DPI, tap the center button and approve the Shizuku request. DPI then asks Shizuku to grant `WRITE_SECURE_SETTINGS` once.

## Build
GitHub Actions builds a debug APK on every push to `main`. Download the `DPI-debug` artifact from the workflow run.

## Recovery
If the display becomes difficult to use, connect ADB and run:
```sh
adb shell wm size reset
adb shell wm density reset
```

## Attribution and license
DPI is an independent minimal implementation inspired by Scalara's display-management approach. The hidden WindowManager controller is adapted from Scalara by OhMyDitzzy, under Apache License 2.0. See `NOTICE` and `LICENSE`.
