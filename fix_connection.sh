#!/bin/bash

echo "====================================="
echo "SpaceTec App Connection Fix Script"
echo "====================================="

# Check if device is connected
if ! adb devices | grep -q "device$"; then
    echo "❌ No Android device connected. Please connect your device and enable USB debugging."
    exit 1
fi

echo "✅ Device connected"

# Set JAVA_HOME
export JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64
echo "✅ JAVA_HOME set to: $JAVA_HOME"

# Clean and build the app
echo "🔨 Building the app..."
./gradlew clean assembleDebug --no-daemon --stacktrace

if [ $? -ne 0 ]; then
    echo "❌ Build failed. Trying to install existing APK..."
    if [ -f "./app/build/outputs/apk/debug/app-debug.apk" ]; then
        echo "📦 Found existing debug APK"
    else
        echo "❌ No APK found. Please build the app manually in Android Studio."
        exit 1
    fi
else
    echo "✅ Build successful"
fi

# Uninstall old version
echo "🗑️  Uninstalling old version..."
adb uninstall com.spacetec.diagnostic 2>/dev/null

# Install the app
echo "📲 Installing updated app..."
adb install -r ./app/build/outputs/apk/debug/app-debug.apk

if [ $? -eq 0 ]; then
    echo "✅ App installed successfully"
else
    echo "❌ Installation failed"
    exit 1
fi

# Grant permissions
echo "🔐 Granting permissions..."
adb shell pm grant com.spacetec.diagnostic android.permission.ACCESS_FINE_LOCATION
adb shell pm grant com.spacetec.diagnostic android.permission.ACCESS_COARSE_LOCATION
adb shell pm grant com.spacetec.diagnostic android.permission.BLUETOOTH_SCAN
adb shell pm grant com.spacetec.diagnostic android.permission.BLUETOOTH_CONNECT

echo "✅ Permissions granted"

# Start the app
echo "🚀 Starting the app..."
adb shell am start -n com.spacetec.diagnostic/.MainActivity

echo ""
echo "====================================="
echo "✅ Fix applied successfully!"
echo "====================================="
echo ""
echo "Next steps:"
echo "1. Make sure your Autel scanner is powered on"
echo "2. Enable Bluetooth on your device"
echo "3. Open the Connection screen in the app"
echo "4. Your scanner should appear in the list"
echo ""
echo "Expected device names:"
echo "- Maxi-CFJ2MCC04078"
echo "- Autel-BM78PAD1234"
echo "- Or any device with 'Autel', 'Maxi', or 'VCI' in the name"
echo ""
echo "If you still have issues, run: ./monitor_spacetec_logs.sh"
