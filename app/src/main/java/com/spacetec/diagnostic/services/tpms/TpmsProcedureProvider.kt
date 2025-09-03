package com.spacetec.diagnostic.services.tpms

import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Provides TPMS relearn procedures, sensor activation sequences, and instruction generation
 * for specific vehicle makes/models. Supports fallback to generic procedures when specific ones aren't available.
 */
@Singleton
class TpmsProcedureProvider @Inject constructor() {

    data class TpmsProcedure(
        val make: String,
        val model: String? = null,
        val yearRange: IntRange? = null,
        val relearnType: RelearnType,
        val activationMethod: ActivationMethod,
        val steps: List<ProcedureStep>,
        val obdCommands: List<String>? = null,
        val toolRequired: Boolean = true,
        val estimatedTime: Int = 15 // minutes
    )

    data class ProcedureStep(
        val stepNumber: Int,
        val instruction: String,
        val duration: Int? = null, // seconds
        val critical: Boolean = false,
        val tips: String? = null
    )

    enum class RelearnType {
        STATIONARY,
        DRIVING,
        OBD_INITIATED,
        AUTOMATIC,
        MANUAL_TRIGGER
    }

    enum class ActivationMethod {
        TOOL_ACTIVATION,
        DEFLATION_METHOD,
        MAGNET_METHOD,
        OBD_COMMAND,
        AUTO_LEARN
    }

    /**
     * Comprehensive procedure database for major manufacturers
     */
    private val procedureDatabase = listOf(
        // GM Vehicles
        TpmsProcedure(
            make = "GM",
            model = "Chevrolet",
            yearRange = 2007..2023,
            relearnType = RelearnType.STATIONARY,
            activationMethod = ActivationMethod.TOOL_ACTIVATION,
            steps = listOf(
                ProcedureStep(1, "Turn ignition to ON position (engine OFF)", critical = true),
                ProcedureStep(2, "Apply parking brake"),
                ProcedureStep(3, "Turn headlight switch from OFF to parking lamps 4 times within 3 seconds"),
                ProcedureStep(4, "Horn will sound twice indicating Learn Mode is enabled", critical = true),
                ProcedureStep(5, "Starting with LF tire, use TPMS tool to activate sensor"),
                ProcedureStep(6, "Horn will chirp once sensor is learned"),
                ProcedureStep(7, "Repeat for RF, RR, LR in that order"),
                ProcedureStep(8, "Turn ignition OFF after all sensors learned", critical = true),
                ProcedureStep(9, "Horn will sound twice to confirm procedure complete")
            ),
            obdCommands = listOf("20 01 00", "22 C0 40"),
            estimatedTime = 10
        ),

        // Ford Vehicles
        TpmsProcedure(
            make = "Ford",
            model = "F-150",
            yearRange = 2007..2023,
            relearnType = RelearnType.STATIONARY,
            activationMethod = ActivationMethod.TOOL_ACTIVATION,
            steps = listOf(
                ProcedureStep(1, "Turn ignition switch to OFF position", critical = true),
                ProcedureStep(2, "Press and release brake pedal"),
                ProcedureStep(3, "Turn ignition from OFF to RUN 3 times, ending in RUN"),
                ProcedureStep(4, "Press and release brake pedal"),
                ProcedureStep(5, "Turn ignition to OFF"),
                ProcedureStep(6, "Turn ignition from OFF to RUN 3 times, ending in RUN"),
                ProcedureStep(7, "Horn will sound once and TPMS telltale will blink", critical = true),
                ProcedureStep(8, "Starting with LF, activate each sensor within 2 minutes"),
                ProcedureStep(9, "Horn chirps after each successful activation"),
                ProcedureStep(10, "After LR sensor, horn sounds twice to indicate success", critical = true)
            ),
            obdCommands = listOf("10 03", "22 F0 90")
        ),

        // Toyota Vehicles
        TpmsProcedure(
            make = "Toyota",
            model = "Camry",
            yearRange = 2007..2023,
            relearnType = RelearnType.MANUAL_TRIGGER,
            activationMethod = ActivationMethod.AUTO_LEARN,
            steps = listOf(
                ProcedureStep(1, "Set tires to recommended cold pressure", critical = true),
                ProcedureStep(2, "Turn ignition to ON position"),
                ProcedureStep(3, "Press and hold TPMS reset button (usually under steering column)", duration = 3),
                ProcedureStep(4, "TPMS light will blink 3 times", critical = true),
                ProcedureStep(5, "Drive vehicle for 10-30 minutes at 25+ mph", duration = 1800),
                ProcedureStep(6, "System will auto-learn sensor IDs during drive"),
                ProcedureStep(7, "TPMS light should turn off when complete", critical = true)
            ),
            obdCommands = listOf("30 01 0A", "21 40"),
            toolRequired = false,
            estimatedTime = 35
        ),

        // Honda Vehicles
        TpmsProcedure(
            make = "Honda",
            model = "Accord",
            yearRange = 2008..2023,
            relearnType = RelearnType.OBD_INITIATED,
            activationMethod = ActivationMethod.OBD_COMMAND,
            steps = listOf(
                ProcedureStep(1, "Connect OBD tool and turn ignition ON", critical = true),
                ProcedureStep(2, "Select TPMS calibration from menu"),
                ProcedureStep(3, "Follow on-screen prompts"),
                ProcedureStep(4, "System will enter learn mode automatically"),
                ProcedureStep(5, "Drive vehicle for calibration (if required)", duration = 1200),
                ProcedureStep(6, "Confirm calibration complete on instrument panel", critical = true)
            ),
            obdCommands = listOf("AA 01 06 00", "21 A0")
        ),

        // Nissan Vehicles
        TpmsProcedure(
            make = "Nissan",
            yearRange = 2007..2023,
            relearnType = RelearnType.DRIVING,
            activationMethod = ActivationMethod.AUTO_LEARN,
            steps = listOf(
                ProcedureStep(1, "Inflate all tires to recommended pressure", critical = true),
                ProcedureStep(2, "Turn ignition ON (engine can be running)"),
                ProcedureStep(3, "Drive vehicle at 16+ mph for several minutes", duration = 600),
                ProcedureStep(4, "TPMS warning light will turn off when complete", critical = true),
                ProcedureStep(5, "If light remains on, repeat procedure", tips = "May take up to 20 minutes of driving")
            ),
            toolRequired = false,
            estimatedTime = 20
        ),

        // Chrysler/Dodge/Jeep/RAM
        TpmsProcedure(
            make = "Chrysler",
            yearRange = 2008..2023,
            relearnType = RelearnType.OBD_INITIATED,
            activationMethod = ActivationMethod.TOOL_ACTIVATION,
            steps = listOf(
                ProcedureStep(1, "Connect scan tool to OBD port", critical = true),
                ProcedureStep(2, "Turn ignition to RUN position"),
                ProcedureStep(3, "Select TPMS Learn Mode on scan tool"),
                ProcedureStep(4, "Starting with LF, activate each sensor"),
                ProcedureStep(5, "Scan tool will confirm each sensor learned"),
                ProcedureStep(6, "Exit learn mode when complete", critical = true)
            )
        ),

        // Volkswagen/Audi
        TpmsProcedure(
            make = "Volkswagen",
            yearRange = 2008..2023,
            relearnType = RelearnType.OBD_INITIATED,
            activationMethod = ActivationMethod.OBD_COMMAND,
            steps = listOf(
                ProcedureStep(1, "Use VCDS or compatible scan tool", critical = true),
                ProcedureStep(2, "Access module 65 - Tire Pressure Monitoring"),
                ProcedureStep(3, "Select Basic Settings"),
                ProcedureStep(4, "Choose 'Learn Tire Pressure Sensors'"),
                ProcedureStep(5, "Follow on-screen instructions"),
                ProcedureStep(6, "Save coding when complete", critical = true)
            )
        ),

        // BMW
        TpmsProcedure(
            make = "BMW",
            yearRange = 2007..2023,
            relearnType = RelearnType.MANUAL_TRIGGER,
            activationMethod = ActivationMethod.AUTO_LEARN,
            steps = listOf(
                ProcedureStep(1, "Set all tires to correct pressure", critical = true),
                ProcedureStep(2, "Start engine"),
                ProcedureStep(3, "Navigate to Vehicle Settings in iDrive"),
                ProcedureStep(4, "Select 'Tire Pressure Monitor'"),
                ProcedureStep(5, "Select 'Reset' or 'Perform Reset'", critical = true),
                ProcedureStep(6, "Confirm reset"),
                ProcedureStep(7, "Drive vehicle for automatic calibration", duration = 600)
            ),
            toolRequired = false
        ),

        // Mercedes-Benz
        TpmsProcedure(
            make = "Mercedes-Benz",
            yearRange = 2008..2023,
            relearnType = RelearnType.MANUAL_TRIGGER,
            activationMethod = ActivationMethod.AUTO_LEARN,
            steps = listOf(
                ProcedureStep(1, "Inflate tires to placard pressure", critical = true),
                ProcedureStep(2, "Turn ignition ON"),
                ProcedureStep(3, "Use steering wheel buttons to navigate to Service menu"),
                ProcedureStep(4, "Select 'Tire Pressure'"),
                ProcedureStep(5, "Select 'Restart' or 'Use Current Pressures'", critical = true),
                ProcedureStep(6, "Confirm selection"),
                ProcedureStep(7, "Drive vehicle for system to relearn", duration = 1200)
            ),
            toolRequired = false,
            estimatedTime = 25
        ),

        // Hyundai/Kia
        TpmsProcedure(
            make = "Hyundai",
            yearRange = 2008..2023,
            relearnType = RelearnType.DRIVING,
            activationMethod = ActivationMethod.AUTO_LEARN,
            steps = listOf(
                ProcedureStep(1, "Adjust all tires to recommended pressure", critical = true),
                ProcedureStep(2, "Drive vehicle for 20 minutes at 50+ mph", duration = 1200, critical = true),
                ProcedureStep(3, "TPMS light should turn off automatically"),
                ProcedureStep(
                    4,
                    "If light remains, check for faulty sensors",
                    tips = "Some models have TPMS reset button under steering column"
                )
            ),
            toolRequired = false,
            estimatedTime = 25
        )
    )

    /**
     * Generic fallback procedure
     */
    private val genericProcedure = TpmsProcedure(
        make = "Generic",
        relearnType = RelearnType.STATIONARY,
        activationMethod = ActivationMethod.TOOL_ACTIVATION,
        steps = listOf(
            ProcedureStep(1, "Set all tires to recommended pressure", critical = true),
            ProcedureStep(2, "Turn ignition to ON position"),
            ProcedureStep(
                3,
                "Activate TPMS learn mode (check owner's manual)",
                tips = "Consult vehicle owner's manual for specific instructions"
            ),
            ProcedureStep(4, "Use TPMS tool to activate each sensor starting with LF"),
            ProcedureStep(5, "Proceed clockwise: LF -> RF -> RR -> LR"),
            ProcedureStep(6, "Listen/watch for confirmation after each sensor"),
            ProcedureStep(7, "Exit learn mode when complete", critical = true),
            ProcedureStep(8, "Verify TPMS light turns off")
        )
    )

    /**
     * Get procedure for specific vehicle
     */
    fun getProcedure(make: String, model: String? = null, year: Int? = null): TpmsProcedure {
        // First try exact match
        var procedure = procedureDatabase.find { proc ->
            proc.make.equals(make, ignoreCase = true) &&
                (model == null || proc.model?.equals(model, ignoreCase = true) == true) &&
                (year == null || proc.yearRange?.contains(year) == true)
        }

        // If no exact match, try make only
        if (procedure == null) {
            procedure = procedureDatabase.find { proc ->
                proc.make.equals(make, ignoreCase = true) &&
                    proc.model == null
            }
        }

        // Return found procedure or generic
        return procedure ?: genericProcedure
    }

    /**
     * Get activation sequence for a specific make
     */
    fun getActivationSequence(make: String): List<String> {
        val procedure = getProcedure(make)
        return when (procedure.activationMethod) {
            ActivationMethod.TOOL_ACTIVATION -> listOf(
                "Position TPMS activation tool near valve stem",
                "Press activate button on tool",
                "Wait for horn chirp or confirmation",
                "Move to next wheel in specified order"
            )
            ActivationMethod.DEFLATION_METHOD -> listOf(
                "Deflate tire by 8-10 PSI",
                "Wait for horn chirp",
                "Re-inflate to proper pressure",
                "Move to next wheel"
            )
            ActivationMethod.MAGNET_METHOD -> listOf(
                "Place strong magnet near valve stem",
                "Hold for 5-10 seconds",
                "Listen for confirmation",
                "Proceed to next wheel"
            )
            ActivationMethod.OBD_COMMAND -> listOf(
                "Connect OBD scan tool",
                "Navigate to TPMS functions",
                "Select sensor activation",
                "Follow tool prompts"
            )
            ActivationMethod.AUTO_LEARN -> listOf(
                "No manual activation required",
                "System learns automatically while driving",
                "Ensure proper tire pressure before driving"
            )
        }
    }

    /**
     * Generate comprehensive procedure instructions
     */
    suspend fun generateProcedureInstructions(
        make: String,
        model: String? = null,
        year: Int? = null,
        includeObd: Boolean = true
    ): String = withContext(Dispatchers.Default) {
        val procedure = getProcedure(make, model, year)
        val builder = StringBuilder()

        // Header
        builder.appendLine("=== TPMS PROCEDURE ===")
        builder.appendLine("Vehicle: $make ${model ?: ""} ${year ?: ""}")
        builder.appendLine("Type: ${procedure.relearnType}")
        builder.appendLine("Method: ${procedure.activationMethod}")
        builder.appendLine("Estimated Time: ${procedure.estimatedTime} minutes")
        builder.appendLine("Tool Required: ${if (procedure.toolRequired) "Yes" else "No"}")
        builder.appendLine()

        // Steps
        builder.appendLine("PROCEDURE STEPS:")
        procedure.steps.forEach { step ->
            builder.append("${step.stepNumber}. ${step.instruction}")
            if (step.critical) builder.append(" [CRITICAL]")
            if (step.duration != null) builder.append(" (${step.duration}s)")
            builder.appendLine()
            if (step.tips != null) {
                builder.appendLine("   TIP: ${step.tips}")
            }
        }
        builder.appendLine()

        // OBD Commands
        if (includeObd && !procedure.obdCommands.isNullOrEmpty()) {
            builder.appendLine("OBD COMMANDS:")
            procedure.obdCommands.forEach { cmd ->
                builder.appendLine("- $cmd")
            }
            builder.appendLine()
        }

        // Activation sequence
        builder.appendLine("ACTIVATION SEQUENCE:")
        getActivationSequence(make).forEachIndexed { index, instruction ->
            builder.appendLine("${index + 1}. $instruction")
        }

        return@withContext builder.toString()
    }

    /**
     * Get quick reference for common makes
     */
    fun getQuickReference(): Map<String, String> {
        return mapOf(
            "GM/Chevrolet" to "Headlight switch method - 4 times OFF to parking",
            "Ford" to "Ignition cycle method - 3 times OFF to RUN",
            "Toyota" to "TPMS reset button - Hold 3 seconds",
            "Honda" to "OBD tool required - Use TPMS calibration",
            "Nissan" to "Drive to learn - 16+ mph for several minutes",
            "Chrysler/Dodge" to "Scan tool required - TPMS learn mode",
            "VW/Audi" to "VCDS required - Module 65 basic settings",
            "BMW" to "iDrive reset - Then drive to calibrate",
            "Mercedes" to "Steering wheel menu - Tire pressure restart",
            "Hyundai/Kia" to "Drive method - 20 min at 50+ mph"
        )
    }

    /**
     * Check if procedure requires special tools
     */
    fun requiresSpecialTool(make: String): Pair<Boolean, String?> {
        val procedure = getProcedure(make)
        return when {
            procedure.make == "Volkswagen" -> true to "VCDS or compatible VAG tool"
            procedure.make == "BMW" && procedure.yearRange?.first ?: 0 < 2014 -> true to "BMW specific tool"
            procedure.activationMethod == ActivationMethod.TOOL_ACTIVATION -> true to "TPMS activation tool"
            procedure.relearnType == RelearnType.OBD_INITIATED -> true to "OBD-II scan tool with TPMS function"
            else -> false to null
        }
    }
}
