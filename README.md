# DPI

A minimal Android display switcher based on the display-control approach used by [Scalara](https://github.com/OhMyDitzzy/Scalara).

## What it does
- Detects and preserves the physical display resolution and density as the immutable **Native** profile.
- Lets the user configure one custom resolution and DPI.
- A single large center button switches between Native and Custom.
- Applies changes immediately through Shizuku shell access; no reboot is required.
- Includes setup instructions for starting Shizuku through wireless debugging or ADB.

## Requirements
- Android 7.0 (API 24) or newer.
- Shizuku running and this app authorized. Shizuku can be started using wireless debugging on-device or with ADB from a computer.

## Build
The GitHub Actions workflow builds a debug APK on every push. The APK is available as the `DPI-debug` artifact.

## Safety
The Native profile is read from the device's physical display metrics and cannot be edited or deleted. If a custom mode becomes unusable, run:
```sh
adb shell wm size reset
adb shell wm density reset
```

## Attribution
The display-management concept and implementation approach are informed by Scalara by OhMyDitzzy. Scalara is licensed under Apache License 2.0. This repository is an independent minimal implementation; see `NOTICE` and `LICENSE`.
