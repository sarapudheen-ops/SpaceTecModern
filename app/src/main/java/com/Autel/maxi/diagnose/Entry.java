package com.Autel.maxi.diagnose;

/**
 * JNI Bridge that matches the native library expectations.
 * This class provides the exact method signatures that the Autel native libraries expect.
 */
public class Entry {
    
    // Load the native libraries
    static {
        // Use Kotlin-side centralized loader to avoid crashes if libs are missing
        try {
            com.spacetec.diagnostic.vci.NativeCapabilities.INSTANCE.loadAutelAndJ2534();
        } catch (Throwable t) {
            System.err.println("Failed to initialize native capabilities: " + t.getMessage());
        }
    }
    
    // --- Connection Management ---
    public static native int JniConnect(Object device, boolean isAutoConnect);
    public static native void JniDisconnect();
    public static native int JniIsJ2534Connected();
    public static native void JniSetAutoConnect(Object device);
    public static native int JniGetVCIConnectedUsed();
    
    // --- VCI Information ---
    public static native String JniGetVCIInfoFirmwareID();
    public static native String JniGetVCIInfoFirmwareVersion();
    public static native String JniGetVCIOSVersion();
    public static native String JniGetVCIInfoPassthruVersion();
    
    // --- WiFi Configuration ---
    public static native int JniGetWifiZoneCode();
    public static native void JniSetWifiZoneCode(int zoneCode);
    
    // --- Authentication ---
    public static native void JniSetVCISerial(String serial);
    public static native void JniSetVCIPassword(String password);
}
