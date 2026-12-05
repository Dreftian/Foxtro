package com.ventario.lir.data.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.Closeable

/**
 * Live network transport state used to surface "Offline Listo" vs active network sync indicators.
 */
enum class ConnectivityState(val isOnline: Boolean) {
    OFFLINE(isOnline = false),
    ONLINE_WIFI(isOnline = true),
    ONLINE_CELLULAR(isOnline = true),
}

/**
 * Observes [ConnectivityManager] via [ConnectivityManager.NetworkCallback] and exposes a hot
 * [StateFlow] of [ConnectivityState]. App core functionality remains 100% functional offline.
 */
class ConnectivityObserver(context: Context) : Closeable {

    private val connectivityManager =
        context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    private val _state = MutableStateFlow(readCurrentConnectivityState())
    val state: StateFlow<ConnectivityState> = _state.asStateFlow()

    private var isRegistered = false

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            refreshState()
        }

        override fun onCapabilitiesChanged(
            network: Network,
            networkCapabilities: NetworkCapabilities,
        ) {
            // Re-evaluate against activeNetwork so background networks don't override current state.
            refreshState()
        }

        override fun onLost(network: Network) {
            refreshState()
        }

        override fun onUnavailable() {
            _state.value = ConnectivityState.OFFLINE
        }
    }

    init {
        register()
    }

    private fun register() {
        if (isRegistered) return
        runCatching {
            connectivityManager.registerDefaultNetworkCallback(networkCallback)
            isRegistered = true
        }
    }

    /**
     * Re-reads the active network. Call when the app returns to the foreground so the card never
     * keeps a stale snapshot taken before the default network finished validating.
     */
    fun refresh() {
        register()
        refreshState()
    }

    private fun refreshState() {
        _state.value = readCurrentConnectivityState()
    }

    private fun readCurrentConnectivityState(): ConnectivityState {
        return runCatching {
            val activeNetwork = connectivityManager.activeNetwork ?: return@runCatching ConnectivityState.OFFLINE
            val capabilities = connectivityManager.getNetworkCapabilities(activeNetwork)
                ?: return@runCatching ConnectivityState.OFFLINE
            resolveStateFromCapabilities(
                hasInternet = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET),
                hasValidated = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED),
                hasWifi = capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI),
                hasCellular = capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR),
                hasEthernet = capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET),
            )
        }.getOrDefault(ConnectivityState.OFFLINE)
    }

    override fun close() {
        if (!isRegistered) return
        runCatching {
            connectivityManager.unregisterNetworkCallback(networkCallback)
        }
        isRegistered = false
    }

    companion object {
        /**
         * Pure-Kotlin capability mapping helper for unit testing connectivity classification.
         */
        fun resolveStateFromCapabilities(
            hasInternet: Boolean,
            hasValidated: Boolean,
            hasWifi: Boolean,
            hasCellular: Boolean,
            hasEthernet: Boolean,
        ): ConnectivityState {
            if (!hasInternet || !hasValidated) return ConnectivityState.OFFLINE
            return when {
                hasWifi || hasEthernet -> ConnectivityState.ONLINE_WIFI
                hasCellular -> ConnectivityState.ONLINE_CELLULAR
                else -> ConnectivityState.ONLINE_WIFI
            }
        }
    }
}
