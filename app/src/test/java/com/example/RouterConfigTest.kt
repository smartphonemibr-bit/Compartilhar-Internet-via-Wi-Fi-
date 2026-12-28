package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.RouterPreferencesRepository
import com.example.model.RouterConfig
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RouterConfigTest {

    @Test
    fun `directSsid always has DIRECT-RW prefix and max 32 chars`() {
        val config = RouterConfig(ssid = "MinhaRedeSuperLongaComMuitosCaracteres12345")
        assertTrue(config.directSsid.startsWith("DIRECT-RW-"))
        assertTrue(config.directSsid.length <= 32)
    }

    @Test
    fun `autoRouter forces wifiSharingEnabled to stay true`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = RouterPreferencesRepository(context)

        repo.setAutoRouterEnabled(false)
        repo.setWifiSharingEnabled(false)
        assertEquals(false, repo.configFlow.first().wifiSharingEnabled)

        repo.setAutoRouterEnabled(true)
        assertEquals(true, repo.configFlow.first().wifiSharingEnabled)

        // Attempting to turn off wifi sharing while auto router is active keeps it true
        repo.setWifiSharingEnabled(false)
        assertEquals(true, repo.configFlow.first().wifiSharingEnabled)
    }
}
