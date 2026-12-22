
#!/usr/bin/env bash

set -e

echo "Building Thal Keyboard..."
./gradlew assembleDebug

echo "Installing APK..."
adb -s emulator-5554 install -r app/build/outputs/apk/debug/app-debug.apk

echo "Opening keyboard settings..."
adb -s emulator-5554 shell am start -a android.settings.INPUT_METHOD_SETTINGS

echo "Done!"
