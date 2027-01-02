---
description: Build and install the debug APK
---

1. Build the debug APK
// turbo
```
.\gradlew.bat assembleDebug
```

2. Install the APK to the connected device
// turbo
```
adb install -r app/build/outputs/apk/debug/Freezer-1.0.0-universal-debug.apk
```
