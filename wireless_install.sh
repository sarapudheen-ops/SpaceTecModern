#!/bin/bash

# Wireless ADB Installation Script for SpaceTec Modern

echo "=== SpaceTec Modern Wireless Installation ==="
echo

# Function to show instructions
show_instructions() {
    echo "Prerequisites:"
    echo "1. Enable Developer Options on your Android device"
    echo "2. Enable 'Wireless debugging' in Developer Options"
    echo "3. Make sure your device and computer are on the same network"
    echo
}

# Function to pair device (for first time connection)
pair_device() {
    echo "=== Pairing Mode ==="
    echo "On your Android device:"
    echo "1. Go to Settings → Developer Options → Wireless debugging"
    echo "2. Tap 'Pair device with pairing code'"
    echo "3. Note the pairing code and port number shown"
    echo
    read -p "Enter the pairing IP address and port (e.g., 192.168.1.100:12345): " pair_address
    read -p "Enter the 6-digit pairing code: " pair_code
    
    echo "Attempting to pair..."
    adb pair $pair_address $pair_code
    
    if [ $? -eq 0 ]; then
        echo "✓ Pairing successful!"
    else
        echo "✗ Pairing failed. Please try again."
        return 1
    fi
}

# Function to connect to device
connect_device() {
    echo "=== Connection Mode ==="
    echo "On your Android device:"
    echo "1. Go to Settings → Developer Options → Wireless debugging"
    echo "2. Look for 'IP address & Port' (e.g., 192.168.1.100:5555)"
    echo
    read -p "Enter the device IP address and port: " device_address
    
    echo "Connecting to device..."
    adb connect $device_address
    
    if [ $? -eq 0 ]; then
        echo "✓ Connected successfully!"
        return 0
    else
        echo "✗ Connection failed. Please check the IP address and try again."
        return 1
    fi
}

# Function to install APK
install_apk() {
    local apk_path="app/build/outputs/apk/release/app-release.apk"
    
    if [ ! -f "$apk_path" ]; then
        echo "✗ APK not found at: $apk_path"
        echo "Please build the project first with: ./gradlew assembleRelease"
        return 1
    fi
    
    echo
    echo "=== Installing SpaceTec Modern ==="
    echo "APK size: $(ls -lh $apk_path | awk '{print $5}')"
    echo
    
    # Check if any device is connected
    if ! adb devices | grep -q "device$"; then
        echo "✗ No device connected. Please connect first."
        return 1
    fi
    
    echo "Installing APK..."
    adb install -r $apk_path
    
    if [ $? -eq 0 ]; then
        echo
        echo "✓ SpaceTec Modern installed successfully!"
        echo "✓ You can now launch the app on your device"
        
        # Optional: Launch the app
        read -p "Do you want to launch the app now? (y/n): " launch_app
        if [[ $launch_app == "y" || $launch_app == "Y" ]]; then
            echo "Launching SpaceTec Modern..."
            adb shell monkey -p com.spacetec.diagnostic -c android.intent.category.LAUNCHER 1
        fi
    else
        echo "✗ Installation failed. Please check the device logs."
        return 1
    fi
}

# Main menu
main() {
    show_instructions
    
    while true; do
        echo
        echo "Choose an option:"
        echo "1. Pair new device (first time only)"
        echo "2. Connect to paired device"
        echo "3. Install SpaceTec Modern APK"
        echo "4. Show connected devices"
        echo "5. Disconnect all devices"
        echo "6. Exit"
        echo
        read -p "Enter your choice (1-6): " choice
        
        case $choice in
            1)
                pair_device
                ;;
            2)
                connect_device
                ;;
            3)
                install_apk
                ;;
            4)
                echo
                adb devices
                ;;
            5)
                echo "Disconnecting all devices..."
                adb disconnect
                ;;
            6)
                echo "Goodbye!"
                exit 0
                ;;
            *)
                echo "Invalid choice. Please try again."
                ;;
        esac
    done
}

# Run main function
main
