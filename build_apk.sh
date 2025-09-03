#!/bin/bash

echo "============================================"
echo "Building SpaceTec Modern APK"
echo "============================================"

# Clean previous builds
echo "Cleaning previous builds..."
./gradlew clean

# Build debug APK
echo "Building debug APK..."
./gradlew assembleDebug

# Check if build was successful
if [ $? -eq 0 ]; then
    echo ""
    echo "============================================"
    echo "Build successful!"
    echo "============================================"
    echo ""
    echo "APK location:"
    echo "Debug: app/build/outputs/apk/debug/app-debug.apk"
    echo ""
    
    # Copy APK to project root for easy access
    cp app/build/outputs/apk/debug/app-debug.apk ./SpaceTecModern-debug.apk
    echo "APK copied to: ./SpaceTecModern-debug.apk"
    
    # Show APK size
    echo ""
    echo "APK size: $(du -h ./SpaceTecModern-debug.apk | cut -f1)"
    
    echo ""
    echo "To install on device:"
    echo "adb install -r ./SpaceTecModern-debug.apk"
else
    echo ""
    echo "============================================"
    echo "Build failed! Check the error messages above."
    echo "============================================"
    exit 1
fi
