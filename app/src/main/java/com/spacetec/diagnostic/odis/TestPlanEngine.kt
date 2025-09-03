package com.spacetec.diagnostic.odis

import com.spacetec.diagnostic.services.DiagnosticService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Represents a single diagnostic step: DTC check, PID read, actuator, etc.
 */
data class TestPlanStep(
    val description: String,
    val action: TestPlanAction,
    val expected: String? = null,
    val dtcCodes: List<String>? = null,
    val pid: String? = null,
    val actuator: String? = null,
    val securityAccess: Boolean = false,
    val adaptComponent: Boolean = false,
    val nextIfOK: Int? = null,
    val nextIfFail: Int? = null,
    val userPrompt: String? = null
)

data class TestPlan(
    val name: String,
    val steps: List<TestPlanStep>
)

enum class TestPlanAction {
    CHECK_DTC, READ_PID, ACTUATE, SECURITY_ACCESS, ADAPT_COMPONENT, USER_CONFIRM
}

/**
 * Core engine that executes test plans using the actual DiagnosticService and hardware.
 */
class TestPlanEngine(private val diagnosticService: DiagnosticService) {
    suspend fun runTestPlan(plan: TestPlan, ecu: String, results: MutableList<String>): Boolean {
        var stepIdx = 0
        while (stepIdx < plan.steps.size) {
            val step = plan.steps[stepIdx]
            // Dispatch step
            when (step.action) {
                TestPlanAction.CHECK_DTC -> {
                    val dtcs = withContext(Dispatchers.IO) { diagnosticService.readDTCsForECU(ecu) }
                    val found = step.dtcCodes?.any { code -> dtcs.any { it.code == code } } == true
                    results += "DTC Check [${step.dtcCodes}]: ${if (found) "FOUND" else "OK"}"
                    stepIdx = if (found) step.nextIfFail ?: stepIdx + 1 else step.nextIfOK ?: stepIdx + 1
                }
                TestPlanAction.READ_PID -> {
                    val value = withContext(Dispatchers.IO) { diagnosticService.readLiveData(ecu, step.pid!!) }
                    results += "Read PID [${step.pid}]: $value"
                    stepIdx = step.nextIfOK ?: stepIdx + 1
                }
                TestPlanAction.ACTUATE -> {
                    withContext(Dispatchers.IO) { diagnosticService.runActuatorTest(ecu, step.actuator!!) }
                    results += "Actuated: ${step.actuator}"
                    stepIdx = step.nextIfOK ?: stepIdx + 1
                }
                TestPlanAction.SECURITY_ACCESS -> {
                    // Use expected as PIN if present, or fallback to "00000"
                    val pin = step.expected ?: "00000"
                    val ok = withContext(Dispatchers.IO) { diagnosticService.securityAccess(ecu, pin) }
                    results += "SecurityAccess: ${if (ok) "SUCCESS" else "FAIL"}"
                    stepIdx = if (ok) step.nextIfOK ?: stepIdx + 1 else step.nextIfFail ?: stepIdx + 1
                }
                TestPlanAction.ADAPT_COMPONENT -> {
                    val ok = withContext(Dispatchers.IO) { diagnosticService.adaptComponent(ecu) }
                    results += "AdaptComponent: ${if (ok) "SUCCESS" else "FAIL"}"
                    stepIdx = if (ok) step.nextIfOK ?: stepIdx + 1 else step.nextIfFail ?: stepIdx + 1
                }
                TestPlanAction.USER_CONFIRM -> {
                    results += "USER: ${step.userPrompt} (auto-pass)"
                    stepIdx = step.nextIfOK ?: stepIdx + 1
                }
            }
        }
        return true
    }
}
