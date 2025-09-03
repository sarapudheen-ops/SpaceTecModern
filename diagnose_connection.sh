#!/bin/bash

echo "======================================"
echo "SpaceTec Connection Diagnostic Script"
echo "======================================"
echo ""

# Check device connection
echo "1. Checking device connection..."
if adb devices | grep -q "device$"; then
    echo "   ✅ Device connected"
    DEVICE_MODEL=$(adb shell getprop ro.product.model | tr -d '\r')
    DEVICE_API=$(adb shell getprop ro.build.version.sdk | tr -d '\r')
    echo "   📱 Device: $DEVICE_MODEL (API $DEVICE_API)"
else
    echo "   ❌ No device connected"
    exit 1
fi

# Check if app is installed
echo ""
echo "2. Checking app installation..."
if adb shell pm list packages | grep -q "com.spacetec.diagnostic"; then
    echo "   ✅ App is installed"
    APP_VERSION=$(adb shell dumpsys package com.spacetec.diagnostic | grep versionName | head -1 | awk '{print $1}' | cut -d'=' -f2)
    echo "   📦 Version: $APP_VERSION"
else
    echo "   ❌ App not installed"
fi

# Check permissions
echo ""
echo "3. Checking permissions..."
PERMS=$(adb shell dumpsys package com.spacetec.diagnostic | grep -E "permission.*BLUETOOTH|permission.*LOCATION")
echo "$PERMS" | while read line; do
    if echo "$line" | grep -q "granted=true"; then
        echo "   ✅ $line"
    else
        echo "   ❌ $line"
    fi
done

# Check Bluetooth status
echo ""
echo "4. Checking Bluetooth status..."
BT_STATUS=$(adb shell settings get global bluetooth_on)
if [ "$BT_STATUS" = "1" ]; then
    echo "   ✅ Bluetooth is enabled"
else
    echo "   ❌ Bluetooth is disabled"
fi

# Check for paired Autel devices
echo ""
echo "5. Checking for paired Autel devices..."
adb shell dumpsys bluetooth_manager | grep -A 5 "Bonded devices" | grep -E "(Autel|Maxi|VCI)" || echo "   ⚠️  No Autel devices paired"

# Check native libraries
echo ""
echo "6. Checking native libraries in APK..."
if [ -f "./app/build/outputs/apk/debug/app-debug.apk" ]; then
    unzip -l ./app/build/outputs/apk/debug/app-debug.apk | grep -E "lib.*\.so" | grep -E "(Comm|j2534|MaxiDas|passthru|autel_bluetooth)" | head -10
else
    echo "   ⚠️  APK not found"
fi

# Check for crash logs
echo ""
echo "7. Checking for recent crashes..."
CRASHES=$(adb logcat -d -b crash | grep -A 5 "com.spacetec.diagnostic" | tail -20)
if [ -n "$CRASHES" ]; then
    echo "   ❌ Recent crashes detected:"
    echo "$CRASHES" | grep -E "(FATAL|UnsatisfiedLinkError|Exception)"
else
    echo "   ✅ No recent crashes"
fi

# Check device architecture
echo ""
echo "8. Checking device architecture..."
ARCH=$(adb shell getprop ro.product.cpu.abi)
echo "   📐 Architecture: $ARCH"
if [ -d "./app/src/main/jniLibs/$ARCH" ]; then
    echo "   ✅ Native libraries available for $ARCH"
    ls -la "./app/src/main/jniLibs/$ARCH/" | grep -E "(Comm|j2534|MaxiDas)" | head -5
else
    echo "   ❌ No native libraries for $ARCH"
fi

echo ""
echo "======================================"
echo "Diagnostic Summary:"
echo "======================================"
echo ""
echo "Common issues to check:"
echo "1. If permissions are denied, run: ./fix_connection.sh"
echo "2. If Bluetooth is disabled, enable it in device settings"
echo "3. If no Autel device is paired, put scanner in pairing mode"
echo "4. If crashes show UnsatisfiedLinkError, the JNI fix needs to be applied"
echo ""
echo "For real-time monitoring, run: ./monitor_spacetec_logs.sh"
