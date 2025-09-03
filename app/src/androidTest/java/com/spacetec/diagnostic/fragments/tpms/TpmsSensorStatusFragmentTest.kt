package com.spacetec.diagnostic.fragments.tpms

import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.rules.ActivityScenarioRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.LargeTest
import com.spacetec.diagnostic.R
import com.spacetec.diagnostic.activities.MainActivity
import com.spacetec.diagnostic.services.tpms.TpmsService
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import java.util.Date
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.hamcrest.Matchers.allOf
import org.hamcrest.Matchers.containsString
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@LargeTest
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
@ExperimentalCoroutinesApi
class TpmsSensorStatusFragmentTest {

    @get:Rule
    val hiltRule = HiltAndroidRule(this)

    @get:Rule
    val activityRule = ActivityScenarioRule(MainActivity::class.java)

    @Inject
    lateinit var tpmsService: TpmsService

    @Before
    fun setup() {
        // Inject dependencies before each test
        hiltRule.inject()
        navigateToTpmsFragment()
    }

    @Test
    fun testScreenDisplaysCorrectlyWithTpmsData() = runTest {
        // Given - a state flow with a full set of TPMS sensor data
        val sensorData = listOf(
            createSensorWithPressure(TpmsService.WheelPosition.FRONT_LEFT, 32.5f),
            createSensorWithPressure(TpmsService.WheelPosition.FRONT_RIGHT, 33.1f),
            createSensorWithPressure(TpmsService.WheelPosition.REAR_LEFT, 31.9f),
            createSensorWithPressure(TpmsService.WheelPosition.REAR_RIGHT, 32.2f)
        )
        (tpmsService.sensors as? MutableStateFlow)?.value = sensorData

        // Wait for UI to update
        runTest {
            Thread.sleep(100)
        }

        // Then - verify all sensor views are displayed and have correct text
        onView(allOf(withId(R.id.sensorPressure), withText(containsString("32.5"))))
            .check(matches(isDisplayed()))

        onView(allOf(withId(R.id.sensorPressure), withText(containsString("33.1"))))
            .check(matches(isDisplayed()))

        onView(allOf(withId(R.id.sensorPressure), withText(containsString("31.9"))))
            .check(matches(isDisplayed()))

        onView(allOf(withId(R.id.sensorPressure), withText(containsString("32.2"))))
            .check(matches(isDisplayed()))

        // Verify the 4 wheels are displayed
        onView(withId(R.id.wheelFrontLeft))
            .check(matches(isDisplayed()))

        onView(withId(R.id.wheelFrontRight))
            .check(matches(isDisplayed()))

        onView(withId(R.id.wheelRearLeft))
            .check(matches(isDisplayed()))

        onView(withId(R.id.wheelRearRight))
            .check(matches(isDisplayed()))
    }

    private fun navigateToTpmsFragment() {
        // Navigate to TPMS section
        // This depends on your navigation implementation
        // For example, if using bottom navigation:
        try {
            onView(withId(R.id.navigation_tpms))
                .perform(click())
        } catch (e: Exception) {
            // Alternative navigation method
            try {
                onView(withText("TPMS"))
                    .perform(click())
            } catch (e2: Exception) {
                // Fragment might already be displayed
            }
        }
    }

    private fun createSensorWithPressure(
        position: TpmsService.WheelPosition,
        pressure: Float
    ): TpmsService.TpmsSensor {
        return TpmsService.TpmsSensor(
            id = "TEST-${position.name}",
            position = position,
            type = TpmsService.Companion.SensorType.CLAMP_IN,
            frequency = TpmsService.FREQUENCY_433_MHZ,
            batteryVoltage = 3.0f,
            temperature = 25f,
            pressure = pressure,
            lastUpdate = Date(),
            isActive = true
        )
    }
}
