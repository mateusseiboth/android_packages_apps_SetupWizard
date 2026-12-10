/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.setupwizard.pc.backend

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.ScanResult
import android.net.wifi.WifiConfiguration
import android.net.wifi.WifiManager
import org.lineageos.setupwizard.util.SetupWizardUtils

/** How a network asks to be joined. */
enum class WifiSecurity(val isPasswordNeeded: Boolean, val isSupported: Boolean = true) {
    OPEN(false),
    OWE(false),
    PSK(true),
    SAE(true),
    ENTERPRISE(true, isSupported = false),
}

data class WifiRow(
    val ssid: String,
    val security: WifiSecurity,
    val level: Int,
    val savedNetworkId: Int?,
    val isConnected: Boolean,
) {
    val isSaved: Boolean
        get() = savedNetworkId != null
}

/** Wi-Fi for the setup: the scan list, the networks already known, and joining one. */
object WifiBackend {

    private const val MISSING_NETWORK_ID = -1
    private const val UNKNOWN_SSID = "<unknown ssid>"

    // The capabilities text names the first match of this list: enterprise and WEP are never
    // joined here, a network offering PSK and SAE is joined with its password as PSK.
    private val SECURITY_BY_CAPABILITY =
        listOf(
            "EAP" to WifiSecurity.ENTERPRISE,
            "WEP" to WifiSecurity.ENTERPRISE,
            "PSK" to WifiSecurity.PSK,
            "SAE" to WifiSecurity.SAE,
            "OWE" to WifiSecurity.OWE,
        )

    private val SECURITY_PARAMS =
        mapOf(
            WifiSecurity.OPEN to WifiConfiguration.SECURITY_TYPE_OPEN,
            WifiSecurity.OWE to WifiConfiguration.SECURITY_TYPE_OWE,
            WifiSecurity.PSK to WifiConfiguration.SECURITY_TYPE_PSK,
            WifiSecurity.SAE to WifiConfiguration.SECURITY_TYPE_SAE,
        )

    fun hasWifi(context: Context): Boolean = SetupWizardUtils.hasWifi(context)

    fun turnOn(context: Context) {
        context.getSystemService(WifiManager::class.java)?.setWifiEnabled(true)
    }

    @Suppress("DEPRECATION")
    fun scan(context: Context) {
        context.getSystemService(WifiManager::class.java)?.startScan()
    }

    @Suppress("DEPRECATION")
    fun readNetworks(context: Context): List<WifiRow> {
        val wifi = context.getSystemService(WifiManager::class.java) ?: return emptyList()
        val saved = wifi.configuredNetworks.orEmpty().associate { unquote(it.SSID) to it.networkId }
        val connected = unquote(wifi.connectionInfo?.ssid.orEmpty())
        return wifi.scanResults
            .filter { it.SSID.isNotEmpty() }
            .groupBy { it.SSID }
            .map { (ssid, results) -> buildRow(wifi, ssid, results, saved[ssid], ssid == connected) }
            .sortedWith(compareByDescending<WifiRow> { it.isConnected }.thenByDescending { it.level })
    }

    private fun buildRow(
        wifi: WifiManager,
        ssid: String,
        results: List<ScanResult>,
        savedNetworkId: Int?,
        isConnected: Boolean,
    ): WifiRow {
        val best = results.maxBy { it.level }
        return WifiRow(
            ssid = ssid,
            security = readSecurity(best.capabilities),
            level = wifi.calculateSignalLevel(best.level),
            savedNetworkId = savedNetworkId,
            isConnected = isConnected,
        )
    }

    fun readSecurity(capabilities: String): WifiSecurity =
        SECURITY_BY_CAPABILITY.firstOrNull { (name, _) -> capabilities.contains(name) }?.second
            ?: WifiSecurity.OPEN

    private fun unquote(ssid: String): String =
        ssid.removeSurrounding("\"").takeIf { it != UNKNOWN_SSID }.orEmpty()

    /** Joins a network; [password] is ignored for a saved or open network. */
    fun connect(
        context: Context,
        row: WifiRow,
        password: String,
        onResult: (isConnecting: Boolean) -> Unit,
    ) {
        val wifi = context.getSystemService(WifiManager::class.java) ?: return onResult(false)
        val listener =
            object : WifiManager.ActionListener {
                override fun onSuccess() = onResult(true)

                override fun onFailure(reason: Int) = onResult(false)
            }
        val savedId = row.savedNetworkId
        when {
            savedId != null && password.isEmpty() -> wifi.connect(savedId, listener)
            else -> wifi.connect(buildConfiguration(row, password), listener)
        }
    }

    private fun buildConfiguration(row: WifiRow, password: String): WifiConfiguration =
        WifiConfiguration().apply {
            SSID = "\"${row.ssid}\""
            networkId = row.savedNetworkId ?: MISSING_NETWORK_ID
            setSecurityParams(SECURITY_PARAMS.getValue(row.security))
            if (row.security.isPasswordNeeded) preSharedKey = "\"$password\""
        }

    /** Ethernet, or any network that reaches the internet, counts as connected. */
    fun isOnline(context: Context): Boolean {
        val manager = context.getSystemService(ConnectivityManager::class.java)
        val capabilities = manager.getNetworkCapabilities(manager.activeNetwork) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    fun isEthernet(context: Context): Boolean {
        val manager = context.getSystemService(ConnectivityManager::class.java)
        val capabilities = manager.getNetworkCapabilities(manager.activeNetwork) ?: return false
        return capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
    }
}
