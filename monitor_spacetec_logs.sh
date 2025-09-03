#!/bin/bash

# Monitor SpaceTec app logs
echo "Monitoring SpaceTec app logs..."
echo "Look for connection errors, Bluetooth issues, or missing permissions"
echo "================================================"

adb logcat -c  # Clear existing logs
adb logcat | grep -E "(SpaceTec|ConnectionActivity|VCIManager|AutelBluetoothService|Bluetooth|Permission|Error|Exception|Failed|Connection)" --color=auto
