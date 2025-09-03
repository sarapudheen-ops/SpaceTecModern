package com.spacetec.diagnostic.services;

import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothSocket;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Set;
import java.util.UUID;

/**
 * Bluetooth service for connecting to Autel OBD2 scanners
 *
 * Based on successful Linux connection analysis
 */
public class AutelBluetoothService {

    private static final String TAG = "AutelBluetoothService";

    // Device-specific constants discovered from analysis
    public static final String AUTEL_DEVICE_MAC = "00:0C:BF:46:B3:70";
    public static final String AUTEL_DEVICE_NAME_1 = "Maxi-CFJ2MCC04078";
    public static final String AUTEL_DEVICE_NAME_2 = "Autel-BM78PAD1234";

    // Bluetooth UUIDs discovered from device analysis
    public static final UUID SPP_UUID = UUID.fromString("00001101-0000-1000-8000-00805f9b34fb");

    private BluetoothAdapter bluetoothAdapter;
    private BluetoothSocket bluetoothSocket;
    private BluetoothDevice autelDevice;
    private InputStream inputStream;
    private OutputStream outputStream;
    private boolean isConnected = false;
    private Context context;
    private ConnectionListener connectionListener;

    public interface ConnectionListener {
        void onConnected(BluetoothDevice device);
        void onDisconnected();
        void onError(String error);
        void onDataReceived(byte[] data);
        void onDeviceFound(BluetoothDevice device);
    }

    public AutelBluetoothService(Context context) {
        this.context = context;
        this.bluetoothAdapter = BluetoothAdapter.getDefaultAdapter();

        // Register for broadcasts when a device is discovered
        IntentFilter filter = new IntentFilter();
        filter.addAction(BluetoothDevice.ACTION_FOUND);
        filter.addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED);
        filter.addAction(BluetoothDevice.ACTION_BOND_STATE_CHANGED);
        context.registerReceiver(bluetoothReceiver, filter);
    }

    public void setConnectionListener(ConnectionListener listener) {
        this.connectionListener = listener;
    }

    /**
     * Start scanning for Autel devices using the discovered methods
     */
    public boolean startDiscovery() {
        if (bluetoothAdapter == null) {
            Log.e(TAG, "Bluetooth not available");
            return false;
        }

        if (!bluetoothAdapter.isEnabled()) {
            Log.e(TAG, "Bluetooth not enabled, requesting permission");
            Intent enableBtIntent = new Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE);
            enableBtIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(enableBtIntent);
            return false; // The activity to enable bluetooth is started, the app should wait for the result.
        }

        // First check if device is already paired
        BluetoothDevice pairedDevice = findPairedAutelDevice();
        if (pairedDevice != null) {
            Log.i(TAG, "Found paired Autel device: " + pairedDevice.getName());
            autelDevice = pairedDevice;
            if (connectionListener != null) {
                connectionListener.onDeviceFound(pairedDevice);
            }
            return true;
        }

        // Make device discoverable (important for Autel devices)
        if (bluetoothAdapter.getScanMode() != BluetoothAdapter.SCAN_MODE_CONNECTABLE_DISCOVERABLE) {
            Intent discoverableIntent = new Intent(BluetoothAdapter.ACTION_REQUEST_DISCOVERABLE);
            discoverableIntent.putExtra(BluetoothAdapter.EXTRA_DISCOVERABLE_DURATION, 30);
            context.startActivity(discoverableIntent);
        }

        // Start discovery
        if (bluetoothAdapter.isDiscovering()) {
            bluetoothAdapter.cancelDiscovery();
        }

        boolean started = bluetoothAdapter.startDiscovery();
        Log.i(TAG, "Discovery started: " + started);
        return started;
    }

    /**
     * Check for already paired Autel devices
     */
    private BluetoothDevice findPairedAutelDevice() {
        Set<BluetoothDevice> pairedDevices = bluetoothAdapter.getBondedDevices();

        for (BluetoothDevice device : pairedDevices) {
            String deviceName = device.getName();
            String deviceAddress = device.getAddress();
            Log.i(TAG, "Found paired device: " + deviceName + " (" + deviceAddress + ")");
            
            // Check if this is an Autel/Maxisys device
            if (isAutelDevice(device)) {
                Log.i(TAG, "Found paired Autel/Maxisys device: " + deviceName);
                return device;
            }
        }

        return null;
    }

    /**
     * Connect to discovered Autel device
     */
    public boolean connectToDevice(BluetoothDevice device) {
        if (device == null) {
            Log.e(TAG, "Device is null");
            return false;
        }

        // Cancel discovery to improve connection performance
        if (bluetoothAdapter.isDiscovering()) {
            bluetoothAdapter.cancelDiscovery();
        }

        try {
            // Create socket using SPP UUID (discovered from analysis)
            bluetoothSocket = device.createRfcommSocketToServiceRecord(SPP_UUID);

            // Connect to the device
            bluetoothSocket.connect();

            // Get input and output streams
            inputStream = bluetoothSocket.getInputStream();
            outputStream = bluetoothSocket.getOutputStream();

            isConnected = true;
            autelDevice = device;

            Log.i(TAG, "Successfully connected to: " + device.getName());

            // Initialize device before starting data listening
            if (!initializeDevice()) {
                Log.e(TAG, "Failed to initialize device");
                disconnect();
                return false;
            }

            if (connectionListener != null) {
                connectionListener.onConnected(device);
            }

            // Start listening for data
            startDataListening();

            return true;

        } catch (IOException e) {
            Log.e(TAG, "Connection failed: " + e.getMessage());

            // Try alternative connection method (reflection method)
            try {
                bluetoothSocket = (BluetoothSocket) device.getClass()
                    .getMethod("createRfcommSocket", new Class[]{int.class})
                    .invoke(device, 1);
                bluetoothSocket.connect();

                inputStream = bluetoothSocket.getInputStream();
                outputStream = bluetoothSocket.getOutputStream();
                isConnected = true;
                autelDevice = device;

                Log.i(TAG, "Connected using alternative method");
                
                // Initialize device before starting data listening
                if (!initializeDevice()) {
                    Log.e(TAG, "Failed to initialize device (alternative method)");
                    disconnect();
                    return false;
                }
                
                if (connectionListener != null) {
                    connectionListener.onConnected(device);
                }
                startDataListening();
                return true;

            } catch (Exception e2) {
                Log.e(TAG, "Alternative connection also failed: " + e2.getMessage());
                if (connectionListener != null) {
                    connectionListener.onError("Connection failed: " + e2.getMessage());
                }
                return false;
            }
        }
    }

    /**
     * Quick connect method - tries known device first
     */
    public boolean quickConnect() {
        // Fallback to discovery
        return startDiscovery();
    }

    /**
     * Start listening for incoming data
     */
    private void startDataListening() {
        Thread dataThread = new Thread(new Runnable() {
            @Override
            public void run() {
                byte[] buffer = new byte[1024];
                int bytes;

                while (isConnected && bluetoothSocket != null) {
                    try {
                        bytes = inputStream.read(buffer);
                        if (bytes > 0) {
                            byte[] data = new byte[bytes];
                            System.arraycopy(buffer, 0, data, 0, bytes);

                            if (connectionListener != null) {
                                new Handler(Looper.getMainLooper()).post(() ->
                                    connectionListener.onDataReceived(data));
                            }
                        }
                    } catch (IOException e) {
                        Log.e(TAG, "Data reading failed: " + e.getMessage());
                        break;
                    }
                }
            }
        });
        dataThread.start();
    }

    /**
     * Send data to the Autel device
     */
    public boolean sendData(byte[] data) {
        if (!isConnected || outputStream == null) {
            Log.e(TAG, "Not connected, cannot send data");
            return false;
        }

        try {
            outputStream.write(data);
            outputStream.flush();
            return true;
        } catch (IOException e) {
            Log.e(TAG, "Failed to send data: " + e.getMessage());
            return false;
        }
    }

    /**
     * Send OBD2 command (helper method)
     */
    public boolean sendOBDCommand(String command) {
        if (!isConnected) {
            return false;
        }

        String cmdWithCR = command + "\r";
        return sendData(cmdWithCR.getBytes());
    }

    /**
     * Initialize the Autel device with standard OBD2 commands
     */
    private boolean initializeDevice() {
        Log.i(TAG, "Initializing Autel device with ELM327 commands...");
        
        try {
            // Standard ELM327 initialization sequence
            String[] initCommands = {
                "ATZ",     // Reset device
                "ATE0",    // Echo off
                "ATL0",    // Linefeeds off
                "ATH1",    // Headers on
                "ATSP0",   // Set protocol to auto
                "0100"     // Get supported PIDs
            };
            
            for (String cmd : initCommands) {
                Log.d(TAG, "Sending command: " + cmd);
                
                if (!sendOBDCommand(cmd)) {
                    Log.e(TAG, "Failed to send init command: " + cmd);
                    return false;
                }
                
                // Wait for and read response
                String response = readResponse();
                if (response == null || response.contains("ERROR")) {
                    Log.e(TAG, "Error response for " + cmd + ": " + (response != null ? response : "No response"));
                    // Don't fail here, some devices might not support all commands
                } else {
                    Log.i(TAG, "Response for " + cmd + ": " + response);
                }
                
                Thread.sleep(100); // Small delay between commands
            }
            
            Log.i(TAG, "ELM327 initialization complete.");
            return true;

        } catch (InterruptedException e) {
            Log.e(TAG, "Initialization interrupted");
            return false;
        }
    }

    private String readResponse() {
        try {
            byte[] buffer = new byte[1024];
            int bytesRead = inputStream.read(buffer);
            if (bytesRead > 0) {
                return new String(buffer, 0, bytesRead).trim();
            }
        } catch (IOException e) {
            Log.e(TAG, "Failed to read response: " + e.getMessage());
        }
        return null;
    }

    /**
     * Disconnect from device
     */
    public void disconnect() {
        isConnected = false;

        try {
            if (inputStream != null) {
                inputStream.close();
            }
            if (outputStream != null) {
                outputStream.close();
            }
            if (bluetoothSocket != null) {
                bluetoothSocket.close();
            }
        } catch (IOException e) {
            Log.e(TAG, "Error during disconnect: " + e.getMessage());
        }

        if (connectionListener != null) {
            connectionListener.onDisconnected();
        }

        Log.i(TAG, "Disconnected from Autel device");
    }

    /**
     * Get device information
     */
    public DeviceInfo getDeviceInfo() {
        if (autelDevice == null) {
            return null;
        }

        return new DeviceInfo(
            autelDevice.getName(),
            autelDevice.getAddress(),
            isConnected,
            "Autel OBD2 Scanner"
        );
    }

    /**
     * Device info class
     */
    public static class DeviceInfo {
        public final String name;
        public final String macAddress;
        public final boolean isConnected;
        public final String deviceType;

        public DeviceInfo(String name, String macAddress, boolean isConnected, String deviceType) {
            this.name = name;
            this.macAddress = macAddress;
            this.isConnected = isConnected;
            this.deviceType = deviceType;
        }
    }

    /**
     * Broadcast receiver for Bluetooth events
     */
    private final BroadcastReceiver bluetoothReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();

            if (BluetoothDevice.ACTION_FOUND.equals(action)) {
                BluetoothDevice device = intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE);
                if (device != null) {
                    String deviceName = device.getName();
                    String deviceAddress = device.getAddress();

                    Log.d(TAG, "Found device: " + deviceName + " (" + deviceAddress + ")");

                    // Check if this is an Autel device
                    if (isAutelDevice(device)) {
                        Log.i(TAG, "Found Autel device: " + deviceName);
                        autelDevice = device;

                        if (connectionListener != null) {
                            connectionListener.onDeviceFound(device);
                        }

                        // Don't auto-connect here - let the UI handle it
                        // connectToDevice(device);
                    }
                }
            } else if (BluetoothAdapter.ACTION_DISCOVERY_FINISHED.equals(action)) {
                Log.i(TAG, "Discovery finished");
            }
        }
    };

    /**
     * Check if device is an Autel device based on discovered patterns
     */
    private boolean isAutelDevice(BluetoothDevice device) {
        if (device == null || device.getName() == null) {
            return false;
        }
        
        String deviceName = device.getName().toLowerCase();
        
        // Check for Autel/Maxisys device patterns
        return deviceName.contains("autel") ||
               deviceName.contains("vci") ||
               deviceName.contains("maxisys") ||
               deviceName.contains("maxi") ||
               deviceName.contains("cfj") ||
               deviceName.contains("ms") ||
               deviceName.startsWith("maxicfjelac") ||
               deviceName.contains("ms906") ||
               deviceName.contains("ms908") ||
               deviceName.contains("ms919") ||
               deviceName.contains("ms906bt") ||
               deviceName.contains("ms908p") ||
               deviceName.contains("mk808") ||
               deviceName.contains("mk906") ||
               deviceName.contains("mk908p") ||
               deviceName.matches(".*maxic.*") ||
               deviceName.matches(".*cfj.*");
    }

    /**
     * Clean up resources
     */
    public void cleanup() {
        try {
            context.unregisterReceiver(bluetoothReceiver);
        } catch (IllegalArgumentException e) {
            // Receiver was not registered
        }
        disconnect();
    }

    public boolean isConnected() {
        return isConnected;
    }

    public BluetoothDevice getConnectedDevice() {
        return autelDevice;
    }
}

