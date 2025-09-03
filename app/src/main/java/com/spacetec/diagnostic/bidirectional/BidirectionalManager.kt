package com.spacetec.diagnostic.bidirectional

import android.content.Context
import android.util.Log
import com.spacetec.diagnostic.vci.UniversalVCIManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Bidirectional Functions Manager
 * Handles actuator tests, adaptations, coding, and special functions
 */
class BidirectionalManager(
    private val context: Context,
    private val vciManager: UniversalVCIManager
) {

    companion object {
        private const val TAG = "BidirectionalManager"
    }

    data class BidirectionalFunction(
        val id: String,
        val name: String,
        val description: String,
        val category: FunctionCategory,
        val ecuAddress: String,
        val command: String,
        val parameters: List<FunctionParameter>,
        val safetyLevel: SafetyLevel,
        val warningMessage: String
    )

    data class FunctionParameter(
        val name: String,
        val type: ParameterType,
        val minValue: Double?,
        val maxValue: Double?,
        val unit: String,
        val defaultValue: String,
        val description: String
    )

    enum class FunctionCategory {
        ACTUATOR_TEST,
        ADAPTATION,
        CODING,
        CALIBRATION,
        RESET,
        PROGRAMMING,
        SPECIAL_FUNCTION
    }

    enum class ParameterType {
        INTEGER,
        FLOAT,
        BOOLEAN,
        STRING,
        SELECTION,
        HEX
    }

    enum class SafetyLevel {
        SAFE,
        CAUTION,
        WARNING,
        CRITICAL
    }

    data class ExecutionResult(
        val success: Boolean,
        val message: String,
        val data: Map<String, Any> = emptyMap(),
        val warnings: List<String> = emptyList()
    )

    private val availableFunctions = mutableMapOf<String, List<BidirectionalFunction>>()

    /**
     * Initialize bidirectional functions for vehicle
     */
    suspend fun initializeForVehicle(make: String, model: String, year: Int): Boolean {
        return withContext(Dispatchers.IO) {
            try {
                loadBidirectionalFunctions(make, model, year)
                Log.i(TAG, "Bidirectional functions loaded for $make $model $year")
                true
            } catch (e: Exception) {
                Log.e(TAG, "Failed to load bidirectional functions: ${e.message}")
                false
            }
        }
    }

    /**
     * Load bidirectional functions from vehicle database
     */
    private fun loadBidirectionalFunctions(make: String, model: String, year: Int) {
        // Load from MaxiSys vehicle database
        loadActuatorTests(make, model, year)
        loadAdaptationFunctions(make, model, year)
        loadCodingFunctions(make, model, year)
        loadSpecialFunctions(make, model, year)
    }

    /**
     * Load actuator test functions
     */
    private fun loadActuatorTests(make: String, model: String, year: Int) {
        val functions = mutableListOf<BidirectionalFunction>()

        // Common actuator tests
        functions.addAll(
            listOf(
                BidirectionalFunction(
                    id = "fuel_pump_test",
                    name = "Fuel Pump Test",
                    description = "Test fuel pump operation",
                    category = FunctionCategory.ACTUATOR_TEST,
                    ecuAddress = "10",
                    command = "2F1001",
                    parameters = listOf(
                        FunctionParameter("duration", ParameterType.INTEGER, 1.0, 30.0, "seconds", "5", "Test duration")
                    ),
                    safetyLevel = SafetyLevel.CAUTION,
                    warningMessage = "Engine must be OFF. Ensure proper ventilation."
                ),
                BidirectionalFunction(
                    id = "injector_test",
                    name = "Injector Test",
                    description = "Test fuel injector operation",
                    category = FunctionCategory.ACTUATOR_TEST,
                    ecuAddress = "10",
                    command = "2F1002",
                    parameters = listOf(
                        FunctionParameter("cylinder", ParameterType.SELECTION, 1.0, 8.0, "", "1", "Cylinder number"),
                        FunctionParameter("pulses", ParameterType.INTEGER, 1.0, 100.0, "pulses", "10", "Number of pulses")
                    ),
                    safetyLevel = SafetyLevel.WARNING,
                    warningMessage = "Engine must be OFF. Remove spark plugs to prevent starting."
                ),
                BidirectionalFunction(
                    id = "throttle_test",
                    name = "Throttle Body Test",
                    description = "Test electronic throttle body",
                    category = FunctionCategory.ACTUATOR_TEST,
                    ecuAddress = "10",
                    command = "2F1003",
                    parameters = listOf(
                        FunctionParameter("position", ParameterType.INTEGER, 0.0, 100.0, "%", "50", "Throttle position")
                    ),
                    safetyLevel = SafetyLevel.SAFE,
                    warningMessage = "Engine should be at idle temperature."
                )
            )
        )

        availableFunctions["actuator_tests"] = functions
    }

    /**
     * Load adaptation functions
     */
    private fun loadAdaptationFunctions(make: String, model: String, year: Int) {
        val functions = mutableListOf<BidirectionalFunction>()

        functions.addAll(
            listOf(
                BidirectionalFunction(
                    id = "throttle_adaptation",
                    name = "Throttle Body Adaptation",
                    description = "Adapt throttle body to ECU",
                    category = FunctionCategory.ADAPTATION,
                    ecuAddress = "10",
                    command = "2F2001",
                    parameters = emptyList(),
                    safetyLevel = SafetyLevel.CAUTION,
                    warningMessage = "Engine must be at operating temperature. Do not touch accelerator."
                ),
                BidirectionalFunction(
                    id = "idle_adaptation",
                    name = "Idle Speed Adaptation",
                    description = "Adapt idle speed control",
                    category = FunctionCategory.ADAPTATION,
                    ecuAddress = "10",
                    command = "2F2002",
                    parameters = emptyList(),
                    safetyLevel = SafetyLevel.CAUTION,
                    warningMessage = "Engine must be warm. All electrical loads OFF."
                )
            )
        )

        availableFunctions["adaptations"] = functions
    }

    /**
     * Load coding functions
     */
    private fun loadCodingFunctions(make: String, model: String, year: Int) {
        val functions = mutableListOf<BidirectionalFunction>()

        functions.addAll(
            listOf(
                BidirectionalFunction(
                    id = "ecu_coding",
                    name = "ECU Coding",
                    description = "Code ECU parameters",
                    category = FunctionCategory.CODING,
                    ecuAddress = "10",
                    command = "2E",
                    parameters = listOf(
                        FunctionParameter("coding_string", ParameterType.STRING, null, null, "", "", "Coding data")
                    ),
                    safetyLevel = SafetyLevel.CRITICAL,
                    warningMessage = "CRITICAL: Wrong coding can damage ECU. Backup original coding first."
                )
            )
        )

        availableFunctions["coding"] = functions
    }

    /**
     * Load special functions
     */
    private fun loadSpecialFunctions(make: String, model: String, year: Int) {
        val functions = mutableListOf<BidirectionalFunction>()

        functions.addAll(
            listOf(
                BidirectionalFunction(
                    id = "dpf_regeneration",
                    name = "DPF Regeneration",
                    description = "Force diesel particulate filter regeneration",
                    category = FunctionCategory.SPECIAL_FUNCTION,
                    ecuAddress = "10",
                    command = "2F3001",
                    parameters = emptyList(),
                    safetyLevel = SafetyLevel.WARNING,
                    warningMessage = "Vehicle must be driven during process. Exhaust will be very hot."
                ),
                BidirectionalFunction(
                    id = "oil_service_reset",
                    name = "Oil Service Reset",
                    description = "Reset oil service interval",
                    category = FunctionCategory.RESET,
                    ecuAddress = "17",
                    command = "2F3002",
                    parameters = emptyList(),
                    safetyLevel = SafetyLevel.SAFE,
                    warningMessage = "Only reset after oil change has been performed."
                )
            )
        )

        availableFunctions["special_functions"] = functions
    }

    /**
     * Get available functions by category
     */
    fun getFunctionsByCategory(category: FunctionCategory): List<BidirectionalFunction> {
        return availableFunctions.values.flatten().filter { it.category == category }
    }

    /**
     * Get all available functions
     */
    fun getAllFunctions(): List<BidirectionalFunction> {
        return availableFunctions.values.flatten()
    }

    /**
     * Execute bidirectional function
     */
    suspend fun executeFunction(
        function: BidirectionalFunction,
        parameters: Map<String, String>
    ): ExecutionResult {
        return withContext(Dispatchers.IO) {
            try {
                // Validate parameters
                val validationResult = validateParameters(function, parameters)
                if (!validationResult.success) {
                    return@withContext validationResult
                }

                // Build command with parameters
                val command = buildCommand(function, parameters)

                // Execute via VCI
                val response = vciManager.sendOBDCommand(command)

                if (response != null) {
                    parseExecutionResponse(function, response)
                } else {
                    ExecutionResult(false, "No response from ECU")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Function execution failed: ${e.message}")
                ExecutionResult(false, "Execution failed: ${e.message}")
            }
        }
    }

    /**
     * Validate function parameters
     */
    private fun validateParameters(
        function: BidirectionalFunction,
        parameters: Map<String, String>
    ): ExecutionResult {
        val errors = mutableListOf<String>()

        function.parameters.forEach { param ->
            val value = parameters[param.name]

            if (value.isNullOrEmpty()) {
                errors.add("Parameter '${param.name}' is required")
                return@forEach
            }

            when (param.type) {
                ParameterType.INTEGER -> {
                    val intValue = value.toIntOrNull()
                    if (intValue == null) {
                        errors.add("Parameter '${param.name}' must be an integer")
                    } else {
                        param.minValue?.let { min ->
                            if (intValue < min) errors.add("Parameter '${param.name}' must be >= $min")
                        }
                        param.maxValue?.let { max ->
                            if (intValue > max) errors.add("Parameter '${param.name}' must be <= $max")
                        }
                    }
                }
                ParameterType.FLOAT -> {
                    val floatValue = value.toDoubleOrNull()
                    if (floatValue == null) {
                        errors.add("Parameter '${param.name}' must be a number")
                    }
                }
                ParameterType.HEX -> {
                    if (!value.matches(Regex("[0-9A-Fa-f]+"))) {
                        errors.add("Parameter '${param.name}' must be hexadecimal")
                    }
                }
                else -> { /* Other validations */ }
            }
        }

        return if (errors.isEmpty()) {
            ExecutionResult(true, "Parameters valid")
        } else {
            ExecutionResult(false, "Parameter validation failed", warnings = errors)
        }
    }

    /**
     * Build command with parameters
     */
    private fun buildCommand(
        function: BidirectionalFunction,
        parameters: Map<String, String>
    ): String {
        var command = function.command

        // Replace parameter placeholders
        function.parameters.forEach { param ->
            val value = parameters[param.name] ?: param.defaultValue
            command = command.replace("{${param.name}}", value)
        }

        return command
    }

    /**
     * Parse execution response
     */
    private fun parseExecutionResponse(
        function: BidirectionalFunction,
        response: String
    ): ExecutionResult {
        return when {
            response.contains("62") -> ExecutionResult(true, "Function executed successfully", mapOf("response" to response))
            response.contains("7F") -> {
                val errorCode = response.substring(response.length - 2)
                ExecutionResult(false, "ECU rejected command. Error code: $errorCode")
            }
            else -> ExecutionResult(false, "Unexpected response: $response")
        }
    }

    /**
     * Get function by ID
     */
    fun getFunctionById(id: String): BidirectionalFunction? {
        return availableFunctions.values.flatten().find { it.id == id }
    }
}
