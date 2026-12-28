package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.RouterConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.security.SecureRandom

private val Context.routerDataStore: DataStore<Preferences> by preferencesDataStore(name = "router_prefs")

class RouterPreferencesRepository(private val context: Context) {

    private object Keys {
        val SSID = stringPreferencesKey("ssid")
        val PASSPHRASE = stringPreferencesKey("passphrase")
        val PROXY_PORT = intPreferencesKey("proxy_port")
        val AUTO_ROUTER = booleanPreferencesKey("auto_router")
        val WIFI_6 = booleanPreferencesKey("wifi_6")
        val PROTECTED_FRAMES = booleanPreferencesKey("protected_frames")
        val POWER_SAVING = booleanPreferencesKey("power_saving")
        val WIFI_SHARING = booleanPreferencesKey("wifi_sharing")
        val PRIORITIZE_TRAFFIC = booleanPreferencesKey("prioritize_traffic")
    }

    val configFlow: Flow<RouterConfig> = context.routerDataStore.data.map { prefs ->
        val autoRouter = prefs[Keys.AUTO_ROUTER] ?: false
        val savedPassphrase = prefs[Keys.PASSPHRASE]?.takeIf { it.length >= 8 }
            ?: generateRandomPassphrase().also { generated ->
                // Lazily generated on read; persisted on first edit or ensureInitialized
            }
        val wifiSharingRaw = prefs[Keys.WIFI_SHARING] ?: true
        RouterConfig(
            ssid = prefs[Keys.SSID] ?: "RoteadorBridge",
            passphrase = savedPassphrase,
            proxyPort = prefs[Keys.PROXY_PORT] ?: 8282,
            autoRouterEnabled = autoRouter,
            wifi6Enabled = prefs[Keys.WIFI_6] ?: true,
            protectedFramesEnabled = prefs[Keys.PROTECTED_FRAMES] ?: true,
            powerSavingEnabled = prefs[Keys.POWER_SAVING] ?: false,
            wifiSharingEnabled = if (autoRouter) true else wifiSharingRaw,
            prioritizeTrafficEnabled = prefs[Keys.PRIORITIZE_TRAFFIC] ?: true,
        )
    }

    suspend fun ensurePassphraseInitialized() {
        context.routerDataStore.edit { prefs ->
            if (prefs[Keys.PASSPHRASE].isNullOrBlank()) {
                prefs[Keys.PASSPHRASE] = generateRandomPassphrase()
            }
        }
    }

    suspend fun updateNetworkSettings(ssid: String, passphrase: String, proxyPort: Int) {
        context.routerDataStore.edit { prefs ->
            prefs[Keys.SSID] = ssid.trim()
            prefs[Keys.PASSPHRASE] = passphrase
            prefs[Keys.PROXY_PORT] = proxyPort
        }
    }

    suspend fun setAutoRouterEnabled(enabled: Boolean) {
        context.routerDataStore.edit { prefs ->
            prefs[Keys.AUTO_ROUTER] = enabled
            if (enabled) {
                // Rule: Compartilhamento de Wi-Fi is always enabled when Roteador automático is on
                prefs[Keys.WIFI_SHARING] = true
            }
        }
    }

    suspend fun setWifi6Enabled(enabled: Boolean) {
        context.routerDataStore.edit { prefs -> prefs[Keys.WIFI_6] = enabled }
    }

    suspend fun setProtectedFramesEnabled(enabled: Boolean) {
        context.routerDataStore.edit { prefs -> prefs[Keys.PROTECTED_FRAMES] = enabled }
    }

    suspend fun setPowerSavingEnabled(enabled: Boolean) {
        context.routerDataStore.edit { prefs -> prefs[Keys.POWER_SAVING] = enabled }
    }

    suspend fun setWifiSharingEnabled(enabled: Boolean) {
        context.routerDataStore.edit { prefs ->
            val autoActive = prefs[Keys.AUTO_ROUTER] ?: false
            prefs[Keys.WIFI_SHARING] = if (autoActive) true else enabled
        }
    }

    suspend fun setPrioritizeTrafficEnabled(enabled: Boolean) {
        context.routerDataStore.edit { prefs -> prefs[Keys.PRIORITIZE_TRAFFIC] = enabled }
    }

    companion object {
        private const val PASS_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz23456789"
        private val random = SecureRandom()

        fun generateRandomPassphrase(length: Int = 10): String {
            return buildString(length) {
                repeat(length) {
                    append(PASS_CHARS[random.nextInt(PASS_CHARS.length)])
                }
            }
        }
    }
}
