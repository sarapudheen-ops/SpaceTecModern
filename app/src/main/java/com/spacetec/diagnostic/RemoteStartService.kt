package com.spacetec.diagnostic

import android.content.Context
import android.util.Log
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Remote Start Service for emergency vehicle recovery
 */
class RemoteStartService(private val context: Context) {

    companion object {
        private const val TAG = "RemoteStartService"
        private const val MAX_START_DURATION_MINUTES = 10
        private const val ENGINE_IDLE_RPM = 800
        private const val MAX_START_ATTEMPTS = 3

        @JvmStatic
        external fun sendCANCommand(command: ByteArray): Boolean

        @JvmStatic
        external fun authenticateVehicle(vin: String, securityCode: String): Boolean

        @JvmStatic
        external fun startEngine(): Boolean

        @JvmStatic
        external fun stopEngine(): Boolean

        @JvmStatic
        external fun checkEngineStatus(): Int

        @JvmStatic
        external fun checkVehicleSafety(): SafetyStatus

        @JvmStatic
        external fun enableImmobilizerBypass(duration: Int): Boolean
    }

    data class SafetyStatus(
        val parkingBrakeEngaged: Boolean,
        val transmissionInPark: Boolean,
        val hoodClosed: Boolean,
        val doorsLocked: Boolean,
        val engineTemp: Float,
        val batteryVoltage: Float
    )

    data class StartResult(
        val success: Boolean,
        val message: String,
        val engineRPM: Int = 0,
        val warnings: List<String> = emptyList()
    )

    private var autoShutoffTimer: Job? = null
    private var isEngineRunning = false
    private var startTime: Long = 0

    init {
        try {
            System.loadLibrary("spacetec_remote_start")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load remote start library", e)
        }
    }

    private suspend fun performSafetyChecks(): Pair<Boolean, List<String>> {
        return withContext(Dispatchers.IO) {
            val warnings = mutableListOf<String>()
            var isSafe = true

            try {
                val safety = checkVehicleSafety()
                if (!safety.parkingBrakeEngaged) {
                    warnings.add("⚠️ Parking brake not engaged")
                    isSafe = false
                }
                if (!safety.transmissionInPark) {
                    warnings.add("⚠️ Transmission not in Park")
                    isSafe = false
                }
                if (!safety.hoodClosed) {
                    warnings.add("⚠️ Hood is open")
                    isSafe = false
                }
                if (safety.engineTemp > 110f) {
                    warnings.add("⚠️ Engine temperature too high: ${safety.engineTemp}°C")
                    isSafe = false
                }
                if (safety.batteryVoltage < 11.5f) {
                    warnings.add("⚠️ Battery voltage low: ${safety.batteryVoltage}V")
                }
                if (!safety.doorsLocked) {
                    warnings.add("ℹ️ Doors are unlocked - will auto-lock")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Safety check failed", e)
                warnings.add("⚠️ Unable to verify vehicle safety status")
                isSafe = false
            }

            Pair(isSafe, warnings)
        }
    }

    private suspend fun authenticateAndPrepare(
        vin: String,
        technicianCode: String
    ): Boolean {
        return withContext(Dispatchers.IO) {
            try {
                if (!authenticateVehicle(vin, technicianCode)) {
                    Log.e(TAG, "Vehicle authentication failed")
                    return@withContext false
                }
                if (!enableImmobilizerBypass(15)) {
                    Log.e(TAG, "Failed to bypass immobilizer")
                    return@withContext false
                }
                sendCANCommand(byteArrayOf(0x02, 0x10, 0x01))
                true
            } catch (e: Exception) {
                Log.e(TAG, "Authentication failed", e)
                false
            }
        }
    }

    suspend fun startEngineRemotely(
        vin: String,
        technicianCode: String,
        userAcknowledgedRisks: Boolean
    ): StartResult {
        if (!userAcknowledgedRisks) {
            return StartResult(false, "User must acknowledge risks before proceeding")
        }
        if (isEngineRunning) {
            return StartResult(false, "Engine is already running")
        }

        return withContext(Dispatchers.IO) {
            try {
                val (isSafe, warnings) = performSafetyChecks()
                if (!isSafe) {
                    return@withContext StartResult(
                        false,
                        "Safety checks failed. Cannot start engine.",
                        warnings = warnings
                    )
                }

                if (!authenticateAndPrepare(vin, technicianCode)) {
                    return@withContext StartResult(
                        false,
                        "Authentication failed. Please verify VIN and technician code."
                    )
                }

                var attempts = 0
                var started = false
                while (attempts < MAX_START_ATTEMPTS && !started) {
                    attempts++
                    Log.d(TAG, "Start attempt $attempts")

                    if (startEngine()) {
                        delay(3000)
                        val rpm = checkEngineStatus()
                        if (rpm > 400) {
                            started = true
                            isEngineRunning = true
                            startTime = System.currentTimeMillis()
                            startAutoShutoffTimer()
                            return@withContext StartResult(
                                true,
                                "Engine started successfully. Auto-shutoff in $MAX_START_DURATION_MINUTES minutes.",
                                rpm,
                                warnings
                            )
                        }
                    }
                    if (!started && attempts < MAX_START_ATTEMPTS) {
                        delay(2000)
                    }
                }
                StartResult(false, "Failed to start engine after $attempts attempts", warnings = warnings)
            } catch (e: Exception) {
                Log.e(TAG, "Remote start failed", e)
                StartResult(false, "Remote start error: ${e.message}")
            }
        }
    }

    suspend fun stopEngineRemotely(): StartResult {
        return withContext(Dispatchers.IO) {
            try {
                if (!isEngineRunning) {
                    return@withContext StartResult(false, "Engine is not running")
                }
                if (stopEngine()) {
                    isEngineRunning = false
                    autoShutoffTimer?.cancel()
                    val runTime = TimeUnit.MILLISECONDS.toMinutes(
                        System.currentTimeMillis() - startTime
                    )
                    StartResult(true, "Engine stopped successfully. Total run time: $runTime minutes")
                } else {
                    StartResult(false, "Failed to stop engine")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Remote stop failed", e)
                StartResult(false, "Remote stop error: ${e.message}")
            }
        }
    }

    private fun startAutoShutoffTimer() {
        autoShutoffTimer?.cancel()
        autoShutoffTimer = GlobalScope.launch {
            delay(TimeUnit.MINUTES.toMillis(MAX_START_DURATION_MINUTES.toLong()))
            if (isEngineRunning) {
                Log.w(TAG, "Auto-shutoff timer triggered")
                stopEngineRemotely()
            }
        }
    }

    fun getEngineStatus(): Map<String, Any> {
        return if (isEngineRunning) {
            val runTime = TimeUnit.MILLISECONDS.toMinutes(System.currentTimeMillis() - startTime)
            val remainingTime = MAX_START_DURATION_MINUTES - runTime
            mapOf(
                "running" to true,
                "rpm" to checkEngineStatus(),
                "runTimeMinutes" to runTime,
                "remainingMinutes" to remainingTime
            )
        } else {
            mapOf("running" to false)
        }
    }
}
