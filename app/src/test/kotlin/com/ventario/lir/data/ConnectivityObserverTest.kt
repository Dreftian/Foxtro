package com.ventario.lir.data.network

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class ConnectivityObserverTest {

    @Test
    fun resolveStateFromCapabilities_requiresInternetAndValidated() {
        assertThat(
            ConnectivityObserver.resolveStateFromCapabilities(
                hasInternet = false,
                hasValidated = true,
                hasWifi = true,
                hasCellular = false,
                hasEthernet = false,
            ),
        ).isEqualTo(ConnectivityState.OFFLINE)

        assertThat(
            ConnectivityObserver.resolveStateFromCapabilities(
                hasInternet = true,
                hasValidated = false,
                hasWifi = true,
                hasCellular = true,
                hasEthernet = false,
            ),
        ).isEqualTo(ConnectivityState.OFFLINE)
    }

    @Test
    fun resolveStateFromCapabilities_distinguishesWifiAndCellular() {
        val wifi = ConnectivityObserver.resolveStateFromCapabilities(
            hasInternet = true,
            hasValidated = true,
            hasWifi = true,
            hasCellular = true,
            hasEthernet = false,
        )
        assertThat(wifi).isEqualTo(ConnectivityState.ONLINE_WIFI)
        assertThat(wifi.isOnline).isTrue()

        val cellular = ConnectivityObserver.resolveStateFromCapabilities(
            hasInternet = true,
            hasValidated = true,
            hasWifi = false,
            hasCellular = true,
            hasEthernet = false,
        )
        assertThat(cellular).isEqualTo(ConnectivityState.ONLINE_CELLULAR)
        assertThat(cellular.isOnline).isTrue()

        assertThat(ConnectivityState.OFFLINE.isOnline).isFalse()
    }
}
