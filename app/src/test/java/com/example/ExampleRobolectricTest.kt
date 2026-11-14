package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.model.AppStrings
import com.example.model.DeviceLockResult
import com.example.model.DeviceManager
import com.example.model.IndianLanguage
import com.example.service.P2pEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleRobolectricTest {

    private lateinit var context: Context
    private lateinit var deviceManager: DeviceManager
    private lateinit var p2pEngine: P2pEngine

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext<Context>()
        deviceManager = DeviceManager(context)
        deviceManager.resetLockForTesting()
        p2pEngine = P2pEngine(context)
    }

    @Test
    fun testAppNameString() {
        val appName = context.getString(R.string.app_name)
        assertEquals("Kavach P2P", appName)
    }

    @Test
    fun testDeviceImeiDetection() {
        val imei = deviceManager.getDeviceImei()
        assertTrue("IMEI should be non-empty", imei.isNotBlank())
        assertTrue("IMEI should be 15 digits", imei.length == 15)
        assertTrue("IMEI starts with standard prefix 86", imei.startsWith("86"))
    }

    @Test
    fun testFifteenDaySingleAccountLock() {
        // 1. Initial login binds account
        val firstResult = deviceManager.checkAccountAccess("AgentAlpha")
        assertTrue("First account should be allowed", firstResult is DeviceLockResult.Allowed)

        // 2. Same account allowed anytime
        val sameResult = deviceManager.checkAccountAccess("AgentAlpha")
        assertTrue("Same account should be allowed", sameResult is DeviceLockResult.Allowed)

        // 3. Different account attempted within 15-day window is BLOCKED
        val diffResult = deviceManager.checkAccountAccess("AgentBeta")
        assertTrue("Different account within 15 days must be blocked", diffResult is DeviceLockResult.Blocked)
        val blocked = diffResult as DeviceLockResult.Blocked
        assertEquals("AgentAlpha", blocked.boundUsername)
        assertTrue("Remaining days should be up to 15", blocked.daysRemaining in 14..15)

        // 4. Reset lock allows new user
        deviceManager.resetLockForTesting()
        val afterResetResult = deviceManager.checkAccountAccess("AgentBeta")
        assertTrue("After reset, new user is allowed", afterResetResult is DeviceLockResult.Allowed)
    }

    @Test
    fun testServerlessChannelKeyMatching() {
        // Both devices with EXACT same username and password generate identical cryptographic pairing channel
        val channel1 = p2pEngine.deriveChannelKey("UserAlpha", "SecureSecret#123")
        val channel2 = p2pEngine.deriveChannelKey("useralpha", "SecureSecret#123") // case insensitive username
        assertEquals("Exact credentials must derive identical channel key", channel1, channel2)

        // Different password derives completely different channel key
        val diffChannel = p2pEngine.deriveChannelKey("UserAlpha", "WrongPassword")
        assertNotEquals("Different passwords must derive different channels", channel1, diffChannel)
    }

    @Test
    fun testIndianRegionalLanguagesCoverage() {
        assertEquals(11, IndianLanguage.entries.size)

        for (lang in IndianLanguage.entries) {
            val title = AppStrings.get(lang, "app_title")
            val drop = AppStrings.get(lang, "drop_detection")
            val angry = AppStrings.get(lang, "angry_detection")
            val power = AppStrings.get(lang, "power_detection")

            assertTrue("Title should exist for ${lang.displayName}", title.isNotBlank())
            assertTrue("Drop detection text should exist for ${lang.displayName}", drop.isNotBlank())
            assertTrue("Angry tone text should exist for ${lang.displayName}", angry.isNotBlank())
            assertTrue("Power button text should exist for ${lang.displayName}", power.isNotBlank())
        }
    }
}
