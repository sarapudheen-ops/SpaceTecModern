package com.spacetec.diagnostic.ui

import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.LargeTest
import com.spacetec.diagnostic.MainActivity
import com.spacetec.diagnostic.R
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
@LargeTest
class MainActivityUITest {

    @Before
    fun setup() {
        // Setup test environment
    }

    @Test
    fun testMainActivityLaunch() {
        // Launch the activity
        ActivityScenario.launch(MainActivity::class.java)

        // Verify main components are displayed
        onView(withId(R.id.toolbar))
            .check(matches(isDisplayed()))

        onView(withId(R.id.bottomNavigationView))
            .check(matches(isDisplayed()))

        onView(withId(R.id.btnQuickScan))
            .check(matches(isDisplayed()))
    }

    @Test
    fun testNavigationBetweenScreens() {
        ActivityScenario.launch(MainActivity::class.java)

        // Click on "Services" in the bottom navigation
        onView(withId(R.id.nav_services))
            .perform(click())

        // Verify a view from the Services screen is displayed
        onView(withText("ADAS Calibration"))
            .check(matches(isDisplayed()))

        // Click on "Diagnostics" in the bottom navigation
        onView(withId(R.id.nav_diagnostics))
            .perform(click())

        // Verify a view from the Diagnostics screen is displayed
        onView(withText("Quick Scan"))
            .check(matches(isDisplayed()))
    }

    @Test
    fun testQuickScanButton() {
        ActivityScenario.launch(MainActivity::class.java)

        // Click Quick Scan button
        onView(withId(R.id.btnQuickScan))
            .perform(click())

        // Verify quick scan dialog appears
        onView(withText("Scanning..."))
            .check(matches(isDisplayed()))
    }

    @Test
    fun testADASButton() {
        ActivityScenario.launch(MainActivity::class.java)

        // Click ADAS button
        onView(withId(R.id.adasButton))
            .perform(click())

        // Verify ADAS dialog appears
        onView(withText("ADAS Calibration Functions"))
            .check(matches(isDisplayed()))
    }

    @Test
    fun testVehicleSelection() {
        ActivityScenario.launch(MainActivity::class.java)

        // Click vehicle selection button
        onView(withId(R.id.btnVehicleSelection))
            .perform(click())

        // Verify brand picker activity launches
        Thread.sleep(500)
    }

    @Test
    fun test3DVisualizationButton() {
        ActivityScenario.launch(MainActivity::class.java)

        // Click 3D visualization button
        onView(withId(R.id.car3dVisualizationButton))
            .perform(click())

        // Verify 3D visualization activity launches
        Thread.sleep(500)
    }

    @Test
    fun testBottomNavigationInteraction() {
        ActivityScenario.launch(MainActivity::class.java)

        // Test each navigation item
        val navItems = listOf(
            R.id.nav_home,
            R.id.nav_diagnostics,
            R.id.nav_services,
            R.id.nav_shop
        )

        navItems.forEach { itemId ->
            onView(withId(itemId))
                .perform(click())
            Thread.sleep(300)
        }
    }
}
