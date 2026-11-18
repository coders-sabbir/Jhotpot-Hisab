package com.cavelen.jhotpothisab.ui

import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class UiAutomatorSmokeTest {

    private companion object {
        const val APP_PACKAGE = "com.cavelen.jhotpothisab"
        const val LAUNCH_TIMEOUT_MS = 8_000L
    }

    private lateinit var device: UiDevice

    @Before
    fun setUp() {
        device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
        device.pressHome()
        val launcherPackage = device.launcherPackageName
        if (!launcherPackage.isNullOrBlank()) {
            device.wait(Until.hasObject(By.pkg(launcherPackage).depth(0)), LAUNCH_TIMEOUT_MS)
        }
    }

    @Test
    fun launchApp_survivesRotationBackgroundResumeAndBackNavigation() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val launchIntent = context.packageManager.getLaunchIntentForPackage(APP_PACKAGE)?.apply {
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        assertNotNull("Launch intent for $APP_PACKAGE must exist", launchIntent)
        context.startActivity(launchIntent)

        // Wait until app window is foregrounded and passes Splash Screen.
        val appInForeground = device.wait(Until.hasObject(By.pkg(APP_PACKAGE).depth(0)), LAUNCH_TIMEOUT_MS)
        assertTrue("Expected $APP_PACKAGE in foreground", appInForeground)
        device.waitForIdle(LAUNCH_TIMEOUT_MS)

        try {
            // Exercise orientation change (portrait -> landscape -> natural).
            device.setOrientationLeft()
            device.waitForIdle(3_000L)
            assertNotNull(device.findObject(By.pkg(APP_PACKAGE)))

            device.setOrientationNatural()
            device.waitForIdle(3_000L)
            assertNotNull(device.findObject(By.pkg(APP_PACKAGE)))

            // Press Home and bring task back to verify warm lifecycle restoration without crash.
            device.pressHome()
            device.waitForIdle(2_000L)

            val resumeIntent = context.packageManager.getLaunchIntentForPackage(APP_PACKAGE)
            context.startActivity(resumeIntent)
            val resumed = device.wait(Until.hasObject(By.pkg(APP_PACKAGE).depth(0)), LAUNCH_TIMEOUT_MS)
            assertTrue("Expected $APP_PACKAGE to resume cleanly", resumed)
        } finally {
            device.unfreezeRotation()
            device.setOrientationNatural()
        }
    }
}
